package app.jconfig.carbus.carinfo

/**
 * Plug-in hybrid setting items in [VDEventCarInfo.MODULE_NEW_ENERGY] (327682).
 *
 * The numbers match `com.desaysv.ivi.extra.project.carinfo.NewEnergyID`. Telemetry items of
 * the same module are in [TelemetryIds].
 */
object NewEnergyIds {
    /**
     * `ID_ENERGY_RECYCLE_LEVEL`: regeneration Low / Medium / High. Write 1 / 2 / 3; reads come
     * back inverted: 0 = high, 1 = medium, 2 (or any other value) = low, 255 = unavailable
     * (keep the last value). The stock settings changes it without any gear or speed check.
     */
    const val ITEM_ENERGY_RECYCLE_LEVEL = 37

    /**
     * `ID_SOC_MANAGER_TYPE`: battery mode Initial / Smart / Forced. Write 1 / 2 / 4; reads
     * 0 or 255 = Initial, 1 = Smart, 3 = Forced (2 is ignored).
     */
    const val ITEM_SOC_MANAGER_TYPE = 55

    /** Subscribed by the stock settings but never displayed; use [ITEM_ENERGY_RECYCLE_LEVEL]. */
    const val ITEM_VCU_EGY_REGEN_LEVEL = 64

    /** `ID_SETSOCSTEP1`: battery-hold target in percent (30..80); only used in Forced. */
    const val ITEM_SOC_TARGET = 92
    const val SOC_TARGET_MIN = 30
    const val SOC_TARGET_MAX = 80

    /** `ID_DISPLAY_MILEAGE`: electric range; decode with [RangeCodec.electricRangeKm]. */
    const val ITEM_ELECTRIC_RANGE = 42

    /** `ID_VCU_CHARGING_STOP_SOC`: charge limit in percent. */
    const val ITEM_CHARGING_STOP_SOC = 61
}
