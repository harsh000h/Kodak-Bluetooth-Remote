package com.example.kodakremote.network.universal

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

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
    private val tag = "UniRemote"
    private val scope = CoroutineScope(Dispatchers.IO)
    private val scanner = UniversalTvScanner(context)

    private val _state = MutableStateFlow<UniversalRemoteState>(UniversalRemoteState.Idle)
    val state: StateFlow<UniversalRemoteState> = _state.asStateFlow()

    private val _connectedTv = MutableStateFlow<DiscoveredTv?>(null)
    val connectedTv: StateFlow<DiscoveredTv?> = _connectedTv.asStateFlow()

    private var activeClient: TvClient? = null

    init {
        val prefs = SecurePreferences.getPrefs(context)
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
                    val errMsg = "No TV found on subnet (AP isolation? Check phone hotspot and TV Wi-Fi connection)"
                    Log.e(tag, errMsg)
                    _state.value = UniversalRemoteState.Error(errMsg)
                }
            } catch (e: SecurityException) {
                val errMsg = "Permission denied: grant Nearby Wi-Fi / Location permission"
                Log.e(tag, errMsg, e)
                _state.value = UniversalRemoteState.Error(errMsg)
            } catch (e: IOException) {
                val errMsg = "TV not reachable (AP isolation enabled on hotspot?): ${e.message}"
                Log.e(tag, errMsg, e)
                _state.value = UniversalRemoteState.Error(errMsg)
            } catch (e: Exception) {
                val errMsg = "No TV found on subnet [${e.javaClass.simpleName}: ${e.message}]"
                Log.e(tag, errMsg, e)
                _state.value = UniversalRemoteState.Error(errMsg)
            }
        }
    }

    fun connectTo(tv: DiscoveredTv) {
        _state.value = UniversalRemoteState.Connecting(tv)
        scope.launch {
            try {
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
                    val detailedMsg = "TV ${tv.ip} is reachable on your hotspot, but control ports 6467/6466 and 5555 are refused. Network works (AP isolation is not blocking). On the TV: enable/update Android TV Remote Service (Settings → Apps → Show system apps) and put TV in Remotes & Accessories pairing mode; or enable Developer Options → Network debugging (port 5555)."
                    Log.e(tag, detailedMsg)
                    _state.value = UniversalRemoteState.Error(detailedMsg)
                }
            } catch (e: Exception) {
                val detailedMsg = "TV ${tv.ip} is reachable on your hotspot, but control ports 6467/6466 and 5555 are refused. Network works (AP isolation is not blocking). On the TV: enable/update Android TV Remote Service (Settings → Apps → Show system apps) and put TV in Remotes & Accessories pairing mode; or enable Developer Options → Network debugging (port 5555)."
                Log.e(tag, detailedMsg, e)
                _state.value = UniversalRemoteState.Error(detailedMsg)
            }
        }
    }

    fun connectManualIp(ip: String) {
        if (!NetworkValidator.isAllowedTvAddress(ip)) {
            _state.value = UniversalRemoteState.Error("Invalid IP address: $ip")
            return
        }
        val dummyTv = DiscoveredTv(ip, 6467, TvBrand.ANDROID_TV, "Manual IP", "Android TV ($ip)", true)
        _state.value = UniversalRemoteState.Connecting(dummyTv)
        scope.launch {
            try {
                val port6467Open = testPort(ip, 6467, 1500)
                val port6466Open = testPort(ip, 6466, 1500)
                if (port6467Open || port6466Open) {
                    val activePort = if (port6467Open) 6467 else 6466
                    val tv = DiscoveredTv(ip, activePort, TvBrand.ANDROID_TV, "Android TV", "Android TV ($ip)", true)
                    connectTo(tv)
                    return@launch
                }

                val port5555Open = testPort(ip, 5555, 1500)
                if (port5555Open) {
                    val tv = DiscoveredTv(ip, 5555, TvBrand.ADB_WIFI, "ADB over Wi-Fi", "ADB TV ($ip)", false)
                    connectTo(tv)
                    return@launch
                }

                val detailedMsg = "TV $ip is reachable on your hotspot, but control ports 6467/6466 and 5555 are refused. Network works (AP isolation is not blocking). On the TV: enable/update Android TV Remote Service (Settings → Apps → Show system apps) and put TV in Remotes & Accessories pairing mode; or enable Developer Options → Network debugging (port 5555)."
                Log.e(tag, detailedMsg)
                _state.value = UniversalRemoteState.Error(detailedMsg)
            } catch (e: Exception) {
                val errMsg = "Connection failed on $ip [${e.javaClass.simpleName}: ${e.message}]"
                Log.e(tag, errMsg, e)
                _state.value = UniversalRemoteState.Error(errMsg)
            }
        }
    }

    suspend fun runDiagnostics(ip: String): Map<Int, Boolean> = withContext(Dispatchers.IO) {
        val ports = listOf(6467, 6466, 8060, 8001, 3000, 1925, 5555)
        val results = mutableMapOf<Int, Boolean>()
        for (port in ports) {
            results[port] = testPort(ip, port, 400)
        }
        Log.i(tag, "Diagnostics for $ip: $results")
        results
    }

    fun getLocalIpInfo(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val intf = interfaces.nextElement()
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is java.net.Inet4Address) {
                        return "${addr.hostAddress} (${intf.name})"
                    }
                }
            }
        } catch (e: Exception) {}
        return "Unknown"
    }

    private fun testPort(ip: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            val s = Socket()
            s.connect(InetSocketAddress(ip, port), timeoutMs)
            s.close()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun submitPin(pin: String) {
        val tv = _connectedTv.value ?: (state.value as? UniversalRemoteState.PinRequired)?.tv ?: return
        scope.launch {
            try {
                val client = activeClient ?: return@launch
                val success = client.submitPin(pin)
                if (success) {
                    _connectedTv.value = tv
                    _state.value = UniversalRemoteState.Connected(tv)
                    saveLastConnected(tv)
                } else {
                    val errMsg = "TLS pairing failed / Invalid PIN for ${tv.name}"
                    Log.e(tag, errMsg)
                    _state.value = UniversalRemoteState.Error(errMsg)
                }
            } catch (e: Exception) {
                val errMsg = "PIN submission failed [${e.javaClass.simpleName}: ${e.message}]"
                Log.e(tag, errMsg, e)
                _state.value = UniversalRemoteState.Error(errMsg)
            }
        }
    }

    fun sendCommand(cmd: TvCommand, longPress: Boolean = false) {
        scope.launch {
            try {
                activeClient?.sendCommand(cmd, longPress)
            } catch (e: Exception) {
                Log.e(tag, "Error sending command ${cmd.name}: ${e.message}", e)
            }
        }
    }

    fun sendText(text: String) {
        scope.launch {
            try {
                activeClient?.sendText(text)
            } catch (e: Exception) {
                Log.e(tag, "Error sending text: ${e.message}", e)
            }
        }
    }

    fun disconnect() {
        try {
            activeClient?.disconnect()
        } catch (e: Exception) {}
        activeClient = null
        _connectedTv.value = null
        _state.value = UniversalRemoteState.Idle
    }

    private fun saveLastConnected(tv: DiscoveredTv) {
        val prefs = SecurePreferences.getPrefs(context)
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
            TvBrand.SONY_BRAVIA -> SonyBraviaClient(context)
            TvBrand.PANASONIC_VIERA -> PanasonicVieraClient(context)
            TvBrand.HISENSE_VIDAA -> HisenseVidaaClient(context)
            TvBrand.ANDROID_TV -> AndroidTvRemoteAdapter(context, tv.ip)
            TvBrand.ADB_WIFI -> AdbWifiAdapter(context, tv.ip)
            else -> AndroidTvRemoteAdapter(context, tv.ip)
        }
    }
}
