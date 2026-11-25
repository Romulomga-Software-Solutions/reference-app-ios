package com.romulomga.referenceapp.feature.items.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.romulomga.referenceapp.R
import com.romulomga.referenceapp.designsystem.AppIcons
import com.romulomga.referenceapp.designsystem.AppTheme
import com.romulomga.referenceapp.designsystem.NoticeEffect
import io.github.romulomga.dskit.DSButton
import io.github.romulomga.dskit.DSEmptyState
import io.github.romulomga.dskit.DSPreviews
import io.github.romulomga.dskit.DSScreen
import io.github.romulomga.dskit.DSSpacing
import io.github.romulomga.dskit.DSTextField

/** O editor de um item, em tela cheia (o painel do iOS). [onClose] fecha: pelo voltar, ou depois de salvar. */
@Composable
fun ItemEditorRoute(viewModel: ItemEditorViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    NoticeEffect(state.notice, snackbar, viewModel::noticeShown)

    LaunchedEffect(state.isClosed) {
        if (state.isClosed) onClose()
    }

    ItemEditorScreen(
        state = state,
        form = form,
        snackbar = snackbar,
        onTitleChange = viewModel::setTitle,
        onNoteChange = viewModel::setNote,
        onSave = viewModel::save,
        onCancel = onClose
    )
}

@Composable
fun ItemEditorScreen(
    state: ItemEditorUiState,
    form: ItemForm,
    snackbar: SnackbarHostState,
    onTitleChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    DSScreen(
        title = stringResource(if (state.isNew) R.string.editor_new_title else R.string.editor_edit_title),
        onBack = onCancel,
        snackbarHostState = snackbar
    ) { padding ->
        when (state.content) {
            ItemEditorContent.NotRead -> Unit

            ItemEditorContent.Missing -> DSEmptyState(
                icon = AppIcons.MissingItem,
                title = stringResource(R.string.editor_missing_title),
                message = stringResource(R.string.editor_missing_message),
                modifier = Modifier.padding(padding)
            )

            ItemEditorContent.Editing -> EditorForm(state, form, onTitleChange, onNoteChange, onSave, Modifier.padding(padding))
        }
    }
}

@Composable
private fun EditorForm(
    state: ItemEditorUiState,
    form: ItemForm,
    onTitleChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val titleFocus = remember { FocusRequester() }

    // O foco é da tela: só quando a folha abre um item novo, uma vez (voltar à folha não puxa o teclado de novo).
    var focusedOnce by rememberSaveable { mutableStateOf(false) }

    Column(modifier.padding(DSSpacing.lg), verticalArrangement = Arrangement.spacedBy(DSSpacing.md)) {
        DSTextField(
            value = form.title,
            onValueChange = onTitleChange,
            label = stringResource(R.string.editor_title_label),
            modifier = Modifier.fillMaxWidth().focusRequester(titleFocus)
        )

        DSTextField(
            value = form.note,
            onValueChange = onNoteChange,
            label = stringResource(R.string.editor_note_label),
            singleLine = false,
            modifier = Modifier.fillMaxWidth()
        )

        DSButton(
            text = stringResource(R.string.editor_save),
            onClick = onSave,
            enabled = state.canSave,
            loading = state.isSaving,
            modifier = Modifier.fillMaxWidth()
        )
    }

    LaunchedEffect(Unit) {
        if (state.isNew && !focusedOnce) titleFocus.requestFocus()

        focusedOnce = true
    }
}

/** Os estados de exemplo da tela, para os previews e as capturas. */
internal object ItemEditorSamples {
    val new = ItemEditorUiState(isNew = true, content = ItemEditorContent.Editing)

    val editing = ItemEditorUiState(isNew = false, content = ItemEditorContent.Editing, canSave = true)

    val missing = ItemEditorUiState(isNew = false, content = ItemEditorContent.Missing)

    val filled = ItemForm("Exemplo de item", "Criado pelo --seed")
}

@DSPreviews
@Composable
private fun ItemEditorPreview() {
    AppTheme {
        ItemEditorScreen(ItemEditorSamples.editing, ItemEditorSamples.filled, remember { SnackbarHostState() }, {}, {}, {}, {})
    }
}

@DSPreviews
@Composable
private fun ItemEditorMissingPreview() {
    AppTheme {
        ItemEditorScreen(ItemEditorSamples.missing, ItemForm(), remember { SnackbarHostState() }, {}, {}, {}, {})
    }
}
