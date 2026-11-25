package com.romulomga.referenceapp.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.romulomga.referenceapp.feature.banks.navigation.banksEntries
import com.romulomga.referenceapp.feature.holidays.navigation.holidaysEntries
import com.romulomga.referenceapp.feature.items.navigation.ItemLinks
import com.romulomga.referenceapp.feature.items.navigation.ItemListKey
import com.romulomga.referenceapp.feature.items.navigation.itemsEntries
import com.romulomga.referenceapp.feature.settings.navigation.settingsEntries
import com.romulomga.referenceapp.feature.tabbadges.TabBadgesViewModel
import io.github.romulomga.corekit.analytics.AnalyticsSink
import io.github.romulomga.corekit.compose.navigation.Navigator
import io.github.romulomga.corekit.compose.navigation.rememberNavigationState
import io.github.romulomga.corekit.compose.navigation.toEntries
import io.github.romulomga.dskit.DSNavigationItem
import io.github.romulomga.dskit.DSNavigationScaffold

/**
 * A casca das abas: navegação, não tela (sem regra, sem dado seu). O `Navigator` do CoreKit tem a pilha de cada aba e a
 * seleção; cada feature registra as suas entradas. Os números nas abas são da `TabBadgesViewModel`: a casca só os
 * desenha. As telas chegam ao analytics por aqui, pelo nome de cada chave.
 */
@Composable
fun MainTabs(analytics: AnalyticsSink, link: String?, onLinkConsumed: () -> Unit, badges: TabBadgesViewModel = hiltViewModel()) {
    val navigationState = rememberNavigationState(startKey = ItemListKey, topLevelKeys = TopLevelDestination.keys)
    val navigator = remember(navigationState) { Navigator(navigationState) }
    val entries = remember(navigator) {
        entryProvider {
            itemsEntries(navigator)
            holidaysEntries()
            banksEntries()
            settingsEntries()
        }
    }

    val itemCount by badges.items.collectAsStateWithLifecycle()
    val selection = TopLevelDestination.of(navigationState.topLevelKey)
    val items = TopLevelDestination.entries.map { destination ->
        val badge = if (destination == TopLevelDestination.ITEMS && itemCount > 0) itemCount else null

        DSNavigationItem(destination, stringResource(destination.label), destination.icon, badgeCount = badge)
    }

    DSNavigationScaffold(
        items = items,
        selection = selection,
        onSelectionChange = { destination ->
            if (destination == selection) navigator.popToRoot() else navigator.navigateToTopLevel(destination.key)
        }
    ) {
        NavDisplay(entries = navigationState.toEntries(entries), onBack = navigator::goBack)
    }

    LaunchedEffect(navigator) {
        snapshotFlow { navigator.currentKey }.collect { key -> analytics.screen(screenName(key)) }
    }

    // O link que chegou (também o que esperou a abertura do banco): abre na aba dele, sobre a raiz.
    LaunchedEffect(link) {
        val key = link?.let(ItemLinks::keyFor)

        if (key != null) {
            navigator.navigateToTopLevel(ItemListKey)
            navigator.popToRoot()
            navigator.navigate(key)
        }

        if (link != null) onLinkConsumed()
    }
}
