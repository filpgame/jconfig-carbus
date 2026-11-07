package app.jconfig.carbus.carinfo

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs

data class SentItem(val module: Int, val id: Int, val value: Int)

data class SentItems(val module: Int, val id: Int, val values: List<Int>)

class CarBusMock(
    preloaded: Map<Long, Int> = emptyMap(),
    preloadedArrays: Map<Long, IntArray> = emptyMap(),
    connected: Boolean = true,
    private val echo: Boolean = false,
    private val echoReadId: Int? = null
) {
    val sent: MutableList<SentItem> = mutableListOf()
    val sentValues: MutableList<SentItems> = mutableListOf()
    private val values = HashMap(preloaded)
    private val arrays = HashMap(preloadedArrays)

    val bus: CarBus = mockk {
        every { sendItemValue(any(), any(), any()) } answers {
            val module = firstArg<Int>()
            val id = secondArg<Int>()
            val value = thirdArg<Int>()
            sent += SentItem(module, id, value)
            if (echo) values[key(module, echoReadId ?: id)] = echoValue(module, id, value)
        }
        every { sendItemValues(any(), any(), any()) } answers {
            sentValues += SentItems(firstArg(), secondArg(), thirdArg<IntArray>().toList())
        }
        every { getItemValue(any(), any()) } answers {
            values[key(firstArg(), secondArg())] ?: 0
        }
        every { getItemValueOrNull(any(), any()) } answers {
            values[key(firstArg(), secondArg())] ?: 0
        }
        every { getItemValues(any(), any()) } answers {
            arrays[key(firstArg(), secondArg())]?.copyOf() ?: IntArray(0)
        }
        every { isServiceConnected() } returns connected
        every { init(any()) } just runs
        every { registerServiceConnectListener(any()) } just runs
    }

    companion object {
        fun key(module: Int, id: Int): Long =
            (module.toLong() shl 32) or (id.toLong() and 0xffffffffL)

        private fun echoValue(module: Int, id: Int, command: Int): Int = when {
            module == VDEventCarInfo.MODULE_CAR_SETTING && id == 153 ->
                if (command == 1) 1 else 0
            module == VDEventCarInfo.MODULE_NEW_ENERGY && id == 85 ->
                if (command == 2) 1 else 0
            else -> command
        }
    }
}
