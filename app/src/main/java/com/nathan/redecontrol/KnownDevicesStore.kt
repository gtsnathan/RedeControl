package com.nathan.redecontrol

import android.content.Context

/** Guarda os aparelhos já vistos (por MAC, ou IP se não houver MAC) para detectar novos. */
class KnownDevicesStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("redecontrol_known", Context.MODE_PRIVATE)

    private val key = "known_ids"

    fun idFor(dev: Device): String =
        if (dev.mac.isNotBlank()) dev.mac.uppercase() else dev.ip

    fun isKnown(id: String): Boolean =
        (prefs.getStringSet(key, emptySet()) ?: emptySet()).contains(id)

    fun markSeen(devices: List<Device>) {
        val cur = HashSet(prefs.getStringSet(key, emptySet()) ?: emptySet())
        devices.forEach { cur.add(idFor(it)) }
        prefs.edit().putStringSet(key, cur).apply()
    }

    /** Esvazia a lista de conhecidos (todos passam a contar como novos de novo). */
    fun reset() {
        prefs.edit().remove(key).apply()
    }
}
