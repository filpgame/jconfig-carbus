package app.jconfig.carbus.carinfo

import com.desaysv.ivi.extra.project.carinfo.NewEnergyID
import com.desaysv.ivi.extra.project.carinfo.ReadOnlyID

private const val MAX_PLAUSIBLE_RANGE_KM = 5000

private fun rangeKm(values: IntArray): Int? =
    CarItemBytes.firstWordBe(values)?.takeIf { it in 0..MAX_PLAUSIBLE_RANGE_KM }

/**
 * Driver-facing state of charge on `NEW_ENERGY / 44` (`ID_DISPLAY_SOC`): the first two bytes
 * big-endian, in hundredths of a percent. The scalar read returned only the high byte, 34,
 * while the cluster showed 87 % ((34 × 256 + low) / 100 ≈ 87.0). Confirmed on the car on
 * 2026-11-20: `[4, 68]` decoded to 10.92 % with the cluster at 11 %.
 */
object DisplaySocSpec {
    const val MODULE = VDEventCarInfo.MODULE_NEW_ENERGY
    const val ITEM = NewEnergyID.ID_DISPLAY_SOC
    private const val HUNDREDTHS_PER_PERCENT = 100.0
    private const val MAX_HUNDREDTHS = 10_000

    /** Percent in 0.0..100.0, or `null` for a missing or out-of-range reading. */
    fun percentOrNull(values: IntArray): Double? = values
        .takeIf { it.size >= 2 }
        ?.let(CarItemBytes::firstWordBe)
        ?.takeIf { it in 0..MAX_HUNDREDTHS }
        ?.let { it / HUNDREDTHS_PER_PERCENT }
}

/**
 * Fuel range on `READONLY_INFO / 72` (`ID_ENDURANCE_KM`): the first two bytes big-endian, in
 * km. The scalar read returns only the high byte. Confirmed on the car on 2026-11-20: `[2, 202]`
 * decoded to 714 km with the cluster at 714 km. In ACC/ON before the car had been READY that
 * day it read `[240, 0]` (0xF000), and again with the car off and charging while the cluster
 * showed "--- km" (2026-11-21): the car's "no value", which the plausibility range turns into
 * `null`.
 */
object FuelRangeSpec {
    const val MODULE = VDEventCarInfo.MODULE_READONLY_INFO
    const val ITEM = ReadOnlyID.ID_ENDURANCE_KM

    /** Km in 0..5000, or `null` for a missing or implausible reading. */
    fun kmOrNull(values: IntArray): Int? = rangeKm(values)
}

/**
 * Electric range on `NEW_ENERGY / 42` (`ID_DISPLAY_MILEAGE`): the first two bytes big-endian,
 * in km. Confirmed on the car on 2026-11-21: `[0, 44]` decoded to 44 km with the cluster at
 * 44 km (little-endian would be 11 264 km). On 2026-11-20 it read 0 km with the cluster at 0 km.
 */
object EvRangeSpec {
    const val MODULE = VDEventCarInfo.MODULE_NEW_ENERGY
    const val ITEM = NewEnergyID.ID_DISPLAY_MILEAGE

    /** Km in 0..5000, or `null` for a missing or implausible reading. */
    fun kmOrNull(values: IntArray): Int? = rangeKm(values)
}

/**
 * Total range on `READONLY_INFO / 120` (`ID_TOTAL_RANGE`): the first two bytes big-endian, in
 * km. On the Jaecoo 7 PHEV (2026-11-20) it read `[0, 0]` in every state while the fuel range was
 * 714 km, and the cluster shows no total range: not usable on that car.
 */
object TotalRangeSpec {
    const val MODULE = VDEventCarInfo.MODULE_READONLY_INFO
    const val ITEM = ReadOnlyID.ID_TOTAL_RANGE

    /** Km in 0..5000, or `null` for a missing or implausible reading. */
    fun kmOrNull(values: IntArray): Int? = rangeKm(values)
}
