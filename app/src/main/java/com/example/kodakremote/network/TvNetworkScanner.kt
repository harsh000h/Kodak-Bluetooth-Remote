package com.example.kodakremote.network

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

class TvNetworkScanner(private val context: Context) {

    suspend fun scan(): List<DiscoveredTv> = withContext(Dispatchers.IO) {
        val results = mutableListOf<DiscoveredTv>()
        val subnet = getLocalSubnetPrefix() ?: return@withContext results

        for (i in 1..254) {
            val ip = "$subnet.$i"
            try {
                val sock = Socket()
                sock.connect(InetSocketAddress(ip, 6467), 200)
                sock.close()
                results.add(DiscoveredTv(ip, 6467, "Android TV ($ip)", "AndroidTVRemote"))
            } catch (e: Exception) {
                try {
                    val sock = Socket()
                    sock.connect(InetSocketAddress(ip, 5555), 200)
                    sock.close()
                    results.add(DiscoveredTv(ip, 5555, "ADB TV ($ip)", "ADB"))
                } catch (ex: Exception) {}
            }
        }
        results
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
