package com.romulomga.referenceapp.core.locale

import android.content.res.Configuration
import android.view.ContextThemeWrapper
import java.util.Locale

/** O app só fala português, como o iOS. */
val AppLocale: Locale = Locale.forLanguageTag("pt-BR")

/**
 * Fixa a tela em pt-BR, seja qual for a língua do aparelho (decisão do dono, 25/11). O padrão das bibliotecas (DSKit,
 * Material 3) é inglês: sem isto, um aparelho fora do português leria "Close" e "Try again" no meio do app.
 * Com a língua fixa, cada uma usa o próprio `values-pt-rBR`, e o `LocalConfiguration` do Compose (datas e números do
 * DSKit) também fica em pt-BR.
 *
 * Toda `Activity` do app chama no `attachBaseContext`, depois do `super` (regra no `ArchitectureTest`).
 */
fun ContextThemeWrapper.useAppLocale() {
    applyOverrideConfiguration(Configuration().apply { setLocale(AppLocale) })
}
