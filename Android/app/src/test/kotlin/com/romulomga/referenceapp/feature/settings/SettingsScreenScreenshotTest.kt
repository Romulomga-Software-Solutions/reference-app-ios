package com.romulomga.referenceapp.feature.settings

import com.romulomga.referenceapp.designsystem.AppScreenshotTest
import com.romulomga.referenceapp.designsystem.AppTheme
import io.github.romulomga.dskit.captureDSScreen
import org.junit.Test

class SettingsScreenScreenshotTest : AppScreenshotTest() {
    @Test
    fun on() = captureDSScreen("SettingsScreen_on", theme = { AppTheme(it) }) {
        SettingsScreen(SettingsSamples.on, onAnalyticsChange = {})
    }

    @Test
    fun off() = captureDSScreen("SettingsScreen_off", theme = { AppTheme(it) }) {
        SettingsScreen(SettingsSamples.off, onAnalyticsChange = {})
    }
}
