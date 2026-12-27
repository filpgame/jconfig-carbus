package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.VDEventCarInfo

/** What a seat's climate does: heats, ventilates or neither. */
enum class SeatClimateMode { OFF, HEAT, VENT }

/** A seat's climate: its [mode] and, when it heats or ventilates, the [level] from 1 to 3. */
data class SeatClimateState(val mode: SeatClimateMode, val level: Int)

/** A seat by its physical side, which is what the vendor's ids follow, not driver or passenger. */
enum class SeatSide { LEFT, RIGHT }

/** How seat heating and ventilation are commanded, on [module]. */
sealed interface SeatClimateEncoding {
    val module: Int get() = VDEventCarInfo.MODULE_CAR_SETTING

    /**
     * T1EJ: heating and ventilation have an item each per front seat, and each item takes and
     * reads its own level, 0 being off.
     */
    data class Separate(
        val leftHeat: Int,
        val rightHeat: Int,
        val leftVentilation: Int,
        val rightVentilation: Int,
    ) : SeatClimateEncoding

    /**
     * T1J: one item per seat holds heating and ventilation in one code space, so choosing a mode
     * is a single write, and writing the off code while the seat is in the other mode switches
     * that one off too: [decode] the item before turning a mode off. The rear seats only heat.
     */
    data class Combined(
        val leftItem: Int,
        val rightItem: Int,
        val rearLeftItem: Int,
        val rearRightItem: Int,
    ) : SeatClimateEncoding {
        /** The item of the front seat on [side]. */
        fun frontItem(side: SeatSide): Int = if (side == SeatSide.LEFT) leftItem else rightItem

        /** The item of the rear seat on [side], which takes [SeatClimateMode.HEAT] only. */
        fun rearItem(side: SeatSide): Int =
            if (side == SeatSide.LEFT) rearLeftItem else rearRightItem

        /** The code of [mode] at [level], clamped to 1..3 and ignored for [SeatClimateMode.OFF]. */
        fun code(mode: SeatClimateMode, level: Int): Int = when (mode) {
            SeatClimateMode.OFF -> OFF_CODE
            SeatClimateMode.HEAT -> HEAT_BASE + level.coerceIn(MIN_LEVEL, MAX_LEVEL)
            SeatClimateMode.VENT -> VENT_BASE + level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        }

        /** What a seat's reading means, or `null` for a failed read or a code no seat uses. */
        fun decode(raw: Int?): SeatClimateState? = when (raw) {
            null -> null
            in UNSET_CODE..OFF_CODE -> SeatClimateState(SeatClimateMode.OFF, 0)
            in HEAT_BASE + MIN_LEVEL..HEAT_BASE + MAX_LEVEL ->
                SeatClimateState(SeatClimateMode.HEAT, raw - HEAT_BASE)
            in VENT_BASE + MIN_LEVEL..VENT_BASE + MAX_LEVEL ->
                SeatClimateState(SeatClimateMode.VENT, raw - VENT_BASE)
            else -> null
        }

        private companion object {
            const val UNSET_CODE = 0
            const val OFF_CODE = 1
            const val HEAT_BASE = 1
            const val VENT_BASE = 4
            const val MIN_LEVEL = 1
            const val MAX_LEVEL = 3
        }
    }
}

/**
 * How a stored seat and mirror memory slot is recalled, on [module]. **The seat moves**: recall
 * only while the car stands still ([MotionGate]). Saving a slot is not offered.
 */
sealed interface SeatMemoryEncoding {
    val module: Int get() = VDEventCarInfo.MODULE_CAR_SETTING

    /** The driver's recall item. */
    val item: Int

    /** The highest slot; the lowest is 1. */
    val maxSlot: Int

    /** What to send to [item] with `sendItemValues` to recall [slot]; `null` for no such slot. */
    fun recallValues(slot: Int): IntArray?

    /** T1EJ: the item takes the slot twice. */
    data class DualSlot(override val item: Int, override val maxSlot: Int) : SeatMemoryEncoding {
        override fun recallValues(slot: Int): IntArray? =
            if (slot in 1..maxSlot) intArrayOf(slot, slot) else null
    }

    /**
     * T1J: the item takes the slot alone, and the passenger seat has its own, [passengerItem].
     * [enabledItem] reads 1 while seat adjustment is enabled, and is never written here.
     */
    data class SingleSlot(
        override val item: Int,
        val passengerItem: Int,
        override val maxSlot: Int,
        val enabledItem: Int,
    ) : SeatMemoryEncoding {
        override fun recallValues(slot: Int): IntArray? =
            if (slot in 1..maxSlot) intArrayOf(slot) else null
    }
}
