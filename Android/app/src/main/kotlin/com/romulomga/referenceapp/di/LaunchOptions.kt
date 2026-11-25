package com.romulomga.referenceapp.di

import android.content.Intent
import com.romulomga.referenceapp.BuildConfig
import io.github.romulomga.corekit.network.NetworkMonitor
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Os argumentos de depuração (as flags de launch do iOS), lidos uma vez dos extras da intent de abertura e só aqui:
 * `adb shell am start -n com.romulomga.referenceapp/.app.MainActivity --ez seed true`. No release são sempre falsos.
 */
@Singleton
class LaunchOptions @Inject constructor() {
    /** `seed`: dados fictícios num banco vazio. */
    var seed: Boolean = false
        private set

    /** `forceDegradedStore`: a tela de recuperação do banco. */
    var forceDegradedStore: Boolean = false
        private set

    /** `slowStoreOpen`: o banco leva 3 s para abrir, para ver "Preparando seus dados…". */
    var slowStoreOpen: Boolean = false
        private set

    /** `offline`: o app não vê rede (Feriados mostra o erro; Bancos, a cópia guardada). */
    var offline: Boolean = false
        private set

    fun read(intent: Intent) {
        if (!BuildConfig.DEBUG) return

        seed = intent.getBooleanExtra(SEED, false)
        forceDegradedStore = intent.getBooleanExtra(FORCE_DEGRADED_STORE, false)
        slowStoreOpen = intent.getBooleanExtra(SLOW_STORE_OPEN, false)
        offline = intent.getBooleanExtra(OFFLINE, false)
    }

    companion object {
        const val SEED = "seed"
        const val FORCE_DEGRADED_STORE = "forceDegradedStore"
        const val SLOW_STORE_OPEN = "slowStoreOpen"
        const val OFFLINE = "offline"

        const val SLOW_STORE_OPEN_MILLIS = 3_000L
    }
}

/** A rede do aparelho, ou nenhuma com o `offline`. */
class LaunchNetworkMonitor(private val device: NetworkMonitor, private val options: LaunchOptions) : NetworkMonitor {
    override fun isOnline(): Boolean = !options.offline && device.isOnline()

    override val isOnlineUpdates: Flow<Boolean> = device.isOnlineUpdates.map { it && !options.offline }
}
