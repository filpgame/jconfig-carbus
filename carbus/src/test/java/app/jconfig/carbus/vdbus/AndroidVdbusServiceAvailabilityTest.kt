package app.jconfig.carbus.vdbus

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.pm.ServiceInfo
import com.desaysv.ivi.vdb.client.bind.VDServiceDef.ServiceType
import android.content.Context
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

class AndroidVdbusServiceAvailabilityTest {

    private val packageManager = mockk<PackageManager>(relaxed = true) {
        every { getInstalledPackages(any<Int>()) } returns emptyList()
    }

    private val context = mockk<Context>(relaxed = true).also {
        every { it.applicationContext } returns it
        every { it.packageManager } returns packageManager
    }

    @Test
    fun `given BT service not exported by system uid, when probing, then bind is refused`() {
        every { packageManager.resolveService(any(), any<Int>()) } returns
            resolved(exported = false, uid = SYSTEM_UID)

        val availability = androidVdbusServiceAvailability(context)

        assertThat(availability.isStartable(ServiceType.BT)).isFalse()
    }

    @Test
    fun `given exported BT service, when probing, then bind is allowed`() {
        every { packageManager.resolveService(any(), any<Int>()) } returns
            resolved(exported = true, uid = SYSTEM_UID)

        val availability = androidVdbusServiceAvailability(context)

        assertThat(availability.isStartable(ServiceType.BT)).isTrue()
    }

    @Test
    fun `given BT service absent, when probing, then bind is allowed`() {
        every { packageManager.resolveService(any(), any<Int>()) } returns null

        val availability = androidVdbusServiceAvailability(context)

        assertThat(availability.isStartable(ServiceType.BT)).isTrue()
    }

    @Test
    fun `given permission-guarded BT service we lack, when probing, then bind is refused`() {
        every { packageManager.resolveService(any(), any<Int>()) } returns
            resolved(exported = true, uid = SYSTEM_UID, permission = PERMISSION)
        every { context.checkSelfPermission(PERMISSION) } returns PackageManager.PERMISSION_DENIED

        val availability = androidVdbusServiceAvailability(context)

        assertThat(availability.isStartable(ServiceType.BT)).isFalse()
    }

    @Test
    fun `given system service, when probing, then package manager is not queried`() {
        val availability = androidVdbusServiceAvailability(context)

        assertThat(availability.isStartable(ServiceType.VEHICLE_HAL)).isTrue()
        verify(exactly = 0) { packageManager.resolveService(any(), any<Int>()) }
    }

    @Test
    fun `given resolveService throws, when probing, then bind is allowed`() {
        every { packageManager.resolveService(any(), any<Int>()) } throws
            IllegalStateException("package manager died")

        val availability = androidVdbusServiceAvailability(context)

        assertThat(availability.isStartable(ServiceType.BT)).isTrue()
    }

    @Test
    fun `given resolved service without application info, when probing, then allowed`() {
        every { packageManager.resolveService(any(), any<Int>()) } returns
            resolved(exported = false, uid = SYSTEM_UID).also {
                it.serviceInfo.applicationInfo = null
            }

        val availability = androidVdbusServiceAvailability(context)

        assertThat(availability.isStartable(ServiceType.BT)).isTrue()
    }

    @Test
    fun `given cluster placeholder target, when probing, then package manager is not queried`() {
        val availability = androidVdbusServiceAvailability(context)

        assertThat(availability.isStartable(ServiceType.CLUSTER_VEHICLE)).isTrue()
        verify(exactly = 0) { packageManager.resolveService(any(), any<Int>()) }
    }

    @Test
    fun `given vendor service list failure, when probing, then bind is allowed`() {
        every { packageManager.getInstalledPackages(any<Int>()) } throws
            IllegalStateException("package manager unavailable")

        val availability = androidVdbusServiceAvailability(context)

        assertThat(availability.isStartable(ServiceType.BT)).isTrue()
        verify(exactly = 0) { packageManager.resolveService(any(), any<Int>()) }
    }

    private fun resolved(exported: Boolean, uid: Int, permission: String? = null) =
        ResolveInfo().apply {
            serviceInfo = ServiceInfo().apply {
                this.exported = exported
                this.permission = permission
                applicationInfo = ApplicationInfo().apply { this.uid = uid }
            }
        }

    private companion object {
        const val SYSTEM_UID = 1000
        const val PERMISSION = "ivi.vds.permission.SERVICE"
    }
}
