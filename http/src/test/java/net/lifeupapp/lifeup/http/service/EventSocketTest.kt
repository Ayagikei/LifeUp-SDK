package net.lifeupapp.lifeup.http.service

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

class EventSocketTest {
    @Test
    fun eventsDuringReplayAreOrderedAndClosingDetachesTheListener() = runBlocking {
        val buffer = EventBuffer()
        buffer.add("one", emptyMap())
        buffer.add("two", emptyMap())
        var listener: ((CloudEvent) -> Unit)? = null
        val seen = mutableListOf<Long>()
        val complete = CompletableDeferred<Unit>()
        val job = launch {
            sendEvents(99, { buffer.latestId }, { buffer.since(it) }, { listener = it }, {
                assertSame(listener, it)
                listener = null
            }) { event ->
                seen.add(event.id)
                if (event.id == 1L) {
                    listener!!(buffer.add("three", emptyMap()))
                    listener!!(buffer.add("four", emptyMap()))
                    listener!!(event)
                }
                if (event.id == 4L) complete.complete(Unit)
            }
        }
        withTimeout(5000) { complete.await() }
        job.cancelAndJoin()
        assertNull(listener)
        assertEquals(listOf(1L, 2L, 3L, 4L), seen)
    }
}
