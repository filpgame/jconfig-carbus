package app.jconfig.carbus.carinfo

/**
 * [VDEventCarInfo.MODULE_HUD] items, mirroring the vendored `HUDID`.
 *
 * Reads and writes use different encodings: a read reports [READ_ON] when the
 * item is enabled, while a write takes [WRITE_ON] / [WRITE_OFF]. Neither encoding
 * is verified on the car yet.
 */
object HudIds {
    const val ITEM_DISPLAY = 0
    const val ITEM_NAVIGATION = 11
    const val ITEM_INTERCONNECT = 200
    const val READ_ON = 1
    const val WRITE_ON = 2
    const val WRITE_OFF = 1
}
