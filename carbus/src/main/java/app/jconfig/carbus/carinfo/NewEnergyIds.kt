package app.jconfig.carbus.carinfo

/**
 * Plug-in hybrid setting items in [VDEventCarInfo.MODULE_NEW_ENERGY] (327682).
 *
 * The numbers match `com.desaysv.ivi.extra.project.carinfo.NewEnergyID`. Telemetry items of
 * the same module are in [TelemetryIds].
 */
object NewEnergyIds {
    /** `ID_ENERGY_RECYCLE_LEVEL`: regeneration level, written as the UI level + 1. */
    const val ITEM_ENERGY_RECYCLE_LEVEL = 37

    /**
     * `ID_SOC_MANAGER_TYPE`: battery-hold strategy. Writes take command codes 1, 2 and 4;
     * reads return status codes that differ from them, so read back before trusting a write.
     */
    const val ITEM_SOC_MANAGER_TYPE = 55

    /** Read-only fallback when [ITEM_ENERGY_RECYCLE_LEVEL] reports 255. */
    const val ITEM_VCU_EGY_REGEN_LEVEL = 64

    /** `ID_SETSOCSTEP1`: battery-hold target in percent (30..80). */
    const val ITEM_SOC_TARGET = 92
}
