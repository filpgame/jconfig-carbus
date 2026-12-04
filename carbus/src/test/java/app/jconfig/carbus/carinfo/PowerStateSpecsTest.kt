package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class PowerStateSpecsTest {

    @Test
    fun `when reading the item ids, then match the vendor contract`() {
        assertThat(PowerStateSpec.MODULE).isEqualTo(327684)
        assertThat(PowerStateSpec.ITEM).isEqualTo(13)
        assertThat(ChargePlugSpec.MODULE).isEqualTo(327682)
        assertThat(ChargePlugSpec.ITEM).isEqualTo(26)
    }

    @Test
    fun `given the values read on the car, when decoding power, then off, ACC or READY`() {
        assertThat(PowerStateSpec.decode(1)).isEqualTo(PowerState.OFF)
        assertThat(PowerStateSpec.decode(2)).isEqualTo(PowerState.ACC)
        assertThat(PowerStateSpec.decode(4)).isEqualTo(PowerState.READY)
    }

    @Test
    fun `given an unknown or missing power value, when decoding, then returns null`() {
        assertThat(PowerStateSpec.decode(0)).isNull()
        assertThat(PowerStateSpec.decode(3)).isNull()
        assertThat(PowerStateSpec.decode(null)).isNull()
    }

    @Test
    fun `given zero, when decoding the plug, then it is unplugged`() {
        assertThat(ChargePlugSpec.connectedOrNull(0)).isFalse()
    }

    @Test
    fun `given one to three, when decoding the plug, then it is plugged in`() {
        assertThat(ChargePlugSpec.connectedOrNull(1)).isTrue()
        assertThat(ChargePlugSpec.connectedOrNull(3)).isTrue()
    }

    @Test
    fun `given a missing or implausible plug value, when decoding, then returns null`() {
        assertThat(ChargePlugSpec.connectedOrNull(null)).isNull()
        assertThat(ChargePlugSpec.connectedOrNull(4)).isNull()
        assertThat(ChargePlugSpec.connectedOrNull(255)).isNull()
    }
}
