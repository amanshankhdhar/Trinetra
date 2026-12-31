package com.trinetra.live.net

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper

/**
 * Phase 2 - Step 2: zero-dependency mDNS (NSD) advertise + scan.
 * Sender advertises its MJPEG port as _trinetra._tcp.; Director scans + resolves.
 * Pitfalls handled: single-resolve-at-a-time queue, MulticastLock, main-thread callbacks.
 */
object NsdConst {
    const val SERVICE_TYPE = "_trinetra._tcp."
}

/** Sender side: advertise this phone's camera server. */
class NsdAdvertiser(context: Context, private val name: String, private val portNo: Int) {
    private val nsd = context.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var registered = false

    /** Main-thread callback: registered service name, or "" on failure. */
    var onState: ((String) -> Unit)? = null

    private val listener = object : NsdManager.RegistrationListener {
        override fun onServiceRegistered(info: NsdServiceInfo) {
            registered = true
            main.post { onState?.invoke(info.serviceName ?: name) }
        }
        override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
            registered = false
            main.post { onState?.invoke("") }
        }
        override fun onServiceUnregistered(info: NsdServiceInfo) { registered = false }
        override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
    }

    fun start() {
        try {
            val info = NsdServiceInfo().apply {
                serviceName = name
                serviceType = NsdConst.SERVICE_TYPE
                port = portNo
            }
            nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (e: Exception) {
            main.post { onState?.invoke("") }
        }
    }

    fun stop() {
        if (registered) try { nsd.unregisterService(listener) } catch (_: Exception) {}
        registered = false
    }
}

/** Director side: scan for Trinetra cameras, resolve host:port one at a time. */
class NsdScanner(context: Context) {
    private val app = context.applicationContext
    private val nsd = app.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val main = Handler(Looper.getMainLooper())
    private val queue = ArrayDeque<NsdServiceInfo>()
    @Volatile private var resolving = false
    @Volatile private var discovering = false
    private var lock: WifiManager.MulticastLock? = null

    var onFound: ((name: String, host: String, port: Int) -> Unit)? = null
    var onLost: ((name: String) -> Unit)? = null
    var onScanState: ((Boolean) -> Unit)? = null

    private val resolveListener = object : NsdManager.ResolveListener {
        override fun onServiceResolved(info: NsdServiceInfo) {
            val host = info.host?.hostAddress
            val n = info.serviceName ?: ""
            val p = info.port
            if (host != null && !host.contains(':')) main.post { onFound?.invoke(n, host, p) }
            resolving = false
            nextResolve()
        }
        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
            resolving = false
            nextResolve()
        }
    }

    private val discoveryListener = object : NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(regType: String) {
            discovering = true
            main.post { onScanState?.invoke(true) }
        }
        override fun onServiceFound(info: NsdServiceInfo) {
            if (info.serviceType?.contains("_trinetra") == true) enqueue(info)
        }
        override fun onServiceLost(info: NsdServiceInfo) {
            val n = info.serviceName ?: return
            main.post { onLost?.invoke(n) }
        }
        override fun onDiscoveryStopped(serviceType: String) {
            discovering = false
            main.post { onScanState?.invoke(false) }
        }
        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
            discovering = false
            main.post { onScanState?.invoke(false) }
            try { nsd.stopServiceDiscovery(this) } catch (_: Exception) {}
        }
        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
            try { nsd.stopServiceDiscovery(this) } catch (_: Exception) {}
        }
    }

    fun start() {
        if (discovering) return
        try {
            val wifi = app.getSystemService(Context.WIFI_SERVICE) as WifiManager
            lock = wifi.createMulticastLock("trinetra_nsd").apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {}
        try {
            nsd.discoverServices(NsdConst.SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        } catch (e: Exception) {
            main.post { onScanState?.invoke(false) }
        }
    }

    fun stop() {
        if (discovering) try { nsd.stopServiceDiscovery(discoveryListener) } catch (_: Exception) {}
        discovering = false
        synchronized(queue) { queue.clear() }
        try { lock?.release() } catch (_: Exception) {}
        lock = null
        main.post { onScanState?.invoke(false) }
    }

    private fun enqueue(info: NsdServiceInfo) {
        synchronized(queue) { queue.add(info) }
        nextResolve()
    }

    private fun nextResolve() {
        val next: NsdServiceInfo = synchronized(queue) {
            if (resolving || queue.isEmpty()) return
            resolving = true
            queue.removeFirst()
        }
        try { nsd.resolveService(next, resolveListener) }
        catch (e: Exception) { resolving = false }
    }
}
