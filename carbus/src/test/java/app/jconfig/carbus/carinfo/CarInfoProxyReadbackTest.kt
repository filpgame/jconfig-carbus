package app.jconfig.carbus.carinfo

import android.os.BadParcelableException
import android.os.Bundle
import com.desaysv.ivi.extra.project.carinfo.CarSettingID
import com.desaysv.ivi.extra.project.carinfo.proxy.CarInfoProxy as VendorCarInfoProxy
import com.desaysv.ivi.vdb.client.VDBus
import com.desaysv.ivi.vdb.event.VDEvent
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.unmockkConstructor
import io.mockk.unmockkStatic
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class CarInfoProxyReadbackTest {

    private val bus = mockk<VDBus>()
    private val vendor = mockk<VendorCarInfoProxy>(relaxed = true)
    private val module = VDEventCarInfo.MODULE_CAR_SETTING
    private val item = CarSettingID.ID_CAR_WINDOW_PROHIBIT

    @BeforeEach
    fun setUp() {
        CarInfoProxy.resetForTest()
        mockkStatic(VDBus::class)
        mockkStatic(VendorCarInfoProxy::class)
        mockkConstructor(Bundle::class)
        every { VDBus.getDefault() } returns bus
        every { VendorCarInfoProxy.getInstance() } returns vendor
        every { vendor.isServiceConnnected } returns true
        every { vendor.getItemValue(any(), any()) } returns 0
        every { anyConstructed<Bundle>().putInt(any(), any()) } just runs
    }

    @AfterEach
    fun tearDown() {
        CarInfoProxy.resetForTest()
        unmockkConstructor(Bundle::class)
        unmockkStatic(VendorCarInfoProxy::class)
        unmockkStatic(VDBus::class)
    }

    @ParameterizedTest
    @ValueSource(strings = ["event", "payload", "value", "empty"])
    fun `given missing readback, when reading nullable, then unknown and legacy zero`(
        missing: String
    ) {
        val response = when (missing) {
            "event" -> null
            "payload" -> mockk<VDEvent> { every { payload } returns null }
            "value" -> reply(null)
            else -> reply(intArrayOf())
        }
        every { bus.getOnce(any<VDEvent>()) } returns response

        assertThat(CarInfoProxy.getItemValueOrNull(module, item)).isNull()
        assertThat(CarInfoProxy.getItemValue(module, item)).isEqualTo(0)
        assertThat(CarInfoProxy.isServiceConnected()).isTrue()
    }

    @ParameterizedTest
    @ValueSource(ints = [0, 1, 7])
    fun `given real value array, when reading, then preserves first value`(value: Int) {
        every { bus.getOnce(any<VDEvent>()) } returns reply(intArrayOf(value, 99))

        assertThat(CarInfoProxy.getItemValueOrNull(module, item)).isEqualTo(value)
        assertThat(CarInfoProxy.getItemValue(module, item)).isEqualTo(value)
    }

    @Test
    fun `given item read, when requesting bus, then sends module and command id`() {
        every { bus.getOnce(any<VDEvent>()) } returns reply(intArrayOf(1))

        assertThat(CarInfoProxy.getItemValueOrNull(module, item)).isEqualTo(1)

        verify(exactly = 1) { anyConstructed<Bundle>().putInt("CMD_ID", 168) }
        verify(exactly = 1) { bus.getOnce(match<VDEvent> { it.id == module }) }
        verify(exactly = 0) { vendor.getItemValue(any(), any()) }
    }

    @Test
    fun `given transient read failure, when retried, then recovers without resolving again`() {
        every { bus.getOnce(any<VDEvent>()) } throws IllegalStateException("temporary IPC failure")

        assertThat(CarInfoProxy.getItemValueOrNull(module, item)).isNull()
        assertThat(CarInfoProxy.isServiceConnected()).isTrue()

        every { bus.getOnce(any<VDEvent>()) } returns reply(intArrayOf(1))

        assertThat(CarInfoProxy.getItemValueOrNull(module, item)).isEqualTo(1)
        verify(exactly = 1) { VendorCarInfoProxy.getInstance() }
    }

    @Test
    fun `given malformed payload, when retried, then returns unknown before recovering`() {
        val data = mockk<Bundle> {
            every { getIntArray("VALUE") } throws BadParcelableException("invalid payload")
        }
        val response = mockk<VDEvent> { every { payload } returns data }
        every { bus.getOnce(any<VDEvent>()) } returns response

        assertThat(CarInfoProxy.getItemValueOrNull(module, item)).isNull()
        assertThat(CarInfoProxy.isServiceConnected()).isTrue()

        every { bus.getOnce(any<VDEvent>()) } returns reply(intArrayOf(1))

        assertThat(CarInfoProxy.getItemValueOrNull(module, item)).isEqualTo(1)
        verify(exactly = 1) { VendorCarInfoProxy.getInstance() }
    }

    private fun reply(values: IntArray?): VDEvent {
        val data = mockk<Bundle> { every { getIntArray("VALUE") } returns values }
        return mockk { every { payload } returns data }
    }
}
