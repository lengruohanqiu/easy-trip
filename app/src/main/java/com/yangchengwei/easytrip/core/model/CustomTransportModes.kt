package com.yangchengwei.easytrip.core.model

import android.content.Context

/** Persists user-defined transport mode presets for quick selection in the route editor. */
object CustomTransportModes {
    private const val PREF_NAME = "easytrip_custom_transport_modes"
    private const val KEY_MODES = "serialized_modes"
    private const val MAX_MODES = 12

    fun load(context: Context): List<TransportMode> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_MODES, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split("\n").filter { it.isNotBlank() }.mapNotNull { line ->
            runCatching { TransportMode.deserialize(line) }.getOrNull()
                ?.takeIf { it.isCustom }
        }.distinctBy { it.key }
    }

    fun add(context: Context, mode: TransportMode) {
        require(mode.isCustom)
        val updated = (load(context) + mode).distinctBy { it.key }.take(MAX_MODES)
        save(context, updated)
    }

    fun remove(context: Context, mode: TransportMode) {
        save(context, load(context).filterNot { it.key == mode.key })
    }

    private fun save(context: Context, modes: List<TransportMode>) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODES, modes.joinToString("\n") { it.serialize() })
            .apply()
    }
}
