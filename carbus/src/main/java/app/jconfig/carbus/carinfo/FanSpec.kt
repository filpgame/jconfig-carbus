package app.jconfig.carbus.carinfo

/**
 * Bounds of the HVAC blower level (`HVAC / 12` read, `ID_AC_SET_BLOW_LEVEL` write).
 * Reading below [MIN] means the AC is off; a down-step from [MIN] turns it off
 * rather than writing level 0.
 */
object FanSpec {
    /** `ID_AC_BLOW_SPEED_LEVEL`: read the blower level here. */
    const val ITEM_READ = 12

    /** `ID_AC_SET_BLOW_LEVEL`: write the blower level here. */
    const val ITEM_WRITE = 77

    const val MIN = 1
    const val MAX = 10
}
