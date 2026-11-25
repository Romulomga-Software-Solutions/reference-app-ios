package com.romulomga.referenceapp.feature.storerecovery

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romulomga.referenceapp.R
import com.romulomga.referenceapp.data.store.StoreFiles
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.romulomga.corekit.stateInScreen
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

/** O que a última conferência achou; nada antes da primeira. */
data class StoreRecoveryUiState(@param:StringRes val checkMessage: Int? = null)

/**
 * A tela de recuperação do banco: a conferência que a pessoa pode pedir e o que ela achou. A conferência olha a pasta e
 * o arquivo; nunca reabre nem apaga nada.
 */
@HiltViewModel
class StoreRecoveryViewModel @Inject constructor(private val files: StoreFiles) : ViewModel() {
    private val reachable = MutableStateFlow<Boolean?>(null)

    val state: StateFlow<StoreRecoveryUiState> = reachable
        .map { found -> StoreRecoveryUiState(found?.let { if (it) R.string.recovery_reachable else R.string.recovery_unreachable }) }
        .stateInScreen(viewModelScope, StoreRecoveryUiState())

    fun checkAgain() {
        reachable.value = files.isReachable()
    }
}
