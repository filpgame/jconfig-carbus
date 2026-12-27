package app.jconfig.carbus.mock

import app.jconfig.carbus.carinfo.BatteryMode
import app.jconfig.carbus.carinfo.ClimateSwitch
import app.jconfig.carbus.carinfo.Gear
import app.jconfig.carbus.carinfo.PowerState
import app.jconfig.carbus.carinfo.RegenLevel
import app.jconfig.carbus.carinfo.Telemetry
import app.jconfig.carbus.carinfo.TelemetryController
import app.jconfig.carbus.carinfo.platform.CarBuild
import app.jconfig.carbus.carinfo.platform.CarPlatform
import app.jconfig.carbus.carinfo.platform.CarProfile
import app.jconfig.carbus.carinfo.platform.GuardedCarBus
import app.jconfig.carbus.carinfo.platform.HybridMode
import app.jconfig.carbus.carinfo.platform.RegenerationEncoding
import app.jconfig.carbus.carinfo.platform.SeatClimateEncoding
import app.jconfig.carbus.carinfo.platform.SeatClimateMode
import app.jconfig.carbus.carinfo.platform.SeatClimateState
import app.jconfig.carbus.carinfo.platform.SeatSide
import app.jconfig.carbus.carinfo.platform.T1jSignals
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.jupiter.api.Test

class MockCarBusT1jTest {
    private val profile = CarProfile.of(CarBuild("G7PH_JETOUR_T1J_PHEV_INT_SOP2", "jetour_t1j"))
    private val mock = MockCarBus(CarPlatform.T1J)
    private val bus = GuardedCarBus(mock) { profile }
    private val signals = profile.signals as T1jSignals

    @Test
    fun `given the mock Jetour, when reading every signal, then plausible figures`() {
        assertThat(signals.gear.read(bus)).isEqualTo(Gear.P)
        assertThat(signals.powerState.read(bus)).isEqualTo(PowerState.READY)
        assertThat(signals.driveMode.read(bus)).isEqualTo(1)
        assertThat(signals.displaySocPercent.read(bus)).isEqualTo(88.0)
        assertThat(signals.fuelRangeKm.read(bus)).isEqualTo(612)
        assertThat(signals.evRangeKm.read(bus)).isEqualTo(55)
        assertThat(signals.fuelPercent.read(bus)).isEqualTo(65.0)
        assertThat(signals.outsideCelsius.read(bus)).isEqualTo(21)
        assertThat(signals.tyrePressures.read(bus)!!.frontLeftKpa!!).isWithin(1e-9).of(231.0)
        assertThat(signals.chargePlugConnected.read(bus)).isFalse()
        assertThat(signals.energyFlowMode.read(bus)).isEqualTo(1)
        assertThat(signals.odometerKm.read(bus)).isEqualTo(22572L)
        assertThat(signals.tyreTemperaturesCelsius.read(bus)).containsExactly(25, 26, 25, 25).inOrder()
        assertThat(signals.tripDistanceKm.read(bus)).isEqualTo(100.0)
        assertThat(signals.averageFuelLitresPer100Km.read(bus)).isEqualTo(6.5)
        assertThat(signals.chargeAmps.read(bus)!!).isWithin(1e-9).of(0.0)
    }

    @Test
    fun `given the mock Jetour, when reading telemetry, then its own items`() {
        assertThat(TelemetryController(bus, profile).read()).isEqualTo(
            Telemetry(
                batterySoc = 88,
                batteryHealth = 100,
                gearCode = 1,
                rangeKm = 612,
                electricRangeKm = 55,
                powerOn = true,
                driveMode = 1
            )
        )
    }

    @Test
    fun `given every switch, when turned on and off, then the state follows`() {
        val toggles = ClimateSwitch.entries.associate { it.name to profile.climateSwitch(it) } + mapOf(
            "rear defrost" to profile.rearDefrost,
            "wheel heat" to profile.steeringWheelHeat,
            "mirror" to profile.mirrorFold,
            "auto hold" to profile.autoHold,
            "epb" to profile.epb,
            "forced memory" to profile.phev.forcedModeMemory!!
        )

        toggles.forEach { (name, spec) ->
            assertWithMessage("$name at start").that(spec.read(bus)).isFalse()
            spec.send(bus, on = true)
            assertWithMessage("$name on").that(spec.read(bus)).isTrue()
            spec.send(bus, on = false)
            assertWithMessage("$name off").that(spec.read(bus)).isFalse()
        }
    }

    @Test
    fun `given the climate levels, when written, then they read back`() {
        val temp = profile.cabinTemp
        bus.sendItemValue(temp.module, temp.writeItem, temp.toRaw(25))
        bus.sendItemValue(temp.module, temp.passengerWriteItem, temp.toRaw(18))
        bus.sendItemValue(profile.fan.module, profile.fan.writeItem, 7)

        assertThat(temp.celsiusOrNull(bus.getItemValueOrNull(temp.module, temp.readItem))).isEqualTo(25)
        assertThat(temp.celsiusOrNull(bus.getItemValueOrNull(temp.module, temp.passengerReadItem))).isEqualTo(18)
        assertThat(bus.getItemValue(profile.fan.module, profile.fan.readItem)).isEqualTo(7)
    }

    @Test
    fun `given a seat, when heated and ventilated, then the last mode reads back`() {
        val seats = profile.seatClimate as SeatClimateEncoding.Combined
        val item = seats.frontItem(SeatSide.RIGHT)

        bus.sendItemValue(seats.module, item, seats.code(SeatClimateMode.HEAT, 3))
        bus.sendItemValue(seats.module, item, seats.code(SeatClimateMode.VENT, 2))

        assertThat(seats.decode(bus.getItemValueOrNull(seats.module, item)))
            .isEqualTo(SeatClimateState(SeatClimateMode.VENT, 2))
    }

    @Test
    fun `given the roof, when opened and closed, then its state items follow`() {
        val roof = profile.sunroof
        val shade = profile.sunshade

        bus.sendItemValue(roof.module, roof.item, roof.openValue)
        bus.sendItemValue(shade.module, shade.item, shade.openValue)
        assertThat(roof.isOpen(bus.getItemValueOrNull(roof.stateModule, roof.stateItem))).isTrue()
        assertThat(shade.isOpen(bus.getItemValueOrNull(shade.stateModule, shade.stateItem))).isTrue()

        bus.sendItemValue(roof.module, roof.item, roof.closeValue)
        bus.sendItemValue(shade.module, shade.item, shade.closeValue)
        assertThat(roof.isOpen(bus.getItemValueOrNull(roof.stateModule, roof.stateItem))).isFalse()
        assertThat(shade.isOpen(bus.getItemValueOrNull(shade.stateModule, shade.stateItem))).isFalse()
    }

    @Test
    fun `given the hybrid settings, when written, then they read back`() {
        val phev = profile.phev
        fun read(item: Int) = bus.getItemValueOrNull(phev.module, item)

        BatteryMode.entries.forEach {
            bus.sendItemValue(phev.module, phev.batteryMode.item, phev.batteryMode.command(it))
            assertThat(phev.batteryMode.mode(read(phev.batteryMode.item))).isEqualTo(it)
        }
        phev.socTarget.percents.forEach {
            bus.sendItemValue(phev.module, phev.socTarget.item, phev.socTarget.command(it)!!)
            assertThat(phev.socTarget.percentOrNull(read(phev.socTarget.item))).isEqualTo(it)
        }
        HybridMode.entries.forEach {
            bus.sendItemValue(phev.module, phev.hybridMode.item, phev.hybridMode.command(it)!!)
            assertThat(phev.hybridMode.mode(read(phev.hybridMode.item))).isEqualTo(it)
        }
    }

    @Test
    fun `given the regeneration, when stepped to a level, then it gets there one at a time`() {
        val regeneration = profile.phev.regeneration as RegenerationEncoding.Steps
        fun level() = regeneration.level(bus.getItemValueOrNull(profile.phev.module, regeneration.item))!!
        fun stepTo(target: RegenLevel): Int = generateSequence { regeneration.stepTowards(target, level()) }
            .onEach { bus.sendItemValue(profile.phev.module, regeneration.item, it) }
            .count()

        assertThat(level()).isEqualTo(RegenLevel.MEDIUM)
        assertThat(stepTo(RegenLevel.HIGH)).isEqualTo(1)
        assertThat(stepTo(RegenLevel.LOW)).isEqualTo(2)
        assertThat(level()).isEqualTo(RegenLevel.LOW)
    }

    @Test
    fun `given a seat memory slot, when recalled, then the array is stored as sent`() {
        val memory = profile.seatMemory

        bus.sendItemValues(memory.module, memory.item, memory.recallValues(4)!!)

        assertThat(mock.getItemValues(327681, 201)).asList().containsExactly(4)
        assertThat(mock.getItemValue(327681, 201)).isEqualTo(4)
    }

    @Test
    fun `given the default mock, when read, then still the T1EJ car`() {
        val default = MockCarBus()

        assertThat(default.getItemValue(327690, 10)).isEqualTo(7)
        assertThat(default.getItemValue(327690, 18)).isEqualTo(2)
        assertThat(default.getItemValues(327684, 14)).isEmpty()
        assertThat(default.getItemValues(327682, 10)).isEmpty()
    }
}
