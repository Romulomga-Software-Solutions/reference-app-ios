package com.romulomga.referenceapp.feature.banks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romulomga.referenceapp.data.banks.BanksRepository
import com.romulomga.referenceapp.data.banks.BanksSnapshot
import com.romulomga.referenceapp.designsystem.Notice
import com.romulomga.referenceapp.designsystem.Notices
import com.romulomga.referenceapp.domain.banks.Bank
import com.romulomga.referenceapp.domain.banks.BankSearch
import com.romulomga.referenceapp.domain.server.ServerFailure
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.romulomga.corekit.SingleFlight
import io.github.romulomga.corekit.stateInScreen
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart

data class BanksUiState(
    val content: BanksContent = BanksContent.NotRead,
    /** Embaixo da lista: a idade da cópia, ou por que ela não é mais nova. */
    val statusLine: BanksStatusLine? = null,
    val isRetrying: Boolean = false,
    val notice: Notice? = null
)

sealed interface BanksContent {
    /** O banco ainda não foi lido: um quadro, desenhado como nada (não o carregando do download). */
    data object NotRead : BanksContent

    /** Nunca sincronizado e a caminho. */
    data object Loading : BanksContent

    /** Nunca sincronizado e sem conexão: a saída é a conexão. */
    data object NeedsConnection : BanksContent

    /** Nunca sincronizado, e o servidor falhou: nada para mostrar ainda. */
    data class Unavailable(val failure: ServerFailure) : BanksContent

    data object NoMatch : BanksContent

    data class Banks(val banks: List<Bank>) : BanksContent
}

/** A linha de status; o texto e a data por extenso são da tela, a decisão é daqui. */
sealed interface BanksStatusLine {
    data object Syncing : BanksStatusLine

    data class Offline(val day: LocalDate) : BanksStatusLine

    data class ServerFailed(val day: LocalDate) : BanksStatusLine

    /** "Atualizado há 3 horas", contra o relógio injetado. */
    data class Updated(val syncedAt: Instant, val now: Instant) : BanksStatusLine
}

/**
 * Os bancos, lidos do banco (o jeito offline-first): a lista está lá mesmo sem conexão, e o motor de sync a alimenta.
 * Abrir a tela pede um sync quando a cópia tem mais de um dia; puxar, sempre.
 */
@HiltViewModel
class BanksViewModel @Inject constructor(private val repository: BanksRepository, private val clock: Clock) : ViewModel() {
    private val search = MutableStateFlow("")

    /** O que a pessoa digita na busca, lido na hora pelo campo. */
    val query: StateFlow<String> = search.asStateFlow()

    private val notice = MutableStateFlow<Notice?>(null)

    /** "Tentar de novo" e o puxar para atualizar, um por vez. */
    private val retrying = SingleFlight()

    /** O sync da abertura vai uma vez, antes do fluxo; a rodada é do motor (sair da tela nunca a corta). */
    val state: StateFlow<BanksUiState> = combine(repository.values { it }, search, retrying.isRunning, notice, ::screenState)
        .onStart { repository.syncIfStale() }
        .stateInScreen(viewModelScope, BanksUiState())

    /** Cada volta à tela (`TrackAppearance`): um sync só se a cópia passou de um dia, ou se nunca veio. */
    fun onAppear() = repository.syncIfStale()

    fun search(query: String) {
        search.value = query
    }

    fun retry(): Job? = refresh()

    /** Puxar para atualizar (e o "Tentar de novo"): uma falha com a lista na tela a mantém e avisa uma vez. */
    fun refresh(): Job? = retrying.launchJob(viewModelScope) {
        val failure = repository.refresh() ?: return@launchJob

        if (repository.values { it.banks.isNotEmpty() }.first()) notice.value = Notices.refreshFailed(failure)
    }

    fun noticeShown() {
        notice.value = null
    }

    private fun screenState(snapshot: BanksSnapshot, query: String, retrying: Boolean, notice: Notice?) = BanksUiState(
        content = content(snapshot, query),
        statusLine = statusLine(snapshot),
        isRetrying = retrying,
        notice = notice
    )

    private fun content(snapshot: BanksSnapshot, query: String): BanksContent {
        val banks = BankSearch.filter(snapshot.banks, query)
        val failure = snapshot.status.lastFailure

        return when {
            banks.isNotEmpty() -> BanksContent.Banks(banks)

            snapshot.banks.isNotEmpty() -> BanksContent.NoMatch

            failure != null && !snapshot.status.isSyncing ->
                if (failure == ServerFailure.OFFLINE) BanksContent.NeedsConnection else BanksContent.Unavailable(failure)

            else -> BanksContent.Loading
        }
    }

    private fun statusLine(snapshot: BanksSnapshot): BanksStatusLine? {
        val status = snapshot.status
        val syncedAt = status.syncedAt ?: return null

        if (status.isSyncing) return BanksStatusLine.Syncing

        val day = syncedAt.atZone(clock.zone).toLocalDate()

        return when (status.lastFailure) {
            ServerFailure.OFFLINE -> BanksStatusLine.Offline(day)
            ServerFailure.SERVER -> BanksStatusLine.ServerFailed(day)
            null -> BanksStatusLine.Updated(syncedAt, clock.instant())
        }
    }
}
