package app.jconfig.carbus.carinfo

import android.os.Bundle

/** Reads raw CAR_INFO responses without the vendor scalar getter's synthetic zero fallback. */
internal class ReflectiveCarItemReader {
    private val eventClass = Class.forName("com.desaysv.ivi.vdb.event.VDEvent")
    private val busClass = Class.forName("com.desaysv.ivi.vdb.client.VDBus")
    private val eventConstructor = eventClass.getConstructor(
        Int::class.javaPrimitiveType,
        Bundle::class.java
    )
    private val getDefault = busClass.getMethod("getDefault")
    private val getOnce = busClass.getMethod("getOnce", eventClass)
    private val getPayload = eventClass.getMethod("getPayload")

    fun read(module: Int, id: Int): Int? {
        val request = Bundle().apply { putInt("CMD_ID", id) }
        val event = eventConstructor.newInstance(module, request)
        val response = getOnce.invoke(getDefault.invoke(null), event) ?: return null
        val payload = getPayload.invoke(response) as? Bundle
        return payload?.getIntArray("VALUE")?.firstOrNull()
    }
}
