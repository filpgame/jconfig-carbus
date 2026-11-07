package app.jconfig.carbus.vdbus

import com.desaysv.ivi.vdb.client.VDBus
import com.desaysv.ivi.vdb.client.bind.VDServiceDef.ServiceType
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class AndroidVdbusConnectionGatewayTest {

    private val bus = mockk<VDBus>(relaxed = true)

    @BeforeEach
    fun setUp() {
        mockkStatic(VDBus::class)
        every { VDBus.getDefault() } returns bus
        every { bus.bindService(any()) } returns true
    }

    @AfterEach
    fun tearDown() {
        unmockkStatic(VDBus::class)
    }

    @Test
    fun `given a refused domain, when its manager binds, then VDBus is never reached`() {
        val managers = managers(VdbusServiceAvailability { it != ServiceType.BT })
        val manager = managers.forService(ServiceType.BT)

        manager.bind()
        manager.unbind()

        assertThat(manager.state.value).isEqualTo(ConnectionState.FAILED)
        verify(exactly = 0) { VDBus.getDefault() }
    }

    @Test
    fun `given a startable domain, when binding, then listener registers before bind`() {
        val manager = managers(VdbusServiceAvailability { true }).forService(ServiceType.BT)

        manager.bind()

        verifyOrder {
            bus.registerVDBindListener(any())
            bus.bindService(ServiceType.BT)
        }
        verify(exactly = 1) { bus.bindService(ServiceType.BT) }
    }

    @Test
    fun `given the availability probe throws, when checking, then bind proceeds`() {
        val gateway = AndroidVdbusConnectionGateway { error("probe") }

        assertThat(gateway.isStartable(ServiceType.BT)).isTrue()
    }

    private fun managers(availability: VdbusServiceAvailability): ConnectionManagers {
        val gateway = AndroidVdbusConnectionGateway(availability)
        return ConnectionManagers(gateway, ServiceConnectionLeases(gateway))
    }
}
