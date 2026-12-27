package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.VDEventCarInfo

/**
 * How the cabin temperature setpoints travel on the HVAC module, for the driver and the
 * passenger: `raw = (°C - rawOffset) × stepsPerDegree`.
 *
 * [minCelsius]..[maxCelsius] are the setpoints to offer. [lowCelsius] and [highCelsius] bound a
 * valid reading: the T1EJ reads one step beyond both ends for its LO and HI, while on the T1J
 * 16 °C is the panel's Lo and 30 °C its Hi.
 */
data class CabinTempCodec(
    val readItem: Int,
    val writeItem: Int,
    val passengerReadItem: Int,
    val passengerWriteItem: Int,
    val rawOffset: Int,
    val stepsPerDegree: Int,
    val minCelsius: Int,
    val maxCelsius: Int,
    val lowCelsius: Int,
    val highCelsius: Int,
) {
    val module: Int get() = VDEventCarInfo.MODULE_HVAC

    /** [raw] in whole degrees, or `null` for a failed read or one outside the valid readings. */
    fun celsiusOrNull(raw: Int?): Int? =
        raw?.let { it / stepsPerDegree + rawOffset }?.takeIf { it in lowCelsius..highCelsius }

    /** What to write for [celsius], clamped to [lowCelsius]..[highCelsius]. */
    fun toRaw(celsius: Int): Int =
        (celsius.coerceIn(lowCelsius, highCelsius) - rawOffset) * stepsPerDegree
}

/**
 * The blower level on the HVAC module: read on [readItem], written on [writeItem], from
 * [minLevel] to [maxLevel]. On the T1EJ a reading below [minLevel] means the climate system is
 * off; on the T1J 0 is a level like any other.
 */
data class FanEncoding(
    val readItem: Int,
    val writeItem: Int,
    val minLevel: Int,
    val maxLevel: Int,
) {
    val module: Int get() = VDEventCarInfo.MODULE_HVAC
}
