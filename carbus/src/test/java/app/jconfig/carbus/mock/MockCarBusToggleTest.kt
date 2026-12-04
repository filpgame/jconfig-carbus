package app.jconfig.carbus.mock

import app.jconfig.carbus.carinfo.CabinTempSpec
import app.jconfig.carbus.carinfo.VDEventCarInfo
import com.desaysv.ivi.extra.project.carinfo.CarSettingID
import com.desaysv.ivi.extra.project.carinfo.HvacID
import com.desaysv.ivi.extra.project.carinfo.NewEnergyID
import com.desaysv.ivi.extra.project.carinfo.ReadOnlyID
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class MockCarBusToggleTest {

    @Test
    fun `given mock bus, when writing the passenger temperature, then it reads back on its own item`() {
        val bus = MockCarBus()

        bus.sendItemValue(VDEventCarInfo.MODULE_HVAC, CabinTempSpec.ITEM_PASSENGER_WRITE, CabinTempSpec.toRaw(25))

        assertThat(bus.getItemValue(VDEventCarInfo.MODULE_HVAC, CabinTempSpec.ITEM_PASSENGER_READ))
            .isEqualTo(CabinTempSpec.toRaw(25))
        assertThat(bus.getItemValue(VDEventCarInfo.MODULE_HVAC, CabinTempSpec.ITEM_READ))
            .isNotEqualTo(CabinTempSpec.toRaw(25))
    }

    @Test
    fun `given mock bus, when reading toggle targets, then seeded states are usable`() {
        val bus = MockCarBus()

        assertThat(bus.getItemValue(VDEventCarInfo.MODULE_HVAC, HvacID.ID_AC_WORKING))
            .isEqualTo(2)
        assertThat(
            bus.getItemValue(
                VDEventCarInfo.MODULE_HVAC,
                HvacID.ID_AC_CIRCULATION_MODE
            )
        ).isEqualTo(2)
        assertThat(
            bus.getItemValue(
                VDEventCarInfo.MODULE_CAR_SETTING,
                CarSettingID.ID_CAR_AUTO_HOLD
            )
        ).isEqualTo(0)
        assertThat(
            bus.getItemValue(
                VDEventCarInfo.MODULE_NEW_ENERGY,
                NewEnergyID.ID_IHU_EPBSWTSTS
            )
        ).isEqualTo(0)
        assertThat(
            bus.getItemValue(
                VDEventCarInfo.MODULE_READONLY_INFO,
                ReadOnlyID.ID_CAR_SPEED
            )
        ).isEqualTo(0)
    }

    @Test
    fun `given mock bus, when sending circulation commands, then read state follows command`() {
        val bus = MockCarBus()

        bus.sendItemValue(
            VDEventCarInfo.MODULE_HVAC,
            HvacID.ID_AC_CIRCULATION_MODE,
            1
        )
        assertThat(bus.getItemValue(VDEventCarInfo.MODULE_HVAC, HvacID.ID_AC_CIRCULATION_MODE))
            .isEqualTo(0)

        bus.sendItemValue(
            VDEventCarInfo.MODULE_HVAC,
            HvacID.ID_AC_CIRCULATION_MODE,
            2
        )
        assertThat(bus.getItemValue(VDEventCarInfo.MODULE_HVAC, HvacID.ID_AC_CIRCULATION_MODE))
            .isEqualTo(2)
    }

    @Test
    fun `given mock bus, when sending auto hold commands, then read state follows SystemUI`() {
        val bus = MockCarBus()

        bus.sendItemValue(VDEventCarInfo.MODULE_CAR_SETTING, CarSettingID.ID_CAR_AUTO_HOLD, 1)
        assertThat(
            bus.getItemValue(
                VDEventCarInfo.MODULE_CAR_SETTING,
                CarSettingID.ID_CAR_AUTO_HOLD
            )
        ).isEqualTo(1)

        bus.sendItemValue(VDEventCarInfo.MODULE_CAR_SETTING, CarSettingID.ID_CAR_AUTO_HOLD, 2)
        assertThat(
            bus.getItemValue(
                VDEventCarInfo.MODULE_CAR_SETTING,
                CarSettingID.ID_CAR_AUTO_HOLD
            )
        ).isEqualTo(0)
    }

    @Test
    fun `given mock bus, when sending EPB commands, then read state follows SystemUI`() {
        val bus = MockCarBus()

        bus.sendItemValue(
            VDEventCarInfo.MODULE_NEW_ENERGY,
            NewEnergyID.ID_IHU_EPBSWTSTS,
            2
        )
        assertThat(
            bus.getItemValue(
                VDEventCarInfo.MODULE_NEW_ENERGY,
                NewEnergyID.ID_IHU_EPBSWTSTS
            )
        ).isEqualTo(1)

        bus.sendItemValue(
            VDEventCarInfo.MODULE_NEW_ENERGY,
            NewEnergyID.ID_IHU_EPBSWTSTS,
            1
        )
        assertThat(
            bus.getItemValue(
                VDEventCarInfo.MODULE_NEW_ENERGY,
                NewEnergyID.ID_IHU_EPBSWTSTS
            )
        ).isEqualTo(0)
    }

    @Test
    fun `given fresh mock bus, when reading gear and key, then parked on key one`() {
        val bus = MockCarBus()

        assertThat(
            bus.getItemValue(VDEventCarInfo.MODULE_READONLY_INFO, ReadOnlyID.ID_GEARBOX_STATE)
        ).isEqualTo(1)
        assertThat(
            bus.getItemValue(VDEventCarInfo.MODULE_CAR_SETTING, CarSettingID.ID_CAR_LOCK_ID)
        ).isEqualTo(1)
    }
}
