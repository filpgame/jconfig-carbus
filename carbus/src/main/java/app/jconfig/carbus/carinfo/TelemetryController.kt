package app.jconfig.carbus.carinfo

import android.content.Context

/**
 * Telemetry items read through [CarInfoProxy].
 *
 * The raw VDBus `vehicle` domain is SELinux-blocked for `untrusted_app` and NPEs on
 * `carinfo/MODULE_*` subscribe, so battery, gear and power are polled here with
 * `getItemValue`; the proxy has no subscribe. A wrong id silently reads back 0, so these
 * numbers are a contract with the real car.
 *
 * Confirmed on-car 2026-07-14 on a Jaecoo 7 PHEV (parked, ACC on, handbrake up) unless the
 * KDoc of the item says otherwise.
 */
object TelemetryIds {
    const val MODULE_ENERGY = VDEventCarInfo.MODULE_NEW_ENERGY
    const val MODULE_READONLY = VDEventCarInfo.MODULE_READONLY_INFO

    /** `NewEnergyID.ID_BMSH_SOC_REMANING`: driver-facing state of charge in percent (87 seen). */
    const val ITEM_BATTERY_SOC = 10

    /** `NewEnergyID.ID_BATTERY_HEALTH`: battery health in percent (100 seen). */
    const val ITEM_BATTERY_HEALTH = 25

    /** `ReadOnlyID.ID_GEARBOX_STATE`: decode with [Gear.fromCode]. */
    const val ITEM_GEAR = 26

    /**
     * `ReadOnlyID.ID_ENDURANCE_KM`: the fuel range, two bytes big-endian, read with
     * `getItemValues` and decoded with [RangeCodec.fuelRangeKm] or [FuelRangeSpec]; `[240, 0]`
     * (`0xF000`) or 0 means no value. The scalar is only the high byte (hence an early on-car
     * read of 1). The head unit's total range is this plus [ITEM_ELECTRIC_RANGE_KM].
     */
    const val ITEM_RANGE_KM = 72

    /**
     * `NewEnergyID.ID_DISPLAY_MILEAGE`: electric range in km, 2 bytes big-endian; 1023 and
     * above mean unavailable.
     */
    const val ITEM_ELECTRIC_RANGE_KM = NewEnergyIds.ITEM_ELECTRIC_RANGE

    /** `ReadOnlyID.ID_FUEL_PERCENT`: fuel level %; decode with [RangeCodec.fuelPercent]. */
    const val ITEM_FUEL_PERCENT = 68

    /** `ReadOnlyID.ID_ENGINE_STATE`: 1 = engine running. Not yet observed on-car. */
    const val ITEM_ENGINE_STATE = 74

    /** `ReadOnlyID.ID_CAR_SPEED`: km/h (0 at rest). */
    const val ITEM_CAR_SPEED = 0

    /**
     * `ReadOnlyID.ID_CAR_POWER_MODE`: 1 off (head unit and cluster on), 2 ACC, 4 READY; decode
     * with [PowerStateSpec]. Replaces the `carstate/POWER_STATUS` VDBus event, which never fires.
     */
    const val ITEM_POWER_MODE = 13

    /** `NewEnergyID.ID_DRIVE_MODE`: 0 = Eco, 1 = Normal, 2 = Sport, all confirmed. */
    const val ITEM_DRIVE_MODE = 4

    /**
     * `NewEnergyID.ID_DISPLAY_SOC`: the SoC the cluster shows, two bytes big-endian in hundredths
     * of a percent. The scalar is only the high byte (the 34 once read against the cluster's 87);
     * read it with [DisplaySocSpec].
     */
    const val ITEM_DISPLAY_SOC = 44
}

/**
 * One telemetry snapshot. `null` means the read failed.
 *
 * @property gearCode the raw `ID_GEARBOX_STATE` code; decode it with [Gear.fromCode].
 * @property powerOn `ID_CAR_POWER_MODE != 0`. Only 4 (on) is confirmed on-car; an EV-aware
 *   ignition check should require `== 4`.
 */
data class Telemetry(
    val batterySoc: Int? = null,
    val batteryHealth: Int? = null,
    val gearCode: Int? = null,
    val rangeKm: Int? = null,
    val electricRangeKm: Int? = null,
    val powerOn: Boolean? = null,
    val driveMode: Int? = null
)

/** Reads [Telemetry] from a [CarBus]. Failures are contained by the bus; no try/catch here. */
class TelemetryController(private val bus: CarBus) {

    /**
     * Must be called on the **main thread**. The vendor proxy binds CAR_INFO and delivers its
     * connect callback through a main-thread handler; an init from another thread leaves
     * `isServiceConnected()` false forever and every read returns 0.
     */
    fun init(context: Context) {
        bus.init(context)
    }

    fun isConnected(): Boolean = bus.isServiceConnected()

    private fun read(module: Int, id: Int): Int? = bus.getItemValueOrNull(module, id)

    fun read(): Telemetry = Telemetry(
        batterySoc = read(TelemetryIds.MODULE_ENERGY, TelemetryIds.ITEM_BATTERY_SOC),
        batteryHealth = read(TelemetryIds.MODULE_ENERGY, TelemetryIds.ITEM_BATTERY_HEALTH),
        gearCode = read(TelemetryIds.MODULE_READONLY, TelemetryIds.ITEM_GEAR),
        rangeKm = RangeCodec.fuelRangeKm(bus.getItemValues(TelemetryIds.MODULE_READONLY, TelemetryIds.ITEM_RANGE_KM)),
        electricRangeKm = RangeCodec.electricRangeKm(
            bus.getItemValues(TelemetryIds.MODULE_ENERGY, TelemetryIds.ITEM_ELECTRIC_RANGE_KM)
        ),
        powerOn = read(TelemetryIds.MODULE_READONLY, TelemetryIds.ITEM_POWER_MODE)?.let { it != 0 },
        driveMode = read(TelemetryIds.MODULE_ENERGY, TelemetryIds.ITEM_DRIVE_MODE)
    )
}
