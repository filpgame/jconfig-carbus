package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class ReadOnlyCountersTest {

    @Test
    fun `given four big-endian bytes, when decoding a counter, then scales the value`() {
        val decoded = ReadOnlyCounters.decodeCounter(intArrayOf(0, 0, 0x30, 0x39), 0.1)

        assertThat(decoded).isWithin(1e-9).of(1234.5)
    }

    @Test
    fun `given the all-ones sentinel, when decoding a counter, then it is unavailable`() {
        val decoded = ReadOnlyCounters.decodeCounter(intArrayOf(0xff, 0xff, 0xff, 0xff), 1.0)

        assertThat(decoded).isNull()
    }

    @Test
    fun `given fewer than four bytes, when decoding a counter, then it is unavailable`() {
        assertThat(ReadOnlyCounters.decodeCounter(intArrayOf(1, 2, 3), 1.0)).isNull()
    }

    @Test
    fun `given a negative sign byte, when decoding power, then the value is negative`() {
        val decoded = ReadOnlyCounters.decodeAveragePower(intArrayOf(0, 125, 0, 1))

        assertThat(decoded).isWithin(1e-9).of(-12.5)
    }

    @Test
    fun `given the 0xFFFF magnitude, when decoding power, then it is unavailable`() {
        assertThat(ReadOnlyCounters.decodeAveragePower(intArrayOf(0xff, 0xff, 0, 0))).isNull()
    }

    @Test
    fun `given an invalid sign byte, when decoding power, then it is unavailable`() {
        assertThat(ReadOnlyCounters.decodeAveragePower(intArrayOf(0, 125, 0, 7))).isNull()
    }

    @Test
    fun `given a bus array, when reading the odometer, then whole km are returned`() {
        val mock = CarBusMock(
            preloadedArrays = mapOf(
                CarBusMock.key(VDEventCarInfo.MODULE_READONLY_INFO, 71) to intArrayOf(0, 0, 3, 232)
            )
        )

        assertThat(ReadOnlyCounters.odometerKm(mock.bus)).isWithin(1e-9).of(1000.0)
    }
}
