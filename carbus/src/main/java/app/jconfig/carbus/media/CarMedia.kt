package app.jconfig.carbus.media

import android.content.Context
import app.jconfig.carbus.log.CarBusLog
import app.jconfig.carbus.vdbus.CarEventClient
import app.jconfig.carbus.vdbus.ConnectionState

/**
 * The head unit's own media sources (Bluetooth audio, USB, CarPlay, Android Auto, the
 * built-in online apps, radio). They are published by the vendor media service on the VDBus
 * `media` domain and never as an Android `MediaSession`, so a session listener sees nothing
 * while one of them plays. A third-party Android player is the opposite: it has a session
 * and this service does not know it.
 */
enum class CarMediaSource(
    /** Controls go out as a key-down then a key-up, as the phone projections expect. */
    val keyEvents: Boolean = false,
    /** False for the tuner sources: their text and state live on the `tuner` domain. */
    val hasTrackInfo: Boolean = true,
) {
    LOCAL,
    BLUETOOTH,
    CARPLAY(keyEvents = true),
    ANDROID_AUTO(keyEvents = true),
    HICAR(keyEvents = true),
    CARLIFE,
    ONLINE,
    VIDEO,
    RADIO(hasTrackInfo = false),
    DAB(hasTrackInfo = false);

    companion object {
        /**
         * The source behind a media type code, or `null` for the codes that carry nothing to
         * show (unknown, unsupported, and a third-party app holding audio focus). The service
         * has no handler for those and must not be asked about them.
         */
        fun of(type: Int): CarMediaSource? = when (type) {
            2, 3, 4 -> LOCAL
            5, 6, 7, 15 -> VIDEO
            8, 9, 10, 11, 12 -> RADIO
            13 -> BLUETOOTH
            14, 16, 21, 22, 23, 25, 26, 27, 28, 29, 32 -> ONLINE
            17 -> CARLIFE
            18 -> CARPLAY
            19 -> HICAR
            20 -> ANDROID_AUTO
            24 -> DAB
            else -> null
        }
    }
}

enum class CarPlayStatus {
    PLAYING, PAUSED, STOPPED, LOADING;

    companion object {
        /** `null` for the error code and anything outside the table. */
        fun of(code: Int?): CarPlayStatus? = when (code) {
            1 -> PLAYING
            2 -> PAUSED
            3 -> STOPPED
            4 -> LOADING
            else -> null
        }
    }
}

enum class CarMediaAction(internal val code: Int) { PLAY(1), PAUSE(2), PREVIOUS(4), NEXT(5) }

/** Track text and cover of one source. The cover is either a URL or encoded image bytes. */
class CarMediaTrack(
    val title: String?,
    val artist: String?,
    val album: String?,
    val artUrl: String?,
    val artBytes: ByteArray?,
)

/**
 * One reading of the current source. [type] is the raw code [source] was decoded from; pass
 * the whole state back to [CarMedia.send].
 */
class CarMediaState(
    val type: Int,
    val source: CarMediaSource,
    val track: CarMediaTrack?,
    val status: CarPlayStatus?,
    val positionMs: Int,
    val durationMs: Int,
)

/** What an app talks to: [VdbusCarMedia] on the head unit, a fake on an emulator. */
interface CarMedia {
    /** Binds the `media` domain. Call once, from the main thread. */
    fun bind()

    /** Whether the media service is bound. False also when the bind was refused. */
    val connected: Boolean

    /** Synchronous binder calls: keep it off the main thread. `null` = nothing to show. */
    fun read(): CarMediaState?

    fun send(state: CarMediaState, action: CarMediaAction)
}

/** The vendor calls behind [VdbusCarMedia], kept apart so the logic runs in JVM tests. */
internal interface MediaGateway {
    fun currentType(): Int?
    fun track(type: Int): CarMediaTrack?
    fun playStatus(type: Int): Int?

    /** Position and duration, in milliseconds. */
    fun playTime(type: Int): Pair<Int, Int>?
    fun control(type: Int, action: Int, keyReason: Int?)
}

/**
 * [CarMedia] over the vendor media service. There is no state replay on subscribe, and the
 * service answers a plain get, so this polls like the CAR_INFO path does.
 *
 * No vendor call is made unless the domain is `CONNECTED`: the vendor client binds implicitly
 * on get and set, and a refused bind kills the process.
 */
class VdbusCarMedia internal constructor(
    private val gateway: MediaGateway,
    private val connection: () -> ConnectionState,
    private val bindDomain: () -> Unit,
) : CarMedia {

    override fun bind() = bindDomain()

    override val connected: Boolean get() = connection() == ConnectionState.CONNECTED

    override fun read(): CarMediaState? {
        if (!connected) return null
        val type = contained("currentType") { gateway.currentType() } ?: return null
        val source = CarMediaSource.of(type) ?: return null
        if (!source.hasTrackInfo) return CarMediaState(type, source, null, null, 0, 0)
        val time = contained("playTime") { gateway.playTime(type) }
        return CarMediaState(
            type = type,
            source = source,
            track = contained("track") { gateway.track(type) },
            status = CarPlayStatus.of(contained("playStatus") { gateway.playStatus(type) }),
            positionMs = time?.first ?: 0,
            durationMs = time?.second ?: 0,
        )
    }

    override fun send(state: CarMediaState, action: CarMediaAction) {
        if (!connected || !state.source.hasTrackInfo) return
        contained("control") {
            if (state.source.keyEvents) {
                // A key-down left without its key-up would hold the key pressed on the phone.
                try {
                    gateway.control(state.type, action.code, KEY_DOWN)
                } finally {
                    gateway.control(state.type, action.code, KEY_UP)
                }
            } else {
                gateway.control(state.type, action.code, null)
            }
        }
    }

    /** A failing call (a service-side error comes back over binder) costs only that value. */
    private inline fun <T> contained(what: String, block: () -> T): T? = try {
        block()
    } catch (e: RuntimeException) {
        CarBusLog.error(TAG, "media $what failed", e)
        null
    } catch (e: LinkageError) {
        CarBusLog.error(TAG, "media $what failed", e)
        null
    }

    companion object {
        private const val TAG = "CarMedia"
        private const val DOMAIN = "media"
        internal const val KEY_DOWN = 10
        internal const val KEY_UP = 11

        /** The real head unit. Call from the main thread; it initialises the vendor bus. */
        fun create(context: Context): VdbusCarMedia {
            val client = CarEventClient.create(context)
            return VdbusCarMedia(
                gateway = VdbusMediaGateway(),
                connection = { client.connectionState(DOMAIN).value },
                bindDomain = { client.bindDomain(DOMAIN) },
            )
        }
    }
}
