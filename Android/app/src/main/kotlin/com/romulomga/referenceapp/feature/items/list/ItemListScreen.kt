package com.romulomga.referenceapp.feature.items.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.romulomga.referenceapp.R
import com.romulomga.referenceapp.designsystem.AppIcons
import com.romulomga.referenceapp.designsystem.AppTheme
import com.romulomga.referenceapp.designsystem.NoticeEffect
import com.romulomga.referenceapp.domain.items.Item
import io.github.romulomga.dskit.DSEmptyState
import io.github.romulomga.dskit.DSIconButton
import io.github.romulomga.dskit.DSListItem
import io.github.romulomga.dskit.DSPreviews
import io.github.romulomga.dskit.DSScreen
import java.time.Instant

/** "Itens". [onOpenItem] e [onNewItem] abrem o editor; quem navega é a entrada da navegação. */
@Composable
fun ItemListRoute(viewModel: ItemListViewModel, onOpenItem: (String) -> Unit, onNewItem: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    NoticeEffect(state.notice, snackbar, viewModel::noticeShown)

    ItemListScreen(state = state, snackbar = snackbar, onOpenItem = onOpenItem, onNewItem = onNewItem, onDelete = viewModel::delete)
}

@Composable
fun ItemListScreen(
    state: ItemListUiState,
    snackbar: SnackbarHostState,
    onOpenItem: (String) -> Unit,
    onNewItem: () -> Unit,
    onDelete: (String) -> Unit
) {
    DSScreen(
        title = stringResource(R.string.items_title),
        snackbarHostState = snackbar,
        actions = {
            DSIconButton(icon = AppIcons.Add, contentDescription = stringResource(R.string.items_new), onClick = onNewItem)
        }
    ) { padding ->
        when (val content = state.content) {
            // Ainda não lido: um quadro só, antes de o fluxo trazer as linhas.
            ItemListContent.NotRead -> Unit

            ItemListContent.Empty -> Box(Modifier.fillMaxSize().padding(padding)) {
                DSEmptyState(
                    icon = AppIcons.NoItems,
                    title = stringResource(R.string.items_empty_title),
                    message = stringResource(R.string.items_empty_message)
                )
            }

            is ItemListContent.Items -> LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
                items(content.items, key = Item::id) { item ->
                    ItemRow(
                        item = item,
                        deleting = item.id in state.deleting,
                        onOpen = { onOpenItem(item.id) },
                        onDelete = { onDelete(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemRow(item: Item, deleting: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    DSListItem(
        headline = item.title,
        supporting = item.note.takeIf { it.isNotEmpty() },
        trailing = {
            DSIconButton(
                icon = AppIcons.Delete,
                contentDescription = stringResource(R.string.items_delete, item.title),
                enabled = !deleting,
                onClick = onDelete
            )
        },
        onClick = onOpen
    )
}

/** Os estados de exemplo da tela, para os previews e as capturas. */
internal object ItemListSamples {
    val empty = ItemListUiState(content = ItemListContent.Empty)

    val items = ItemListUiState(
        content = ItemListContent.Items(
            listOf(
                Item("1", "Exemplo de item", "Criado pelo --seed", Instant.parse("2026-11-20T12:00:00Z")),
                Item("2", "Outro exemplo", "", Instant.parse("2026-11-19T12:00:00Z"))
            )
        )
    )
}

@DSPreviews
@Composable
private fun ItemListPreview() {
    AppTheme {
        ItemListScreen(ItemListSamples.items, remember { SnackbarHostState() }, onOpenItem = {}, onNewItem = {}, onDelete = {})
    }
}

@DSPreviews
@Composable
private fun ItemListEmptyPreview() {
    AppTheme {
        ItemListScreen(ItemListSamples.empty, remember { SnackbarHostState() }, onOpenItem = {}, onNewItem = {}, onDelete = {})
    }
}
