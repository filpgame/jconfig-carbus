package app.jconfig.carbus.carinfo

import com.desaysv.ivi.extra.project.carinfo.HvacID
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class FanSpecTest {
    @Test
    fun `the fan is written on the set item, not on the climate panel's own control`() {
        assertThat(FanSpec.ITEM_WRITE).isEqualTo(HvacID.ID_AC_SET_BLOW_LEVEL)
        assertThat(FanSpec.ITEM_READ).isEqualTo(HvacID.ID_AC_BLOW_SPEED_LEVEL)
        assertThat(FanSpec.ITEM_WRITE).isNotEqualTo(FanSpec.ITEM_READ)
    }
}
