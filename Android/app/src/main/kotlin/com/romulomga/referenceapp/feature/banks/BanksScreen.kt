package com.romulomga.referenceapp.feature.banks

import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.text.RelativeDateTimeFormatter.RelativeUnit
import android.icu.util.ULocale
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import com.romulomga.referenceapp.domain.banks.Bank
import com.romulomga.referenceapp.domain.server.ServerFailure
import io.github.romulomga.corekit.compose.effects.TrackAppearance
import io.github.romulomga.dskit.DSEmptyState
import io.github.romulomga.dskit.DSErrorState
import io.github.romulomga.dskit.DSListItem
import io.github.romulomga.dskit.DSLoadingState
import io.github.romulomga.dskit.DSPreviews
import io.github.romulomga.dskit.DSScreen
import io.github.romulomga.dskit.DSSpacing
import io.github.romulomga.dskit.DSTextField
import io.github.romulomga.dskit.DSTheme
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun BanksRoute(viewModel: BanksViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    NoticeEffect(state.notice, snackbar, viewModel::noticeShown)

    TrackAppearance { viewModel.onAppear() }

    BanksScreen(
        state = state,
        query = query,
        snackbar = snackbar,
        onQueryChange = viewModel::search,
        onRefresh = { viewModel.refresh() },
        onRetry = { viewModel.retry() }
    )
}

@Composable
fun BanksScreen(
    state: BanksUiState,
    query: String,
    snackbar: SnackbarHostState,
    onQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit
) {
    DSScreen(
        title = stringResource(R.string.banks_title),
        snackbarHostState = snackbar,
        isRefreshing = state.isRetrying && state.content is BanksContent.Banks,
        onRefresh = onRefresh.takeIf { state.content is BanksContent.Banks || state.content == BanksContent.NoMatch }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.content is BanksContent.Banks || state.content == BanksContent.NoMatch) {
                DSTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = stringResource(R.string.banks_search),
                    leadingIcon = AppIcons.Search,
                    clearable = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = DSSpacing.lg, vertical = DSSpacing.sm)
                )
            }

            BanksContentView(state, onRetry)
        }
    }
}

@Composable
private fun BanksContentView(state: BanksUiState, onRetry: () -> Unit) {
    when (val content = state.content) {
        BanksContent.NotRead -> Unit

        BanksContent.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            DSLoadingState()
        }

        BanksContent.NeedsConnection -> DSErrorState(
            title = stringResource(R.string.banks_unavailable),
            message = stringResource(R.string.banks_needs_connection),
            icon = AppIcons.Offline,
            retryEnabled = !state.isRetrying,
            onRetry = onRetry
        )

        is BanksContent.Unavailable -> DSErrorState(
            title = stringResource(R.string.banks_unavailable),
            message = stringResource(content.failure.message),
            icon = AppIcons.Offline,
            retryEnabled = !state.isRetrying,
            onRetry = onRetry
        )

        BanksContent.NoMatch -> DSEmptyState(
            icon = AppIcons.Search,
            title = stringResource(R.string.banks_no_match_title),
            message = stringResource(R.string.banks_no_match_message)
        )

        is BanksContent.Banks -> LazyColumn(Modifier.fillMaxSize()) {
            items(content.banks, key = Bank::id) { bank -> BankRow(bank) }

            state.statusLine?.let { line ->
                item(key = STATUS_KEY) {
                    Text(
                        text = statusText(line),
                        style = DSTheme.typography.bodySmall,
                        color = DSTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(DSSpacing.lg)
                    )
                }
            }
        }
    }
}

@Composable
private fun BankRow(bank: Bank) {
    DSListItem(
        headline = bank.name,
        overline = bank.formattedCode ?: stringResource(R.string.banks_no_code),
        supporting = bank.fullName.takeIf { it != bank.name }
    )
}

@Composable
private fun statusText(line: BanksStatusLine): String = when (line) {
    BanksStatusLine.Syncing -> stringResource(R.string.banks_status_syncing)
    is BanksStatusLine.Offline -> stringResource(R.string.banks_status_offline, line.day.format(DAY))
    is BanksStatusLine.ServerFailed -> stringResource(R.string.banks_status_server, line.day.format(DAY))
    is BanksStatusLine.Updated -> stringResource(R.string.banks_status_updated, relative(line.syncedAt, line.now))
}

/**
 * "há 3 horas", em português em qualquer aparelho: o `DateUtils` seguia a língua do aparelho e escrevia "Atualizado 3
 * hours ago" num app que é só pt-BR (o `RelativeDateTimeFormatter` do iOS fala a língua do app). Resolução de minuto.
 */
private fun relative(syncedAt: Instant, now: Instant): String {
    val minutes = Duration.between(syncedAt, now).toMinutes()

    return when {
        minutes < 1 -> RELATIVE.format(Direction.PLAIN, AbsoluteUnit.NOW)
        minutes < 60 -> RELATIVE.format(minutes.toDouble(), Direction.LAST, RelativeUnit.MINUTES)
        minutes < 24 * 60 -> RELATIVE.format((minutes / 60).toDouble(), Direction.LAST, RelativeUnit.HOURS)
        else -> RELATIVE.format((minutes / (24 * 60)).toDouble(), Direction.LAST, RelativeUnit.DAYS)
    }
}

private val RELATIVE: RelativeDateTimeFormatter = RelativeDateTimeFormatter.getInstance(ULocale.forLanguageTag("pt-BR"))

/** "15/11", como o iOS (`day().month(.twoDigits)`). */
private val DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")

private const val STATUS_KEY = "status"

/** Os estados de exemplo da tela, para os previews e as capturas. */
internal object BanksSamples {
    private val now = Instant.parse("2026-11-25T15:00:00Z")

    val banks = BanksUiState(
        content = BanksContent.Banks(
            listOf(
                Bank("00000000", 1, "BCO DO BRASIL S.A.", "Banco do Brasil S.A."),
                Bank("00360305", 104, "CAIXA ECONOMICA FEDERAL", "Caixa Econômica Federal"),
                Bank("18236120", 260, "NU PAGAMENTOS - IP", "Nu Pagamentos S.A. - Instituição de Pagamento"),
                Bank("00038166", null, "BCO CENTRAL DO BRASIL", "Banco Central do Brasil")
            )
        ),
        statusLine = BanksStatusLine.Updated(now.minusSeconds(3 * 3600), now)
    )

    val offlineCopy = banks.copy(statusLine = BanksStatusLine.Offline(LocalDate.of(2026, 11, 15)))

    val loading = BanksUiState(content = BanksContent.Loading)

    val needsConnection = BanksUiState(content = BanksContent.NeedsConnection)

    val unavailable = BanksUiState(content = BanksContent.Unavailable(ServerFailure.SERVER))

    val noMatch = BanksUiState(content = BanksContent.NoMatch)
}

@DSPreviews
@Composable
private fun BanksPreview() {
    AppTheme { BanksScreen(BanksSamples.banks, "", remember { SnackbarHostState() }, {}, {}, {}) }
}

@DSPreviews
@Composable
private fun BanksNeedsConnectionPreview() {
    AppTheme { BanksScreen(BanksSamples.needsConnection, "", remember { SnackbarHostState() }, {}, {}, {}) }
}
