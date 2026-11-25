package com.romulomga.referenceapp.feature.settings

import com.romulomga.referenceapp.support.ScreenshotTest
import com.romulomga.referenceapp.support.screenshot
import org.junit.Test

class SettingsScreenScreenshotTest : ScreenshotTest() {
    @Test
    fun on() = screenshot("SettingsScreen_on") {
        SettingsScreen(SettingsSamples.on, onAnalyticsChange = {})
    }

    @Test
    fun off() = screenshot("SettingsScreen_off") {
        SettingsScreen(SettingsSamples.off, onAnalyticsChange = {})
    }
}
