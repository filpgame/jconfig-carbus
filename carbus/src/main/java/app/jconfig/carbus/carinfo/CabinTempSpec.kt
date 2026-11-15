package app.jconfig.carbus.carinfo

/**
 * Driver cabin temperature on [VDEventCarInfo.MODULE_HVAC]: read item 10, write item 76
 * (`ID_AC_DRIVER_SET_TEMPERATURE`). The panel range is [MIN]..[MAX] °C; [LOW] and [HIGH] are
 * the LO and HI sentinels one step outside it, and a raw 0 reads as LO.
 */
object CabinTempSpec {
    /** `ID_AC_TEMPERATURE_DRIVER`: read the driver temperature here. */
    const val ITEM_READ = 10

    /** `ID_AC_DRIVER_SET_TEMPERATURE`: write the driver temperature here (raw = °C − 15). */
    const val ITEM_WRITE = 76

    const val MIN = 16
    const val MAX = 30
    const val STEP = 1
    const val LOW = MIN - STEP
    const val HIGH = MAX + STEP

    /**
     * The vendor's raw HVAC bus value (module 327690: id 10 read / id 76
     * write) is offset from actual Celsius by this constant. Confirmed on-car by correlating three native climate-panel
     * readings against the raw bus value: 23°C/raw 8, 27°C/raw 12, 19°C/raw
     * 4 — all give `celsius - raw == 15`.
     */
    const val RAW_OFFSET = 15

    fun toCelsius(raw: Int): Int = raw + RAW_OFFSET
    fun toRaw(celsius: Int): Int = celsius - RAW_OFFSET

    fun isValid(value: Int): Boolean = value in LOW..HIGH
    fun clamp(value: Int): Int = value.coerceIn(LOW, HIGH)
}
