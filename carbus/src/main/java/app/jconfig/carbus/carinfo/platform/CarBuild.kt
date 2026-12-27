package app.jconfig.carbus.carinfo.platform

import android.os.Build

/**
 * The CarInfo family a head unit speaks. Both run the same Desay SV G7PH stack with the same
 * modules, but number the items inside each module differently and encode several values
 * differently, so an id or a command of one family can mean something else on the other.
 */
enum class CarPlatform {
    /** Jaecoo 7, Tiggo 8 and 9 and the other Chery families: the ids the `carinfo` package names. */
    T1EJ,

    /** Jetour: the S06 (T1J) and the T1H and T1N, which share its tables. Never read on a car. */
    T1J,
}

/**
 * The Jetour model a build names. All three share the [CarPlatform.T1J] tables and differ only in
 * details such as the electric range factor ([T1jSpecs.EvRange.factor]).
 */
enum class JetourModel {
    /** The Jetour S06. */
    T1J,
    T1H,
    T1N,
}

/**
 * What the firmware calls itself: [display] is `Build.DISPLAY` (`G7PH_JETOUR_T1J_PHEV_INT_SOP2_…`)
 * and [product] is `Build.PRODUCT` (`jetour_t1j`). Everything here is read from their tokens, in
 * any case. A missing token says nothing: no `_PHEV_` never means "not a PHEV".
 */
data class CarBuild(val display: String?, val product: String?) {
    /** The Jetour model [display] names, else the one [product] does; `null` on every other car. */
    val model: JetourModel?
        get() = listOfNotNull(display, product).firstNotNullOfOrNull { text ->
            JetourModel.entries.firstOrNull { text.contains(it.name, ignoreCase = true) }
        }

    /** [CarPlatform.T1J] when a Jetour [model] is named, [CarPlatform.T1EJ] otherwise. */
    val platform: CarPlatform
        get() = if (model != null) CarPlatform.T1J else CarPlatform.T1EJ

    /** Whether [display] carries the `_PHEV_` token. */
    val isPhev: Boolean
        get() = display?.contains(PHEV_TOKEN, ignoreCase = true) == true

    /** Whether [display] carries the `_INT_` token, the vendor's international builds. */
    val isInternational: Boolean
        get() = display?.contains(INTERNATIONAL_TOKEN, ignoreCase = true) == true

    companion object {
        private const val PHEV_TOKEN = "_PHEV_"
        private const val INTERNATIONAL_TOKEN = "_INT_"

        /** A build that says nothing about itself. */
        val UNKNOWN = CarBuild(display = null, product = null)

        /** The running device's build. */
        fun current(): CarBuild = CarBuild(Build.DISPLAY, Build.PRODUCT)
    }
}
