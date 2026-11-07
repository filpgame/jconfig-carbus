package app.jconfig.carbus.carinfo

import kotlin.math.abs

/**
 * Trip and lifetime counters in [VDEventCarInfo.MODULE_READONLY_INFO], read with
 * [CarBus.getItemValues] because each one is a byte array, not a single int.
 *
 * Formats come from static analysis of the SOP6 firmware's own CAR_INFO producer and settings
 * consumer (2026-09-14). High static confidence; not yet compared with a drive on the car:
 * - **Counters** ([ITEM_GRAND_TOTAL_KM], [ITEM_SUM_FUEL], [ITEM_DISTANCE_AFTER_CLEAR],
 *   [ITEM_DISTANCE_AFTER_RUNNING]): 4 bytes, big-endian, unsigned. `0xFFFFFFFF` means
 *   unavailable. The odometer is whole km; the others are tenths (×0.1 L or ×0.1 km).
 * - **Average electric consumption** ([ITEM_POWER_AFTER_CLEAR], [ITEM_POWER_AFTER_RUNNING]):
 *   bytes 0-1 are a big-endian magnitude in tenths of kWh/100 km, byte 3 is the sign
 *   (0 positive, 1 negative). `0xFFFF` means unavailable.
 *
 * "After clear" counts since the driver last reset the trip computer; "after running"
 * counts since the current ignition cycle started.
 */
object ReadOnlyCounters {
    const val ITEM_SUM_FUEL = 24
    const val ITEM_DISTANCE_AFTER_CLEAR = 40
    const val ITEM_DISTANCE_AFTER_RUNNING = 49
    const val ITEM_GRAND_TOTAL_KM = 71
    const val ITEM_POWER_AFTER_CLEAR = 81
    const val ITEM_POWER_AFTER_RUNNING = 82

    const val TENTHS = 0.1
    private const val COUNTER_BYTES = 4
    private const val POWER_BYTES = 4
    private const val POWER_SIGN_INDEX = 3
    private const val BYTE_MASK = 0xff
    private const val POWER_UNAVAILABLE = 0xffff
    private const val COUNTER_UNAVAILABLE = 0xffffffffL
    private const val MAX_POWER_KWH_PER_100KM = 100.0

    /** Decodes a 4-byte counter times [scale], or `null` when short or unavailable. */
    fun decodeCounter(values: IntArray, scale: Double): Double? {
        if (values.size < COUNTER_BYTES) return null
        val raw = values.take(COUNTER_BYTES).fold(0L) { acc, value ->
            (acc shl Byte.SIZE_BITS) or (value.toLong() and BYTE_MASK.toLong())
        }
        return if (raw == COUNTER_UNAVAILABLE) null else raw * scale
    }

    /** Decodes an average consumption in kWh/100 km, or `null` when invalid or unavailable. */
    fun decodeAveragePower(values: IntArray): Double? {
        if (values.size < POWER_BYTES || values[POWER_SIGN_INDEX] !in 0..1) return null
        val magnitude = ((values[0] and BYTE_MASK) shl Byte.SIZE_BITS) or (values[1] and BYTE_MASK)
        if (magnitude == POWER_UNAVAILABLE) return null
        val sign = if (values[POWER_SIGN_INDEX] == 1) -1 else 1
        return (magnitude * TENTHS * sign).takeIf { abs(it) <= MAX_POWER_KWH_PER_100KM }
    }

    /** Odometer in km. */
    fun odometerKm(bus: CarBus): Double? = decodeCounter(read(bus, ITEM_GRAND_TOTAL_KM), 1.0)

    /** Fuel used in litres since the counter was last cleared by the car. */
    fun fuelL(bus: CarBus): Double? = decodeCounter(read(bus, ITEM_SUM_FUEL), TENTHS)

    /** Distance in km since the trip computer was cleared. */
    fun distanceAfterClearKm(bus: CarBus): Double? =
        decodeCounter(read(bus, ITEM_DISTANCE_AFTER_CLEAR), TENTHS)

    /** Distance in km in the current ignition cycle. */
    fun distanceAfterRunningKm(bus: CarBus): Double? =
        decodeCounter(read(bus, ITEM_DISTANCE_AFTER_RUNNING), TENTHS)

    /** Average electric consumption since the trip computer was cleared. */
    fun powerAfterClear(bus: CarBus): Double? =
        decodeAveragePower(read(bus, ITEM_POWER_AFTER_CLEAR))

    /** Average electric consumption in the current ignition cycle. */
    fun powerAfterRunning(bus: CarBus): Double? =
        decodeAveragePower(read(bus, ITEM_POWER_AFTER_RUNNING))

    private fun read(bus: CarBus, id: Int): IntArray =
        bus.getItemValues(VDEventCarInfo.MODULE_READONLY_INFO, id)
}
