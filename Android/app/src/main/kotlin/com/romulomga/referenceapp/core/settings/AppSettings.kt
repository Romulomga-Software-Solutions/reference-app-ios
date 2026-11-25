package com.romulomga.referenceapp.core.settings

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * As preferências do app (a ponte com as `SharedPreferences` do sistema, por isso em `core/`). Não são os dados do
 * negócio: esses são do banco, em `data/`. Interface porque há troca real: o aparelho no app, a memória nos testes.
 */
interface AppSettings {
    /** "Enviar estatísticas de uso e falhas": ligado por padrão, desligado com uma chave nos Ajustes. */
    val analyticsEnabled: StateFlow<Boolean>

    fun setAnalyticsEnabled(enabled: Boolean)
}

class DeviceAppSettings(private val preferences: SharedPreferences) : AppSettings {
    private val analytics = MutableStateFlow(preferences.getBoolean(ANALYTICS_KEY, true))

    override val analyticsEnabled: StateFlow<Boolean> = analytics.asStateFlow()

    override fun setAnalyticsEnabled(enabled: Boolean) {
        preferences.edit { putBoolean(ANALYTICS_KEY, enabled) }
        analytics.value = enabled
    }

    private companion object {
        const val ANALYTICS_KEY = "analyticsEnabled"
    }
}
