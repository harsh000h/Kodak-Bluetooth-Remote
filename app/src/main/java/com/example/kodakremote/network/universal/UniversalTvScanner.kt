package com.example.kodakremote.network.universal

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.concurrent.TimeUnit

class UniversalTvScanner(private val context: Context) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(300, TimeUnit.MILLISECONDS)
        .readTimeout(300, TimeUnit.MILLISECONDS)
        .build()

    suspend fun scan(): List<DiscoveredTv> = withContext(Dispatchers.IO) {
        val results = mutableListOf<DiscoveredTv>()
        val subnet = getLocalSubnetPrefix() ?: return@withContext results

        for (i in 1..254) {
            val ip = "$subnet.$i"

            if (checkPort(ip, 6467)) {
                results.add(DiscoveredTv(ip, 6467, TvBrand.ANDROID_TV, "Android TV Remote", "Android TV ($ip)", true))
                continue
            }

            if (checkPort(ip, 8001)) {
                var tvName = "Samsung TV ($ip)"
                try {
                    val req = Request.Builder().url("http://$ip:8001/api/v2/").build()
                    val resp = client.newCall(req).execute()
                    val body = resp.body?.string()
                    if (body != null && body.contains("name")) {
                        val json = org.json.JSONObject(body)
                        if (json.has("name")) tvName = json.getString("name")
                    }
                } catch (e: Exception) {}
                results.add(DiscoveredTv(ip, 8001, TvBrand.SAMSUNG_TIZEN, "Samsung Tizen", tvName, true))
                continue
            }

            if (checkPort(ip, 3000)) {
                results.add(DiscoveredTv(ip, 3000, TvBrand.LG_WEBOS, "LG WebOS", "LG Smart TV ($ip)", true))
                continue
            }

            if (checkPort(ip, 8060)) {
                var tvName = "Roku TV ($ip)"
                try {
                    val req = Request.Builder().url("http://$ip:8060/query/device-info").build()
                    val resp = client.newCall(req).execute()
                    val body = resp.body?.string()
                    if (body != null && body.contains("device-info")) {
                        if (body.contains("<user-device-name>")) {
                            val start = body.indexOf("<user-device-name>") + 18
                            val end = body.indexOf("</user-device-name>")
                            if (end > start) tvName = body.substring(start, end)
                        }
                    }
                } catch (e: Exception) {}
                results.add(DiscoveredTv(ip, 8060, TvBrand.ROKU_ECP, "Roku ECP", tvName, false))
                continue
            }

            if (checkPort(ip, 1925)) {
                results.add(DiscoveredTv(ip, 1925, TvBrand.PHILIPS_JOINTSPACE, "Philips JointSpace", "Philips TV ($ip)", false))
                continue
            }

            if (checkPort(ip, 5555)) {
                results.add(DiscoveredTv(ip, 5555, TvBrand.ADB_WIFI, "ADB over Wi-Fi", "ADB TV ($ip)", false))
            }
        }
        results.distinctBy { it.ip }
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

    private fun getLocalSubnetPrefix(): String? {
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
                            return hostAddress.substring(0, lastDot)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }
}
