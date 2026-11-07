package app.jconfig.carbus.mock

import app.jconfig.carbus.vdbus.Bus
import app.jconfig.carbus.vdbus.CarEventTransport
import app.jconfig.carbus.vdbus.ConnectionState
import app.jconfig.carbus.vdbus.EventCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Event transport over [MockBus]: every domain binds and reports CONNECTED. */
class MockCarEventTransport(private val bus: Bus = MockBus()) : CarEventTransport {
    private val connections = mutableMapOf<String, MutableStateFlow<ConnectionState>>()
    private val disconnected = MutableStateFlow(ConnectionState.DISCONNECTED).asStateFlow()

    override fun bindDomain(domain: String) {
        bus.bind(domain)
        connections.getOrPut(domain) { MutableStateFlow(ConnectionState.CONNECTED) }.value =
            ConnectionState.CONNECTED
    }

    override fun unbindDomain(domain: String) {
        connections.remove(domain)
    }

    override fun connectionState(domain: String): StateFlow<ConnectionState> =
        connections[domain]?.asStateFlow() ?: disconnected

    override fun getOnce(id: Int): Map<String, Any>? = bus.getOnce(id)

    override fun set(id: Int, payload: Map<String, Any>) {
        bus.set(id, payload)
    }

    override fun subscribe(id: Int, callback: EventCallback) {
        bus.subscribe(id, callback)
    }
}
