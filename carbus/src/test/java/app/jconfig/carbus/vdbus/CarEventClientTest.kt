package app.jconfig.carbus.vdbus

import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class CarEventClientTest {

    private fun cannedTransport(canned: Map<String, Any>?): CarEventTransport = mockk {
        every { bindDomain(any()) } just runs
        every { unbindDomain(any()) } just runs
        every { connectionState(any()) } returns MutableStateFlow(ConnectionState.DISCONNECTED)
        every { getOnce(any()) } returns canned
        every { set(any(), any()) } just runs
        every { subscribe(any(), any()) } answers {
            secondArg<EventCallback>().onEvent(firstArg(), canned ?: emptyMap())
        }
    }

    private fun throwingTransport(ex: Throwable): CarEventTransport = mockk {
        every { bindDomain(any()) } just runs
        every { unbindDomain(any()) } just runs
        every { connectionState(any()) } returns MutableStateFlow(ConnectionState.DISCONNECTED)
        every { getOnce(any()) } throws ex
        every { set(any(), any()) } throws ex
        every { subscribe(any(), any()) } throws ex
    }

    @Test
    fun `given int payload, when getting value, then int shape is probed`() {
        val bus = cannedTransport(mapOf("value" to 7))
        val repo = CarEventClient(bus)
        assertThat(repo.getValue(1)).isEqualTo(EventValue.IntValue(7))
    }

    @Test
    fun `given bool payload, when getting value, then bool shape is probed`() {
        val bus = cannedTransport(mapOf("value" to true))
        val repo = CarEventClient(bus)
        assertThat(repo.getValue(1)).isEqualTo(EventValue.BoolValue(true))
    }

    @Test
    fun `given string payload, when getting value, then string shape is probed`() {
        val bus = cannedTransport(mapOf("value" to "hello"))
        val repo = CarEventClient(bus)
        assertThat(repo.getValue(1)).isEqualTo(EventValue.StringValue("hello"))
    }

    @Test
    fun `given unrecognized payload shape, when getting value, then falls back to raw value`() {
        val bus = cannedTransport(mapOf("nested" to listOf(1, 2, 3)))
        val repo = CarEventClient(bus)
        assertThat(repo.getValue(1))
            .isEqualTo(EventValue.RawValue(mapOf("nested" to listOf(1, 2, 3))))
    }

    @Test
    fun `given bus that throws, when getting value, then contained as error`() {
        val bus = throwingTransport(RuntimeException("service not bound"))
        val repo = CarEventClient(bus)
        val result = repo.getValue(1)
        assertThat(result).isInstanceOf(EventValue.Error::class.java)
        assertThat((result as EventValue.Error).message).isEqualTo("service not bound")
    }

    @Test
    fun `given decimal payload, when getting raw value, then preserve precision`() {
        val repo = CarEventClient(cannedTransport(mapOf("value" to 42.75)))

        assertThat(repo.getRawValue(1)).isEqualTo(mapOf("value" to 42.75))
    }

    @Test
    fun `given throwing bus, when getting raw value, then contain failure as null`() {
        val repo = CarEventClient(throwingTransport(RuntimeException("boom")))

        assertThat(repo.getRawValue(1)).isNull()
    }

    @Test
    fun `given linkage error, when getting raw value, then contain failure as null`() {
        val repo = CarEventClient(throwingTransport(IllegalAccessError(LINKAGE_MESSAGE)))

        assertThat(repo.getRawValue(1)).isNull()
    }

    @Test
    fun `given linkage error, when getting value, then contained as error`() {
        val repo = CarEventClient(throwingTransport(IllegalAccessError(LINKAGE_MESSAGE)))

        assertThat(repo.getValue(1)).isEqualTo(EventValue.Error(LINKAGE_MESSAGE))
    }

    @Test
    fun `given other error, when getting raw value, then it propagates`() {
        val repo = CarEventClient(throwingTransport(OutOfMemoryError("heap")))

        assertThrows<OutOfMemoryError> { repo.getRawValue(1) }
    }

    @Test
    fun `given decimal payload, when polling raw value, then preserve precision`() {
        val repo = CarEventClient(cannedTransport(mapOf("value" to 42.75)))

        assertThat(repo.pollRawValue(1)).isEqualTo(mapOf("value" to 42.75))
    }

    @Test
    fun `given throwing bus, when polling raw value, then contain failure as null`() {
        val repo = CarEventClient(throwingTransport(RuntimeException("boom")))

        assertThat(repo.pollRawValue(1)).isNull()
    }

    @Test
    fun `given linkage error, when polling raw value, then contain failure as null`() {
        val repo = CarEventClient(throwingTransport(IllegalAccessError(LINKAGE_MESSAGE)))

        assertThat(repo.pollRawValue(1)).isNull()
    }

    @Test
    fun `given other error, when polling raw value, then it propagates`() {
        val repo = CarEventClient(throwingTransport(OutOfMemoryError("heap")))

        assertThrows<OutOfMemoryError> { repo.pollRawValue(1) }
    }

    @Test
    fun `given int value, when setting value, then payload is written under value key`() {
        val payload = slot<Map<String, Any>>()
        val bus = mockk<CarEventTransport> {
            every { set(any(), capture(payload)) } just runs
        }
        val repo = CarEventClient(bus)
        repo.setValue(1, EventValue.IntValue(42))
        assertThat(payload.captured["value"]).isEqualTo(42)
    }

    @Test
    fun `given bus that throws, when setting value, then contained as error`() {
        val bus = throwingTransport(RuntimeException("boom"))
        val repo = CarEventClient(bus)
        val result = repo.setValue(1, EventValue.IntValue(1))
        assertThat(result).isInstanceOf(EventValue.Error::class.java)
    }

    @Test
    fun `given bus that throws, when subscribing, then runtime exception is contained as error`() {
        val bus = throwingTransport(RuntimeException("boom"))
        val repo = CarEventClient(bus)
        var received: EventValue? = null
        repo.subscribe(1) { received = it }
        assertThat(received).isInstanceOf(EventValue.Error::class.java)
    }

    @Test
    fun `given linkage error, when setting value, then contained as error`() {
        val repo = CarEventClient(throwingTransport(IllegalAccessError(LINKAGE_MESSAGE)))

        val result = repo.setValue(1, EventValue.IntValue(1))

        assertThat(result).isEqualTo(EventValue.Error(LINKAGE_MESSAGE))
    }

    @Test
    fun `given linkage error, when subscribing, then contained as error`() {
        val repo = CarEventClient(throwingTransport(IllegalAccessError(LINKAGE_MESSAGE)))
        var received: EventValue? = null

        repo.subscribe(1) { received = it }

        assertThat(received).isEqualTo(EventValue.Error(LINKAGE_MESSAGE))
    }

    @Test
    fun `given onValue that throws, when event arrives, then contained as error`() {
        // Proves the inner try/catch (baked into the closure passed to the bus)
        // recovers from an exception thrown by `onValue` itself while handling a
        // delivered event — not just an exception thrown by the registration call.
        // A synchronous mock bus can't reproduce genuine off-stack Binder-thread
        // delivery, but it still exercises the same closure body the real async
        // callback would run, which is what actually needed to change.
        val bus = cannedTransport(mapOf("value" to 7))
        val repo = CarEventClient(bus)
        val received = mutableListOf<EventValue>()
        repo.subscribe(1) { value ->
            received += value
            if (value !is EventValue.Error) {
                throw RuntimeException("onValue blew up")
            }
        }
        assertThat(received).hasSize(2)
        assertThat(received[0]).isEqualTo(EventValue.IntValue(7))
        assertThat(received[1]).isInstanceOf(EventValue.Error::class.java)
        assertThat((received[1] as EventValue.Error).message).isEqualTo("onValue blew up")
    }

    @Test
    fun `given transport, when binding domain, then transport state is exposed`() {
        val transport = cannedTransport(null)
        every { transport.connectionState("cabin") } returns
            MutableStateFlow(ConnectionState.CONNECTED)
        val repo = CarEventClient(transport)

        repo.bindDomain("cabin")

        assertThat(repo.connectionState("cabin").value).isEqualTo(ConnectionState.CONNECTED)
    }

    private companion object {
        const val LINKAGE_MESSAGE =
            "Field 'com.desaysv.ivi.vdb.event.VDEvent.mPayload' is inaccessible"
    }
}
