package com.romulomga.referenceapp.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.romulomga.referenceapp.R
import com.romulomga.referenceapp.designsystem.AppTheme
import io.github.romulomga.dskit.DSListItem
import io.github.romulomga.dskit.DSPreviews
import io.github.romulomga.dskit.DSScreen
import io.github.romulomga.dskit.DSSwitchListItem

@Composable
fun SettingsRoute(viewModel: SettingsViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SettingsScreen(state = state, onAnalyticsChange = viewModel::setAnalyticsEnabled)
}

@Composable
fun SettingsScreen(state: SettingsUiState, onAnalyticsChange: (Boolean) -> Unit) {
    DSScreen(title = stringResource(R.string.settings_title)) { padding ->
        Column(Modifier.padding(padding)) {
            DSSwitchListItem(
                headline = stringResource(R.string.settings_analytics),
                supporting = stringResource(R.string.settings_analytics_footer),
                checked = state.analyticsEnabled,
                onCheckedChange = onAnalyticsChange
            )

            DSListItem(headline = stringResource(R.string.settings_version), supporting = state.appVersion)
        }
    }
}

/** Os estados de exemplo da tela, para os previews e as capturas. */
internal object SettingsSamples {
    val on = SettingsUiState(analyticsEnabled = true, appVersion = "1.0 (1)")

    val off = on.copy(analyticsEnabled = false)
}

@DSPreviews
@Composable
private fun SettingsPreview() {
    AppTheme { SettingsScreen(SettingsSamples.on, onAnalyticsChange = {}) }
}
