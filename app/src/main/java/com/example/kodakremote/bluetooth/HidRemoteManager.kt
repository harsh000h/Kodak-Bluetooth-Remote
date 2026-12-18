package com.example.kodakremote.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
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
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var hidDevice: BluetoothHidDevice? = null
    @Volatile private var connectedHost: BluetoothDevice? = null
    @Volatile private var pendingConnect: BluetoothDevice? = null
    private var connectJob: Job? = null

    private val _state = MutableStateFlow<HidConnectionState>(HidConnectionState.Uninitialized)
    val state: StateFlow<HidConnectionState> = _state

    private val _bondedDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val bondedDevices: StateFlow<List<BluetoothDevice>> = _bondedDevices

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<BluetoothDevice>> = _discoveredDevices

    private val receiver = object : android.content.BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device = if (Build.VERSION.SDK_INT >= 33) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (device != null) {
                        val current = _discoveredDevices.value.toMutableList()
                        if (!current.any { it.address == device.address }) {
                            current.add(device)
                            _discoveredDevices.value = current
                        }
                    }
                }
            }
        }
    }

    private val callback = object : BluetoothHidDevice.Callback() {
        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            super.onConnectionStateChanged(device, state)
            if (state == BluetoothProfile.STATE_CONNECTED) {
                connectJob?.cancel()
                connectedHost = device
                _state.value = HidConnectionState.Connected(device)
            } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                connectJob?.cancel()
                connectedHost = null
                _state.value = HidConnectionState.Disconnected
            }
        }

        override fun onAppStatusChanged(device: BluetoothDevice?, registered: Boolean) {
            super.onAppStatusChanged(device, registered)
            if (registered) {
                _state.value = HidConnectionState.Registered(device)
                pendingConnect?.let {
                    connect(it)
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
                val sdpSettings = BluetoothHidDeviceAppSdpSettings("Universal TV Remote", "Universal TV HID", "Universal", BluetoothHidDevice.SUBCLASS1_COMBO, HidDescriptor.HID_REPORT_DESCRIPTOR)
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

    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        if (Build.VERSION.SDK_INT >= 31 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN)
            != PackageManager.PERMISSION_GRANTED) {
            _state.value = HidConnectionState.MissingPermissions
            return
        }
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter ?: return
        if (adapter.isDiscovering) {
            adapter.cancelDiscovery()
        }
        _discoveredDevices.value = emptyList()
        val filter = IntentFilter(BluetoothDevice.ACTION_FOUND)
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
        } catch (e: Exception) {}
        adapter.startDiscovery()
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        adapter?.cancelDiscovery()
        try {
            context.unregisterReceiver(receiver)
        } catch (e: Exception) {}
    }

    @SuppressLint("MissingPermission")
    fun stop() {
        connectJob?.cancel()
        stopDiscovery()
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
        val majorClass = device.bluetoothClass?.majorDeviceClass
        if (majorClass == BluetoothClass.Device.Major.AUDIO_VIDEO) {
            _state.value = HidConnectionState.Error("This is an audio device, not a TV. Pair your TV first or use Wi-Fi/IR mode.")
            return
        }

        // If not bonded, attempt pairing/bonding
        if (device.bondState != BluetoothDevice.BOND_BONDED) {
            try {
                device.createBond()
            } catch (e: Exception) {}
        }

        connectJob?.cancel()
        connectJob = scope.launch {
            _state.value = HidConnectionState.Connecting
            if (_state.value is HidConnectionState.Registered || hidDevice != null) {
                hidDevice?.connect(device)
            } else {
                pendingConnect = device
            }

            // 8-10 seconds strict timeout
            delay(9000)
            if (_state.value is HidConnectionState.Connecting) {
                pendingConnect = null
                _state.value = HidConnectionState.Error("Bluetooth HID connection timed out. Make sure the TV accepts Bluetooth keyboard/HID and is paired first.")
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        connectJob?.cancel()
        connectedHost?.let { hidDevice?.disconnect(it) }
        _state.value = HidConnectionState.Disconnected
    }

    @SuppressLint("MissingPermission")
    fun sendKeyboard(modifier: Int, keycode: Int): Boolean {
        val host = connectedHost ?: return false
        val report = byteArrayOf(modifier.toByte(), 0, keycode.toByte(), 0, 0, 0, 0, 0)
        return hidDevice?.sendReport(host, HidDescriptor.REPORT_ID_KEYBOARD.toInt(), report) ?: false
    }

    @SuppressLint("MissingPermission")
    fun sendConsumer(usage: Int): Boolean {
        val host = connectedHost ?: return false
        val report = byteArrayOf((usage and 0xFF).toByte(), ((usage shr 8) and 0xFF).toByte())
        return hidDevice?.sendReport(host, HidDescriptor.REPORT_ID_CONSUMER.toInt(), report) ?: false
    }

    @SuppressLint("MissingPermission")
    fun sendKeyUp(reportId: Byte): Boolean {
        val host = connectedHost ?: return false
        val report = if (reportId == HidDescriptor.REPORT_ID_KEYBOARD) byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0) else byteArrayOf(0, 0)
        return hidDevice?.sendReport(host, reportId.toInt(), report) ?: false
    }
}
