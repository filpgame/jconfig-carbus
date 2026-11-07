package app.jconfig.carbus.carinfo

import android.content.Context
import android.os.BadParcelableException
import app.jconfig.carbus.log.CarBusLog
import java.lang.reflect.Method

/**
 * The vendor method is spelled `isServiceConnnected` (three n's); the facade
 * looks it up by that name.
 *
 * Reflection-backed facade over the head unit's proprietary DeSay SV
 * `com.desaysv.ivi.extra.project.carinfo.proxy.CarInfoProxy` singleton.
 *
 * This facade takes no compile-time dependency on `com.desaysv.*`. The class is
 * resolved lazily by reflection the first time any operation is invoked; the
 * resolved class, delegate instance and per-method [Method] handles are
 * cached for subsequent calls. If the vendor class (or any of its methods)
 * cannot be resolved — which is the normal situation off-device, in unit
 * tests, and in CI — [available] becomes `false` and every operation falls
 * back to a safe, non-throwing default.
 *
 * There are two distinct failure domains, handled differently:
 *  - *Resolution* failures (`Class.forName`, `getInstance()`, `getMethod`
 *    lookups in [ensureResolved]) mean the SDK is absent or incompatible.
 *    These latch [available] to `false` permanently.
 *  - *Per-call* `invoke()` failures inside the six public operations (e.g. a
 *    transient VDBus IPC failure while the SDK itself is present and fine)
 *    are caught by [guardedInvoke], logged, and resolved to that one call's
 *    off-device default — they must NOT latch [available], [resolved] or
 *    [delegate], so the next call still attempts reflection normally.
 *
 * Every send goes to the car unconditionally: callers own their own safety
 * gates (gear, speed, ignition).
 */
object CarInfoProxy : CarBus {

    private const val REAL_CLASS_NAME = "com.desaysv.ivi.extra.project.carinfo.proxy.CarInfoProxy"

    @Volatile private var resolved = false

    @Volatile private var available = false
    private var loggedUnavailable = false

    @Volatile private var delegate: Any? = null

    @Volatile private var initMethod: Method? = null

    @Volatile private var sendItemValueMethod: Method? = null

    @Volatile private var sendItemValuesMethod: Method? = null

    private val itemReader by lazy { ReflectiveCarItemReader() }

    @Volatile private var getItemValuesMethod: Method? = null

    @Volatile private var isServiceConnnectedMethod: Method? = null
    override fun init(context: Context) = CarBusLog.traceIo(
        operation = "CarInfoProxy.init",
        inputs = { mapOf("available" to available) }
    ) {
        if (!ensureResolved()) return@traceIo
        guardedInvoke(initMethod, context)
    }
    override fun sendItemValue(module: Int, id: Int, value: Int) = CarBusLog.traceIo(
        operation = "CarInfoProxy.sendItemValue",
        inputs = { mapOf("module" to module, "id" to id, "value" to value) }
    ) {
        if (!ensureResolved()) return@traceIo
        guardedInvoke(sendItemValueMethod, module, id, value)
    }
    override fun sendItemValues(module: Int, id: Int, values: IntArray) = CarBusLog.traceIo(
        operation = "CarInfoProxy.sendItemValues",
        inputs = { mapOf("module" to module, "id" to id, "size" to values.size) }
    ) {
        if (!ensureResolved()) return@traceIo
        guardedInvoke(sendItemValuesMethod, module, id, values)
    }

    override fun getItemValue(module: Int, id: Int): Int = getItemValueOrNull(module, id) ?: 0

    override fun getItemValueOrNull(module: Int, id: Int): Int? {
        if (!ensureResolved()) return null
        return try {
            itemReader.read(module, id)
        } catch (e: BadParcelableException) {
            logInvokeFailure("getItemValueOrNull", e)
            null
        } catch (e: ReflectiveOperationException) {
            logInvokeFailure("getItemValueOrNull", e)
            null
        } catch (e: LinkageError) {
            logInvokeFailure("getItemValueOrNull", e)
            null
        }
    }

    override fun getItemValues(module: Int, id: Int): IntArray {
        if (!ensureResolved()) return IntArray(0)
        return guardedInvoke(getItemValuesMethod, module, id) as? IntArray ?: IntArray(0)
    }

    override fun isServiceConnected(): Boolean {
        if (!ensureResolved()) return false
        return guardedInvoke(isServiceConnnectedMethod) as? Boolean ?: false
    }

    private const val LISTENER_CLASS_NAME =
        "com.desaysv.ivi.extra.project.carinfo.proxy.IServiceConnectListener"

    /**
     * Registers [onConnected] to fire whenever the vehicle CAR_INFO service
     * (re)connects. The vendor `regServiceConnectListener` takes an
     * `IServiceConnectListener` (a plain interface the real proxy stores and
     * invokes in-process on `onVDConnected`), so we can satisfy it with a
     * dynamic [java.lang.reflect.Proxy] — no need to subclass any vendor
     * class. Off-device (SDK absent) [ensureResolved] fails and this no-ops.
     * This resolution is per-call and guarded; a failure here must NOT latch
     * [available] (same domain as [guardedInvoke]).
     */
    override fun registerServiceConnectListener(onConnected: () -> Unit) = CarBusLog.traceIo(
        operation = "CarInfoProxy.registerServiceConnectListener",
        inputs = { mapOf("available" to available) }
    ) {
        if (!ensureResolved()) return@traceIo
        val instance = delegate ?: return@traceIo
        try {
            val listenerClass = Class.forName(LISTENER_CLASS_NAME)
            val proxy = java.lang.reflect.Proxy.newProxyInstance(
                listenerClass.classLoader,
                arrayOf(listenerClass)
            ) { _, method, args ->
                if (shouldFireConnect(method.name, args?.getOrNull(0))) onConnected()
                null // all IServiceConnectListener methods are void
            }
            instance.javaClass
                .getMethod("regServiceConnectListener", listenerClass)
                .invoke(instance, proxy)
        } catch (e: ReflectiveOperationException) {
            CarBusLog.error(
                "CarInfoProxy",
                "regServiceConnectListener failed; connect callback not registered",
                e
            )
        } catch (e: LinkageError) {
            CarBusLog.error(
                "CarInfoProxy",
                "regServiceConnectListener failed; connect callback not registered",
                e
            )
        }
    }

    /** Dynamic-proxy dispatch decision, extracted for off-device testing. */
    internal fun shouldFireConnect(methodName: String, arg0: Any?): Boolean =
        methodName == "onServiceConnectedChanged" && (arg0 as? Int) == 1

    /**
     * Resolves and caches the vendor class, its `getInstance()` delegate and
     * every [Method] handle we need. Safe to call repeatedly; only does the
     * reflective work once. Returns `true` iff the delegate is usable.
     *
     * `@Synchronized` because this `object` singleton is called from
     * multiple threads on-device (UI + bus callbacks); the one-time
     * resolution must not race. The hot per-call path ([guardedInvoke])
     * deliberately does NOT synchronize — safe publication of the resolved
     * state is provided by the `@Volatile` fields above.
     */
    @Synchronized
    private fun ensureResolved(): Boolean {
        if (resolved) return available
        resolved = true
        try {
            val clazz = Class.forName(REAL_CLASS_NAME)
            val getInstance = clazz.getMethod("getInstance")
            val instance = getInstance.invoke(null)
            if (instance == null) {
                markUnavailable(null)
                return false
            }

            initMethod = clazz.getMethod("init", Context::class.java)
            sendItemValueMethod = clazz.getMethod(
                "sendItemValue",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType
            )
            sendItemValuesMethod = clazz.getMethod(
                "sendItemValues",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                IntArray::class.java
            )
            getItemValuesMethod = clazz.getMethod(
                "getItemValues",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType
            )
            isServiceConnnectedMethod = clazz.getMethod("isServiceConnnected")

            delegate = instance
            available = true
        } catch (e: ReflectiveOperationException) {
            markUnavailable(e)
        } catch (e: LinkageError) {
            markUnavailable(e)
        }
        return available
    }

    /**
     * Invokes [method] on [delegate], catching only *per-call* invocation
     * failures — a resolved, present delegate whose call throws (e.g. a
     * transient VDBus IPC failure). This is a different failure domain from
     * resolution failures handled in [ensureResolved]: it must NOT latch
     * [available]/[resolved]/[delegate], because the SDK itself is present
     * and working — only this one call failed. Returns `null` on failure;
     * callers substitute their own per-call default. Real invocations of the
     * six vendor methods never legitimately return `null` on success (all
     * have primitive or `void` return types), so `null` is an unambiguous
     * failure sentinel here.
     *
     * Visibility is `internal` (not `private`) as a deliberate test seam:
     * the real vendor SDK is unreachable off-device, so [CarInfoProxyTest]
     * exercises this exact per-call-failure path via [forceResolvedForTest]
     * plus this function, without needing the real vendor class.
     */
    internal fun guardedInvoke(method: Method?, vararg args: Any?): Any? {
        if (method == null) return null
        return try {
            method.invoke(delegate, *args)
        } catch (e: ReflectiveOperationException) {
            logInvokeFailure(method.name, e)
            null
        } catch (e: LinkageError) {
            logInvokeFailure(method.name, e)
            null
        }
    }

    private fun logInvokeFailure(methodName: String, cause: Throwable) {
        CarBusLog.error(
            "CarInfoProxy",
            "Vendor CarInfoProxy.$methodName invocation failed; using this call's default",
            cause
        )
    }

    private fun markUnavailable(cause: Throwable?) {
        available = false
        delegate = null
        if (!loggedUnavailable) {
            loggedUnavailable = true
            CarBusLog.error(
                "CarInfoProxy",
                "Vendor CarInfoProxy SDK unavailable, falling back to no-op defaults",
                cause
            )
        }
    }

    /**
     * Test-only injection seam. The real vendor SDK class is unreachable
     * off-device (in unit tests / CI it is simply absent), so the
     * *resolution* path in [ensureResolved] cannot legitimately produce a
     * resolved delegate there. This lets [CarInfoProxyTest] force this
     * object directly into the "already resolved, SDK present" state with
     * an arbitrary delegate + `isServiceConnnected` [Method], so it can
     * exercise the *per-call* `invoke()` failure path via [guardedInvoke] without touching
     * [ensureResolved] at all. Not used by any production code path.
     */
    internal fun forceResolvedForTest(delegate: Any, isServiceConnnectedMethod: Method) {
        this.delegate = delegate
        this.isServiceConnnectedMethod = isServiceConnnectedMethod
        resolved = true
        available = true
    }

    /** Test-only accessor for [available], to assert non-latching directly. */
    internal val availableForTest: Boolean
        get() = available

    /**
     * Test-only reset of this singleton back to its unresolved initial state.
     * The Gradle test worker reuses one JVM across the whole test task,
     * so state forced via [forceResolvedForTest] would otherwise leak into
     * later tests (including other classes) that touch this object. Call from
     * `@Before` to keep each test independent of ordering.
     */
    internal fun resetForTest() {
        resolved = false
        available = false
        loggedUnavailable = false
        delegate = null
        initMethod = null
        sendItemValueMethod = null
        sendItemValuesMethod = null
        getItemValuesMethod = null
        isServiceConnnectedMethod = null
    }
}
