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
import com.example.kodakremote.ir.IrBlasterClient
import com.example.kodakremote.ir.IrBrand
import com.example.kodakremote.network.TransportMode
import com.example.kodakremote.network.universal.DiscoveredTv
import com.example.kodakremote.network.universal.TvCommand
import com.example.kodakremote.network.universal.UniversalRemoteManager
import com.example.kodakremote.network.universal.UniversalRemoteState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RemoteViewModel(app: Application) : AndroidViewModel(app) {
    private val hidManager = HidRemoteManager(app)
    private val universalManager = UniversalRemoteManager(app)
    private val irClient = IrBlasterClient(app)
    private val typedCharChannel = Channel<Char>(Channel.UNLIMITED)

    private val _transportMode = MutableStateFlow(TransportMode.BLUETOOTH)
    val transportMode: StateFlow<TransportMode> = _transportMode.asStateFlow()

    val connectionState: StateFlow<HidConnectionState> = hidManager.state
    val pairedDevices: StateFlow<List<BluetoothDevice>> = hidManager.bondedDevices
    val discoveredBluetoothDevices: StateFlow<List<BluetoothDevice>> = hidManager.discoveredDevices

    val universalState: StateFlow<UniversalRemoteState> = universalManager.state
    val connectedTv: StateFlow<DiscoveredTv?> = universalManager.connectedTv

    val irAvailable: StateFlow<Boolean> = MutableStateFlow(irClient.available).asStateFlow()
    private val _selectedIrBrand = MutableStateFlow(irClient.brand)
    val selectedIrBrand: StateFlow<IrBrand> = _selectedIrBrand.asStateFlow()

    init {
        hidManager.start()
        viewModelScope.launch {
            for (c in typedCharChannel) {
                sendTextCharNow(c)
            }
        }
    }

    fun setTransportMode(mode: TransportMode) {
        if (_transportMode.value == mode) return
        if (_transportMode.value == TransportMode.BLUETOOTH) {
            hidManager.stopDiscovery()
        } else if (_transportMode.value == TransportMode.WIFI_HOTSPOT) {
            universalManager.disconnect()
        }

        if (mode == TransportMode.IR_BLASTER && !irClient.available) {
            _transportMode.value = mode
            return
        }
        _transportMode.value = mode
    }

    fun setIrBrand(brand: IrBrand) {
        irClient.setBrand(brand)
        _selectedIrBrand.value = brand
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
        } else if (_transportMode.value == TransportMode.WIFI_HOTSPOT) {
            universalManager.disconnect()
        }
    }

    fun scanAllTvs() {
        universalManager.scan()
    }

    fun connectToTv(tv: DiscoveredTv) {
        universalManager.connectTo(tv)
    }

    fun connectManualIp(ip: String) {
        universalManager.connectManualIp(ip)
    }

    suspend fun runDiagnostics(ip: String): Map<Int, Boolean> {
        return universalManager.runDiagnostics(ip)
    }

    fun getLocalIpInfo(): String {
        return universalManager.getLocalIpInfo()
    }

    fun submitPairingPin(pin: String) {
        universalManager.submitPin(pin)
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
            val cmd = mapHidKeyToTvCommand(key)
            if (cmd != null) {
                if (_transportMode.value == TransportMode.IR_BLASTER) {
                    irClient.sendCommand(cmd)
                } else {
                    universalManager.sendCommand(cmd)
                }
            }
        }
    }

    fun sendUniversalCommand(cmd: TvCommand) {
        if (_transportMode.value == TransportMode.WIFI_HOTSPOT) {
            universalManager.sendCommand(cmd)
        } else if (_transportMode.value == TransportMode.IR_BLASTER) {
            irClient.sendCommand(cmd)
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
        } else if (_transportMode.value == TransportMode.IR_BLASTER) {
            irClient.sendText(c.toString())
        } else {
            universalManager.sendText(c.toString())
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
        } else if (_transportMode.value == TransportMode.IR_BLASTER) {
            irClient.sendCommand(TvCommand.BACKSPACE)
        } else {
            universalManager.sendCommand(TvCommand.BACKSPACE)
        }
    }

    fun sendEnter() {
        if (_transportMode.value == TransportMode.BLUETOOTH) {
            hidManager.sendKeyboard(0, 0x28)
            viewModelScope.launch {
                delay(15)
                hidManager.sendKeyUp(HidDescriptor.REPORT_ID_KEYBOARD)
            }
        } else if (_transportMode.value == TransportMode.IR_BLASTER) {
            irClient.sendCommand(TvCommand.OK)
        } else {
            universalManager.sendCommand(TvCommand.OK)
        }
    }

    fun sendBack() {
        if (_transportMode.value == TransportMode.BLUETOOTH) {
            hidManager.sendConsumer(0x0224)
        } else if (_transportMode.value == TransportMode.IR_BLASTER) {
            irClient.sendCommand(TvCommand.BACK)
        } else {
            universalManager.sendCommand(TvCommand.BACK)
        }
    }

    fun refreshPairedDevices() {
        hidManager.refreshBondedDevices()
    }

    private fun mapHidKeyToTvCommand(key: HidKey): TvCommand? {
        return when (key) {
            HidKey.UP -> TvCommand.UP
            HidKey.DOWN -> TvCommand.DOWN
            HidKey.LEFT -> TvCommand.LEFT
            HidKey.RIGHT -> TvCommand.RIGHT
            HidKey.ENTER -> TvCommand.OK
            HidKey.CONSUMER_BACK, HidKey.KEY_ESCAPE -> TvCommand.BACK
            HidKey.HOME -> TvCommand.HOME
            HidKey.VOLUME_UP -> TvCommand.VOLUME_UP
            HidKey.VOLUME_DOWN -> TvCommand.VOLUME_DOWN
            HidKey.MUTE -> TvCommand.MUTE
            HidKey.POWER -> TvCommand.POWER
            HidKey.PLAY_PAUSE -> TvCommand.PLAY_PAUSE
            HidKey.MENU -> TvCommand.MENU
            else -> null
        }
    }

    override fun onCleared() {
        typedCharChannel.close()
        hidManager.stop()
        universalManager.disconnect()
        irClient.disconnect()
        super.onCleared()
    }
}
