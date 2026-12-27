package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.BatteryMode
import app.jconfig.carbus.carinfo.CarBus
import app.jconfig.carbus.carinfo.ClimateSwitch
import app.jconfig.carbus.carinfo.HudIds
import app.jconfig.carbus.carinfo.RegenLevel
import app.jconfig.carbus.carinfo.Telemetry
import app.jconfig.carbus.carinfo.TelemetryIds
import app.jconfig.carbus.carinfo.VDEventCarInfo

/**
 * The T1J platform (Jetour S06, T1H and T1N). **Static**: every number comes from the firmware's
 * own apps. [sunroof] and [autoHold] are the T1EJ's, checked against those apps. So is [epb],
 * which none of them writes: only its name is the same in both id tables.
 */
@Suppress("MagicNumber")
internal class T1jProfile(build: CarBuild) : CarProfile {
    override val platform = CarPlatform.T1J

    override val signals = T1jSignals(build)

    override val cabinTemp = CabinTempCodec(
        readItem = T1jIds.Hvac.DRIVER_TEMPERATURE,
        writeItem = T1jIds.Hvac.DRIVER_TEMPERATURE,
        passengerReadItem = T1jIds.Hvac.PASSENGER_TEMPERATURE,
        passengerWriteItem = T1jIds.Hvac.PASSENGER_TEMPERATURE,
        rawOffset = 0,
        stepsPerDegree = 2,
        minCelsius = 16,
        maxCelsius = 30,
        lowCelsius = 16,
        highCelsius = 30,
    )

    override val fan = FanEncoding(
        readItem = T1jIds.Hvac.FAN,
        writeItem = T1jIds.Hvac.FAN,
        minLevel = 0,
        maxLevel = 7,
    )

    override val rearDefrost = invertedSwitch(T1jIds.Hvac.REAR_DEFROST)

    override val steeringWheelHeat = ToggleSpec(
        module = CS,
        item = T1jIds.CarSetting.STEERING_WHEEL_HEAT,
        onCommand = 1,
        offCommand = 2,
        readOn = setOf(1),
        readOff = setOf(0, 2),
    )

    override val seatClimate = SeatClimateEncoding.Combined(
        leftItem = T1jIds.CarSetting.FRONT_LEFT_SEAT,
        rightItem = T1jIds.CarSetting.FRONT_RIGHT_SEAT,
        rearLeftItem = T1jIds.CarSetting.REAR_LEFT_SEAT,
        rearRightItem = T1jIds.CarSetting.REAR_RIGHT_SEAT,
    )

    override val seatMemory = SeatMemoryEncoding.SingleSlot(
        item = T1jIds.CarSetting.DRIVER_SEAT_MEMORY,
        passengerItem = T1jIds.CarSetting.PASSENGER_SEAT_MEMORY,
        maxSlot = 10,
        enabledItem = T1jIds.CarSetting.SEAT_ADJUST_ENABLED,
    )

    override val sunroof = T1ejProfile.sunroof.copy(tiltValue = 12)

    override val sunshade = SunshadeEncoding(
        item = 124,
        openValue = 11,
        closeValue = 1,
        positionItem = null,
        positionOpen = null,
        positionClose = null,
        stateItem = 10,
        closedState = 1,
        unavailableState = 255,
        openStates = setOf(6, 11),
    )

    override val mirrorFold = ToggleSpec(
        module = CS,
        item = T1jIds.CarSetting.MIRROR_FOLD,
        onCommand = 1,
        offCommand = 2,
        readOn = setOf(1),
        readOff = setOf(2),
    )

    override val autoHold = T1ejProfile.autoHold

    override val epb = T1ejProfile.epb

    override val hud = HudEncoding(
        display = HudSwitch(HudIds.ITEM_DISPLAY, readOn = 1, writeOn = 1, writeOff = 2),
        navigation = HudSwitch(HudIds.ITEM_NAVIGATION, readOn = 2, writeOn = 2, writeOff = 1),
        interconnectItem = HudIds.ITEM_INTERCONNECT,
    )

    override val phev = PhevEncoding(
        batteryMode = BatteryModeEncoding(
            item = T1jIds.NewEnergy.BATTERY_MODE,
            statuses = mapOf(
                0 to BatteryMode.INITIAL,
                1 to BatteryMode.SMART,
                3 to BatteryMode.FORCED,
            ),
        ),
        socTarget = SocTargetEncoding.Steps(T1jIds.NewEnergy.SOC_TARGET, 20..70 step 10),
        regeneration = RegenerationEncoding.Steps(
            item = T1jIds.NewEnergy.REGENERATION,
            stronger = 1,
            weaker = 2,
            statuses = mapOf(0 to RegenLevel.HIGH, 1 to RegenLevel.MEDIUM, 2 to RegenLevel.LOW),
        ),
        hybridMode = HybridModeEncoding(
            item = T1jIds.NewEnergy.HYBRID_MODE,
            modes = setOf(HybridMode.EV, HybridMode.HEV, HybridMode.EV_MAX),
        ),
        forcedModeMemory = ToggleSpec(
            module = NE,
            item = T1jIds.NewEnergy.FORCED_MODE_MEMORY,
            onCommand = 1,
            offCommand = 2,
            readOn = setOf(1),
            readOff = setOf(0, 2),
        ),
    )

    override val motionGate = MotionGate.GearItem(
        module = RO,
        item = TelemetryIds.ITEM_GEAR,
        stationaryCodes = setOf(1, 3),
    )

    override fun climateSwitch(switch: ClimateSwitch): ToggleSpec = when (switch) {
        ClimateSwitch.POWER -> ToggleSpec(
            module = HVAC,
            item = T1jIds.Hvac.POWER,
            onCommand = 1,
            offCommand = 2,
            readOn = setOf(0),
            readOff = setOf(1, 2),
        )
        ClimateSwitch.RECIRCULATION -> ToggleSpec(
            module = HVAC,
            item = T1jIds.Hvac.RECIRCULATION,
            onCommand = 1,
            offCommand = 2,
            readOn = setOf(1),
            readOff = setOf(0, 2),
        )
        ClimateSwitch.AC -> invertedSwitch(T1jIds.Hvac.AC)
        ClimateSwitch.AUTO -> invertedSwitch(T1jIds.Hvac.AUTO)
        ClimateSwitch.SYNC -> invertedSwitch(T1jIds.Hvac.SYNC)
    }

    override fun readTelemetry(bus: CarBus): Telemetry = Telemetry(
        batterySoc = signals.displaySocPercent.read(bus)?.toInt(),
        batteryHealth = bus.getItemValueOrNull(NE, TelemetryIds.ITEM_BATTERY_HEALTH),
        gearCode = bus.getItemValueOrNull(RO, TelemetryIds.ITEM_GEAR),
        rangeKm = signals.fuelRangeKm.read(bus),
        electricRangeKm = signals.evRangeKm.read(bus),
        powerOn = T1jSpecs.Power.isOn(
            bus.getItemValueOrNull(RO, T1jIds.ReadOnly.SYSTEM_POWER_MODE)
        ),
        driveMode = bus.getItemValueOrNull(NE, TelemetryIds.ITEM_DRIVE_MODE),
    )

    override fun allowsWrite(module: Int, item: Int, values: IntArray): Boolean =
        T1jWrites.allows(module, item, values)

    override fun blocksRead(module: Int, item: Int): Boolean =
        module == CS && item == T1jIds.CarSetting.SEAT_BACK_MOTOR

    /** A climate button written 2 for on and 1 for off, the other way round from the T1EJ. */
    private fun invertedSwitch(item: Int) = ToggleSpec(
        module = HVAC,
        item = item,
        onCommand = 2,
        offCommand = 1,
        readOn = setOf(1),
        readOff = setOf(0, 2),
    )

    private companion object {
        const val RO = VDEventCarInfo.MODULE_READONLY_INFO
        const val NE = VDEventCarInfo.MODULE_NEW_ENERGY
        const val CS = VDEventCarInfo.MODULE_CAR_SETTING
        const val HVAC = VDEventCarInfo.MODULE_HVAC
    }
}
