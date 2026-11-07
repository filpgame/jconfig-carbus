package app.jconfig.carbus.log

/**
 * Receives the library's diagnostic lines. Install one with [CarBusLog.logger];
 * the default discards everything.
 */
interface CarBusLogger {
    fun log(level: Level, tag: String, message: String, throwable: Throwable? = null)

    enum class Level { DEBUG, INFO, WARN, ERROR }

    companion object {
        /** Discards every line. */
        val NONE: CarBusLogger = object : CarBusLogger {
            override fun log(level: Level, tag: String, message: String, throwable: Throwable?) =
                Unit
        }

        /** Forwards every line to `android.util.Log`. */
        val ANDROID: CarBusLogger = object : CarBusLogger {
            override fun log(level: Level, tag: String, message: String, throwable: Throwable?) {
                when (level) {
                    Level.DEBUG -> android.util.Log.d(tag, message, throwable)
                    Level.INFO -> android.util.Log.i(tag, message, throwable)
                    Level.WARN -> android.util.Log.w(tag, message, throwable)
                    Level.ERROR -> android.util.Log.e(tag, message, throwable)
                }
            }
        }
    }
}

/**
 * The library's single logging entry point.
 *
 * [traceIo] writes `-> operation inputs` on entry and `<- operation ok outputs (Nms)` or
 * `x operation failed (Nms)` on exit, under the tag `io`, so a log of a session shows every
 * call that reached the vendor bus. Values are summarized ([summarizeValue]): arrays and
 * collections show their size only.
 */
object CarBusLog {
    @Volatile
    var logger: CarBusLogger = CarBusLogger.NONE

    fun debug(tag: String, message: String) =
        logger.log(CarBusLogger.Level.DEBUG, tag, message)

    fun info(tag: String, message: String) =
        logger.log(CarBusLogger.Level.INFO, tag, message)

    fun warn(tag: String, message: String, t: Throwable? = null) =
        logger.log(CarBusLogger.Level.WARN, tag, message, t)

    fun error(tag: String, message: String, t: Throwable? = null) =
        logger.log(CarBusLogger.Level.ERROR, tag, message, t)

    /** Logs entry and exit of [block] under [operation] (`Class.method`). */
    inline fun <T> traceIo(
        operation: String,
        inputs: () -> Map<String, Any?> = { emptyMap() },
        output: (T) -> Map<String, Any?> = { emptyMap() },
        block: () -> T
    ): T {
        val summary = summarizeInputs(inputs())
        debug("io", "-> $operation${if (summary.isBlank()) "" else " $summary"}")
        val started = System.currentTimeMillis()
        return try {
            val result = block()
            val outputSummary = summarizeInputs(output(result))
            debug(
                "io",
                "<- $operation ok${if (outputSummary.isBlank()) "" else " $outputSummary"} " +
                    "(${System.currentTimeMillis() - started}ms)"
            )
            result
        } catch (@Suppress("TooGenericExceptionCaught") t: Throwable) {
            error("io", "x $operation failed (${System.currentTimeMillis() - started}ms)", t)
            throw t
        }
    }

    fun summarizeInputs(inputs: Map<String, Any?>): String = if (inputs.isEmpty()) {
        ""
    } else {
        inputs.entries.joinToString(" ") { (key, value) -> "$key=${summarizeValue(value)}" }
    }

    fun summarizeValue(value: Any?): String = when (value) {
        null -> "null"
        is Number, is Boolean -> value.toString()
        is CharSequence -> "\"${value}\""
        is Array<*> -> "[${value.size}]"
        is Collection<*> -> "[${value.size}]"
        is Map<*, *> -> "{${value.size}}"
        else -> if (value.javaClass.isArray) {
            "[${java.lang.reflect.Array.getLength(value)}]"
        } else {
            "<${value.javaClass.simpleName}>"
        }
    }
}
