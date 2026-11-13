package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class EnergyItemsTest {
    @Test
    fun `regen status is inverted from the command`() {
        assertThat(RegenLevel.fromStatus(0)).isEqualTo(RegenLevel.HIGH)
        assertThat(RegenLevel.fromStatus(1)).isEqualTo(RegenLevel.MEDIUM)
        assertThat(RegenLevel.fromStatus(2)).isEqualTo(RegenLevel.LOW)
        assertThat(RegenLevel.fromStatus(7)).isEqualTo(RegenLevel.LOW)
        assertThat(RegenLevel.fromStatus(255)).isNull()
        assertThat(RegenLevel.fromStatus(null)).isNull()
        assertThat(RegenLevel.entries.map { it.command }).containsExactly(1, 2, 3).inOrder()
    }

    @Test
    fun `battery mode statuses map like the stock settings`() {
        assertThat(BatteryMode.fromStatus(0)).isEqualTo(BatteryMode.INITIAL)
        assertThat(BatteryMode.fromStatus(255)).isEqualTo(BatteryMode.INITIAL)
        assertThat(BatteryMode.fromStatus(1)).isEqualTo(BatteryMode.SMART)
        assertThat(BatteryMode.fromStatus(3)).isEqualTo(BatteryMode.FORCED)
        assertThat(BatteryMode.fromStatus(2)).isNull()
        assertThat(BatteryMode.entries.map { it.command }).containsExactly(1, 2, 4).inOrder()
    }

    @Test
    fun `ranges are two byte big endian with sentinels`() {
        assertThat(RangeCodec.fuelRangeKm(intArrayOf(0x02, 0x2A))).isEqualTo(554)
        assertThat(RangeCodec.fuelRangeKm(intArrayOf(0xF0, 0x00))).isNull()
        assertThat(RangeCodec.fuelRangeKm(intArrayOf(0, 0))).isNull()
        assertThat(RangeCodec.fuelRangeKm(intArrayOf(1))).isNull()
        assertThat(RangeCodec.electricRangeKm(intArrayOf(0, 58))).isEqualTo(58)
        assertThat(RangeCodec.electricRangeKm(intArrayOf(0x03, 0xFF))).isNull()
        assertThat(RangeCodec.be16(intArrayOf(-1, -1))).isEqualTo(0xFFFF)
    }

    @Test
    fun `fuel percent takes a plausible first byte`() {
        assertThat(RangeCodec.fuelPercent(intArrayOf(45), null)).isEqualTo(45)
        assertThat(RangeCodec.fuelPercent(IntArray(0), 60)).isEqualTo(60)
        assertThat(RangeCodec.fuelPercent(intArrayOf(200), null)).isNull()
        // Two bytes are tenths of a percent: reading only the first byte gave "1 %" on the car.
        assertThat(RangeCodec.fuelPercent(intArrayOf(0x01, 0xC2), 1)).isEqualTo(45)
        assertThat(RangeCodec.fuelPercent(intArrayOf(0x03, 0xE8), null)).isEqualTo(100)
        assertThat(RangeCodec.fuelPercent(intArrayOf(0x10, 0x00), null)).isNull()
    }

    @Test
    fun `assist on tests follow the stock settings`() {
        assertThat(AssistIds.isOn(AssistIds.ITEM_AUTO_HOLD, 2)).isTrue()
        assertThat(AssistIds.isOn(AssistIds.ITEM_AEB, 2)).isFalse()
        assertThat(AssistIds.isOn(AssistIds.ITEM_EMERGENCY_LANE_KEEPING, 1)).isTrue()
        assertThat(AssistIds.isOn(AssistIds.ITEM_AEB, null)).isNull()
    }
}
