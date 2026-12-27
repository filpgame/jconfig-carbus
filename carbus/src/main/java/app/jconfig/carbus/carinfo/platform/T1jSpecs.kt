package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.CarItemBytes
import app.jconfig.carbus.carinfo.FuelLevelSpec
import app.jconfig.carbus.carinfo.OutsideTempSpec
import app.jconfig.carbus.carinfo.PowerState
import app.jconfig.carbus.carinfo.TyrePressures
import kotlin.math.ceil

private const val NO_VALUE_WORD = 0xffff
private const val TENTHS = 10.0
private const val COUNTER_BYTES = 4
private const val BYTE_MASK = 0xff

private fun wordOrNull(values: IntArray): Int? =
    values.takeIf { it.size >= 2 }?.let(CarItemBytes::firstWordBe)

/**
 * Decoders of the T1J (Jetour) items whose bytes differ from the T1EJ's; the ids are in [T1jIds].
 *
 * **Static**: every rule comes from the firmware's own apps and none has been checked on a car.
 * Each decoder is pure, takes the whole `VALUE` array (`CarBus.getItemValues`, never the scalar)
 * and answers `null` for a missing, short or implausible reading. [T1jSignals] has them ready to
 * read.
 */
object T1jSpecs {
    /**
     * `READONLY_INFO / 14`: 2 and 3 are on, 1 is accessory. Whether the car is ready to drive is
     * on three other items, any of which reads 1. No firmware app names 0; it is taken as off,
     * and an item the car lacks also reads 0.
     */
    object Power {
        private const val OFF = 0
        private const val ACCESSORY = 1
        private const val READY = 1
        private val ON = 2..3

        /** The items that read 1 while the powertrain is ready. */
        val READY_ITEMS: List<Int> = listOf(
            T1jIds.ReadOnly.POWERTRAIN_READY,
            T1jIds.ReadOnly.HYBRID_READY,
            T1jIds.ReadOnly.PHEV_READY,
        )

        /** Whether [raw] means the ignition is on; `null` for a failed read. */
        fun isOn(raw: Int?): Boolean? = raw?.let { it in ON }

        /** The state for [raw]; [readReady] reads one of [READY_ITEMS], and only while on. */
        fun state(raw: Int?, readReady: (Int) -> Int?): PowerState? = when (raw) {
            null -> null
            in ON ->
                if (READY_ITEMS.any { readReady(it) == READY }) PowerState.READY else PowerState.ACC
            ACCESSORY -> PowerState.ACC
            OFF -> PowerState.OFF
            else -> null
        }
    }

    /** `NEW_ENERGY / 10`: the charge, two bytes in hundredths, rounded up as the car shows it. */
    object Soc {
        private const val HUNDREDTHS = 100.0
        private const val MAX_HUNDREDTHS = 10_000

        /** Whole percent in 0..100, or `null` for a missing or out-of-range reading. */
        fun percentOrNull(values: IntArray): Int? = wordOrNull(values)
            ?.takeIf { it in 0..MAX_HUNDREDTHS }
            ?.let { ceil(it / HUNDREDTHS).toInt() }
    }

    /**
     * `READONLY_INFO / 152`: the electric range, two bytes in km times the model's [factor],
     * rounded half up. A raw value above 1022 is "no value".
     */
    object EvRange {
        private const val MAX_RAW = 1022
        private const val UNSCALED_RANGE_TYPE = 1
        private const val HALF = 0.5
        private const val UNSCALED = 1.0
        private const val SCALED = 1.26
        private const val T1H_SCALED = 1.374

        /**
         * 1.0 whenever [rangeType] (`NEW_ENERGY / 81`) reads 1, and on an international PHEV of
         * the T1J or T1H; 1.374 on any other T1H PHEV; 1.26 on everything else.
         */
        fun factor(build: CarBuild, rangeType: Int?): Double = when {
            rangeType == UNSCALED_RANGE_TYPE -> UNSCALED
            !build.isPhev -> SCALED
            build.model == JetourModel.T1J && build.isInternational -> UNSCALED
            build.model == JetourModel.T1H -> if (build.isInternational) UNSCALED else T1H_SCALED
            else -> SCALED
        }

        fun kmOrNull(values: IntArray, factor: Double): Int? = wordOrNull(values)
            ?.takeIf { it in 0..MAX_RAW }
            ?.let { (it * factor + HALF).toInt() }
    }

    /**
     * `READONLY_INFO / 153`: the fuel range, two bytes in km. The firmware knows no "no value"
     * reading; anything above 5000 km is dropped here.
     */
    object FuelRange {
        private const val MAX_PLAUSIBLE_KM = 5000

        fun kmOrNull(values: IntArray): Int? =
            wordOrNull(values)?.takeIf { it in 0..MAX_PLAUSIBLE_KM }
    }

    /**
     * `READONLY_INFO / 68`: the fuel level, two bytes. The tenths of a percent are **assumed**
     * from the T1EJ ([FuelLevelSpec]): the firmware does not settle the scale. A PHEV may not
     * publish it, so a 0 is no reading, never an empty tank.
     */
    object FuelLevel {
        fun percentOrNull(values: IntArray): Double? =
            FuelLevelSpec.percentOrNull(values)?.takeIf { it > 0.0 }
    }

    /** `READONLY_INFO / 71`: four bytes in km; a first byte above zero is no value. */
    object Odometer {
        private const val MAX_KM = 1_000_000L

        fun kmOrNull(values: IntArray): Long? = values
            .takeIf { it.size >= COUNTER_BYTES && it[0] and BYTE_MASK == 0 }
            ?.let { CarItemBytes.allBytesBe(it.copyOf(COUNTER_BYTES)) }
            ?.takeIf { it in 0..MAX_KM }
    }

    /**
     * The trip computer: a distance since it was last cleared and averages. The T1J publishes no
     * cumulative litres or kWh, unlike the T1EJ's `ReadOnlyCounters`.
     */
    object Trip {
        private const val MAX_DISTANCE_TENTHS = 100_000L
        private const val ENERGY_OFFSET = 100.0
        private const val COMBINED_OFFSET = 25.0
        private const val COMBINED_MAX = 50.0

        /**
         * `READONLY_INFO / 158`: km, four bytes in tenths. It stops at 10 000 km, which is also
         * what a first byte above zero (an overflow) reads as.
         */
        fun distanceKmOrNull(values: IntArray): Double? = values
            .takeIf { it.size >= COUNTER_BYTES }
            ?.let { CarItemBytes.allBytesBe(it.copyOf(COUNTER_BYTES)) }
            ?.coerceAtMost(MAX_DISTANCE_TENTHS)
            ?.let { it / TENTHS }

        /** `READONLY_INFO / 160`: kWh/100 km, two bytes in tenths minus 100; may be negative. */
        fun energyKwhPer100KmOrNull(values: IntArray): Double? =
            averageOrNull(values)?.minus(ENERGY_OFFSET)

        /** `READONLY_INFO / 161`: L/100 km, two bytes in tenths. */
        fun fuelLitresPer100KmOrNull(values: IntArray): Double? = averageOrNull(values)

        /** `READONLY_INFO / 166`: the combined average, tenths minus 25; above 50 is no value. */
        fun combinedPer100KmOrNull(values: IntArray): Double? =
            averageOrNull(values)?.minus(COMBINED_OFFSET)?.takeIf { it <= COMBINED_MAX }

        private fun averageOrNull(values: IntArray): Double? =
            wordOrNull(values)?.takeIf { it != NO_VALUE_WORD }?.let { it / TENTHS }
    }

    /**
     * `READONLY_INFO / 118`: the tyre pressures (front left, front right, rear left, rear right),
     * one byte each in 0.0275 bar, above 3.5 bar being no value; `/ 117`: the temperatures in the
     * same order, the byte minus 60 °C. The T1EJ's tyre item, `/ 140`, is a battery cell here.
     */
    object Tyres {
        private const val COUNT = 4
        private const val KPA_PER_COUNT = 2.75
        private const val MAX_KPA = 350.0
        private const val TEMPERATURE_OFFSET = 60

        /** The four pressures; `null` for a tyre with no reading, all four for a short array. */
        fun pressures(values: IntArray): TyrePressures {
            if (values.size < COUNT) return TyrePressures()
            val (frontLeft, frontRight, rearLeft, rearRight) = values.take(COUNT).map(::kpaOrNull)
            return TyrePressures(frontLeft, frontRight, rearLeft, rearRight)
        }

        /** The four temperatures in °C, or `null` for a short array. */
        fun temperaturesCelsiusOrNull(values: IntArray): List<Int>? =
            values.takeIf { it.size >= COUNT }?.take(COUNT)?.map { it - TEMPERATURE_OFFSET }

        private fun kpaOrNull(raw: Int): Double? =
            (raw * KPA_PER_COUNT).takeIf { raw > 0 && it <= MAX_KPA }
    }

    /** `HVAC / 19`: the outside temperature, half degrees from -40 °C (the T1EJ's from -55 °C). */
    object OutsideTemp {
        private const val STEPS_PER_DEGREE = 2
        private const val RAW_OFFSET = 40

        /** Whole °C, or `null` for a failed read or one outside the plausible range. */
        fun celsiusOrNull(raw: Int?): Int? = raw
            ?.let { it / STEPS_PER_DEGREE - RAW_OFFSET }
            ?.takeIf { it in OutsideTempSpec.PLAUSIBLE_CELSIUS }
    }

    /** Charging: `READONLY_INFO / 146` (state), `/ 149` (volts), `/ 150` (amps), `/ 155` (time). */
    object Charge {
        private const val STEP = 0.05
        private const val CURRENT_OFFSET = 1600.0

        /** The AC charging state on `/ 146`. 6 and 7 also exist, with no known meaning. */
        enum class State(val code: Int) {
            WAITING(0),
            HEATING(1),
            COOLING(2),
            CHARGING(3),
            DONE(4),
            ERROR(5),
        }

        fun stateOrNull(raw: Int?): State? = State.entries.firstOrNull { it.code == raw }

        /** Two bytes times 0.05 V. */
        fun voltsOrNull(values: IntArray): Double? = wordOrNull(values)?.let { it * STEP }

        /** Two bytes times 0.05 A, minus 1600 A. */
        fun ampsOrNull(values: IntArray): Double? =
            wordOrNull(values)?.let { it * STEP - CURRENT_OFFSET }

        /** The time left, two bytes; the firmware does not state the unit. */
        fun timeLeftOrNull(values: IntArray): Int? = wordOrNull(values)
    }

    /**
     * The trip computer's charts on `CAR_COMPUTER` ([T1jIds.CarComputer]): 200 bytes, a hundred
     * samples of two bytes big-endian in tenths.
     */
    object Chart {
        const val SAMPLE_COUNT = 100
        private const val BYTES_PER_SAMPLE = 2

        /** The hundred raw samples, in tenths, or `null` for any other array length. */
        fun samplesOrNull(values: IntArray): List<Int>? = values
            .takeIf { it.size == SAMPLE_COUNT * BYTES_PER_SAMPLE }
            ?.toList()
            ?.chunked(BYTES_PER_SAMPLE) { (high, low) ->
                ((high and BYTE_MASK) shl Byte.SIZE_BITS) or (low and BYTE_MASK)
            }
    }
}
