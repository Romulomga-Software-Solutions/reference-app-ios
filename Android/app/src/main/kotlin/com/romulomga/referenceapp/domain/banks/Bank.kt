package com.romulomga.referenceapp.domain.banks

import java.text.Normalizer

/** Um banco do sistema de pagamentos (a lista do BCB), como as telas o mostram. */
data class Bank(
    /** O ISPB: todo banco tem um, diferente do [code]. */
    val id: String,
    /** O código de três dígitos que as pessoas conhecem ("001"); algumas instituições não têm. */
    val code: Int?,
    val name: String,
    val fullName: String
) {
    /** "001", ou nada para um banco sem código. */
    val formattedCode: String? get() = code?.toString()?.padStart(3, '0')
}

/** Quais bancos uma busca mostra: por nome ou nome completo, sem caixa nem acento, ou por código ("1", "001", "0"). */
object BankSearch {
    fun matches(bank: Bank, query: String): Boolean {
        val trimmed = query.trim()

        if (trimmed.isEmpty()) return true

        val code = bank.formattedCode

        if (trimmed.all(Char::isDigit) && code != null) {
            return code.startsWith(trimmed) || code.startsWith(trimmed.padStart(CODE_LENGTH, '0'))
        }

        val folded = fold(trimmed)

        return listOf(bank.name, bank.fullName).any { fold(it).contains(folded) }
    }

    /** Os bancos que batem, pelo código (os sem código por último), depois pelo nome. */
    fun filter(banks: List<Bank>, query: String): List<Bank> = banks
        .filter { matches(it, query) }
        .sortedWith(compareBy<Bank> { it.code ?: Int.MAX_VALUE }.thenBy { it.name })

    private fun fold(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD).replace(MARKS, "").lowercase()

    private val MARKS = Regex("\\p{Mn}+")

    private const val CODE_LENGTH = 3
}
