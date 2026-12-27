package app.jconfig.carbus.carinfo

import app.cash.turbine.test
import app.jconfig.carbus.mock.MockCarBus
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CarSignalsTest {
    private val bus = MockCarBus()

    @Test
    fun `given the speedometer bytes, when read, then the gauge speed is decoded`() {
        bus.sendItemValues(GaugeSpeedSpec.MODULE, GaugeSpeedSpec.ITEM, intArrayOf(0, 87))

        assertThat(CarSignals.gaugeSpeedKmh.read(bus)).isEqualTo(87)
    }

    @Test
    fun `given an empty answer, when read, then the signal has no value`() {
        val empty = mockk<CarBus> { every { getItemValues(any(), any()) } returns IntArray(0) }

        assertThat(CarSignals.gaugeSpeedKmh.read(empty)).isNull()
        assertThat(CarSignals.powerState.read(empty)).isNull()
    }

    @Test
    fun `given scalar items, when read, then gear, power and mode decode`() {
        bus.sendItemValues(TelemetryIds.MODULE_READONLY, TelemetryIds.ITEM_GEAR, intArrayOf(4))
        bus.sendItemValues(PowerStateSpec.MODULE, PowerStateSpec.ITEM, intArrayOf(4))
        bus.sendItemValues(TelemetryIds.MODULE_ENERGY, TelemetryIds.ITEM_DRIVE_MODE, intArrayOf(2))

        assertThat(CarSignals.gear.read(bus)).isEqualTo(Gear.D)
        assertThat(CarSignals.powerState.read(bus)).isEqualTo(PowerState.READY)
        assertThat(CarSignals.driveMode.read(bus)).isEqualTo(2)
    }

    @Test
    fun `given the energy-flow items, when read, then the mode and drive form decode`() {
        bus.sendItemValues(EnergyFlowModeSpec.MODULE, EnergyFlowModeSpec.ITEM, intArrayOf(13))
        bus.sendItemValues(DriveFormSpec.MODULE, DriveFormSpec.ITEM, intArrayOf(1))

        assertThat(CarSignals.energyFlowMode.read(bus)).isEqualTo(13)
        assertThat(CarSignals.driveForm.read(bus)).isEqualTo(DriveForm.TWO_WHEEL)
    }

    @Test
    fun `given no energy flow on the car, when read, then mode and form have no value`() {
        bus.sendItemValues(EnergyFlowModeSpec.MODULE, EnergyFlowModeSpec.ITEM, intArrayOf(99))
        bus.sendItemValues(DriveFormSpec.MODULE, DriveFormSpec.ITEM, intArrayOf(9))

        assertThat(CarSignals.energyFlowMode.read(bus)).isNull()
        assertThat(CarSignals.driveForm.read(bus)).isNull()
    }

    @Test
    fun `given a parked mock car, when read, then its scalar items answer as arrays`() {
        assertThat(CarSignals.gear.read(MockCarBus())).isEqualTo(Gear.P)
    }

    @Test
    fun `given unknown codes, when read, then they are no value`() {
        bus.sendItemValues(TelemetryIds.MODULE_READONLY, TelemetryIds.ITEM_GEAR, intArrayOf(9))
        bus.sendItemValues(TelemetryIds.MODULE_ENERGY, TelemetryIds.ITEM_DRIVE_MODE, intArrayOf(7))

        assertThat(CarSignals.gear.read(bus)).isNull()
        assertThat(CarSignals.driveMode.read(bus)).isNull()
    }

    @Test
    fun `given the car's arrays, when read, then the cluster's figures come out`() {
        bus.sendItemValues(DisplaySocSpec.MODULE, DisplaySocSpec.ITEM, intArrayOf(4, 68))
        bus.sendItemValues(FuelRangeSpec.MODULE, FuelRangeSpec.ITEM, intArrayOf(2, 202))
        bus.sendItemValues(VDEventCarInfo.MODULE_HVAC, OutsideTempSpec.ITEM_ID, intArrayOf(157))

        assertThat(CarSignals.displaySocPercent.read(bus)).isWithin(0.001).of(10.92)
        assertThat(CarSignals.fuelRangeKm.read(bus)).isEqualTo(714)
        assertThat(CarSignals.outsideCelsius.read(bus)).isEqualTo(23)
    }

    @Test
    fun `given a polled signal, when the value changes, then only changes are emitted`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            bus.sendItemValues(GaugeSpeedSpec.MODULE, GaugeSpeedSpec.ITEM, intArrayOf(0, 10))

            CarSignals.observe(bus, CarSignals.gaugeSpeedKmh, periodMs = 200, dispatcher = dispatcher)
                .test {
                    assertThat(awaitItem()).isEqualTo(10)
                    advanceTimeBy(450)
                    expectNoEvents()
                    bus.sendItemValues(GaugeSpeedSpec.MODULE, GaugeSpeedSpec.ITEM, intArrayOf(0, 42))
                    advanceTimeBy(201)
                    assertThat(awaitItem()).isEqualTo(42)
                    cancelAndIgnoreRemainingEvents()
                }
        }

    @Test
    fun `given a signal the platform lacks, when observed, then one null and it completes`() = runTest {
        val untouched = mockk<CarBus>()
        val missing: CarSignal<Int>? = null

        CarSignals.observe(untouched, missing, periodMs = 100, StandardTestDispatcher(testScheduler)).test {
            assertThat(awaitItem()).isNull()
            awaitComplete()
        }
    }
}
