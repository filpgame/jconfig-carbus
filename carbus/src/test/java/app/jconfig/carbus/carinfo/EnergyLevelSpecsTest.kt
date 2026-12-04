package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class EnergyLevelSpecsTest {

    @Test
    fun `when reading the item ids, then match the vendor contract`() {
        assertThat(DisplaySocSpec.MODULE).isEqualTo(327682)
        assertThat(DisplaySocSpec.ITEM).isEqualTo(44)
        assertThat(FuelRangeSpec.MODULE).isEqualTo(327684)
        assertThat(FuelRangeSpec.ITEM).isEqualTo(72)
        assertThat(EvRangeSpec.MODULE).isEqualTo(327682)
        assertThat(EvRangeSpec.ITEM).isEqualTo(42)
        assertThat(TotalRangeSpec.MODULE).isEqualTo(327684)
        assertThat(TotalRangeSpec.ITEM).isEqualTo(120)
    }

    @Test
    fun `given the cluster's 87 percent, when decoding the display soc, then reads it`() {
        assertThat(DisplaySocSpec.percentOrNull(intArrayOf(34, 0))).isWithin(1e-9).of(87.04)
        assertThat(DisplaySocSpec.percentOrNull(intArrayOf(39, 16))).isWithin(1e-9).of(100.0)
        assertThat(DisplaySocSpec.percentOrNull(intArrayOf(0, 0))).isWithin(1e-9).of(0.0)
    }

    @Test
    fun `given a scalar or an impossible soc, when decoding, then returns null`() {
        assertThat(DisplaySocSpec.percentOrNull(intArrayOf(34))).isNull()
        assertThat(DisplaySocSpec.percentOrNull(intArrayOf(39, 17))).isNull()
        assertThat(DisplaySocSpec.percentOrNull(IntArray(0))).isNull()
    }

    @Test
    fun `given two bytes, when decoding a range, then reads km big-endian`() {
        assertThat(FuelRangeSpec.kmOrNull(intArrayOf(1, 144))).isEqualTo(400)
        assertThat(EvRangeSpec.kmOrNull(intArrayOf(0, 85))).isEqualTo(85)
        assertThat(TotalRangeSpec.kmOrNull(intArrayOf(3, 232))).isEqualTo(1000)
    }

    @Test
    fun `given an implausible or missing range, when decoding, then returns null`() {
        assertThat(FuelRangeSpec.kmOrNull(intArrayOf(0xff, 0xff))).isNull()
        assertThat(EvRangeSpec.kmOrNull(intArrayOf(19, 137))).isNull()
        assertThat(TotalRangeSpec.kmOrNull(IntArray(0))).isNull()
        assertThat(TotalRangeSpec.kmOrNull(intArrayOf(19, 136))).isEqualTo(5000)
    }

    @Test
    fun `given the car's arrays of 2026-11-20, when decoding, then match the cluster`() {
        assertThat(DisplaySocSpec.percentOrNull(intArrayOf(4, 68))).isWithin(1e-9).of(10.92)
        assertThat(FuelRangeSpec.kmOrNull(intArrayOf(2, 202))).isEqualTo(714)
        assertThat(EvRangeSpec.kmOrNull(intArrayOf(0, 0))).isEqualTo(0)
    }

    @Test
    fun `given the car's arrays of 2026-11-21, when decoding, then match the cluster`() {
        assertThat(DisplaySocSpec.percentOrNull(intArrayOf(16, 184))).isWithin(1e-9).of(42.8)
        assertThat(EvRangeSpec.kmOrNull(intArrayOf(0, 44))).isEqualTo(44)
    }

    @Test
    fun `given the range before the car sends it, when decoding, then returns null`() {
        assertThat(FuelRangeSpec.kmOrNull(intArrayOf(240, 0))).isNull()
    }
}
