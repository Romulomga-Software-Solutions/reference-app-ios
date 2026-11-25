package com.romulomga.referenceapp.feature.holidays

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romulomga.referenceapp.data.holidays.HolidaysRepository
import com.romulomga.referenceapp.designsystem.Notice
import com.romulomga.referenceapp.designsystem.Notices
import com.romulomga.referenceapp.domain.holidays.Holiday
import com.romulomga.referenceapp.domain.server.ServerFailure
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.romulomga.corekit.SingleFlight
import io.github.romulomga.corekit.cache.LoadStatus
import io.github.romulomga.corekit.cache.Loadable
import io.github.romulomga.corekit.cache.values
import io.github.romulomga.corekit.stateInScreen
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

data class HolidaysUiState(
    val year: Int,
    val content: HolidaysContent = HolidaysContent.NotRead,
    /** Um "Tentar de novo" ou um puxar no ar: o botão fica desligado. */
    val isRetrying: Boolean = false,
    val notice: Notice? = null
)

sealed interface HolidaysContent {
    /** O cache ainda não foi lido: um quadro, desenhado como nada (não o carregando). */
    data object NotRead : HolidaysContent

    data object Loading : HolidaysContent

    data class Failed(val failure: ServerFailure) : HolidaysContent

    data object Empty : HolidaysContent

    data class Holidays(val holidays: List<Holiday>) : HolidaysContent
}

/**
 * Os feriados de um ano, lidos do servidor (o jeito online): o fluxo do repositório enquanto a tela está à vista, e a
 * carga idempotente do ano. Voltar a um ano já lido não pede nada.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HolidaysViewModel @Inject constructor(private val repository: HolidaysRepository, clock: Clock) : ViewModel() {
    /** O ano vem do relógio injetado. */
    private val year = MutableStateFlow(LocalDate.now(clock).year)

    private val notice = MutableStateFlow<Notice?>(null)

    /** "Tentar de novo" e o puxar para atualizar, um por vez: o segundo toque com o primeiro no ar é ignorado. */
    private val retrying = SingleFlight()

    /** A carga do ano vai uma vez, antes do fluxo (`onStart`), nunca a cada valor: uma falha não vira um pedido sem fim. */
    val state: StateFlow<HolidaysUiState> = combine(
        year.flatMapLatest { year -> repository.values { it.year(year) }.map { year to it } },
        retrying.isRunning,
        notice
    ) { (year, holidays), retrying, notice ->
        HolidaysUiState(year = year, content = content(holidays), isRetrying = retrying, notice = notice)
    }.onStart { repository.load(year.value) }.stateInScreen(viewModelScope, HolidaysUiState(year.value))

    /**
     * Cada volta à tela (`TrackAppearance`): a carga idempotente do ano, que só pede de novo o que falhou. A volta antes
     * de o estado parar de coletar (5 s) não passa pelo `onStart`.
     */
    fun onAppear() = repository.load(year.value)

    fun showPreviousYear() = show(year.value - 1)

    fun showNextYear() = show(year.value + 1)

    fun retry(): Job? = refresh()

    /** Puxar para atualizar (e o "Tentar de novo"): uma falha com a lista na tela a mantém e avisa uma vez. */
    fun refresh(): Job? = retrying.launchJob(viewModelScope) {
        val shown = year.value
        val failure = repository.refresh(shown) ?: return@launchJob

        if (repository.snapshot.value.year(shown).hasValue) notice.value = Notices.refreshFailed(failure)
    }

    fun noticeShown() {
        notice.value = null
    }

    private fun show(year: Int) {
        this.year.value = year
        repository.load(year)
    }

    private fun content(holidays: Loadable<List<Holiday>, ServerFailure>): HolidaysContent {
        val value = holidays.value
        val status = holidays.status

        return when {
            value != null -> if (value.isEmpty()) HolidaysContent.Empty else HolidaysContent.Holidays(value)
            status is LoadStatus.Failed -> HolidaysContent.Failed(status.error)
            else -> HolidaysContent.Loading
        }
    }
}
