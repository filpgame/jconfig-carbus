package app.jconfig.carbus.catalog

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

/**
 * The vendor vocabulary that sits beside the event catalog: what a number in a payload means,
 * which keys a payload carries, and which band of a domain's id space an event falls in. Pure
 * JVM, no vendor classes.
 *
 * [CatalogRegistry] names the events and their ids; this names the values. The two are read
 * together: an id says which message it is, a value says what the message carries. The vendor
 * does not record which enumeration belongs to which event, so the values are kept per domain.
 *
 * [loadDefault] reads the bundled `values.tsv` (1266 constants in 13 domains) and `ranges.tsv`
 * (87 bands over 23 domains).
 */
class EventVocabulary {

    private val valuesByDomain = LinkedHashMap<String, MutableList<ValueConstant>>()
    private val bandsByDomain = LinkedHashMap<String, MutableList<IdBand>>()

    /** Adds one value constant to its domain. */
    fun add(value: ValueConstant) {
        valuesByDomain.getOrPut(value.domain) { mutableListOf() }.add(value)
    }

    /** Adds one id band to its domain. */
    fun add(band: IdBand) {
        bandsByDomain.getOrPut(band.domain) { mutableListOf() }.add(band)
    }

    /** The value constants of [domain], in the order they were added. */
    fun values(domain: String): List<ValueConstant> = valuesByDomain[domain].orEmpty()

    /** Every value constant, domain by domain. */
    fun allValues(): List<ValueConstant> = valuesByDomain.values.flatten()

    /** The id bands of [domain], narrowest first. */
    fun bands(domain: String): List<IdBand> = bandsByDomain[domain].orEmpty().sortedBy { it.width }

    /** Every id band, domain by domain. */
    fun allBands(): List<IdBand> = bandsByDomain.values.flatten()

    /**
     * The narrowest band of [domain] that holds [id], or null when no band covers it.
     *
     * The narrowest is the most specific one: an id inside a named band also falls in the
     * domain's whole id space ([IdBand.isWholeDomain]), which a caller that wants a label leaves
     * out.
     */
    fun band(domain: String, id: Int): IdBand? =
        bandsByDomain[domain].orEmpty().filter { it.contains(id) }.minByOrNull { it.width }

    /**
     * The name of the constant of [owner] in [domain] that stands for [number], or null when
     * there is none. Only [ValueType.INT] constants have a number.
     */
    fun nameOf(domain: String, owner: String, number: Int): String? =
        values(domain).firstOrNull { it.owner == owner && it.number == number }?.constant

    /** The payload keys of [domain]: the constant's name mapped to the key it stands for. */
    fun payloadKeys(domain: String): Map<String, String> = values(domain)
        .filter { it.isPayloadKey }
        .associate { it.constant to it.value }

    companion object {
        /** The bundled value constants: domain, owner, constant, type, value. */
        const val VALUES_RESOURCE = "/carbus/values.tsv"

        /** The bundled id bands: domain, rangeName, from, to. */
        const val RANGES_RESOURCE = "/carbus/ranges.tsv"

        /** Loads the bundled vocabulary from the classpath. */
        fun loadDefault(): EventVocabulary = resource(VALUES_RESOURCE).use { values ->
            load(values = values, ranges = resource(RANGES_RESOURCE))
        }

        /**
         * Loads a vocabulary in the bundled TSV formats: a header line, then one row per line.
         * Both streams are closed.
         */
        fun load(values: InputStream, ranges: InputStream): EventVocabulary {
            val vocabulary = EventVocabulary()
            rows(values).forEach { c ->
                vocabulary.add(
                    ValueConstant(
                        domain = c[0],
                        owner = c[1],
                        constant = c[2],
                        type = ValueType.fromCode(c[3]),
                        value = c[4]
                    )
                )
            }
            rows(ranges).forEach { c ->
                vocabulary.add(IdBand(domain = c[0], name = c[1], from = c[2].toInt(), to = c[3].toInt()))
            }
            return vocabulary
        }

        private fun resource(name: String): InputStream =
            EventVocabulary::class.java.getResourceAsStream(name) ?: error("missing resource $name")

        private fun rows(input: InputStream): List<List<String>> {
            val rows = mutableListOf<List<String>>()
            BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).use { reader ->
                reader.readLine()
                reader.forEachLine { line ->
                    if (line.isNotEmpty()) rows.add(line.split("\t"))
                }
            }
            return rows
        }
    }
}
