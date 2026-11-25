package com.romulomga.referenceapp.feature.holidays.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.romulomga.referenceapp.feature.holidays.HolidaysRoute
import kotlinx.serialization.Serializable

/** A aba Feriados. */
@Serializable
data object HolidaysKey : NavKey

fun EntryProviderScope<NavKey>.holidaysEntries() {
    entry<HolidaysKey> { HolidaysRoute(viewModel = hiltViewModel()) }
}
