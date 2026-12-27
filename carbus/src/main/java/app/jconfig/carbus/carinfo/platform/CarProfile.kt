package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.CarBus
import app.jconfig.carbus.carinfo.CarSignalSet
import app.jconfig.carbus.carinfo.ClimateSwitch
import app.jconfig.carbus.carinfo.Telemetry

/**
 * Everything a [CarPlatform] decides about CarInfo: which item carries a signal, how a value is
 * encoded and which commands the car takes. An app that reads and writes through the profile of
 * the car it runs on ([current]) works on both platforms without asking which one it is.
 *
 * The T1EJ profile is the ids and encodings of the `carinfo` package. The T1J's come from the
 * Jetour firmware and have not been checked on a car.
 *
 * A profile describes commands and adds no gate to them. Check the gear, the speed or
 * [motionGate] before one that moves something, and wrap the bus in [GuardedCarBus] to keep the
 * other platform's commands from leaving the app.
 */
interface CarProfile {
    val platform: CarPlatform

    /** The signals to read, some of them `null` on the T1J. */
    val signals: CarSignalSet

    val cabinTemp: CabinTempCodec
    val fan: FanEncoding
    val rearDefrost: ToggleSpec
    val steeringWheelHeat: ToggleSpec
    val seatClimate: SeatClimateEncoding
    val seatMemory: SeatMemoryEncoding
    val sunroof: SunroofEncoding
    val sunshade: SunshadeEncoding

    /**
     * On is folded. The T1EJ's fold command also unfolds mirrors that are already folded:
     * [ToggleSpec.send] checks the state first.
     */
    val mirrorFold: ToggleSpec

    val autoHold: ToggleSpec

    /**
     * The electric parking brake; on is applied. The stock UI wants the car standing still
     * ([motionGate]), and the brake pedal pressed to release it.
     */
    val epb: ToggleSpec

    val hud: HudEncoding
    val phev: PhevEncoding

    /** How to tell that the car stands still. */
    val motionGate: MotionGate

    /** The climate panel's [switch]. */
    fun climateSwitch(switch: ClimateSwitch): ToggleSpec

    /** One telemetry snapshot read from [bus], as `TelemetryController.read` returns it. */
    fun readTelemetry(bus: CarBus): Telemetry

    /**
     * Whether a write of [values] to [module] / [item] is known to be valid on this platform.
     * Always `true` on the T1EJ, which has no such list.
     */
    fun allowsWrite(module: Int, item: Int, values: IntArray): Boolean

    /** Whether [module] / [item] must not even be read on this platform. */
    fun blocksRead(module: Int, item: Int): Boolean

    companion object {
        private val running: CarProfile by lazy { of(CarBuild.current()) }

        /** The profile of the head unit the app runs on, from its build's name. */
        fun current(): CarProfile = running

        /** The profile of the platform [build] names. */
        fun of(build: CarBuild): CarProfile = of(build.platform, build)

        /**
         * The profile of [platform], for an app that lets the driver choose it. [build] is still
         * the head unit's own: the T1J's electric range depends on the model it names.
         */
        fun of(platform: CarPlatform, build: CarBuild = CarBuild.UNKNOWN): CarProfile =
            when (platform) {
                CarPlatform.T1EJ -> T1ejProfile
                CarPlatform.T1J -> T1jProfile(build)
            }
    }
}
