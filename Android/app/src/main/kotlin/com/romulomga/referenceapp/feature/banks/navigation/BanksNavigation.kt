package com.romulomga.referenceapp.feature.banks.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.romulomga.referenceapp.feature.banks.BanksRoute
import kotlinx.serialization.Serializable

/** A aba Bancos. */
@Serializable
data object BanksKey : NavKey

fun EntryProviderScope<NavKey>.banksEntries() {
    entry<BanksKey> { BanksRoute(viewModel = hiltViewModel()) }
}
