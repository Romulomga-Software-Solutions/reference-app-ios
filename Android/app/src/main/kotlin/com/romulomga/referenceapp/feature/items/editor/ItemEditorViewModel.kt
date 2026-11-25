package com.romulomga.referenceapp.feature.items.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romulomga.referenceapp.data.items.ItemsRepository
import com.romulomga.referenceapp.designsystem.Notice
import com.romulomga.referenceapp.designsystem.Notices
import com.romulomga.referenceapp.domain.items.ItemTitle
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.romulomga.corekit.SingleFlight
import io.github.romulomga.corekit.stateInScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch

/** O que a pessoa digita. Fora do [ItemEditorUiState]: o campo lê o valor na hora, sem esperar um despacho do `combine`. */
data class ItemForm(val title: String = "", val note: String = "")

data class ItemEditorUiState(
    val isNew: Boolean,
    val content: ItemEditorContent = ItemEditorContent.NotRead,
    val canSave: Boolean = false,
    val isSaving: Boolean = false,
    /** Gravou: a folha fecha. */
    val isClosed: Boolean = false,
    val notice: Notice? = null
)

sealed interface ItemEditorContent {
    /** Um item a editar ainda não lido. */
    data object NotRead : ItemEditorContent

    data object Editing : ItemEditorContent

    /**
     * O item a editar sumiu (um link para um item apagado, ou apagado em outro lugar com a folha aberta): a folha diz e
     * nunca grava, para não trazê-lo de volta como novo.
     */
    data object Missing : ItemEditorContent
}

/** Um item novo ou editado. Um formulário: lê uma vez ao abrir, por valor, e não segue o fluxo. */
@HiltViewModel(assistedFactory = ItemEditorViewModel.Factory::class)
class ItemEditorViewModel @AssistedInject constructor(@Assisted private val itemId: String?, private val repository: ItemsRepository) :
    ViewModel() {
    private val fields = MutableStateFlow(ItemForm())

    val form: StateFlow<ItemForm> = fields.asStateFlow()

    private val content = MutableStateFlow(if (itemId == null) ItemEditorContent.Editing else ItemEditorContent.NotRead)

    private val closed = MutableStateFlow(false)

    private val notice = MutableStateFlow<Notice?>(null)

    /** O Salvar é uma gravação no banco: o segundo toque com a primeira no ar é ignorado. */
    private val saving = SingleFlight()

    private var loaded = false

    val state: StateFlow<ItemEditorUiState> = combine(fields, content, saving.isRunning, closed, notice, ::screenState)
        .onStart { load() }
        .stateInScreen(viewModelScope, ItemEditorUiState(isNew = itemId == null))

    fun setTitle(title: String) {
        fields.value = fields.value.copy(title = title)
    }

    fun setNote(note: String) {
        fields.value = fields.value.copy(note = note)
    }

    /** Ao salvar que deu certo, a folha fecha; o que falhou mantém o digitado e avisa. Depois de fechar, nada grava. */
    fun save() {
        if (closed.value || !state.value.canSave) return

        saving.launch(viewModelScope) {
            val form = fields.value
            val saved = if (itemId == null) {
                repository.create(form.title, form.note) != null
            } else {
                val item = repository.item(itemId)

                if (item == null) {
                    content.value = ItemEditorContent.Missing

                    return@launch
                }

                repository.update(item.copy(title = form.title, note = form.note))
            }

            if (saved) closed.value = true else notice.value = Notices.saveFailed
        }
    }

    fun noticeShown() {
        notice.value = null
    }

    /** A primeira coleta lê; as seguintes (a volta de um seletor) não apagam o que foi digitado. */
    private fun load() {
        if (loaded) return

        loaded = true

        val id = itemId ?: return

        viewModelScope.launch {
            val item = repository.item(id)

            if (item == null) {
                content.value = ItemEditorContent.Missing
            } else {
                fields.value = ItemForm(item.title, item.note)
                content.value = ItemEditorContent.Editing
            }
        }
    }

    private fun screenState(form: ItemForm, content: ItemEditorContent, saving: Boolean, closed: Boolean, notice: Notice?) =
        ItemEditorUiState(
            isNew = itemId == null,
            content = content,
            canSave = content == ItemEditorContent.Editing && ItemTitle.isValid(form.title),
            isSaving = saving,
            isClosed = closed,
            notice = notice
        )

    @AssistedFactory
    interface Factory {
        fun create(itemId: String?): ItemEditorViewModel
    }
}
