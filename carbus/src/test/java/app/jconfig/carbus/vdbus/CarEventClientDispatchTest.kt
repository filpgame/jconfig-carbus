package app.jconfig.carbus.vdbus

import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import org.junit.jupiter.api.Test

class CarEventClientDispatchTest {

    @Test
    fun `given real bus, when dispatching raw, then verbatim payload is written with correct id`() {
        val ids = mutableListOf<Int>()
        val payloads = mutableListOf<Map<String, Any>>()
        val bus = mockk<CarEventTransport> {
            every { bindDomain(any()) } just runs
            every { set(capture(ids), capture(payloads)) } just runs
        }
        val repo = CarEventClient(bus)

        val result = repo.dispatchRaw(
            id = 17427,
            payload = mapOf("IntVector" to intArrayOf(58, 200))
        )

        assertThat(ids).containsExactly(17427)
        assertThat((payloads.single()["IntVector"] as IntArray).asList())
            .isEqualTo(intArrayOf(58, 200).asList())
        assertThat(result).isNotInstanceOf(EventValue.Error::class.java)
    }

    @Test
    fun `given bus that throws, when dispatching raw, then error value returned`() {
        val bus = mockk<CarEventTransport> {
            every { bindDomain(any()) } just runs
            every { set(any(), any()) } throws RuntimeException("write failed")
        }
        val repo = CarEventClient(bus)

        val result = repo.dispatchRaw(17427, mapOf("IntVector" to intArrayOf(58, 200)))

        assertThat(result).isInstanceOf(EventValue.Error::class.java)
    }

    @Test
    fun `given linkage error, when dispatching raw, then error value returned`() {
        val bus = mockk<CarEventTransport> {
            every { set(any(), any()) } throws IllegalAccessError("mPayload")
        }
        val repo = CarEventClient(bus)

        val result = repo.dispatchRaw(17427, mapOf("IntVector" to intArrayOf(58, 200)))

        assertThat(result).isEqualTo(EventValue.Error("mPayload"))
    }
}
