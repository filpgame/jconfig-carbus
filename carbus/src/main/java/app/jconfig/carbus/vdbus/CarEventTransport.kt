package app.jconfig.carbus.vdbus

import kotlinx.coroutines.flow.StateFlow

/** The domain-aware event transport behind [CarEventClient]: real or mock. */
interface CarEventTransport {
    fun bindDomain(domain: String)

    fun unbindDomain(domain: String)

    fun connectionState(domain: String): StateFlow<ConnectionState>

    fun getOnce(id: Int): Map<String, Any>?

    fun set(id: Int, payload: Map<String, Any>)

    fun subscribe(id: Int, callback: EventCallback)
}
