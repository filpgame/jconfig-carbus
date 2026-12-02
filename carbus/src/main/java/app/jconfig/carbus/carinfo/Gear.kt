package app.jconfig.carbus.carinfo

/**
 * Gearbox position, as `READONLY_INFO / 26` (`ID_GEARBOX_STATE`) reports it.
 *
 * All four are confirmed on the car against the cluster: [P] (1) and [D] (4) on 2026-07-14,
 * [R] (2) and [N] (3) on 2026-11-20. Every other code, and a failed read, is [UNKNOWN].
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
