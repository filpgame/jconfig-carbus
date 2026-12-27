package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.CarBus
import app.jconfig.carbus.carinfo.CarBusMock
import app.jconfig.carbus.carinfo.SentItem
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import org.junit.jupiter.api.Test

class ToggleSpecTest {
    private val switch = ToggleSpec(327690, 18, 1, 2, readOn = setOf(0), readOff = setOf(1, 2))
    private val press = ToggleSpec(327690, 80, 1, 1, readOn = setOf(1), readOff = setOf(0, 2))

    private fun car(item: Int, raw: Int) = CarBusMock(mapOf(CarBusMock.key(327690, item) to raw))

    private fun unread() = mockk<CarBus> {
        every { getItemValueOrNull(any(), any()) } returns null
        every { sendItemValue(any(), any(), any()) } just runs
    }

    @Test
    fun `given a reading, when decoding, then on, off or unknown`() {
        assertThat(listOf(0, 1, 2, 9, null).map(switch::isOn)).containsExactly(true, false, false, null, null).inOrder()
    }

    @Test
    fun `given a switch in the other state, when sent, then its own command goes out`() {
        val car = car(18, raw = 1)

        assertThat(switch.send(car.bus, on = true)).isTrue()
        assertThat(car.sent).containsExactly(SentItem(327690, 18, 1))
    }

    @Test
    fun `given a control already there, when sent, then nothing goes out`() {
        val switchCar = car(18, raw = 0)
        val pressCar = car(80, raw = 1)

        assertThat(switch.send(switchCar.bus, on = true)).isFalse()
        assertThat(press.send(pressCar.bus, on = true)).isFalse()
        assertThat(switchCar.sent + pressCar.sent).isEmpty()
    }

    @Test
    fun `given an unknown state, when sent, then a switch goes out and a press does not`() {
        val bus = unread()

        assertThat(switch.send(bus, on = false)).isTrue()
        assertThat(press.send(bus, on = false)).isFalse()
        verify(exactly = 1) { bus.sendItemValue(327690, 18, 2) }
        verify(exactly = 0) { bus.sendItemValue(327690, 80, any()) }
    }

    @Test
    fun `given a press that is on, when turned off, then the same press goes out`() {
        val car = car(80, raw = 1)

        assertThat(press.isPress).isTrue()
        assertThat(press.send(car.bus, on = false)).isTrue()
        assertThat(car.sent).containsExactly(SentItem(327690, 80, 1))
    }
}
