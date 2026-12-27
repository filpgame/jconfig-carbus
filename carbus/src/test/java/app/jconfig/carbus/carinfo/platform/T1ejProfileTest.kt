package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.BatteryMode
import app.jconfig.carbus.carinfo.CabinTempSpec
import app.jconfig.carbus.carinfo.CarBusMock
import app.jconfig.carbus.carinfo.CarSignals
import app.jconfig.carbus.carinfo.ClimateSwitch
import app.jconfig.carbus.carinfo.RegenLevel
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

/** The T1EJ contract as literal numbers: a change here changes what a Jaecoo or Tiggo is sent. */
class T1ejProfileTest {
    private val profile = CarProfile.of(CarPlatform.T1EJ)

    @Test
    fun `given the T1EJ, when reading signals, then CarSignals itself`() {
        assertThat(profile.platform).isEqualTo(CarPlatform.T1EJ)
        assertThat(profile.signals).isSameInstanceAs(CarSignals)
    }

    @Test
    fun `given CarSignals, when listing its items, then today's literal ids`() {
        val items = with(CarSignals) {
            listOf(
                gaugeSpeedKmh, gear, powerState, driveMode, displaySocPercent, fuelRangeKm, evRangeKm, fuelPercent,
                regenPowerKw, battery12vVolts, outsideCelsius, tyrePressures, chargePlugConnected, energyFlowMode,
                driveForm
            )
        }.map { it.module to it.item }

        assertThat(items).containsExactly(
            327684 to 119, 327684 to 26, 327684 to 13, 327682 to 4, 327682 to 44, 327684 to 72, 327682 to 42,
            327684 to 68, 327682 to 108, 327684 to 110, 327690 to 19, 327684 to 140, 327682 to 26, 327682 to 8,
            327681 to 177
        ).inOrder()
    }

    @Test
    fun `given the cabin temperature, when encoding, then read 10 write 76 offset 15`() {
        val codec = profile.cabinTemp

        assertThat(codec).isEqualTo(CabinTempCodec(10, 76, 13, 78, 15, 1, 16, 30, 15, 31))
        assertThat(codec.module).isEqualTo(327690)
        (15..31).forEach { assertThat(codec.toRaw(it)).isEqualTo(CabinTempSpec.toRaw(it)) }
        assertThat(codec.celsiusOrNull(8)).isEqualTo(23)
        assertThat(codec.celsiusOrNull(0)).isEqualTo(15)
        assertThat(codec.celsiusOrNull(17)).isNull()
        assertThat(codec.celsiusOrNull(null)).isNull()
    }

    @Test
    fun `given the fan, when encoding, then read 12 write 77 from 1 to 10`() {
        assertThat(profile.fan).isEqualTo(FanEncoding(12, 77, 1, 10))
    }

    @Test
    fun `given the climate switches, when compared, then exactly ClimateSwitch`() {
        ClimateSwitch.entries.forEach { switch ->
            val spec = profile.climateSwitch(switch)

            assertThat(spec.module).isEqualTo(327690)
            assertThat(spec.item).isEqualTo(switch.item)
            assertThat(listOf(true, false).map(spec::command)).containsExactly(1, 2).inOrder()
            (0..2).forEach { assertThat(spec.isOn(it)).isEqualTo(switch.isOn(it)) }
        }
        assertThat(ClimateSwitch.entries.map { profile.climateSwitch(it).item })
            .containsExactly(18, 1, 4, 8, 3).inOrder()
    }

    @Test
    fun `given the toggles, when reading their specs, then today's contracts`() {
        assertThat(profile.rearDefrost).isEqualTo(ToggleSpec(327690, 80, 1, 1, setOf(1), setOf(0, 2)))
        assertThat(profile.steeringWheelHeat).isEqualTo(ToggleSpec(327681, 160, 1, 1, setOf(1), setOf(0)))
        assertThat(profile.mirrorFold).isEqualTo(ToggleSpec(327681, 204, 1, 0, setOf(1), setOf(0)))
        assertThat(profile.autoHold).isEqualTo(ToggleSpec(327681, 153, 1, 2, setOf(1, 2), setOf(0)))
        assertThat(profile.epb).isEqualTo(ToggleSpec(327682, 85, 2, 1, setOf(1, 3, 4, 5), setOf(0, 2)))
    }

    @Test
    fun `given the seats, when encoding, then separate items and a doubled memory slot`() {
        assertThat(profile.seatClimate).isEqualTo(SeatClimateEncoding.Separate(95, 96, 93, 94))
        assertThat(profile.seatClimate.module).isEqualTo(327681)
        assertThat(profile.seatMemory).isEqualTo(SeatMemoryEncoding.DualSlot(52, 3))
        assertThat(profile.seatMemory.recallValues(2)).asList().containsExactly(2, 2)
        assertThat(profile.seatMemory.recallValues(0)).isNull()
        assertThat(profile.seatMemory.recallValues(4)).isNull()
    }

    @Test
    fun `given the roof, when encoding, then today's commands and states`() {
        assertThat(profile.sunroof).isEqualTo(SunroofEncoding(123, 11, 1, null, 6, 1, 255))
        assertThat(profile.sunshade).isEqualTo(SunshadeEncoding(124, 5, 6, 131, 11, 1, 10, 1, 255, null))
        assertThat(listOf(profile.sunroof.module, profile.sunshade.module)).containsExactly(327696, 327696)
        assertThat(listOf(1, 11, 255, null).map(profile.sunroof::isOpen))
            .containsExactly(false, true, null, null).inOrder()
        assertThat(listOf(1, 40, 255, null).map(profile.sunshade::isOpen))
            .containsExactly(false, true, null, null).inOrder()
    }

    @Test
    fun `given the HUD, when encoding, then read 1 and write 2 for on`() {
        assertThat(profile.hud).isEqualTo(HudEncoding(HudSwitch(0, 1, 2, 1), HudSwitch(11, 1, 2, 1), 200))
        assertThat(profile.hud.module).isEqualTo(327683)
    }

    @Test
    fun `given the hybrid settings, when encoding, then today's items and values`() {
        val phev = profile.phev

        assertThat(phev.module).isEqualTo(327682)
        assertThat(phev.batteryMode.item).isEqualTo(55)
        assertThat(BatteryMode.entries.map(phev.batteryMode::command)).containsExactly(1, 2, 4).inOrder()
        (-1..256).forEach { assertThat(phev.batteryMode.mode(it)).isEqualTo(BatteryMode.fromStatus(it)) }
        assertThat(phev.socTarget).isEqualTo(SocTargetEncoding.Percent(92, 30..80))
        assertThat(listOf(29, 30, 55, 80, 81).map(phev.socTarget::command))
            .containsExactly(null, 30, 55, 80, null).inOrder()
        assertThat(listOf(30, 0, null).map(phev.socTarget::percentOrNull)).containsExactly(30, null, null).inOrder()
        assertThat(phev.regeneration).isEqualTo(RegenerationEncoding.Levels(37))
        assertThat(listOf(0, 1, 2, 255).map(phev.regeneration::level))
            .containsExactly(RegenLevel.HIGH, RegenLevel.MEDIUM, RegenLevel.LOW, null).inOrder()
        assertThat(phev.hybridMode).isEqualTo(HybridModeEncoding(9, setOf(HybridMode.EV, HybridMode.HEV)))
        assertThat(phev.hybridMode.command(HybridMode.EV_MAX)).isNull()
        assertThat(phev.forcedModeMemory).isNull()
    }

    @Test
    fun `given the motion gate, when reading it, then speed 0 is stationary`() {
        assertThat(profile.motionGate).isEqualTo(MotionGate.SpeedItem(327684, 0))
        assertThat(profile.motionGate.isStationary(CarBusMock().bus)).isTrue()
        assertThat(profile.motionGate.isStationary(CarBusMock(mapOf(CarBusMock.key(327684, 0) to 3)).bus)).isFalse()
    }

    @Test
    fun `given any write or read, when asked, then the T1EJ takes it`() {
        assertThat(profile.allowsWrite(327681, 201, intArrayOf(1, 1))).isTrue()
        assertThat(profile.allowsWrite(1, 2, intArrayOf(3))).isTrue()
        assertThat(profile.blocksRead(327681, 203)).isFalse()
    }
}
