package com.romulomga.referenceapp.di

import com.romulomga.referenceapp.data.items.ItemsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Dados fictícios do `seed`: nunca dados de uma pessoa de verdade. Só num banco vazio. */
class SampleData @Inject constructor(private val items: ItemsRepository) {
    suspend fun seedIfEmpty() {
        if (items.items.first().isNotEmpty()) return

        items.create(title = "Exemplo de item", note = "Criado pelo seed")
        items.create(title = "Outro exemplo", note = "")
    }
}
