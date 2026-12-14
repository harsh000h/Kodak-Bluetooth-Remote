package com.example.kodakremote.viewmodel

import android.Manifest
import android.app.Application
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.kodakremote.bluetooth.HidConnectionState
import com.example.kodakremote.bluetooth.HidDescriptor
import com.example.kodakremote.bluetooth.HidKey
import com.example.kodakremote.bluetooth.HidRemoteManager
import com.example.kodakremote.network.NetworkConnectionState
import com.example.kodakremote.network.NetworkRemoteManager
import com.example.kodakremote.network.TransportMode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RemoteViewModel(app: Application) : AndroidViewModel(app) {
    private val hidManager = HidRemoteManager(app)
    private val networkManager = NetworkRemoteManager(app)
    private val typedCharChannel = Channel<Char>(Channel.UNLIMITED)

    private val _transportMode = MutableStateFlow(TransportMode.BLUETOOTH)
    val transportMode: StateFlow<TransportMode> = _transportMode.asStateFlow()

    val connectionState: StateFlow<HidConnectionState> = hidManager.state
    val pairedDevices: StateFlow<List<BluetoothDevice>> = hidManager.bondedDevices
    val discoveredBluetoothDevices: StateFlow<List<BluetoothDevice>> = hidManager.discoveredDevices
    val networkState: StateFlow<NetworkConnectionState> = networkManager.networkState

    init {
        hidManager.start()
        viewModelScope.launch {
            for (c in typedCharChannel) {
                sendTextCharNow(c)
            }
        }
    }

    fun setTransportMode(mode: TransportMode) {
        _transportMode.value = mode
    }

    fun connect(device: BluetoothDevice) {
        if (Build.VERSION.SDK_INT >= 31 &&
            ContextCompat.checkSelfPermission(getApplication(), Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED) {
            hidManager.markMissingPermissions()
            return
        }
        hidManager.connect(device)
    }

    fun disconnect() {
        if (_transportMode.value == TransportMode.BLUETOOTH) {
            hidManager.disconnect()
        } else {
            networkManager.disconnect()
        }
    }

    fun scanWifiTvs() {
        networkManager.scanForTvs()
    }

    fun connectWifiTv(ip: String, protocol: String) {
        networkManager.connectDirect(ip, protocol)
    }

    fun pairWifiTv(ip: String, pinCallback: (String) -> Unit) {
        networkManager.pairAndConnect(ip, pinCallback)
    }

    fun submitWifiPairingPin(ip: String, pin: String) {
        networkManager.submitPin(ip, pin)
    }

    fun startBluetoothDiscovery() {
        hidManager.startDiscovery()
    }

    fun stopBluetoothDiscovery() {
        hidManager.stopDiscovery()
    }

    fun sendKey(key: HidKey) {
        if (_transportMode.value == TransportMode.BLUETOOTH) {
            when (key.type) {
                com.example.kodakremote.bluetooth.ReportType.KEYBOARD -> {
                    hidManager.sendKeyboard(0, key.code)
                    viewModelScope.launch {
                        delay(15)
                        hidManager.sendKeyUp(HidDescriptor.REPORT_ID_KEYBOARD)
                    }
                }
                com.example.kodakremote.bluetooth.ReportType.CONSUMER -> {
                    hidManager.sendConsumer(key.code)
                    viewModelScope.launch {
                        delay(15)
                        hidManager.sendKeyUp(HidDescriptor.REPORT_ID_CONSUMER)
                    }
                }
            }
        } else {
            networkManager.sendKey(key)
        }
    }

    fun sendConsumerKeyUp() {
        if (_transportMode.value == TransportMode.BLUETOOTH) {
            viewModelScope.launch { hidManager.sendKeyUp(HidDescriptor.REPORT_ID_CONSUMER) }
        }
    }

    fun sendTextChar(c: Char) {
        if (_transportMode.value == TransportMode.BLUETOOTH) {
            typedCharChannel.trySend(c)
        } else {
            networkManager.sendTextChar(c)
        }
    }

    private suspend fun sendTextCharNow(c: Char) {
        val (code, mod) = when (c) {
            in 'a'..'z' -> (c - 'a' + 0x04) to 0
            in 'A'..'Z' -> (c - 'A' + 0x04) to 0x02
            in '1'..'9' -> (c - '1' + 0x1E) to 0
            '0' -> 0x27 to 0
            ' ' -> 0x2C to 0
            '-' -> 0x2D to 0
            '.' -> 0x37 to 0
            '!' -> 0x1E to 0x02
            '?' -> 0x38 to 0x02
            else -> return
        }
        hidManager.sendKeyboard(mod, code)
        delay(15)
        hidManager.sendKeyUp(HidDescriptor.REPORT_ID_KEYBOARD)
        delay(5)
    }

    fun sendBackspace() {
        if (_transportMode.value == TransportMode.BLUETOOTH) {
            hidManager.sendKeyboard(0, 0x2A)
            viewModelScope.launch {
                delay(15)
                hidManager.sendKeyUp(HidDescriptor.REPORT_ID_KEYBOARD)
            }
        } else {
            networkManager.sendBackspace()
        }
    }

    fun sendEnter() {
        if (_transportMode.value == TransportMode.BLUETOOTH) {
            hidManager.sendKeyboard(0, 0x28)
            viewModelScope.launch {
                delay(15)
                hidManager.sendKeyUp(HidDescriptor.REPORT_ID_KEYBOARD)
            }
        } else {
            networkManager.sendEnter()
        }
    }

    fun sendBack() {
        if (_transportMode.value == TransportMode.BLUETOOTH) {
            hidManager.sendConsumer(0x0224)
        } else {
            networkManager.sendKey(HidKey.CONSUMER_BACK)
        }
    }

    fun refreshPairedDevices() {
        hidManager.refreshBondedDevices()
    }

    override fun onCleared() {
        typedCharChannel.close()
        hidManager.stop()
        networkManager.disconnect()
        super.onCleared()
    }
}
