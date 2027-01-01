package net.lifeupapp.lifeup.http.service

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import net.lifeupapp.lifeup.api.exception.ContentProviderException
import net.lifeupapp.lifeup.api.exception.NullCursorException
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CancellationException
import java.util.concurrent.atomic.AtomicInteger

class LifeUpStatusRouteTest {
    @Test fun onlyNullCursorWithAcquiredProviderSuggestsCheckingPermission() {
        assertEquals(LifeUpStatus.READY, classifyInfo(Result.success(42)))
        assertEquals(LifeUpStatus.CHECK_AUTHORIZATION, classifyInfo(Result.failure(NullCursorException())))
        assertEquals(LifeUpStatus.UNKNOWN, classifyInfo(Result.success(0)))
        assertEquals(LifeUpStatus.UNKNOWN, classifyInfo(Result.failure(ContentProviderException("503"))))
        assertEquals(LifeUpStatus.UNKNOWN, classifyInfo(Result.failure(IllegalAccessException())))
        assertThrows(CancellationException::class.java) { classifyInfo(Result.failure(CancellationException())) }
    }

    @Test fun requiresConfiguredTokenAndReturnsOnlyTheCurrentStatus() = testApplication {
        val calls = AtomicInteger()
        val values = LifeUpStatus.values()
        application {
            install(ContentNegotiation) { json() }
            installApiTokenValidation("test-only")
            routing { registerLifeUpStatusRoute { values[calls.getAndIncrement()] } }
        }
        assertEquals(HttpStatusCode.Unauthorized, client.get("/lifeup_status").status)
        assertEquals(0, calls.get())
        val statuses = values.map {
            val reply = client.get("/lifeup_status") { header(HttpHeaders.Authorization, "test-only") }
            assertEquals(HttpStatusCode.OK, reply.status)
            assertEquals("no-store", reply.headers[HttpHeaders.CacheControl])
            assertNull(reply.headers[HttpHeaders.ETag])
            val envelope = Json.parseToJsonElement(reply.bodyAsText()).jsonObject
            assertEquals("200", envelope.getValue("code").jsonPrimitive.content)
            val data = envelope.getValue("data").jsonObject
            assertEquals(setOf("status"), data.keys)
            data.getValue("status").jsonPrimitive.content
        }
        assertEquals(setOf("ready", "check_authorization", "not_running", "not_installed", "unknown"), statuses.toSet())
    }
}
