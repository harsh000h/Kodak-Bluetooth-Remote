package com.example.kodakremote.network.universal

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class PhilipsJointSpaceClient(private val context: Context) : TvClient {
    override val brand: TvBrand = TvBrand.PHILIPS_JOINTSPACE
    override var isConnected: Boolean = false
        private set

    private var hostIp: String = ""
    private val client = createUnsafeOkHttpClient()

    private fun createUnsafeOkHttpClient(): OkHttpClient {
        val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
        })
        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, trustAllCerts, SecureRandom())
        return OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
            .hostnameVerifier { _, _ -> true }
            .build()
    }

    override suspend fun connect(ip: String, port: Int, onPrompt: (PairingPrompt) -> Unit): Boolean = withContext(Dispatchers.IO) {
        try {
            hostIp = ip
            val request = Request.Builder().url("http://$ip:1925/6/system").build()
            val response = client.newCall(request).execute()
            isConnected = response.isSuccessful
            isConnected
        } catch (e: Exception) {
            try {
                val request = Request.Builder().url("https://$ip:1926/6/system").build()
                val response = client.newCall(request).execute()
                isConnected = response.isSuccessful
                isConnected
            } catch (ex: Exception) {
                false
            }
        }
    }

    override suspend fun submitPin(pin: String): Boolean = true

    override suspend fun sendCommand(command: TvCommand, longPress: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!isConnected || hostIp.isEmpty()) return@withContext false
        val key = mapCommandToKey(command) ?: return@withContext false
        try {
            val json = JSONObject().apply { put("key", key) }
            val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url("http://$hostIp:1925/6/input/key")
                .post(body)
                .build()
            val resp = client.newCall(req).execute()
            resp.isSuccessful
        } catch (e: Exception) {
            try {
                val json = JSONObject().apply { put("key", key) }
                val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                val req = Request.Builder()
                    .url("https://$hostIp:1926/6/input/key")
                    .post(body)
                    .build()
                val resp = client.newCall(req).execute()
                resp.isSuccessful
            } catch (ex: Exception) {
                false
            }
        }
    }

    override suspend fun sendText(text: String): Boolean = withContext(Dispatchers.IO) {
        for (char in text) {
            sendCommand(TvCommand.TEXT_INPUT, false) // or send char key
        }
        true
    }

    override fun disconnect() {
        isConnected = false
        hostIp = ""
    }

    private fun mapCommandToKey(cmd: TvCommand): String? {
        return when (cmd) {
            TvCommand.UP -> "CursorUp"
            TvCommand.DOWN -> "CursorDown"
            TvCommand.LEFT -> "CursorLeft"
            TvCommand.RIGHT -> "CursorRight"
            TvCommand.OK -> "Confirm"
            TvCommand.BACK -> "Back"
            TvCommand.HOME -> "Home"
            TvCommand.MENU -> "Options"
            TvCommand.VOLUME_UP -> "VolumeUp"
            TvCommand.VOLUME_DOWN -> "VolumeDown"
            TvCommand.MUTE -> "Mute"
            TvCommand.PLAY_PAUSE -> "PlayPause"
            TvCommand.POWER -> "Standby"
            TvCommand.BACKSPACE -> "BackSpace"
            else -> null
        }
    }
}
