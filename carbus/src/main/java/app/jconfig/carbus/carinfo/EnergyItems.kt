package app.jconfig.carbus.carinfo

/**
 * Regeneration level, [NewEnergyIds.ITEM_ENERGY_RECYCLE_LEVEL]. Write [command]; status
 * codes read back inverted (see [fromStatus]). Safe to change while driving: the head unit's
 * own settings does it without a gear or speed check.
 */
enum class RegenLevel(val command: Int) {
    LOW(1), MEDIUM(2), HIGH(3);

    companion object {
        /** 0 = high, 1 = medium, any other value = low; 255 or a failed read = unknown. */
        fun fromStatus(status: Int?): RegenLevel? = when (status) {
            null, UNAVAILABLE -> null
            0 -> HIGH
            1 -> MEDIUM
            else -> LOW
        }
    }
}

/**
 * Battery management mode, [NewEnergyIds.ITEM_SOC_MANAGER_TYPE]. Only [FORCED] uses the hold
 * target [NewEnergyIds.ITEM_SOC_TARGET].
 */
enum class BatteryMode(val command: Int) {
    INITIAL(1), SMART(2), FORCED(4);

    companion object {
        /** 0 or 255 = initial, 1 = smart, 3 = forced; 2 (ignored by the stock UI) = unknown. */
        fun fromStatus(status: Int?): BatteryMode? = when (status) {
            0, UNAVAILABLE -> INITIAL
            1 -> SMART
            3 -> FORCED
            else -> null
        }
    }
}

/** Decoders for the range and fuel items, which arrive as byte arrays. */
object RangeCodec {
    private const val FUEL_RANGE_UNAVAILABLE = 0xF000
    private const val ELECTRIC_RANGE_UNAVAILABLE = 1023

    /** Two bytes, big-endian; null when the array is too short. Bytes may arrive signed. */
    fun be16(values: IntArray): Int? =
        if (values.size < 2) null else ((values[0] and 0xFF) shl 8) or (values[1] and 0xFF)

    /** [TelemetryIds.ITEM_RANGE_KM]: fuel range in km; `0xF000` and 0 mean unavailable. */
    fun fuelRangeKm(values: IntArray): Int? =
        be16(values)?.takeIf { it != FUEL_RANGE_UNAVAILABLE && it != 0 }

    /** [NewEnergyIds.ITEM_ELECTRIC_RANGE]: electric range in km; 1023 and above mean unavailable. */
    fun electricRangeKm(values: IntArray): Int? =
        be16(values)?.takeIf { it < ELECTRIC_RANGE_UNAVAILABLE }

    /**
     * [TelemetryIds.ITEM_FUEL_PERCENT]: fuel level %. No stock app reads it, so the encoding
     * is inferred from the car: with the tank around 40 to 50 % the first byte read 1, which
     * fits two bytes, big-endian, in tenths of a percent (0x01C2 = 45.0 %) and nothing else
     * tried. A one-byte payload, or the single read, is taken as a plain percentage.
     */
    fun fuelPercent(values: IntArray, single: Int?): Int? {
        val percent = if (values.size >= 2) (be16(values)!! + 5) / 10 else values.firstOrNull() ?: single
        return percent?.takeIf { it in 0..100 }
    }
}

private const val UNAVAILABLE = 255
