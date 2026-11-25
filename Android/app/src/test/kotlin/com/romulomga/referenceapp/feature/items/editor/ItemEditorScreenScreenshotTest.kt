package com.romulomga.referenceapp.feature.items.editor

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import com.romulomga.referenceapp.support.ScreenshotTest
import com.romulomga.referenceapp.support.screenshot
import org.junit.Test

class ItemEditorScreenScreenshotTest : ScreenshotTest() {
    @Test
    fun new() = screenshot("ItemEditorScreen_new") {
        ItemEditorScreen(ItemEditorSamples.new, ItemForm(), remember { SnackbarHostState() }, {}, {}, {}, {})
    }

    @Test
    fun editing() = screenshot("ItemEditorScreen_editing") {
        ItemEditorScreen(ItemEditorSamples.editing, ItemEditorSamples.filled, remember { SnackbarHostState() }, {}, {}, {}, {})
    }

    @Test
    fun missing() = screenshot("ItemEditorScreen_missing") {
        ItemEditorScreen(ItemEditorSamples.missing, ItemForm(), remember { SnackbarHostState() }, {}, {}, {}, {})
    }
}
