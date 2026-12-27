package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.CarBus
import app.jconfig.carbus.carinfo.CarSignal
import app.jconfig.carbus.carinfo.CarSignalSet
import app.jconfig.carbus.carinfo.CarSignals
import app.jconfig.carbus.carinfo.DriveForm
import app.jconfig.carbus.carinfo.Gear
import app.jconfig.carbus.carinfo.PowerState
import app.jconfig.carbus.carinfo.TyrePressures
import app.jconfig.carbus.carinfo.VDEventCarInfo

private const val RO = VDEventCarInfo.MODULE_READONLY_INFO
private const val NE = VDEventCarInfo.MODULE_NEW_ENERGY

/**
 * The T1J (Jetour) signals, decoded by [T1jSpecs]: the common set, plus the ones only this
 * platform has. **Static**: none has been read on a car.
 *
 * It has no speed: `READONLY_INFO / 119`, the T1EJ's speedometer, is the differential lock here.
 * The `navi` VDBus event 589828 carries the speed on both platforms.
 *
 * @param build the head unit's build, which decides the factor of [evRangeKm].
 */
class T1jSignals(build: CarBuild) : CarSignalSet {
    override val gaugeSpeedKmh: CarSignal<Int>? = null

    override val gear: CarSignal<Gear> = CarSignals.gear

    /** `READONLY_INFO / 14`, and `/ 154`, `/ 133` and `/ 174` for READY while the car is on. */
    override val powerState: CarSignal<PowerState> =
        CarSignal({ bus: CarBus, values: IntArray ->
            T1jSpecs.Power.state(values.first()) { bus.getItemValueOrNull(RO, it) }
        }, RO, T1jIds.ReadOnly.SYSTEM_POWER_MODE)

    override val driveMode: CarSignal<Int> = CarSignals.driveMode

    /** `NEW_ENERGY / 10`, a whole percent. */
    override val displaySocPercent: CarSignal<Double> = CarSignal(NE, T1jIds.NewEnergy.SOC) {
        T1jSpecs.Soc.percentOrNull(it)?.toDouble()
    }

    /** `READONLY_INFO / 153`. */
    override val fuelRangeKm: CarSignal<Int> =
        CarSignal(RO, T1jIds.ReadOnly.FUEL_RANGE, T1jSpecs.FuelRange::kmOrNull)

    /** `READONLY_INFO / 152` times the factor the build and `NEW_ENERGY / 81` give. */
    override val evRangeKm: CarSignal<Int> =
        CarSignal({ bus: CarBus, values: IntArray ->
            val rangeType = bus.getItemValueOrNull(NE, T1jIds.NewEnergy.RANGE_TYPE)
            T1jSpecs.EvRange.kmOrNull(values, T1jSpecs.EvRange.factor(build, rangeType))
        }, RO, T1jIds.ReadOnly.EV_RANGE)

    /** `READONLY_INFO / 68`, with an assumed scale ([T1jSpecs.FuelLevel]). */
    override val fuelPercent: CarSignal<Double> =
        CarSignal(RO, T1jIds.ReadOnly.FUEL_LEVEL, T1jSpecs.FuelLevel::percentOrNull)

    override val regenPowerKw: CarSignal<Double>? = null

    override val battery12vVolts: CarSignal<Double>? = null

    /** `HVAC / 19`, with an offset of its own. */
    override val outsideCelsius: CarSignal<Int> =
        CarSignal(VDEventCarInfo.MODULE_HVAC, T1jIds.Hvac.OUTSIDE_TEMPERATURE) {
            T1jSpecs.OutsideTemp.celsiusOrNull(it.first())
        }

    /** `READONLY_INFO / 118`. */
    override val tyrePressures: CarSignal<TyrePressures> =
        CarSignal(RO, T1jIds.ReadOnly.TYRE_PRESSURE) { values ->
            T1jSpecs.Tyres.pressures(values).takeUnless { it.isEmpty }
        }

    override val chargePlugConnected: CarSignal<Boolean> = CarSignals.chargePlugConnected

    override val energyFlowMode: CarSignal<Int> = CarSignals.energyFlowMode

    override val driveForm: CarSignal<DriveForm>? = null

    /** The odometer in km (`READONLY_INFO / 71`). */
    val odometerKm: CarSignal<Long> =
        CarSignal(RO, T1jIds.ReadOnly.ODOMETER, T1jSpecs.Odometer::kmOrNull)

    /** The tyre temperatures in °C (`READONLY_INFO / 117`), in the order of [TyrePressures]. */
    val tyreTemperaturesCelsius: CarSignal<List<Int>> =
        CarSignal(RO, T1jIds.ReadOnly.TYRE_TEMPERATURE, T1jSpecs.Tyres::temperaturesCelsiusOrNull)

    /** Km since the trip computer was cleared, up to 10 000 (`READONLY_INFO / 158`). */
    val tripDistanceKm: CarSignal<Double> =
        CarSignal(RO, T1jIds.ReadOnly.TRIP_DISTANCE, T1jSpecs.Trip::distanceKmOrNull)

    /** The average electric consumption in kWh/100 km (`READONLY_INFO / 160`). */
    val averageEnergyKwhPer100Km: CarSignal<Double> =
        CarSignal(RO, T1jIds.ReadOnly.AVERAGE_ENERGY, T1jSpecs.Trip::energyKwhPer100KmOrNull)

    /** The average fuel consumption in L/100 km (`READONLY_INFO / 161`). */
    val averageFuelLitresPer100Km: CarSignal<Double> =
        CarSignal(RO, T1jIds.ReadOnly.AVERAGE_FUEL, T1jSpecs.Trip::fuelLitresPer100KmOrNull)

    /** The combined average the car headlines (`READONLY_INFO / 166`). */
    val averageCombinedPer100Km: CarSignal<Double> =
        CarSignal(RO, T1jIds.ReadOnly.AVERAGE_COMBINED, T1jSpecs.Trip::combinedPer100KmOrNull)

    /** The AC charging state (`READONLY_INFO / 146`). */
    val chargeState: CarSignal<T1jSpecs.Charge.State> =
        CarSignal(RO, T1jIds.ReadOnly.SLOW_CHARGE_STATE) {
            T1jSpecs.Charge.stateOrNull(it.first())
        }

    /** The charging voltage (`READONLY_INFO / 149`). */
    val chargeVolts: CarSignal<Double> =
        CarSignal(RO, T1jIds.ReadOnly.CHARGE_VOLTAGE, T1jSpecs.Charge::voltsOrNull)

    /** The charging current in A (`READONLY_INFO / 150`). */
    val chargeAmps: CarSignal<Double> =
        CarSignal(RO, T1jIds.ReadOnly.CHARGE_CURRENT, T1jSpecs.Charge::ampsOrNull)
}
