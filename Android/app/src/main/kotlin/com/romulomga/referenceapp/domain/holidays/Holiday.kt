package com.romulomga.referenceapp.domain.holidays

import java.time.LocalDate

/** Um feriado do ano, como as telas o mostram (o formato do servidor é de `data/holidays/`). */
data class Holiday(val date: LocalDate, val name: String, val kind: Kind) {
    enum class Kind {
        NATIONAL,

        /** O resto que o servidor lista (ponto facultativo, feriado regional). */
        OTHER
    }

    /** O servidor não tem id: um dia tem um feriado de cada nome. */
    val id: String get() = "$date-$name"
}
