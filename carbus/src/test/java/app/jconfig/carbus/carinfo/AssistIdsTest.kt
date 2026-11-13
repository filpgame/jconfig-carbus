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
}
