package com.romulomga.referenceapp.feature.storeopening

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.romulomga.corekit.stateInScreen
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow

/**
 * Enquanto o banco abre. Quase toda abertura acaba antes de algo aparecer: só a cor da abertura. Uma abertura lenta (uma
 * migração, um banco grande num aparelho lento) diz o que está acontecendo depois de um instante.
 */
@HiltViewModel
class StoreOpeningViewModel @Inject constructor() : ViewModel() {
    val showsMessage: StateFlow<Boolean> = flow {
        delay(MESSAGE_DELAY_MILLIS)
        emit(true)
    }.stateInScreen(viewModelScope, false)

    companion object {
        const val MESSAGE_DELAY_MILLIS = 1_000L
    }
}
