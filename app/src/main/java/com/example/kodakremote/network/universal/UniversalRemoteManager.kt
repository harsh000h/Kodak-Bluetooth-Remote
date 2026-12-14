package com.example.kodakremote.network.universal

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class UniversalRemoteState {
    object Idle : UniversalRemoteState()
    object Scanning : UniversalRemoteState()
    data class TvsFound(val list: List<DiscoveredTv>) : UniversalRemoteState()
    data class Connecting(val device: DiscoveredTv) : UniversalRemoteState()
    object WaitingForTvApproval : UniversalRemoteState()
    data class PinRequired(val tv: DiscoveredTv, val promptText: String) : UniversalRemoteState()
    data class Connected(val tv: DiscoveredTv) : UniversalRemoteState()
    data class Error(val msg: String) : UniversalRemoteState()
}

class UniversalRemoteManager(private val context: Context) {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val scanner = UniversalTvScanner(context)

    private val _state = MutableStateFlow<UniversalRemoteState>(UniversalRemoteState.Idle)
    val state: StateFlow<UniversalRemoteState> = _state.asStateFlow()

    private val _connectedTv = MutableStateFlow<DiscoveredTv?>(null)
    val connectedTv: StateFlow<DiscoveredTv?> = _connectedTv.asStateFlow()

    private var activeClient: TvClient? = null

    init {
        val prefs = context.getSharedPreferences("tv_remote_prefs", Context.MODE_PRIVATE)
        val lastIp = prefs.getString("last_tv_ip", "") ?: ""
        val lastName = prefs.getString("last_tv_name", "") ?: ""
        val lastBrandStr = prefs.getString("last_tv_brand", "") ?: ""
        if (lastIp.isNotEmpty() && lastBrandStr.isNotEmpty()) {
            try {
                val brand = TvBrand.valueOf(lastBrandStr)
                val tv = DiscoveredTv(lastIp, 8001, brand, "Restored", lastName.ifEmpty { "Smart TV ($lastIp)" }, true)
                _connectedTv.value = tv
            } catch (e: Exception) {}
        }
    }

    fun scan() {
        _state.value = UniversalRemoteState.Scanning
        val foundList = mutableListOf<DiscoveredTv>()
        scope.launch {
            try {
                scanner.scan { tv ->
                    synchronized(foundList) {
                        if (!foundList.any { it.ip == tv.ip && it.brand == tv.brand }) {
                            foundList.add(tv)
                            _state.value = UniversalRemoteState.TvsFound(foundList.toList())
                        }
                    }
                }
                if (foundList.isEmpty()) {
                    _state.value = UniversalRemoteState.Error("No smart TVs found on local network/hotspot")
                }
            } catch (e: Exception) {
                _state.value = UniversalRemoteState.Error(e.message ?: "Scan failed")
            }
        }
    }

    fun connectTo(tv: DiscoveredTv) {
        _state.value = UniversalRemoteState.Connecting(tv)
        scope.launch {
            val client = createClient(tv)
            activeClient = client
            val success = client.connect(tv.ip, tv.port) { prompt ->
                when (prompt) {
                    is PairingPrompt.PinRequired -> {
                        _state.value = UniversalRemoteState.PinRequired(tv, prompt.promptText)
                    }
                    is PairingPrompt.AcceptOnTv -> {
                        _state.value = UniversalRemoteState.WaitingForTvApproval
                    }
                    else -> {}
                }
            }

            if (success) {
                _connectedTv.value = tv
                _state.value = UniversalRemoteState.Connected(tv)
                saveLastConnected(tv)
            } else if (_state.value !is UniversalRemoteState.PinRequired && _state.value !is UniversalRemoteState.WaitingForTvApproval) {
                _state.value = UniversalRemoteState.Error("Failed to connect to ${tv.name}")
            }
        }
    }

    fun submitPin(pin: String) {
        val tv = _connectedTv.value ?: (state.value as? UniversalRemoteState.PinRequired)?.tv ?: return
        scope.launch {
            val client = activeClient ?: return@launch
            val success = client.submitPin(pin)
            if (success) {
                _connectedTv.value = tv
                _state.value = UniversalRemoteState.Connected(tv)
                saveLastConnected(tv)
            } else {
                _state.value = UniversalRemoteState.Error("Pairing failed / Invalid PIN")
            }
        }
    }

    fun sendCommand(cmd: TvCommand, longPress: Boolean = false) {
        scope.launch {
            activeClient?.sendCommand(cmd, longPress)
        }
    }

    fun sendText(text: String) {
        scope.launch {
            activeClient?.sendText(text)
        }
    }

    fun disconnect() {
        activeClient?.disconnect()
        activeClient = null
        _connectedTv.value = null
        _state.value = UniversalRemoteState.Idle
    }

    private fun saveLastConnected(tv: DiscoveredTv) {
        val prefs = context.getSharedPreferences("tv_remote_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("last_tv_ip", tv.ip)
            .putString("last_tv_name", tv.name)
            .putString("last_tv_brand", tv.brand.name)
            .apply()
    }

    private fun createClient(tv: DiscoveredTv): TvClient {
        return when (tv.brand) {
            TvBrand.SAMSUNG_TIZEN -> SamsungTizenClient(context)
            TvBrand.LG_WEBOS -> LgWebOsClient(context)
            TvBrand.ROKU_ECP -> RokuEcpClient(context)
            TvBrand.PHILIPS_JOINTSPACE -> PhilipsJointSpaceClient(context)
            TvBrand.ANDROID_TV -> AndroidTvRemoteAdapter(context, tv.ip)
            TvBrand.ADB_WIFI -> AdbWifiAdapter(context, tv.ip)
            else -> VizioCastClient(context)
        }
    }
}
