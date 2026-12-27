package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.BatteryMode
import app.jconfig.carbus.carinfo.RegenLevel
import app.jconfig.carbus.carinfo.VDEventCarInfo

/**
 * The plug-in hybrid settings, all on [module]. [forcedModeMemory] keeps [BatteryMode.FORCED]
 * across ignitions and exists on the T1J only.
 */
data class PhevEncoding(
    val batteryMode: BatteryModeEncoding,
    val socTarget: SocTargetEncoding,
    val regeneration: RegenerationEncoding,
    val hybridMode: HybridModeEncoding,
    val forcedModeMemory: ToggleSpec?,
) {
    val module: Int get() = VDEventCarInfo.MODULE_NEW_ENERGY
}

/**
 * The battery management mode on [item]: write [command], read through [statuses]. The commands
 * are the same on both platforms. The T1J also has an automatic mode, which reads 2 and is no
 * [BatteryMode]: it decodes to `null`, and nothing here writes it.
 */
data class BatteryModeEncoding(val item: Int, val statuses: Map<Int, BatteryMode>) {
    fun command(mode: BatteryMode): Int = mode.command

    /** The mode [raw] reads as, or `null` for a failed read or a status with no mode. */
    fun mode(raw: Int?): BatteryMode? = raw?.let(statuses::get)
}

/** The charge [BatteryMode.FORCED] holds, on [item]: one of [percents]. */
sealed interface SocTargetEncoding {
    val item: Int

    /** The targets the car takes, in percent. */
    val percents: IntProgression

    /** What to write for a target of [percent], or `null` when it is not one of [percents]. */
    fun command(percent: Int): Int?

    /** The target [raw] reads as, or `null` for a failed read or one outside [percents]. */
    fun percentOrNull(raw: Int?): Int?

    /** T1EJ: the target is written and read in percent. */
    data class Percent(override val item: Int, override val percents: IntProgression) :
        SocTargetEncoding {
        override fun command(percent: Int): Int? = percent.takeIf { it in percents }

        override fun percentOrNull(raw: Int?): Int? = raw?.takeIf { it in percents }
    }

    /** T1J: the target is its position among [percents], written from 1 and read from 0. */
    data class Steps(override val item: Int, override val percents: IntProgression) :
        SocTargetEncoding {
        override fun command(percent: Int): Int? =
            percents.indexOf(percent).takeIf { it >= 0 }?.plus(1)

        override fun percentOrNull(raw: Int?): Int? = raw?.let(percents.toList()::getOrNull)
    }
}

/** How the regeneration is read and set on [item]. */
sealed interface RegenerationEncoding {
    val item: Int

    /** The level [raw] reads as, or `null` when it is unknown. */
    fun level(raw: Int?): RegenLevel?

    /** T1EJ: a level is written directly ([RegenLevel.command]). */
    data class Levels(override val item: Int) : RegenerationEncoding {
        fun command(level: RegenLevel): Int = level.command

        override fun level(raw: Int?): RegenLevel? = RegenLevel.fromStatus(raw)
    }

    /**
     * T1J: no level can be written. [stronger] raises the regeneration by one level and [weaker]
     * lowers it by one, so read the item back between two steps.
     */
    data class Steps(
        override val item: Int,
        val stronger: Int,
        val weaker: Int,
        val statuses: Map<Int, RegenLevel>,
    ) : RegenerationEncoding {
        override fun level(raw: Int?): RegenLevel? = raw?.let(statuses::get)

        /** The one command that brings [current] closer to [target]; `null` once it is there. */
        fun stepTowards(target: RegenLevel, current: RegenLevel): Int? = when {
            target > current -> stronger
            target < current -> weaker
            else -> null
        }
    }
}

/** The hybrid drive mode, with the bus value both platforms write and read. */
enum class HybridMode(val code: Int) {
    EV(1),
    HEV(2),

    /** T1J only. */
    EV_MAX(3),
}

/**
 * The hybrid drive mode on [item], which takes and reads back the codes of [modes]. The T1EJ's
 * item is unverified: the power-flow animation reads the same id as a speed.
 */
data class HybridModeEncoding(val item: Int, val modes: Set<HybridMode>) {
    /** What to write for [mode], or `null` when this platform does not have it. */
    fun command(mode: HybridMode): Int? = mode.takeIf { it in modes }?.code

    /** The mode [raw] reads as, or `null` for a failed read or a value this platform lacks. */
    fun mode(raw: Int?): HybridMode? = modes.firstOrNull { it.code == raw }
}
