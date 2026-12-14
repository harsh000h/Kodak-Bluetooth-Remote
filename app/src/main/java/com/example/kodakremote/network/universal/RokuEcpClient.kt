package com.example.kodakremote.network.universal

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class RokuEcpClient(private val context: Context) : TvClient {
    override val brand: TvBrand = TvBrand.ROKU_ECP
    override var isConnected: Boolean = false
        private set

    private var hostIp: String = ""
    private val client = OkHttpClient()

    override suspend fun connect(ip: String, port: Int, onPrompt: (PairingPrompt) -> Unit): Boolean = withContext(Dispatchers.IO) {
        try {
            hostIp = ip
            val request = Request.Builder().url("http://$ip:8060/query/device-info").build()
            val response = client.newCall(request).execute()
            isConnected = response.isSuccessful
            isConnected
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun submitPin(pin: String): Boolean = true

    override suspend fun sendCommand(command: TvCommand, longPress: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!isConnected || hostIp.isEmpty()) return@withContext false
        val key = mapCommandToKey(command) ?: return@withContext false
        try {
            val req = Request.Builder()
                .url("http://$hostIp:8060/keypress/$key")
                .post(byteArrayOf().toRequestBody(null))
                .build()
            val resp = client.newCall(req).execute()
            resp.isSuccessful
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun sendText(text: String): Boolean = withContext(Dispatchers.IO) {
        if (!isConnected || hostIp.isEmpty()) return@withContext false
        var success = true
        for (char in text) {
            val enc = java.net.URLEncoder.encode(char.toString(), "UTF-8")
            try {
                val req = Request.Builder()
                    .url("http://$hostIp:8060/keypress/Lit_$enc")
                    .post(byteArrayOf().toRequestBody(null))
                    .build()
                val resp = client.newCall(req).execute()
                if (!resp.isSuccessful) success = false
            } catch (e: Exception) {
                success = false
            }
        }
        success
    }

    override fun disconnect() {
        isConnected = false
        hostIp = ""
    }

    private fun mapCommandToKey(cmd: TvCommand): String? {
        return when (cmd) {
            TvCommand.UP -> "Up"
            TvCommand.DOWN -> "Down"
            TvCommand.LEFT -> "Left"
            TvCommand.RIGHT -> "Right"
            TvCommand.OK -> "Select"
            TvCommand.BACK -> "Back"
            TvCommand.HOME -> "Home"
            TvCommand.MENU -> "Info"
            TvCommand.VOLUME_UP -> "VolumeUp"
            TvCommand.VOLUME_DOWN -> "VolumeDown"
            TvCommand.MUTE -> "VolumeMute"
            TvCommand.PLAY_PAUSE -> "Play"
            TvCommand.POWER -> "PowerOff"
            TvCommand.BACKSPACE -> "Backspace"
            else -> null
        }
    }
}
