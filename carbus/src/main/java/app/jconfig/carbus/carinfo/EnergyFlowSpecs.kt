package app.jconfig.carbus.carinfo

/** Two-wheel or four-wheel drive, decoded by [DriveFormSpec]. */
enum class DriveForm {
    TWO_WHEEL,
    FOUR_WHEEL,
}

/**
 * The drive form on `CAR_SETTING / 177`, a scalar: {0, 1, 5, 7} are 2WD and {2, 3, 4, 6} are
 * 4WD. Any other value has no energy flow and decodes to `null`. The energy-flow modes
 * ([EnergyFlowModeSpec]) are numbered differently on each form.
 */
object DriveFormSpec {
    const val MODULE = EnergyFlowIds.MODULE_CAR_SETTING
    const val ITEM = EnergyFlowIds.ITEM_CAR_SETTING_DRIVE_FORM

    fun decode(raw: Int?): DriveForm? = when (raw) {
        in EnergyFlowIds.DRIVE_FORM_2WD -> DriveForm.TWO_WHEEL
        in EnergyFlowIds.DRIVE_FORM_4WD -> DriveForm.FOUR_WHEEL
        else -> null
    }
}

/**
 * The energy-flow mode on `NEW_ENERGY / 8`, a scalar from 0 to 20; read it with
 * [EnergyFlowSpec] and the car's [DriveForm].
 *
 * Read on a 2WD Jaecoo 7 SHS in READY (2026-12-01 and 2026-12-05 drives): 1 standing (also on
 * the plug), 2 electric, 13 regeneration, and the engine on in 4, 5, 8, 11 and 12 (12 also while
 * moving). 10, 15 and 16 were never seen. No 4WD car has been read.
 */
object EnergyFlowModeSpec {
    const val MODULE = EnergyFlowIds.MODULE_ENERGY
    const val ITEM = EnergyFlowIds.ITEM_ENERGY_FLOW_MODE
    private val PLAUSIBLE = 0..20

    /** The mode, or `null` for a missing or out-of-range reading. */
    fun modeOrNull(raw: Int?): Int? = raw?.takeIf { it in PLAUSIBLE }
}

/**
 * The picture the native energy-flow animation shows, named after its animation. The same scene
 * has a different mode number on 2WD and 4WD ([EnergyFlowSpec.scene]).
 */
enum class EnergyFlowScene {
    /** Nothing flows: every mode the animation has no picture for. */
    FLOW_OFF,

    /** Mode 1: nothing flows either. On the J7 the car stands in READY, or charges on the plug. */
    IDLE,

    /** The battery drives the wheels. */
    ELECTRIC,

    /** The engine turns the generator and the battery adds power to the motor. */
    EXTEND_RANGE_DISCHARGE,

    /** The engine turns the generator, which drives the motor and charges the battery. */
    EXTEND_RANGE_CHARGE,

    /** The engine drives the wheels and the battery helps through the motor. */
    PARALLEL,

    /** The engine alone drives the wheels. */
    ENGINE_POWER,

    /** The engine drives the wheels and charges the battery. */
    RUNNING_GENERATE,

    /** The engine charges the battery; on the J7 also while moving. */
    PARKING_GENERATE,

    /** Braking: the wheels turn the motor, which charges the battery. */
    REGENERATE_BRAKE,

    /** Charging from outside. */
    CHARGE,

    /** Slowing down: the wheels charge the battery. */
    DECELERATING_CHARGE,

    /** 4WD only: the rear motor alone drives the car from the battery. */
    REAR_GEAR_ENERGY,

    /** 4WD only: the engine charges the battery while the rear motor drives. */
    REAR_GEAR_CHARGING,

    /** 4WD only: the rear motor driving, as the animation names it. */
    REAR_GEAR_RELEASE,

    /** 4WD only: the rear motor charges the battery. */
    REAR_GEAR_BACK,
}

/** Whether the battery takes or gives energy in a mode. */
enum class BatteryFlow {
    NONE,
    CHARGE,
    DISCHARGE,
}

/** What a mode says about the engine: running, regenerating, or neither. */
enum class EnergyFlowClass {
    ENGINE,
    REGEN,
    OFF,
}

/**
 * The energy-flow mode ([EnergyFlowModeSpec]) read with the car's [DriveForm]: the scene the
 * native animation shows, the battery's direction and the engine's class.
 *
 * The tables follow the native animation for both forms. The 2WD one is the J7 SHS's (see
 * [EnergyFlowModeSpec]); the 4WD one comes from the animation's names only. An unknown mode is
 * [EnergyFlowScene.FLOW_OFF], [BatteryFlow.NONE] and [EnergyFlowClass.OFF].
 */
@Suppress("MagicNumber")
object EnergyFlowSpec {
    private val TWO_WHEEL_SCENES: Map<Int, EnergyFlowScene> = mapOf(
        1 to EnergyFlowScene.IDLE,
        2 to EnergyFlowScene.ELECTRIC,
        4 to EnergyFlowScene.EXTEND_RANGE_DISCHARGE,
        5 to EnergyFlowScene.EXTEND_RANGE_CHARGE,
        8 to EnergyFlowScene.PARALLEL,
        10 to EnergyFlowScene.ENGINE_POWER,
        11 to EnergyFlowScene.RUNNING_GENERATE,
        12 to EnergyFlowScene.PARKING_GENERATE,
        13 to EnergyFlowScene.REGENERATE_BRAKE,
        15 to EnergyFlowScene.CHARGE,
        16 to EnergyFlowScene.DECELERATING_CHARGE,
    )

    private val FOUR_WHEEL_SCENES: Map<Int, EnergyFlowScene> = mapOf(
        1 to EnergyFlowScene.IDLE,
        3 to EnergyFlowScene.ELECTRIC,
        6 to EnergyFlowScene.EXTEND_RANGE_DISCHARGE,
        7 to EnergyFlowScene.EXTEND_RANGE_CHARGE,
        9 to EnergyFlowScene.PARALLEL,
        10 to EnergyFlowScene.ENGINE_POWER,
        11 to EnergyFlowScene.RUNNING_GENERATE,
        12 to EnergyFlowScene.PARKING_GENERATE,
        14 to EnergyFlowScene.REGENERATE_BRAKE,
        15 to EnergyFlowScene.CHARGE,
        16 to EnergyFlowScene.DECELERATING_CHARGE,
        17 to EnergyFlowScene.REAR_GEAR_ENERGY,
        18 to EnergyFlowScene.REAR_GEAR_CHARGING,
        19 to EnergyFlowScene.REAR_GEAR_RELEASE,
        20 to EnergyFlowScene.REAR_GEAR_BACK,
    )

    private val TWO_WHEEL_CHARGE = setOf(5, 11, 12, 13, 15, 16)
    private val TWO_WHEEL_DISCHARGE = setOf(2, 4, 8)
    private val FOUR_WHEEL_CHARGE = setOf(7, 11, 12, 14, 15, 16, 18, 20)
    private val FOUR_WHEEL_DISCHARGE = setOf(3, 6, 9, 10, 17, 19)

    private val TWO_WHEEL_ENGINE = setOf(4, 5, 8, 10, 11, 12)
    private val TWO_WHEEL_REGEN = setOf(13, 16)
    private val FOUR_WHEEL_ENGINE = setOf(6, 7, 9, 10, 11, 12)
    private val FOUR_WHEEL_REGEN = setOf(14, 16)

    /** The scene the native animation shows for [mode] on a car of [form]. */
    fun scene(form: DriveForm, mode: Int?): EnergyFlowScene {
        val scenes = if (form == DriveForm.TWO_WHEEL) TWO_WHEEL_SCENES else FOUR_WHEEL_SCENES
        return scenes[mode] ?: EnergyFlowScene.FLOW_OFF
    }

    /** Whether the battery takes or gives energy in [mode] on a car of [form]. */
    fun batteryFlow(form: DriveForm, mode: Int?): BatteryFlow {
        val twoWheel = form == DriveForm.TWO_WHEEL
        val charge = if (twoWheel) TWO_WHEEL_CHARGE else FOUR_WHEEL_CHARGE
        val discharge = if (twoWheel) TWO_WHEEL_DISCHARGE else FOUR_WHEEL_DISCHARGE
        return when (mode) {
            in charge -> BatteryFlow.CHARGE
            in discharge -> BatteryFlow.DISCHARGE
            else -> BatteryFlow.NONE
        }
    }

    /**
     * What [mode] says about the engine on a car of [form]. 2WD mode 16 is [EnergyFlowClass.REGEN]
     * although its picture shows the engine lit; mode 12 also runs while moving and stays
     * [EnergyFlowClass.ENGINE].
     */
    fun flowClass(form: DriveForm, mode: Int?): EnergyFlowClass {
        val twoWheel = form == DriveForm.TWO_WHEEL
        val engine = if (twoWheel) TWO_WHEEL_ENGINE else FOUR_WHEEL_ENGINE
        val regen = if (twoWheel) TWO_WHEEL_REGEN else FOUR_WHEEL_REGEN
        return when (mode) {
            in engine -> EnergyFlowClass.ENGINE
            in regen -> EnergyFlowClass.REGEN
            else -> EnergyFlowClass.OFF
        }
    }
}
