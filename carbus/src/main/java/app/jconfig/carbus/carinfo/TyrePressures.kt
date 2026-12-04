package app.jconfig.carbus.carinfo

/** The pressure of each tyre in kPa, `null` while that tyre has not reported. */
data class TyrePressures(
    val frontLeftKpa: Double? = null,
    val frontRightKpa: Double? = null,
    val rearLeftKpa: Double? = null,
    val rearRightKpa: Double? = null,
) {
    /** True while no tyre has reported. */
    val isEmpty: Boolean
        get() = listOf(frontLeftKpa, frontRightKpa, rearLeftKpa, rearRightKpa).all { it == null }
}
