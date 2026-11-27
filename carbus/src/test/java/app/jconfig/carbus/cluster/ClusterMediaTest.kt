package app.jconfig.carbus.cluster

import app.jconfig.carbus.vdbus.ConnectionState
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class ClusterMediaTest {
    private class FakeGateway : ClusterMediaGateway {
        val calls = mutableListOf<String>()
        override fun id3(origin: Int, title: String, artist: String, cover: String, coverChanged: Boolean) {
            calls += "id3($origin,$title,$artist,$cover,$coverChanged)"
        }
        override fun playStatus(playing: Boolean) { calls += "status($playing)" }
        override fun playTime(positionMs: Int, durationMs: Int) { calls += "time($positionMs,$durationMs)" }
    }

    private fun connected(gateway: FakeGateway) = ClusterMedia(gateway, { ConnectionState.CONNECTED }, {})

    @Test
    fun `a track goes out with blanks for missing fields and the cover flagged only when it changes`() {
        val gateway = FakeGateway()
        val media = connected(gateway)
        assertThat(media.showTrack(ClusterTrack("Song", "", cover = "abc"))).isTrue()
        assertThat(media.showTrack(ClusterTrack("Song 2", "Band", cover = "abc"))).isTrue()
        assertThat(media.showTrack(ClusterTrack("Song 3", "Band"))).isTrue()
        assertThat(gateway.calls).containsExactly(
            "id3(4,Song, ,abc,true)",
            "id3(4,Song 2,Band,abc,false)",
            "id3(4,Song 3,Band, ,true)",
        ).inOrder()
    }

    @Test
    fun `progress sends status then time, clamped to the bean's int range`() {
        val gateway = FakeGateway()
        val media = connected(gateway)
        assertThat(media.showProgress(true, 61_000, 180_000)).isTrue()
        assertThat(media.showProgress(false, -5, Long.MAX_VALUE)).isTrue()
        assertThat(gateway.calls).containsExactly(
            "status(true)", "time(61000,180000)",
            "status(false)", "time(0,${Int.MAX_VALUE})",
        ).inOrder()
    }

    @Test
    fun `clear empties the card and the next cover counts as changed`() {
        val gateway = FakeGateway()
        val media = connected(gateway)
        media.showTrack(ClusterTrack("Song", "Band", cover = "abc"))
        assertThat(media.clear()).isTrue()
        media.showTrack(ClusterTrack("Song", "Band", cover = "abc"))
        assertThat(gateway.calls).containsExactly(
            "id3(4,Song,Band,abc,true)",
            "id3(0, , , ,true)",
            "id3(4,Song,Band,abc,true)",
        ).inOrder()
    }

    @Test
    fun `nothing is sent unless the domain is connected`() {
        for (state in listOf(ConnectionState.FAILED, ConnectionState.CONNECTING, ConnectionState.DISCONNECTED)) {
            val gateway = FakeGateway()
            val media = ClusterMedia(gateway, { state }, {})
            assertThat(media.showTrack(ClusterTrack("Song", "Band"))).isFalse()
            assertThat(media.showProgress(true, 0, 0)).isFalse()
            assertThat(media.clear()).isFalse()
            assertThat(gateway.calls).isEmpty()
        }
    }
}
