package app.jconfig.carbus.carinfo

/**
 * The HVAC blower level on [VDEventCarInfo.MODULE_HVAC]: read on item 12
 * (`ID_AC_BLOW_SPEED_LEVEL`), written on item 77 (`ID_AC_SET_BLOW_LEVEL`).
 *
 * The two are not interchangeable for writing. Item 12 is the control of the head unit's own
 * full-screen climate panel, which writes it only while it is showing, and a write there
 * from an app makes the car raise that panel (seen on the car on every fan change). Item 77
 * sits with the other "set from outside the panel" items (75..79, next to the dock's
 * temperature item, [CabinTempSpec.ITEM_WRITE]) and is the one to use from an app. Write one
 * level per command, each from a fresh read of [ITEM_READ].
 *
 * A reading below [MIN] means the climate system is off. Level 0 is not a command: switch
 * off with [ClimateSwitch.POWER] instead.
 */
object FanSpec {
    /** `ID_AC_BLOW_SPEED_LEVEL`: read the blower level here. Never write it from an app. */
    const val ITEM_READ = 12

    /**
     * `ID_AC_SET_BLOW_LEVEL`: write the blower level here. Expected not to raise the panel
     * when sent one level at a time; not yet checked on a car in that form.
     */
    const val ITEM_WRITE = 77

    const val MIN = 1
    const val MAX = 10
}
