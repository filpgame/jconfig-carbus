package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.BatteryMode
import app.jconfig.carbus.carinfo.CarBus
import app.jconfig.carbus.carinfo.ClimateSwitch
import app.jconfig.carbus.carinfo.RegenLevel
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class T1jProfileTest {
    private val cs = 327681
    private val ne = 327682
    private val hud = 327683
    private val hvac = 327690
    private val vr = 327696
    private val profile = CarProfile.of(CarBuild("G7PH_JETOUR_T1J_PHEV_INT_SOP2", "jetour_t1j"))
    private val seats = profile.seatClimate as SeatClimateEncoding.Combined

    @Test
    fun `given a Jetour build or platform, when asking the profile, then T1J`() {
        assertThat(profile.platform).isEqualTo(CarPlatform.T1J)
        assertThat(CarProfile.of(CarPlatform.T1J).platform).isEqualTo(CarPlatform.T1J)
        assertThat(profile.signals).isInstanceOf(T1jSignals::class.java)
        assertThat(CarProfile.of(CarBuild.UNKNOWN).platform).isEqualTo(CarPlatform.T1EJ)
    }

    @Test
    fun `given the cabin temperature, when encoding, then one item in half degrees`() {
        val codec = profile.cabinTemp

        assertThat(codec).isEqualTo(CabinTempCodec(10, 10, 13, 13, 0, 2, 16, 30, 16, 30))
        assertThat(listOf(16, 22, 30, 5, 40).map(codec::toRaw)).containsExactly(32, 44, 60, 32, 60).inOrder()
        assertThat(listOf(32, 44, 60, 0, 62).map(codec::celsiusOrNull))
            .containsExactly(16, 22, 30, null, null).inOrder()
    }

    @Test
    fun `given the fan, when encoding, then read and write 12 from 0 to 7`() {
        assertThat(profile.fan).isEqualTo(FanEncoding(12, 12, 0, 7))
    }

    @Test
    fun `given the climate switches, when reading their specs, then the Jetour codes`() {
        assertThat(profile.climateSwitch(ClimateSwitch.POWER))
            .isEqualTo(ToggleSpec(hvac, 18, 1, 2, setOf(0), setOf(1, 2)))
        assertThat(profile.climateSwitch(ClimateSwitch.RECIRCULATION))
            .isEqualTo(ToggleSpec(hvac, 8, 1, 2, setOf(1), setOf(0, 2)))
        assertThat(profile.climateSwitch(ClimateSwitch.AC))
            .isEqualTo(ToggleSpec(hvac, 1, 2, 1, setOf(1), setOf(0, 2)))
        assertThat(profile.climateSwitch(ClimateSwitch.AUTO))
            .isEqualTo(ToggleSpec(hvac, 4, 2, 1, setOf(1), setOf(0, 2)))
        assertThat(profile.climateSwitch(ClimateSwitch.SYNC))
            .isEqualTo(ToggleSpec(hvac, 91, 2, 1, setOf(1), setOf(0, 2)))
    }

    @Test
    fun `given the toggles, when reading their specs, then the Jetour codes`() {
        assertThat(profile.rearDefrost).isEqualTo(ToggleSpec(hvac, 80, 2, 1, setOf(1), setOf(0, 2)))
        assertThat(profile.steeringWheelHeat).isEqualTo(ToggleSpec(cs, 160, 1, 2, setOf(1), setOf(0, 2)))
        assertThat(profile.mirrorFold).isEqualTo(ToggleSpec(cs, 62, 1, 2, setOf(1), setOf(2)))
        assertThat(profile.autoHold).isEqualTo(ToggleSpec(cs, 153, 1, 2, setOf(1, 2), setOf(0)))
        assertThat(profile.epb).isEqualTo(ToggleSpec(ne, 85, 2, 1, setOf(1, 3, 4, 5), setOf(0, 2)))
    }

    @Test
    fun `given the seat items, when asked by side, then 200 211 and the rear 237 238`() {
        assertThat(SeatSide.entries.map(seats::frontItem)).containsExactly(200, 211).inOrder()
        assertThat(SeatSide.entries.map(seats::rearItem)).containsExactly(237, 238).inOrder()
    }

    @Test
    fun `given the seat codes, when encoding, then one code per mode and level`() {
        assertThat(seats.code(SeatClimateMode.OFF, 3)).isEqualTo(1)
        assertThat((1..3).map { seats.code(SeatClimateMode.HEAT, it) }).containsExactly(2, 3, 4).inOrder()
        assertThat((1..3).map { seats.code(SeatClimateMode.VENT, it) }).containsExactly(5, 6, 7).inOrder()
        assertThat(seats.code(SeatClimateMode.HEAT, 9)).isEqualTo(4)
        assertThat(seats.code(SeatClimateMode.VENT, 0)).isEqualTo(5)
    }

    @ParameterizedTest
    @CsvSource("0, OFF, 0", "1, OFF, 0", "2, HEAT, 1", "4, HEAT, 3", "5, VENT, 1", "7, VENT, 3")
    fun `given a seat reading, when decoding, then its mode and level`(raw: Int, mode: SeatClimateMode, level: Int) {
        assertThat(seats.decode(raw)).isEqualTo(SeatClimateState(mode, level))
    }

    @Test
    fun `given an unknown seat reading, when decoding, then null`() {
        assertThat(listOf(8, -1, null).map(seats::decode)).containsExactly(null, null, null)
    }

    @Test
    fun `given the seat memory, when recalling, then the slot alone on 201`() {
        assertThat(profile.seatMemory).isEqualTo(SeatMemoryEncoding.SingleSlot(201, 218, 10, 52))
        assertThat(profile.seatMemory.recallValues(10)).asList().containsExactly(10)
        assertThat(profile.seatMemory.recallValues(11)).isNull()
        assertThat(profile.seatMemory.recallValues(0)).isNull()
    }

    @Test
    fun `given the roof, when encoding, then 11 opens, 1 closes and only the sunroof tilts`() {
        assertThat(profile.sunroof).isEqualTo(SunroofEncoding(123, 11, 1, 12, 6, 1, 255))
        assertThat(profile.sunshade)
            .isEqualTo(SunshadeEncoding(124, 11, 1, null, null, null, 10, 1, 255, setOf(6, 11)))
        assertThat(listOf(1, 6, 11, 0, 255, null).map(profile.sunshade::isOpen))
            .containsExactly(false, true, true, null, null, null).inOrder()
    }

    @Test
    fun `given the HUD, when encoding, then the Jetour's own codes`() {
        assertThat(profile.hud).isEqualTo(HudEncoding(HudSwitch(0, 1, 1, 2), HudSwitch(11, 2, 2, 1), 200))
        assertThat(profile.hud.navigation.isOn(1)).isFalse()
        assertThat(profile.hud.navigation.isOn(null)).isNull()
    }

    @Test
    fun `given the hybrid settings, when encoding, then the Jetour's items`() {
        val phev = profile.phev

        assertThat(phev.batteryMode.item).isEqualTo(11)
        assertThat(listOf(0, 1, 2, 3, 255, null).map(phev.batteryMode::mode))
            .containsExactly(BatteryMode.INITIAL, BatteryMode.SMART, null, BatteryMode.FORCED, null, null).inOrder()
        assertThat(phev.hybridMode).isEqualTo(HybridModeEncoding(70, HybridMode.entries.toSet()))
        assertThat(HybridMode.entries.map(phev.hybridMode::command)).containsExactly(1, 2, 3).inOrder()
        assertThat(listOf(3, 0, null).map(phev.hybridMode::mode))
            .containsExactly(HybridMode.EV_MAX, null, null).inOrder()
        assertThat(phev.forcedModeMemory).isEqualTo(ToggleSpec(ne, 38, 1, 2, setOf(1), setOf(0, 2)))
    }

    @Test
    fun `given the charge target, when converting, then 20 to 70 percent are 1 to 6`() {
        val target = profile.phev.socTarget

        assertThat(target.item).isEqualTo(0)
        assertThat((20..70 step 10).map(target::command)).containsExactly(1, 2, 3, 4, 5, 6).inOrder()
        assertThat(listOf(10, 25, 75, 80).map(target::command)).containsExactly(null, null, null, null)
        assertThat((0..5).map(target::percentOrNull)).containsExactly(20, 30, 40, 50, 60, 70).inOrder()
        assertThat(listOf(-1, 6, null).map(target::percentOrNull)).containsExactly(null, null, null)
    }

    @Test
    fun `given the regeneration, when choosing a step, then one level towards the target`() {
        val regeneration = profile.phev.regeneration as RegenerationEncoding.Steps

        assertThat(regeneration.item).isEqualTo(71)
        assertThat(listOf(0, 1, 2, 3).map(regeneration::level))
            .containsExactly(RegenLevel.HIGH, RegenLevel.MEDIUM, RegenLevel.LOW, null).inOrder()
        assertThat(regeneration.stepTowards(RegenLevel.HIGH, current = RegenLevel.LOW)).isEqualTo(1)
        assertThat(regeneration.stepTowards(RegenLevel.LOW, current = RegenLevel.MEDIUM)).isEqualTo(2)
        assertThat(regeneration.stepTowards(RegenLevel.LOW, current = RegenLevel.LOW)).isNull()
    }

    @ParameterizedTest
    @CsvSource("1, true", "3, true", "2, false", "4, false", "0, false", ", ")
    fun `given the gear, when asking the motion gate, then only P and N are stationary`(gear: Int?, expected: Boolean?) {
        val bus = mockk<CarBus> { every { getItemValueOrNull(327684, 26) } returns gear }

        assertThat(profile.motionGate.isStationary(bus)).isEqualTo(expected)
    }

    @Test
    fun `given every command the profile produces, when checked, then it is allowed`() {
        val toggles = ClimateSwitch.entries.map(profile::climateSwitch) + listOf(
            profile.rearDefrost, profile.steeringWheelHeat, profile.mirrorFold, profile.autoHold, profile.epb,
            profile.phev.forcedModeMemory!!
        )
        val phev = profile.phev
        val regeneration = phev.regeneration as RegenerationEncoding.Steps
        val memory = profile.seatMemory as SeatMemoryEncoding.SingleSlot
        val frontCodes = SeatClimateMode.entries.flatMap { mode -> (1..3).map { seats.code(mode, it) } }
        val rearCodes = listOf(SeatClimateMode.OFF, SeatClimateMode.HEAT)
            .flatMap { mode -> (1..3).map { seats.code(mode, it) } }
        val writes = toggles.flatMap { spec -> listOf(true, false).map { Triple(spec.module, spec.item, spec.command(it)) } } +
            (16..30).flatMap { listOf(10, 13).map { item -> Triple(hvac, item, profile.cabinTemp.toRaw(it)) } } +
            (0..7).map { Triple(hvac, 12, it) } +
            SeatSide.entries.flatMap { side -> frontCodes.map { Triple(cs, seats.frontItem(side), it) } } +
            SeatSide.entries.flatMap { side -> rearCodes.map { Triple(cs, seats.rearItem(side), it) } } +
            (1..10).flatMap { slot ->
                listOf(memory.item, memory.passengerItem).map { Triple(cs, it, memory.recallValues(slot)!!.single()) }
            } +
            with(profile.sunroof) { listOf(openValue, closeValue, tiltValue!!).map { Triple(vr, item, it) } } +
            with(profile.sunshade) { listOf(openValue, closeValue).map { Triple(vr, item, it) } } +
            listOf(profile.hud.display, profile.hud.navigation)
                .flatMap { listOf(Triple(hud, it.item, it.writeOn), Triple(hud, it.item, it.writeOff)) } +
            BatteryMode.entries.map { Triple(ne, phev.batteryMode.item, phev.batteryMode.command(it)) } +
            phev.socTarget.percents.map { Triple(ne, phev.socTarget.item, phev.socTarget.command(it)!!) } +
            HybridMode.entries.map { Triple(ne, phev.hybridMode.item, phev.hybridMode.command(it)!!) } +
            listOf(regeneration.stronger, regeneration.weaker).map { Triple(ne, regeneration.item, it) } +
            (0..2).map { Triple(ne, 4, it) }

        writes.forEach { (module, item, value) ->
            assertWithMessage("$module / $item = $value")
                .that(profile.allowsWrite(module, item, intArrayOf(value))).isTrue()
        }
    }

    @Test
    fun `given the driver assistance switches, when written, then their two values pass`() {
        listOf(37, 56, 107, 108, 110, 111, 112, 113, 195).forEach { item ->
            assertThat((0..3).map { profile.allowsWrite(cs, item, intArrayOf(it)) })
                .containsExactly(false, true, true, false).inOrder()
        }
        assertThat((0..2).map { profile.allowsWrite(cs, 152, intArrayOf(it)) })
            .containsExactly(true, true, false).inOrder()
    }

    @Test
    fun `given a HUD frame, when written, then only bytes up to 64 pass`() {
        assertThat(profile.allowsWrite(hud, 200, intArrayOf(1, 2, 255))).isTrue()
        assertThat(profile.allowsWrite(hud, 200, IntArray(64))).isTrue()
        assertThat(profile.allowsWrite(hud, 200, IntArray(65))).isFalse()
        assertThat(profile.allowsWrite(hud, 200, intArrayOf(256))).isFalse()
        assertThat(profile.allowsWrite(hud, 200, IntArray(0))).isFalse()
    }

    @ParameterizedTest
    @CsvSource(
        "327681, 203, 1", "327681, 204, 1", "327681, 201, 0", "327681, 201, 11", "327681, 191, 1",
        "327681, 36, 1", "327682, 37, 1", "327682, 55, 1", "327682, 92, 50", "327682, 9, 1", "327682, 11, 3",
        "327682, 0, 0", "327682, 0, 50", "327690, 76, 8", "327690, 77, 3", "327690, 90, 1", "327690, 10, 8",
        "327690, 12, 8", "327696, 124, 5", "327696, 124, 6", "327696, 131, 11"
    )
    fun `given a T1EJ command, when checked, then the T1J refuses it`(module: Int, item: Int, value: Int) {
        assertThat(profile.allowsWrite(module, item, intArrayOf(value))).isFalse()
    }

    @Test
    fun `given two values for a single-value item, when checked, then refused`() {
        assertThat(profile.allowsWrite(cs, 201, intArrayOf(1, 1))).isFalse()
        assertThat(profile.allowsWrite(cs, 52, intArrayOf(1, 1))).isFalse()
        assertThat(profile.allowsWrite(cs, 201, IntArray(0))).isFalse()
    }

    @Test
    fun `given the seat motor item, when read, then only it is blocked`() {
        assertThat(profile.blocksRead(cs, 203)).isTrue()
        assertThat(profile.blocksRead(cs, 202)).isFalse()
        assertThat(profile.blocksRead(327684, 203)).isFalse()
    }
}
