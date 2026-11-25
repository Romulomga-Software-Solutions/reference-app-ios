package com.romulomga.referenceapp.feature.items.editor

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import com.romulomga.referenceapp.designsystem.AppScreenshotTest
import com.romulomga.referenceapp.designsystem.AppTheme
import io.github.romulomga.dskit.captureDSScreen
import org.junit.Test

class ItemEditorScreenScreenshotTest : AppScreenshotTest() {
    @Test
    fun new() = captureDSScreen("ItemEditorScreen_new", theme = { AppTheme(it) }) {
        ItemEditorScreen(ItemEditorSamples.new, ItemForm(), remember { SnackbarHostState() }, {}, {}, {}, {})
    }

    @Test
    fun editing() = captureDSScreen("ItemEditorScreen_editing", theme = { AppTheme(it) }) {
        ItemEditorScreen(ItemEditorSamples.editing, ItemEditorSamples.filled, remember { SnackbarHostState() }, {}, {}, {}, {})
    }

    @Test
    fun missing() = captureDSScreen("ItemEditorScreen_missing", theme = { AppTheme(it) }) {
        ItemEditorScreen(ItemEditorSamples.missing, ItemForm(), remember { SnackbarHostState() }, {}, {}, {}, {})
    }
}
