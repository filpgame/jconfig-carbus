package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.CarBus

/**
 * The contract of one on/off control: the item it is read from and written to, the commands that
 * turn it on and off, and the readings that mean on and off. The readings are rarely the commands.
 *
 * [onCommand] equal to [offCommand] is a press that flips the control whatever its state
 * ([isPress]); [send] takes care of that.
 */
data class ToggleSpec(
    val module: Int,
    val item: Int,
    val onCommand: Int,
    val offCommand: Int,
    val readOn: Set<Int>,
    val readOff: Set<Int>,
) {
    /** Whether the car takes one command that flips the control, instead of an on and an off. */
    val isPress: Boolean get() = onCommand == offCommand

    /** `true` for an on reading, `false` for an off one, `null` for a failed read or any other. */
    fun isOn(raw: Int?): Boolean? = when (raw) {
        null -> null
        in readOn -> true
        in readOff -> false
        else -> null
    }

    /** What to write for [on]. For a press ([isPress]) it flips the control instead. */
    fun command(on: Boolean): Int = if (on) onCommand else offCommand

    /** Reads the control once; `null` when its state is unknown. */
    fun read(bus: CarBus): Boolean? = isOn(bus.getItemValueOrNull(module, item))

    /**
     * Reads the state and, unless it is already [on], sends what turns the control on or off.
     * Returns whether something was sent. With an unknown state it still sends the absolute
     * command, but never a press, which could do the opposite.
     *
     * It adds no other gate: check the gear or the speed first where the control needs it.
     */
    fun send(bus: CarBus, on: Boolean): Boolean {
        val state = read(bus)
        if (state == on || (isPress && state == null)) return false
        bus.sendItemValue(module, item, command(on))
        return true
    }
}
