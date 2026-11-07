package app.jconfig.carbus.mock

import app.jconfig.carbus.vdbus.Bus
import app.jconfig.carbus.vdbus.EventCallback
import kotlin.math.abs

/** [Bus] for an emulator or a test, when no head unit is attached.
 *  Deterministic per id: unset ids return a canned value seeded by id; set ids
 *  echo back what was set. */
class MockBus : Bus {

    private val values = HashMap<Int, Map<String, Any>>()

    override fun bind(serviceType: String): Boolean = true

    override fun set(id: Int, payload: Map<String, Any>) {
        values[id] = payload
    }

    override fun getOnce(id: Int): Map<String, Any> =
        values[id] ?: mapOf("value" to cannedValueFor(id))

    override fun subscribe(id: Int, cb: EventCallback) {
        cb.onEvent(id, getOnce(id))
    }

    private fun cannedValueFor(id: Int): Int = if (id == SPEED_EVENT_ID) 0 else abs(id) % 100

    private companion object {
        const val SPEED_EVENT_ID = 589828
    }
}
