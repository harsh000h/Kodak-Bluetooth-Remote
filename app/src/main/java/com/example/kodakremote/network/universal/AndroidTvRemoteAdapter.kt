package com.example.kodakremote.network.universal

import android.content.Context
import com.example.kodakremote.network.AndroidTvRemoteClient

class AndroidTvRemoteAdapter(private val context: Context, private val ip: String) : TvClient {
    override val brand: TvBrand = TvBrand.ANDROID_TV
    private val client = AndroidTvRemoteClient(ip)
    override var isConnected: Boolean = false
        private set

    override suspend fun connect(ip: String, port: Int, onPrompt: (PairingPrompt) -> Unit): Boolean {
        val started = client.startPairing { msg ->
            onPrompt(PairingPrompt.PinRequired(msg))
        }
        if (started) {
            onPrompt(PairingPrompt.PinRequired("Enter PIN shown on TV"))
        }
        return started
    }

    override suspend fun submitPin(pin: String): Boolean {
        val success = client.submitPairingCode(pin)
        if (success) {
            isConnected = client.connectControl()
        }
        return isConnected
    }

    override suspend fun sendCommand(command: TvCommand, longPress: Boolean): Boolean {
        val code = mapCommandToAndroidKey(command)
        client.sendKey(code, longPress)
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

    private fun mapCommandToAndroidKey(cmd: TvCommand): Int {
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
