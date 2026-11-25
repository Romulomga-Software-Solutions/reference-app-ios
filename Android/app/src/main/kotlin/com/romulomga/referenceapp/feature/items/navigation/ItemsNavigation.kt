package com.romulomga.referenceapp.feature.items.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.romulomga.referenceapp.feature.items.editor.ItemEditorRoute
import com.romulomga.referenceapp.feature.items.editor.ItemEditorViewModel
import com.romulomga.referenceapp.feature.items.list.ItemListRoute
import io.github.romulomga.corekit.compose.navigation.NavigableKey
import io.github.romulomga.corekit.compose.navigation.Navigator
import java.net.URI
import java.util.UUID
import kotlinx.serialization.Serializable

/** Os itens: a lista (a raiz da aba) e o editor. */
@Serializable
sealed interface ItemsKey : NavKey

/** A aba Itens. */
@Serializable
data object ItemListKey : ItemsKey

/**
 * Um item novo (`null`) ou editado. A chave leva só o id: a pilha restaurada remonta a tela sozinha. Aberta por um link
 * (`Navigator.open`), vai à aba Itens e fica sobre a raiz dela, no lugar do que estava empilhado.
 */
@Serializable
data class ItemEditorKey(val itemId: String? = null) :
    ItemsKey,
    NavigableKey {
    override val tab: NavKey get() = ItemListKey

    override val replacesStack: Boolean get() = true
}

/** As telas dos itens, cada uma com a ViewModel montada aqui (o único lugar, com as outras `navigation/`). */
fun EntryProviderScope<NavKey>.itemsEntries(navigator: Navigator) {
    entry<ItemListKey> {
        ItemListRoute(
            viewModel = hiltViewModel(),
            onOpenItem = { id -> navigator.navigate(ItemEditorKey(id)) },
            onNewItem = { navigator.navigate(ItemEditorKey()) }
        )
    }

    entry<ItemEditorKey> { key ->
        ItemEditorRoute(
            viewModel = hiltViewModel<ItemEditorViewModel, ItemEditorViewModel.Factory> { it.create(key.itemId) },
            onClose = navigator::goBack
        )
    }
}

/** `referenceapp://item/<id>` abre o editor daquele item; `referenceapp://item/new`, um novo. O resto não é rota. */
object ItemLinks {
    fun keyFor(link: String): ItemEditorKey? {
        val uri = runCatching { URI(link) }.getOrNull() ?: return null

        if (uri.scheme != SCHEME || uri.host != HOST) return null

        val id = uri.path.orEmpty().trim('/')

        if (id == NEW) return ItemEditorKey()

        // O id no formato que o banco grava (minúsculas): o iOS escreve o UUID em maiúsculas.
        return runCatching { UUID.fromString(id) }.getOrNull()?.let { ItemEditorKey(it.toString()) }
    }

    const val SCHEME = "referenceapp"

    private const val HOST = "item"

    private const val NEW = "new"
}
