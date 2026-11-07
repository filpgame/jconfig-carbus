package app.jconfig.carbus.carinfo

import com.desaysv.ivi.extra.project.carinfo.CarSettingID
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import java.lang.reflect.Method
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class CarInfoProxyTest {
    @BeforeEach
    fun setUp() = CarInfoProxy.resetForTest()

    @AfterEach
    fun tearDown() = CarInfoProxy.resetForTest()

    // A delegate whose method throws, to exercise the per-call failure path.
    class Throwing {
        fun isServiceConnnected(): Boolean = throw RuntimeException("transient IPC")
    }

    @Test
    fun `given sdk class absent off device, when getting item value, then zero default`() {
        assertThat(
            CarInfoProxy.getItemValue(
                VDEventCarInfo.MODULE_CAR_SETTING,
                CarSettingID.ID_CAR_DRIVER_SEAT_HEAT
            )
        ).isEqualTo(0)
        assertThat(CarInfoProxy.isServiceConnected()).isFalse()
    }

    @Test
    fun `given throwing delegate, when calling, then failure does not latch unavailable`() {
        val m: Method = Throwing::class.java.getMethod("isServiceConnnected")
        CarInfoProxy.forceResolvedForTest(Throwing(), m)
        assertThat(CarInfoProxy.isServiceConnected()).isFalse()
        assertWithMessage("per-call failure must NOT latch available=false")
            .that(CarInfoProxy.availableForTest)
            .isTrue()
    }
}
