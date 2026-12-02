package app.jconfig.carbus.carinfo

import com.desaysv.ivi.extra.project.carinfo.ReadOnlyID

private const val NO_VALUE_WORD = 0xffff

/**
 * Regenerative power on `NEW_ENERGY / 108` (no vendored name): the first two bytes big-endian,
 * in tenths of a kW; `0xffff` is "no value". The reference app reads it as the power the car
 * recovers ("x0,1 kW"). Not yet confirmed on the car: parked in READY on 2026-11-20, with the
 * engine charging the battery, it read 2.7 to 3.7 kW while the state of charge climbed about
 * 0.3 points a minute, and 0 with the engine off. The car shows no such figure.
 */
object RegenPowerSpec {
    const val MODULE = VDEventCarInfo.MODULE_NEW_ENERGY
    const val ITEM = 108
    private const val TENTHS_PER_KW = 10.0

    /** kW, or `null` for a missing or "no value" reading. */
    fun kwOrNull(values: IntArray): Double? = values
        .takeIf { it.size >= 2 }
        ?.let(CarItemBytes::firstWordBe)
        ?.takeIf { it != NO_VALUE_WORD }
        ?.let { it / TENTHS_PER_KW }
}

/**
 * Engine speed on `READONLY_INFO / 62` (`ID_ENGINE_RPM`): the first two bytes big-endian, in
 * tens of rpm. With the engine running, a raw value in 1..79 has lost its high byte and gets
 * 256 back (the reference app's rule). Not yet confirmed on the car, which shows no rpm: on
 * 2026-11-20 it read `[0, 143]` and `[0, 94]` (1430 and 940 rpm) parked with the engine
 * charging the battery, and 0 with the engine off.
 */
object EngineRpmSpec {
    const val MODULE = VDEventCarInfo.MODULE_READONLY_INFO
    const val ITEM = ReadOnlyID.ID_ENGINE_RPM
    private const val RPM_PER_COUNT = 10
    private const val LOST_HIGH_BYTE = 256
    private const val MAX_LOST_HIGH_BYTE_RAW = 79
    private const val MAX_PLAUSIBLE_RPM = 9000

    /**
     * Rpm, or `null` for a missing, "no value" or implausible reading. [engineRunning] is
     * whether something else shows the engine turning (fuel flowing, an engine energy flow).
     */
    fun rpmOrNull(values: IntArray, engineRunning: Boolean): Int? {
        val raw = CarItemBytes.firstWordBe(values)?.takeIf { it in 0 until NO_VALUE_WORD }
            ?: return null
        val restored = if (engineRunning && raw in 1..MAX_LOST_HIGH_BYTE_RAW) {
            raw + LOST_HIGH_BYTE
        } else {
            raw
        }
        return (restored * RPM_PER_COUNT).takeIf { it <= MAX_PLAUSIBLE_RPM }
    }
}

/**
 * The speedometer reading on `READONLY_INFO / 119` (`ID_SPEED_GAUGE_DISPLAY`): the first two
 * bytes big-endian, in km/h, a few percent above the real speed like any speedometer. Not yet
 * confirmed on the car.
 */
object GaugeSpeedSpec {
    const val MODULE = VDEventCarInfo.MODULE_READONLY_INFO
    const val ITEM = ReadOnlyID.ID_SPEED_GAUGE_DISPLAY
    private const val MAX_PLAUSIBLE_KMH = 300

    /** Km/h, or `null` for a missing, "no value" or implausible reading. */
    fun kmhOrNull(values: IntArray): Int? =
        CarItemBytes.firstWordBe(values)?.takeIf { it in 0..MAX_PLAUSIBLE_KMH }
}

/**
 * Cluster warnings on `METER_MALFUNCTION` (module 327697), items 0..31: each item is a 16-bit
 * little-endian bit field and bit `b` of item `i` is warning code `i × 16 + b`. The meaning of
 * each code is not known yet. Not yet confirmed on the car: on 2026-11-20 it reported 126 with
 * the seat-belt and tyre-pressure warnings lit, 409 before the first READY and 463 and 464 at
 * that READY.
 */
object FaultCodesSpec {
    const val MODULE = VDEventCarInfo.MODULE_METER_MALFUNCTION
    const val ITEM_COUNT = 32
    private const val BITS_PER_ITEM = 16

    /** The warning codes [item] reports as set; empty for a missing reading. */
    fun codes(item: Int, values: IntArray): List<Int> {
        val bits = CarItemBytes.firstWordLe(values) ?: return emptyList()
        return (0 until BITS_PER_ITEM)
            .filter { bit -> bits and (1 shl bit) != 0 }
            .map { bit -> item * BITS_PER_ITEM + bit }
    }
}
