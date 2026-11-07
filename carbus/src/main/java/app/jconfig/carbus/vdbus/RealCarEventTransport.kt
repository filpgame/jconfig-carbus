package app.jconfig.carbus.vdbus

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** VDBus-backed event transport for the real head unit. */
class RealCarEventTransport(
    private val bus: Bus = RealBus(),
    private val connectionManagers: ConnectionManagers
) : CarEventTransport {
    private val connections = mutableMapOf<String, ConnectionManager>()
    private val disconnected = MutableStateFlow(ConnectionState.DISCONNECTED).asStateFlow()

    override fun bindDomain(domain: String) {
        val serviceType = DomainService.serviceTypeFor(domain) ?: return
        connections.getOrPut(domain) { connectionManagers.forService(serviceType) }.bind()
    }

    override fun unbindDomain(domain: String) {
        connections.remove(domain)?.unbind()
    }

    override fun connectionState(domain: String): StateFlow<ConnectionState> =
        connections[domain]?.state ?: disconnected

    override fun getOnce(id: Int): Map<String, Any>? = bus.getOnce(id)

    override fun set(id: Int, payload: Map<String, Any>) {
        bus.set(id, payload)
    }

    override fun subscribe(id: Int, callback: EventCallback) {
        bus.subscribe(id, callback)
    }
}
