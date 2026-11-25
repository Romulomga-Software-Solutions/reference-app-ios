package com.romulomga.referenceapp.feature.storeopening

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.romulomga.referenceapp.R
import com.romulomga.referenceapp.designsystem.AppTheme
import io.github.romulomga.dskit.DSLoadingState
import io.github.romulomga.dskit.DSPreviews
import io.github.romulomga.dskit.DSSpacing
import io.github.romulomga.dskit.DSTheme
import io.github.romulomga.dskit.LocalDSLoadingIndicator

/** Enquanto o banco abre: a cor do app (a do fundo do ícone), e a mensagem só quando demora. */
@Composable
fun StoreOpeningRoute(viewModel: StoreOpeningViewModel) {
    val showsMessage by viewModel.showsMessage.collectAsStateWithLifecycle()

    StoreOpeningScreen(showsMessage)
}

@Composable
fun StoreOpeningScreen(showsMessage: Boolean) {
    Box(Modifier.fillMaxSize().background(DSTheme.colors.primary), contentAlignment = Alignment.Center) {
        AnimatedVisibility(visible = showsMessage, enter = fadeIn(), exit = fadeOut()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(DSSpacing.md)) {
                // O indicador do DSKit é da cor primária, a mesma do fundo daqui: some. Na cor do texto (o `.tint(.white)` do iOS).
                val onPrimary = DSTheme.colors.onPrimary

                CompositionLocalProvider(
                    LocalDSLoadingIndicator provides { modifier, _ -> CircularProgressIndicator(modifier = modifier, color = onPrimary) }
                ) {
                    DSLoadingState()
                }

                Text(stringResource(R.string.store_opening_message), style = DSTheme.typography.bodyLarge, color = DSTheme.colors.onPrimary)
            }
        }
    }
}

@DSPreviews
@Composable
private fun StoreOpeningPreview() {
    AppTheme { StoreOpeningScreen(showsMessage = true) }
}
