package com.romulomga.referenceapp.support

import com.romulomga.referenceapp.core.settings.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MemoryAppSettings(analyticsEnabled: Boolean = true) : AppSettings {
    private val analytics = MutableStateFlow(analyticsEnabled)

    override val analyticsEnabled: StateFlow<Boolean> = analytics.asStateFlow()

    override fun setAnalyticsEnabled(enabled: Boolean) {
        analytics.value = enabled
    }
}
