package com.romulomga.referenceapp.domain.banks

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BankSearchTest {
    private val brasil = Bank("00000000", 1, "BCO DO BRASIL S.A.", "Banco do Brasil S.A.")
    private val caixa = Bank("00360305", 104, "CAIXA ECONOMICA FEDERAL", "Caixa Econômica Federal")
    private val central = Bank("00038166", null, "BCO CENTRAL DO BRASIL", "Banco Central do Brasil")

    @Test
    fun theCodeHasThreeDigits() {
        assertEquals("001", brasil.formattedCode)
        assertEquals(null, central.formattedCode)
    }

    @Test
    fun aNameMatchesWithoutCaseOrAccents() {
        assertTrue(BankSearch.matches(caixa, "economica"))
        assertTrue(BankSearch.matches(caixa, "ECONÔMICA"))
        assertFalse(BankSearch.matches(caixa, "itaú"))
    }

    @Test
    fun aCodeMatchesWithOrWithoutLeadingZeros() {
        assertTrue(BankSearch.matches(brasil, "1"))
        assertTrue(BankSearch.matches(brasil, "001"))
        assertTrue(BankSearch.matches(caixa, "10"))
        assertFalse(BankSearch.matches(caixa, "2"))
    }

    @Test
    fun theListGoesByCodeWithTheCodelessLast() {
        assertEquals(listOf(brasil, caixa, central), BankSearch.filter(listOf(central, caixa, brasil), ""))
    }
}
