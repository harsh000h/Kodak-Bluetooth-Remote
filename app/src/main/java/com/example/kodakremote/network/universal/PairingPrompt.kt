package com.example.kodakremote.network.universal

sealed class PairingPrompt {
    object None : PairingPrompt()
    data class PinRequired(val promptText: String) : PairingPrompt()
    data class AcceptOnTv(val promptText: String) : PairingPrompt()
}
