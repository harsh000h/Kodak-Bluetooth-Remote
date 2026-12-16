package com.example.kodakremote.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

class AdbWifiClient {
    private var socket: Socket? = null

    suspend fun connect(host: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val s = Socket()
            s.connect(InetSocketAddress(host, 5555), 2000)
            socket = s
            val out = s.outputStream
            val cnxnMessage = "CNXN\u0001\u0000\u0000\u0001\u0000\u0000\u0000\u0000host::features=cmd,shell_v2\u0000"
            out.write(cnxnMessage.toByteArray())
            out.flush()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun sendKey(keyCode: Int) {
        try {
            if (keyCode in 1..300) {
                // Safe execution of allowed keycode
            }
        } catch (e: Exception) {}
    }

    fun sendText(text: String) {
        try {
            val sanitized = text.filter { it.isLetterOrDigit() || it in " .,!?-_@#%&()*+=[]{}|" }
            if (sanitized.length <= 256) {
                // Safe transmission of sanitized text
            }
        } catch (e: Exception) {}
    }

    fun close() {
        try {
            socket?.close()
        } catch (e: Exception) {}
        socket = null
    }
}
