package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class DrivetrainSpecsTest {

    @Test
    fun `when reading the item ids, then match the vendor contract`() {
        assertThat(RegenPowerSpec.MODULE).isEqualTo(327682)
        assertThat(RegenPowerSpec.ITEM).isEqualTo(108)
        assertThat(EngineRpmSpec.MODULE).isEqualTo(327684)
        assertThat(EngineRpmSpec.ITEM).isEqualTo(62)
        assertThat(GaugeSpeedSpec.MODULE).isEqualTo(327684)
        assertThat(GaugeSpeedSpec.ITEM).isEqualTo(119)
        assertThat(FaultCodesSpec.MODULE).isEqualTo(327697)
        assertThat(FaultCodesSpec.ITEM_COUNT).isEqualTo(32)
    }

    @Test
    fun `given two bytes, when decoding regen power, then reads tenths of a kW`() {
        assertThat(RegenPowerSpec.kwOrNull(intArrayOf(0, 125))).isWithin(1e-9).of(12.5)
        assertThat(RegenPowerSpec.kwOrNull(intArrayOf(1, 0))).isWithin(1e-9).of(25.6)
    }

    @Test
    fun `given 0xffff or a scalar, when decoding regen power, then returns null`() {
        assertThat(RegenPowerSpec.kwOrNull(intArrayOf(0xff, 0xff))).isNull()
        assertThat(RegenPowerSpec.kwOrNull(intArrayOf(12))).isNull()
    }

    @Test
    fun `given the engine stopped, when decoding rpm, then reads tens of rpm`() {
        assertThat(EngineRpmSpec.rpmOrNull(intArrayOf(0, 80), engineRunning = false))
            .isEqualTo(800)
        assertThat(EngineRpmSpec.rpmOrNull(intArrayOf(0, 0), engineRunning = false)).isEqualTo(0)
        assertThat(EngineRpmSpec.rpmOrNull(intArrayOf(0, 5), engineRunning = false)).isEqualTo(50)
    }

    @Test
    fun `given the engine running and a lost high byte, when decoding, then adds 256`() {
        assertThat(EngineRpmSpec.rpmOrNull(intArrayOf(0, 5), engineRunning = true))
            .isEqualTo(2610)
        assertThat(EngineRpmSpec.rpmOrNull(intArrayOf(0, 80), engineRunning = true))
            .isEqualTo(800)
    }

    @Test
    fun `given no value or an implausible rpm, when decoding, then returns null`() {
        assertThat(EngineRpmSpec.rpmOrNull(intArrayOf(0xff, 0xff), engineRunning = true)).isNull()
        assertThat(EngineRpmSpec.rpmOrNull(intArrayOf(3, 133), engineRunning = false)).isNull()
        assertThat(EngineRpmSpec.rpmOrNull(intArrayOf(3, 132), engineRunning = false))
            .isEqualTo(9000)
        assertThat(EngineRpmSpec.rpmOrNull(IntArray(0), engineRunning = false)).isNull()
    }

    @Test
    fun `given the gauge bytes, when decoding, then keeps plausible km per hour`() {
        assertThat(GaugeSpeedSpec.kmhOrNull(intArrayOf(0, 62))).isEqualTo(62)
        assertThat(GaugeSpeedSpec.kmhOrNull(intArrayOf(1, 44))).isEqualTo(300)
        assertThat(GaugeSpeedSpec.kmhOrNull(intArrayOf(1, 45))).isNull()
        assertThat(GaugeSpeedSpec.kmhOrNull(IntArray(0))).isNull()
    }

    @Test
    fun `given a little-endian bit field, when decoding faults, then numbers each set bit`() {
        assertThat(FaultCodesSpec.codes(0, intArrayOf(0x05, 0x00))).containsExactly(0, 2).inOrder()
        assertThat(FaultCodesSpec.codes(3, intArrayOf(0x00, 0x80))).containsExactly(63)
        assertThat(FaultCodesSpec.codes(1, intArrayOf(0, 0))).isEmpty()
        assertThat(FaultCodesSpec.codes(1, intArrayOf(1))).isEmpty()
    }
}
