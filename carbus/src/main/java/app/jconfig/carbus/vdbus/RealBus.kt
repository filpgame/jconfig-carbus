package app.jconfig.carbus.vdbus

import android.os.Bundle
import com.desaysv.ivi.vdb.IVDBusNotify
import com.desaysv.ivi.vdb.client.VDBus
import com.desaysv.ivi.vdb.client.bind.VDServiceDef
import com.desaysv.ivi.vdb.event.VDEvent

/** VDBus-backed [Bus]. Converts the map payload to and from a `Bundle` and
 *  isolates all Android and vendor types. Exercised only on a real head unit. */
class RealBus : Bus {

    override fun bind(serviceType: String): Boolean =
        VDBus.getDefault().bindService(VDServiceDef.ServiceType.valueOf(serviceType))

    override fun set(id: Int, payload: Map<String, Any>) {
        VDBus.getDefault().set(VDEvent(id, toBundle(payload)))
    }

    override fun getOnce(id: Int): Map<String, Any>? {
        val e = VDBus.getDefault().getOnce(VDEvent(id))
        val payload = e?.payload ?: return null
        return fromBundle(payload)
    }

    override fun subscribe(id: Int, cb: EventCallback) {
        val vdb = VDBus.getDefault()
        vdb.subscribe(
            VDEvent(id),
            object : IVDBusNotify.Stub() {
                override fun onVDBusNotify(event: VDEvent) {
                    val p = event.payload
                    cb.onEvent(event.id, if (p == null) emptyMap() else fromBundle(p))
                }
            }
        )
        vdb.subscribeCommit()
    }

    companion object {
        internal fun toBundle(payload: Map<String, Any>): Bundle {
            val b = Bundle()
            for ((k, op) in classify(payload)) {
                op.writeTo(b, k)
            }
            return b
        }

        internal fun classify(payload: Map<String, Any>): List<Pair<String, BundleOp>> =
            payload.mapNotNull { (k, v) -> classifyValue(v)?.let { k to it } }

        internal fun classifyValue(value: Any): BundleOp? = when (value) {
            is IntArray -> BundleOp.IntArrayOp(value)
            is Int -> BundleOp.IntOp(value)
            is Long -> BundleOp.LongOp(value)
            is Boolean -> BundleOp.BoolOp(value)
            is Float -> BundleOp.FloatOp(value)
            is String -> BundleOp.StringOp(value)
            else -> null
        }

        private fun fromBundle(b: Bundle): Map<String, Any> {
            val m = HashMap<String, Any>()
            for (k in b.keySet()) {
                b.get(k)?.let { m[k] = it }
            }
            return m
        }
    }
}

internal sealed class BundleOp {
    abstract fun writeTo(bundle: Bundle, key: String)

    data class IntArrayOp(val value: IntArray) : BundleOp() {
        override fun writeTo(bundle: Bundle, key: String) {
            bundle.putIntArray(key, value)
        }
    }

    data class IntOp(val value: Int) : BundleOp() {
        override fun writeTo(bundle: Bundle, key: String) {
            bundle.putInt(key, value)
        }
    }

    data class LongOp(val value: Long) : BundleOp() {
        override fun writeTo(bundle: Bundle, key: String) {
            bundle.putLong(key, value)
        }
    }

    data class BoolOp(val value: Boolean) : BundleOp() {
        override fun writeTo(bundle: Bundle, key: String) {
            bundle.putBoolean(key, value)
        }
    }

    data class FloatOp(val value: Float) : BundleOp() {
        override fun writeTo(bundle: Bundle, key: String) {
            bundle.putFloat(key, value)
        }
    }

    data class StringOp(val value: String) : BundleOp() {
        override fun writeTo(bundle: Bundle, key: String) {
            bundle.putString(key, value)
        }
    }
}
