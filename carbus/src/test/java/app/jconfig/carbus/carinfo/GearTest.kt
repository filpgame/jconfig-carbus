package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource

class GearTest {

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource("1, P", "2, R", "3, N", "4, D")
    fun `given a gearbox code, when decoding, then the matching gear is returned`(
        code: Int,
        expected: Gear
    ) {
        assertThat(Gear.fromCode(code)).isEqualTo(expected)
    }

    @ParameterizedTest
    @ValueSource(ints = [Int.MIN_VALUE, -1, 0, 5, 6, 99, Int.MAX_VALUE])
    fun `given an unlisted code, when decoding, then the gear is unknown`(code: Int) {
        assertThat(Gear.fromCode(code)).isEqualTo(Gear.UNKNOWN)
    }

    @Test
    fun `given no reading, when decoding, then the gear is unknown`() {
        assertThat(Gear.fromCode(null)).isEqualTo(Gear.UNKNOWN)
    }

    @ParameterizedTest
    @EnumSource(Gear::class)
    fun `given a gear, when decoding its code, then the same gear comes back`(gear: Gear) {
        assertThat(Gear.fromCode(gear.code)).isEqualTo(gear)
    }

    @Test
    fun `given the gears, when reading their codes, then they follow P-R-N-D`() {
        assertThat(Gear.entries.map { it.code }).containsExactly(1, 2, 3, 4, null).inOrder()
    }

    @ParameterizedTest(name = "{0} stationary {1}")
    @CsvSource("P, true", "R, false", "N, true", "D, false", "UNKNOWN, false")
    fun `given a gear, when asking if parked, then only P and N are stationary`(
        gear: Gear,
        stationary: Boolean
    ) {
        assertThat(gear.isStationary).isEqualTo(stationary)
    }
}
