package app.jconfig.carbus.carinfo

import app.jconfig.carbus.mock.MockCarBus
import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class TelemetryControllerTest {
    @Test
    fun `ranges decode as two byte big endian`() {
        val bus = MockCarBus().apply {
            sendItemValues(TelemetryIds.MODULE_READONLY, TelemetryIds.ITEM_RANGE_KM, intArrayOf(0x02, 0x2A))
            sendItemValues(TelemetryIds.MODULE_ENERGY, TelemetryIds.ITEM_ELECTRIC_RANGE_KM, intArrayOf(0, 58))
        }
        val t = TelemetryController(bus).read()
        assertThat(t.rangeKm).isEqualTo(554)
        assertThat(t.electricRangeKm).isEqualTo(58)
    }

    @Test
    fun `range sentinels and short arrays read as unavailable`() {
        val bus = MockCarBus().apply {
            sendItemValues(TelemetryIds.MODULE_READONLY, TelemetryIds.ITEM_RANGE_KM, intArrayOf(0xF0, 0x00))
            sendItemValues(TelemetryIds.MODULE_ENERGY, TelemetryIds.ITEM_ELECTRIC_RANGE_KM, intArrayOf(0x03, 0xFF))
        }
        val t = TelemetryController(bus).read()
        assertThat(t.rangeKm).isNull()
        assertThat(t.electricRangeKm).isNull()
        assertThat(TelemetryController(MockCarBus()).read().rangeKm).isNull()
    }

    @Test
    fun `given the T1EJ items, when reading, then every field comes from its own`() {
        val car = CarBusMock(
            preloaded = mapOf(
                CarBusMock.key(327682, 10) to 87,
                CarBusMock.key(327682, 25) to 100,
                CarBusMock.key(327684, 26) to 4,
                CarBusMock.key(327684, 13) to 4,
                CarBusMock.key(327682, 4) to 2
            ),
            preloadedArrays = mapOf(
                CarBusMock.key(327684, 72) to intArrayOf(2, 202),
                CarBusMock.key(327682, 42) to intArrayOf(0, 44)
            )
        )

        assertThat(TelemetryController(car.bus).read()).isEqualTo(
            Telemetry(
                batterySoc = 87,
                batteryHealth = 100,
                gearCode = 4,
                rangeKm = 714,
                electricRangeKm = 44,
                powerOn = true,
                driveMode = 2
            )
        )
    }
}
