package app.jconfig.carbus.carinfo

/**
 * 12 V battery reported by the intelligent battery sensor (IBS) on the
 * READONLY_INFO bus (module 327684).
 *
 * Voltage is item 110 (`ReadOnlyID.ID_IBS_VOLTAGE`), a two-element array
 * `[high, low]` decoded as `(high * 256 + low) / 1024 + 3` volts, the formula
 * the reference app 3.0.11.3 traces for the Jaecoo 7
 * (`PetModeTestController.traceIbs`). Read on-car 2026-10-17 as `[42, 13]`,
 * 13.51 V. The state of charge on item 85 (`ReadOnlyID.ID_IBS_SOC`) read 0
 * and is not used.
 */
object Battery12vSpec {
    const val ITEM_VOLTAGE = 110
    private const val VOLTAGE_ARRAY_SIZE = 2
    private const val HIGH_BYTE_FACTOR = 256
    private const val COUNTS_PER_VOLT = 1024.0
    private const val VOLTAGE_OFFSET = 3.0
    private const val UNAVAILABLE = 0xffff
    private const val MIN_PLAUSIBLE_VOLTS = 6.0
    private const val MAX_PLAUSIBLE_VOLTS = 20.0

    /** Volts, or `null` for a missing, sentinel or implausible reading. */
    fun toVolts(values: IntArray): Double? = values
        .takeIf { it.size == VOLTAGE_ARRAY_SIZE }
        ?.let { it[0] * HIGH_BYTE_FACTOR + it[1] }
        ?.takeIf { it != UNAVAILABLE }
        ?.let { it / COUNTS_PER_VOLT + VOLTAGE_OFFSET }
        ?.takeIf { it in MIN_PLAUSIBLE_VOLTS..MAX_PLAUSIBLE_VOLTS }
}
