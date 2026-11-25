package com.romulomga.referenceapp.feature.storeopening

import com.romulomga.referenceapp.designsystem.AppScreenshotTest
import com.romulomga.referenceapp.designsystem.AppTheme
import io.github.romulomga.dskit.captureDSScreen
import org.junit.Test

class StoreOpeningScreenScreenshotTest : AppScreenshotTest() {
    @Test
    fun message() = captureDSScreen("StoreOpeningScreen_message", theme = { AppTheme(it) }) {
        StoreOpeningScreen(showsMessage = true)
    }

    @Test
    fun color() = captureDSScreen("StoreOpeningScreen_color", theme = { AppTheme(it) }) {
        StoreOpeningScreen(showsMessage = false)
    }
}
