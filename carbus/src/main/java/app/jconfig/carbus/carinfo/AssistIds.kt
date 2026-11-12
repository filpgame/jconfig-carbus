package app.jconfig.carbus.carinfo

/**
 * Driver-assist status items in [VDEventCarInfo.MODULE_CAR_SETTING] (327681), with the "on"
 * test the head unit's own settings applies. Reads only: writes to these are safety-relevant
 * and their command codes are unverified.
 */
object AssistIds {
    const val MODULE = VDEventCarInfo.MODULE_CAR_SETTING

    /** `ID_CAR_AEB`: automatic emergency braking; on when 1. */
    const val ITEM_AEB = 37

    /** `ID_CAR_FCM_EMERGENCY_KEEY`: emergency lane keeping; on when 1. */
    const val ITEM_EMERGENCY_LANE_KEEPING = 107

    /** `ID_CAR_AUTO_HOLD`: auto hold; on when 1 or 2. */
    const val ITEM_AUTO_HOLD = 153

    /** Whether [raw] read from [item] means "on"; null for a failed read. */
    fun isOn(item: Int, raw: Int?): Boolean? = raw?.let {
        if (item == ITEM_AUTO_HOLD) it == 1 || it == 2 else it == 1
    }
}
