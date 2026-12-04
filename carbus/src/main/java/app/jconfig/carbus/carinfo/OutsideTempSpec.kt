package app.jconfig.carbus.carinfo

/**
 * Outside air temperature on the HVAC bus (module 327690, id 19,
 * `HvacID.ID_AC_TEMPERATURE_CELSIUS_OUTSIDE`). The raw value is not Celsius:
 * it counts half degrees from -55 °C, so `raw = (celsius + 55) * 2`.
 *
 * Decoding follows the reference app 3.0.11.3 (`(raw / 2) - 55`). Comparing
 * the raw value against a Celsius threshold (as 3.0.11.0 did) lets every
 * realistic temperature pass a minimum and fail a maximum. Confirmed on the
 * car on 2026-11-20: raw 157 with the cluster at 23.5 °C, decoded to 23. A raw
 * 0 decodes to -55 °C, as in the reference; a failed read stays `null` at the
 * call site.
 */
object OutsideTempSpec {
    const val ITEM_ID = 19
    const val RAW_STEPS_PER_DEGREE = 2
    const val RAW_OFFSET = 55
    private const val MIN_PLAUSIBLE_CELSIUS = -40
    private const val MAX_PLAUSIBLE_CELSIUS = 70

    /** The range a reading must fall in to be shown, as the Home and the Status widget do. */
    val PLAUSIBLE_CELSIUS: IntRange = MIN_PLAUSIBLE_CELSIUS..MAX_PLAUSIBLE_CELSIUS

    /** Whole degrees Celsius, truncating the half degree like the reference. */
    fun toCelsius(raw: Int): Int = raw / RAW_STEPS_PER_DEGREE - RAW_OFFSET

    /** Whole degrees Celsius, or `null` for a failed read or one outside [PLAUSIBLE_CELSIUS]. */
    fun celsiusOrNull(raw: Int?): Int? = raw?.let(::toCelsius)?.takeIf { it in PLAUSIBLE_CELSIUS }
}
