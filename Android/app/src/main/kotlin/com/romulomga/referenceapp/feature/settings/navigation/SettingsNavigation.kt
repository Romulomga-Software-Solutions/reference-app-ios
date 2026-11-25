package com.romulomga.referenceapp.feature.settings.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.romulomga.referenceapp.feature.settings.SettingsRoute
import kotlinx.serialization.Serializable

/** A aba Ajustes. */
@Serializable
data object SettingsKey : NavKey

fun EntryProviderScope<NavKey>.settingsEntries() {
    entry<SettingsKey> { SettingsRoute(viewModel = hiltViewModel()) }
}
