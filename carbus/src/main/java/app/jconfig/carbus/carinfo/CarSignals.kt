package app.jconfig.carbus.carinfo

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * One CarInfo item and how its bytes decode. [decode] gets the whole `VALUE` array
 * ([CarBus.getItemValues]) and returns `null` for a missing, "no value" or implausible reading,
 * so a failed read never shows as a zero.
 */
class CarSignal<out T : Any>(
    val module: Int,
    val item: Int,
    private val decode: (IntArray) -> T?,
) {
    /** Reads and decodes this signal once; `null` when the bus gave nothing usable. */
    fun read(bus: CarBus): T? = bus.getItemValues(module, item).takeIf { it.isNotEmpty() }?.let(decode)
}

/**
 * Ready-made [CarSignal]s for the decoders of this package, and [observe] to poll one as a
 * [Flow]. CarInfo has no subscribe, so every signal is polled.
 *
 * The bus must have been initialised on the main thread first ([CarBus.init]); otherwise
 * `isServiceConnected()` stays false and every read is empty.
 */
object CarSignals {
    /** The speedometer reading in km/h (`READONLY_INFO / 119`), a few percent above the real speed. */
    val gaugeSpeedKmh: CarSignal<Int> =
        CarSignal(GaugeSpeedSpec.MODULE, GaugeSpeedSpec.ITEM, GaugeSpeedSpec::kmhOrNull)

    /** The gear, from `READONLY_INFO / 26`. */
    val gear: CarSignal<Gear> = CarSignal(TelemetryIds.MODULE_READONLY, TelemetryIds.ITEM_GEAR) { values ->
        Gear.fromCode(values.first()).takeUnless { it == Gear.UNKNOWN }
    }

    /** The power state: off, ACC or READY (`READONLY_INFO / 13`). */
    val powerState: CarSignal<PowerState> =
        CarSignal(PowerStateSpec.MODULE, PowerStateSpec.ITEM) { PowerStateSpec.decode(it.first()) }

    /** The drive mode code: 0 Eco, 1 Normal, 2 Sport (`NEW_ENERGY / 4`). */
    val driveMode: CarSignal<Int> =
        CarSignal(TelemetryIds.MODULE_ENERGY, TelemetryIds.ITEM_DRIVE_MODE) { values ->
            values.first().takeIf { it in DRIVE_MODES }
        }

    /** The traction battery's charge as the cluster shows it, in percent (`NEW_ENERGY / 44`). */
    val displaySocPercent: CarSignal<Double> =
        CarSignal(DisplaySocSpec.MODULE, DisplaySocSpec.ITEM, DisplaySocSpec::percentOrNull)

    /** The fuel range in km (`READONLY_INFO / 72`). */
    val fuelRangeKm: CarSignal<Int> =
        CarSignal(FuelRangeSpec.MODULE, FuelRangeSpec.ITEM, FuelRangeSpec::kmOrNull)

    /** The electric range in km (`NEW_ENERGY / 42`). */
    val evRangeKm: CarSignal<Int> =
        CarSignal(EvRangeSpec.MODULE, EvRangeSpec.ITEM, EvRangeSpec::kmOrNull)

    /** The fuel level in percent (`READONLY_INFO / 68`). */
    val fuelPercent: CarSignal<Double> =
        CarSignal(VDEventCarInfo.MODULE_READONLY_INFO, FuelLevelSpec.ITEM_PERCENT, FuelLevelSpec::percentOrNull)

    /** The power going into the traction battery, in kW, from any source (`NEW_ENERGY / 108`). */
    val regenPowerKw: CarSignal<Double> =
        CarSignal(RegenPowerSpec.MODULE, RegenPowerSpec.ITEM, RegenPowerSpec::kwOrNull)

    /** The 12 V battery's voltage (`READONLY_INFO / 110`). */
    val battery12vVolts: CarSignal<Double> =
        CarSignal(VDEventCarInfo.MODULE_READONLY_INFO, Battery12vSpec.ITEM_VOLTAGE, Battery12vSpec::toVolts)

    /** The outside temperature in whole °C (`HVAC / 19`), within [OutsideTempSpec.PLAUSIBLE_CELSIUS]. */
    val outsideCelsius: CarSignal<Int> =
        CarSignal(VDEventCarInfo.MODULE_HVAC, OutsideTempSpec.ITEM_ID) { values ->
            OutsideTempSpec.toCelsius(values.first()).takeIf { it in OutsideTempSpec.PLAUSIBLE_CELSIUS }
        }

    /** The four tyre pressures in kPa (`READONLY_INFO / 140`). */
    val tyrePressures: CarSignal<TyrePressures> =
        CarSignal(TyrePressureSpec.MODULE, TyrePressureSpec.ITEM) { values ->
            TyrePressureSpec.pressures(values).takeUnless { it.isEmpty }
        }

    /** Whether a charging cable is plugged in (`NEW_ENERGY / 26`). */
    val chargePlugConnected: CarSignal<Boolean> =
        CarSignal(ChargePlugSpec.MODULE, ChargePlugSpec.ITEM) { ChargePlugSpec.connectedOrNull(it.first()) }

    /**
     * The energy-flow mode, 0 to 20 (`NEW_ENERGY / 8`); read it with [driveForm] through
     * [EnergyFlowSpec].
     */
    val energyFlowMode: CarSignal<Int> =
        CarSignal(EnergyFlowModeSpec.MODULE, EnergyFlowModeSpec.ITEM) { EnergyFlowModeSpec.modeOrNull(it.first()) }

    /** Two-wheel or four-wheel drive (`CAR_SETTING / 177`); `null` on a car with no energy flow. */
    val driveForm: CarSignal<DriveForm> =
        CarSignal(DriveFormSpec.MODULE, DriveFormSpec.ITEM) { DriveFormSpec.decode(it.first()) }

    /**
     * Polls [signal] every [periodMs] while the flow is collected: a cold flow that reads on
     * [dispatcher] and emits only changes, `null` included.
     */
    fun <T : Any> observe(
        bus: CarBus,
        signal: CarSignal<T>,
        periodMs: Long,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): Flow<T?> = flow {
        while (true) {
            emit(signal.read(bus))
            delay(periodMs)
        }
    }.distinctUntilChanged().flowOn(dispatcher)

    private val DRIVE_MODES = 0..2
}
