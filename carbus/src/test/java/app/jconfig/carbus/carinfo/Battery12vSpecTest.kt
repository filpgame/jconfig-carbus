package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class Battery12vSpecTest {

    @ParameterizedTest
    @CsvSource("38,0,12.5", "40,0,13.0", "48,128,15.125", "12,0,6.0")
    fun `given IBS voltage bytes, when decoding, then returns volts`(
        high: Int,
        low: Int,
        volts: Double
    ) {
        assertThat(Battery12vSpec.toVolts(intArrayOf(high, low))).isEqualTo(volts)
    }

    @Test
    fun `given wrong array size, when decoding voltage, then returns null`() {
        assertThat(Battery12vSpec.toVolts(IntArray(0))).isNull()
        assertThat(Battery12vSpec.toVolts(intArrayOf(38))).isNull()
        assertThat(Battery12vSpec.toVolts(intArrayOf(38, 0, 0))).isNull()
    }

    @ParameterizedTest
    @CsvSource("255,255", "0,0", "11,255", "70,0")
    fun `given sentinel or implausible bytes, when decoding, then returns null`(
        high: Int,
        low: Int
    ) {
        assertThat(Battery12vSpec.toVolts(intArrayOf(high, low))).isNull()
    }
}
