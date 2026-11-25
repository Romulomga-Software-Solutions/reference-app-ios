package com.romulomga.referenceapp.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.romulomga.referenceapp.feature.banks.navigation.banksEntries
import com.romulomga.referenceapp.feature.holidays.navigation.holidaysEntries
import com.romulomga.referenceapp.feature.items.navigation.ItemListKey
import com.romulomga.referenceapp.feature.items.navigation.itemsEntries
import com.romulomga.referenceapp.feature.settings.navigation.settingsEntries
import com.romulomga.referenceapp.feature.tabbadges.TabBadgesViewModel
import io.github.romulomga.corekit.compose.navigation.Navigator
import io.github.romulomga.corekit.compose.navigation.ReceiveDeepLinks
import io.github.romulomga.corekit.compose.navigation.ReportVisibleRoute
import io.github.romulomga.corekit.compose.navigation.rememberNavigationState
import io.github.romulomga.corekit.compose.navigation.toEntries
import io.github.romulomga.corekit.navigation.DeepLinkInbox
import io.github.romulomga.dskit.DSNavigationItem
import io.github.romulomga.dskit.DSNavigationScaffold

/**
 * A casca das abas: navegação, não tela (sem regra, sem dado seu). O `Navigator` do CoreKit tem a pilha de cada aba e a
 * seleção; cada feature registra as suas entradas. Os números nas abas são da `TabBadgesViewModel`: a casca só os
 * desenha. A tela à vista vai ao `NavigationDiagnostics` por aqui (`ReportVisibleRoute`), pelo nome de cada chave.
 */
@Composable
fun MainTabs(links: DeepLinkInbox<NavKey>, badges: TabBadgesViewModel = hiltViewModel()) {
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

    ReportVisibleRoute(navigator) { key -> screenName(key) }

    // O link que chegou (também o que esperou a abertura do banco) abre uma vez, na aba da chave (`NavigableKey`).
    ReceiveDeepLinks(links) { key -> navigator.open(key) }
}
