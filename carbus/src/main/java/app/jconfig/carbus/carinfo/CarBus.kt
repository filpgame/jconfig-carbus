package app.jconfig.carbus.carinfo

import android.content.Context

/**
 * The CAR_INFO "module + item" API: every value is addressed by a module number
 * ([VDEventCarInfo]) and an item id inside it.
 *
 * On the head unit use [CarInfoProxy]; off the car use [app.jconfig.carbus.mock.MockCarBus]
 * or a test double. A read is `VDBus.getOnce(VDEvent(module, {CMD_ID: id}))` and its answer is
 * the `VALUE` int array; a write is `VDBus.set(VDEvent(module, {CMD_ID: id, VALUE: [...]}))`.
 */
interface CarBus {
    fun sendItemValue(module: Int, id: Int, value: Int)
    fun sendItemValues(module: Int, id: Int, values: IntArray)
    fun getItemValue(module: Int, id: Int): Int

    /**
     * Reads an item without conflating a failed read with a legitimate zero.
     * HVAC uses raw zero for the `LO` temperature sentinel.
     */
    fun getItemValueOrNull(module: Int, id: Int): Int? = getItemValue(module, id)

    /** Bus read of a whole value array. Default off-device: empty. */
    fun getItemValues(module: Int, id: Int): IntArray = IntArray(0)

    /** Whether the vehicle service is connected. Default off-device: false. */
    fun isServiceConnected(): Boolean = false

    /** Connects/initialises the vehicle bus. Default off-device: no-op. */
    fun init(context: Context) {}

    /** Registers a one-shot-style connect callback (invoked on each connect). Default: no-op. */
    fun registerServiceConnectListener(onConnected: () -> Unit) {}
}
