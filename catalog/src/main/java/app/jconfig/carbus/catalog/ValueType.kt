package app.jconfig.carbus.catalog

/** How a [ValueConstant] is declared in the vendor's `VDValue*` class. */
enum class ValueType(val code: String) {
    /** An `int` constant: [ValueConstant.value] is its decimal number. */
    INT("int"),

    /** A `String` constant: [ValueConstant.value] is its literal text. */
    STRING("string"),

    /**
     * A constant of a Java enum: [ValueConstant.value] is its ordinal, the only number a Java
     * enum constant has. Nothing says a payload carries that ordinal.
     */
    ENUM("enum");

    companion object {
        /** The type written as [code] in `values.tsv`. */
        fun fromCode(code: String): ValueType =
            entries.firstOrNull { it.code == code } ?: error("unknown value type '$code'")
    }
}
