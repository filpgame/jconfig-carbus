package app.jconfig.carbus.sample

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ScrollView
import android.widget.TextView
import app.jconfig.carbus.carinfo.CarBus
import app.jconfig.carbus.carinfo.CarInfoProxy
import app.jconfig.carbus.carinfo.Gear
import app.jconfig.carbus.carinfo.TelemetryController
import app.jconfig.carbus.catalog.CatalogRegistry
import app.jconfig.carbus.catalog.EventVocabulary
import app.jconfig.carbus.log.CarBusLog
import app.jconfig.carbus.log.CarBusLogger
import app.jconfig.carbus.mock.MockCarBus
import app.jconfig.carbus.mock.MockCarEventTransport
import app.jconfig.carbus.vdbus.CarEventClient
import app.jconfig.carbus.vdbus.ConnectionState

/**
 * Reads telemetry through CarInfoProxy, binds the `carlan` VDBus domain and lists the bundled
 * event catalog and vocabulary. Build with `-Pcarbus.mock=false` to talk to a real head unit.
 */
class MainActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var output: TextView
    private lateinit var telemetry: TelemetryController
    private lateinit var events: CarEventClient
    private val catalog by lazy { CatalogRegistry.loadDefault() }
    private val vocabulary by lazy { EventVocabulary.loadDefault() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CarBusLog.logger = CarBusLogger.ANDROID
        output = TextView(this).apply { setPadding(32, 32, 32, 32) }
        setContentView(ScrollView(this).apply { addView(output) })

        val bus: CarBus = if (BuildConfig.USE_MOCK) MockCarBus() else CarInfoProxy
        telemetry = TelemetryController(bus)
        telemetry.init(this)

        events = if (BuildConfig.USE_MOCK) {
            CarEventClient(MockCarEventTransport())
        } else {
            CarEventClient.create(this)
        }
        events.bindDomain(DOMAIN)

        handler.post(refresh)
    }

    override fun onDestroy() {
        handler.removeCallbacks(refresh)
        events.unbindDomain(DOMAIN)
        super.onDestroy()
    }

    private val refresh = object : Runnable {
        override fun run() {
            output.text = render()
            handler.postDelayed(this, REFRESH_MS)
        }
    }

    private fun render(): String = buildString {
        val t = telemetry.read()
        appendLine("Mode: ${if (BuildConfig.USE_MOCK) "mock" else "head unit"}")
        appendLine("CarInfo connected: ${telemetry.isConnected()}")
        appendLine("Battery SoC: ${t.batterySoc ?: "—"} %")
        appendLine("Gear: ${Gear.fromCode(t.gearCode)}")
        appendLine("Power on: ${t.powerOn ?: "—"}")
        appendLine()
        val state = events.connectionState(DOMAIN).value
        appendLine("VDBus '$DOMAIN': $state")
        appendLine()
        appendLine("Catalog: ${catalog.domains().size} domains, ${catalog.all().size} events")
        catalog.domains().forEach { domain ->
            appendLine("  $domain: ${catalog.domain(domain).size}")
        }
        appendLine(
            "Vocabulary: ${vocabulary.allBands().size} id bands, " +
                "${vocabulary.allValues().size} value constants"
        )
        if (state == ConnectionState.FAILED) {
            appendLine()
            appendLine("'$DOMAIN' is FAILED: no vendor call is made on it.")
        }
    }

    private companion object {
        const val DOMAIN = "carlan"
        const val REFRESH_MS = 1_000L
    }
}
