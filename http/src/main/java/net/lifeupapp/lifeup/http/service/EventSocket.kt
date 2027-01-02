package net.lifeupapp.lifeup.http.service

import io.ktor.server.application.call
import io.ktor.server.routing.Route
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Only buffer a wake-up. The existing event buffer owns ordering, replay and retention. */
internal suspend fun sendEvents(
    after: Long,
    latest: () -> Long,
    since: (Long) -> List<CloudEvent>,
    listen: ((CloudEvent) -> Unit) -> Unit,
    unlisten: ((CloudEvent) -> Unit) -> Unit,
    send: suspend (CloudEvent) -> Unit,
) {
    val changes = Channel<Unit>(Channel.CONFLATED)
    val listener: (CloudEvent) -> Unit = { changes.trySend(Unit) }
    listen(listener)
    try {
        var cursor = after.takeIf { it in 0..latest() } ?: 0L
        changes.trySend(Unit)
        for (ignored in changes) {
            for (event in since(cursor)) {
                send(event)
                cursor = event.id
            }
        }
    } finally {
        unlisten(listener)
        changes.close()
    }
}

internal fun Route.registerEventSocket(keepAwake: () -> Unit) {
    webSocket("/events") {
        keepAwake()
        val after = call.request.queryParameters["after"]?.toLongOrNull() ?: 0L
        val sender = launch {
            sendEvents(after, { EventHub.latestId }, { EventHub.since(it) }, EventHub::addListener, EventHub::removeListener) {
                send(Frame.Text(Json.encodeToString(it)))
            }
        }
        val heartbeat = launch {
            while (isActive) {
                delay(30_000)
                send(Frame.Ping(ByteArray(0)))
                keepAwake()
            }
        }
        try {
            // This is a push-only endpoint. Observe peer close even when no events are arriving.
            for (frame in incoming) if (frame is Frame.Close) break
        } finally {
            sender.cancel()
            heartbeat.cancel()
        }
    }
}
