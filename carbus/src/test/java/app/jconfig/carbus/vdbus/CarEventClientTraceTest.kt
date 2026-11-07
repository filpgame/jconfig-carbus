package app.jconfig.carbus.vdbus

import app.jconfig.carbus.log.CarBusLog
import app.jconfig.carbus.log.CarBusLogger
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class CarEventClientTraceTest {

    private val lines = mutableListOf<String>()

    @BeforeEach
    fun setUp() {
        CarBusLog.logger = object : CarBusLogger {
            override fun log(
                level: CarBusLogger.Level,
                tag: String,
                message: String,
                throwable: Throwable?
            ) {
                lines += listOfNotNull(message, throwable?.message).joinToString(" ")
            }
        }
    }

    @AfterEach
    fun tearDown() {
        CarBusLog.logger = CarBusLogger.NONE
    }

    private fun logged(): String = lines.joinToString("\n")

    @Test
    fun `given repeated polls, when reading raw value, then no trace line is logged`() {
        val repo = CarEventClient(transport(returning = mapOf("value" to 12.5)))

        repeat(POLLS) { repo.pollRawValue(SPEED_ID) }

        assertThat(logged()).doesNotContain("CarEventClient.getRawValue")
    }

    @Test
    fun `given a one-shot read, when reading raw value, then entry and exit are traced`() {
        val repo = CarEventClient(transport(returning = mapOf("value" to 12.5)))

        repo.getRawValue(SPEED_ID)

        val content = logged()
        assertThat(content).contains("-> CarEventClient.getRawValue id=$SPEED_ID")
        assertThat(content).contains("<- CarEventClient.getRawValue ok")
    }

    @Test
    fun `given a throwing bus, when polling raw value, then the failure is still logged`() {
        val repo = CarEventClient(transport(throwing = IllegalStateException("navi gone")))

        repo.pollRawValue(SPEED_ID)

        val content = logged()
        assertThat(content).contains("getRawValue(id=$SPEED_ID) threw IllegalStateException")
        assertThat(content).contains("navi gone")
    }

    private fun transport(
        returning: Map<String, Any>? = null,
        throwing: Throwable? = null
    ): CarEventTransport = mockk {
        if (throwing != null) {
            every { getOnce(any()) } throws throwing
        } else {
            every { getOnce(any()) } returns returning
        }
    }

    private companion object {
        const val SPEED_ID = 589828
        const val POLLS = 20
    }
}
