package app.jconfig.carbus.carinfo

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class EnergyFlowSpecsTest {

    @Test
    fun `when reading the item ids, then match the vendor contract`() {
        assertThat(EnergyFlowModeSpec.MODULE).isEqualTo(327682)
        assertThat(EnergyFlowModeSpec.ITEM).isEqualTo(8)
        assertThat(DriveFormSpec.MODULE).isEqualTo(327681)
        assertThat(DriveFormSpec.ITEM).isEqualTo(177)
    }

    @Test
    fun `given each drive form code, when decoded, then 2WD, 4WD or none`() {
        listOf(0, 1, 5, 7).forEach { assertThat(DriveFormSpec.decode(it)).isEqualTo(DriveForm.TWO_WHEEL) }
        listOf(2, 3, 4, 6).forEach { assertThat(DriveFormSpec.decode(it)).isEqualTo(DriveForm.FOUR_WHEEL) }
        assertThat(DriveFormSpec.decode(8)).isNull()
        assertThat(DriveFormSpec.decode(null)).isNull()
    }

    @Test
    fun `given a mode outside 0 to 20, when decoded, then it has no value`() {
        assertThat(EnergyFlowModeSpec.modeOrNull(0)).isEqualTo(0)
        assertThat(EnergyFlowModeSpec.modeOrNull(20)).isEqualTo(20)
        assertThat(EnergyFlowModeSpec.modeOrNull(21)).isNull()
        assertThat(EnergyFlowModeSpec.modeOrNull(-1)).isNull()
        assertThat(EnergyFlowModeSpec.modeOrNull(null)).isNull()
    }

    @ParameterizedTest
    @CsvSource(
        "0, FLOW_OFF, NONE, OFF",
        "1, IDLE, NONE, OFF",
        "2, ELECTRIC, DISCHARGE, OFF",
        "3, FLOW_OFF, NONE, OFF",
        "4, EXTEND_RANGE_DISCHARGE, DISCHARGE, ENGINE",
        "5, EXTEND_RANGE_CHARGE, CHARGE, ENGINE",
        "6, FLOW_OFF, NONE, OFF",
        "7, FLOW_OFF, NONE, OFF",
        "8, PARALLEL, DISCHARGE, ENGINE",
        "9, FLOW_OFF, NONE, OFF",
        "10, ENGINE_POWER, NONE, ENGINE",
        "11, RUNNING_GENERATE, CHARGE, ENGINE",
        "12, PARKING_GENERATE, CHARGE, ENGINE",
        "13, REGENERATE_BRAKE, CHARGE, REGEN",
        "14, FLOW_OFF, NONE, OFF",
        "15, CHARGE, CHARGE, OFF",
        "16, DECELERATING_CHARGE, CHARGE, REGEN",
        "17, FLOW_OFF, NONE, OFF",
        "20, FLOW_OFF, NONE, OFF",
    )
    fun `given a 2WD mode, when read, then the native picture's scene comes out`(
        mode: Int,
        scene: EnergyFlowScene,
        battery: BatteryFlow,
        flowClass: EnergyFlowClass,
    ) {
        assertThat(EnergyFlowSpec.scene(DriveForm.TWO_WHEEL, mode)).isEqualTo(scene)
        assertThat(EnergyFlowSpec.batteryFlow(DriveForm.TWO_WHEEL, mode)).isEqualTo(battery)
        assertThat(EnergyFlowSpec.flowClass(DriveForm.TWO_WHEEL, mode)).isEqualTo(flowClass)
    }

    @ParameterizedTest
    @CsvSource(
        "0, FLOW_OFF, NONE, OFF",
        "1, IDLE, NONE, OFF",
        "2, FLOW_OFF, NONE, OFF",
        "3, ELECTRIC, DISCHARGE, OFF",
        "4, FLOW_OFF, NONE, OFF",
        "5, FLOW_OFF, NONE, OFF",
        "6, EXTEND_RANGE_DISCHARGE, DISCHARGE, ENGINE",
        "7, EXTEND_RANGE_CHARGE, CHARGE, ENGINE",
        "8, FLOW_OFF, NONE, OFF",
        "9, PARALLEL, DISCHARGE, ENGINE",
        "10, ENGINE_POWER, DISCHARGE, ENGINE",
        "11, RUNNING_GENERATE, CHARGE, ENGINE",
        "12, PARKING_GENERATE, CHARGE, ENGINE",
        "13, FLOW_OFF, NONE, OFF",
        "14, REGENERATE_BRAKE, CHARGE, REGEN",
        "15, CHARGE, CHARGE, OFF",
        "16, DECELERATING_CHARGE, CHARGE, REGEN",
        "17, REAR_GEAR_ENERGY, DISCHARGE, OFF",
        "18, REAR_GEAR_CHARGING, CHARGE, OFF",
        "19, REAR_GEAR_RELEASE, DISCHARGE, OFF",
        "20, REAR_GEAR_BACK, CHARGE, OFF",
    )
    fun `given a 4WD mode, when read, then the native picture's scene comes out`(
        mode: Int,
        scene: EnergyFlowScene,
        battery: BatteryFlow,
        flowClass: EnergyFlowClass,
    ) {
        assertThat(EnergyFlowSpec.scene(DriveForm.FOUR_WHEEL, mode)).isEqualTo(scene)
        assertThat(EnergyFlowSpec.batteryFlow(DriveForm.FOUR_WHEEL, mode)).isEqualTo(battery)
        assertThat(EnergyFlowSpec.flowClass(DriveForm.FOUR_WHEEL, mode)).isEqualTo(flowClass)
    }

    @Test
    fun `given no mode, when read, then nothing flows`() {
        assertThat(EnergyFlowSpec.scene(DriveForm.TWO_WHEEL, null)).isEqualTo(EnergyFlowScene.FLOW_OFF)
        assertThat(EnergyFlowSpec.batteryFlow(DriveForm.FOUR_WHEEL, null)).isEqualTo(BatteryFlow.NONE)
        assertThat(EnergyFlowSpec.flowClass(DriveForm.TWO_WHEEL, null)).isEqualTo(EnergyFlowClass.OFF)
    }
}
