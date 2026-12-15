package app.jconfig.carbus.catalog

/**
 * One constant of a vendor value enum, or one payload key.
 *
 * The vendor ships the meaning of a value next to the events it belongs to: a `VDValue*` class
 * holds a nested class per enumeration, whose constants name the numbers a payload can carry.
 * The `String` constants of the `VDValue*` class itself name the payload keys instead
 * (`"value"`, `"msgType"`, `"arrayData"`), so a payload can be read without guessing its keys.
 *
 * @property domain the VDBus domain the constant belongs to.
 * @property owner the class the constant sits in: a nested enumeration (with its path when it is
 *   nested deeper, such as `VDValueDAB.SwitchStatus`), or the `VDValue*` class itself.
 * @property constant the constant's name.
 * @property type how the constant is declared.
 * @property value the decimal number of an [ValueType.INT], the ordinal of an [ValueType.ENUM],
 *   the literal text of a [ValueType.STRING].
 */
data class ValueConstant(
    val domain: String,
    val owner: String,
    val constant: String,
    val type: ValueType,
    val value: String
) {
    /** The number an [ValueType.INT] constant stands for, or null for any other type. */
    val number: Int? get() = if (type == ValueType.INT) value.toIntOrNull() else null

    /**
     * True when the constant is a payload key: a `String` constant of the `VDValue*` class
     * itself, the only owner with no dot in its name.
     */
    val isPayloadKey: Boolean
        get() = type == ValueType.STRING && owner.startsWith(VD_VALUE_PREFIX) && '.' !in owner

    companion object {
        /** The prefix the vendor gives the class that holds a domain's values and payload keys. */
        const val VD_VALUE_PREFIX = "VDValue"
    }
}
