package app.jconfig.carbus.adas

/**
 * What the ADAS controller reports an object to be. Codes from the head unit firmware
 * (`CustomConstant.AdasObject1InfoType` in the `carlan` service; `AdasObjectType` in the
 * event vocabulary).
 */
enum class AdasObjectType(val code: Int) {
    NONE(0),
    CAR(1),
    TRUCK(2),
    BUS(3),
    PEDESTRIAN(4),
    MOTO_BICYCLE(5),
    TRICYCLE(6),
    CONE(7),

    /** A code this library does not know. [AdasObject.typeCode] keeps it. */
    UNKNOWN(-1);

    companion object {
        fun fromCode(code: Int): AdasObjectType = entries.firstOrNull { it.code == code && it != UNKNOWN } ?: UNKNOWN
    }
}

/**
 * Where an object is relative to the car's own lane. Codes from the head unit firmware
 * (`CustomConstant.AdasObject1LocationLane`). The `AdasObjectLane` strings in the event
 * vocabulary name the same eight values.
 */
enum class AdasObjectLane(val code: Int) {
    NONE(0),
    EGO(1),
    LEFT(2),
    RIGHT(3),
    LEFT_CLOSE(4),
    RIGHT_CLOSE(5),

    /** Moving into the car's own lane. */
    CUT_IN(6),

    /** Moving out of the car's own lane. */
    CUT_OUT(7),

    /** A code this library does not know. [AdasObject.laneCode] keeps it. */
    UNKNOWN(-1);

    companion object {
        fun fromCode(code: Int): AdasObjectLane = entries.firstOrNull { it.code == code && it != UNKNOWN } ?: UNKNOWN
    }
}

/**
 * One object the ADAS controller tracks (a `VDAdasObjectInfo`, filled by the `carlan` service
 * from the controller's SOME/IP `AdasObjectInfo`).
 *
 * Units and axes come from the vendor's field names and are **not confirmed on a car yet**:
 * the service copies `Object_1_Postion_X` to `TLC` and `Object_1_Postion_Y` to `THC`, and
 * `Object_1_VEL_X` / `Object_1_VEL_Y` to `TRLaV` / `TRLoV` ("relative lateral / longitudinal
 * velocity"), which points to X = lateral and Y = longitudinal, in metres and metres per second.
 */
data class AdasObject(
    /** `TV` (`Object_1_target_object_detected`): 1 = detected. */
    val detected: Boolean,
    val type: AdasObjectType,
    val lane: AdasObjectLane,
    /** `TLC` (`Object_1_Postion_X`): probably lateral offset, metres. */
    val positionX: Float,
    /** `THC` (`Object_1_Postion_Y`): probably distance ahead, metres. */
    val positionY: Float,
    /** `TRLaV` (`Object_1_VEL_X`): relative lateral velocity. */
    val relativeLateralSpeed: Float,
    /** `TRLoV` (`Object_1_VEL_Y`): relative longitudinal velocity. */
    val relativeLongitudinalSpeed: Float,
    /** `TTW` (`Object_1_WIDTH`). */
    val width: Float,
    /** `TTH` (`Object_1_HEIGHT`). */
    val height: Float,
    /** `TDD` (`Object_1_T0_T1`, truncated to an int by the service): meaning unknown. */
    val t0t1: Int,
    /** `TVT` as received. */
    val typeCode: Int,
    /** `TCL` as received. */
    val laneCode: Int,
)

/**
 * One lane marking the ADAS camera sees (a `VDAdasLaneInfo`, from the controller's
 * `AdasLaneInfo`). The `C0`–`C3` names suggest the usual cubic lane model
 * (`y = C0 + C1·x + C2·x² + C3·x³`); not confirmed on a car yet.
 */
data class AdasLaneLine(
    /** `C0` (`Lane_1_Position_C0`). */
    val c0: Float,
    /** `C1` (`Lane_1_Heading_C1`). */
    val c1: Float,
    /** `C2` (`Lane_1_Curvature_C2`). */
    val c2: Float,
    /** `C3` (`Lane_1_Curvature_Rate_C3`). */
    val c3: Float,
    /** `LT` (`Lane_1_Type`). */
    val type: Int,
    /** `LQ` (`Lane_1_Quality`). */
    val quality: Int,
    /** `LC` (`Lane_1_COLOR`). */
    val colour: Int,
    /** `LCPx` (`Lane_1_CLOSE_POINT_X`, truncated to an int). */
    val closePointX: Int,
    /** `LFPx` (`Lane_1_FAR_POINT_X`, truncated to an int). */
    val farPointX: Int,
    /** `LMW` (`Lane_1_Marking_Width`). */
    val markingWidth: Float,
    /** `LP` (`Lane_1_Position`). */
    val position: Int,
    /** `LDD` (`Lane_1_T0_T1`, truncated to an int). */
    val t0t1: Int,
)
