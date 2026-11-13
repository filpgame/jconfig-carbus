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

    /** Power mode, in [VDEventCarInfo.MODULE_READONLY_INFO]; see [ignitionOn]. */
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
