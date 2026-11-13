package app.jconfig.carbus.carinfo

/**
 * Bounds of the HVAC blower level, read and written on `HVAC / 12` (`ID_AC_BLOW_SPEED_LEVEL`).
 * The head unit's own climate panel writes the level there. `ID_AC_SET_BLOW_LEVEL` (77) is
 * accepted as well but no stock app writes it, and a write there is the prime suspect for the
 * car raising its full-screen climate panel. Reading below [MIN] means the AC is off; a
 * down-step from [MIN] turns it off rather than writing level 0.
 */
object FanSpec {
    /** `ID_AC_BLOW_SPEED_LEVEL`: read the blower level here. */
    const val ITEM_READ = 12

    /** Where the stock climate panel writes the blower level: the same item it is read from. */
    const val ITEM_WRITE = 12

    const val MIN = 1
    const val MAX = 10
}
