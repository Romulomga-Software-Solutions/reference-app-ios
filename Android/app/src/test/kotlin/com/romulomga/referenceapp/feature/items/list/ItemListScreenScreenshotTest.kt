package com.romulomga.referenceapp.feature.items.list

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import com.romulomga.referenceapp.support.ScreenshotTest
import com.romulomga.referenceapp.support.screenshot
import org.junit.Test

class ItemListScreenScreenshotTest : ScreenshotTest() {
    @Test
    fun empty() = screenshot("ItemListScreen_empty") {
        ItemListScreen(ItemListSamples.empty, remember { SnackbarHostState() }, onOpenItem = {}, onNewItem = {}, onDelete = {})
    }

    @Test
    fun items() = screenshot("ItemListScreen_items") {
        ItemListScreen(ItemListSamples.items, remember { SnackbarHostState() }, onOpenItem = {}, onNewItem = {}, onDelete = {})
    }
}
