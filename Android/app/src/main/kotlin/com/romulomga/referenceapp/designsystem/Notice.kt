package com.romulomga.referenceapp.designsystem

import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import com.romulomga.referenceapp.R
import com.romulomga.referenceapp.domain.server.ServerFailure
import io.github.romulomga.dskit.DSSnackbarStyle
import io.github.romulomga.dskit.showDSSnackbar

/**
 * Um aviso de uma tela, inteiro (texto e tom): a ViewModel decide e os testes dela conferem; a tela só o liga com
 * [NoticeEffect]. É estado, não evento: some quando a tela diz que mostrou.
 */
data class Notice(@param:StringRes val message: Int, val style: DSSnackbarStyle = DSSnackbarStyle.Default)

/** Os avisos que duas telas ou mais dão. */
object Notices {
    /** A gravação falhou: nada ficou pela metade, então tentar de novo é seguro. */
    val saveFailed: Notice = Notice(R.string.notice_save_failed, DSSnackbarStyle.Error)

    /** Um puxar para atualizar que falhou com a lista na tela: a lista fica. */
    fun refreshFailed(failure: ServerFailure): Notice = Notice(failure.message, DSSnackbarStyle.Error)
}

/** O que uma tela diz da falha, sob um estado vazio ou num aviso (Feriados e Bancos dizem o mesmo). */
@get:StringRes
val ServerFailure.message: Int
    get() = when (this) {
        ServerFailure.OFFLINE -> R.string.failure_offline
        ServerFailure.SERVER -> R.string.failure_server
    }

/** Mostra [notice] uma vez no [host]: [onShown] tira o aviso do estado antes de ele aparecer, para não voltar. */
@Composable
fun NoticeEffect(notice: Notice?, host: SnackbarHostState, onShown: () -> Unit) {
    val resources = LocalResources.current
    val shown by rememberUpdatedState(onShown)

    LaunchedEffect(notice) {
        if (notice == null) return@LaunchedEffect

        shown()
        host.showDSSnackbar(resources.getString(notice.message), notice.style)
    }
}
