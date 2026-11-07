package app.jconfig.carbus.carinfo

/**
 * Gearbox position, as `READONLY_INFO / 26` (`ID_GEARBOX_STATE`) reports it.
 *
 * [P] (1) and [D] (4) are confirmed on the car against the cluster; [R] (2) and [N] (3) are
 * inferred from the P-R-N-D order and not yet observed. Every other code, and a failed read,
 * is [UNKNOWN].
 *
 * @property code the bus value, or `null` for [UNKNOWN].
 */
enum class Gear(val code: Int?) {
    P(1),
    R(2),
    N(3),
    D(4),
    UNKNOWN(null);

    /**
     * Whether the car stands still in this gear: [P] or [N]. [UNKNOWN]
     * counts as moving.
     */
    val isStationary: Boolean
        get() = this == P || this == N

    companion object {
        /** The gear for a bus [code]; `null` and unlisted codes are [UNKNOWN]. */
        fun fromCode(code: Int?): Gear =
            code?.let { value -> entries.firstOrNull { it.code == value } } ?: UNKNOWN
    }
}
