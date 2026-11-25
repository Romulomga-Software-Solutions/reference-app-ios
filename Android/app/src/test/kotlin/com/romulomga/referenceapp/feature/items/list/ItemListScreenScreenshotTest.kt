package com.romulomga.referenceapp.feature.items.list

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import com.romulomga.referenceapp.designsystem.AppScreenshotTest
import com.romulomga.referenceapp.designsystem.AppTheme
import io.github.romulomga.dskit.captureDSScreen
import org.junit.Test

class ItemListScreenScreenshotTest : AppScreenshotTest() {
    @Test
    fun empty() = captureDSScreen("ItemListScreen_empty", theme = { AppTheme(it) }) {
        ItemListScreen(ItemListSamples.empty, remember { SnackbarHostState() }, onOpenItem = {}, onNewItem = {}, onDelete = {})
    }

    @Test
    fun items() = captureDSScreen("ItemListScreen_items", theme = { AppTheme(it) }) {
        ItemListScreen(ItemListSamples.items, remember { SnackbarHostState() }, onOpenItem = {}, onNewItem = {}, onDelete = {})
    }
}
