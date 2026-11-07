package app.jconfig.carbus.vdbus

import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import org.junit.jupiter.api.Test

class CarEventClientRawTest {

    @Test
    fun `given raw subscription, when bus delivers, then full payload without probing`() {
        val subscribedId = slot<Int>()
        val callback = slot<EventCallback>()
        val bus = mockk<CarEventTransport> {
            every { bindDomain(any()) } just runs
            every { subscribe(capture(subscribedId), capture(callback)) } just runs
        }
        val repo = CarEventClient(bus)

        var received: Map<String, Any>? = null
        repo.subscribeRaw(19479) { received = it }

        assertThat(subscribedId.captured).isEqualTo(19479)
        callback.captured.onEvent(19479, mapOf("IntVector" to intArrayOf(58, 77), "foo" to "bar"))
        assertThat(received?.size).isEqualTo(2)
        assertThat(received?.get("foo")).isEqualTo("bar")
    }

    @Test
    fun `given bus that throws, when subscribing raw, then runtime exception is swallowed`() {
        val bus = mockk<CarEventTransport> {
            every { bindDomain(any()) } just runs
            every { subscribe(any(), any()) } throws RuntimeException("boom")
        }
        val repo = CarEventClient(bus)

        var called = false
        repo.subscribeRaw(19479) { called = true }

        assertThat(called).isFalse()
    }

    @Test
    fun `given linkage error, when subscribing raw, then error is swallowed`() {
        val bus = mockk<CarEventTransport> {
            every { subscribe(any(), any()) } throws IllegalAccessError("mPayload")
        }
        val repo = CarEventClient(bus)

        var called = false
        repo.subscribeRaw(19479) { called = true }

        assertThat(called).isFalse()
    }
}
