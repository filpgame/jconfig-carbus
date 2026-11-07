package app.jconfig.carbus.vdbus

import com.desaysv.ivi.vdb.client.bind.VDServiceDef.ServiceType
import com.desaysv.ivi.vdb.client.listener.VDBindListener
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class ConnectionManagerTest {

    @Test
    fun `given two BT owners, when first releases, then connection stays bound`() {
        val gateway = RecordingVdbusConnectionGateway()
        val leases = ServiceConnectionLeases(gateway)
        val first = ConnectionManager(ServiceType.BT, gateway, leases)
        val second = ConnectionManager(ServiceType.BT, gateway, leases)

        first.bind()
        second.bind()
        first.unbind()

        assertThat(gateway.bindCalls).isEqualTo(1)
        assertThat(gateway.unbindCalls).isEqualTo(0)

        second.unbind()

        assertThat(gateway.unbindCalls).isEqualTo(1)
    }

    @Test
    fun `given one owner, when bind and unbind repeat, then operations are idempotent`() {
        val gateway = RecordingVdbusConnectionGateway()
        val leases = ServiceConnectionLeases(gateway)
        val manager = ConnectionManager(ServiceType.BT, gateway, leases)

        manager.bind()
        manager.bind()
        manager.unbind()
        manager.unbind()

        assertThat(gateway.bindCalls).isEqualTo(1)
        assertThat(gateway.unbindCalls).isEqualTo(1)
        assertThat(gateway.registeredListeners).isEmpty()
    }

    @Test
    fun `given rejected bind, when another owner binds, then connection retries`() {
        val gateway = RecordingVdbusConnectionGateway(accepted = false)
        val leases = ServiceConnectionLeases(gateway)
        val first = ConnectionManager(ServiceType.BT, gateway, leases)
        val second = ConnectionManager(ServiceType.BT, gateway, leases)

        first.bind()
        gateway.accepted = true
        second.bind()

        assertThat(gateway.bindCalls).isEqualTo(2)
        assertThat(first.state.value).isEqualTo(ConnectionState.FAILED)
        assertThat(second.state.value).isEqualTo(ConnectionState.CONNECTED)

        second.unbind()
    }

    @Test
    fun `given rejected unbind, when unbinding again, then release is retried`() {
        val gateway = RecordingVdbusConnectionGateway(unbindAccepted = false)
        val leases = ServiceConnectionLeases(gateway)
        val manager = ConnectionManager(ServiceType.BT, gateway, leases)
        manager.bind()

        manager.unbind()
        gateway.unbindAccepted = true
        manager.unbind()

        assertThat(gateway.unbindCalls).isEqualTo(2)
        assertThat(gateway.registeredListeners).isEmpty()
        assertThat(manager.state.value).isEqualTo(ConnectionState.DISCONNECTED)
    }

    @Test
    fun `given unbind throws, when unbinding again, then lease remains retryable`() {
        val gateway = RecordingVdbusConnectionGateway(throwOnUnbind = true)
        val leases = ServiceConnectionLeases(gateway)
        val manager = ConnectionManager(ServiceType.BT, gateway, leases)
        manager.bind()

        manager.unbind()
        gateway.throwOnUnbind = false
        manager.unbind()

        assertThat(gateway.unbindCalls).isEqualTo(2)
        assertThat(manager.state.value).isEqualTo(ConnectionState.DISCONNECTED)
    }

    @Test
    fun `given unstartable service, when binding, then vendor bind is skipped`() {
        val gateway = RecordingVdbusConnectionGateway(availability = { false })
        val leases = ServiceConnectionLeases(gateway)
        val manager = ConnectionManager(ServiceType.BT, gateway, leases)

        manager.bind()

        assertThat(gateway.bindCalls).isEqualTo(0)
        assertThat(gateway.registeredListeners).isEmpty()
        assertThat(manager.state.value).isEqualTo(ConnectionState.FAILED)

        manager.unbind()

        assertThat(gateway.unbindCalls).isEqualTo(0)
    }

    @Test
    fun `given connected probe throws, when binding, then listener and lease remain active`() {
        val gateway = RecordingVdbusConnectionGateway(throwOnIsConnected = true)
        val leases = ServiceConnectionLeases(gateway)
        val manager = ConnectionManager(ServiceType.BT, gateway, leases)

        manager.bind()

        assertThat(manager.state.value).isEqualTo(ConnectionState.CONNECTING)
        assertThat(gateway.registeredListeners).hasSize(1)

        gateway.throwOnIsConnected = false
        manager.unbind()
        assertThat(gateway.unbindCalls).isEqualTo(1)
    }

    @Test
    fun `given a refused domain, when its factory manager binds, then gateway never binds`() {
        val gateway = RecordingVdbusConnectionGateway(
            availability = { it != ServiceType.BT }
        )
        val managers = ConnectionManagers(gateway, ServiceConnectionLeases(gateway))
        val refused = managers.forService(ServiceType.BT)
        val startable = managers.forService(ServiceType.CAR_LAN)

        refused.bind()
        startable.bind()

        assertThat(refused.state.value).isEqualTo(ConnectionState.FAILED)
        assertThat(startable.state.value).isEqualTo(ConnectionState.CONNECTED)
        assertThat(gateway.calls).containsExactly("register", "bind CAR_LAN").inOrder()
    }

    @Test
    fun `given two managers from one factory, when both bind, then vendor binds once`() {
        val gateway = RecordingVdbusConnectionGateway()
        val managers = ConnectionManagers(gateway, ServiceConnectionLeases(gateway))
        val first = managers.forService(ServiceType.BT)
        val second = managers.forService(ServiceType.BT)

        first.bind()
        second.bind()
        first.unbind()

        assertThat(gateway.bindCalls).isEqualTo(1)
        assertThat(gateway.unbindCalls).isEqualTo(0)
        assertThat(second.state.value).isEqualTo(ConnectionState.CONNECTED)
    }

    @Test
    fun `given startable domain, when binding, then listener registers before bind`() {
        val gateway = RecordingVdbusConnectionGateway()
        val manager = ConnectionManager(ServiceType.BT, gateway, ServiceConnectionLeases(gateway))

        manager.bind()

        assertThat(gateway.calls).containsExactly("register", "bind BT").inOrder()
    }

    private class RecordingVdbusConnectionGateway(
        var accepted: Boolean = true,
        var unbindAccepted: Boolean = true,
        var throwOnUnbind: Boolean = false,
        var throwOnIsConnected: Boolean = false,
        private val availability: VdbusServiceAvailability = VdbusServiceAvailability { true }
    ) : VdbusConnectionGateway {
        var bindCalls = 0
        var unbindCalls = 0
        var connected = false
        val registeredListeners = mutableSetOf<VDBindListener>()
        val calls = mutableListOf<String>()

        override fun isStartable(serviceType: ServiceType): Boolean =
            availability.isStartable(serviceType)

        override fun register(listener: VDBindListener) {
            calls += "register"
            registeredListeners += listener
        }

        override fun unregister(listener: VDBindListener) {
            registeredListeners -= listener
        }

        override fun bind(serviceType: ServiceType): Boolean {
            calls += "bind $serviceType"
            bindCalls += 1
            connected = accepted
            return accepted
        }

        override fun unbind(serviceType: ServiceType): Boolean {
            unbindCalls += 1
            if (throwOnUnbind) error("unbind")
            connected = false
            return unbindAccepted
        }

        override fun isConnected(serviceType: ServiceType): Boolean {
            if (throwOnIsConnected) error("connected")
            return connected
        }
    }
}
