package com.romulomga.referenceapp.feature.storerecovery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.romulomga.referenceapp.R
import com.romulomga.referenceapp.designsystem.AppIcons
import com.romulomga.referenceapp.designsystem.AppTheme
import io.github.romulomga.dskit.DSErrorState
import io.github.romulomga.dskit.DSPreviews
import io.github.romulomga.dskit.DSScreen
import io.github.romulomga.dskit.DSSpacing
import io.github.romulomga.dskit.DSTheme

/**
 * Quando o banco não abriu. Nada foi tocado: os arquivos ficam onde estavam, e a próxima abertura tenta de novo. A raiz
 * decide quando ela aparece.
 */
@Composable
fun StoreRecoveryRoute(viewModel: StoreRecoveryViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    StoreRecoveryScreen(state = state, onCheckAgain = viewModel::checkAgain)
}

@Composable
fun StoreRecoveryScreen(state: StoreRecoveryUiState, onCheckAgain: () -> Unit) {
    DSScreen { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(DSSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DSSpacing.lg, Alignment.CenterVertically)
        ) {
            DSErrorState(
                title = stringResource(R.string.recovery_title),
                message = stringResource(R.string.recovery_message),
                icon = AppIcons.StoreUnavailable,
                retryText = stringResource(R.string.recovery_check_again),
                onRetry = onCheckAgain
            )

            state.checkMessage?.let { message ->
                Text(stringResource(message), style = DSTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Os estados de exemplo da tela, para os previews e as capturas. */
internal object StoreRecoverySamples {
    val unchecked = StoreRecoveryUiState()

    val stillUnreachable = StoreRecoveryUiState(R.string.recovery_unreachable)

    val reachable = StoreRecoveryUiState(R.string.recovery_reachable)
}

@DSPreviews
@Composable
private fun StoreRecoveryPreview() {
    AppTheme { StoreRecoveryScreen(StoreRecoverySamples.stillUnreachable, onCheckAgain = {}) }
}
