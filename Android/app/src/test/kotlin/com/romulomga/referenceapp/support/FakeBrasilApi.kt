package com.romulomga.referenceapp.support

import com.romulomga.referenceapp.data.network.BankDto
import com.romulomga.referenceapp.data.network.BrasilApi
import com.romulomga.referenceapp.data.network.HolidayDto
import io.github.romulomga.corekit.network.OfflineException

/** A BrasilAPI dos testes: respostas e falhas por chamada, um portão para segurar o pedido e a conta das chamadas. */
class FakeBrasilApi : BrasilApi {
    val gate = Gate()

    /** O que cada ano responde; um ano sem resposta devolve a lista de exemplo. */
    val holidaysByYear = mutableMapOf<Int, List<HolidayDto>>()

    var banks: List<BankDto> = SAMPLE_BANKS

    /** A próxima chamada (de qualquer tipo) lança isto; depois volta ao normal. */
    var nextFailure: Exception? = null

    /** Toda chamada falha como sem rede, até voltar a `false`. */
    var offline: Boolean = false

    val holidayCalls = mutableListOf<Int>()

    var bankCalls: Int = 0
        private set

    override suspend fun holidays(year: Int): List<HolidayDto> {
        holidayCalls += year
        answer()

        return holidaysByYear[year] ?: sampleHolidays(year)
    }

    override suspend fun banks(): List<BankDto> {
        bankCalls += 1
        answer()

        return banks
    }

    private suspend fun answer() {
        gate.pass()

        if (offline) throw OfflineException()

        nextFailure?.let {
            nextFailure = null
            throw it
        }
    }

    companion object {
        fun sampleHolidays(year: Int): List<HolidayDto> = listOf(
            HolidayDto("$year-12-25", "Natal", "national"),
            HolidayDto("$year-01-01", "Confraternização mundial", "national"),
            HolidayDto("$year-04-21", "Tiradentes", "national")
        )

        val SAMPLE_BANKS = listOf(
            BankDto("00000000", 1, "BCO DO BRASIL S.A.", "Banco do Brasil S.A."),
            BankDto("00360305", 104, "CAIXA ECONOMICA FEDERAL", "Caixa Econômica Federal"),
            BankDto("00038166", null, "BCO CENTRAL DO BRASIL", "Banco Central do Brasil")
        )
    }
}
