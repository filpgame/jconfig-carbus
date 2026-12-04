package app.jconfig.carbus.carinfo

import com.desaysv.ivi.extra.project.carinfo.NewEnergyID
import com.desaysv.ivi.extra.project.carinfo.ReadOnlyID

/**
 * The power state on `READONLY_INFO / 13` (`ID_CAR_POWER_MODE`), a scalar. Read on the car: 2 in
 * ACC/ON before the powertrain is ready and 4 in READY (2026-11-20), 1 with the car off, charging,
 * the head unit and the cluster on (2026-11-21). Other values are not known and decode to `null`.
 */
object PowerStateSpec {
    const val MODULE = VDEventCarInfo.MODULE_READONLY_INFO
    const val ITEM = ReadOnlyID.ID_CAR_POWER_MODE
    private const val RAW_OFF = 1
    private const val RAW_ACC = 2
    private const val RAW_READY = 4

    fun decode(raw: Int?): PowerState? = when (raw) {
        RAW_OFF -> PowerState.OFF
        RAW_ACC -> PowerState.ACC
        RAW_READY -> PowerState.READY
        else -> null
    }
}

/**
 * The charging cable on `NEW_ENERGY / 26` (`ID_OBC_CC_CONNECT`), a scalar. Read on the car: 0
 * unplugged (2026-11-20), 1 plugged in and charging (2026-11-21). 2 and 3 are also taken as
 * plugged in; they have not been seen.
 */
object ChargePlugSpec {
    const val MODULE = VDEventCarInfo.MODULE_NEW_ENERGY
    const val ITEM = NewEnergyID.ID_OBC_CC_CONNECT
    private const val UNPLUGGED = 0
    private const val MAX_PLAUSIBLE = 3

    /** Whether a cable is plugged in, or `null` for a missing or implausible reading. */
    fun connectedOrNull(raw: Int?): Boolean? = when (raw) {
        null -> null
        UNPLUGGED -> false
        in 1..MAX_PLAUSIBLE -> true
        else -> null
    }
}
