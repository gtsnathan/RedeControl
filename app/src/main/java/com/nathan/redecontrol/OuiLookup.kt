package com.nathan.redecontrol

/**
 * Lookup offline de fabricante pelos 3 primeiros bytes do MAC (OUI).
 * Lista curta dos mais comuns — dá pra expandir baixando a base oficial do IEEE.
 */
object OuiLookup {
    private val map = mapOf(
        "A4:CF:12" to "Espressif (ESP32)",
        "24:0A:C4" to "Espressif (ESP32)",
        "7C:9E:BD" to "Espressif (ESP32)",
        "EC:FA:BC" to "Espressif (ESP32)",
        "DC:A6:32" to "Raspberry Pi",
        "B8:27:EB" to "Raspberry Pi",
        "E4:5F:01" to "Raspberry Pi",
        "F0:18:98" to "Apple",
        "A4:83:E7" to "Apple",
        "3C:06:30" to "Apple",
        "3C:5A:B4" to "Google",
        "00:1A:11" to "Google",
        "D8:0D:17" to "TP-Link",
        "50:C7:BF" to "TP-Link",
        "AC:84:C6" to "TP-Link",
        "AC:CF:5C" to "Samsung",
        "BC:14:85" to "Samsung",
        "28:6C:07" to "Xiaomi",
        "F8:A4:5F" to "Xiaomi",
        "64:09:80" to "Xiaomi",
        "C4:2F:90" to "Hikvision (câmera)",
        "44:19:B6" to "Hikvision (câmera)",
        "A0:FF:70" to "Dahua/Yoosee (câmera)",
        "3C:EF:8C" to "Dahua/Yoosee (câmera)"
    )

    fun vendorFor(mac: String): String {
        if (mac.isBlank()) return ""
        val key = mac.uppercase().replace("-", ":").split(":").take(3).joinToString(":")
        return map[key] ?: ""
    }
}
