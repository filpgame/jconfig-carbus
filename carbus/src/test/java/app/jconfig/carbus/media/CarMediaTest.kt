package app.jconfig.carbus.media

import app.jconfig.carbus.mock.MockCarMedia
import app.jconfig.carbus.vdbus.ConnectionState
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class CarMediaTest {

    private class FakeGateway(
        var type: Int? = 13,
        var status: Int? = 1,
        var failTrack: Boolean = false,
    ) : MediaGateway {
        val calls = mutableListOf<String>()

        override fun currentType(): Int? = type.also { calls += "type" }

        override fun track(type: Int): CarMediaTrack? {
            calls += "track($type)"
            if (failTrack) throw NullPointerException("service side")
            return CarMediaTrack("Title", "Artist", "Album", null, null)
        }

        override fun playStatus(type: Int): Int? = status.also { calls += "status($type)" }

        override fun playTime(type: Int): Pair<Int, Int>? = (5_000 to 60_000).also { calls += "time($type)" }

        var failKeyDown = false

        override fun control(type: Int, action: Int, keyReason: Int?) {
            calls += "control($type,$action,$keyReason)"
            if (failKeyDown && keyReason == VdbusCarMedia.KEY_DOWN) throw IllegalStateException("service side")
        }
    }

    private fun media(gateway: MediaGateway, state: ConnectionState = ConnectionState.CONNECTED) =
        VdbusCarMedia(gateway, connection = { state }, bindDomain = {})

    @Test
    fun `reads the current source with its track, status and time`() {
        val state = media(FakeGateway()).read()!!
        assertThat(state.source).isEqualTo(CarMediaSource.BLUETOOTH)
        assertThat(state.track?.title).isEqualTo("Title")
        assertThat(state.status).isEqualTo(CarPlayStatus.PLAYING)
        assertThat(state.positionMs).isEqualTo(5_000)
        assertThat(state.durationMs).isEqualTo(60_000)
    }

    @Test
    fun `makes no vendor call unless the domain is connected`() {
        for (state in listOf(ConnectionState.FAILED, ConnectionState.CONNECTING, ConnectionState.DISCONNECTED)) {
            val gateway = FakeGateway()
            val media = media(gateway, state)
            assertThat(media.connected).isFalse()
            assertThat(media.read()).isNull()
            media.send(CarMediaState(13, CarMediaSource.BLUETOOTH, null, null, 0, 0), CarMediaAction.NEXT)
            assertThat(gateway.calls).isEmpty()
        }
    }

    @Test
    fun `codes with nothing behind them are never queried`() {
        // 1 unknown, 30 and 31 unsupported, 33 a third-party app: the service has no handler.
        for (type in listOf(1, 30, 31, 33, 99)) {
            val gateway = FakeGateway(type = type)
            assertThat(media(gateway).read()).isNull()
            assertThat(gateway.calls).containsExactly("type")
        }
    }

    @Test
    fun `tuner sources are reported without track queries or controls`() {
        val gateway = FakeGateway(type = 9)
        val media = media(gateway)
        val state = media.read()!!
        assertThat(state.source).isEqualTo(CarMediaSource.RADIO)
        assertThat(state.track).isNull()
        assertThat(state.status).isNull()
        media.send(state, CarMediaAction.NEXT)
        assertThat(gateway.calls).containsExactly("type")
    }

    @Test
    fun `phone projections get a key down then a key up`() {
        for (type in listOf(18, 19, 20)) {
            val gateway = FakeGateway(type = type)
            val media = media(gateway)
            media.send(media.read()!!, CarMediaAction.NEXT)
            assertThat(gateway.calls.takeLast(2))
                .containsExactly("control($type,5,10)", "control($type,5,11)").inOrder()
        }
    }

    @Test
    fun `the key up still goes out when the key down fails`() {
        val gateway = FakeGateway(type = 18).apply { failKeyDown = true }
        val media = media(gateway)
        media.send(media.read()!!, CarMediaAction.NEXT)
        assertThat(gateway.calls.takeLast(2)).containsExactly("control(18,5,10)", "control(18,5,11)").inOrder()
    }

    @Test
    fun `other sources get one plain command`() {
        val gateway = FakeGateway(type = 3)
        val media = media(gateway)
        media.send(media.read()!!, CarMediaAction.PAUSE)
        assertThat(gateway.calls.last()).isEqualTo("control(3,2,null)")
    }

    @Test
    fun `a failing call costs only its own value`() {
        val state = media(FakeGateway(failTrack = true)).read()!!
        assertThat(state.track).isNull()
        assertThat(state.status).isEqualTo(CarPlayStatus.PLAYING)
    }

    @Test
    fun `status codes outside the table are unknown`() {
        assertThat(CarPlayStatus.of(100)).isNull()
        assertThat(CarPlayStatus.of(-1)).isNull()
        assertThat(CarPlayStatus.of(null)).isNull()
        assertThat(CarPlayStatus.of(4)).isEqualTo(CarPlayStatus.LOADING)
    }

    @Test
    fun `the mock plays, pauses and skips`() {
        val mock = MockCarMedia()
        val first = mock.read()!!
        assertThat(first.status).isEqualTo(CarPlayStatus.PAUSED)
        mock.send(first, CarMediaAction.PLAY)
        mock.send(first, CarMediaAction.NEXT)
        val second = mock.read()!!
        assertThat(second.status).isEqualTo(CarPlayStatus.PLAYING)
        assertThat(second.track?.title).isNotEqualTo(first.track?.title)
        assertThat(MockCarMedia(source = null).read()).isNull()
    }
}
