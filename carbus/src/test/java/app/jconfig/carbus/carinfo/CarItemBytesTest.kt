package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class CarItemBytesTest {

    @Test
    fun `given two or more bytes, when reading the first word, then is big-endian`() {
        assertThat(CarItemBytes.firstWordBe(intArrayOf(34, 0x1c))).isEqualTo(34 * 256 + 0x1c)
        assertThat(CarItemBytes.firstWordBe(intArrayOf(1, 2, 3))).isEqualTo(0x0102)
    }

    @Test
    fun `given one byte, when reading the first word, then is that element`() {
        assertThat(CarItemBytes.firstWordBe(intArrayOf(87))).isEqualTo(87)
        assertThat(CarItemBytes.firstWordBe(intArrayOf(300))).isEqualTo(300)
    }

    @Test
    fun `given no byte, when reading any word, then is null`() {
        assertThat(CarItemBytes.firstWordBe(IntArray(0))).isNull()
        assertThat(CarItemBytes.lastWordBe(IntArray(0))).isNull()
        assertThat(CarItemBytes.firstWordLe(IntArray(0))).isNull()
        assertThat(CarItemBytes.allBytesBe(IntArray(0))).isNull()
    }

    @Test
    fun `given bytes above 255, when reading a word, then keeps only the low byte`() {
        assertThat(CarItemBytes.firstWordBe(intArrayOf(0x101, 0x1ff))).isEqualTo(0x01ff)
        assertThat(CarItemBytes.lastWordBe(intArrayOf(0x1ab))).isEqualTo(0xab)
    }

    @Test
    fun `given several bytes, when reading the last word, then takes the last two`() {
        assertThat(CarItemBytes.lastWordBe(intArrayOf(9, 9, 0x12, 0x34))).isEqualTo(0x1234)
    }

    @Test
    fun `given a bit field, when reading little-endian, then the low byte comes first`() {
        assertThat(CarItemBytes.firstWordLe(intArrayOf(0x01, 0x80))).isEqualTo(0x8001)
        assertThat(CarItemBytes.firstWordLe(intArrayOf(0x01))).isNull()
    }

    @Test
    fun `given up to eight bytes, when reading every byte, then is big-endian`() {
        assertThat(CarItemBytes.allBytesBe(intArrayOf(0, 1, 0x86, 0xa0))).isEqualTo(100_000L)
        assertThat(CarItemBytes.allBytesBe(IntArray(8) { 0xff })).isEqualTo(-1L)
        assertThat(CarItemBytes.allBytesBe(IntArray(9) { 1 })).isNull()
    }

    @Test
    fun `given every byte 0xff, when checking for no value, then is all ones`() {
        assertThat(CarItemBytes.isAllOnes(intArrayOf(0xff, 0xff))).isTrue()
        assertThat(CarItemBytes.isAllOnes(intArrayOf(0x1ff, 0xff))).isTrue()
        assertThat(CarItemBytes.isAllOnes(intArrayOf(0xff, 0xfe))).isFalse()
        assertThat(CarItemBytes.isAllOnes(IntArray(0))).isFalse()
    }
}
