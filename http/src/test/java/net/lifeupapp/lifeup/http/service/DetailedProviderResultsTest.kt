package net.lifeupapp.lifeup.http.service

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import net.lifeupapp.lifeup.http.vo.RawQueryVo
import org.junit.Assert.*
import org.junit.Test

class DetailedProviderResultsTest {
    private val request = RawQueryVo(url = "third", urls = listOf("first", "second"), detailed = true)

    @Test
    fun aRejectedActionDoesNotEraseEarlierResults() {
        val results = detailedProviderResults(request) { action ->
            buildJsonObject { put("api_result", action != "second") }
        }.data!!
        assertEquals(listOf("returned", "failed", "returned"), results.map { it.state })
        assertEquals(listOf(0, 1, 2), results.map { it.index })
        assertEquals(listOf("first", "second", "third"), results.map { it.url })
    }

    @Test
    fun interruptPreservesReceiptsWithoutReplayingOrGuessing() {
        for (throws in listOf(true, false)) {
            val calls = mutableListOf<String>()
            val results = detailedProviderResults(request) {
                calls += it
                if (it == "first") buildJsonObject { put("id", 1) }
                else if (throws) throw IllegalStateException("provider stopped") else null
            }.data!!
            assertEquals(listOf("first", "second"), calls)
            assertEquals(listOf("returned", "unknown", "skipped"), results.map { it.state })
            assertNotNull(results.first().result)
        }
    }

    @Test(expected = CancellationException::class)
    fun cancellationStillEscapes() {
        detailedProviderResults(request) { throw CancellationException() }
    }

    @Test
    fun legacyResponseHasNoAdditionalFieldsEvenWhenDefaultsAreEncoded() {
        val json = Json { encodeDefaults = true }
        val data = contentProviderPostResults(listOf("first"), null) { null }.data!!.single()
        assertEquals("""{"url":"first","result":null}""", json.encodeToString(data))
    }
}
