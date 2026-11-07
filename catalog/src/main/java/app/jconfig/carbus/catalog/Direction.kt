package app.jconfig.carbus.catalog

/**
 * Data-flow direction of an event, guessed from its name (`_SET`, `_REQ` → [TO_CAR];
 * `STATUS`, `INFO`, `_NOTIFY` → [FROM_CAR]). A guess, not a protocol fact.
 */
enum class Direction {
    /** App → car: a request, a set or a control. */
    TO_CAR,

    /** Car → app: a status, an info, a response or a notification. */
    FROM_CAR,

    UNKNOWN
}
