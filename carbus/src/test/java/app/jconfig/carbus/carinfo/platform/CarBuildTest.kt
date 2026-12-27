package app.jconfig.carbus.carinfo.platform

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class CarBuildTest {

    @ParameterizedTest
    @CsvSource(
        "G7PH_JETOUR_T1J_PHEV_INT_SOP2_03_19741_251112_T, T1J",
        "G7PH_JETOUR_T1J_INT_SOP1_03_14638_250531_R, T1J",
        "G7PH_018T_T1J_PHEV_INT_SOP2_03_24784_260325_R, T1J",
        "G7PH_018T_T1H_PHEV_INT_SOP2_03_24959_260329_R, T1H",
        "G7PH_JETOUR_T1N_FL5_SOP_03_17696_250909_R, T1N",
        "g7ph_jetour_t1n_fl5, T1N"
    )
    fun `given a Jetour build, when detecting, then T1J and its model`(display: String, model: JetourModel) {
        val build = CarBuild(display, product = null)

        assertThat(build.platform).isEqualTo(CarPlatform.T1J)
        assertThat(build.model).isEqualTo(model)
    }

    @ParameterizedTest
    @CsvSource(
        "G7PH_CHERY_T1EJ_INT_VS_SOP6_03_24851_260326_R, g7ph_t1ej",
        "G7PH_CHERY_T1EJ_INT_VS_SOP6_03_12345_251001_R, g7ph_t22_int",
        "G7PH_CHERY_T18T28_INT_AD_SOP8_03_28858_260625_R, ",
        "G7PH_CHERY_T19C_EV_INT_HS_SOP5_03_15998_250719_R, ",
        "G7PH_CHERY_T1E24_INT_HS_SOP2_03_28635_260622_R, ",
        "G7PH_CHERY_T13J_INT_CS_SOP3_03_21818_260106_R, ",
        "G7PH_CHERY_T19FL_INT_CS_SOP2_03_21089_251218_R, ",
        "unknown, ",
        ", "
    )
    fun `given any other build, when detecting, then T1EJ and no model`(display: String?, product: String?) {
        val build = CarBuild(display, product)

        assertThat(build.platform).isEqualTo(CarPlatform.T1EJ)
        assertThat(build.model).isNull()
    }

    @Test
    fun `given the token only in the product, when detecting, then T1J`() {
        assertThat(CarBuild("sdk_gphone", "jetour_t1j").platform).isEqualTo(CarPlatform.T1J)
        assertThat(CarBuild(null, "jetour_t1h").model).isEqualTo(JetourModel.T1H)
    }

    @Test
    fun `given two models named, when detecting, then the display wins`() {
        assertThat(CarBuild("G7PH_JETOUR_T1N_FL5", "jetour_t1j").model).isEqualTo(JetourModel.T1N)
    }

    @Test
    fun `given the drivetrain and market tokens, when read, then only the display counts`() {
        val s06 = CarBuild("G7PH_JETOUR_T1J_PHEV_INT_SOP2_03_19741_251112_T", "jetour_t1j")
        val combustion = CarBuild("G7PH_JETOUR_T1J_INT_SOP1_03_14638_250531_R", "x_phev_y")
        val t1n = CarBuild("G7PH_JETOUR_T1N_FL5_SOP_03_17696_250909_R", null)

        assertThat(listOf(s06.isPhev, s06.isInternational)).containsExactly(true, true)
        assertThat(listOf(combustion.isPhev, combustion.isInternational)).containsExactly(false, true).inOrder()
        assertThat(listOf(t1n.isPhev, t1n.isInternational)).containsExactly(false, false)
        assertThat(CarBuild.UNKNOWN.isPhev).isFalse()
    }
}
