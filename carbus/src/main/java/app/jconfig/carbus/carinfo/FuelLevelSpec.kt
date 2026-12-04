package app.jconfig.carbus.carinfo

/**
 * Fuel tank level on READONLY_INFO (module 327684) item 68
 * (`ReadOnlyID.ID_FUEL_PERCENT`): a two-element array `[high, low]` read as a
 * 16-bit count of tenths of a percent. Read on-car 2026-10-17 as `[0, 190]`
 * (19.0 %) while the cluster showed 11.7 L of a 60 L tank (19.5 %). The scalar
 * shortcut returns only `high`, so the card read 0 %. The bus does not report
 * the tank size, so litres come from the capacity the driver enters in
 * Settings.
 */
object FuelLevelSpec {
    const val ITEM_PERCENT = 68
    private const val PERCENT_ARRAY_SIZE = 2
    private const val HIGH_BYTE_FACTOR = 256
    private const val TENTHS_PER_PERCENT = 10.0
    private const val MAX_TENTHS = 1000
    private const val MAX_PERCENT = 100.0
    private const val MIN_TANK_CAPACITY_L = 20
    private const val MAX_TANK_CAPACITY_L = 150
    val TANK_CAPACITY_RANGE_L = MIN_TANK_CAPACITY_L..MAX_TANK_CAPACITY_L

    /** Percent in 0.0..100.0, or `null` for a missing, sentinel or out-of-range reading. */
    fun percentOrNull(values: IntArray): Double? = values
        .takeIf { it.size == PERCENT_ARRAY_SIZE }
        ?.let { it[0] * HIGH_BYTE_FACTOR + it[1] }
        ?.takeIf { it in 0..MAX_TENTHS }
        ?.let { it / TENTHS_PER_PERCENT }

    /** Whole litres in [TANK_CAPACITY_RANGE_L] typed by the driver, else `null`. */
    fun parseCapacityL(text: String): Int? =
        text.trim().toIntOrNull()?.takeIf { it in TANK_CAPACITY_RANGE_L }

    /** Litres left, or `null` without a level or a valid tank capacity. */
    fun litres(percent: Double?, capacityL: Int?): Double? =
        if (percent == null || capacityL == null || capacityL !in TANK_CAPACITY_RANGE_L) {
            null
        } else {
            percent * capacityL / MAX_PERCENT
        }
}
