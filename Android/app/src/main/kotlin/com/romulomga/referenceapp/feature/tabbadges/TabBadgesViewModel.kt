package com.romulomga.referenceapp.feature.tabbadges

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romulomga.referenceapp.data.items.ItemsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.romulomga.corekit.stateInScreen
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

/**
 * Os números nas abas. A casca (`MainTabs`) só os desenha: o que uma aba conta é regra, e regra é de ViewModel, testada
 * aqui. O exemplo conta os itens; um app de verdade conta o que pede atenção (o que vence hoje, o que atrasou), e zero
 * não mostra selo.
 */
@HiltViewModel
class TabBadgesViewModel @Inject constructor(repository: ItemsRepository) : ViewModel() {
    /** O número da aba Itens; 0 até o primeiro valor do fluxo, que a aba mostra como sem selo. */
    val items: StateFlow<Int> = repository.items.map { it.size }.stateInScreen(viewModelScope, 0)
}
