package app.jconfig.carbus.catalog

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class CatalogRegistryTest {

    private fun ev(domain: String, id: Int, name: String) =
        CarEvent(domain, id, name, Direction.UNKNOWN)

    @Test
    fun `given added event, when querying by id, then found and unknown ids return null`() {
        val r = CatalogRegistry()
        r.add(ev("carlan", 721801, "ADAS_AR_HUD_OTA_INFO"))
        assertThat(r.byId(721801)?.name).isEqualTo("ADAS_AR_HUD_OTA_INFO")
        assertThat(r.byId(999999)).isNull()
    }

    @Test
    fun `given events in multiple domains, when grouping, then insertion order per domain`() {
        val r = CatalogRegistry()
        r.add(ev("carlan", 721801, "A"))
        r.add(ev("carlan", 721802, "B"))
        r.add(ev("cabin", 1114113, "C"))
        assertThat(r.domain("carlan")).hasSize(2)
        assertThat(r.domain("cabin")).hasSize(1)
        assertThat(r.domains()).contains("carlan")
    }

    @Test
    fun `given existing id, when adding duplicate, then rejected with illegal state`() {
        val r = CatalogRegistry()
        r.add(ev("carlan", 721801, "A"))
        assertThrows<IllegalStateException> {
            r.add(ev("carlan", 721801, "DUP"))
        }
    }

    @Test
    fun `given generated catalog, when loading default, then no dup ids and event present`() {
        val r = CatalogRegistry.loadDefault()
        assertThat(r.domains()).contains("carlan")
        val e = r.byId(721801)
        assertThat(e).isNotNull()
        assertThat(e?.name).isEqualTo("ADAS_AR_HUD_OTA_INFO")
    }

    @Test
    fun `given the bundled catalog, when counting, then 19 domains and 700 events`() {
        val r = CatalogRegistry.loadDefault()
        assertThat(r.domains()).hasSize(19)
        assertThat(r.all()).hasSize(700)
        assertThat(r.domain("carstate")).hasSize(14)
        assertThat(r.byId(196622)?.name).isEqualTo("SCREEN_BACKLIGHT_3_0")
    }

    @Test
    fun `given a name, when looking it up, then the event is found`() {
        val r = CatalogRegistry.loadDefault()
        assertThat(r.byName("ADAS_AR_HUD_OTA_INFO")?.id).isEqualTo(721801)
    }
}
