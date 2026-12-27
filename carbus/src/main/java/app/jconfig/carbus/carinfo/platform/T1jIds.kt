package app.jconfig.carbus.carinfo.platform

/**
 * Item ids of the T1J tables, grouped by module. Only the ones whose number or encoding differs
 * from the T1EJ's are here, plus the ones the T1EJ has no equivalent for.
 *
 * **Static**: they come from the firmware's own apps and have not been read on a car. A wrong id
 * reads 0, so confirm one against the car's own screen before trusting it.
 */
object T1jIds {
    /** Items of `MODULE_READONLY_INFO` (327684). */
    object ReadOnly {
        const val SYSTEM_POWER_MODE = 14
        const val FUEL_LEVEL = 68
        const val ODOMETER = 71
        const val TYRE_TEMPERATURE = 117
        const val TYRE_PRESSURE = 118
        const val HYBRID_READY = 133
        const val SLOW_CHARGE_STATE = 146
        const val FAST_CHARGE_STATE = 147
        const val DC_GUN = 148
        const val CHARGE_VOLTAGE = 149
        const val CHARGE_CURRENT = 150
        const val EV_RANGE = 152
        const val FUEL_RANGE = 153
        const val POWERTRAIN_READY = 154
        const val CHARGE_TIME_LEFT = 155
        const val TRIP_DISTANCE = 158
        const val AVERAGE_ENERGY = 160
        const val AVERAGE_FUEL = 161
        const val AVERAGE_COMBINED = 166
        const val PHEV_READY = 174
    }

    /** Items of `MODULE_NEW_ENERGY` (327682). */
    object NewEnergy {
        const val SOC_TARGET = 0
        const val SOC = 10
        const val BATTERY_MODE = 11
        const val FORCED_MODE_MEMORY = 38
        const val HYBRID_MODE = 70
        const val REGENERATION = 71
        const val RANGE_TYPE = 81
    }

    /** Items of `MODULE_CAR_SETTING` (327681). */
    object CarSetting {
        const val SEAT_ADJUST_ENABLED = 52
        const val MIRROR_FOLD = 62
        const val STEERING_WHEEL_HEAT = 160
        const val FRONT_LEFT_SEAT = 200
        const val DRIVER_SEAT_MEMORY = 201

        /** The driver's seat-back motor: never read or write it. */
        const val SEAT_BACK_MOTOR = 203
        const val FRONT_RIGHT_SEAT = 211
        const val PASSENGER_SEAT_MEMORY = 218
        const val REAR_LEFT_SEAT = 237
        const val REAR_RIGHT_SEAT = 238
    }

    /** Items of `MODULE_HVAC` (327690). */
    object Hvac {
        const val AC = 1
        const val AUTO = 4

        /** 0 to 3 are the air directions; 4 is the front defrost. */
        const val BLOW_MODE = 6
        const val RECIRCULATION = 8
        const val DRIVER_TEMPERATURE = 10
        const val FAN = 12
        const val PASSENGER_TEMPERATURE = 13
        const val POWER = 18
        const val OUTSIDE_TEMPERATURE = 19
        const val REAR_DEFROST = 80
        const val SYNC = 91
    }

    /** Items of `MODULE_CAR_COMPUTER` (327701): the trip computer's charts ([T1jSpecs.Chart]). */
    object CarComputer {
        const val ENERGY_FLOW_CHART = 2
        const val ENERGY_CHART = 3
        const val FUEL_CHART = 4
    }
}
