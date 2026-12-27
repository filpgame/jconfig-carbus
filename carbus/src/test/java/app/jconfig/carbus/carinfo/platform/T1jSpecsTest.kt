package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.PowerState
import app.jconfig.carbus.carinfo.TyrePressures
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class T1jSpecsTest {
    private val s06 = CarBuild("G7PH_JETOUR_T1J_PHEV_INT_SOP2", null)

    @ParameterizedTest
    @CsvSource("0, false", "1, false", "2, true", "3, true", "4, false", "255, false")
    fun `given the power mode, when asking the ignition, then on for 2 and 3`(raw: Int, expected: Boolean) {
        assertThat(T1jSpecs.Power.isOn(raw)).isEqualTo(expected)
    }

    @ParameterizedTest
    @CsvSource("3, 1, READY", "2, 1, READY", "2, 0, ACC", "1, 1, ACC", "0, 1, OFF", "9, 1, ", ", 1, ")
    fun `given the power mode and readiness, when decoding, then the state`(
        raw: Int?,
        ready: Int,
        expected: PowerState?
    ) {
        assertThat(T1jSpecs.Power.state(raw) { ready }).isEqualTo(expected)
    }

    @Test
    fun `given any ready item at 1, when decoding, then READY`() {
        listOf(154, 133, 174).forEach { readyItem ->
            assertThat(T1jSpecs.Power.state(3) { if (it == readyItem) 1 else 0 }).isEqualTo(PowerState.READY)
        }
        assertThat(T1jSpecs.Power.state(3) { null }).isEqualTo(PowerState.ACC)
    }

    @Test
    fun `given the SoC in hundredths, when decoding, then a whole percent rounded up`() {
        assertThat(T1jSpecs.Soc.percentOrNull(intArrayOf(34, 24))).isEqualTo(88)
        assertThat(T1jSpecs.Soc.percentOrNull(intArrayOf(39, 16))).isEqualTo(100)
        assertThat(T1jSpecs.Soc.percentOrNull(intArrayOf(0, 1))).isEqualTo(1)
        assertThat(T1jSpecs.Soc.percentOrNull(intArrayOf(0, 0))).isEqualTo(0)
    }

    @Test
    fun `given a scalar or implausible SoC, when decoding, then null`() {
        assertThat(T1jSpecs.Soc.percentOrNull(intArrayOf(87))).isNull()
        assertThat(T1jSpecs.Soc.percentOrNull(IntArray(0))).isNull()
        assertThat(T1jSpecs.Soc.percentOrNull(intArrayOf(39, 17))).isNull()
        assertThat(T1jSpecs.Soc.percentOrNull(intArrayOf(255, 255))).isNull()
    }

    @ParameterizedTest
    @CsvSource(
        "G7PH_JETOUR_T1J_PHEV_INT_SOP2, , 1.0",
        "G7PH_JETOUR_T1J_PHEV_SOP2, , 1.26",
        "G7PH_JETOUR_T1J_INT_SOP1, , 1.26",
        "G7PH_018T_T1H_PHEV_INT_SOP2, , 1.0",
        "G7PH_018T_T1H_PHEV_SOP2, , 1.374",
        "G7PH_018T_T1H_PHEV_SOP2, 1, 1.0",
        "G7PH_018T_T1H_INT_SOP2, , 1.26",
        "G7PH_JETOUR_T1N_PHEV_INT, , 1.26",
        ", 1, 1.0",
        ", 0, 1.26"
    )
    fun `given a build and range type, when choosing the range factor, then the model's`(
        display: String?,
        rangeType: Int?,
        expected: Double
    ) {
        assertThat(T1jSpecs.EvRange.factor(CarBuild(display, null), rangeType)).isEqualTo(expected)
    }

    @Test
    fun `given the electric range, when decoding, then km times the factor rounded half up`() {
        assertThat(T1jSpecs.EvRange.kmOrNull(intArrayOf(0, 55), 1.0)).isEqualTo(55)
        assertThat(T1jSpecs.EvRange.kmOrNull(intArrayOf(0, 56), 1.26)).isEqualTo(71)
        assertThat(T1jSpecs.EvRange.kmOrNull(intArrayOf(0, 100), 1.374)).isEqualTo(137)
        assertThat(T1jSpecs.EvRange.kmOrNull(intArrayOf(3, 254), 1.0)).isEqualTo(1022)
        assertThat(T1jSpecs.EvRange.kmOrNull(intArrayOf(3, 255), 1.0)).isNull()
        assertThat(T1jSpecs.EvRange.kmOrNull(intArrayOf(55), 1.0)).isNull()
        assertThat(T1jSpecs.EvRange.factor(s06, rangeType = 2)).isEqualTo(1.0)
    }

    @Test
    fun `given the fuel range, when decoding, then two bytes in km`() {
        assertThat(T1jSpecs.FuelRange.kmOrNull(intArrayOf(2, 100))).isEqualTo(612)
        assertThat(T1jSpecs.FuelRange.kmOrNull(intArrayOf(9))).isNull()
        assertThat(T1jSpecs.FuelRange.kmOrNull(intArrayOf(255, 255))).isNull()
    }

    @Test
    fun `given the fuel level, when decoding, then tenths of a percent and 0 is no reading`() {
        assertThat(T1jSpecs.FuelLevel.percentOrNull(intArrayOf(2, 138))).isEqualTo(65.0)
        assertThat(T1jSpecs.FuelLevel.percentOrNull(intArrayOf(3, 232))).isEqualTo(100.0)
        assertThat(T1jSpecs.FuelLevel.percentOrNull(intArrayOf(0, 0))).isNull()
        assertThat(T1jSpecs.FuelLevel.percentOrNull(intArrayOf(0))).isNull()
        assertThat(T1jSpecs.FuelLevel.percentOrNull(intArrayOf(3, 233))).isNull()
    }

    @Test
    fun `given the odometer, when decoding, then four bytes in km or null on overflow`() {
        assertThat(T1jSpecs.Odometer.kmOrNull(intArrayOf(0, 0, 88, 44))).isEqualTo(22572L)
        assertThat(T1jSpecs.Odometer.kmOrNull(intArrayOf(1, 0, 0, 0))).isNull()
        assertThat(T1jSpecs.Odometer.kmOrNull(intArrayOf(0, 255, 255, 255))).isNull()
        assertThat(T1jSpecs.Odometer.kmOrNull(intArrayOf(0, 0, 1))).isNull()
    }

    @Test
    fun `given the trip distance, when decoding, then tenths of a km clamped at 10000`() {
        assertThat(T1jSpecs.Trip.distanceKmOrNull(intArrayOf(0, 0, 3, 232))).isEqualTo(100.0)
        assertThat(T1jSpecs.Trip.distanceKmOrNull(intArrayOf(0, 1, 134, 160))).isEqualTo(10000.0)
        assertThat(T1jSpecs.Trip.distanceKmOrNull(intArrayOf(1, 0, 0, 0))).isEqualTo(10000.0)
        assertThat(T1jSpecs.Trip.distanceKmOrNull(intArrayOf(255, 255, 255, 255))).isEqualTo(10000.0)
        assertThat(T1jSpecs.Trip.distanceKmOrNull(intArrayOf(0, 0))).isNull()
    }

    @Test
    fun `given the averages, when decoding, then tenths with each offset`() {
        assertThat(T1jSpecs.Trip.energyKwhPer100KmOrNull(intArrayOf(4, 126))!!).isWithin(1e-9).of(15.0)
        assertThat(T1jSpecs.Trip.energyKwhPer100KmOrNull(intArrayOf(3, 182))!!).isWithin(1e-9).of(-5.0)
        assertThat(T1jSpecs.Trip.fuelLitresPer100KmOrNull(intArrayOf(0, 65))!!).isWithin(1e-9).of(6.5)
        assertThat(T1jSpecs.Trip.combinedPer100KmOrNull(intArrayOf(1, 74))!!).isWithin(1e-9).of(8.0)
        assertThat(T1jSpecs.Trip.combinedPer100KmOrNull(intArrayOf(2, 238))!!).isWithin(1e-9).of(50.0)
    }

    @Test
    fun `given a sentinel, short or excessive average, when decoding, then null`() {
        assertThat(T1jSpecs.Trip.energyKwhPer100KmOrNull(intArrayOf(255, 255))).isNull()
        assertThat(T1jSpecs.Trip.fuelLitresPer100KmOrNull(intArrayOf(7))).isNull()
        assertThat(T1jSpecs.Trip.combinedPer100KmOrNull(intArrayOf(2, 239))).isNull()
        assertThat(T1jSpecs.Trip.combinedPer100KmOrNull(IntArray(0))).isNull()
    }

    @Test
    fun `given four tyre bytes, when decoding, then 0_0275 bar a count in front rear order`() {
        val pressures = T1jSpecs.Tyres.pressures(intArrayOf(84, 85, 127, 128))

        assertThat(pressures.frontLeftKpa!!).isWithin(1e-9).of(231.0)
        assertThat(pressures.frontRightKpa!!).isWithin(1e-9).of(233.75)
        assertThat(pressures.rearLeftKpa!!).isWithin(1e-9).of(349.25)
        assertThat(pressures.rearRightKpa).isNull()
        assertThat(T1jSpecs.Tyres.pressures(intArrayOf(0, 0, 0, 0)).isEmpty).isTrue()
        assertThat(T1jSpecs.Tyres.pressures(intArrayOf(84))).isEqualTo(TyrePressures())
    }

    @Test
    fun `given the tyre temperature bytes, when decoding, then the byte minus 60`() {
        assertThat(T1jSpecs.Tyres.temperaturesCelsiusOrNull(intArrayOf(85, 86, 60, 40)))
            .containsExactly(25, 26, 0, -20).inOrder()
        assertThat(T1jSpecs.Tyres.temperaturesCelsiusOrNull(intArrayOf(85))).isNull()
    }

    @Test
    fun `given the outside temperature, when decoding, then half degrees from minus 40`() {
        assertThat(T1jSpecs.OutsideTemp.celsiusOrNull(122)).isEqualTo(21)
        assertThat(T1jSpecs.OutsideTemp.celsiusOrNull(0)).isEqualTo(-40)
        assertThat(T1jSpecs.OutsideTemp.celsiusOrNull(255)).isNull()
        assertThat(T1jSpecs.OutsideTemp.celsiusOrNull(null)).isNull()
    }

    @Test
    fun `given the charging items, when decoding, then state, volts, amps and time`() {
        assertThat(T1jSpecs.Charge.stateOrNull(3)).isEqualTo(T1jSpecs.Charge.State.CHARGING)
        assertThat(T1jSpecs.Charge.stateOrNull(0)).isEqualTo(T1jSpecs.Charge.State.WAITING)
        assertThat(T1jSpecs.Charge.stateOrNull(6)).isNull()
        assertThat(T1jSpecs.Charge.stateOrNull(null)).isNull()
        assertThat(T1jSpecs.Charge.voltsOrNull(intArrayOf(7, 208))!!).isWithin(1e-9).of(100.0)
        assertThat(T1jSpecs.Charge.ampsOrNull(intArrayOf(125, 0))!!).isWithin(1e-9).of(0.0)
        assertThat(T1jSpecs.Charge.ampsOrNull(intArrayOf(125, 200))!!).isWithin(1e-9).of(10.0)
        assertThat(T1jSpecs.Charge.timeLeftOrNull(intArrayOf(0, 90))).isEqualTo(90)
        assertThat(T1jSpecs.Charge.voltsOrNull(intArrayOf(7))).isNull()
    }

    @Test
    fun `given a full chart, when decoding, then one hundred big-endian samples`() {
        val samples = T1jSpecs.Chart.samplesOrNull(IntArray(200) { if (it % 2 == 0) 1 else it / 2 })

        assertThat(samples).hasSize(100)
        assertThat(samples!!.first()).isEqualTo(256)
        assertThat(samples.last()).isEqualTo(355)
        assertThat(T1jSpecs.Chart.samplesOrNull(IntArray(199))).isNull()
        assertThat(T1jSpecs.Chart.samplesOrNull(IntArray(0))).isNull()
    }
}
