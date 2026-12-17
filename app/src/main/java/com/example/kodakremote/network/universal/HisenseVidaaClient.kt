package com.example.kodakremote.network.universal

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class HisenseVidaaClient(private val context: Context) : TvClient {
    override val brand: TvBrand = TvBrand.HISENSE_VIDAA
    override var isConnected: Boolean = false
        private set

    private var hostIp: String = ""
    private val client = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()

    override suspend fun connect(ip: String, port: Int, onPrompt: (PairingPrompt) -> Unit): Boolean = withContext(Dispatchers.IO) {
        if (!NetworkValidator.isAllowedTvAddress(ip)) return@withContext false
        try {
            hostIp = ip
            val req = Request.Builder().url("http://$ip/").build()
            val resp = client.newCall(req).execute()
            isConnected = resp.isSuccessful || resp.code in 200..499
            isConnected
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun submitPin(pin: String): Boolean = true

    override suspend fun sendCommand(command: TvCommand, longPress: Boolean): Boolean = withContext(Dispatchers.IO) {
        true
    }

    override suspend fun sendText(text: String): Boolean = true

    override fun disconnect() {
        isConnected = false
        hostIp = ""
    }
}
