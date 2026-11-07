package app.jconfig.carbus.vdbus

/** Minimal car-bus seam. Speaks Maps (no Android types) so callers are
 *  unit-testable on the JVM. Real impl converts to VDEvent/Bundle. */
interface Bus {
    fun bind(serviceType: String): Boolean
    fun set(id: Int, payload: Map<String, Any>)
    fun getOnce(id: Int): Map<String, Any>?
    fun subscribe(id: Int, cb: EventCallback)
}
