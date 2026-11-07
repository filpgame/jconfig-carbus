package app.jconfig.carbus.vdbus

import com.desaysv.ivi.vdb.client.VDBus
import com.desaysv.ivi.vdb.client.bind.VDServiceDef.ServiceType
import com.desaysv.ivi.vdb.client.listener.VDBindListener
import app.jconfig.carbus.log.CarBusLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ConnectionState { CONNECTING, CONNECTED, DISCONNECTED, FAILED }

internal interface VdbusConnectionGateway {
    /** False when starting the domain service would throw; see [VdbusServiceAvailability]. */
    fun isStartable(serviceType: ServiceType): Boolean

    fun register(listener: VDBindListener)

    fun unregister(listener: VDBindListener)

    fun bind(serviceType: ServiceType): Boolean

    fun unbind(serviceType: ServiceType): Boolean

    fun isConnected(serviceType: ServiceType): Boolean
}

internal class ServiceConnectionLeases(private val gateway: VdbusConnectionGateway) {
    private val owners = mutableMapOf<ServiceType, Int>()

    @Synchronized
    fun acquire(serviceType: ServiceType): Boolean {
        val currentOwners = owners[serviceType] ?: 0
        if (currentOwners > 0) {
            owners[serviceType] = currentOwners + 1
            return true
        }
        val acquired = gateway.bind(serviceType)
        if (acquired) owners[serviceType] = 1
        return acquired
    }

    @Synchronized
    fun release(serviceType: ServiceType): Boolean {
        val currentOwners = owners[serviceType]
        return when {
            currentOwners == null -> true
            currentOwners > 1 -> {
                owners[serviceType] = currentOwners - 1
                true
            }
            else -> {
                val released = gateway.unbind(serviceType)
                if (released) owners.remove(serviceType)
                released
            }
        }
    }
}

/** The vendor bus behind [ConnectionManager]. Keep one instance per process. */
internal class AndroidVdbusConnectionGateway(private val availability: VdbusServiceAvailability) :
    VdbusConnectionGateway {
    override fun isStartable(serviceType: ServiceType): Boolean =
        runCatching { availability.isStartable(serviceType) }.getOrElse { failure ->
            CarBusLog.error(
                "ConnectionManager",
                "isStartable($serviceType) unavailable; bind proceeds unchecked",
                failure
            )
            true
        }

    override fun register(listener: VDBindListener) {
        VDBus.getDefault().registerVDBindListener(listener)
    }

    override fun unregister(listener: VDBindListener) {
        VDBus.getDefault().unregisterVDBindListener(listener)
    }

    override fun bind(serviceType: ServiceType): Boolean =
        VDBus.getDefault().bindService(serviceType)

    override fun unbind(serviceType: ServiceType): Boolean =
        VDBus.getDefault().unbindService(serviceType)

    override fun isConnected(serviceType: ServiceType): Boolean =
        VDBus.getDefault().isServiceConnected(serviceType)
}

/**
 * Builds the [ConnectionManager] of one domain. Use one instance per process
 * ([ConnectionManagers.default]) over a single [VdbusConnectionGateway] and
 * [ServiceConnectionLeases], so every owner of a domain shares one vendor bind
 * and every bind passes the same [VdbusServiceAvailability] check.
 */
class ConnectionManagers internal constructor(
    private val gateway: VdbusConnectionGateway,
    private val leases: ServiceConnectionLeases
) {
    fun forService(serviceType: ServiceType): ConnectionManager =
        ConnectionManager(serviceType, gateway, leases)

    companion object {
        @Volatile
        private var instance: ConnectionManagers? = null

        /** The process-wide instance, probing service availability through [context]. */
        fun default(context: android.content.Context): ConnectionManagers =
            instance ?: synchronized(this) {
                instance ?: run {
                    val gateway = AndroidVdbusConnectionGateway(
                        androidVdbusServiceAvailability(context)
                    )
                    ConnectionManagers(gateway, ServiceConnectionLeases(gateway))
                }.also { instance = it }
            }
    }
}

/** Wraps VDBus's async bind/unbind + connect/disconnect callbacks into an
 *  observable [ConnectionState] for one [ServiceType] at a time. Android/Desay
 *  types are isolated behind [VdbusConnectionGateway], so the lease and state
 *  logic is unit-tested with a recording gateway (`ConnectionManagerTest`).
 *  Production instances come from [ConnectionManagers.forService].
 *
 *  [bind]/[unbind] are wrapped in [CarBusLog.traceIo] so the log carries the
 *  bind outcome and any vendor [RuntimeException]; the VDBus IPC rejection
 *  (`accepted=false`) is the most useful signal when the head unit's VDBus
 *  service is not running.
 *
 *  [bind] asks the gateway whether the domain service can be started at all
 *  before touching the vendor bus: a domain whose service is not exported to
 *  this app (BT on the T18T28 head unit) goes straight to [ConnectionState.FAILED],
 *  because the vendor connector would otherwise retry the refused start from
 *  its own main-thread timer and `REBOOT` receiver and crash the process.
 *
 *  **A domain in [ConnectionState.FAILED] must receive no vendor call at all**:
 *  `VDBus.set/get/getOnce` bind the domain themselves when it is unbound, which
 *  arms the same fatal retry. Check [state] before every call on that domain. */
class ConnectionManager internal constructor(
    private val serviceType: ServiceType,
    private val gateway: VdbusConnectionGateway,
    private val leases: ServiceConnectionLeases
) {

    private val _state = MutableStateFlow(ConnectionState.DISCONNECTED)
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val listener = object : VDBindListener {
        override fun onVDConnected(connected: ServiceType) {
            if (connected == serviceType) _state.value = ConnectionState.CONNECTED
        }

        override fun onVDDisconnected(disconnected: ServiceType) {
            if (disconnected == serviceType) _state.value = ConnectionState.DISCONNECTED
        }
    }

    private var leased = false
    private var listenerRegistered = false
    private var skipLogged = false

    fun bind() = CarBusLog.traceIo(
        operation = "ConnectionManager.bind",
        inputs = { mapOf("serviceType" to serviceType.toString()) }
    ) {
        if (leased) return@traceIo
        if (!gateway.isStartable(serviceType)) {
            if (!skipLogged) {
                skipLogged = true
                CarBusLog.warn(
                    "ConnectionManager",
                    "bind($serviceType) skipped: service not startable on this head unit"
                )
            }
            _state.value = ConnectionState.FAILED
            return@traceIo
        }
        _state.value = ConnectionState.CONNECTING
        try {
            gateway.register(listener)
            listenerRegistered = true
            val accepted = leases.acquire(serviceType)
            if (!accepted) {
                gateway.unregister(listener)
                listenerRegistered = false
                CarBusLog.error(
                    "ConnectionManager",
                    "bindService($serviceType) rejected (accepted=false)"
                )
                _state.value = ConnectionState.FAILED
                return@traceIo
            }
            leased = true
        } catch (e: RuntimeException) {
            if (listenerRegistered) {
                runCatching { gateway.unregister(listener) }
                listenerRegistered = false
            }
            CarBusLog.error(
                "ConnectionManager",
                "bind($serviceType) threw ${e.javaClass.simpleName}",
                e
            )
            _state.value = ConnectionState.FAILED
            return@traceIo
        }
        try {
            if (gateway.isConnected(serviceType)) _state.value = ConnectionState.CONNECTED
        } catch (e: RuntimeException) {
            CarBusLog.error(
                "ConnectionManager",
                "isConnected($serviceType) threw ${e.javaClass.simpleName}",
                e
            )
        }
    }

    fun unbind() = CarBusLog.traceIo(
        operation = "ConnectionManager.unbind",
        inputs = { mapOf("serviceType" to serviceType.toString()) }
    ) {
        if (!leased && !listenerRegistered) return@traceIo
        try {
            val released = !leased || leases.release(serviceType)
            if (released) {
                leased = false
                if (listenerRegistered) gateway.unregister(listener)
                listenerRegistered = false
                _state.value = ConnectionState.DISCONNECTED
            } else {
                CarBusLog.error(
                    "ConnectionManager",
                    "unbindService($serviceType) rejected (accepted=false)"
                )
                _state.value = ConnectionState.FAILED
            }
        } catch (e: RuntimeException) {
            CarBusLog.error(
                "ConnectionManager",
                "unbind($serviceType) threw ${e.javaClass.simpleName}",
                e
            )
            _state.value = ConnectionState.FAILED
        }
    }
}
