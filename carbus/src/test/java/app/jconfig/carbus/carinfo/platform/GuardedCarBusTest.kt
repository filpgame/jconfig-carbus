package app.jconfig.carbus.carinfo.platform

import android.content.Context
import app.jconfig.carbus.carinfo.CarBus
import app.jconfig.carbus.carinfo.CarBusMock
import app.jconfig.carbus.carinfo.SentItem
import app.jconfig.carbus.carinfo.SentItems
import app.jconfig.carbus.log.CarBusLog
import app.jconfig.carbus.log.CarBusLogger
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test

class GuardedCarBusTest {
    private val preloaded = mapOf(CarBusMock.key(327681, 203) to 7, CarBusMock.key(327684, 14) to 3)
    private val car = CarBusMock(preloaded, mapOf(CarBusMock.key(327681, 203) to intArrayOf(7, 8)))
    private var platform = CarPlatform.T1J
    private val guard = GuardedCarBus(car.bus) { CarProfile.of(platform) }

    @AfterEach
    fun tearDown() {
        CarBusLog.logger = CarBusLogger.NONE
    }

    @Test
    fun `given the T1EJ, when writing and reading anything, then it all reaches the bus`() {
        platform = CarPlatform.T1EJ

        guard.sendItemValue(327690, 76, 8)
        guard.sendItemValues(327681, 201, intArrayOf(1, 1))

        assertThat(car.sent).containsExactly(SentItem(327690, 76, 8))
        assertThat(car.sentValues).containsExactly(SentItems(327681, 201, listOf(1, 1)))
        assertThat(guard.getItemValue(327681, 203)).isEqualTo(7)
    }

    @Test
    fun `given the T1J, when writing its own commands, then they pass`() {
        guard.sendItemValue(327690, 10, 44)
        guard.sendItemValue(327696, 124, 11)
        guard.sendItemValues(327681, 201, intArrayOf(3))

        assertThat(car.sent).containsExactly(SentItem(327690, 10, 44), SentItem(327696, 124, 11)).inOrder()
        assertThat(car.sentValues).containsExactly(SentItems(327681, 201, listOf(3)))
    }

    @Test
    fun `given the T1J, when writing T1EJ commands, then none reaches the bus`() {
        guard.sendItemValues(327681, 201, intArrayOf(1, 1))
        guard.sendItemValues(327681, 52, intArrayOf(1, 1))
        guard.sendItemValue(327681, 203, 1)
        guard.sendItemValue(327681, 204, 1)
        guard.sendItemValue(327696, 124, 6)
        guard.sendItemValue(327690, 76, 8)

        assertThat(car.sent).isEmpty()
        assertThat(car.sentValues).isEmpty()
    }

    @Test
    fun `given the T1J, when reading the seat motor, then no bus call and a failed read`() {
        assertThat(guard.getItemValue(327681, 203)).isEqualTo(0)
        assertThat(guard.getItemValueOrNull(327681, 203)).isNull()
        assertThat(guard.getItemValues(327681, 203)).isEmpty()
        assertThat(guard.getItemValueOrNull(327684, 14)).isEqualTo(3)
        verify(exactly = 0) { car.bus.getItemValue(327681, 203) }
        verify(exactly = 0) { car.bus.getItemValueOrNull(327681, 203) }
        verify(exactly = 0) { car.bus.getItemValues(327681, 203) }
    }

    @Test
    fun `given repeated refusals, when logging, then one warning per item`() {
        val logger = mockk<CarBusLogger>(relaxed = true)
        CarBusLog.logger = logger

        repeat(3) { guard.sendItemValue(327681, 204, 1) }
        guard.sendItemValue(327690, 76, 8)

        verify(exactly = 2) { logger.log(CarBusLogger.Level.WARN, "GuardedCarBus", any(), null) }
        verify(exactly = 1) {
            logger.log(
                CarBusLogger.Level.WARN,
                "GuardedCarBus",
                "blocked write platform=T1J module=327681 item=204 values=[1]",
                null
            )
        }
    }

    @Test
    fun `given the profile changes at run time, when writing, then the new one rules`() {
        guard.sendItemValue(327690, 76, 8)
        platform = CarPlatform.T1EJ
        guard.sendItemValue(327690, 76, 9)

        assertThat(car.sent).containsExactly(SentItem(327690, 76, 9))
    }

    @Test
    fun `given the connection calls, when made, then the bus gets them`() {
        val context = mockk<Context>()
        val onConnected = {}

        guard.init(context)
        guard.registerServiceConnectListener(onConnected)

        assertThat(guard.isServiceConnected()).isTrue()
        verify(exactly = 1) { car.bus.init(context) }
        verify(exactly = 1) { car.bus.registerServiceConnectListener(onConnected) }
    }

    @Test
    fun `given no profile, when the build names no Jetour, then the bus is unguarded`() {
        val bus: CarBus = GuardedCarBus(car.bus)

        bus.sendItemValue(327681, 204, 1)

        assertThat(car.sent).containsExactly(SentItem(327681, 204, 1))
    }
}
