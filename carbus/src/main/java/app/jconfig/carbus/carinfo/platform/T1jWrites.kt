package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.HudIds
import app.jconfig.carbus.carinfo.VDEventCarInfo

/**
 * Every CarInfo write a T1J car is known to take, with the values each item accepts: the
 * allowlist behind [CarProfile.allowsWrite] on that platform. Built from the firmware, not from a
 * car.
 *
 * It matches the item and the shape of the value, never the intent. A command that is valid here
 * and means something else than on the T1EJ (`CAR_SETTING / 200` = 1 switches a seat's climate
 * off, `HVAC / 1` = 1 switches the A/C off) passes.
 */
@Suppress("MagicNumber")
internal object T1jWrites {
    private const val CS = VDEventCarInfo.MODULE_CAR_SETTING
    private const val NE = VDEventCarInfo.MODULE_NEW_ENERGY
    private const val HUD = VDEventCarInfo.MODULE_HUD
    private const val HVAC = VDEventCarInfo.MODULE_HVAC
    private const val VR = VDEventCarInfo.MODULE_VR
    private const val HUD_FRAME_MAX = 64
    private val SWITCH = setOf(1, 2)
    private val BYTE = 0..0xff

    private val CLIMATE: Map<Pair<Int, Int>, Iterable<Int>> = mapOf(
        (HVAC to 1) to SWITCH,
        (HVAC to 4) to SWITCH,
        (HVAC to 6) to 0..4,
        (HVAC to 8) to SWITCH,
        (HVAC to 10) to 32..60,
        (HVAC to 12) to 0..7,
        (HVAC to 13) to 32..60,
        (HVAC to 18) to SWITCH,
        (HVAC to 80) to SWITCH,
        (HVAC to 91) to SWITCH,
        (CS to 160) to SWITCH,
        (CS to 200) to 1..7,
        (CS to 211) to 1..7,
        (CS to 237) to 1..4,
        (CS to 238) to 1..4,
    )

    private val BODY: Map<Pair<Int, Int>, Iterable<Int>> = mapOf(
        (VR to 123) to setOf(1, 11, 12),
        (VR to 124) to setOf(1, 11),
        (CS to 62) to SWITCH,
        (CS to 153) to SWITCH,
        (CS to 168) to setOf(1),
        (CS to 201) to 1..10,
        (CS to 218) to 1..10,
        (NE to 85) to SWITCH,
        (HUD to 0) to SWITCH,
        (HUD to 11) to SWITCH,
    )

    private val DRIVER_ASSIST: Map<Pair<Int, Int>, Iterable<Int>> =
        listOf(37, 56, 107, 108, 110, 111, 112, 113, 195).associate { (CS to it) to SWITCH } +
            mapOf((CS to 152) to 0..1)

    private val DRIVE: Map<Pair<Int, Int>, Iterable<Int>> = mapOf(
        (NE to 0) to 1..6,
        (NE to 4) to 0..2,
        (NE to 11) to setOf(1, 2, 4),
        (NE to 38) to SWITCH,
        (NE to 70) to 1..3,
        (NE to 71) to SWITCH,
    )

    private val SINGLE_VALUES = CLIMATE + BODY + DRIVER_ASSIST + DRIVE

    /** Whether the T1J takes a write of [values] to [module] / [item]. */
    fun allows(module: Int, item: Int, values: IntArray): Boolean =
        if (module == HUD && item == HudIds.ITEM_INTERCONNECT) {
            values.size in 1..HUD_FRAME_MAX && values.all { it in BYTE }
        } else {
            values.size == 1 && SINGLE_VALUES[module to item]?.contains(values[0]) == true
        }
}
