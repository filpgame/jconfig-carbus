package app.jconfig.carbus.adas

/**
 * A small JSON reader for the Gson text the `carlan` service puts in a cabin message. The
 * library has no JSON dependency, and `org.json` is only a stub in JVM unit tests.
 *
 * Objects become [Map], arrays [List], numbers [Double], plus [String], [Boolean] and `null`.
 * Throws [IllegalArgumentException] on malformed input.
 */
internal object MiniJson {
    fun parse(text: String): Any? {
        val reader = Reader(text)
        val value = reader.value()
        reader.skipSpaces()
        require(reader.atEnd) { "trailing characters at ${reader.pos}" }
        return value
    }

    private class Reader(private val s: String) {
        var pos = 0
        val atEnd get() = pos >= s.length

        fun skipSpaces() {
            while (!atEnd && s[pos].isWhitespace()) pos++
        }

        fun value(): Any? {
            skipSpaces()
            require(!atEnd) { "unexpected end" }
            return when (val c = s[pos]) {
                '{' -> obj()
                '[' -> array()
                '"' -> string()
                't' -> literal("true", true)
                'f' -> literal("false", false)
                'n' -> literal("null", null)
                else -> if (c == '-' || c.isDigit()) number() else throw IllegalArgumentException("unexpected '$c' at $pos")
            }
        }

        private fun obj(): Map<String, Any?> {
            pos++ // {
            val map = LinkedHashMap<String, Any?>()
            skipSpaces()
            if (!atEnd && s[pos] == '}') { pos++; return map }
            while (true) {
                skipSpaces()
                require(!atEnd && s[pos] == '"') { "expected a key at $pos" }
                val key = string()
                skipSpaces()
                expect(':')
                map[key] = value()
                skipSpaces()
                require(!atEnd) { "unexpected end in object" }
                when (s[pos++]) {
                    ',' -> continue
                    '}' -> return map
                    else -> throw IllegalArgumentException("expected ',' or '}' at ${pos - 1}")
                }
            }
        }

        private fun array(): List<Any?> {
            pos++ // [
            val list = ArrayList<Any?>()
            skipSpaces()
            if (!atEnd && s[pos] == ']') { pos++; return list }
            while (true) {
                list += value()
                skipSpaces()
                require(!atEnd) { "unexpected end in array" }
                when (s[pos++]) {
                    ',' -> continue
                    ']' -> return list
                    else -> throw IllegalArgumentException("expected ',' or ']' at ${pos - 1}")
                }
            }
        }

        private fun string(): String {
            pos++ // "
            val out = StringBuilder()
            while (true) {
                require(!atEnd) { "unterminated string" }
                val c = s[pos++]
                when (c) {
                    '"' -> return out.toString()
                    '\\' -> {
                        require(!atEnd) { "unterminated escape" }
                        when (val e = s[pos++]) {
                            '"', '\\', '/' -> out.append(e)
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000C')
                            'n' -> out.append('\n')
                            'r' -> out.append('\r')
                            't' -> out.append('\t')
                            'u' -> {
                                require(pos + 4 <= s.length) { "short \\u escape" }
                                out.append(s.substring(pos, pos + 4).toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("bad escape '\\$e'")
                        }
                    }
                    else -> out.append(c)
                }
            }
        }

        private fun number(): Double {
            val start = pos
            while (!atEnd && (s[pos].isDigit() || s[pos] in "+-.eE")) pos++
            return s.substring(start, pos).toDoubleOrNull()
                ?: throw IllegalArgumentException("bad number '${s.substring(start, pos)}' at $start")
        }

        private fun literal(word: String, value: Any?): Any? {
            require(s.startsWith(word, pos)) { "expected $word at $pos" }
            pos += word.length
            return value
        }

        private fun expect(c: Char) {
            require(!atEnd && s[pos] == c) { "expected '$c' at $pos" }
            pos++
        }
    }
}
