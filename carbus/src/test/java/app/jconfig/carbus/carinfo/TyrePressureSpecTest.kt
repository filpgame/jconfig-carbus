package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class TyrePressureSpecTest {

    @Test
    fun `given the array read on the car, when decoding, then only front left reported`() {
        val tyres = TyrePressureSpec.pressures(intArrayOf(165, 255, 255, 255))

        assertThat(tyres.frontLeftKpa).isWithin(1e-9).of(226.545)
        assertThat(tyres.frontRightKpa).isNull()
        assertThat(tyres.rearLeftKpa).isNull()
        assertThat(tyres.rearRightKpa).isNull()
    }

    @Test
    fun `given four reported tyres, when decoding, then keeps the vendor's order`() {
        val tyres = TyrePressureSpec.pressures(intArrayOf(160, 161, 162, 163))

        assertThat(tyres.frontLeftKpa).isWithin(1e-9).of(160 * 1.373)
        assertThat(tyres.frontRightKpa).isWithin(1e-9).of(161 * 1.373)
        assertThat(tyres.rearLeftKpa).isWithin(1e-9).of(162 * 1.373)
        assertThat(tyres.rearRightKpa).isWithin(1e-9).of(163 * 1.373)
    }

    @Test
    fun `given a short array or zeros, when decoding, then no tyre is known`() {
        assertThat(TyrePressureSpec.pressures(IntArray(0))).isEqualTo(TyrePressures())
        assertThat(TyrePressureSpec.pressures(intArrayOf(165, 165, 165))).isEqualTo(TyrePressures())
        assertThat(TyrePressureSpec.pressures(intArrayOf(0, 0, 0, 0)).isEmpty).isTrue()
    }

    @Test
    fun `given the item, when reading, then it is read only info 140`() {
        assertThat(TyrePressureSpec.MODULE).isEqualTo(327684)
        assertThat(TyrePressureSpec.ITEM).isEqualTo(140)
    }
}
