package app.jconfig.carbus.mock

import app.jconfig.carbus.carinfo.TelemetryIds
import app.jconfig.carbus.carinfo.VDEventCarInfo
import app.jconfig.carbus.carinfo.platform.T1jIds

/**
 * The Jetour half of [MockCarBus]: a parked T1J plug-in hybrid with every item of the T1J tables,
 * in the encodings the firmware uses. Nothing here is a reading from a car.
 *
 * The last write to an item wins, scalar or array, and a scalar read of an array is its first
 * byte, as on the car.
 */
@Suppress("MagicNumber")
internal class MockT1jState {
    private val items = HashMap<Pair<Int, Int>, IntArray>().apply {
        putAll(DRIVING)
        putAll(ENERGY)
        putAll(CLIMATE)
        putAll(BODY)
    }

    fun read(module: Int, id: Int): IntArray = items[module to id]?.copyOf() ?: IntArray(0)

    /** Stores what the car would report after the command [value]. */
    fun send(module: Int, id: Int, value: Int) {
        val item = module to id
        val previous = items[item]?.firstOrNull() ?: 0
        val status = when (item) {
            REGENERATION -> regenerationAfter(value, previous)
            WINDOW_LOCK -> if (value == 1) 1 - previous else previous
            else -> COMMAND_STATUS[item]?.get(value) ?: value
        }
        items[item] = intArrayOf(status)
        STATE_ECHO[item]?.let { items[it] = intArrayOf(value) }
    }

    /** Stores [values] as they are. */
    fun send(module: Int, id: Int, values: IntArray) {
        items[module to id] = values.copyOf()
    }

    /** 1 is a level more and 2 a level less; it reads 0 for the highest and 2 for the lowest. */
    private fun regenerationAfter(command: Int, level: Int): Int = when (command) {
        1 -> level - 1
        2 -> level + 1
        else -> level
    }.coerceIn(0, 2)

    private companion object {
        const val RO = VDEventCarInfo.MODULE_READONLY_INFO
        const val NE = VDEventCarInfo.MODULE_NEW_ENERGY
        const val CS = VDEventCarInfo.MODULE_CAR_SETTING
        const val HVAC = VDEventCarInfo.MODULE_HVAC
        const val HUD = VDEventCarInfo.MODULE_HUD
        const val VR = VDEventCarInfo.MODULE_VR

        val REGENERATION = NE to T1jIds.NewEnergy.REGENERATION
        val WINDOW_LOCK = CS to 168
        val EPB = NE to 85

        val DRIVING = mapOf(
            (RO to T1jIds.ReadOnly.SYSTEM_POWER_MODE) to intArrayOf(3),
            (RO to T1jIds.ReadOnly.POWERTRAIN_READY) to intArrayOf(1),
            (RO to T1jIds.ReadOnly.HYBRID_READY) to intArrayOf(1),
            (RO to T1jIds.ReadOnly.PHEV_READY) to intArrayOf(1),
            (RO to TelemetryIds.ITEM_GEAR) to intArrayOf(1),
            (RO to TelemetryIds.ITEM_ENGINE_STATE) to intArrayOf(0),
            (RO to 62) to intArrayOf(0, 0),
            (RO to 80) to intArrayOf(0),
            (RO to T1jIds.ReadOnly.ODOMETER) to intArrayOf(0, 0, 88, 44),
            (RO to 93) to intArrayOf(15, 80),
            (RO to 94) to intArrayOf(0, 234),
            (RO to T1jIds.ReadOnly.TYRE_PRESSURE) to intArrayOf(84, 85, 83, 84),
            (RO to T1jIds.ReadOnly.TYRE_TEMPERATURE) to intArrayOf(85, 86, 85, 85),
            (RO to T1jIds.ReadOnly.TRIP_DISTANCE) to intArrayOf(0, 0, 3, 232),
            (RO to T1jIds.ReadOnly.AVERAGE_ENERGY) to intArrayOf(4, 126),
            (RO to T1jIds.ReadOnly.AVERAGE_FUEL) to intArrayOf(0, 65),
            (RO to T1jIds.ReadOnly.AVERAGE_COMBINED) to intArrayOf(1, 74),
            (NE to TelemetryIds.ITEM_DRIVE_MODE) to intArrayOf(1),
        )

        val ENERGY = mapOf(
            (NE to T1jIds.NewEnergy.SOC) to intArrayOf(34, 24),
            (NE to TelemetryIds.ITEM_BATTERY_HEALTH) to intArrayOf(100),
            (NE to 8) to intArrayOf(1),
            (NE to 26) to intArrayOf(0),
            (NE to T1jIds.NewEnergy.RANGE_TYPE) to intArrayOf(1),
            (NE to T1jIds.NewEnergy.BATTERY_MODE) to intArrayOf(1),
            (NE to T1jIds.NewEnergy.SOC_TARGET) to intArrayOf(3),
            (NE to T1jIds.NewEnergy.HYBRID_MODE) to intArrayOf(1),
            (NE to T1jIds.NewEnergy.FORCED_MODE_MEMORY) to intArrayOf(2),
            REGENERATION to intArrayOf(1),
            (RO to T1jIds.ReadOnly.EV_RANGE) to intArrayOf(0, 55),
            (RO to T1jIds.ReadOnly.FUEL_RANGE) to intArrayOf(2, 100),
            (RO to T1jIds.ReadOnly.FUEL_LEVEL) to intArrayOf(2, 138),
            (RO to T1jIds.ReadOnly.SLOW_CHARGE_STATE) to intArrayOf(0),
            (RO to T1jIds.ReadOnly.FAST_CHARGE_STATE) to intArrayOf(0),
            (RO to T1jIds.ReadOnly.DC_GUN) to intArrayOf(0),
            (RO to T1jIds.ReadOnly.CHARGE_VOLTAGE) to intArrayOf(0, 0),
            (RO to T1jIds.ReadOnly.CHARGE_CURRENT) to intArrayOf(125, 0),
            (RO to T1jIds.ReadOnly.CHARGE_TIME_LEFT) to intArrayOf(0, 0),
        )

        val CLIMATE = mapOf(
            (HVAC to T1jIds.Hvac.DRIVER_TEMPERATURE) to intArrayOf(44),
            (HVAC to T1jIds.Hvac.PASSENGER_TEMPERATURE) to intArrayOf(44),
            (HVAC to T1jIds.Hvac.OUTSIDE_TEMPERATURE) to intArrayOf(122),
            (HVAC to T1jIds.Hvac.FAN) to intArrayOf(3),
            (HVAC to T1jIds.Hvac.POWER) to intArrayOf(1),
            (HVAC to T1jIds.Hvac.AC) to intArrayOf(0),
            (HVAC to T1jIds.Hvac.AUTO) to intArrayOf(0),
            (HVAC to T1jIds.Hvac.SYNC) to intArrayOf(0),
            (HVAC to T1jIds.Hvac.BLOW_MODE) to intArrayOf(0),
            (HVAC to T1jIds.Hvac.RECIRCULATION) to intArrayOf(0),
            (HVAC to T1jIds.Hvac.REAR_DEFROST) to intArrayOf(0),
            (CS to T1jIds.CarSetting.FRONT_LEFT_SEAT) to intArrayOf(1),
            (CS to T1jIds.CarSetting.FRONT_RIGHT_SEAT) to intArrayOf(1),
            (CS to T1jIds.CarSetting.REAR_LEFT_SEAT) to intArrayOf(1),
            (CS to T1jIds.CarSetting.REAR_RIGHT_SEAT) to intArrayOf(1),
            (CS to T1jIds.CarSetting.STEERING_WHEEL_HEAT) to intArrayOf(0),
        )

        val BODY = mapOf(
            (CS to 6) to intArrayOf(1),
            (CS to 10) to intArrayOf(1),
            (CS to 57) to intArrayOf(1),
            (CS to 153) to intArrayOf(0),
            (CS to T1jIds.CarSetting.MIRROR_FOLD) to intArrayOf(2),
            (CS to T1jIds.CarSetting.SEAT_ADJUST_ENABLED) to intArrayOf(1),
            WINDOW_LOCK to intArrayOf(0),
            EPB to intArrayOf(0),
            (HUD to 0) to intArrayOf(2),
            (HUD to 11) to intArrayOf(1),
        )

        /** What an item reads after a command, where the two codes differ. */
        val COMMAND_STATUS = mapOf(
            (HVAC to T1jIds.Hvac.POWER) to mapOf(1 to 0, 2 to 1),
            (HVAC to T1jIds.Hvac.AC) to mapOf(2 to 1, 1 to 0),
            (HVAC to T1jIds.Hvac.AUTO) to mapOf(2 to 1, 1 to 0),
            (HVAC to T1jIds.Hvac.SYNC) to mapOf(2 to 1, 1 to 0),
            (HVAC to T1jIds.Hvac.REAR_DEFROST) to mapOf(2 to 1, 1 to 0),
            (CS to 153) to mapOf(1 to 1, 2 to 0),
            EPB to mapOf(1 to 0, 2 to 1),
            (NE to T1jIds.NewEnergy.BATTERY_MODE) to mapOf(1 to 0, 2 to 1, 4 to 3),
            (NE to T1jIds.NewEnergy.SOC_TARGET) to (1..6).associateWith { it - 1 },
        )

        /** The roof commands show on a state item of their own, in the same codes. */
        val STATE_ECHO = mapOf(
            (VR to 123) to (CS to 6),
            (VR to 124) to (CS to 10),
        )
    }
}
