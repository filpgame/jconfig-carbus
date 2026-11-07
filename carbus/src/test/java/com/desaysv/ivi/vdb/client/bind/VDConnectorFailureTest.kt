package com.desaysv.ivi.vdb.client.bind

import com.desaysv.ivi.vdb.IVDBus
import com.desaysv.ivi.vdb.event.VDEvent
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import sun.misc.Unsafe

class VDConnectorFailureTest {

    @Test
    fun `given binder get failure, when reading once, then runtime failure escapes`() {
        val connector = allocate(VDConnector::class.java)
        val serviceInfo = mockk<VDServiceDef.ServiceInfo>()
        val bus = mockk<IVDBus>()
        every { serviceInfo.isExist } returns true
        every { bus.get(any()) } throws IllegalStateException("binder down")
        setField(connector, "mServiceInfo", serviceInfo)
        setField(connector, "mIVDBus", bus)

        val failure = assertThrows<IllegalStateException> {
            connector.getOnce(VDEvent(721696))
        }

        assertThat(failure).hasMessageThat().isEqualTo("binder down")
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
