package com.nathan.redecontrol

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

data class MdnsService(val name: String, val type: String, val host: String?, val port: Int)

/** Descoberta de serviços por mDNS (Bonjour/zeroconf) usando NsdManager. */
class MdnsDiscovery(context: Context) {

    private val nsd = context.applicationContext
        .getSystemService(Context.NSD_SERVICE) as NsdManager

    private val serviceTypes = listOf(
        "_http._tcp.", "_rtsp._tcp.", "_ipp._tcp.", "_printer._tcp.",
        "_googlecast._tcp.", "_workstation._tcp.", "_ssh._tcp."
    )

    // resolveService() atende um pedido por vez de forma confiável -> serializa.
    private val resolveMutex = Mutex()

    suspend fun discover(durationMs: Long = 4000): List<MdnsService> = coroutineScope {
        val results = java.util.Collections.synchronizedList(mutableListOf<MdnsService>())
        val listeners = mutableListOf<NsdManager.DiscoveryListener>()

        serviceTypes.forEach { type ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onStartDiscoveryFailed(s: String?, e: Int) {}
                override fun onStopDiscoveryFailed(s: String?, e: Int) {}
                override fun onDiscoveryStarted(s: String?) {}
                override fun onDiscoveryStopped(s: String?) {}
                override fun onServiceLost(info: NsdServiceInfo?) {}
                override fun onServiceFound(info: NsdServiceInfo) {
                    launch {
                        resolve(info)?.let { results.add(it) }
                    }
                }
            }
            runCatching {
                nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener)
                listeners.add(listener)
            }
        }

        delay(durationMs)
        listeners.forEach { runCatching { nsd.stopServiceDiscovery(it) } }
        delay(600) // deixa os resolves em voo terminarem
        results.toList()
    }

    @Suppress("DEPRECATION")
    private suspend fun resolve(info: NsdServiceInfo): MdnsService? = resolveMutex.withLock {
        withTimeoutOrNull(2500) {
            suspendCoroutine { cont ->
                nsd.resolveService(info, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(si: NsdServiceInfo?, code: Int) {
                        runCatching { cont.resume(null) }
                    }
                    override fun onServiceResolved(si: NsdServiceInfo) {
                        runCatching {
                            cont.resume(
                                MdnsService(
                                    name = si.serviceName ?: "",
                                    type = si.serviceType ?: "",
                                    host = si.host?.hostAddress,
                                    port = si.port
                                )
                            )
                        }
                    }
                })
            }
        }
    }
}

/** Rótulo amigável para exibir o serviço no card. */
fun serviceLabel(s: MdnsService): String {
    val tipo = when {
        s.type.contains("rtsp", true) -> "Câmera"
        s.type.contains("printer", true) || s.type.contains("ipp", true) -> "Impressora"
        s.type.contains("googlecast", true) -> "Chromecast"
        s.type.contains("ssh", true) -> "SSH"
        s.type.contains("workstation", true) -> "PC"
        s.type.contains("http", true) -> "Web"
        else -> "Serviço"
    }
    return if (s.name.isNotBlank()) "$tipo: ${s.name}" else tipo
}
