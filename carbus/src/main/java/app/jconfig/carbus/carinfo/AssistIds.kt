package app.jconfig.carbus.carinfo

/**
 * Driver-assist switches in [VDEventCarInfo.MODULE_CAR_SETTING] (327681), with the "on" test
 * and the command codes the head unit's own settings page and quick toggles use.
 *
 * Writes are safety-relevant and the library adds no gate. The stock UI gates them itself, and
 * a caller must do the same:
 *  - every switch: ignition on ([ignitionOn]);
 *  - emergency braking: car below [AEB_MAX_SPEED_KMH], in both directions, and a confirmation
 *    before switching off;
 *  - the lane functions: a confirmation before switching off (always for emergency lane
 *    keeping, by region for the other two; confirming every time is the safe reading);
 *  - auto hold: ignition only.
 *
 * Which lane rows a car has depends on its factory configuration; an item the car lacks reads
 * 0, which is indistinguishable from "off".
 */
object AssistIds {
    const val MODULE = VDEventCarInfo.MODULE_CAR_SETTING

    /** `ID_CAR_AEB`: automatic emergency braking; on when 1. */
    const val ITEM_AEB = 37

    /** `ID_CAR_LDW`: lane departure warning (sound only); on when 1. */
    const val ITEM_LANE_DEPARTURE_WARNING = 56

    /** `ID_CAR_FCM_EMERGENCY_KEEY`: emergency lane keeping; on when 1. */
    const val ITEM_EMERGENCY_LANE_KEEPING = 107

    /**
     * `ID_CAR_FCM_INHIBIT`: lane departure prevention, the one that steers back; on when 1.
     * This is the lane switch the head unit also offers as a quick toggle.
     */
    const val ITEM_LANE_DEPARTURE_PREVENTION = 108

    /** `ID_CAR_AUTO_HOLD`: auto hold; on when 1 or 2. */
    const val ITEM_AUTO_HOLD = 153

    /** Written to any of the switches above. The status read back uses other codes. */
    const val COMMAND_ON = 1
    const val COMMAND_OFF = 2

    /**
     * `ID_SYSTEM_POWER_MODE`, in [VDEventCarInfo.MODULE_READONLY_INFO]; see [ignitionOn]. Not
     * [TelemetryIds.ITEM_POWER_MODE] (13, `ID_CAR_POWER_MODE`), which uses other codes.
     */
    const val ITEM_POWER_MODE = 14

    /** The stock page refuses to switch emergency braking at or above this speed. */
    const val AEB_MAX_SPEED_KMH = 10

    fun command(on: Boolean): Int = if (on) COMMAND_ON else COMMAND_OFF

    /** Whether [raw] read from [item] means "on"; null for a failed read. */
    fun isOn(item: Int, raw: Int?): Boolean? = raw?.let {
        if (item == ITEM_AUTO_HOLD) it == 1 || it == 2 else it == 1
    }

    /** Whether [raw] read from [ITEM_POWER_MODE] means the ignition is on (2 or 3). */
    fun ignitionOn(raw: Int?): Boolean = raw == 2 || raw == 3
}

/**
 * Forward collision warning, `ID_CAR_FCW_SENSITIVITY` (36) in [AssistIds.MODULE]: one item with
 * two values, `[switch, sensitivity]`. It is read with `getItemValues` and written with
 * `sendItemValues`. The switch reads 1 for on and is written 1 = on / 2 = off; the sensitivity
 * is 2 = near, 1 = standard, 3 = far in both directions, and must be sent along with the
 * switch. The stock page gates the switch like emergency braking (ignition on, below
 * [AssistIds.AEB_MAX_SPEED_KMH]).
 */
enum class FcwLevel(private val sensitivity: Int?) {
    OFF(null), NEAR(2), STANDARD(1), FAR(3);

    /** The two values to write; [OFF] keeps [current]'s sensitivity (standard when unknown). */
    fun command(current: FcwLevel?): IntArray = intArrayOf(
        if (this == OFF) AssistIds.COMMAND_OFF else AssistIds.COMMAND_ON,
        sensitivity ?: current?.sensitivity ?: STANDARD_CODE,
    )

    companion object {
        const val ITEM = 36
        private const val STANDARD_CODE = 1

        /** Null for a failed read or values outside the table. A sensitivity of 0 reads as standard. */
        fun of(values: IntArray): FcwLevel? {
            if (values.size != 2) return null
            if (values[0] != 1) return OFF
            return when (values[1]) {
                0, 1 -> STANDARD
                2 -> NEAR
                3 -> FAR
                else -> null
            }
        }
    }
}
