package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.VDEventCarInfo

/**
 * One switch of the head-up display: [item] reads [readOn] while it is on and takes [writeOn] or
 * [writeOff]. Any other reading is off.
 */
data class HudSwitch(val item: Int, val readOn: Int, val writeOn: Int, val writeOff: Int) {
    /** Whether [raw] means the switch is on; `null` for a failed read. */
    fun isOn(raw: Int?): Boolean? = raw?.let { it == readOn }

    fun command(on: Boolean): Int = if (on) writeOn else writeOff
}

/**
 * The head-up display on [module]: the [display] itself, whether it shows [navigation], and
 * [interconnectItem], which takes guidance frames. The items are the same on both platforms and
 * the codes are not.
 */
data class HudEncoding(
    val display: HudSwitch,
    val navigation: HudSwitch,
    val interconnectItem: Int,
) {
    val module: Int get() = VDEventCarInfo.MODULE_HUD
}
