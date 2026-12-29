package net.lifeupapp.lifeup.api.content.shop

import android.database.Cursor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShopItemParsingTest {
    @Test
    fun previewAndInventoryPreserveZeroAndMissingLimitTypes() {
        val item = itemFrom(mapOf("unlist" to "1", "ownNumber" to "2", "maxPurchaseNumber" to "0"))
        assertTrue(item.unlist)
        assertEquals(2, item.ownNumber)
        assertEquals(0, item.maxPurchaseNumber)
        assertNull(item.purchaseLimitType)
        assertEquals(0, itemFrom(mapOf("purchaseLimitType" to "0")).purchaseLimitType)
    }

    @Test
    fun effects_preserveOrderNestedInfoAndIconUris() {
        val raw = """[{"type":2,"info":{"unknown":[null,true,7,{"key":"value"}]}},{"type":99,"info":{}}]"""
        for (icon in listOf("content://lifeup/icon/123", "https://example.org/icon.png")) {
            val item = itemFrom(mapOf("effects" to raw, "icon" to icon))
            assertEquals(icon, item.icon)
            assertEquals(listOf(2, 99), item.effects?.map { it.type })
            assertEquals(Json.parseToJsonElement(raw), Json.encodeToJsonElement(item.effects))
        }
        assertEquals(emptyList<ShopItemEffect>(), itemFrom(mapOf("effects" to "[]")).effects)
    }

    @Test
    fun effects_missingOrAnyMalformedEntryMakesWholeFieldUnknown() {
        assertNull(itemFrom(emptyMap()).effects)
        for (raw in listOf(null, "", "[", "null", "{}", "[{}]",
            """[{"type":"1","info":{}}]""", """[{"type":1.2,"info":{}}]""",
            """[{"type":1,"info":{}},{"type":2,"info":[]}]""")) {
            val item = itemFrom(mapOf("effects" to raw, "name" to "sword"))
            assertNull(raw, item.effects)
            assertEquals("sword", item.name)
        }
    }

    private fun itemFrom(columns: Map<String, String?>): ShopItem {
        val cursor = Proxy.newProxyInstance(Cursor::class.java.classLoader, arrayOf(Cursor::class.java)) { _, method, args ->
            when (method.name) {
                "getColumnIndex" -> columns.keys.indexOf(args!![0])
                "isNull" -> columns.values.elementAt(args!![0] as Int) == null
                "getString" -> columns.values.elementAt(args!![0] as Int)
                "getInt" -> columns.values.elementAt(args!![0] as Int)!!.toInt()
                else -> error(method.name)
            }
        } as Cursor
        return cursor.toShopItem()
    }

    @Test
    fun shopItemBuilder_shouldExposeNewProviderFields() {
        val item = ShopItem.builder {
            setId(1L)
            setName("sword")
            setTitleColorString("#FF0000")
            setActionText("Use")
            setUnlist(true)
            setDisableUse(true)
            setPurchaseLimit("[{\"type\":1,\"count\":5}]")
            setLimitScope("shop")
        }

        assertEquals("#FF0000", item.titleColorString)
        assertEquals("Use", item.actionText)
        assertTrue(item.unlist)
        assertTrue(item.disableUse)
        assertEquals("[{\"type\":1,\"count\":5}]", item.purchaseLimit)
        assertEquals("shop", item.limitScope)
    }

    @Test
    fun shopItemBuilder_shouldDefaultNewFieldsToNullOrFalse() {
        val item = ShopItem.builder {
            setId(1L)
            setName("sword")
        }

        assertNull(item.titleColorString)
        assertNull(item.actionText)
        assertFalse(item.unlist)
        assertFalse(item.disableUse)
        assertNull(item.purchaseLimit)
        assertNull(item.limitScope)
    }
}
