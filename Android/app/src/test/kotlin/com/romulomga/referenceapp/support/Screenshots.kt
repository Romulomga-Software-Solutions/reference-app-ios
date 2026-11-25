package com.romulomga.referenceapp.support

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityCheckOptions
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityChecker
import com.github.takahirom.roborazzi.RoborazziATFAccessibilityChecker.CheckLevel
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.checkRoboAccessibility
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset
import com.romulomga.referenceapp.designsystem.AppTheme
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A base de toda `XScreenScreenshotTest`: Robolectric com renderização nativa, numa tela de telefone (360 × 800 dp).
 *
 * Cópia mínima do `ScreenshotSupport.kt` do DSKit-Android, que fica nas fontes de teste do `components` e não é
 * publicado (lacuna anotada no `DECISOES.md`). O DSKit captura o componente numa moldura; aqui é a tela inteira.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
abstract class ScreenshotTest

/**
 * Captura [content] dentro do `AppTheme` em claro, escuro e fonte a 200 %, em `app/screenshots/<nome>_<modo>.png`, e
 * roda o Accessibility Test Framework em cada modo, falhando em erro (alvo de toque, contraste, rótulo de controle).
 *
 * O relógio do Compose fica parado: o indicador de carregamento gira para sempre e travaria a espera de ociosidade, e o
 * cursor de um campo com foco piscaria entre uma gravação e outra.
 */
fun screenshot(name: String, content: @Composable () -> Unit) {
    Mode.entries.forEach { capture(name, it, content) }
}

private enum class Mode(val suffix: String, val dark: Boolean, val fontScale: Float) {
    Light("light", false, 1f),
    Dark("dark", true, 1f),
    Font200("font200", false, 2f)
}

@OptIn(ExperimentalTestApi::class)
private fun capture(name: String, mode: Mode, content: @Composable () -> Unit) {
    // O tema escuro vem do aparelho (o `AppTheme` segue o sistema): o qualificador vale para a atividade criada a seguir.
    RuntimeEnvironment.setQualifiers(if (mode.dark) "+night" else "+notnight")

    runAndroidComposeUiTest<ComponentActivity> {
        mainClock.autoAdvance = false

        setContent {
            val density = LocalDensity.current

            CompositionLocalProvider(LocalDensity provides Density(density.density, mode.fontScale)) {
                AppTheme(content)
            }
        }

        mainClock.advanceTimeBy(SETTLE_MILLIS)

        onRoot().captureRoboImage("screenshots/${name}_${mode.suffix}.png", roborazziOptions = OPTIONS)
        onRoot().assertAccessible()
    }
}

/** O bastante para a entrada da tela e os `AnimatedVisibility` terminarem. */
private const val SETTLE_MILLIS = 1_000L

/** Meia escala, como o Now in Android: o repositório guarda dezenas de PNG, e a metade ainda mostra o layout. */
private val OPTIONS = RoborazziOptions(recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5))

/** O ATF no preset mais recente, falhando em erro (aviso só aparece no log), como no DSKit-Android. */
@OptIn(ExperimentalRoborazziApi::class)
private fun SemanticsNodeInteraction.assertAccessible() {
    checkRoboAccessibility(
        roborazziATFAccessibilityCheckOptions = RoborazziATFAccessibilityCheckOptions(
            checker = RoborazziATFAccessibilityChecker(preset = AccessibilityCheckPreset.LATEST),
            failureLevel = CheckLevel.Error
        )
    )
}
