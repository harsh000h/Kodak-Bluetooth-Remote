package com.example.kodakremote.network.universal

data class DiscoveredTv(
    val ip: String,
    val port: Int,
    val brand: TvBrand,
    val protocolName: String,
    val name: String,
    val needsPairing: Boolean = false
)
