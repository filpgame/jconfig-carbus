package app.jconfig.carbus.carinfo

/** The car's power state, decoded by [PowerStateSpec]. */
enum class PowerState {
    /** The car is off while the head unit and the cluster are on, as when it charges (raw 1). */
    OFF,

    /** Accessories on, powertrain not ready (raw 2). */
    ACC,

    /** Ready to drive (raw 4). */
    READY,
}
