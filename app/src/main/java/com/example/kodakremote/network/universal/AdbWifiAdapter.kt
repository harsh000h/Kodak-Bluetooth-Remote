package com.example.kodakremote.network.universal

import android.content.Context
import com.example.kodakremote.network.AdbWifiClient

class AdbWifiAdapter(private val context: Context, private val ip: String) : TvClient {
    override val brand: TvBrand = TvBrand.ADB_WIFI
    private val client = AdbWifiClient()
    override var isConnected: Boolean = false
        private set

    override suspend fun connect(ip: String, port: Int, onPrompt: (PairingPrompt) -> Unit): Boolean {
        isConnected = client.connect(ip)
        return isConnected
    }

    override suspend fun submitPin(pin: String): Boolean = true

    override suspend fun sendCommand(command: TvCommand, longPress: Boolean): Boolean {
        val code = mapCommandToKey(command)
        client.sendKey(code)
        return true
    }

    override suspend fun sendText(text: String): Boolean {
        client.sendText(text)
        return true
    }

    override fun disconnect() {
        client.close()
        isConnected = false
    }

    private fun mapCommandToKey(cmd: TvCommand): Int {
        return when (cmd) {
            TvCommand.UP -> 19
            TvCommand.DOWN -> 20
            TvCommand.LEFT -> 21
            TvCommand.RIGHT -> 22
            TvCommand.OK -> 23
            TvCommand.BACK -> 4
            TvCommand.HOME -> 3
            TvCommand.MENU -> 82
            TvCommand.VOLUME_UP -> 24
            TvCommand.VOLUME_DOWN -> 25
            TvCommand.MUTE -> 164
            TvCommand.PLAY_PAUSE -> 85
            TvCommand.POWER -> 26
            TvCommand.BACKSPACE -> 67
            else -> 0
        }
    }
}
