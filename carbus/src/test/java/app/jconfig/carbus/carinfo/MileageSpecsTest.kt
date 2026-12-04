package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class MileageSpecsTest {

    @Test
    fun `when reading the item ids, then match the vendor contract`() {
        assertThat(TripDistanceSpec.MODULE).isEqualTo(327684)
        assertThat(TripDistanceSpec.ITEM).isEqualTo(28)
        assertThat(EvMileageSpec.MODULE).isEqualTo(327682)
        assertThat(EvMileageSpec.ITEM).isEqualTo(54)
        assertThat(HevMileageSpec.MODULE).isEqualTo(327682)
        assertThat(HevMileageSpec.ITEM).isEqualTo(50)
        assertThat(ServiceDueSpec.MODULE).isEqualTo(327684)
        assertThat(ServiceDueSpec.ITEM_DISTANCE).isEqualTo(93)
        assertThat(ServiceDueSpec.ITEM_DAYS).isEqualTo(94)
    }

    @Test
    fun `given the trip meter bytes, when decoding, then reads tenths of a km`() {
        assertThat(TripDistanceSpec.kmOrNull(intArrayOf(0, 0, 4, 210))).isWithin(1e-9).of(123.4)
        assertThat(TripDistanceSpec.kmOrNull(intArrayOf(0))).isWithin(1e-9).of(0.0)
    }

    @Test
    fun `given every byte 0xff or none, when decoding a counter, then returns null`() {
        assertThat(TripDistanceSpec.kmOrNull(intArrayOf(0xff, 0xff, 0xff, 0xff))).isNull()
        assertThat(EvMileageSpec.kmOrNull(IntArray(0))).isNull()
        assertThat(HevMileageSpec.kmOrNull(intArrayOf(0xff, 0xff))).isNull()
    }

    @Test
    fun `given lifetime counters, when decoding, then reads km big-endian`() {
        assertThat(EvMileageSpec.kmOrNull(intArrayOf(0, 0, 0x30, 0x39))).isEqualTo(12_345L)
        assertThat(HevMileageSpec.kmOrNull(intArrayOf(0, 1, 0, 0))).isEqualTo(65_536L)
    }

    @Test
    fun `given service counters, when decoding, then keeps only plausible values`() {
        assertThat(ServiceDueSpec.kmOrNull(intArrayOf(0x27, 0x10))).isEqualTo(10_000L)
        assertThat(ServiceDueSpec.kmOrNull(intArrayOf(0, 0xc3, 0x50))).isEqualTo(50_000L)
        assertThat(ServiceDueSpec.kmOrNull(intArrayOf(0, 0xc3, 0x51))).isNull()
        assertThat(ServiceDueSpec.daysOrNull(intArrayOf(1, 0x6d))).isEqualTo(365L)
        assertThat(ServiceDueSpec.daysOrNull(intArrayOf(5, 0xdd))).isNull()
        assertThat(ServiceDueSpec.daysOrNull(intArrayOf(0xff, 0xff))).isNull()
    }

    @Test
    fun `given the car's counters of 2026-11-20, when summed, then make the odometer`() {
        val ev = EvMileageSpec.kmOrNull(intArrayOf(0, 0, 62, 6))
        val hev = HevMileageSpec.kmOrNull(intArrayOf(0, 0, 79, 127))

        assertThat(ev).isEqualTo(15_878L)
        assertThat(hev).isEqualTo(20_351L)
        assertThat(ev!! + hev!!).isEqualTo(36_229L)
    }

    @Test
    fun `given the car's service counters of 2026-11-20, when decoding, then match it`() {
        assertThat(ServiceDueSpec.kmOrNull(intArrayOf(15, 80))).isEqualTo(3_920L)
        assertThat(ServiceDueSpec.daysOrNull(intArrayOf(0, 234))).isEqualTo(234L)
    }
}
