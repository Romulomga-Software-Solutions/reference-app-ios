package com.romulomga.referenceapp.domain.items

/** O que torna aceitável o título de um item. Regra do domínio: só calcula, e o repositório e as telas a chamam. */
object ItemTitle {
    const val MAX_LENGTH = 80

    /** O título como é gravado: sem espaços em volta. */
    fun normalized(text: String): String = text.trim()

    fun isValid(text: String): Boolean {
        val title = normalized(text)

        return title.isNotEmpty() && title.length <= MAX_LENGTH
    }
}
