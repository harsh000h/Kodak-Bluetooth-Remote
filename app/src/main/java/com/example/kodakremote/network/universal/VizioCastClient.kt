package com.example.kodakremote.network.universal

import android.content.Context

class VizioCastClient(private val context: Context) : TvClient {
    override val brand: TvBrand = TvBrand.VIZIO_CAST
    override var isConnected: Boolean = false
        private set

    override suspend fun connect(ip: String, port: Int, onPrompt: (PairingPrompt) -> Unit): Boolean {
        onPrompt(PairingPrompt.PinRequired("Vizio Cast requires pairing / Chromecast built-in support."))
        return false
    }

    override suspend fun submitPin(pin: String): Boolean = false
    override suspend fun sendCommand(command: TvCommand, longPress: Boolean): Boolean = false
    override suspend fun sendText(text: String): Boolean = false
    override fun disconnect() { isConnected = false }
}
