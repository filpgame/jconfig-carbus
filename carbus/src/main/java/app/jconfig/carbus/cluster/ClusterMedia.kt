package app.jconfig.carbus.cluster

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import app.jconfig.carbus.log.CarBusLog
import app.jconfig.carbus.vdbus.CarEventClient
import app.jconfig.carbus.vdbus.ConnectionState
import com.desaysv.ivi.vdb.client.VDBus
import com.desaysv.ivi.vdb.event.id.carlan.VDEventCarLan
import com.desaysv.ivi.vdb.event.id.carlan.bean.VDMusicID3Info
import com.desaysv.ivi.vdb.event.id.carlan.bean.VDMusicPlayStatus
import com.desaysv.ivi.vdb.event.id.carlan.bean.VDMusicPlayTime
import java.io.ByteArrayOutputStream

/** A track as the cluster's media card shows it. */
data class ClusterTrack(
    val title: String,
    val artist: String,
    /** The cover from [ClusterMedia.encodeCover], or null for none. */
    val cover: String? = null,
    /** Which kind of source the cluster labels it as; see [ClusterMedia.ORIGIN_ONLINE]. */
    val origin: Int = ClusterMedia.ORIGIN_ONLINE,
)

/** The three `carlan` media signals behind [ClusterMedia], kept apart so the logic runs in JVM tests. */
internal interface ClusterMediaGateway {
    fun id3(origin: Int, title: String, artist: String, cover: String, coverChanged: Boolean)
    fun playStatus(playing: Boolean)
    fun playTime(positionMs: Int, durationMs: Int)
}

/**
 * Writes the instrument cluster's media card: title, artist and cover, play status, and play
 * time, as the car's own meter service does for the head unit's sources. That service fills the
 * card only from the car's own sources, so an app that plays on its own (no vendor source behind
 * it) never reaches the cluster; this lets such an app put its track there.
 *
 * The meter service writes the same signals whenever the car's own source or audio focus changes,
 * so whatever is written here lasts until then. No vendor call is made unless the `carlan`
 * domain is `CONNECTED`; the methods return whether the signals went out.
 */
class ClusterMedia internal constructor(
    private val gateway: ClusterMediaGateway,
    private val connection: () -> ConnectionState,
    private val bindDomain: () -> Unit,
) {
    private var lastCover: String? = null

    /** Binds the `carlan` domain. Call once, from the main thread. */
    fun bind() = bindDomain()

    val connected: Boolean get() = connection() == ConnectionState.CONNECTED

    /** Title, artist and cover. The cover is only flagged as changed when it differs from the last one. */
    @Synchronized
    fun showTrack(track: ClusterTrack): Boolean = signal {
        val cover = track.cover?.takeIf { it.isNotBlank() } ?: BLANK
        gateway.id3(track.origin, track.title.ifBlank { BLANK }, track.artist.ifBlank { BLANK }, cover, cover != lastCover)
        lastCover = cover
    }

    /** Play or pause, and the position within the track, both in milliseconds. */
    fun showProgress(playing: Boolean, positionMs: Long, durationMs: Long): Boolean = signal {
        gateway.playStatus(playing)
        gateway.playTime(positionMs.toIntClamped(), durationMs.toIntClamped())
    }

    /** Empties the card, as the meter service does when no source is playing. */
    @Synchronized
    fun clear(): Boolean = signal {
        gateway.id3(ORIGIN_NONE, BLANK, BLANK, BLANK, true)
        lastCover = null
    }

    private inline fun signal(block: () -> Unit): Boolean {
        if (!connected) return false
        return try {
            block()
            true
        } catch (e: RuntimeException) {
            CarBusLog.error(TAG, "cluster media signal failed", e)
            false
        } catch (e: LinkageError) {
            CarBusLog.error(TAG, "cluster media signal failed", e)
            false
        }
    }

    private fun Long.toIntClamped(): Int = coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()

    companion object {
        private const val TAG = "ClusterMedia"
        private const val DOMAIN = "carlan"
        /** The meter service's empty fields are a single space, not an empty string. */
        internal const val BLANK = " "
        private const val COVER_MAX = 300
        private const val COVER_SIZE = 256
        private const val COVER_QUALITY = 60

        /** No source: the card is empty. */
        const val ORIGIN_NONE = 0

        /**
         * The kind the meter service gives the head unit's online music sources. Not confirmed on
         * the cluster itself; another kind may label the card differently.
         */
        const val ORIGIN_ONLINE = 4

        /**
         * A cover in the card's format: a JPEG at quality 60, scaled to 256 px when either side
         * is over 300 px, then Base64. Run it off the main thread.
         */
        fun encodeCover(bitmap: Bitmap): String {
            val scaled = if (bitmap.width > COVER_MAX || bitmap.height > COVER_MAX) {
                Bitmap.createScaledBitmap(bitmap, COVER_SIZE, COVER_SIZE, true)
            } else {
                bitmap
            }
            val bytes = ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, COVER_QUALITY, out)
                out.toByteArray()
            }
            return Base64.encodeToString(bytes, Base64.DEFAULT)
        }

        /** The real head unit. Call from the main thread; it initialises the vendor bus. */
        fun create(context: Context): ClusterMedia {
            val client = CarEventClient.create(context)
            return ClusterMedia(
                gateway = VdbusClusterMediaGateway(),
                connection = { client.connectionState(DOMAIN).value },
                bindDomain = { client.bindDomain(DOMAIN) },
            )
        }
    }
}

/** [ClusterMediaGateway] over the vendor client. */
internal class VdbusClusterMediaGateway : ClusterMediaGateway {
    override fun id3(origin: Int, title: String, artist: String, cover: String, coverChanged: Boolean) {
        val info = VDMusicID3Info().apply {
            setOrigin(origin)
            setSongIndex(0)
            setSongName(title)
            setSongArtist(artist)
            setSongAlbum(ClusterMedia.BLANK)
            setSongSchools(ClusterMedia.BLANK)
            setSongAges(ClusterMedia.BLANK)
            setIsChangeAlbumPic(coverChanged.toString())
            setSongAlbumPicture(cover)
        }
        VDBus.getDefault().set(VDMusicID3Info.createEvent(VDEventCarLan.MUSIC_ID3_INFO, info))
    }

    override fun playStatus(playing: Boolean) {
        val status = VDMusicPlayStatus().apply { setMusicPlayStatus(if (playing) "Play" else "Pause") }
        VDBus.getDefault().set(VDMusicPlayStatus.createEvent(VDEventCarLan.MUSIC_PLAY_STATUS, status))
    }

    override fun playTime(positionMs: Int, durationMs: Int) {
        val time = VDMusicPlayTime().apply {
            setCurrentPlayingTime(positionMs)
            setTotalPlayTime(durationMs)
        }
        VDBus.getDefault().set(VDMusicPlayTime.createEvent(VDEventCarLan.MUSIC_PLAY_TIME, time))
    }
}
