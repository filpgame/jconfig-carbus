package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class AssistIdsTest {
    @Test
    fun `status and command codes follow the stock page`() {
        assertThat(AssistIds.isOn(AssistIds.ITEM_AEB, 1)).isTrue()
        // 2 is the "off" command, never an "on" status, except for auto hold.
        assertThat(AssistIds.isOn(AssistIds.ITEM_AEB, 2)).isFalse()
        assertThat(AssistIds.isOn(AssistIds.ITEM_LANE_DEPARTURE_PREVENTION, 0)).isFalse()
        assertThat(AssistIds.isOn(AssistIds.ITEM_AUTO_HOLD, 2)).isTrue()
        assertThat(AssistIds.isOn(AssistIds.ITEM_AUTO_HOLD, 0)).isFalse()
        assertThat(AssistIds.isOn(AssistIds.ITEM_AEB, null)).isNull()
        assertThat(AssistIds.command(true)).isEqualTo(1)
        assertThat(AssistIds.command(false)).isEqualTo(2)
    }

    @Test
    fun `ignition is on only in power modes 2 and 3`() {
        assertThat(listOf(0, 1, 2, 3, 4, null).map(AssistIds::ignitionOn))
            .containsExactly(false, false, true, true, false, false).inOrder()
    }

    @Test
    fun `the climate panel shows on bit 0 only`() {
        assertThat(listOf(0, 1, 2, 3, 6, null).map(ClimatePanelSpec::isShowing))
            .containsExactly(false, true, false, true, false, false).inOrder()
    }

    @Test
    fun `collision warning reads and writes switch plus sensitivity`() {
        assertThat(FcwLevel.of(intArrayOf(1, 2))).isEqualTo(FcwLevel.NEAR)
        assertThat(FcwLevel.of(intArrayOf(1, 0))).isEqualTo(FcwLevel.STANDARD)
        assertThat(FcwLevel.of(intArrayOf(2, 3))).isEqualTo(FcwLevel.OFF)
        assertThat(FcwLevel.of(intArrayOf(1))).isNull()
        assertThat(FcwLevel.FAR.command(FcwLevel.OFF).toList()).containsExactly(1, 3).inOrder()
        // Off keeps the sensitivity the car has.
        assertThat(FcwLevel.OFF.command(FcwLevel.NEAR).toList()).containsExactly(2, 2).inOrder()
        assertThat(FcwLevel.OFF.command(null).toList()).containsExactly(2, 1).inOrder()
    }

    @Test
    fun `climate buttons decode their own status codes`() {
        assertThat(ClimateSwitch.POWER.item).isEqualTo(18)
        assertThat(ClimateSwitch.AC.item).isEqualTo(1)
        assertThat(ClimateSwitch.AUTO.isOn(1)).isTrue()
        assertThat(ClimateSwitch.AC.isOn(1)).isTrue()
        assertThat(ClimateSwitch.AC.isOn(2)).isFalse()
        assertThat(ClimateSwitch.RECIRCULATION.isOn(0)).isTrue()
        assertThat(ClimateSwitch.SYNC.isOn(1)).isFalse()
        assertThat(ClimateSwitch.SYNC.isOn(null)).isNull()
        assertThat(ClimateSwitch.SYNC.command(true)).isEqualTo(1)
    }
}
