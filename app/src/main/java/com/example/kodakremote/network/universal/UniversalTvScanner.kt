package com.example.kodakremote.network.universal

import android.content.Context
import android.net.wifi.WifiManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.TimeUnit

class UniversalTvScanner(private val context: Context) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(250, TimeUnit.MILLISECONDS)
        .readTimeout(250, TimeUnit.MILLISECONDS)
        .build()

    suspend fun scan(onTvFound: (DiscoveredTv) -> Unit): List<DiscoveredTv> = withContext(Dispatchers.IO) {
        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val multicastLock = wifiManager?.createMulticastLock("KodakMulticastLock")?.apply {
            setReferenceCounted(true)
        }
        try {
            multicastLock?.acquire()
        } catch (e: Exception) {}

        val discovered = mutableListOf<DiscoveredTv>()
        val subnets = mutableSetOf<String>()

        // 1. Enumerate local interface IPv4 subnets
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val intf = interfaces.nextElement()
                val addrs = intf.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr is java.net.Inet4Address) {
                        val hostAddress = addr.hostAddress ?: continue
                        val lastDot = hostAddress.lastIndexOf('.')
                        if (lastDot > 0) {
                            subnets.add(hostAddress.substring(0, lastDot))
                        }
                    }
                }
            }
        } catch (e: Exception) {}

        // Add standard hotspot/router subnets
        subnets.add("192.168.43")
        subnets.add("192.168.137")
        subnets.add("192.168.0")
        subnets.add("192.168.1")

        // Also check DHCP gateway if available
        try {
            @Suppress("DEPRECATION")
            val gatewayInt = wifiManager?.dhcpInfo?.gateway ?: 0
            if (gatewayInt != 0) {
                val gatewayIp = String.format(
                    "%d.%d.%d.%d",
                    (gatewayInt and 0xff),
                    (gatewayInt shr 8 and 0xff),
                    (gatewayInt shr 16 and 0xff),
                    (gatewayInt shr 24 and 0xff)
                )
                val lastDot = gatewayIp.lastIndexOf('.')
                if (lastDot > 0) {
                    subnets.add(gatewayIp.substring(0, lastDot))
                }
            }
        } catch (e: Exception) {}

        val semaphore = Semaphore(64)
        val jobs = mutableListOf<kotlinx.coroutines.Deferred<Unit>>()

        for (subnet in subnets) {
            for (i in 1..254) {
                val ip = "$subnet.$i"
                jobs.add(
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            val tv = probeIp(ip)
                            if (tv != null) {
                                synchronized(discovered) {
                                    if (!discovered.any { it.ip == tv.ip && it.brand == tv.brand }) {
                                        discovered.add(tv)
                                        onTvFound(tv)
                                    }
                                }
                            }
                        }
                    }
                )
            }
        }

        jobs.awaitAll()

        try {
            multicastLock?.release()
        } catch (e: Exception) {}

        discovered.distinctBy { it.ip }
    }

    private fun probeIp(ip: String): DiscoveredTv? {
        // Check Android TV (6467 / 6466)
        if (checkPort(ip, 6467)) {
            return DiscoveredTv(ip, 6467, TvBrand.ANDROID_TV, "Android TV Remote", "Android TV ($ip)", true)
        }

        // Check Samsung Tizen (8001)
        if (checkPort(ip, 8001)) {
            var tvName = "Samsung TV ($ip)"
            try {
                val req = Request.Builder().url("http://$ip:8001/api/v2/").build()
                val resp = client.newCall(req).execute()
                val body = resp.body?.string()
                if (body != null) {
                    val json = JSONObject(body)
                    if (json.has("name")) {
                        tvName = json.getString("name")
                    } else if (json.has("device")) {
                        val dev = json.getJSONObject("device")
                        if (dev.has("name")) tvName = dev.getString("name")
                    }
                }
            } catch (e: Exception) {}
            return DiscoveredTv(ip, 8001, TvBrand.SAMSUNG_TIZEN, "Samsung Tizen", tvName, true)
        }

        // Check LG WebOS (3000)
        if (checkPort(ip, 3000)) {
            return DiscoveredTv(ip, 3000, TvBrand.LG_WEBOS, "LG WebOS", "LG Smart TV ($ip)", true)
        }

        // Check Roku ECP (8060)
        if (checkPort(ip, 8060)) {
            var tvName = "Roku TV ($ip)"
            try {
                val req = Request.Builder().url("http://$ip:8060/query/device-info").build()
                val resp = client.newCall(req).execute()
                val body = resp.body?.string()
                if (body != null && body.contains("<user-device-name>")) {
                    val start = body.indexOf("<user-device-name>") + 18
                    val end = body.indexOf("</user-device-name>")
                    if (end > start) tvName = body.substring(start, end)
                }
            } catch (e: Exception) {}
            return DiscoveredTv(ip, 8060, TvBrand.ROKU_ECP, "Roku ECP", tvName, false)
        }

        // Check Philips JointSpace (1925 / 1926)
        if (checkPort(ip, 1925) || checkPort(ip, 1926)) {
            return DiscoveredTv(ip, 1925, TvBrand.PHILIPS_JOINTSPACE, "Philips JointSpace", "Philips TV ($ip)", false)
        }

        // Check ADB Wi-Fi (5555)
        if (checkPort(ip, 5555)) {
            return DiscoveredTv(ip, 5555, TvBrand.ADB_WIFI, "ADB over Wi-Fi", "ADB TV ($ip)", false)
        }

        return null
    }

    private fun checkPort(ip: String, port: Int): Boolean {
        return try {
            val s = Socket()
            s.connect(InetSocketAddress(ip, port), 250)
            s.close()
            true
        } catch (e: Exception) {
            false
        }
    }
}
