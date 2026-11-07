package app.jconfig.carbus.carinfo

/**
 * Item ids in `MODULE_NEW_ENERGY` (327682) that drive the energy-flow
 * visualization (the hybrid power-flow animation of the native app). The
 * numbers match `com.desaysv.ivi.extra.project.carinfo.NewEnergyID`.
 *
 * Module constant lives in `VDEventCarInfo.MODULE_*`.
 *
 * On-car confirmed 2026-07-14 / 2026-07-25 (cluster-verified, parked /
 * ACC-on / handbrake up). A wrong id silently reads back 0 — treat them
 * as a contract with the real car:
 *
 * - `MODULE_NEW_ENERGY / 8` — energy-flow mode (0..20), see the
 *   `ENERGY_FLOW_MODE_*` constants.
 * - `MODULE_NEW_ENERGY / 9` — display speed in km/h.
 * - `MODULE_NEW_ENERGY / 10` — battery SoC % (0..100).
 *
 * Drive form (2WD vs 4WD) comes from `MODULE_CAR_SETTING / 177`:
 * {0,1,5,7} = 2WD, {2,3,4,6} = 4WD, anything else has no energy flow.
 */
object EnergyFlowIds {
    const val MODULE_ENERGY = VDEventCarInfo.MODULE_NEW_ENERGY

    const val ITEM_ENERGY_FLOW_MODE = 8
    const val ITEM_DISPLAY_SPEED = 9
    const val ITEM_BATTERY_SOC = 10

    const val ENERGY_FLOW_MODE_STANDBY = 0
    const val ENERGY_FLOW_MODE_2WD_CHARGE_CONNECTED = 1
    const val ENERGY_FLOW_MODE_2WD_ELECTRIC = 2
    const val ENERGY_FLOW_MODE_2WD_EXTEND_RANGE_DISCHARGE = 4
    const val ENERGY_FLOW_MODE_2WD_EXTEND_RANGE_CHARGE = 5
    const val ENERGY_FLOW_MODE_2WD_PARALLEL = 8
    const val ENERGY_FLOW_MODE_2WD_ENGINE_POWER = 10
    const val ENERGY_FLOW_MODE_2WD_RUNNING_GENERATE = 11
    const val ENERGY_FLOW_MODE_2WD_PARKING_GENERATE = 12
    const val ENERGY_FLOW_MODE_2WD_REGENERATE_BRAKE = 13
    const val ENERGY_FLOW_MODE_2WD_CHARGE = 15
    const val ENERGY_FLOW_MODE_2WD_DECELERATING_CHARGE = 16

    const val MODULE_CAR_SETTING = VDEventCarInfo.MODULE_CAR_SETTING

    const val ITEM_CAR_SETTING_DRIVE_FORM = 177

    @Suppress("MagicNumber")
    val DRIVE_FORM_2WD: Set<Int> = setOf(0, 1, 5, 7)

    @Suppress("MagicNumber")
    val DRIVE_FORM_4WD: Set<Int> = setOf(2, 3, 4, 6)
}
