package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.CarBus
import app.jconfig.carbus.carinfo.CarBusMock
import app.jconfig.carbus.carinfo.CarBusMock.Companion.key
import app.jconfig.carbus.carinfo.PowerState
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

class T1jSignalsTest {
    private val ro = 327684
    private val ne = 327682
    private val signals = T1jSignals(CarBuild("G7PH_JETOUR_T1J_PHEV_INT_SOP2", null))

    @Test
    fun `given the signals, when listing their items, then the Jetour ids`() {
        val items = with(signals) {
            listOf(
                gear, powerState, driveMode, displaySocPercent, fuelRangeKm, evRangeKm, fuelPercent, outsideCelsius,
                tyrePressures, chargePlugConnected, energyFlowMode, odometerKm, tyreTemperaturesCelsius,
                tripDistanceKm, averageEnergyKwhPer100Km, averageFuelLitresPer100Km, averageCombinedPer100Km,
                chargeState, chargeVolts, chargeAmps
            )
        }.map { it.module to it.item }

        assertThat(items).containsExactly(
            ro to 26, ro to 14, ne to 4, ne to 10, ro to 153, ro to 152, ro to 68, 327690 to 19, ro to 118, ne to 26,
            ne to 8, ro to 71, ro to 117, ro to 158, ro to 160, ro to 161, ro to 166, ro to 146, ro to 149, ro to 150
        ).inOrder()
    }

    @Test
    fun `given what a Jetour does not publish, when asking, then there is no signal`() {
        assertThat(signals.gaugeSpeedKmh).isNull()
        assertThat(signals.regenPowerKw).isNull()
        assertThat(signals.battery12vVolts).isNull()
        assertThat(signals.driveForm).isNull()
    }

    @Test
    fun `given the car on, when reading the power state, then the ready items decide`() {
        val ready = CarBusMock(
            preloaded = mapOf(key(ro, 174) to 1),
            preloadedArrays = mapOf(key(ro, 14) to intArrayOf(3))
        )
        val notReady = CarBusMock(preloadedArrays = mapOf(key(ro, 14) to intArrayOf(2)))

        assertThat(signals.powerState.read(ready.bus)).isEqualTo(PowerState.READY)
        assertThat(signals.powerState.read(notReady.bus)).isEqualTo(PowerState.ACC)
    }

    @Test
    fun `given the car in accessory, when reading the power state, then no ready item is read`() {
        val car = CarBusMock(preloadedArrays = mapOf(key(ro, 14) to intArrayOf(1)))

        assertThat(signals.powerState.read(car.bus)).isEqualTo(PowerState.ACC)
        verify(exactly = 0) { car.bus.getItemValueOrNull(any(), any()) }
    }

    @Test
    fun `given the electric range, when reading, then the build and range type set the factor`() {
        val raw = mapOf(key(ro, 152) to intArrayOf(0, 100))
        val unknown = T1jSignals(CarBuild.UNKNOWN)

        assertThat(signals.evRangeKm.read(CarBusMock(preloadedArrays = raw).bus)).isEqualTo(100)
        assertThat(unknown.evRangeKm.read(CarBusMock(preloadedArrays = raw).bus)).isEqualTo(126)
        assertThat(unknown.evRangeKm.read(CarBusMock(mapOf(key(ne, 81) to 1), raw).bus)).isEqualTo(100)
    }

    @Test
    fun `given an empty bus, when reading, then no signal has a value`() {
        val bus = mockk<CarBus> { every { getItemValues(any(), any()) } returns IntArray(0) }

        with(signals) {
            listOf(
                gear, powerState, driveMode, displaySocPercent, fuelRangeKm, evRangeKm, fuelPercent, outsideCelsius,
                tyrePressures, chargePlugConnected, energyFlowMode, odometerKm, tyreTemperaturesCelsius,
                tripDistanceKm, averageEnergyKwhPer100Km, averageFuelLitresPer100Km, averageCombinedPer100Km,
                chargeState, chargeVolts, chargeAmps
            )
        }.forEach { assertThat(it.read(bus)).isNull() }
    }
}
