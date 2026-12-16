package com.example.kodakremote.network.universal

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class SamsungTizenClient(private val context: Context) : TvClient {
    override val brand: TvBrand = TvBrand.SAMSUNG_TIZEN
    override var isConnected: Boolean = false
        private set

    private var webSocket: WebSocket? = null
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    override suspend fun connect(ip: String, port: Int, onPrompt: (PairingPrompt) -> Unit): Boolean = withContext(Dispatchers.IO) {
        try {
            val prefs = context.getSharedPreferences("tv_remote_prefs", Context.MODE_PRIVATE)
            val tokenKey = "samsung_token_$ip"
            val storedToken = prefs.getString(tokenKey, "") ?: ""

            val nameBase64 = Base64.encodeToString("UniversalRemote".toByteArray(), Base64.NO_WRAP)
            var url = "ws://$ip:8001/api/v2/channels/samsung.remote.control?name=$nameBase64"
            if (storedToken.isNotEmpty()) {
                url += "&token=$storedToken"
            }

            val request = Request.Builder().url(url).build()
            onPrompt(PairingPrompt.AcceptOnTv("Accept connection prompt on your Samsung TV"))

            val listener = object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    isConnected = true
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    try {
                        val json = JSONObject(text)
                        if (json.has("data")) {
                            val data = json.getJSONObject("data")
                            if (data.has("token")) {
                                val token = data.getString("token")
                                prefs.edit().putString(tokenKey, token).apply()
                            }
                        }
                    } catch (e: Exception) {}
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    isConnected = false
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    isConnected = false
                }
            }

            webSocket = client.newWebSocket(request, listener)
            val startTime = System.currentTimeMillis()
            while (!isConnected && System.currentTimeMillis() - startTime < 2000) {
                kotlinx.coroutines.delay(100)
            }
            isConnected
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    override suspend fun submitPin(pin: String): Boolean = true

    override suspend fun sendCommand(command: TvCommand, longPress: Boolean): Boolean = withContext(Dispatchers.IO) {
        val ws = webSocket ?: return@withContext false
        val key = mapCommandToKey(command) ?: return@withContext false
        val payload = JSONObject().apply {
            put("method", "ms.remote.control")
            put("params", JSONObject().apply {
                put("Cmd", "Click")
                put("DataOfCmd", key)
                put("Option", "false")
                put("TypeOfRemote", "SendRemoteKey")
            })
        }
        ws.send(payload.toString())
    }

    override suspend fun sendText(text: String): Boolean = withContext(Dispatchers.IO) {
        val ws = webSocket ?: return@withContext false
        val payload = JSONObject().apply {
            put("method", "ms.remote.control")
            put("params", JSONObject().apply {
                put("Cmd", "SendText")
                put("DataOfCmd", Base64.encodeToString(text.toByteArray(), Base64.NO_WRAP))
                put("Option", "false")
                put("TypeOfRemote", "SendRemoteKey")
            })
        }
        ws.send(payload.toString())
    }

    override fun disconnect() {
        try {
            webSocket?.close(1000, "User disconnected")
        } catch (e: Exception) {}
        webSocket = null
        isConnected = false
    }

    private fun mapCommandToKey(cmd: TvCommand): String? {
        return when (cmd) {
            TvCommand.UP -> "KEY_UP"
            TvCommand.DOWN -> "KEY_DOWN"
            TvCommand.LEFT -> "KEY_LEFT"
            TvCommand.RIGHT -> "KEY_RIGHT"
            TvCommand.OK -> "KEY_ENTER"
            TvCommand.BACK -> "KEY_RETURN"
            TvCommand.HOME -> "KEY_HOME"
            TvCommand.MENU -> "KEY_MENU"
            TvCommand.VOLUME_UP -> "KEY_VOLUP"
            TvCommand.VOLUME_DOWN -> "KEY_VOLDOWN"
            TvCommand.MUTE -> "KEY_MUTE"
            TvCommand.PLAY_PAUSE -> "KEY_PLAY"
            TvCommand.POWER -> "KEY_POWER"
            TvCommand.BACKSPACE -> "KEY_BACKSPACE"
            else -> null
        }
    }
}
