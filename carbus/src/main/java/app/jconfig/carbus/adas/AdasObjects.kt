package app.jconfig.carbus.adas

import android.content.Context
import app.jconfig.carbus.log.CarBusLog
import app.jconfig.carbus.vdbus.CarEventClient
import app.jconfig.carbus.vdbus.ConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * **Experimental.** The objects and lane markings the ADAS controller sends to the cluster,
 * read from the cabin messages the `carlan` service sets on its way to the QNX side
 * (see [AdasCabinMessage]).
 *
 * Not confirmed on a car yet. It only works if the `cabin` service hands those messages to
 * subscribers (or answers a get with the last one: [poll]), and only on cars whose ADAS
 * controller sends objects (ACC, AEB or lane keeping, depending on the trim). [rawMessages]
 * counts every cabin message that arrives, so a test drive shows which of the two is missing;
 * [addRawListener] lets an app record them.
 *
 * Read-only: nothing here sets an event. Like the other domain wrappers, no vendor call is made
 * unless the `cabin` domain is `CONNECTED` (a refused implicit bind kills the process): call
 * [bind], then [subscribe] until it returns true.
 */
class AdasObjects internal constructor(
    private val bindDomain: () -> Unit,
    private val connection: () -> ConnectionState,
    private val subscribeRaw: (Int, (Map<String, Any>) -> Unit) -> Unit,
    private val getRaw: (Int) -> Map<String, Any>?,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val _objects = MutableStateFlow<List<AdasObject>>(emptyList())
    private val _laneLines = MutableStateFlow<List<AdasLaneLine>>(emptyList())
    private val _lastFrameAtMs = MutableStateFlow<Long?>(null)
    private val _rawMessages = MutableStateFlow(0)
    private val rawListeners = java.util.concurrent.CopyOnWriteArrayList<(Map<String, Any>) -> Unit>()
    private var subscribed = false

    /** The latest object list (empty until the first one arrives). */
    val objects: StateFlow<List<AdasObject>> = _objects.asStateFlow()

    /** The latest lane markings (empty until the first ones arrive). */
    val laneLines: StateFlow<List<AdasLaneLine>> = _laneLines.asStateFlow()

    /** When the last ADAS frame arrived ([clock] time), or null if none has. The service sends
     *  at most one of each kind per 200 ms; a list older than about a second is stale. */
    val lastFrameAtMs: StateFlow<Long?> = _lastFrameAtMs.asStateFlow()

    /** How many `CABIN_LAN_MSG_COMMON` messages arrived, ADAS or not. */
    val rawMessages: StateFlow<Int> = _rawMessages.asStateFlow()

    val connected: Boolean get() = connection() == ConnectionState.CONNECTED

    /** Binds the `cabin` domain. Call once, from the main thread. */
    fun bind() = bindDomain()

    /**
     * Subscribes to `CABIN_LAN_MSG_COMMON` once the domain is connected. Returns whether the
     * subscription is in place; false means "not connected yet, call again".
     */
    @Synchronized
    fun subscribe(): Boolean {
        if (subscribed) return true
        if (!connected) return false
        subscribeRaw(AdasCabinMessage.CABIN_LAN_MSG_COMMON, ::onMessage)
        subscribed = true
        return true
    }

    /**
     * Asks the service for the last `CABIN_LAN_MSG_COMMON` (a plain get) and handles it like a
     * pushed one. The other route to test, in case the service keeps the message but does not
     * push it. Returns false when not connected or nothing came back.
     */
    fun poll(): Boolean {
        if (!connected) return false
        val payload = getRaw(AdasCabinMessage.CABIN_LAN_MSG_COMMON) ?: return false
        if (payload.isEmpty()) return false
        onMessage(payload)
        return true
    }

    /** Called with every cabin message, ADAS or not, on the vendor's binder thread. */
    fun addRawListener(listener: (Map<String, Any>) -> Unit) {
        rawListeners += listener
    }

    fun removeRawListener(listener: (Map<String, Any>) -> Unit) {
        rawListeners -= listener
    }

    internal fun onMessage(payload: Map<String, Any>) {
        _rawMessages.update { it + 1 }
        for (listener in rawListeners) {
            try {
                listener(payload)
            } catch (e: RuntimeException) {
                CarBusLog.error(TAG, "raw listener threw", e)
            }
        }
        when (val frame = AdasCabinMessage.parse(payload)) {
            is AdasFrame.Objects -> _objects.value = frame.objects
            is AdasFrame.Lanes -> _laneLines.value = frame.lines
            null -> return
        }
        _lastFrameAtMs.value = clock()
    }

    companion object {
        private const val TAG = "AdasObjects"

        /** The real head unit. Call from the main thread; it initialises the vendor bus. */
        fun create(context: Context): AdasObjects {
            val client = CarEventClient.create(context)
            return AdasObjects(
                bindDomain = { client.bindDomain(AdasCabinMessage.DOMAIN) },
                connection = { client.connectionState(AdasCabinMessage.DOMAIN).value },
                subscribeRaw = { id, onRaw -> client.subscribeRaw(id, onRaw) },
                getRaw = { id -> client.getRawValue(id) },
            )
        }
    }
}
