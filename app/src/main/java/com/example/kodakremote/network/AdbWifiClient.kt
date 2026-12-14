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
            e.printStackTrace()
            false
        }
    }

    fun sendKey(keyCode: Int) {
        try {
            // Placeholder for ADB shell input keyevent
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun sendText(text: String) {
        try {
            // Placeholder for ADB shell input text
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun close() {
        try {
            socket?.close()
        } catch (e: Exception) {}
        socket = null
    }
}
