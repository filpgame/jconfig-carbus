package app.jconfig.carbus.adas

import app.jconfig.carbus.vdbus.ConnectionState
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class AdasObjectsTest {
    private class Fake {
        var state = ConnectionState.CONNECTED
        var binds = 0
        val subscriptions = mutableListOf<Pair<Int, (Map<String, Any>) -> Unit>>()
        var lastGet: Map<String, Any>? = null
        var now = 1_000L

        fun adas() = AdasObjects(
            bindDomain = { binds++ },
            connection = { state },
            subscribeRaw = { id, cb -> subscriptions += id to cb },
            getRaw = { lastGet },
            clock = { now },
        )

        fun push(payload: Map<String, Any>) = subscriptions.single().second(payload)
    }

    private fun objectsMessage(json: String): Map<String, Any> = mapOf(
        AdasCabinMessage.KEY_MSG_TYPE to AdasCabinMessage.MSG_TYPE_AR_HUD_ANDROID_TO_QNX,
        AdasCabinMessage.KEY_SUB_TYPE to AdasCabinMessage.SUBTYPE_OBJECTS,
        AdasCabinMessage.KEY_CONTENT to json,
    )

    private val oneCar = """{"ObjectList":[{"TV":1,"TVT":1,"TCL":1,"TLC":0.0,"THC":30.0}]}"""

    @Test
    fun `subscribes to the common cabin message only once connected, and only once`() {
        val fake = Fake()
        fake.state = ConnectionState.CONNECTING
        val adas = fake.adas()
        adas.bind()
        assertThat(fake.binds).isEqualTo(1)
        assertThat(adas.subscribe()).isFalse()
        assertThat(fake.subscriptions).isEmpty()

        fake.state = ConnectionState.CONNECTED
        assertThat(adas.subscribe()).isTrue()
        assertThat(adas.subscribe()).isTrue()
        assertThat(fake.subscriptions.map { it.first }).containsExactly(AdasCabinMessage.CABIN_LAN_MSG_COMMON)
    }

    @Test
    fun `an ADAS frame updates the lists and the time`() {
        val fake = Fake()
        val adas = fake.adas()
        adas.subscribe()
        assertThat(adas.lastFrameAtMs.value).isNull()

        fake.now = 5_000L
        fake.push(objectsMessage(oneCar))
        assertThat(adas.objects.value.single().positionY).isEqualTo(30f)
        assertThat(adas.lastFrameAtMs.value).isEqualTo(5_000L)
        assertThat(adas.rawMessages.value).isEqualTo(1)
    }

    @Test
    fun `every cabin message reaches the raw listeners and the counter, ADAS or not`() {
        val fake = Fake()
        val adas = fake.adas()
        val seen = mutableListOf<Map<String, Any>>()
        adas.addRawListener { seen += it }
        adas.addRawListener { throw IllegalStateException("a broken listener is contained") }
        adas.subscribe()

        val other = mapOf<String, Any>(AdasCabinMessage.KEY_MSG_TYPE to 7, "x" to 1)
        fake.push(other)
        fake.push(objectsMessage(oneCar))

        assertThat(seen).hasSize(2)
        assertThat(seen[0]).isEqualTo(other)
        assertThat(adas.rawMessages.value).isEqualTo(2)
        assertThat(adas.objects.value).hasSize(1)
    }

    @Test
    fun `poll feeds the last message from a plain get`() {
        val fake = Fake()
        val adas = fake.adas()
        assertThat(adas.poll()).isFalse() // nothing came back

        fake.lastGet = objectsMessage(oneCar)
        assertThat(adas.poll()).isTrue()
        assertThat(adas.objects.value).hasSize(1)

        fake.state = ConnectionState.DISCONNECTED
        assertThat(adas.poll()).isFalse()
    }
}
