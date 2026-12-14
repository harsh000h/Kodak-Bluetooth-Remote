package com.example.kodakremote.network.universal

interface TvClient {
    val brand: TvBrand
    val isConnected: Boolean
    suspend fun connect(ip: String, port: Int, onPrompt: (PairingPrompt) -> Unit): Boolean
    suspend fun submitPin(pin: String): Boolean
    suspend fun sendCommand(command: TvCommand, longPress: Boolean = false): Boolean
    suspend fun sendText(text: String): Boolean
    fun disconnect()
}
