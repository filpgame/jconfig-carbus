package app.jconfig.carbus.adas

/** What one cabin message carried, once it is known to be an ADAS display message. */
sealed class AdasFrame {
    data class Objects(val objects: List<AdasObject>) : AdasFrame()
    data class Lanes(val lines: List<AdasLaneLine>) : AdasFrame()
}

/**
 * Reads the ADAS display lists out of a `CABIN_LAN_MSG_COMMON` payload.
 *
 * The head unit's `carlan` service receives the ADAS controller's objects and lane markings
 * over SOME/IP and forwards them to the QNX side (instrument cluster, AR-HUD) as a
 * `VDCLCommonMessage`: it `set`s event [CABIN_LAN_MSG_COMMON] with `msgType` =
 * [MSG_TYPE_AR_HUD_ANDROID_TO_QNX], a sub type ([SUBTYPE_OBJECTS] or [SUBTYPE_LANES]) and the
 * list as Gson JSON (`{"ObjectList":[…]}`, `{"LaneList":[…]}`). It never publishes
 * `ADAS_DISPLAY_OBJECT_INFO` itself. `VDCLCommonMessage` is a `VDBundleParcelable`, so the
 * payload arrives as plain bundle keys.
 */
object AdasCabinMessage {
    const val CABIN_LAN_MSG_COMMON = 1114113
    const val DOMAIN = "cabin"

    /** `VDValueCabinLan.Cabin_LAN_MSG_Type.AR_HUD_TYPE_ANDROID2QNX`. */
    const val MSG_TYPE_AR_HUD_ANDROID_TO_QNX = 4105
    const val SUBTYPE_LANES = 1
    const val SUBTYPE_OBJECTS = 2

    internal const val KEY_MSG_TYPE = "msgType"
    internal const val KEY_SUB_TYPE = "CabinLanMessageData_SubType"
    internal const val KEY_CONTENT = "CabinLanMessageData_Content"

    /** The frame in [payload], or null when it is another kind of cabin message or unreadable. */
    fun parse(payload: Map<String, Any>): AdasFrame? {
        if ((payload[KEY_MSG_TYPE] as? Number)?.toInt() != MSG_TYPE_AR_HUD_ANDROID_TO_QNX) return null
        val content = payload[KEY_CONTENT] as? String ?: return null
        val root = try {
            MiniJson.parse(content) as? Map<*, *>
        } catch (e: IllegalArgumentException) {
            null
        } ?: return null
        return when ((payload[KEY_SUB_TYPE] as? Number)?.toInt()) {
            SUBTYPE_OBJECTS -> AdasFrame.Objects(root.list("ObjectList").map(::toObject))
            SUBTYPE_LANES -> AdasFrame.Lanes(root.list("LaneList").map(::toLane))
            else -> null
        }
    }

    private fun Map<*, *>.list(key: String): List<Map<*, *>> {
        val value = this[key] ?: entries.firstOrNull { (k, _) -> (k as? String).equals(key, ignoreCase = true) }?.value
        return (value as? List<*>)?.filterIsInstance<Map<*, *>>().orEmpty()
    }

    private fun Map<*, *>.float(key: String): Float = (this[key] as? Number)?.toFloat() ?: 0f

    private fun Map<*, *>.int(key: String): Int = (this[key] as? Number)?.toInt() ?: 0

    private fun toObject(m: Map<*, *>): AdasObject {
        val type = m.int("TVT")
        val lane = m.int("TCL")
        return AdasObject(
            detected = m.int("TV") == 1,
            type = AdasObjectType.fromCode(type),
            lane = AdasObjectLane.fromCode(lane),
            positionX = m.float("TLC"),
            positionY = m.float("THC"),
            relativeLateralSpeed = m.float("TRLaV"),
            relativeLongitudinalSpeed = m.float("TRLoV"),
            width = m.float("TTW"),
            height = m.float("TTH"),
            t0t1 = m.int("TDD"),
            typeCode = type,
            laneCode = lane,
        )
    }

    private fun toLane(m: Map<*, *>) = AdasLaneLine(
        c0 = m.float("C0"),
        c1 = m.float("C1"),
        c2 = m.float("C2"),
        c3 = m.float("C3"),
        type = m.int("LT"),
        quality = m.int("LQ"),
        colour = m.int("LC"),
        closePointX = m.int("LCPx"),
        farPointX = m.int("LFPx"),
        markingWidth = m.float("LMW"),
        position = m.int("LP"),
        t0t1 = m.int("LDD"),
    )
}
