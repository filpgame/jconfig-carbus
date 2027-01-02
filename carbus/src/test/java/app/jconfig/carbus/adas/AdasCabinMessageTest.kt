package app.jconfig.carbus.adas

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class AdasCabinMessageTest {
    // What Gson writes for the service's VDObjectList / VDLaneList (field names as declared).
    private val objectsJson =
        """{"ObjectList":[""" +
            """{"TCL":1,"TDD":12,"THC":23.5,"TLC":-0.4,"TRLaV":0.1,"TRLoV":-2.25,"TTH":1.5,"TTW":1.8,"TV":1,"TVT":1},""" +
            """{"TCL":6,"TDD":0,"THC":14.0,"TLC":2.9,"TRLaV":-0.6,"TRLoV":0.5,"TTH":3.2,"TTW":2.5,"TV":1,"TVT":2},""" +
            """{"TCL":42,"TDD":0,"THC":0.0,"TLC":0.0,"TRLaV":0.0,"TRLoV":0.0,"TTH":0.0,"TTW":0.0,"TV":0,"TVT":99}""" +
            """]}"""

    private val lanesJson =
        """{"LaneList":[{"C0":-1.75,"C1":0.01,"C2":0.0002,"C3":0.0,"LC":1,"LCPx":2,"LDD":0,"LFPx":60,"LMW":0.15,"LP":1,"LQ":3,"LT":2}]}"""

    private fun message(msgType: Int, subType: Int, content: String): Map<String, Any> = mapOf(
        AdasCabinMessage.KEY_MSG_TYPE to msgType,
        AdasCabinMessage.KEY_SUB_TYPE to subType,
        AdasCabinMessage.KEY_CONTENT to content,
    )

    @Test
    fun `reads the object list`() {
        val frame = AdasCabinMessage.parse(
            message(AdasCabinMessage.MSG_TYPE_AR_HUD_ANDROID_TO_QNX, AdasCabinMessage.SUBTYPE_OBJECTS, objectsJson)
        )
        assertThat(frame).isInstanceOf(AdasFrame.Objects::class.java)
        val objects = (frame as AdasFrame.Objects).objects
        assertThat(objects).hasSize(3)

        val car = objects[0]
        assertThat(car.detected).isTrue()
        assertThat(car.type).isEqualTo(AdasObjectType.CAR)
        assertThat(car.lane).isEqualTo(AdasObjectLane.EGO)
        assertThat(car.positionX).isEqualTo(-0.4f)
        assertThat(car.positionY).isEqualTo(23.5f)
        assertThat(car.relativeLateralSpeed).isEqualTo(0.1f)
        assertThat(car.relativeLongitudinalSpeed).isEqualTo(-2.25f)
        assertThat(car.width).isEqualTo(1.8f)
        assertThat(car.height).isEqualTo(1.5f)
        assertThat(car.t0t1).isEqualTo(12)

        assertThat(objects[1].type).isEqualTo(AdasObjectType.TRUCK)
        assertThat(objects[1].lane).isEqualTo(AdasObjectLane.CUT_IN)

        assertThat(objects[2].detected).isFalse()
        assertThat(objects[2].type).isEqualTo(AdasObjectType.UNKNOWN)
        assertThat(objects[2].typeCode).isEqualTo(99)
        assertThat(objects[2].lane).isEqualTo(AdasObjectLane.UNKNOWN)
        assertThat(objects[2].laneCode).isEqualTo(42)
    }

    @Test
    fun `reads the lane markings`() {
        val frame = AdasCabinMessage.parse(
            message(AdasCabinMessage.MSG_TYPE_AR_HUD_ANDROID_TO_QNX, AdasCabinMessage.SUBTYPE_LANES, lanesJson)
        )
        val line = (frame as AdasFrame.Lanes).lines.single()
        assertThat(line.c0).isEqualTo(-1.75f)
        assertThat(line.c2).isEqualTo(0.0002f)
        assertThat(line.type).isEqualTo(2)
        assertThat(line.quality).isEqualTo(3)
        assertThat(line.colour).isEqualTo(1)
        assertThat(line.closePointX).isEqualTo(2)
        assertThat(line.farPointX).isEqualTo(60)
        assertThat(line.markingWidth).isEqualTo(0.15f)
        assertThat(line.position).isEqualTo(1)
    }

    @Test
    fun `other cabin messages and broken content are not ADAS frames`() {
        assertThat(AdasCabinMessage.parse(message(1, AdasCabinMessage.SUBTYPE_OBJECTS, objectsJson))).isNull()
        assertThat(AdasCabinMessage.parse(message(AdasCabinMessage.MSG_TYPE_AR_HUD_ANDROID_TO_QNX, 3, objectsJson))).isNull()
        assertThat(
            AdasCabinMessage.parse(message(AdasCabinMessage.MSG_TYPE_AR_HUD_ANDROID_TO_QNX, AdasCabinMessage.SUBTYPE_OBJECTS, "{\"ObjectList\":["))
        ).isNull()
        assertThat(AdasCabinMessage.parse(emptyMap())).isNull()
    }

    @Test
    fun `an empty list is a frame with no objects`() {
        val frame = AdasCabinMessage.parse(
            message(AdasCabinMessage.MSG_TYPE_AR_HUD_ANDROID_TO_QNX, AdasCabinMessage.SUBTYPE_OBJECTS, """{"ObjectList":[]}""")
        )
        assertThat((frame as AdasFrame.Objects).objects).isEmpty()
    }

    @Test
    fun `codes map to the vendor constants`() {
        assertThat(AdasObjectType.fromCode(5)).isEqualTo(AdasObjectType.MOTO_BICYCLE)
        assertThat(AdasObjectType.fromCode(7)).isEqualTo(AdasObjectType.CONE)
        assertThat(AdasObjectType.fromCode(-1)).isEqualTo(AdasObjectType.UNKNOWN)
        assertThat(AdasObjectLane.fromCode(7)).isEqualTo(AdasObjectLane.CUT_OUT)
        assertThat(AdasObjectLane.fromCode(4)).isEqualTo(AdasObjectLane.LEFT_CLOSE)
    }
}
