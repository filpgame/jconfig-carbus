package app.jconfig.carbus.carinfo.platform

import app.jconfig.carbus.carinfo.CarBus
import app.jconfig.carbus.log.CarBusLog
import java.util.concurrent.ConcurrentHashMap

/**
 * A [CarBus] that keeps one platform's commands from reaching a car of the other, for an app that
 * may still hold T1EJ numbers. [app.jconfig.carbus.carinfo.CarInfoProxy] sends whatever it is
 * given, so wrap it once and hand this bus to the rest of the app:
 *
 * ```kotlin
 * val bus: CarBus = GuardedCarBus(CarInfoProxy)
 * ```
 *
 * On the T1EJ everything passes. On the T1J a write goes out only when
 * [CarProfile.allowsWrite] knows it, and a read that [CarProfile.blocksRead] refuses answers as a
 * failed one. A refused write is dropped without an error, and logged once per item as a warning;
 * ask [CarProfile.allowsWrite] first to know.
 *
 * It checks the item and the value, not what the caller meant. Some T1EJ commands are valid T1J
 * commands for something else (`HVAC / 91` = 1, rapid heat, switches a Jetour's climate sync off)
 * and pass, so take the commands themselves from the [CarProfile] too.
 *
 * @param delegate the bus that reaches the car.
 * @param profile the profile to enforce, asked on every call so it may change at run time.
 */
class GuardedCarBus @JvmOverloads constructor(
    private val delegate: CarBus,
    private val profile: () -> CarProfile = CarProfile::current,
) : CarBus by delegate {
    private val warned = ConcurrentHashMap.newKeySet<Pair<Int, Int>>()

    override fun sendItemValue(module: Int, id: Int, value: Int) {
        if (permits(module, id, intArrayOf(value))) delegate.sendItemValue(module, id, value)
    }

    override fun sendItemValues(module: Int, id: Int, values: IntArray) {
        if (permits(module, id, values)) delegate.sendItemValues(module, id, values)
    }

    override fun getItemValue(module: Int, id: Int): Int =
        if (isReadable(module, id)) delegate.getItemValue(module, id) else 0

    override fun getItemValueOrNull(module: Int, id: Int): Int? =
        if (isReadable(module, id)) delegate.getItemValueOrNull(module, id) else null

    override fun getItemValues(module: Int, id: Int): IntArray =
        if (isReadable(module, id)) delegate.getItemValues(module, id) else IntArray(0)

    private fun permits(module: Int, id: Int, values: IntArray): Boolean {
        val profile = profile()
        if (profile.allowsWrite(module, id, values)) return true
        if (warned.add(module to id)) {
            CarBusLog.warn(
                TAG,
                "blocked write platform=${profile.platform} module=$module item=$id " +
                    "values=${values.toList()}"
            )
        }
        return false
    }

    private fun isReadable(module: Int, id: Int): Boolean = !profile().blocksRead(module, id)

    private companion object {
        const val TAG = "GuardedCarBus"
    }
}
