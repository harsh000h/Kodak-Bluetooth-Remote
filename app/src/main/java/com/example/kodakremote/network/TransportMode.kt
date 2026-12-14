package com.example.kodakremote.network

enum class TransportMode {
    BLUETOOTH,
    WIFI_HOTSPOT
}

sealed class NetworkConnectionState {
    object Idle : NetworkConnectionState()
    object Scanning : NetworkConnectionState()
    data class TvFound(val list: List<DiscoveredTv>) : NetworkConnectionState()
    data class Pairing(val codeRequired: Boolean, val ip: String) : NetworkConnectionState()
    data class Connected(val host: String, val protocol: String) : NetworkConnectionState()
    data class Error(val msg: String) : NetworkConnectionState()
}

data class DiscoveredTv(
    val ip: String,
    val port: Int,
    val name: String,
    val protocol: String // "AndroidTVRemote" | "ADB"
)
