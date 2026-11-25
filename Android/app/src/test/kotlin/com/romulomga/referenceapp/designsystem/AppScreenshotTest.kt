package com.romulomga.referenceapp.designsystem

import io.github.romulomga.dskit.DSScreenshotTest
import org.robolectric.annotation.Config

/**
 * A base das capturas do app: a do DSKit (tela, SDK, desenho nativo) com a língua do app somada. O `@Config` do DSKit
 * troca os qualificadores do `robolectric.properties`, e sem o `+pt-rBR` os textos das bibliotecas sairiam em inglês,
 * diferente da tela de verdade (`useAppLocale`).
 */
@Config(qualifiers = "+pt-rBR")
abstract class AppScreenshotTest : DSScreenshotTest()
