package app.jconfig.carbus.vdbus

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import com.desaysv.ivi.vdb.client.bind.VDServiceDef
import com.desaysv.ivi.vdb.client.bind.VDServiceDef.ServiceType
import app.jconfig.carbus.log.CarBusLog
import java.util.concurrent.ConcurrentHashMap

/** The intent the vendor `VDConnector.bindService` starts for one VDBus domain. */
internal data class VdbusServiceTarget(
    val packageName: String,
    val action: String,
    val systemService: Boolean
)

/** What `PackageManager` reports about the service behind a [VdbusServiceTarget]. */
internal data class ResolvedVdbusService(
    val exported: Boolean,
    val uid: Int,
    val permission: String?
)

/**
 * Answers whether `VDBus.bindService(type)` may be attempted on this head unit.
 *
 * The vendor connector retries a failed bind from a main-thread timer and again from
 * its `REBOOT` broadcast receiver, both without exception handling, so a
 * `SecurityException` from `startForegroundService` kills the process instead of
 * surfacing as a failed bind. Every path that hands a domain to the vendor bus must
 * consult this first. Head units differ: the BT domain service is exported on the
 * Jaecoo 7 (T1EJ) but not on the Tiggo 8/9 (T18T28).
 */
internal fun interface VdbusServiceAvailability {
    fun isStartable(serviceType: ServiceType): Boolean
}

/**
 * Decides from `PackageManager` data whether starting the domain service would throw.
 *
 * Unknown types, system services (obtained through `ServiceManager`, never started)
 * and unresolvable services are allowed, so behaviour only changes where the probe
 * can prove the start would be refused. Verdicts are memoised per [ServiceType]
 * because a service's export state cannot change without a package update.
 */
internal class ProbingVdbusServiceAvailability(
    private val target: (ServiceType) -> VdbusServiceTarget?,
    private val resolve: (VdbusServiceTarget) -> ResolvedVdbusService?,
    private val holdsPermission: (String) -> Boolean,
    private val callingUid: Int
) : VdbusServiceAvailability {

    private val verdicts = ConcurrentHashMap<ServiceType, Boolean>()

    override fun isStartable(serviceType: ServiceType): Boolean =
        verdicts.getOrPut(serviceType) { probe(serviceType) }

    private fun probe(serviceType: ServiceType): Boolean {
        val target = target(serviceType) ?: return true
        val resolved = if (target.systemService) null else resolve(target)
        return resolved == null || startable(serviceType, target, resolved)
    }

    private fun startable(
        serviceType: ServiceType,
        target: VdbusServiceTarget,
        resolved: ResolvedVdbusService
    ): Boolean {
        val permissionHeld = resolved.permission == null || holdsPermission(resolved.permission)
        val startable = resolved.uid == callingUid || (resolved.exported && permissionHeld)
        if (!startable) {
            CarBusLog.error(
                TAG,
                "$serviceType service ${target.packageName} is not startable from this app " +
                    "(exported=${resolved.exported}, permission=${resolved.permission}); " +
                    "vendor bind skipped"
            )
        }
        return startable
    }

    private companion object {
        const val TAG = "VdbusServiceAvailability"
    }
}

/** Wires [ProbingVdbusServiceAvailability] to the head unit's `PackageManager`. */
internal fun androidVdbusServiceAvailability(context: Context): VdbusServiceAvailability {
    val app = context.applicationContext
    val targets by lazy { vendorServiceTargets(app) }
    return ProbingVdbusServiceAvailability(
        target = { targets[it] },
        resolve = { resolveVdbusService(app.packageManager, it) },
        holdsPermission = {
            app.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
        },
        callingUid = Process.myUid()
    )
}

private const val ANDROID_TAG = "VdbusServiceAvailability"

/**
 * Reads the domain table from the vendor library that is actually loaded at runtime
 * (a head unit's own copy, where it has one, wins over the vendored copy), so package names and
 * actions match what `VDConnector` will start. Any failure yields an empty table,
 * which leaves every bind unrestricted.
 */
private fun vendorServiceTargets(context: Context): Map<ServiceType, VdbusServiceTarget> =
    runCatching {
        VDServiceDef.createServiceList(context).associate { info ->
            info.serviceType to VdbusServiceTarget(
                packageName = info.packageName,
                action = info.serviceAction,
                systemService = info.isSystemService
            )
        }
    }.getOrElse { failure ->
        CarBusLog.error(ANDROID_TAG, "vendor service list unavailable", failure)
        emptyMap()
    }

private fun resolveVdbusService(
    packageManager: PackageManager,
    target: VdbusServiceTarget
): ResolvedVdbusService? {
    if (target.packageName.isEmpty() || target.action.isEmpty()) return null
    val intent = Intent(target.action).apply { setPackage(target.packageName) }
    return runCatching {
        val service = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.resolveService(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveService(intent, 0)
        }?.serviceInfo
        service?.let {
            ResolvedVdbusService(
                exported = it.exported,
                uid = it.applicationInfo.uid,
                permission = it.permission
            )
        }
    }.getOrNull()
}
