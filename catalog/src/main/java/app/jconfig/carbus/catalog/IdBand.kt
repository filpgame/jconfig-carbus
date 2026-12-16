package app.jconfig.carbus.catalog

/**
 * One band of a domain's event id space.
 *
 * Every vendor event class marks the start and the end of each functional group inside its
 * domain with a `MIN_<name>` / `MAX_<name>` pair, so an id the catalog does not name can still
 * be placed: the band it falls in says what kind of message it is.
 *
 * @property domain the VDBus domain the band belongs to.
 * @property name the vendor's name for the band, empty for the domain's whole id space. `EXTRA`
 *   is the reserved band that runs from `EXTRA_MIN` to the domain's end.
 * @property from the first id of the band.
 * @property to the last id of the band.
 */
data class IdBand(val domain: String, val name: String, val from: Int, val to: Int) {

    /** True when [id] falls inside the band. */
    fun contains(id: Int): Boolean = id in from..to

    /** How many ids the band covers. */
    val width: Int get() = to - from + 1

    /** True for the band that covers the domain's whole id space, which has no name. */
    val isWholeDomain: Boolean get() = name.isEmpty()
}
