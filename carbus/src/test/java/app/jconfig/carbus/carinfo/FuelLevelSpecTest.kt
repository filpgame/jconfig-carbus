package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class FuelLevelSpecTest {

    @Test
    fun `given the on-car array, when decoding, then reads tenths of a percent`() {
        assertThat(FuelLevelSpec.percentOrNull(intArrayOf(0, 190))).isEqualTo(19.0)
        assertThat(FuelLevelSpec.percentOrNull(intArrayOf(2, 108))).isEqualTo(62.0)
        assertThat(FuelLevelSpec.percentOrNull(intArrayOf(0, 0))).isEqualTo(0.0)
        assertThat(FuelLevelSpec.percentOrNull(intArrayOf(3, 232))).isEqualTo(100.0)
    }

    @Test
    fun `given invalid arrays, when decoding, then returns null`() {
        assertThat(FuelLevelSpec.percentOrNull(intArrayOf(3, 233))).isNull()
        assertThat(FuelLevelSpec.percentOrNull(intArrayOf(255, 255))).isNull()
        assertThat(FuelLevelSpec.percentOrNull(intArrayOf(190))).isNull()
        assertThat(FuelLevelSpec.percentOrNull(IntArray(0))).isNull()
    }

    @ParameterizedTest
    @CsvSource("62,55,34.1", "100,60,60.0", "0,51,0.0", "50,20,10.0", "50,150,75.0", "19,60,11.4")
    fun `given level and capacity, when converting, then returns litres`(
        percent: Double,
        capacity: Int,
        litres: Double
    ) {
        assertThat(FuelLevelSpec.litres(percent, capacity)).isWithin(1e-9).of(litres)
    }

    @Test
    fun `given missing level or invalid capacity, when converting, then returns null`() {
        assertThat(FuelLevelSpec.litres(null, 55)).isNull()
        assertThat(FuelLevelSpec.litres(62.0, null)).isNull()
        assertThat(FuelLevelSpec.litres(62.0, 19)).isNull()
        assertThat(FuelLevelSpec.litres(62.0, 151)).isNull()
    }

    @Test
    fun `given typed capacity, when parsing, then accepts whole litres in range`() {
        assertThat(FuelLevelSpec.parseCapacityL(" 55 ")).isEqualTo(55)
        assertThat(FuelLevelSpec.parseCapacityL("20")).isEqualTo(20)
        assertThat(FuelLevelSpec.parseCapacityL("150")).isEqualTo(150)
        assertThat(FuelLevelSpec.parseCapacityL("19")).isNull()
        assertThat(FuelLevelSpec.parseCapacityL("55.5")).isNull()
        assertThat(FuelLevelSpec.parseCapacityL("abc")).isNull()
        assertThat(FuelLevelSpec.parseCapacityL("")).isNull()
    }
}
