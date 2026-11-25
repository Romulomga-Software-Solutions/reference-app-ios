package com.romulomga.referenceapp.feature.items.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romulomga.referenceapp.data.items.ItemsRepository
import com.romulomga.referenceapp.designsystem.Notice
import com.romulomga.referenceapp.designsystem.Notices
import com.romulomga.referenceapp.domain.items.Item
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.romulomga.corekit.KeyedSingleFlight
import io.github.romulomga.corekit.stateInScreen
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

data class ItemListUiState(
    val content: ItemListContent = ItemListContent.NotRead,
    /** As linhas com uma exclusão no ar: o segundo toque nelas é ignorado. */
    val deleting: Set<String> = emptySet(),
    val notice: Notice? = null
)

sealed interface ItemListContent {
    /** O banco ainda não foi lido: um quadro, desenhado como nada (nem vazio, nem carregando). */
    data object NotRead : ItemListContent

    data object Empty : ItemListContent

    /** Os modelos de negócio, como o repositório os entrega: a linha não precisa de mais nada. */
    data class Items(val items: List<Item>) : ItemListContent
}

/** A lista de itens, lida do fluxo do repositório enquanto a tela está à vista. Nada é lido antes. */
@HiltViewModel
class ItemListViewModel @Inject constructor(private val repository: ItemsRepository) : ViewModel() {
    private val notice = MutableStateFlow<Notice?>(null)

    /** Uma exclusão por linha: dois toques no mesmo item excluem uma vez, e uma linha não trava as outras. */
    private val deleting = KeyedSingleFlight<String>()

    /** Com o banco local não há nada a buscar antes: o fluxo já traz as linhas, e de novo a cada gravação. */
    val state: StateFlow<ItemListUiState> = combine(repository.items, deleting.running, notice) { items, deleting, notice ->
        ItemListUiState(
            content = if (items.isEmpty()) ItemListContent.Empty else ItemListContent.Items(items),
            deleting = deleting,
            notice = notice
        )
    }.stateInScreen(viewModelScope, ItemListUiState())

    /** A linha que não apagou fica (o fluxo nem muda) e a tela avisa. */
    fun delete(id: String) {
        deleting.launch(viewModelScope, id) {
            if (!repository.delete(id)) notice.value = Notices.saveFailed
        }
    }

    fun noticeShown() {
        notice.value = null
    }
}
