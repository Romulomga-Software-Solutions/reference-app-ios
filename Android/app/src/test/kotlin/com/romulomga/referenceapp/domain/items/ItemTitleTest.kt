package com.romulomga.referenceapp.domain.items

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemTitleTest {
    @Test
    fun theTitleIsSavedWithoutSpacesAround() {
        assertEquals("Compras", ItemTitle.normalized("  Compras \n"))
    }

    @Test
    fun anEmptyOrBlankTitleIsRefused() {
        assertFalse(ItemTitle.isValid(""))
        assertFalse(ItemTitle.isValid("   "))
    }

    @Test
    fun theLimitCountsTheTitleWithoutTheSpaces() {
        assertTrue(ItemTitle.isValid(" " + "a".repeat(ItemTitle.MAX_LENGTH) + " "))
        assertFalse(ItemTitle.isValid("a".repeat(ItemTitle.MAX_LENGTH + 1)))
    }
}
