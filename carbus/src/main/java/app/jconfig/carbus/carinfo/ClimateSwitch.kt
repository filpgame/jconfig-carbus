package app.jconfig.carbus.carinfo

/**
 * The on/off buttons of the head unit's climate panel, on [VDEventCarInfo.MODULE_HVAC]. All
 * are written 1 = on, 2 = off, and each reports its state with a code of its own. The panel
 * applies no gate to them. On most configurations the panel only ever writes 1 to [AUTO]:
 * automatic mode ends when the driver sets the fan by hand.
 *
 * Two of them read "on" as 0, which is also what an item the car lacks reads.
 */
enum class ClimateSwitch(val item: Int, private val onStatus: Int) {
    /** `ID_AC_WORKING`: the whole climate system (the panel's power button); on when 1. */
    POWER(18, onStatus = 1),

    /** `ID_AC_STATE`: the A/C compressor; on when 1. */
    AC(1, onStatus = 1),

    /** `ID_AC_AUTO_STATE`: automatic mode; on when 1. */
    AUTO(4, onStatus = 1),

    /** `ID_AC_CIRCULATION_MODE`: recirculating when 0, fresh air otherwise. */
    RECIRCULATION(8, onStatus = 0),

    /** `ID_AC_DUAL_MODE`: both zones follow the driver when 0, independent zones when 1. */
    SYNC(3, onStatus = 0);

    /** Whether [raw] read from [item] means "on"; null for a failed read. */
    fun isOn(raw: Int?): Boolean? = raw?.let { it == onStatus }

    fun command(on: Boolean): Int = if (on) 1 else 2
}
