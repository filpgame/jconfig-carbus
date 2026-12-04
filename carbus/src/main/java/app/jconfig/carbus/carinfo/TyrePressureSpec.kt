package app.jconfig.carbus.carinfo


/**
 * Tyre pressures on READONLY_INFO (module 327684), item 140 (`ReadOnlyID.ID_TIRE_PRESSURE`, named
 * in the car's own `SVVDSCarInfo.apk`, not in the vendored copy). Read with
 * [CarBus.getItemValues]: the item is four bytes, one per tyre, one count is 1.373 kPa and a tyre
 * that has not reported yet reads 255.
 *
 * Read on the car on 2026-10-17 as `[165, 255, 255, 255]` while the cluster showed 33 psi on the
 * front-left tyre: 165 counts is 226.5 kPa, 32.9 psi. Only the front-left position is confirmed;
 * the other three follow the vendor's per-tyre warning ids 173 to 176 (front-left, front-right,
 * rear-left, rear-right). The warning item 95 has no known meaning (it reads 14 with no warning on
 * the cluster) and is not read.
 */
object TyrePressureSpec {
    const val MODULE = VDEventCarInfo.MODULE_READONLY_INFO
    const val ITEM = 140
    const val KPA_PER_COUNT = 1.373
    private const val TYRE_COUNT = 4
    private const val NOT_REPORTED = 0xff
    private const val FRONT_LEFT = 0
    private const val FRONT_RIGHT = 1
    private const val REAR_LEFT = 2
    private const val REAR_RIGHT = 3

    /** Each tyre's pressure; all `null` for an array shorter than four bytes. */
    fun pressures(values: IntArray): TyrePressures = if (values.size < TYRE_COUNT) {
        TyrePressures()
    } else {
        TyrePressures(
            frontLeftKpa = kpaOrNull(values[FRONT_LEFT]),
            frontRightKpa = kpaOrNull(values[FRONT_RIGHT]),
            rearLeftKpa = kpaOrNull(values[REAR_LEFT]),
            rearRightKpa = kpaOrNull(values[REAR_RIGHT])
        )
    }

    /** One byte in kPa, `null` for 0 or for a tyre that has not reported. */
    fun kpaOrNull(raw: Int): Double? = raw.takeIf { it in 1 until NOT_REPORTED }
        ?.let { it * KPA_PER_COUNT }
}
