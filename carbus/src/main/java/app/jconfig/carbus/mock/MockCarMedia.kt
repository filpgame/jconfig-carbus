package app.jconfig.carbus.mock

import app.jconfig.carbus.media.CarMedia
import app.jconfig.carbus.media.CarMediaAction
import app.jconfig.carbus.media.CarMediaSource
import app.jconfig.carbus.media.CarMediaState
import app.jconfig.carbus.media.CarMediaTrack
import app.jconfig.carbus.media.CarPlayStatus

/**
 * In-memory [CarMedia] for an emulator or a test: one source with a short playlist. Play,
 * pause, next and previous change what [read] returns. Pass `source = null` for a head unit
 * with nothing selected.
 */
class MockCarMedia(
    private val source: CarMediaSource? = CarMediaSource.BLUETOOTH,
    private val tracks: List<CarMediaTrack> = DEFAULT_TRACKS,
) : CarMedia {
    private var index = 0
    private var status = CarPlayStatus.PAUSED

    override fun bind() = Unit

    override val connected: Boolean = true

    @Synchronized
    override fun read(): CarMediaState? {
        val source = source ?: return null
        val track = tracks.getOrNull(index).takeIf { source.hasTrackInfo }
        return CarMediaState(
            type = MOCK_TYPE,
            source = source,
            track = track,
            status = status.takeIf { source.hasTrackInfo },
            positionMs = if (track == null) 0 else DEFAULT_POSITION_MS,
            durationMs = if (track == null) 0 else DEFAULT_DURATION_MS,
        )
    }

    @Synchronized
    override fun send(state: CarMediaState, action: CarMediaAction) {
        when (action) {
            CarMediaAction.PLAY -> status = CarPlayStatus.PLAYING
            CarMediaAction.PAUSE -> status = CarPlayStatus.PAUSED
            CarMediaAction.NEXT -> index = (index + 1).mod(tracks.size.coerceAtLeast(1))
            CarMediaAction.PREVIOUS -> index = (index - 1).mod(tracks.size.coerceAtLeast(1))
        }
    }

    companion object {
        private const val MOCK_TYPE = 13
        private const val DEFAULT_POSITION_MS = 62_000
        private const val DEFAULT_DURATION_MS = 215_000
        private val DEFAULT_TRACKS = listOf(
            CarMediaTrack("Night Drive", "The Mock Band", "Emulator Sessions", null, null),
            CarMediaTrack("Open Road", "The Mock Band", "Emulator Sessions", null, null),
        )
    }
}
