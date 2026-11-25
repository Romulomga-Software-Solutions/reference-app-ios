package com.romulomga.referenceapp.feature.settings

import com.romulomga.referenceapp.core.settings.AppVersion
import com.romulomga.referenceapp.support.MemoryAppSettings
import com.romulomga.referenceapp.support.collecting
import io.github.romulomga.corekit.testing.MainDispatcherRule
import io.github.romulomga.corekit.testing.RecordingAnalyticsSink
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun theSwitchIsSavedAndStopsEveryDestination() = runTest {
        val settings = MemoryAppSettings()
        val analytics = RecordingAnalyticsSink()
        val viewModel = SettingsViewModel(settings, analytics, AppVersion("1.0", 1))

        collecting(viewModel.state)
        viewModel.setAnalyticsEnabled(false)

        assertFalse(settings.analyticsEnabled.value)
        assertEquals(false, analytics.collectionEnabled)
        assertEquals(SettingsUiState(analyticsEnabled = false, appVersion = "1.0 (1)"), viewModel.state.value)
    }
}
