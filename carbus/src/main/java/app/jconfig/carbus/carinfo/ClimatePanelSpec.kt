package app.jconfig.carbus.carinfo

/**
 * The head unit's own climate panel, on [VDEventCarInfo.MODULE_HVAC]. The panel is a system
 * window that opens whenever the car sets bit 0 of [ITEM_DISPLAY_ACTIVE], and the car can set
 * it in answer to a climate write from an app. The stock apps open and close the panel by
 * writing this same item, so an app that changed a value can ask for it to close again.
 */
object ClimatePanelSpec {
    /** `ID_AC_DISPLAY_ACTIVE`: bit 0 = main panel showing. */
    const val ITEM_DISPLAY_ACTIVE = 9

    /** Written to [ITEM_DISPLAY_ACTIVE] to close the panel (1 opens it). */
    const val COMMAND_CLOSE = 2

    /** Whether [raw] read from [ITEM_DISPLAY_ACTIVE] says the main panel is up. */
    fun isShowing(raw: Int?): Boolean = raw != null && raw and 1 == 1
}
