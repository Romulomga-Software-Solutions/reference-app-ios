package com.romulomga.referenceapp.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romulomga.referenceapp.core.settings.AppSettings
import com.romulomga.referenceapp.core.settings.AppVersion
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.romulomga.corekit.analytics.AnalyticsSink
import io.github.romulomga.corekit.stateInScreen
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

data class SettingsUiState(val analyticsEnabled: Boolean, val appVersion: String)

/** Ajustes: a chave das estatísticas de uso e a versão. */
@HiltViewModel
class SettingsViewModel @Inject constructor(private val settings: AppSettings, private val analytics: AnalyticsSink, version: AppVersion) :
    ViewModel() {
    val state: StateFlow<SettingsUiState> = settings.analyticsEnabled
        .map { SettingsUiState(analyticsEnabled = it, appVersion = version.text) }
        .stateInScreen(viewModelScope, SettingsUiState(settings.analyticsEnabled.value, version.text))

    /** Guardada, e todos os destinos do analytics param ou voltam de uma vez (o `UserSwitchSink` do CoreKit). */
    fun setAnalyticsEnabled(enabled: Boolean) {
        settings.setAnalyticsEnabled(enabled)
        analytics.setCollectionEnabled(enabled)
    }
}
