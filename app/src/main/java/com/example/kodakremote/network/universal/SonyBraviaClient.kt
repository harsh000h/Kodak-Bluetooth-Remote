package com.example.kodakremote.network.universal

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class SonyBraviaClient(private val context: Context) : TvClient {
    override val brand: TvBrand = TvBrand.SONY_BRAVIA
    override var isConnected: Boolean = false
        private set

    private var hostIp: String = ""
    private val client = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    override suspend fun connect(ip: String, port: Int, onPrompt: (PairingPrompt) -> Unit): Boolean = withContext(Dispatchers.IO) {
        if (!NetworkValidator.isAllowedTvAddress(ip)) return@withContext false
        try {
            hostIp = ip
            val req = Request.Builder()
                .url("http://$ip/sony/systemInfo")
                .build()
            val resp = client.newCall(req).execute()
            isConnected = resp.isSuccessful || resp.code in 200..499
            isConnected
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun submitPin(pin: String): Boolean = true

    override suspend fun sendCommand(command: TvCommand, longPress: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!isConnected || hostIp.isEmpty()) return@withContext false
        val irccCode = mapCommandToIrcc(command) ?: return@withContext false
        try {
            val soap = """
                <?xml version="1.0"?>
                <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
                  <s:Body>
                    <u:X_SendIRCC xmlns:u="urn:schemas-sony-com:service:IRCC:1">
                      <IRCCCode>$irccCode</IRCCCode>
                    </u:X_SendIRCC>
                  </s:Body>
                </s:Envelope>
            """.trimIndent()

            val req = Request.Builder()
                .url("http://$hostIp/sony/IRCC")
                .addHeader("SOAPACTION", "\"urn:schemas-sony-com:service:IRCC:1#X_SendIRCC\"")
                .addHeader("Content-Type", "text/xml; charset=utf-8")
                .post(soap.toRequestBody("text/xml; charset=utf-8".toMediaType()))
                .build()

            val resp = client.newCall(req).execute()
            resp.isSuccessful
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun sendText(text: String): Boolean = true

    override fun disconnect() {
        isConnected = false
        hostIp = ""
    }

    private fun mapCommandToIrcc(cmd: TvCommand): String? {
        return when (cmd) {
            TvCommand.POWER -> "AAAAAQAAAAEAAAAVAw=="
            TvCommand.VOLUME_UP -> "AAAAAQAAAAEAAAASAw=="
            TvCommand.VOLUME_DOWN -> "AAAAAQAAAAEAAAATAw=="
            TvCommand.MUTE -> "AAAAAQAAAAEAAAAUAw=="
            TvCommand.UP -> "AAAAAQAAAAEAAAB0Aw=="
            TvCommand.DOWN -> "AAAAAQAAAAEAAAB1Aw=="
            TvCommand.LEFT -> "AAAAAQAAAAEAAAA0Aw=="
            TvCommand.RIGHT -> "AAAAAQAAAAEAAAAzAw=="
            TvCommand.OK -> "AAAAAQAAAAEAAABlAw=="
            TvCommand.BACK -> "AAAAAQAAAAEAAABjAw=="
            TvCommand.HOME -> "AAAAAQAAAAEAAABgAw=="
            TvCommand.MENU -> "AAAAAQAAAAEAAABhAw=="
            TvCommand.PLAY_PAUSE -> "AAAAAQAAAAEAAABaAw=="
            else -> null
        }
    }
}
