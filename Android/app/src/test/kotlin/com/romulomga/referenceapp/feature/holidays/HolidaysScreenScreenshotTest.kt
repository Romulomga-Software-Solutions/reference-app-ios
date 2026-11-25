package com.romulomga.referenceapp.feature.holidays

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import com.romulomga.referenceapp.support.ScreenshotTest
import com.romulomga.referenceapp.support.screenshot
import org.junit.Test

class HolidaysScreenScreenshotTest : ScreenshotTest() {
    @Test
    fun holidays() = screenshot("HolidaysScreen_holidays") {
        HolidaysScreen(HolidaysSamples.holidays, remember { SnackbarHostState() }, {}, {}, {}, {})
    }

    @Test
    fun loading() = screenshot("HolidaysScreen_loading") {
        HolidaysScreen(HolidaysSamples.loading, remember { SnackbarHostState() }, {}, {}, {}, {})
    }

    @Test
    fun offline() = screenshot("HolidaysScreen_offline") {
        HolidaysScreen(HolidaysSamples.offline, remember { SnackbarHostState() }, {}, {}, {}, {})
    }

    @Test
    fun empty() = screenshot("HolidaysScreen_empty") {
        HolidaysScreen(HolidaysSamples.empty, remember { SnackbarHostState() }, {}, {}, {}, {})
    }
}
