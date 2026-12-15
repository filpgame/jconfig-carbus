package app.jconfig.carbus.catalog

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class EventVocabularyTest {

    private fun vocabulary(): EventVocabulary {
        val v = EventVocabulary()
        v.add(ValueConstant("carlan", "NaviDisplayArea", "AREA_UNKNOWN", ValueType.INT, "0"))
        v.add(ValueConstant("carlan", "NaviDisplayArea", "AREA_RIGHT", ValueType.INT, "1"))
        v.add(ValueConstant("carlan", "VDValueCarLan", "MSG_TYPE", ValueType.STRING, "msgType"))
        v.add(ValueConstant("carlan", "AdasLanePosition", "EGO_LEFT", ValueType.STRING, "Ego left"))
        v.add(IdBand("carlan", "", 720896, 786431))
        v.add(IdBand("carlan", "NAVIGATION_MESSAGE", 721696, 721795))
        v.add(IdBand("carlan", "EXTRA", 764586, 786431))
        return v
    }

    @Test
    fun `given an id in a named band, when looked up, then the narrowest wins`() {
        val v = vocabulary()
        assertThat(v.band("carlan", 721700)?.name).isEqualTo("NAVIGATION_MESSAGE")
        assertThat(v.band("carlan", 721900)?.isWholeDomain).isTrue()
        assertThat(v.band("carlan", 770000)?.name).isEqualTo("EXTRA")
        assertThat(v.band("carlan", 1)).isNull()
        assertThat(v.band("cabin", 721700)).isNull()
    }

    @Test
    fun `given bands of a domain, when listed, then narrowest first`() {
        val names = vocabulary().bands("carlan").map { it.name }
        assertThat(names).containsExactly("NAVIGATION_MESSAGE", "EXTRA", "").inOrder()
    }

    @Test
    fun `given a number, when named, then that enum's constant is found`() {
        val v = vocabulary()
        assertThat(v.nameOf("carlan", "NaviDisplayArea", 1)).isEqualTo("AREA_RIGHT")
        assertThat(v.nameOf("carlan", "NaviDisplayArea", 99)).isNull()
        assertThat(v.nameOf("carlan", "NoSuchEnum", 1)).isNull()
    }

    @Test
    fun `given a domain, when listing payload keys, then only the outer class counts`() {
        assertThat(vocabulary().payloadKeys("carlan")).containsExactly("MSG_TYPE", "msgType")
    }

    @Test
    fun `given non-int constants, when asked for a number, then there is none`() {
        val text = ValueConstant("cabin", "VDValueCabinLan", "MSG_TYPE", ValueType.STRING, "1")
        val ordinal = ValueConstant("cabin", "CameraOpParams", "OPEN", ValueType.ENUM, "0")
        assertThat(text.number).isNull()
        assertThat(ordinal.number).isNull()
        assertThat(ordinal.isPayloadKey).isFalse()
    }

    @Test
    fun `given TSV streams, when loaded, then every row is read and the header skipped`() {
        val values = "domain\towner\tconstant\ttype\tvalue\n" +
            "bt\tAudioMode\tCAR\tint\t1\n" +
            "bt\tVDValueBT\tVALUE\tstring\tvalue\n"
        val ranges = "domain\trangeName\tfrom\tto\n" +
            "bt\tDIAL\t262544\t262743\n" +
            "bt\t\t262144\t327679\n"

        val v = EventVocabulary.load(values.byteInputStream(), ranges.byteInputStream())

        assertThat(v.nameOf("bt", "AudioMode", 1)).isEqualTo("CAR")
        assertThat(v.payloadKeys("bt")).containsExactly("VALUE", "value")
        assertThat(v.band("bt", 262600)?.name).isEqualTo("DIAL")
        assertThat(v.band("bt", 300000)?.isWholeDomain).isTrue()
    }

    @Test
    fun `given an unknown value type, when loaded, then rejected`() {
        val values = "domain\towner\tconstant\ttype\tvalue\nbt\tAudioMode\tCAR\tlong\t1\n"
        val ranges = "domain\trangeName\tfrom\tto\n"
        assertThrows<IllegalStateException> {
            EventVocabulary.load(values.byteInputStream(), ranges.byteInputStream())
        }
    }

    @Test
    fun `given the bundled vocabulary, when counting, then 1266 values and 87 bands`() {
        val v = EventVocabulary.loadDefault()
        assertThat(v.allValues()).hasSize(1266)
        assertThat(v.allValues().map { it.domain }.toSet()).hasSize(13)
        assertThat(v.allBands()).hasSize(87)
        assertThat(v.allBands().map { it.domain }.toSet()).hasSize(23)
        assertThat(v.allValues().count { it.type == ValueType.ENUM }).isEqualTo(14)
    }

    @Test
    fun `given the bundled vocabulary, when looked up, then known values and bands exist`() {
        val v = EventVocabulary.loadDefault()
        assertThat(v.band("carlan", 721699)?.name).isEqualTo("NAVIGATION_MESSAGE")
        assertThat(v.band("carlan", 721397)?.name).isEqualTo("MUSIC_MESSAGE")
        assertThat(v.nameOf("carlan", "NaviDisplayArea", 0)).isNotNull()
        assertThat(v.nameOf("bt", "AcceptCallType", 1)).isEqualTo("HOLD")
        assertThat(v.nameOf("bt", "VDValueBT", 1)).isNull()
        assertThat(v.nameOf("media", "MediaType", 9)).isEqualTo("FM")
        assertThat(v.payloadKeys("cabin")).containsEntry("MSG_TYPE", "msgType")
        assertThat(v.payloadKeys("cabin")).containsEntry("CABIN_VALUE", "value")
    }

    @Test
    fun `given the bundled catalog, when placing every event, then its domain covers it`() {
        val catalog = CatalogRegistry.loadDefault()
        val vocabulary = EventVocabulary.loadDefault()
        val outside = catalog.all().filter { vocabulary.band(it.domain, it.id) == null }
        assertThat(outside).isEmpty()
    }
}
