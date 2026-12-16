package com.example.kodakremote.network.universal

object NetworkValidator {
    fun isAllowedTvAddress(host: String): Boolean {
        if (host.isBlank()) return false
        // Reject schemes, paths, queries, ports, or spaces
        if (host.contains("://") || host.contains("/") || host.contains("?") || host.contains(" ") || host.contains(":")) {
            // Allow IPv6 with brackets e.g. [fe80::1]
            if (!host.startsWith("[") || !host.endsWith("]")) {
                return false
            }
        }

        val cleanHost = host.trim('[', ']')

        // Check IPv4
        val parts = cleanHost.split(".")
        if (parts.size == 4) {
            val octets = mutableListOf<Int>()
            for (p in parts) {
                val num = p.toIntOrNull() ?: return false
                if (num !in 0..255) return false
                octets.add(num)
            }
            val o1 = octets[0]
            val o2 = octets[1]

            // Reject 0.0.0.0, loopback (127.x), broadcast (255.x), multicast (224-239)
            if (o1 == 0) return false
            if (o1 == 127) return false
            if (o1 >= 224) return false

            // Allow private/local ranges:
            // 10.0.0.0/8
            if (o1 == 10) return true
            // 172.16.0.0/12 (172.16.0.0 - 172.31.255.255)
            if (o1 == 172 && o2 in 16..31) return true
            // 192.168.0.0/16
            if (o1 == 192 && o2 == 168) return true
            // 169.254.0.0/16 (Link-local)
            if (o1 == 169 && o2 == 254) return true

            return false
        }

        // Check IPv6 (link-local, ULA)
        if (cleanHost.contains(":")) {
            if (cleanHost.startsWith("fe80", ignoreCase = true) ||
                cleanHost.startsWith("fc", ignoreCase = true) ||
                cleanHost.startsWith("fd", ignoreCase = true)) {
                return true
            }
        }

        return false
    }
}
