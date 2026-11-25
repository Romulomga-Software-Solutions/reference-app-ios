package com.romulomga.referenceapp.feature.holidays

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import com.romulomga.referenceapp.designsystem.AppScreenshotTest
import com.romulomga.referenceapp.designsystem.AppTheme
import io.github.romulomga.dskit.captureDSScreen
import org.junit.Test

class HolidaysScreenScreenshotTest : AppScreenshotTest() {
    @Test
    fun holidays() = captureDSScreen("HolidaysScreen_holidays", theme = { AppTheme(it) }) {
        HolidaysScreen(HolidaysSamples.holidays, remember { SnackbarHostState() }, {}, {}, {}, {})
    }

    @Test
    fun loading() = captureDSScreen("HolidaysScreen_loading", theme = { AppTheme(it) }) {
        HolidaysScreen(HolidaysSamples.loading, remember { SnackbarHostState() }, {}, {}, {}, {})
    }

    @Test
    fun offline() = captureDSScreen("HolidaysScreen_offline", theme = { AppTheme(it) }) {
        HolidaysScreen(HolidaysSamples.offline, remember { SnackbarHostState() }, {}, {}, {}, {})
    }

    @Test
    fun empty() = captureDSScreen("HolidaysScreen_empty", theme = { AppTheme(it) }) {
        HolidaysScreen(HolidaysSamples.empty, remember { SnackbarHostState() }, {}, {}, {}, {})
    }
}
