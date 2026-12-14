package com.example.kodakremote.network

import android.content.Context
import com.example.kodakremote.bluetooth.HidKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class NetworkRemoteManager(private val context: Context) {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val scanner = TvNetworkScanner(context)
    private var tvClient: AndroidTvRemoteClient? = null
    private var adbClient: AdbWifiClient? = null

    private val _networkState = MutableStateFlow<NetworkConnectionState>(NetworkConnectionState.Idle)
    val networkState: StateFlow<NetworkConnectionState> = _networkState

    fun scanForTvs() {
        _networkState.value = NetworkConnectionState.Scanning
        scope.launch {
            val list = scanner.scan()
            if (list.isNotEmpty()) {
                _networkState.value = NetworkConnectionState.TvFound(list)
            } else {
                _networkState.value = NetworkConnectionState.Error("No TVs found on network")
            }
        }
    }

    fun pairAndConnect(ip: String, pinCallback: (String) -> Unit) {
        _networkState.value = NetworkConnectionState.Pairing(true, ip)
        scope.launch {
            val client = AndroidTvRemoteClient(ip)
            tvClient = client
            val started = client.startPairing { codeMsg ->
                pinCallback(codeMsg)
            }
            if (!started) {
                _networkState.value = NetworkConnectionState.Error("Pairing initiation failed")
            }
        }
    }

    fun submitPin(ip: String, pin: String) {
        scope.launch {
            val client = tvClient ?: AndroidTvRemoteClient(ip).also { tvClient = it }
            val success = client.submitPairingCode(pin)
            if (success) {
                val connected = client.connectControl()
                if (connected) {
                    _networkState.value = NetworkConnectionState.Connected(ip, "AndroidTVRemote")
                } else {
                    _networkState.value = NetworkConnectionState.Error("Connected pairing but control socket failed")
                }
            } else {
                _networkState.value = NetworkConnectionState.Error("Invalid PIN / Pairing failed")
            }
        }
    }

    fun connectDirect(ip: String, protocol: String) {
        scope.launch {
            if (protocol == "AndroidTVRemote") {
                val client = AndroidTvRemoteClient(ip)
                tvClient = client
                if (client.connectControl()) {
                    _networkState.value = NetworkConnectionState.Connected(ip, "AndroidTVRemote")
                } else {
                    pairAndConnect(ip) {}
                }
            } else {
                val adb = AdbWifiClient()
                adbClient = adb
                if (adb.connect(ip)) {
                    _networkState.value = NetworkConnectionState.Connected(ip, "ADB")
                } else {
                    _networkState.value = NetworkConnectionState.Error("ADB connection failed")
                }
            }
        }
    }

    fun sendKey(key: HidKey) {
        val androidCode = mapHidKeyToAndroidKey(key)
        tvClient?.sendKey(androidCode)
    }

    fun sendTextChar(c: Char) {
        tvClient?.sendText(c.toString())
    }

    fun sendBackspace() {
        tvClient?.sendKey(67)
    }

    fun sendEnter() {
        tvClient?.sendKey(66)
    }

    fun disconnect() {
        tvClient?.close()
        adbClient?.close()
        tvClient = null
        adbClient = null
        _networkState.value = NetworkConnectionState.Idle
    }

    private fun mapHidKeyToAndroidKey(key: HidKey): Int {
        return when (key) {
            HidKey.UP -> 19
            HidKey.DOWN -> 20
            HidKey.LEFT -> 21
            HidKey.RIGHT -> 22
            HidKey.ENTER -> 23
            HidKey.CONSUMER_BACK -> 4
            HidKey.KEY_ESCAPE -> 4
            HidKey.HOME -> 3
            HidKey.VOLUME_UP -> 24
            HidKey.VOLUME_DOWN -> 25
            HidKey.MUTE -> 164
            HidKey.PLAY_PAUSE -> 85
            HidKey.POWER -> 26
            HidKey.MENU -> 82
            else -> 0
        }
    }
}
