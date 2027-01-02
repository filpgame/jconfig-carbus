package app.jconfig.carbus.adas

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class MiniJsonTest {
    @Test
    fun `reads objects, arrays, numbers, strings and literals`() {
        val value = MiniJson.parse(
            """ { "a": [1, -2.5, 3e2], "b": "x\"y\u0041", "c": true, "d": false, "e": null, "f": {} } """
        ) as Map<*, *>
        assertThat(value["a"]).isEqualTo(listOf(1.0, -2.5, 300.0))
        assertThat(value["b"]).isEqualTo("x\"yA")
        assertThat(value["c"]).isEqualTo(true)
        assertThat(value["d"]).isEqualTo(false)
        assertThat(value.containsKey("e")).isTrue()
        assertThat(value["e"]).isNull()
        assertThat(value["f"]).isEqualTo(emptyMap<String, Any?>())
    }

    @Test
    fun `rejects malformed input`() {
        for (bad in listOf("", "{", "[1,", "{\"a\" 1}", "{\"a\":1}x", "tru", "\"open")) {
            assertThrows<IllegalArgumentException>(bad) { MiniJson.parse(bad) }
        }
    }
}
