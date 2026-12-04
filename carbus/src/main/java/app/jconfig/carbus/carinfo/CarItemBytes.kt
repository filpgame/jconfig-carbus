package app.jconfig.carbus.carinfo

/**
 * Pure helpers over a CarInfo `VALUE` array, where each element is one byte of the value.
 *
 * The scalar read ([CarBus.getItemValueOrNull]) keeps only the first element, which is why a
 * two-byte item such as `NEW_ENERGY / 44` read 34 while the cluster showed 87 %. These helpers
 * decode the whole array the way the reference app does: a one-element array is that element,
 * longer arrays are read big-endian.
 */
object CarItemBytes {
    private const val BYTE_MASK = 0xff
    private const val BITS_PER_BYTE = 8
    private const val MAX_LONG_BYTES = 8

    /** The first two bytes big-endian; a one-element array is that element; empty is `null`. */
    fun firstWordBe(values: IntArray): Int? = when (values.size) {
        0 -> null
        1 -> values[0]
        else -> word(values[0], values[1])
    }

    /** The last two bytes big-endian; a one-element array is that byte; empty is `null`. */
    fun lastWordBe(values: IntArray): Int? = when (values.size) {
        0 -> null
        1 -> values[0] and BYTE_MASK
        else -> word(values[values.size - 2], values[values.size - 1])
    }

    /** The first two bytes little-endian (low byte first), or `null` with fewer than two. */
    fun firstWordLe(values: IntArray): Int? =
        if (values.size < 2) null else word(values[1], values[0])

    /** Every byte big-endian, or `null` for an empty array or one longer than eight bytes. */
    fun allBytesBe(values: IntArray): Long? =
        if (values.isEmpty() || values.size > MAX_LONG_BYTES) {
            null
        } else {
            values.fold(0L) { acc, byte ->
                (acc shl BITS_PER_BYTE) or (byte and BYTE_MASK).toLong()
            }
        }

    /** Whether every byte is `0xff`, the bus's "no value" pattern for multi-byte counters. */
    fun isAllOnes(values: IntArray): Boolean =
        values.isNotEmpty() && values.all { it and BYTE_MASK == BYTE_MASK }

    private fun word(high: Int, low: Int): Int =
        ((high and BYTE_MASK) shl BITS_PER_BYTE) or (low and BYTE_MASK)
}
