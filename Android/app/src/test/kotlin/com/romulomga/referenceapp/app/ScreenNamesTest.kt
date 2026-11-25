package com.romulomga.referenceapp.app

import com.romulomga.referenceapp.feature.items.navigation.ItemEditorKey
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Toda tela chega ao analytics com um nome fixo, sem dado (o `ScreenReportingTests` do iOS). */
class ScreenNamesTest {
    @Test
    fun theScreensHaveTheirNames() {
        val keys = TopLevelDestination.keys + ItemEditorKey("0f8fad5b-d9cb-469f-a165-70867728950e")

        assertEquals(listOf("items", "holidays", "banks", "settings", "item_editor"), keys.map(::screenName))
        assertEquals("item_editor", screenName(ItemEditorKey()))
    }

    /** Uma chave nova em `navigation/` sem nome no `screenName` falha aqui, lida do código. */
    @Test
    fun everyKeyOfTheNavigationIsNamed() {
        val sources = File("src/main/kotlin/com/romulomga/referenceapp")
        val declared = sources.walkTopDown()
            .filter { it.isFile && it.path.contains("/navigation/") }
            .flatMap { Regex("""data (object|class) (\w+Key)\b""").findAll(it.readText()).map { match -> match.groupValues[2] } }
            .toSet()
        val names = sources.resolve("app/ScreenNames.kt").readText()

        assertTrue(declared.size >= 5)
        assertEquals(emptySet<String>(), declared.filterNot { Regex("""\b$it\b""").containsMatchIn(names) }.toSet())
    }
}
