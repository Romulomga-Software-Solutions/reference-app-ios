package com.romulomga.referenceapp.feature.storeopening

import com.romulomga.referenceapp.support.ScreenshotTest
import com.romulomga.referenceapp.support.screenshot
import org.junit.Test

class StoreOpeningScreenScreenshotTest : ScreenshotTest() {
    @Test
    fun message() = screenshot("StoreOpeningScreen_message") {
        StoreOpeningScreen(showsMessage = true)
    }

    @Test
    fun color() = screenshot("StoreOpeningScreen_color") {
        StoreOpeningScreen(showsMessage = false)
    }
}
