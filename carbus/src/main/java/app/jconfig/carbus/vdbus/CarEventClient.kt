package app.jconfig.carbus.vdbus

import app.jconfig.carbus.log.CarBusLog
import kotlinx.coroutines.flow.StateFlow

private const val VALUE_KEY = "value"

/**
 * One VDBus payload, typed from its `value` key (then `status`, then the first scalar entry).
 * [RawValue] is any other shape and is read-only; [Error] is a contained failure.
 */
sealed class EventValue {
    data class IntValue(val value: Int) : EventValue()
    data class BoolValue(val value: Boolean) : EventValue()
    data class StringValue(val value: String) : EventValue()
    data class RawValue(val payload: Map<String, Any>) : EventValue()
    data class Error(val message: String) : EventValue()
}

/** The VDBus entry point for applications. Owns value-type probing and failure
 *  containment, so callers never need their own try/catch.
 *
 *  Contained failures are [RuntimeException]s from VDBus and [LinkageError]s
 *  such as `IllegalAccessError` or `NoSuchFieldError`: the vendored
 *  `com.desaysv` classes resolve against the head unit's
 *  `/system/framework/vdbus.jar` at runtime, and a member mismatch there only
 *  surfaces on first use, often from a background poll. Every other [Error]
 *  (for example [OutOfMemoryError]) still propagates.
 *
 *  Every public method except the high-rate [pollRawValue] is wrapped in
 *  [CarBusLog.traceIo] so a [app.jconfig.carbus.log.CarBusLogger] sees a full
 *  input → outcome trace; the inner containment still converts those failures
 *  to [EventValue.Error] so the trace shows `ok` for a contained failure and
 *  the original cause is captured by [CarBusLog.error]. */
class CarEventClient(private val transport: CarEventTransport) {

    companion object {
        /**
         * A client on the real head unit: initialises the vendor bus with the application
         * context and shares the process-wide [ConnectionManagers.default].
         */
        fun create(context: android.content.Context): CarEventClient {
            com.desaysv.ivi.vdb.client.VDBus.getDefault().init(context.applicationContext)
            return CarEventClient(
                RealCarEventTransport(connectionManagers = ConnectionManagers.default(context))
            )
        }
    }

    fun bindDomain(domain: String) = CarBusLog.traceIo(
        operation = "CarEventClient.bindDomain",
        inputs = { mapOf("domain" to domain) }
    ) {
        transport.bindDomain(domain)
    }
    fun unbindDomain(domain: String) = CarBusLog.traceIo(
        operation = "CarEventClient.unbindDomain",
        inputs = { mapOf("domain" to domain) }
    ) {
        transport.unbindDomain(domain)
    }

    fun connectionState(domain: String): StateFlow<ConnectionState> =
        transport.connectionState(domain)
    fun getValue(id: Int): EventValue = CarBusLog.traceIo(
        operation = "CarEventClient.getValue",
        inputs = { mapOf("id" to id) }
    ) {
        contained(
            failure = { "getValue(id=$id) threw ${it.javaClass.simpleName}" },
            fallback = ::errorOf
        ) {
            toEventValue(transport.getOnce(id) ?: emptyMap())
        }
    }
    fun getRawValue(id: Int): Map<String, Any>? = CarBusLog.traceIo(
        operation = "CarEventClient.getRawValue",
        inputs = { mapOf("id" to id) }
    ) {
        readRaw(id)
    }

    /**
     * [getRawValue] without the `->` / `<-` trace pair, for loops that read at
     * a fixed high rate (a 200 ms speed poll would otherwise flood the log
     * with trace pairs). Failure containment is identical and a contained failure
     * is still logged by [CarBusLog.error]; only the success trace is
     * skipped, so the caller owns any summary it wants in the log.
     */
    fun pollRawValue(id: Int): Map<String, Any>? = readRaw(id)

    private fun readRaw(id: Int): Map<String, Any>? = contained(
        failure = { "getRawValue(id=$id) threw ${it.javaClass.simpleName}" },
        fallback = { null }
    ) {
        transport.getOnce(id)
    }
    fun setValue(id: Int, value: EventValue): EventValue = CarBusLog.traceIo(
        operation = "CarEventClient.setValue",
        inputs = { mapOf("id" to id, "value" to value.javaClass.simpleName) }
    ) {
        contained(
            failure = { "setValue(id=$id, value=${value.javaClass.simpleName}) threw" },
            fallback = ::errorOf
        ) {
            when (value) {
                is EventValue.IntValue -> transport.set(id, mapOf(VALUE_KEY to value.value))
                is EventValue.BoolValue -> transport.set(id, mapOf(VALUE_KEY to value.value))
                is EventValue.StringValue -> transport.set(id, mapOf(VALUE_KEY to value.value))
                is EventValue.RawValue, is EventValue.Error -> Unit
            }
            value
        }
    }
    fun dispatchRaw(id: Int, payload: Map<String, Any>): EventValue = CarBusLog.traceIo(
        operation = "CarEventClient.dispatchRaw",
        inputs = { mapOf("id" to id, "payloadSize" to payload.size) }
    ) {
        contained(
            failure = { "dispatchRaw(id=$id, payloadSize=${payload.size}) threw" },
            fallback = ::errorOf
        ) {
            transport.set(id, payload)
            EventValue.IntValue(0)
        }
    }
    fun subscribe(id: Int, onValue: (EventValue) -> Unit) = CarBusLog.traceIo(
        operation = "CarEventClient.subscribe",
        inputs = { mapOf("id" to id) }
    ) {
        contained(
            failure = { "subscribe(id=$id) threw" },
            fallback = { onValue(errorOf(it)) }
        ) {
            transport.subscribe(id) { _, payload ->
                contained(
                    failure = {
                        "subscribe(id=$id) callback threw on payloadSize=${payload.size}"
                    },
                    fallback = { onValue(errorOf(it)) }
                ) {
                    onValue(toEventValue(payload))
                }
            }
        }
    }
    fun subscribeRaw(id: Int, onRaw: (Map<String, Any>) -> Unit) = CarBusLog.traceIo(
        operation = "CarEventClient.subscribeRaw",
        inputs = { mapOf("id" to id) }
    ) {
        contained(
            failure = { "subscribeRaw(id=$id) threw" },
            fallback = {}
        ) {
            transport.subscribe(id) { _, payload ->
                onRaw(payload)
            }
        }
    }

    private inline fun <T> contained(
        failure: (Throwable) -> String,
        fallback: (Throwable) -> T,
        block: () -> T
    ): T {
        val error: Throwable = try {
            return block()
        } catch (e: RuntimeException) {
            e
        } catch (e: LinkageError) {
            e
        }
        CarBusLog.error("CarEventClient", failure(error), error)
        return fallback(error)
    }

    private fun errorOf(error: Throwable): EventValue =
        EventValue.Error(error.message ?: "unknown error")

    private fun toEventValue(payload: Map<String, Any>): EventValue {
        val probed = payload[VALUE_KEY]
            ?: payload["status"]
            ?: payload.entries.firstOrNull { (_, v) ->
                v is Number || v is Boolean || v is String
            }?.value
        return when (probed) {
            is Int -> EventValue.IntValue(probed)
            is Long -> EventValue.IntValue(probed.toInt())
            is Double -> EventValue.IntValue(probed.toInt())
            is Float -> EventValue.IntValue(probed.toInt())
            is Boolean -> EventValue.BoolValue(probed)
            is String -> EventValue.StringValue(probed)
            else -> EventValue.RawValue(payload)
        }
    }
}
