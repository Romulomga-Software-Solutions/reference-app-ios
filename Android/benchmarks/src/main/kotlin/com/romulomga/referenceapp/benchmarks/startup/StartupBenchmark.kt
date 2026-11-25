package com.romulomga.referenceapp.benchmarks.startup

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.romulomga.referenceapp.benchmarks.PACKAGE
import com.romulomga.referenceapp.benchmarks.openApp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A abertura a frio até a raiz da primeira aba, nos quatro modos de compilação: sem nada (`None`, o pior caso, logo
 * depois de instalar sem perfil), sem perfil nenhum mas compilado pelo que uma volta de aquecimento usou
 * (`Partial(Disable)`), com o perfil (`Partial(Require)`: o do app e o das bibliotecas, juntos no `baseline.prof`, o que
 * a loja instala) e tudo compilado (`Full`, o teto). O ganho do perfil é a distância entre `None` e `Partial(Require)`.
 *
 * `./gradlew :benchmarks:connectedBenchmarkReleaseAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=…`
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun startupWithoutCompilation() = startup(CompilationMode.None())

    @Test
    fun startupWarmupOnly() =
        startup(CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.Disable, warmupIterations = 1))

    @Test
    fun startupWithProfile() = startup(CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.Require))

    @Test
    fun startupFullyCompiled() = startup(CompilationMode.Full())

    private fun startup(compilation: CompilationMode) = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = compilation,
        startupMode = StartupMode.COLD,
        iterations = ITERATIONS
    ) {
        openApp()
    }
}

private const val ITERATIONS = 10
