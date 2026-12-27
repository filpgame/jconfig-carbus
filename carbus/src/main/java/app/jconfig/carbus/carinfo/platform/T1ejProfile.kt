package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.BatteryMode
import app.jconfig.carbus.carinfo.CabinTempSpec
import app.jconfig.carbus.carinfo.CarBus
import app.jconfig.carbus.carinfo.CarSignalSet
import app.jconfig.carbus.carinfo.CarSignals
import app.jconfig.carbus.carinfo.ClimateSwitch
import app.jconfig.carbus.carinfo.FanSpec
import app.jconfig.carbus.carinfo.HudIds
import app.jconfig.carbus.carinfo.NewEnergyIds
import app.jconfig.carbus.carinfo.RangeCodec
import app.jconfig.carbus.carinfo.Telemetry
import app.jconfig.carbus.carinfo.TelemetryIds
import app.jconfig.carbus.carinfo.VDEventCarInfo
import com.desaysv.ivi.extra.project.carinfo.CarSettingID
import com.desaysv.ivi.extra.project.carinfo.HvacID
import com.desaysv.ivi.extra.project.carinfo.NewEnergyID

/**
 * The T1EJ platform (Jaecoo 7, Tiggo 8 and 9 and the other Chery families): the constants of the
 * `carinfo` package behind the [CarProfile] interface. It takes every write and blocks no read.
 */
@Suppress("MagicNumber")
internal object T1ejProfile : CarProfile {
    private const val CS = VDEventCarInfo.MODULE_CAR_SETTING
    private const val NE = VDEventCarInfo.MODULE_NEW_ENERGY
    private const val HVAC = VDEventCarInfo.MODULE_HVAC
    private val CLIMATE_STATUSES = 0..2

    override val platform = CarPlatform.T1EJ

    override val signals: CarSignalSet = CarSignals

    override val cabinTemp = CabinTempCodec(
        readItem = CabinTempSpec.ITEM_READ,
        writeItem = CabinTempSpec.ITEM_WRITE,
        passengerReadItem = CabinTempSpec.ITEM_PASSENGER_READ,
        passengerWriteItem = CabinTempSpec.ITEM_PASSENGER_WRITE,
        rawOffset = CabinTempSpec.RAW_OFFSET,
        stepsPerDegree = 1,
        minCelsius = CabinTempSpec.MIN,
        maxCelsius = CabinTempSpec.MAX,
        lowCelsius = CabinTempSpec.LOW,
        highCelsius = CabinTempSpec.HIGH,
    )

    override val fan = FanEncoding(
        readItem = FanSpec.ITEM_READ,
        writeItem = FanSpec.ITEM_WRITE,
        minLevel = FanSpec.MIN,
        maxLevel = FanSpec.MAX,
    )

    override val rearDefrost = ToggleSpec(
        module = HVAC,
        item = HvacID.ID_AC_REAR_DEFROST,
        onCommand = 1,
        offCommand = 1,
        readOn = setOf(1),
        readOff = setOf(0, 2),
    )

    override val steeringWheelHeat = ToggleSpec(
        module = CS,
        item = CarSettingID.ID_CAR_STEER_WHEEL_HEAT,
        onCommand = 1,
        offCommand = 1,
        readOn = setOf(1),
        readOff = setOf(0),
    )

    override val seatClimate = SeatClimateEncoding.Separate(
        leftHeat = CarSettingID.ID_CAR_DRIVER_SEAT_HEAT,
        rightHeat = CarSettingID.ID_CAR_COPILOT_SEAT_HEAT,
        leftVentilation = CarSettingID.ID_CAR_DRIVER_SEAT_VENTILATION,
        rightVentilation = CarSettingID.ID_CAR_COPILOT_SEAT_VENTILATION,
    )

    override val seatMemory = SeatMemoryEncoding.DualSlot(
        item = CarSettingID.ID_CAR_SELECT_SEAT_MIRROR_POSI,
        maxSlot = 3,
    )

    override val sunroof = SunroofEncoding(
        item = 123,
        openValue = 11,
        closeValue = 1,
        tiltValue = null,
        stateItem = CarSettingID.ID_CAR_SPF_POSI,
        closedState = 1,
        unavailableState = 255,
    )

    override val sunshade = SunshadeEncoding(
        item = 124,
        openValue = 5,
        closeValue = 6,
        positionItem = 131,
        positionOpen = 11,
        positionClose = 1,
        stateItem = CarSettingID.ID_CAR_SUNSHADE,
        closedState = 1,
        unavailableState = 255,
        openStates = null,
    )

    override val mirrorFold = ToggleSpec(
        module = CS,
        item = CarSettingID.ID_REAR_MIRROR_FOLD,
        onCommand = 1,
        offCommand = 0,
        readOn = setOf(1),
        readOff = setOf(0),
    )

    override val autoHold = ToggleSpec(
        module = CS,
        item = CarSettingID.ID_CAR_AUTO_HOLD,
        onCommand = 1,
        offCommand = 2,
        readOn = setOf(1, 2),
        readOff = setOf(0),
    )

    /** Status 4 is "unknown", which the stock UI shows as applied. */
    override val epb = ToggleSpec(
        module = NE,
        item = NewEnergyID.ID_IHU_EPBSWTSTS,
        onCommand = 2,
        offCommand = 1,
        readOn = setOf(1, 3, 4, 5),
        readOff = setOf(0, 2),
    )

    override val hud = HudEncoding(
        display = hudSwitch(HudIds.ITEM_DISPLAY),
        navigation = hudSwitch(HudIds.ITEM_NAVIGATION),
        interconnectItem = HudIds.ITEM_INTERCONNECT,
    )

    override val phev = PhevEncoding(
        batteryMode = BatteryModeEncoding(
            item = NewEnergyIds.ITEM_SOC_MANAGER_TYPE,
            statuses = mapOf(
                0 to BatteryMode.INITIAL,
                1 to BatteryMode.SMART,
                3 to BatteryMode.FORCED,
                255 to BatteryMode.INITIAL,
            ),
        ),
        socTarget = SocTargetEncoding.Percent(
            item = NewEnergyIds.ITEM_SOC_TARGET,
            percents = NewEnergyIds.SOC_TARGET_MIN..NewEnergyIds.SOC_TARGET_MAX,
        ),
        regeneration = RegenerationEncoding.Levels(NewEnergyIds.ITEM_ENERGY_RECYCLE_LEVEL),
        hybridMode = HybridModeEncoding(
            item = NewEnergyID.ID_HCU_POWER_MODE,
            modes = setOf(HybridMode.EV, HybridMode.HEV),
        ),
        forcedModeMemory = null,
    )

    override val motionGate = MotionGate.SpeedItem(
        module = TelemetryIds.MODULE_READONLY,
        item = TelemetryIds.ITEM_CAR_SPEED,
    )

    override fun climateSwitch(switch: ClimateSwitch): ToggleSpec {
        val (on, off) = CLIMATE_STATUSES.partition { switch.isOn(it) == true }
        return ToggleSpec(
            module = HVAC,
            item = switch.item,
            onCommand = switch.command(on = true),
            offCommand = switch.command(on = false),
            readOn = on.toSet(),
            readOff = off.toSet(),
        )
    }

    override fun readTelemetry(bus: CarBus): Telemetry {
        fun scalar(module: Int, item: Int): Int? = bus.getItemValueOrNull(module, item)
        return Telemetry(
            batterySoc = scalar(TelemetryIds.MODULE_ENERGY, TelemetryIds.ITEM_BATTERY_SOC),
            batteryHealth = scalar(TelemetryIds.MODULE_ENERGY, TelemetryIds.ITEM_BATTERY_HEALTH),
            gearCode = scalar(TelemetryIds.MODULE_READONLY, TelemetryIds.ITEM_GEAR),
            rangeKm = RangeCodec.fuelRangeKm(
                bus.getItemValues(TelemetryIds.MODULE_READONLY, TelemetryIds.ITEM_RANGE_KM)
            ),
            electricRangeKm = RangeCodec.electricRangeKm(
                bus.getItemValues(TelemetryIds.MODULE_ENERGY, TelemetryIds.ITEM_ELECTRIC_RANGE_KM)
            ),
            powerOn = scalar(TelemetryIds.MODULE_READONLY, TelemetryIds.ITEM_POWER_MODE)
                ?.let { it != 0 },
            driveMode = scalar(TelemetryIds.MODULE_ENERGY, TelemetryIds.ITEM_DRIVE_MODE),
        )
    }

    override fun allowsWrite(module: Int, item: Int, values: IntArray): Boolean = true

    override fun blocksRead(module: Int, item: Int): Boolean = false

    private fun hudSwitch(item: Int) =
        HudSwitch(item, HudIds.READ_ON, HudIds.WRITE_ON, HudIds.WRITE_OFF)
}
