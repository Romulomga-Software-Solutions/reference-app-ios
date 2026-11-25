package com.romulomga.referenceapp.core.locale

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.test.core.app.ApplicationProvider
import com.romulomga.referenceapp.R
import io.github.romulomga.dskit.components.R as DSKitR
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Um aparelho em inglês: a tela do app lê os textos das bibliotecas em português; fora dela, o padrão delas. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-rUS")
class AppLocaleTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun withoutTheAppLocaleTheDSKitSpeaksEnglish() {
        assertEquals("Close", context.getString(DSKitR.string.dskit_close))
    }

    @Test
    fun theScreenReadsTheDSKitInPortuguese() {
        val screen = ContextThemeWrapper(context, R.style.Theme_ReferenceApp).apply { useAppLocale() }

        assertEquals("Fechar", screen.getString(DSKitR.string.dskit_close))
        assertEquals("Tentar de novo", screen.getString(DSKitR.string.dskit_try_again))
        assertEquals(AppLocale, screen.resources.configuration.locales[0])
    }
}
