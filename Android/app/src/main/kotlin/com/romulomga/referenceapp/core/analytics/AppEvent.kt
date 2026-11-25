package com.romulomga.referenceapp.core.analytics

import io.github.romulomga.corekit.analytics.AnalyticsSink

/**
 * A lista fechada dos eventos que o app relata. Parâmetros só contagens e chaves: nunca um nome, um texto digitado, um
 * endereço, uma coordenada nem nada que identifique alguém. Evento novo é um caso novo aqui, à vista.
 *
 * Para onde os eventos vão é do CoreKit: o `AnalyticsSink` que o `di/` monta com o `FirebaseMonitoring` (Firebase
 * Analytics + Crashlytics), com a chave dos Ajustes e o erro sem a mensagem. Os testes usam o `RecordingAnalyticsSink`.
 */
sealed interface AppEvent {
    val name: String

    val parameters: Map<String, Any>

    data class ItemCreated(val hasNote: Boolean) : AppEvent {
        override val name: String get() = "item_created"

        override val parameters: Map<String, Any> get() = mapOf("has_note" to hasNote)
    }
}

/** `analytics.log(AppEvent.ItemCreated(hasNote = true))`: só os eventos do app, pelo nome. */
fun AnalyticsSink.log(event: AppEvent) {
    log(event.name, event.parameters)
}
