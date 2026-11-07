package app.jconfig.carbus.catalog

/**
 * One VDBus event: its numeric id, the domain (service) it belongs to and its constant name
 * in `com.desaysv.ivi.vdb.event.id.<domain>.VDEvent*`.
 */
data class CarEvent(
    val domain: String,
    val id: Int,
    val name: String,
    val direction: Direction
)
