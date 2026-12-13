package com.nathan.redecontrol

/** Um aparelho encontrado na rede local. */
data class Device(
    val ip: String,
    var mac: String = "",
    var hostname: String = "",
    var vendor: String = "",
    val openPorts: MutableList<Int> = mutableListOf(),
    val services: MutableList<String> = mutableListOf(),
    var isNew: Boolean = false
) {
    /** Tenta adivinhar o tipo do aparelho pelas portas abertas e fabricante. */
    val type: DeviceType
        get() = when {
            554 in openPorts || 2323 in openPorts -> DeviceType.CAMERA
            services.any { it.startsWith("Câmera") } -> DeviceType.CAMERA
            5555 in openPorts -> DeviceType.ANDROID
            9100 in openPorts -> DeviceType.PRINTER
            services.any { it.startsWith("Impressora") } -> DeviceType.PRINTER
            services.any { it.startsWith("Chromecast") } -> DeviceType.WEB
            vendor.contains("Espressif", true) -> DeviceType.IOT
            vendor.contains("Raspberry", true) -> DeviceType.COMPUTER
            22 in openPorts -> DeviceType.COMPUTER
            80 in openPorts || 8080 in openPorts || 443 in openPorts -> DeviceType.WEB
            else -> DeviceType.UNKNOWN
        }
}

enum class DeviceType { CAMERA, ANDROID, PRINTER, IOT, COMPUTER, WEB, UNKNOWN }
