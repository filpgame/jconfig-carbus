package app.jconfig.carbus.carinfo

/**
 * Outside air temperature on the HVAC bus (module 327690, id 19,
 * `HvacID.ID_AC_TEMPERATURE_CELSIUS_OUTSIDE`). The raw value is not Celsius:
 * it counts half degrees from -55 °C, so `raw = (celsius + 55) * 2`.
 *
 * Decode with `(raw / 2) - 55` before comparing with any threshold: comparing
 * the raw value against Celsius lets every realistic temperature pass a minimum
 * and fail a maximum. Not yet measured on-car. A raw 0 decodes to -55 °C; treat
 * a failed read as unknown.
 */
object OutsideTempSpec {
    const val ITEM_ID = 19
    const val RAW_STEPS_PER_DEGREE = 2
    const val RAW_OFFSET = 55

    /** Whole degrees Celsius, truncating the half degree. */
    fun toCelsius(raw: Int): Int = raw / RAW_STEPS_PER_DEGREE - RAW_OFFSET
}
