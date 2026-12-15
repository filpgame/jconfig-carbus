package app.jconfig.carbus.catalog

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

/**
 * In-memory index of every [CarEvent]. Pure JVM, no vendor classes.
 *
 * [loadDefault] reads the bundled `catalog.tsv` (domain, id, name, direction): 700 events in 19
 * domains. The catalog lists ids and names only; what a value means, the payload keys and the
 * band of a domain's id space an event falls in are in [EventVocabulary].
 */
class CatalogRegistry {

    private val byIdMap = LinkedHashMap<Int, CarEvent>()
    private val byDomainMap = LinkedHashMap<String, MutableList<CarEvent>>()

    fun add(e: CarEvent) {
        val existing = byIdMap[e.id]
        check(existing == null) {
            "duplicate event id ${e.id} (${existing?.name} vs ${e.name})"
        }
        byIdMap[e.id] = e
        byDomainMap.getOrPut(e.domain) { mutableListOf() }.add(e)
    }

    fun byId(id: Int): CarEvent? = byIdMap[id]

    fun byName(name: String): CarEvent? = byIdMap.values.firstOrNull { it.name == name }

    fun domain(domain: String): List<CarEvent> = byDomainMap[domain] ?: emptyList()

    fun all(): Collection<CarEvent> = byIdMap.values

    fun domains(): Set<String> = byDomainMap.keys

    companion object {
        const val RESOURCE = "/carbus/catalog.tsv"

        /** Loads the bundled catalog from the classpath. */
        fun loadDefault(): CatalogRegistry {
            val input = CatalogRegistry::class.java.getResourceAsStream(RESOURCE)
                ?: error("missing resource $RESOURCE")
            return load(input)
        }

        /** Loads a catalog in the bundled TSV format: a header line, then one event per line. */
        fun load(input: InputStream): CatalogRegistry {
            val registry = CatalogRegistry()
            BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).use { reader ->
                reader.readLine()
                reader.forEachLine { line ->
                    if (line.isNotEmpty()) {
                        val c = line.split("\t")
                        registry.add(
                            CarEvent(
                                domain = c[0],
                                id = c[1].toInt(),
                                name = c[2],
                                direction = Direction.valueOf(c[3])
                            )
                        )
                    }
                }
            }
            return registry
        }
    }
}
