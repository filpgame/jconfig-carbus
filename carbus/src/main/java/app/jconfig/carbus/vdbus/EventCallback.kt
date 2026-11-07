package app.jconfig.carbus.vdbus

/** Notified when a subscribed car event fires. */
fun interface EventCallback {
    fun onEvent(id: Int, payload: Map<String, Any>)
}
