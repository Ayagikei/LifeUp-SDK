package net.lifeupapp.lifeup.api.content

import net.lifeupapp.lifeup.api.content.achievements.Achievement
import net.lifeupapp.lifeup.api.content.feelings.Feelings
import net.lifeupapp.lifeup.api.content.info.Info
import net.lifeupapp.lifeup.api.content.pomodoro.PomodoroRecord
import net.lifeupapp.lifeup.api.content.records.LevelDefines
import net.lifeupapp.lifeup.api.content.records.Statistics
import net.lifeupapp.lifeup.api.content.shop.ShopItem
import net.lifeupapp.lifeup.api.content.tasks.Task
import org.junit.Assert.assertEquals
import org.junit.Test

class LegacyModelContractTest {
    @Test
    fun javaConstructorsAndCompiledKotlinCallsRemainAvailable() {
        checkModel(Achievement::class.java, 17, hasDefaults = true)
        checkModel(Feelings::class.java, 7)
        checkModel(Info::class.java, 5, hasDefaults = true)
        checkModel(PomodoroRecord::class.java, 5)
        checkModel(LevelDefines::class.java, 2)
        checkModel(Statistics::class.java, 13)
        checkModel(ShopItem::class.java, 18, hasDefaults = true)
        checkModel(Task::class.java, 30, hasDefaults = true)
    }

    private fun checkModel(model: Class<*>, fields: Int, hasDefaults: Boolean = false) {
        val types = (1..fields).map { model.getMethod("component$it").returnType }.toTypedArray()
        model.getConstructor(*types)
        if (hasDefaults) {
            val marker = Class.forName("kotlin.jvm.internal.DefaultConstructorMarker")
            model.getConstructor(*types, Integer.TYPE, marker)
        }
        model.getMethod("copy", *types)
        model.getMethod("copy\$default", model, *types, Integer.TYPE, Any::class.java)
    }

    @Test
    fun legacyCopyPreservesFieldsUnknownToTheCaller() {
        val original = Info(1, "old", 2, capabilities = listOf("new"))
        val copy = Info::class.java.getMethod(
            "copy", Integer.TYPE, String::class.java, Integer.TYPE, Integer.TYPE, String::class.java
        ).invoke(original, 1, "updated", 2, 0, "") as Info
        assertEquals(original.copy(appVersionName = "updated"), copy)
    }
}
