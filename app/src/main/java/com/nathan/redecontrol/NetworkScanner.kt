package com.nathan.redecontrol

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

/** Motor de varredura da rede local (/24). */
class NetworkScanner {

    // Portas que dizem muito sobre o tipo de aparelho e sobre o que dá pra controlar.
    private val probePorts = listOf(22, 80, 443, 554, 2323, 5555, 8080, 9100)

    /** Descobre a sub-rede atual a partir do IP do próprio aparelho. Ex: "192.168.1". */
    fun localSubnet(): String? {
        runCatching {
            NetworkInterface.getNetworkInterfaces().toList().forEach { nif ->
                if (!nif.isUp || nif.isLoopback) return@forEach
                nif.inetAddresses.toList().forEach { addr ->
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: return@forEach
                        if (ip.startsWith("192.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            return ip.substringBeforeLast(".")
                        }
                    }
                }
            }
        }
        return null
    }

    /**
     * Varre todos os hosts de [subnet].1 a .254 em paralelo.
     * [onFound] é chamado (na thread Main) a cada aparelho vivo encontrado.
     */
    suspend fun scan(
        subnet: String,
        onFound: suspend (Device) -> Unit
    ): List<Device> = withContext(Dispatchers.IO) {
        val found = mutableListOf<Device>()
        val jobs = (1..254).map { host ->
            async {
                val ip = "$subnet.$host"
                val reachable = runCatching {
                    InetAddress.getByName(ip).isReachable(600)
                }.getOrDefault(false)
                if (!reachable) return@async null

                val dev = Device(ip)
                val canonical = runCatching {
                    InetAddress.getByName(ip).canonicalHostName
                }.getOrDefault(ip)
                dev.hostname = if (canonical != ip) canonical else ""
                scanPorts(dev)

                synchronized(found) { found.add(dev) }
                withContext(Dispatchers.Main) { onFound(dev) }
                dev
            }
        }
        jobs.awaitAll()
        enrichWithArp(found)
        found.sortedBy { it.ip.substringAfterLast(".").toIntOrNull() ?: 0 }
    }

    private suspend fun scanPorts(dev: Device) = coroutineScope {
        probePorts.map { port ->
            async(Dispatchers.IO) {
                val open = runCatching {
                    Socket().use { s ->
                        s.connect(InetSocketAddress(dev.ip, port), 350)
                        true
                    }
                }.getOrDefault(false)
                if (open) synchronized(dev.openPorts) { dev.openPorts.add(port) }
            }
        }.awaitAll()
        synchronized(dev.openPorts) { dev.openPorts.sort() }
    }

    /**
     * Preenche o MAC lendo a tabela ARP do kernel (/proc/net/arp).
     * No Android 10+ isso pode vir restrito — por isso é "best effort".
     */
    private fun enrichWithArp(devices: List<Device>) {
        runCatching {
            BufferedReader(FileReader(File("/proc/net/arp"))).useLines { lines ->
                lines.drop(1).forEach { line ->
                    val p = line.split(Regex("\\s+")).filter { it.isNotBlank() }
                    if (p.size >= 4) {
                        val ip = p[0]
                        val mac = p[3]
                        if (mac != "00:00:00:00:00:00") {
                            devices.find { it.ip == ip }?.let {
                                it.mac = mac
                                it.vendor = OuiLookup.vendorFor(mac)
                            }
                        }
                    }
                }
            }
        }
    }
}
