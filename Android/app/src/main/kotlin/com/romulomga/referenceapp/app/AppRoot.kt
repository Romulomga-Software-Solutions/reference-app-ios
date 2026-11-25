package com.romulomga.referenceapp.app

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.romulomga.referenceapp.data.store.StoreLaunch
import com.romulomga.referenceapp.feature.storeopening.StoreOpeningRoute
import com.romulomga.referenceapp.feature.storerecovery.StoreRecoveryRoute
import io.github.romulomga.corekit.analytics.AnalyticsSink

/**
 * A raiz: enquanto o banco abre, a tela de abertura (um link que chega agora espera as abas); aberto, as abas; não
 * abriu, a tela de recuperação, sem rota (nada é apagado nem recriado no lugar).
 */
@Composable
fun AppRoot(launch: StoreLaunch, analytics: AnalyticsSink, link: String?, onLinkConsumed: () -> Unit) {
    when (launch) {
        StoreLaunch.Opening -> StoreOpeningRoute(viewModel = hiltViewModel())
        StoreLaunch.Ready -> MainTabs(analytics = analytics, link = link, onLinkConsumed = onLinkConsumed)
        StoreLaunch.Degraded -> StoreRecoveryRoute(viewModel = hiltViewModel())
    }
}
