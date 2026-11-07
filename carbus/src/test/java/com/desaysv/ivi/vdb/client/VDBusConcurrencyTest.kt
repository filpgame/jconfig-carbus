package com.desaysv.ivi.vdb.client

import com.desaysv.ivi.vdb.client.bind.VDRouter
import com.desaysv.ivi.vdb.event.VDEvent
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.jupiter.api.Test

class VDBusConcurrencyTest {

    @Test
    fun `given 100 parallel calls, when using facade, then all reach router`() {
        val router = mockk<VDRouter>()
        val bus = VDBus(router)
        val executor = Executors.newFixedThreadPool(10)
        val start = CountDownLatch(1)
        val setIds = ConcurrentHashMap.newKeySet<Int>()
        val getIds = ConcurrentHashMap.newKeySet<Int>()
        every { router.set(any(), 0) } answers {
            setIds += firstArg<VDEvent>().id
        }
        every { router.getOnce(any()) } answers {
            getIds += firstArg<VDEvent>().id
            null
        }

        try {
            val futures = (0 until 100).map { id ->
                executor.submit {
                    start.await()
                    if (id % 2 == 0) {
                        bus.set(VDEvent(721696 + id))
                    } else {
                        bus.getOnce(VDEvent(721696 + id))
                    }
                }
            }

            start.countDown()
            futures.forEach { it.get(10, TimeUnit.SECONDS) }
            executor.shutdown()

            assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue()
            verify(exactly = 50) { router.set(any(), 0) }
            verify(exactly = 50) { router.getOnce(any()) }
            assertThat(setIds).containsExactlyElementsIn((0 until 100 step 2).map { 721696 + it })
            assertThat(getIds).containsExactlyElementsIn((1 until 100 step 2).map { 721696 + it })
        } finally {
            executor.shutdownNow()
        }
    }
}
