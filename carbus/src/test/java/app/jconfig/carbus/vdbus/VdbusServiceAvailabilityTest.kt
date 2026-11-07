package app.jconfig.carbus.vdbus

import com.desaysv.ivi.vdb.client.bind.VDServiceDef.ServiceType
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class VdbusServiceAvailabilityTest {

    private val btTarget = VdbusServiceTarget(
        packageName = "com.desaysv.ivi.vds.bt",
        action = "action.desaysv.ivi.vds.bt.SERVICE",
        systemService = false
    )

    private var resolveCalls = 0

    private fun availability(
        target: VdbusServiceTarget? = btTarget,
        resolved: ResolvedVdbusService?,
        granted: Set<String> = emptySet()
    ) = ProbingVdbusServiceAvailability(
        target = { target },
        resolve = {
            resolveCalls += 1
            resolved
        },
        holdsPermission = { it in granted },
        callingUid = APP_UID
    )

    @Test
    fun `given service not exported by another uid, when probing, then bind is refused`() {
        val availability = availability(
            resolved = ResolvedVdbusService(exported = false, uid = SYSTEM_UID, permission = null)
        )

        assertThat(availability.isStartable(ServiceType.BT)).isFalse()
    }

    @Test
    fun `given exported service, when probing, then bind is allowed`() {
        val availability = availability(
            resolved = ResolvedVdbusService(exported = true, uid = SYSTEM_UID, permission = null)
        )

        assertThat(availability.isStartable(ServiceType.BT)).isTrue()
    }

    @Test
    fun `given not exported service in own uid, when probing, then bind is allowed`() {
        val availability = availability(
            resolved = ResolvedVdbusService(exported = false, uid = APP_UID, permission = null)
        )

        assertThat(availability.isStartable(ServiceType.BT)).isTrue()
    }

    @Test
    fun `given permission-guarded service we lack, when probing, then bind is refused`() {
        val availability = availability(
            resolved = ResolvedVdbusService(
                exported = true,
                uid = SYSTEM_UID,
                permission = PERMISSION
            )
        )

        assertThat(availability.isStartable(ServiceType.BT)).isFalse()
    }

    @Test
    fun `given permission-guarded service we hold, when probing, then bind is allowed`() {
        val availability = availability(
            resolved = ResolvedVdbusService(
                exported = true,
                uid = SYSTEM_UID,
                permission = PERMISSION
            ),
            granted = setOf(PERMISSION)
        )

        assertThat(availability.isStartable(ServiceType.BT)).isTrue()
    }

    @Test
    fun `given unresolved service, when probing, then bind is allowed`() {
        val availability = availability(resolved = null)

        assertThat(availability.isStartable(ServiceType.BT)).isTrue()
    }

    @Test
    fun `given unknown service type, when probing, then bind is allowed`() {
        val availability = availability(target = null, resolved = null)

        assertThat(availability.isStartable(ServiceType.BT)).isTrue()
        assertThat(resolveCalls).isEqualTo(0)
    }

    @Test
    fun `given system service, when probing, then package manager is not consulted`() {
        val availability = availability(
            target = btTarget.copy(systemService = true),
            resolved = ResolvedVdbusService(exported = false, uid = SYSTEM_UID, permission = null)
        )

        assertThat(availability.isStartable(ServiceType.VEHICLE_HAL)).isTrue()
        assertThat(resolveCalls).isEqualTo(0)
    }

    @Test
    fun `given repeated probes, when asking twice, then package manager is consulted once`() {
        val availability = availability(
            resolved = ResolvedVdbusService(exported = false, uid = SYSTEM_UID, permission = null)
        )

        availability.isStartable(ServiceType.BT)
        availability.isStartable(ServiceType.BT)

        assertThat(resolveCalls).isEqualTo(1)
    }

    private companion object {
        const val APP_UID = 10040
        const val SYSTEM_UID = 1000
        const val PERMISSION = "ivi.vds.permission.SERVICE"
    }
}
