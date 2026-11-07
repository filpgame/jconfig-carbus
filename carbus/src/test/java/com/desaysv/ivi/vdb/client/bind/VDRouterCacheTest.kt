package com.desaysv.ivi.vdb.client.bind

import com.desaysv.ivi.vdb.client.bind.VDServiceDef.ServiceType
import com.desaysv.ivi.vdb.event.VDEvent
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import sun.misc.Unsafe

class VDRouterCacheTest {

    @Test
    fun `given cached connector, when cache changes, then returns validated connector`() {
        val router = allocate(VDRouter::class.java)
        val cachedConnector = mockk<VDConnector>()
        val changedConnector = mockk<VDConnector>()
        val carLanInfo = mockk<VDServiceDef.ServiceInfo>()
        every { carLanInfo.serviceType } returns ServiceType.CAR_LAN
        every { cachedConnector.serviceInfo } answers {
            setField(router, "mCurVDConnector", changedConnector)
            carLanInfo
        }
        setField(router, "mCurVDConnector", cachedConnector)

        val connector = router.getConnector(VDEvent(ServiceType.CAR_LAN.value shl 16))

        assertThat(connector).isSameInstanceAs(cachedConnector)
    }

    private fun <T> allocate(type: Class<T>): T {
        val unsafeField = Unsafe::class.java.getDeclaredField("theUnsafe")
        unsafeField.isAccessible = true
        val unsafe = unsafeField.get(null) as Unsafe
        return type.cast(unsafe.allocateInstance(type))
    }

    private fun setField(target: Any, name: String, value: Any?) {
        target.javaClass.getDeclaredField(name).apply {
            isAccessible = true
            set(target, value)
        }
    }
}
