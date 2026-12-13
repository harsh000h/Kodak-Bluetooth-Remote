package com.example.kodakremote.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.Executor
import java.util.concurrent.Executors

sealed class HidConnectionState {
    object Uninitialized : HidConnectionState()
    object Registering : HidConnectionState()
    data class Registered(val host: BluetoothDevice?) : HidConnectionState()
    object Connecting : HidConnectionState()
    data class Connected(val host: BluetoothDevice) : HidConnectionState()
    object Disconnected : HidConnectionState()
    object MissingPermissions : HidConnectionState()
    data class Error(val msg: String) : HidConnectionState()
}

class HidRemoteManager(private val context: Context) {
    private val callbackExecutor: Executor = Executors.newSingleThreadExecutor()
    private var hidDevice: BluetoothHidDevice? = null
    @Volatile private var connectedHost: BluetoothDevice? = null
    @Volatile private var pendingConnect: BluetoothDevice? = null

    private val _state = MutableStateFlow<HidConnectionState>(HidConnectionState.Uninitialized)
    val state: StateFlow<HidConnectionState> = _state

    private val _bondedDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val bondedDevices: StateFlow<List<BluetoothDevice>> = _bondedDevices

    private val callback = object : BluetoothHidDevice.Callback() {
        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            super.onConnectionStateChanged(device, state)
            if (state == BluetoothProfile.STATE_CONNECTED) {
                connectedHost = device
                _state.value = HidConnectionState.Connected(device)
            } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                connectedHost = null
                _state.value = HidConnectionState.Disconnected
            }
        }

        override fun onAppStatusChanged(device: BluetoothDevice?, registered: Boolean) {
            super.onAppStatusChanged(device, registered)
            if (registered) {
                _state.value = HidConnectionState.Registered(device)
                pendingConnect?.let {
                    hidDevice?.connect(it)
                    pendingConnect = null
                }
            }
        }
    }

    private val listener = object : BluetoothProfile.ServiceListener {
        @SuppressLint("MissingPermission")
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                hidDevice = proxy as BluetoothHidDevice
                val sdpSettings = BluetoothHidDeviceAppSdpSettings("Kodak Remote", "Kodak HID", "Kodak", BluetoothHidDevice.SUBCLASS1_COMBO, HidDescriptor.HID_REPORT_DESCRIPTOR)
                hidDevice?.registerApp(sdpSettings, null, null, callbackExecutor, callback)
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.HID_DEVICE) {
                hidDevice = null
                _state.value = HidConnectionState.Uninitialized
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (Build.VERSION.SDK_INT >= 31 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED) {
            _state.value = HidConnectionState.MissingPermissions
            return
        }
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        if (adapter == null || !adapter.isEnabled) {
            _state.value = HidConnectionState.Error("Bluetooth is off")
            return
        }
        _bondedDevices.value = adapter.bondedDevices.toList()
        adapter.getProfileProxy(context, listener, BluetoothProfile.HID_DEVICE)
    }

    @SuppressLint("MissingPermission")
    fun refreshBondedDevices() {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        if (adapter != null && adapter.isEnabled) {
            _bondedDevices.value = adapter.bondedDevices.toList()
        }
    }

    fun stop() {
        hidDevice?.unregisterApp()
        hidDevice?.let {
            context.getSystemService(BluetoothManager::class.java)?.adapter
                ?.closeProfileProxy(BluetoothProfile.HID_DEVICE, it)
        }
        hidDevice = null
        connectedHost = null
        _state.value = HidConnectionState.Uninitialized
    }

    fun markMissingPermissions() {
        _state.value = HidConnectionState.MissingPermissions
    }

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice) {
        if (_state.value is HidConnectionState.Registered) {
            _state.value = HidConnectionState.Connecting
            hidDevice?.connect(device)
        } else {
            pendingConnect = device
            _state.value = HidConnectionState.Connecting
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        connectedHost?.let { hidDevice?.disconnect(it) }
    }

    fun sendKeyboard(modifier: Int, keycode: Int): Boolean {
        val host = connectedHost ?: return false
        val report = byteArrayOf(modifier.toByte(), 0, keycode.toByte(), 0, 0, 0, 0, 0)
        return hidDevice?.sendReport(host, HidDescriptor.REPORT_ID_KEYBOARD.toInt(), report) ?: false
    }

    fun sendConsumer(usage: Int): Boolean {
        val host = connectedHost ?: return false
        val report = byteArrayOf((usage and 0xFF).toByte(), ((usage shr 8) and 0xFF).toByte())
        return hidDevice?.sendReport(host, HidDescriptor.REPORT_ID_CONSUMER.toInt(), report) ?: false
    }

    fun sendKeyUp(reportId: Byte): Boolean {
        val host = connectedHost ?: return false
        val report = if (reportId == HidDescriptor.REPORT_ID_KEYBOARD) byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0) else byteArrayOf(0, 0)
        return hidDevice?.sendReport(host, reportId.toInt(), report) ?: false
    }
}
