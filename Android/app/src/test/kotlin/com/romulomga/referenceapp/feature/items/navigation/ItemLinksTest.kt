package com.romulomga.referenceapp.feature.items.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** As URLs que viram rota, e as que não viram (o `DestinationTests` do iOS). */
class ItemLinksTest {
    @Test
    fun anItemLinkOpensItsEditor() {
        val id = "0F8FAD5B-D9CB-469F-A165-70867728950E"

        // O iOS escreve o UUID em maiúsculas; o banco grava em minúsculas.
        assertEquals(ItemEditorKey(id.lowercase()), ItemLinks.keyFor("referenceapp://item/$id"))
        assertEquals(ItemEditorKey(), ItemLinks.keyFor("referenceapp://item/new"))
    }

    @Test
    fun anythingElseIsNoRoute() {
        assertNull(ItemLinks.keyFor("referenceapp://item/not-an-id"))
        assertNull(ItemLinks.keyFor("referenceapp://bank/001"))
        assertNull(ItemLinks.keyFor("https://item/new"))
        assertNull(ItemLinks.keyFor("not a url"))
    }
}
