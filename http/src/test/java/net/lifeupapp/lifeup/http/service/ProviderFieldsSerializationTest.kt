package net.lifeupapp.lifeup.http.service

import kotlinx.serialization.json.*
import net.lifeupapp.lifeup.api.content.shop.ShopItem
import net.lifeupapp.lifeup.api.content.shop.ShopItemEffect
import net.lifeupapp.lifeup.api.content.tasks.Task
import net.lifeupapp.lifeup.api.content.tasks.TaskBackground
import net.lifeupapp.lifeup.http.vo.HttpResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ProviderFieldsSerializationTest {
    @Test
    fun effects_areStructuredAndDistinctFromUnknownAndEmpty() {
        val info = Json.parseToJsonElement("""{"nested":[false,null,1,{"value":"a"}]}""").jsonObject
        val item = ShopItem.builder {
            setIconUri("content://lifeup/icon")
            setEffects(listOf(ShopItemEffect(42, info)))
        }
        val items = listOf(item, item.copy(icon = "https://example.org/icon", effects = emptyList()), item.copy(effects = null))
        val response = CloudJson.encodeToJsonElement(HttpResponse.success(items))
        val rows = response.jsonObject.getValue("data").jsonArray
        val effect = rows[0].jsonObject.getValue("effects").jsonArray.single().jsonObject
        assertEquals(JsonPrimitive(42), effect["type"])
        assertEquals(info, effect["info"])
        assertEquals(JsonArray(emptyList()), rows[1].jsonObject["effects"])
        assertEquals(JsonNull, rows[2].jsonObject["effects"])
        assertEquals(items, CloudJson.decodeFromJsonElement<HttpResponse<List<ShopItem>>>(response).data)
        val legacy = JsonObject(rows[0].jsonObject - "effects")
        assertNull(CloudJson.decodeFromJsonElement<ShopItem>(legacy).effects)
    }

    @Test
    fun background_isAnObjectAndAbsentForHistoryAndLegacyTasks() {
        val task = Task.builder { setBackground(TaskBackground("https://example.org/bg", 0.4, true, false)) }
        val tasks = listOf(task, Task.builder { setEndTime(123L) })
        val response = CloudJson.encodeToJsonElement(HttpResponse.success(tasks))
        val rows = response.jsonObject.getValue("data").jsonArray
        assertEquals(
            Json.parseToJsonElement("""{"url":"https://example.org/bg","alpha":0.4,"enableOutline":true,"useLightRemarkTextColor":false}"""),
            rows[0].jsonObject["background"]
        )
        assertFalse("background" in rows[1].jsonObject)
        assertEquals(tasks, CloudJson.decodeFromJsonElement<HttpResponse<List<Task>>>(response).data)
    }
}
