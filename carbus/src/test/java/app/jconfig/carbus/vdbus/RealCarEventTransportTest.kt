package app.jconfig.carbus.vdbus

import com.desaysv.ivi.vdb.client.bind.VDServiceDef.ServiceType
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.jupiter.api.Test

class RealCarEventTransportTest {

    @Test
    fun `given unbound domains, when reading state, then shared flow is reused`() {
        val transport = RealCarEventTransport(
            bus = mockk(relaxed = true),
            connectionManagers = mockk()
        )

        val first = transport.connectionState("missing")
        val second = transport.connectionState("other")

        assertThat(second).isSameInstanceAs(first)
        assertThat(first.value).isEqualTo(ConnectionState.DISCONNECTED)
    }

    @Test
    fun `given unknown domain, when binding, then manager is not created`() {
        val managers = mockk<ConnectionManagers>()
        val transport = RealCarEventTransport(
            bus = mockk(relaxed = true),
            connectionManagers = managers
        )

        transport.bindDomain("missing")

        verify(exactly = 0) { managers.forService(any()) }
    }

    @Test
    fun `given bound domain, when unbinding, then shared flow is restored`() {
        val manager = mockk<ConnectionManager>()
        val managerState = MutableStateFlow(ConnectionState.CONNECTED)
        every { manager.state } returns managerState
        every { manager.bind() } just runs
        every { manager.unbind() } just runs
        val managers = mockk<ConnectionManagers>()
        every { managers.forService(ServiceType.NAVI) } returns manager
        val transport = RealCarEventTransport(
            bus = mockk(relaxed = true),
            connectionManagers = managers
        )
        val disconnected = transport.connectionState("missing")

        transport.bindDomain("navi")
        val bound = transport.connectionState("navi")
        transport.unbindDomain("navi")

        assertThat(bound).isSameInstanceAs(managerState)
        assertThat(transport.connectionState("navi")).isSameInstanceAs(disconnected)
        verify(exactly = 1) { managers.forService(ServiceType.NAVI) }
        verify(exactly = 1) { manager.bind() }
        verify(exactly = 1) { manager.unbind() }
    }

    @Test
    fun `given bus operations, when dispatching, then transport delegates unchanged`() {
        val bus = mockk<Bus>()
        val payload = mapOf<String, Any>("value" to 42)
        val callback = EventCallback { _, _ -> }
        every { bus.getOnce(7) } returns payload
        every { bus.set(7, payload) } just runs
        every { bus.subscribe(7, callback) } just runs
        val transport = RealCarEventTransport(bus = bus, connectionManagers = mockk())

        val result = transport.getOnce(7)
        transport.set(7, payload)
        transport.subscribe(7, callback)

        assertThat(result).isEqualTo(payload)
        verify(exactly = 1) { bus.getOnce(7) }
        verify(exactly = 1) { bus.set(7, payload) }
        verify(exactly = 1) { bus.subscribe(7, callback) }
    }
}
