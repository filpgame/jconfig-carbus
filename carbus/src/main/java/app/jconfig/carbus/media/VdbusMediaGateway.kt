package app.jconfig.carbus.media

import com.desaysv.ivi.vdb.client.VDBus
import com.desaysv.ivi.vdb.event.id.media.VDEventMedia
import com.desaysv.ivi.vdb.event.id.media.bean.VDMediaItem
import com.desaysv.ivi.vdb.event.id.media.bean.VDMediaPlay
import com.desaysv.ivi.vdb.event.id.media.bean.VDMediaPlayActionInfo
import com.desaysv.ivi.vdb.event.id.media.bean.VDMediaPlayTime
import com.desaysv.ivi.vdb.event.id.media.bean.VDMediaType

/**
 * [MediaGateway] over the vendor client. Every get except the current source type must carry
 * a request bean with the media type set; the service dereferences it. A reply for another
 * type than the one asked is dropped, as the head unit's own media card does.
 */
internal class VdbusMediaGateway : MediaGateway {
    private val bus get() = VDBus.getDefault()

    override fun currentType(): Int? =
        VDMediaType.getValue(bus.getOnce(VDEventMedia.CURRENT_SOURCE_TYPE))?.mediaType

    override fun track(type: Int): CarMediaTrack? {
        val request = VDMediaItem().apply { putMediaType(type) }
        val reply = bus.getOnce(VDMediaItem.createEvent(VDEventMedia.MEDIA_SOURCE_INFO, request))
        val info = VDMediaItem.getValue(reply)?.mediaInfo ?: return null
        return CarMediaTrack(info.title, info.artist, info.album, info.albumImgUrl, info.albumBuffer)
    }

    override fun playStatus(type: Int): Int? {
        val request = VDMediaPlay().apply { putMediaType(type) }
        val reply = bus.getOnce(VDMediaPlay.createEvent(VDEventMedia.MEDIA_SOURCE_PLAY_STATUS, request))
        return VDMediaPlay.getValue(reply)?.takeIf { it.mediaType == type }?.playStatus
    }

    override fun playTime(type: Int): Pair<Int, Int>? {
        val request = VDMediaPlayTime().apply { putMediaType(type) }
        val reply = bus.getOnce(VDMediaPlayTime.createEvent(VDEventMedia.MEDIA_SOURCE_PLAY_TIME, request))
        return VDMediaPlayTime.getValue(reply)?.takeIf { it.mediaType == type }?.let { it.position to it.duration }
    }

    override fun control(type: Int, action: Int, keyReason: Int?) {
        val play = VDMediaPlay().apply {
            putMediaType(type)
            putPlayAction(action)
            if (keyReason != null) putMediaPlayActionInfo(VDMediaPlayActionInfo().apply { putReason(keyReason) })
        }
        bus.set(VDMediaPlay.createEvent(VDEventMedia.MEDIA_SOURCE_PLAY_STATUS, play))
    }
}
