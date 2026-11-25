package com.romulomga.referenceapp.app

import com.romulomga.referenceapp.feature.items.navigation.ItemEditorKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Toda tela chega ao analytics com um nome fixo, sem dado (o `ScreenReportingTests` do iOS). */
class ScreenNamesTest {
    @Test
    fun everyScreenHasItsName() {
        val keys = TopLevelDestination.keys + ItemEditorKey("0F8FAD5B-D9CB-469F-A165-70867728950E")
        val names = keys.map(::screenName)

        names.forEach { assertNotEquals(UNNAMED, it) }

        assertEquals(listOf("items", "holidays", "banks", "settings", "item_editor"), names)
        assertEquals("item_editor", screenName(ItemEditorKey()))
    }
}
