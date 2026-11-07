package app.jconfig.carbus.vdbus

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class RealBusTest {

    @Test
    fun `given int array, when classifying value, then returns int array op`() {
        val op = RealBus.classifyValue(intArrayOf(58, 200))

        assertThat(op).isInstanceOf(BundleOp.IntArrayOp::class.java)
        assertThat((op as BundleOp.IntArrayOp).value.asList())
            .isEqualTo(intArrayOf(58, 200).asList())
    }

    @Test
    fun `given int, when classifying value, then returns int op`() {
        val op = RealBus.classifyValue(42)

        assertThat(op).isInstanceOf(BundleOp.IntOp::class.java)
        assertThat((op as BundleOp.IntOp).value).isEqualTo(42)
    }

    @Test
    fun `given long, when classifying value, then returns long op`() {
        val op = RealBus.classifyValue(1_700_000_000_000L)

        assertThat(op).isInstanceOf(BundleOp.LongOp::class.java)
        assertThat((op as BundleOp.LongOp).value).isEqualTo(1_700_000_000_000L)
    }

    @Test
    fun `given boolean, when classifying value, then returns bool op`() {
        val op = RealBus.classifyValue(true)

        assertThat(op).isInstanceOf(BundleOp.BoolOp::class.java)
        assertThat((op as BundleOp.BoolOp).value).isTrue()
    }

    @Test
    fun `given float, when classifying value, then returns float op`() {
        val op = RealBus.classifyValue(1.5f)

        assertThat(op).isInstanceOf(BundleOp.FloatOp::class.java)
        assertThat((op as BundleOp.FloatOp).value).isEqualTo(1.5f)
    }

    @Test
    fun `given string, when classifying value, then returns string op`() {
        val op = RealBus.classifyValue("Felipe")

        assertThat(op).isInstanceOf(BundleOp.StringOp::class.java)
        assertThat((op as BundleOp.StringOp).value).isEqualTo("Felipe")
    }

    @Test
    fun `given unsupported type, when classifying value, then returns null`() {
        assertThat(RealBus.classifyValue(Object())).isNull()
    }

    @Test
    fun `given int array entry, when classifying payload, then preserves its key`() {
        val ops = RealBus.classify(mapOf("IntVector" to intArrayOf(58, 200)))

        assertThat(ops).hasSize(1)
        assertThat(ops[0].first).isEqualTo("IntVector")
        val op = ops[0].second
        assertThat(op).isInstanceOf(BundleOp.IntArrayOp::class.java)
        assertThat((op as BundleOp.IntArrayOp).value.asList())
            .isEqualTo(intArrayOf(58, 200).asList())
    }

    @Test
    fun `given mixed payload, when classifying, then drops unsupported entries`() {
        val ops = RealBus.classify(
            mapOf(
                "ok" to 7,
                "broken" to Object()
            )
        )

        assertThat(ops).hasSize(1)
        assertThat(ops[0].first).isEqualTo("ok")
        assertThat(ops[0].second).isInstanceOf(BundleOp.IntOp::class.java)
    }
}
