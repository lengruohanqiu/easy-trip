package com.yangchengwei.easytrip.core.model

/**
 * Extensible transport mode. Built-in modes serialize to their legacy enum names (WALK, TAXI,
 * DRIVE, TRANSIT, ...), so existing rows in `route_legs` remain valid without a schema migration.
 * Custom modes serialize their label, speed and fixed overhead into the same string column.
 */
data class TransportMode(
    val key: String,
    val label: String,
    val speedMetersPerMinute: Double,
    val detourFactor: Double = 1.3,
    val overheadMinutes: Int = 0,
) {
    val isCustom: Boolean get() = key.startsWith(CUSTOM_PREFIX)

    val isSdkRouted: Boolean
        get() = when (key) {
            "WALK", "TAXI", "DRIVE", "TRANSIT", "RIDE" -> true
            else -> false
        }

    fun serialize(): String = if (isCustom) {
        listOf(
            key,
            label,
            speedMetersPerMinute.toString(),
            detourFactor.toString(),
            overheadMinutes.toString(),
        ).joinToString(FIELD_SEPARATOR) { it.safeField() }
    } else {
        key
    }

    companion object {
        const val CUSTOM_PREFIX = "CUSTOM:"
        private const val FIELD_SEPARATOR = "|"
        private const val MAX_CUSTOM_LABEL_LENGTH = 16

        val WALK = TransportMode("WALK", "步行", 75.0)
        val RIDE = TransportMode("RIDE", "骑行", 250.0, overheadMinutes = 2)
        val TRANSIT = TransportMode("TRANSIT", "公交", 330.0, overheadMinutes = 10)
        val DRIVE = TransportMode("DRIVE", "驾车", 500.0, overheadMinutes = 5)
        val TAXI = TransportMode("TAXI", "打车", 500.0, overheadMinutes = 5)
        val HIGH_SPEED_RAIL = TransportMode("HIGH_SPEED_RAIL", "高铁", 2_500.0, detourFactor = 1.15, overheadMinutes = 45)
        val FLIGHT = TransportMode("FLIGHT", "飞机", 12_000.0, detourFactor = 1.0, overheadMinutes = 180)

        val BUILT_IN: List<TransportMode> = listOf(
            WALK, RIDE, TRANSIT, DRIVE, TAXI, HIGH_SPEED_RAIL, FLIGHT,
        )

        private val BUILT_IN_BY_KEY: Map<String, TransportMode> = BUILT_IN.associateBy { it.key }

        fun custom(label: String, speedKmh: Double, overheadMinutes: Int): TransportMode {
            val cleanLabel = label.trim().safeField().take(MAX_CUSTOM_LABEL_LENGTH)
            require(cleanLabel.isNotEmpty()) { "交通方式名称不能为空" }
            require(speedKmh.isFinite() && speedKmh > 0.0 && speedKmh <= 2_000.0) { "速度需在 0–2000 km/h 之间" }
            require(overheadMinutes in 0..1_440) { "固定耗时需在 0–1440 分钟之间" }
            return TransportMode(
                key = CUSTOM_PREFIX + cleanLabel,
                label = cleanLabel,
                speedMetersPerMinute = speedKmh * 1_000.0 / 60.0,
                detourFactor = 1.2,
                overheadMinutes = overheadMinutes,
            )
        }

        fun deserialize(raw: String): TransportMode {
            BUILT_IN_BY_KEY[raw]?.let { return it }
            val parts = raw.split(FIELD_SEPARATOR, limit = 5)
            if (parts.size == 5 && parts[0].startsWith(CUSTOM_PREFIX)) {
                val speed = parts[2].toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 } ?: 250.0
                val detour = parts[3].toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 } ?: 1.2
                val overhead = parts[4].toIntOrNull()?.coerceIn(0, 1_440) ?: 0
                return TransportMode(parts[0], parts[1], speed, detour, overhead)
            }
            // Unknown legacy value: keep it visible and estimable instead of crashing on read.
            val safe = raw.safeField()
            return TransportMode(CUSTOM_PREFIX + safe, safe, 250.0)
        }

        private fun String.safeField(): String = replace(FIELD_SEPARATOR, " ").replace("\n", " ").replace("\r", " ")
    }
}
