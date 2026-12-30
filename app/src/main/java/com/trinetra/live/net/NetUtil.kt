package com.trinetra.live.net

import java.net.NetworkInterface

/** Local-link helpers. No external deps. */
object NetUtil {
    const val PORT = 8080

    /** Best-effort site-local IPv4 (hotspot/Wi-Fi). Returns "0.0.0.0" if none. */
    fun localIpv4(): String {
        try {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return "0.0.0.0"
            var fallback: String? = null
            for (nif in ifaces.asSequence()) {
                if (!nif.isUp || nif.isLoopback) continue
                for (addr in nif.inetAddresses.asSequence()) {
                    if (addr.isLoopbackAddress) continue
                    val host = addr.hostAddress ?: continue
                    if (host.contains(':')) continue // skip IPv6
                    if (addr.isSiteLocalAddress) return host
                    if (fallback == null) fallback = host
                }
            }
            return fallback ?: "0.0.0.0"
        } catch (e: Exception) {
            return "0.0.0.0"
        }
    }
}
