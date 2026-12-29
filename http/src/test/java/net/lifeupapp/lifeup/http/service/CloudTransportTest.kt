package net.lifeupapp.lifeup.http.service

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.netty.NettyApplicationEngine
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import net.lifeupapp.lifeup.http.vo.HttpResponse
import okhttp3.Connection
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class CloudTransportTest {
    private val diagnostics = ProviderDiagnostics()
    private val execution = ProviderExecution(log = {}, diagnostics = diagnostics)
    private val recent get() = diagnostics.snapshot(1, "test", 1).recent
    private val encoded = "content%3A%2F%2Fprovider%2Fprivate-icon"
    private val client = OkHttpClient.Builder().retryOnConnectionFailure(false).build()

    @Test fun engineTimeouts() {
        val config = NettyApplicationEngine.Configuration().apply { configureCloudNetty() }
        assertEquals(90, config.requestReadTimeoutSeconds)
        assertEquals(30, config.responseWriteTimeoutSeconds)
        assertEquals(true, config.tcpKeepAlive)
    }

    @Test fun legacyEncodedCommandWithLongNotesReachesTheProviderOnce() {
        val notes = "写完今天的阅读笔记。".repeat(80) + "\n+ & # % ?"
        val scheme = "http://api/edit_task".toHttpUrl().newBuilder()
            .addQueryParameter("id", "15")
            .addQueryParameter("notes", notes)
            .build().toString().replaceFirst("http:", "lifeup:")
        val seen = mutableListOf<String?>()
        serve({
            routing {
                get("/api/contentprovider") {
                    seen.add(call.request.queryParameters["url"])
                    call.respondText("received")
                }
            }
        }) { base ->
            val url = "$base/api/contentprovider".toHttpUrl().newBuilder()
                .addQueryParameter("url", scheme).build().toString()
            assertTrue(url.length > 4096)
            get(url).use { assertEquals(200, it.code) }
            assertEquals(listOf(scheme), seen)
        }
    }

    @Test fun unauthorizedCannotRunHandler() {
        val count = AtomicInteger()
        serve({
            installApiTokenValidation("key")
            routing { get("/side-effect") { count.incrementAndGet(); call.respondText("ok") } }
        }) { base ->
            get("$base/side-effect").use { assertEquals(401, it.code) }
            assertEquals(0, count.get())
            get("$base/side-effect?token=key").use { assertEquals(200, it.code) }
            assertEquals(1, count.get())
        }
    }

    @Test fun freshEventsAndSmallFileReuseOneConnection() {
        val connections = mutableListOf<Connection?>()
        val observer = client.newBuilder().addNetworkInterceptor {
            connections.add(it.connection()); it.proceed(it.request())
        }.build()
        val bytes = ByteArray(6490) { it.toByte() }
        val closes = AtomicInteger()
        serve({ routing {
            registerEventsRoute(execution, isFresh = { true }, cached = { true }, refresh = { error("fresh") }, eventWs = { false })
            registerFileDownloadRoute(execution) { param ->
                check(param == "content://provider/private-icon")
                OpenedFile(object : ByteArrayInputStream(bytes) { override fun close() { closes.incrementAndGet() } })
            }
            registerLaunchApiGet { error("no URL supplied") }
        } }) { base ->
            get("$base/events?limit=500", client = observer).use {
                assertEquals(200, it.code); assertNull(it.header("Cache-Control")); assertNull(it.header("ETag"))
                val page = CloudJson.parseToJsonElement(it.body!!.string()).jsonObject.getValue("data").jsonObject
                assertEquals(setOf("latestId", "events", "broadcasts", "eventWs"), page.keys)
                assertEquals("true", page.getValue("broadcasts").jsonPrimitive.content)
            }
            assertTrue(recent.isEmpty())
            val tag = get("$base/files/$encoded", client = observer).use {
                assertEquals(200, it.code); assertNull(it.header("Transfer-Encoding"))
                assertEquals(bytes.size.toString(), it.header("Content-Length"))
                assertEquals(RESOURCE_CACHE_CONTROL, it.header("Cache-Control")); assertEquals(1, closes.get())
                assertArrayEquals(bytes, it.body!!.bytes()); it.header("ETag")!!
            }
            assertEquals("\"${sha256Hex(bytes)}\"", tag)
            get("$base/api", client = observer).use { assertEquals("success", CloudJson.parseToJsonElement(it.body!!.string()).jsonObject.getValue("data").jsonPrimitive.content) }
            assertEquals(3, connections.size); assertEquals(1, connections.toSet().size)
            get("$base/files/$encoded", "If-None-Match" to tag).use {
                assertEquals(304, it.code); assertEquals(0, it.body!!.bytes().size)
            }
            assertEquals(2, closes.get()); assertEquals(2, recent.size)
            assertTrue(recent.all { it.route == "GET /files/{url}" && it.api == "files.get" })
        }
    }

    @Test fun staleEventsCoalesceWithoutBlockingNettyOrWaitingForAHeavyRead() {
        val gate = ProviderAdmission(heavyPermits = 1, waitTimeoutMs = 500)
        val entered = CountDownLatch(1); val release = CountDownLatch(1); val opened = CountDownLatch(1)
        val bothRefreshes = CountDownLatch(2)
        try {
            serve({ routing {
                registerEventsRoute(execution, gate, { false }, { error("stale") }, {
                    check(Thread.currentThread().name.contains("DefaultDispatcher-worker"))
                    bothRefreshes.countDown()
                    entered.countDown(); check(release.await(8, TimeUnit.SECONDS)); true
                }, { false })
                registerFileDownloadRoute(execution, gate) {
                    opened.countDown(); check(release.await(8, TimeUnit.SECONDS)); OpenedFile(byteArrayOf(1).inputStream())
                }
                get("/") { call.respondText("ok") }
                registerLaunchApiGet { check(Thread.currentThread().name.contains("DefaultDispatcher-worker")) }
            } }) { base ->
                val file = limitedAsync("$base/files/$encoded")
                try {
                    assertTrue(opened.await(3, TimeUnit.SECONDS))
                    val first = limitedAsync("$base/events"); assertTrue(entered.await(3, TimeUnit.SECONDS))
                    val second = limitedAsync("$base/events?limit=1")
                    val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3)
                    while (gate.waitersFor("GET /events#broadcast") != 2 && System.nanoTime() < deadline) Thread.sleep(5)
                    assertEquals(2, gate.waitersFor("GET /events#broadcast"))
                    val direct = CompletableFuture.supplyAsync { get("$base/events").use { it.code } }
                    assertTrue(bothRefreshes.await(3, TimeUnit.SECONDS))
                    get("$base/").use { assertEquals("ok", it.body!!.string()) }
                    get("$base/api?url=test").use {
                        assertEquals("success", CloudJson.parseToJsonElement(it.body!!.string()).jsonObject.getValue("data").jsonPrimitive.content)
                    }
                    release.countDown()
                    for (request in listOf(first, second, file, direct)) assertEquals(200, request.get())
                    val rows = recent.filter { it.route == "GET /events" }
                    assertEquals(3, rows.size)
                    assertTrue(rows.all { it.api == "events.broadcast_status" })
                    assertEquals(2, rows.count { it.limited })
                    assertEquals(1, rows.count { it.shared })
                } finally { release.countDown() }
            }
        } finally { gate.close() }
    }

    @Test fun fileAdmissionDoesNotShareStreams() {
        val gate = ProviderAdmission(heavyPermits = 1, waitTimeoutMs = 150)
        val opens = AtomicInteger(); val entered = CountDownLatch(1); val release = CountDownLatch(1)
        try {
            serve({ routing { registerFileDownloadRoute(execution, gate) {
                val id = opens.incrementAndGet(); entered.countDown(); check(release.await(6, TimeUnit.SECONDS))
                OpenedFile(byteArrayOf(id.toByte()).inputStream())
            } } }) { base ->
                val url = "$base/files/$encoded"
                val first = limitedAsync(url)
                try {
                    assertTrue(entered.await(3, TimeUnit.SECONDS))
                    get(url, limited).use { assertEquals(503, it.code) }; assertEquals(1, opens.get())
                } finally { release.countDown() }
                assertEquals(200, first.get()); get(url, limited).use { assertArrayEquals(byteArrayOf(2), it.body!!.bytes()) }
                assertEquals(3, recent.size); assertTrue(recent.all { it.limited && !it.shared && it.api == "files.get" })
            }
        } finally { gate.close() }
    }

    @Test fun largeBodyClosesOnCompletionAndReadFailure() {
        val bytes = ByteArray(96 * 1024) { it.toByte() }; val closed = CountDownLatch(2)
        serve({ routing { registerFileDownloadRoute(execution, inlineMaxBytes = 31) { name ->
            OpenedFile(object : ByteArrayInputStream(bytes) {
                override fun read(b: ByteArray, off: Int, len: Int): Int {
                    if (name == "broken" && pos > 32) throw IOException("read failed")
                    return super.read(b, off, len)
                }
                override fun close() { closed.countDown() }
            })
        } } }) { base ->
            get("$base/files/ok").use {
                assertEquals(200, it.code); assertEquals("chunked", it.header("Transfer-Encoding")); assertNull(it.header("ETag"))
                assertArrayEquals(bytes, it.body!!.bytes())
            }
            try { get("$base/files/broken").use { assertFalse(bytes.contentEquals(it.body!!.bytes())) } } catch (_: IOException) { }
            assertTrue(closed.await(3, TimeUnit.SECONDS))
        }
    }

    @Test fun openOrProbeFailurePrecedesSuccessHeaders() {
        val close = CountDownLatch(1)
        serve({ routing { registerFileDownloadRoute(execution) { name ->
            when (name) {
                "null" -> null
                "missing" -> throw FileNotFoundException()
                "denied" -> throw SecurityException("denied")
                else -> OpenedFile(object : ByteArrayInputStream(byteArrayOf()) {
                    override fun read(b: ByteArray, off: Int, len: Int): Int = throw IOException("probe failed")
                    override fun close() { close.countDown() }
                })
            }
        } } }) { base ->
            for ((name, code) in mapOf("null" to 404, "missing" to 404, "denied" to 403, "broken" to 500)) {
                get("$base/files/$name").use {
                    assertEquals(code, it.code); assertNull(it.header("ETag"))
                    val body = CloudJson.parseToJsonElement(it.body!!.string()).jsonObject
                    assertEquals(code.toString(), body.getValue("code").jsonPrimitive.content)
                    if (code == 404) assertEquals("File not found", body.getValue("message").jsonPrimitive.content)
                }
            }
            assertTrue(close.await(3, TimeUnit.SECONDS))
        }
    }

    private val limited = CONCURRENCY_LIMIT_HEADER to "limited"
    private fun limitedAsync(url: String) = CompletableFuture.supplyAsync { get(url, limited).use { it.body!!.bytes(); it.code } }
    private fun get(url: String, header: Pair<String, String>? = null, client: OkHttpClient = this.client): Response {
        val request = Request.Builder().url(url).apply { header?.let { header(it.first, it.second) } }.build()
        return client.newCall(request).execute()
    }

    private fun serve(routes: Application.() -> Unit, test: (String) -> Unit) {
        val server = embeddedServer(Netty, host = "127.0.0.1", port = 0, configure = {
            configureCloudNetty(); callGroupSize = 1
        }) {
            install(ContentNegotiation) { json(CloudJson) }; installResourceConditionalGet()
            install(StatusPages) { exception<Exception> { call, e ->
                call.respond(HttpStatusCode.InternalServerError, HttpResponse.error<String>(e))
            } }
            routes()
        }.start(wait = false)
        try { test("http://127.0.0.1:${runBlocking { server.resolvedConnectors().single().port }}") }
        finally { server.stop(0, 2000); client.connectionPool.evictAll() }
    }
}
