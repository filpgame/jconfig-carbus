package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class CabinTempSpecTest {
    @Test
    fun `given spec constants, when reading bounds, then match on-car confirmed values`() {
        assertThat(CabinTempSpec.MIN).isEqualTo(16)
        assertThat(CabinTempSpec.MAX).isEqualTo(30)
        assertThat(CabinTempSpec.STEP).isEqualTo(1)
        assertThat(CabinTempSpec.LOW).isEqualTo(15)
        assertThat(CabinTempSpec.HIGH).isEqualTo(31)
    }

    @Test
    fun `given protocol endpoints, when validating, then low and high are valid`() {
        assertThat(CabinTempSpec.isValid(CabinTempSpec.LOW)).isTrue()
        assertThat(CabinTempSpec.isValid(CabinTempSpec.HIGH)).isTrue()
    }

    @Test
    fun `given bounds and neighbors, when validating, then bounds valid and neighbors not`() {
        assertThat(CabinTempSpec.isValid(16)).isTrue()
        assertThat(CabinTempSpec.isValid(30)).isTrue()
        assertThat(CabinTempSpec.isValid(14)).isFalse()
        assertThat(CabinTempSpec.isValid(32)).isFalse()
    }

    @Test
    fun `given out of range values, when clamping, then pins to range`() {
        assertThat(CabinTempSpec.clamp(10)).isEqualTo(15)
        assertThat(CabinTempSpec.clamp(40)).isEqualTo(31)
        assertThat(CabinTempSpec.clamp(22)).isEqualTo(22)
    }
}
