package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.CarBus
import app.jconfig.carbus.carinfo.VDEventCarInfo

/**
 * The sunroof on [module]: [item] takes [openValue], [closeValue] or, on the T1J, [tiltValue].
 * The state is on `CAR_SETTING /` [stateItem]; decode it with [isOpen].
 */
data class SunroofEncoding(
    val item: Int,
    val openValue: Int,
    val closeValue: Int,
    val tiltValue: Int?,
    val stateItem: Int,
    val closedState: Int,
    val unavailableState: Int,
) {
    val module: Int get() = VDEventCarInfo.MODULE_VR

    /** The module of [stateItem]. */
    val stateModule: Int get() = VDEventCarInfo.MODULE_CAR_SETTING

    /** Whether [raw], read from [stateItem], is a sunroof that is not closed; `null` if unknown. */
    fun isOpen(raw: Int?): Boolean? =
        raw?.takeIf { it != unavailableState }?.let { it != closedState }
}

/**
 * The sunshade on [module]: [item] takes [openValue] or [closeValue]. **The T1EJ's close command
 * leaves a T1J sunshade half open.**
 *
 * The state is on `CAR_SETTING /` [stateItem]; decode it with [isOpen]. When a T1EJ reads it as
 * unavailable, its position companion, [positionItem], reads and takes [positionOpen] and
 * [positionClose] instead (unverified). The T1J has none.
 */
data class SunshadeEncoding(
    val item: Int,
    val openValue: Int,
    val closeValue: Int,
    val positionItem: Int?,
    val positionOpen: Int?,
    val positionClose: Int?,
    val stateItem: Int,
    val closedState: Int,
    val unavailableState: Int,
    val openStates: Set<Int>?,
) {
    val module: Int get() = VDEventCarInfo.MODULE_VR

    /** The module of [stateItem]. */
    val stateModule: Int get() = VDEventCarInfo.MODULE_CAR_SETTING

    /**
     * Whether [raw], read from [stateItem], is an open or half-open sunshade; `null` when the
     * state is unknown. With no [openStates] every reading but closed and unavailable is open.
     */
    fun isOpen(raw: Int?): Boolean? = when {
        raw == null || raw == unavailableState -> null
        raw == closedState -> false
        openStates == null || raw in openStates -> true
        else -> null
    }
}

/**
 * How to tell that the car stands still before a command that needs it. The T1J has no known
 * CarInfo speed, and an item a car lacks reads 0, so a "speed is 0" check always passes there.
 */
sealed interface MotionGate {
    /** Whether the car stands still; `null` for a failed read, which must count as moving. */
    fun isStationary(bus: CarBus): Boolean?

    /** T1EJ: the speed on [module] / [item] reads 0. */
    data class SpeedItem(val module: Int, val item: Int) : MotionGate {
        override fun isStationary(bus: CarBus): Boolean? =
            bus.getItemValueOrNull(module, item)?.let { it == 0 }
    }

    /** T1J: the gearbox on [module] / [item] reads one of [stationaryCodes], park or neutral. */
    data class GearItem(val module: Int, val item: Int, val stationaryCodes: Set<Int>) :
        MotionGate {
        override fun isStationary(bus: CarBus): Boolean? =
            bus.getItemValueOrNull(module, item)?.let { it in stationaryCodes }
    }
}
