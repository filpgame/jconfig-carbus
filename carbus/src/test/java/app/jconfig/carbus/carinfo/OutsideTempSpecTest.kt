package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class OutsideTempSpecTest {

    @ParameterizedTest
    @CsvSource("0,-55", "110,0", "149,19", "150,20", "160,25", "164,27")
    fun `given raw bus value, when decoding, then returns whole celsius`(raw: Int, celsius: Int) {
        assertThat(OutsideTempSpec.toCelsius(raw)).isEqualTo(celsius)
    }
}
