package net.lifeupapp.lifeup.http.service

import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.io.InputStream

class UploadStorageTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun restoreHandoffKeepsOnlyAcceptedFilesAndReportsMissingAccess() = testApplication {
        val dir = temp.newFolder()
        val received = mutableListOf<String>()
        application {
            install(ContentNegotiation) { json(CloudJson) }
            routing {
                registerUploadRoutes(cacheDir = { dir }) { file ->
                    if (file.extension == "db") throw SecurityException("Private path")
                    received += file.readText()
                }
            }
        }

        suspend fun send(name: String) = client.submitFormWithBinaryData("/data/import", formData {
            for (contents in listOf("first", "second")) {
                append("file", contents.toByteArray(), Headers.build {
                    append(HttpHeaders.ContentDisposition, "filename=\"$name\"")
                })
            }
        })

        assertEquals(HttpStatusCode.OK, send("same.zip").status)
        assertEquals(listOf("second"), received)
        val handedOff = dir.listFiles()!!.single()
        assertEquals("lfbak", handedOff.extension)
        val rejected = send("previous.db")
        assertEquals(422, rejected.status.value)
        assertFalse(rejected.bodyAsText().contains("Private path"))
        assertEquals(handedOff, dir.listFiles()!!.single())
        assertEquals("second", handedOff.readText())
        assertTrue("backup.import_legacy" in cloudCapabilities(listOf("backup.import_legacy")))
        assertFalse("backup.import_legacy" in cloudCapabilities(emptyList()))
    }

    @Test
    fun repeatedNamesAndPathsStayInSeparateCacheFiles() {
        val dir = temp.newFolder()
        val a = storeUpload(dir, "../../x.WAV", "one".byteInputStream(), false)
        val b = storeUpload(dir, "../../x.WAV", "two".byteInputStream(), false)
        val archive = storeUpload(dir, "../folder/backup.zip", "three".byteInputStream(), true)
        assertNotEquals(a, b)
        assertEquals("one", a.readText())
        assertEquals("two", b.readText())
        for (file in listOf(a, b, archive)) assertEquals(dir.canonicalFile, file.canonicalFile.parentFile)
        assertTrue(a.name.startsWith("upload-"))
        assertEquals("wav", b.extension)
        assertEquals("lfbak", archive.extension)
        assertEquals("db", storeUpload(dir, "../legacy.db", "db".byteInputStream(), true).extension)
    }

    @Test
    fun anInterruptedTransferDoesNotPublishAPartialFile() {
        val dir = temp.newFolder()
        val input = object : InputStream() {
            override fun read(): Int = throw IOException("connection lost")
        }
        try {
            storeUpload(dir, "picture.png", input, false)
            fail("expected an interrupted read")
        } catch (_: IOException) {
            assertTrue(dir.listFiles()!!.isEmpty())
        }
    }
}
