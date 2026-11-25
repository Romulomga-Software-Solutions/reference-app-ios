package com.romulomga.referenceapp.feature.holidays

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.romulomga.referenceapp.R
import com.romulomga.referenceapp.designsystem.AppIcons
import com.romulomga.referenceapp.designsystem.AppTheme
import com.romulomga.referenceapp.designsystem.NoticeEffect
import com.romulomga.referenceapp.designsystem.message
import com.romulomga.referenceapp.domain.holidays.Holiday
import com.romulomga.referenceapp.domain.server.ServerFailure
import io.github.romulomga.corekit.compose.effects.TrackAppearance
import io.github.romulomga.dskit.DSEmptyState
import io.github.romulomga.dskit.DSErrorState
import io.github.romulomga.dskit.DSIconButton
import io.github.romulomga.dskit.DSListItem
import io.github.romulomga.dskit.DSLoadingState
import io.github.romulomga.dskit.DSPreviews
import io.github.romulomga.dskit.DSScreen
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HolidaysRoute(viewModel: HolidaysViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    NoticeEffect(state.notice, snackbar, viewModel::noticeShown)

    TrackAppearance { viewModel.onAppear() }

    HolidaysScreen(
        state = state,
        snackbar = snackbar,
        onPreviousYear = viewModel::showPreviousYear,
        onNextYear = viewModel::showNextYear,
        onRefresh = { viewModel.refresh() },
        onRetry = { viewModel.retry() }
    )
}

@Composable
fun HolidaysScreen(
    state: HolidaysUiState,
    snackbar: SnackbarHostState,
    onPreviousYear: () -> Unit,
    onNextYear: () -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit
) {
    DSScreen(
        title = stringResource(R.string.holidays_title, state.year.toString()),
        snackbarHostState = snackbar,
        isRefreshing = state.isRetrying && state.content is HolidaysContent.Holidays,
        onRefresh = onRefresh.takeIf { state.content is HolidaysContent.Holidays },
        actions = {
            DSIconButton(
                icon = AppIcons.Previous,
                contentDescription = stringResource(R.string.holidays_previous_year),
                onClick = onPreviousYear
            )

            DSIconButton(icon = AppIcons.Next, contentDescription = stringResource(R.string.holidays_next_year), onClick = onNextYear)
        }
    ) { padding ->
        when (val content = state.content) {
            HolidaysContent.NotRead -> Unit

            HolidaysContent.Loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                DSLoadingState()
            }

            is HolidaysContent.Failed -> DSErrorState(
                title = stringResource(R.string.holidays_unavailable),
                message = stringResource(content.failure.message),
                icon = AppIcons.Offline,
                retryEnabled = !state.isRetrying,
                onRetry = onRetry,
                modifier = Modifier.padding(padding)
            )

            HolidaysContent.Empty -> DSEmptyState(
                icon = AppIcons.NoHolidays,
                title = stringResource(R.string.holidays_empty_title),
                message = stringResource(R.string.holidays_empty_message),
                modifier = Modifier.padding(padding)
            )

            is HolidaysContent.Holidays -> LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
                items(content.holidays, key = Holiday::id) { holiday ->
                    DSListItem(headline = holiday.name, supporting = holiday.date.format(DAY))
                }
            }
        }
    }
}

/** "quarta-feira, 21 de abril": o dia como o iOS mostra (`weekday(.wide).day().month(.wide)`). */
private val DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR"))

/** Os estados de exemplo da tela, para os previews e as capturas. */
internal object HolidaysSamples {
    val holidays = HolidaysUiState(
        year = 2026,
        content = HolidaysContent.Holidays(
            listOf(
                Holiday(LocalDate.of(2026, 1, 1), "Confraternização mundial", Holiday.Kind.NATIONAL),
                Holiday(LocalDate.of(2026, 4, 21), "Tiradentes", Holiday.Kind.NATIONAL),
                Holiday(LocalDate.of(2026, 12, 25), "Natal", Holiday.Kind.NATIONAL)
            )
        )
    )

    val loading = HolidaysUiState(year = 2026, content = HolidaysContent.Loading)

    val offline = HolidaysUiState(year = 2026, content = HolidaysContent.Failed(ServerFailure.OFFLINE))

    val empty = HolidaysUiState(year = 2026, content = HolidaysContent.Empty)
}

@DSPreviews
@Composable
private fun HolidaysPreview() {
    AppTheme { HolidaysScreen(HolidaysSamples.holidays, remember { SnackbarHostState() }, {}, {}, {}, {}) }
}

@DSPreviews
@Composable
private fun HolidaysOfflinePreview() {
    AppTheme { HolidaysScreen(HolidaysSamples.offline, remember { SnackbarHostState() }, {}, {}, {}, {}) }
}
