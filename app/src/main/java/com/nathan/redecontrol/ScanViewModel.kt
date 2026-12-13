package com.nathan.redecontrol

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class ScanViewModel(app: Application) : AndroidViewModel(app) {

    private val scanner = NetworkScanner()
    private val mdns = MdnsDiscovery(app)
    private val store = KnownDevicesStore(app)

    var devices by mutableStateOf<List<Device>>(emptyList())
        private set
    var scanning by mutableStateOf(false)
        private set
    var subnet by mutableStateOf<String?>(null)
        private set
    var newCount by mutableStateOf(0)
        private set

    private fun ipKey(d: Device) = d.ip.substringAfterLast(".").toIntOrNull() ?: 0

    fun start() {
        if (scanning) return
        viewModelScope.launch {
            scanning = true
            devices = emptyList()
            newCount = 0

            val sub = scanner.localSubnet()
            subnet = sub
            if (sub != null) {
                // 1) varredura por ping + portas (incremental na tela)
                scanner.scan(sub) { dev ->
                    devices = (devices + dev).sortedBy { ipKey(it) }
                }

                // 2) enriquece com mDNS (nomes de serviço)
                val services = runCatching { mdns.discover() }.getOrDefault(emptyList())
                services.forEach { s ->
                    val host = s.host ?: return@forEach
                    devices.find { it.ip == host }?.let { d ->
                        val label = serviceLabel(s)
                        if (!d.services.contains(label)) d.services.add(label)
                    }
                }

                // 3) marca aparelhos novos (nunca vistos antes)
                var n = 0
                devices.forEach { d ->
                    if (!store.isKnown(store.idFor(d))) {
                        d.isNew = true
                        n++
                    }
                }
                store.markSeen(devices)
                newCount = n

                // força recomposição lendo os campos atualizados (services/isNew)
                devices = ArrayList(devices)
            }
            scanning = false
        }
    }

    fun resetKnown() {
        store.reset()
    }
}
