package app.jconfig.carbus.vdbus

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.flow.MutableStateFlow

fun transportMock(bus: Bus, state: ConnectionState = ConnectionState.CONNECTED): CarEventTransport =
    mockk {
        every { bindDomain(any()) } just runs
        every { unbindDomain(any()) } just runs
        every { connectionState(any()) } returns MutableStateFlow(state)
        every { getOnce(any()) } answers { bus.getOnce(firstArg()) }
        every { set(any(), any()) } answers { bus.set(firstArg(), secondArg()) }
        every { subscribe(any(), any()) } answers { bus.subscribe(firstArg(), secondArg()) }
    }
