package app.jconfig.carbus.cluster

import android.content.Context
import android.os.Bundle
import app.jconfig.carbus.log.CarBusLog
import app.jconfig.carbus.vdbus.CarEventClient
import app.jconfig.carbus.vdbus.ConnectionState
import com.desaysv.ivi.vdb.client.VDBus
import com.desaysv.ivi.vdb.event.VDEvent
import com.desaysv.ivi.vdb.event.base.VDKey
import com.desaysv.ivi.vdb.event.id.carlan.bean.VDNaviDisplayArea
import com.desaysv.ivi.vdb.event.id.carlan.bean.VDNaviDisplayCluster

/** The two `carlan` signals behind [ClusterNavigation], kept apart so the logic runs in JVM tests. */
internal interface ClusterGateway {
    fun displayArea(area: Int)
    fun displayToCluster(show: Boolean)
}

/**
 * Tells the instrument cluster to give its navigation area to an app, or to take it back. This
 * is only the signalling half of "show an app on the cluster": the caller still has to start
 * the app's activity on the cluster's display (and start it on the default display again to
 * bring it back). Without these signals the cluster keeps drawing its own content over it.
 *
 * No vendor call is made unless the `carlan` domain is `CONNECTED`; the methods return whether
 * the signals went out.
 */
class ClusterNavigation internal constructor(
    private val gateway: ClusterGateway,
    private val connection: () -> ConnectionState,
    private val bindDomain: () -> Unit,
) {
    private var runtimeUp = false
    private var announced = false

    /** Binds the `carlan` domain. Call once, from the main thread. */
    fun bind() = bindDomain()

    val connected: Boolean get() = connection() == ConnectionState.CONNECTED

    /**
     * Navigation area to the cluster. The first time it is framed by two one-off signals: before
     * it, that a cluster runtime is up and wants the navigation area; after it, "display to
     * cluster".
     */
    @Synchronized
    fun toCluster(): Boolean = signal {
        if (!runtimeUp) {
            gateway.displayToCluster(false)
            runtimeUp = true
        }
        gateway.displayArea(AREA_CLUSTER)
        if (!announced) {
            gateway.displayToCluster(true)
            announced = true
        }
    }

    /** Navigation area back to the centre display. */
    @Synchronized
    fun toCenter(): Boolean = signal { gateway.displayArea(AREA_CENTER) }

    private inline fun signal(block: () -> Unit): Boolean {
        if (!connected) return false
        return try {
            block()
            true
        } catch (e: RuntimeException) {
            CarBusLog.error(TAG, "cluster signal failed", e)
            false
        } catch (e: LinkageError) {
            CarBusLog.error(TAG, "cluster signal failed", e)
            false
        }
    }

    companion object {
        private const val TAG = "ClusterNavigation"
        private const val DOMAIN = "carlan"
        internal const val AREA_CENTER = 0
        internal const val AREA_CLUSTER = 10

        /** The real head unit. Call from the main thread; it initialises the vendor bus. */
        fun create(context: Context): ClusterNavigation {
            val client = CarEventClient.create(context)
            return ClusterNavigation(
                gateway = VdbusClusterGateway(),
                connection = { client.connectionState(DOMAIN).value },
                bindDomain = { client.bindDomain(DOMAIN) },
            )
        }
    }
}

/** [ClusterGateway] over the vendor client: each signal is a bean under the `data` key. */
internal class VdbusClusterGateway : ClusterGateway {
    override fun displayArea(area: Int) = send(
        NAVIGATION_DISPLAY_AREA,
        VDNaviDisplayArea().apply {
            naviDisplayArea = area
            naviDisplayAreaResult = "true"
        },
    )

    override fun displayToCluster(show: Boolean) = send(
        NAVIGATION_DISPLAY_TO_CLUSTER,
        VDNaviDisplayCluster().apply {
            naviFrontDeskStatus = "true"
            displayCluster = show.toString()
            perspective = 0
            perspectiveResult = "false"
            requestDisplayNaviArea = (!show).toString()
        },
    )

    private fun send(id: Int, bean: android.os.Parcelable) {
        val payload = Bundle().apply {
            classLoader = bean.javaClass.classLoader
            putParcelable(VDKey.DATA, bean)
        }
        VDBus.getDefault().set(VDEvent(id, payload))
    }

    private companion object {
        const val NAVIGATION_DISPLAY_TO_CLUSTER = 721699
        const val NAVIGATION_DISPLAY_AREA = 721702
    }
}
