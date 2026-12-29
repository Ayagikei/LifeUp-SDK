package net.lifeupapp.lifeup.api.content.records

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelDefinesApiTest {
    @Test
    fun selectsSourceOnlyForExplicitPreview() {
        val current = levelDefinesUri(null)
        assertFalse(current.contains('?'))
        assertEquals("$current?source=custom", levelDefinesUri("custom"))
        assertEquals("$current?source=builtin", levelDefinesUri("builtin"))
        assertTrue(runCatching { levelDefinesUri("custom&extra=1") }.isFailure)
    }

    @Test
    fun malformedOrMissingRowsPreserveTheLegacyEmptyList() {
        for (raw in listOf(null, "", "[", "[{}]", "null")) {
            assertEquals(emptyList<LevelDefine>(), decodeLevelRows(raw))
        }
        val valid = """[{"levelStart":1,"levelEnd":2,"perLevelExp":5,"extra":true}]"""
        assertEquals(listOf(LevelDefine(null, 1, 2, 5)), decodeLevelRows(valid))
    }

    @Test
    fun oldActiveTableAndInactivePreviewStayDistinct() {
        val old = Json.decodeFromString<LevelDefines>("""{"custom":true,"levels":[]}""")
        assertTrue(old.activeCustom)
        val saved = Json.decodeFromString<LevelDefines>("""{"custom":true,"levels":[],"activeCustom":false}""")
        assertTrue(saved.custom)
        assertFalse(saved.activeCustom)
    }
}
