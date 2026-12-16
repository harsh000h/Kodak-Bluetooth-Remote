package com.example.kodakremote.network.universal

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class LgWebOsClient(private val context: Context) : TvClient {
    override val brand: TvBrand = TvBrand.LG_WEBOS
    override var isConnected: Boolean = false
        private set

    private var mainSocket: WebSocket? = null
    private var pointerSocket: WebSocket? = null
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    override suspend fun connect(ip: String, port: Int, onPrompt: (PairingPrompt) -> Unit): Boolean = withContext(Dispatchers.IO) {
        try {
            val prefs = context.getSharedPreferences("tv_remote_prefs", Context.MODE_PRIVATE)
            val keyKey = "lg_key_$ip"
            val storedKey = prefs.getString(keyKey, "") ?: ""

            val url = "ws://$ip:3000"
            val request = Request.Builder().url(url).build()

            onPrompt(PairingPrompt.AcceptOnTv("Accept the pairing prompt on your LG TV"))

            val listener = object : WebSocketListener() {
                override fun onOpen(ws: WebSocket, response: Response) {
                    val registerJson = JSONObject().apply {
                        put("id", "register_0")
                        put("type", "register")
                        put("payload", JSONObject().apply {
                            put("forcePairing", false)
                            put("pairingType", "PROMPT")
                            put("client-key", storedKey)
                        })
                    }
                    ws.send(registerJson.toString())
                }

                override fun onMessage(ws: WebSocket, text: String) {
                    try {
                        val json = JSONObject(text)
                        if (json.has("payload")) {
                            val payload = json.getJSONObject("payload")
                            if (payload.has("client-key")) {
                                val clientKey = payload.getString("client-key")
                                prefs.edit().putString(keyKey, clientKey).apply()
                            }
                            if (payload.has("socketPath")) {
                                val socketPath = payload.getString("socketPath")
                                openPointerSocket(socketPath)
                            }
                        }
                    } catch (e: Exception) {}
                }

                override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                    isConnected = false
                }

                override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                    isConnected = false
                }
            }

            mainSocket = client.newWebSocket(request, listener)
            val startTime = System.currentTimeMillis()
            while (!isConnected && System.currentTimeMillis() - startTime < 2000) {
                kotlinx.coroutines.delay(100)
            }

            if (isConnected) {
                val reqPtr = JSONObject().apply {
                    put("id", "pointer_1")
                    put("type", "request")
                    put("uri", "ssap://com.webos.service.networkinput/getPointerInputSocket")
                }
                mainSocket?.send(reqPtr.toString())
                val ptrStartTime = System.currentTimeMillis()
                while (!isConnected && System.currentTimeMillis() - ptrStartTime < 1500) {
                    kotlinx.coroutines.delay(100)
                }
            }
            isConnected
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun openPointerSocket(path: String) {
        try {
            val req = Request.Builder().url(path).build()
            pointerSocket = client.newWebSocket(req, object : WebSocketListener() {
                override fun onOpen(ws: WebSocket, response: Response) {
                    isConnected = true
                }
                override fun onClosed(ws: WebSocket, code: Int, reason: String) {}
                override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {}
            })
        } catch (e: Exception) {}
    }

    override suspend fun submitPin(pin: String): Boolean = true

    override suspend fun sendCommand(command: TvCommand, longPress: Boolean): Boolean = withContext(Dispatchers.IO) {
        val ptr = pointerSocket ?: mainSocket ?: return@withContext false
        val keyName = mapCommandToKey(command) ?: return@withContext false
        if (pointerSocket != null) {
            ptr.send("type:button\nname:$keyName\n\n")
        } else {
            val req = JSONObject().apply {
                put("id", "cmd_1")
                put("type", "request")
                put("uri", "ssap://audio/volumeUp")
            }
            ptr.send(req.toString())
        }
        true
    }

    override suspend fun sendText(text: String): Boolean = withContext(Dispatchers.IO) {
        val ws = mainSocket ?: return@withContext false
        val req = JSONObject().apply {
            put("id", "ime_1")
            put("type", "request")
            put("uri", "ssap://com.webos.service.ime/insertText")
            put("payload", JSONObject().apply {
                put("text", text)
                put("replace", 0)
            })
        }
        ws.send(req.toString())
    }

    override fun disconnect() {
        try {
            mainSocket?.close(1000, "Disconnect")
            pointerSocket?.close(1000, "Disconnect")
        } catch (e: Exception) {}
        mainSocket = null
        pointerSocket = null
        isConnected = false
    }

    private fun mapCommandToKey(cmd: TvCommand): String? {
        return when (cmd) {
            TvCommand.UP -> "UP"
            TvCommand.DOWN -> "DOWN"
            TvCommand.LEFT -> "LEFT"
            TvCommand.RIGHT -> "RIGHT"
            TvCommand.OK -> "ENTER"
            TvCommand.BACK -> "BACK"
            TvCommand.HOME -> "HOME"
            TvCommand.MENU -> "MENU"
            TvCommand.VOLUME_UP -> "VOLUMEUP"
            TvCommand.VOLUME_DOWN -> "VOLUMEDOWN"
            TvCommand.MUTE -> "MUTE"
            TvCommand.PLAY_PAUSE -> "PLAY"
            TvCommand.POWER -> "POWER"
            else -> null
        }
    }
}
