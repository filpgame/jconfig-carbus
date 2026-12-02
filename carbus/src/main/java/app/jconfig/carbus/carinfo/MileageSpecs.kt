package app.jconfig.carbus.carinfo

import com.desaysv.ivi.extra.project.carinfo.NewEnergyID
import com.desaysv.ivi.extra.project.carinfo.ReadOnlyID

private fun counterOrNull(values: IntArray): Long? =
    if (CarItemBytes.isAllOnes(values)) null else CarItemBytes.allBytesBe(values)

/**
 * The car's own trip meter on `READONLY_INFO / 28` (`ID_TRIP`): every byte big-endian, in
 * tenths of a km. All bytes `0xff` is "no value". The reference app sums its deltas for trip
 * distance; jconfig's trips use the odometer counters instead. Not yet confirmed on the car: on
 * 2026-11-20 it read all `0xff` in ACC/ON before the car had been READY and `[0, 0, 0, 0]`
 * afterwards, and the Jaecoo 7 has no trip meter on its cluster to compare with.
 */
object TripDistanceSpec {
    const val MODULE = VDEventCarInfo.MODULE_READONLY_INFO
    const val ITEM = ReadOnlyID.ID_TRIP
    private const val TENTHS_PER_KM = 10.0

    /** Km, or `null` for a missing or "no value" reading. */
    fun kmOrNull(values: IntArray): Double? = counterOrNull(values)?.let { it / TENTHS_PER_KM }
}

/**
 * Lifetime electric km on `NEW_ENERGY / 54` (`ID_EV_MILEAGE`): every byte big-endian, in km.
 * A trip's electric km is the delta between two readings. Confirmed on the car on 2026-11-20:
 * `[0, 0, 62, 6]` decoded to 15 878 km, the electric km the car's own screen shows, and with
 * [HevMileageSpec] it adds up to the odometer (36 229 km). Its growth while driving is not
 * observed yet.
 */
object EvMileageSpec {
    const val MODULE = VDEventCarInfo.MODULE_NEW_ENERGY
    const val ITEM = NewEnergyID.ID_EV_MILEAGE

    /** Km, or `null` for a missing or "no value" reading. */
    fun kmOrNull(values: IntArray): Long? = counterOrNull(values)
}

/**
 * Lifetime hybrid km on `NEW_ENERGY / 50` (`ID_HEV_MILEAGE`): every byte big-endian, in km.
 * Confirmed on the car on 2026-11-20: `[0, 0, 79, 127]` decoded to 20 351 km, as the car's own
 * screen shows; with [EvMileageSpec] it adds up to the odometer.
 */
object HevMileageSpec {
    const val MODULE = VDEventCarInfo.MODULE_NEW_ENERGY
    const val ITEM = NewEnergyID.ID_HEV_MILEAGE

    /** Km, or `null` for a missing or "no value" reading. */
    fun kmOrNull(values: IntArray): Long? = counterOrNull(values)
}

/**
 * Next service, `READONLY_INFO / 93` (`ID_ICMT_DISTANCE`, km left) and `/ 94`
 * (`ID_ICMT_DAY`, days left), every byte big-endian. The reference app trusts a value only
 * after it held for 20 km; that rule belongs to whoever shows it. Confirmed on the car on
 * 2026-11-20: `[15, 80]` and `[0, 234]` decoded to 3920 km and 234 days, as the cluster and the
 * car's settings show. In ACC/ON before the car had been READY they read `[3, 232]` and
 * `[0, 0]` (1000 km, 0 days), so a reader must not trust them before the first READY.
 */
object ServiceDueSpec {
    const val MODULE = VDEventCarInfo.MODULE_READONLY_INFO
    const val ITEM_DISTANCE = ReadOnlyID.ID_ICMT_DISTANCE
    const val ITEM_DAYS = ReadOnlyID.ID_ICMT_DAY
    private const val MAX_PLAUSIBLE_KM = 50_000L
    private const val MAX_PLAUSIBLE_DAYS = 1_500L
    private const val PRE_READY_KM = 1000L
    private const val PRE_READY_DAYS = 0L

    /** Km to the next service, or `null` for a missing or implausible reading. */
    fun kmOrNull(values: IntArray): Long? =
        counterOrNull(values)?.takeIf { it in 0..MAX_PLAUSIBLE_KM }

    /** Days to the next service, or `null` for a missing or implausible reading. */
    fun daysOrNull(values: IntArray): Long? =
        counterOrNull(values)?.takeIf { it in 0..MAX_PLAUSIBLE_DAYS }

    /**
     * Whether [km] and [days] are the pair the car reports in ACC/ON before its first READY
     * (1000 km and 0 days, read on 2026-11-20), which is no reading at all.
     */
    fun isPreReadyDefault(km: Long?, days: Long?): Boolean =
        km == PRE_READY_KM && days == PRE_READY_DAYS
}
