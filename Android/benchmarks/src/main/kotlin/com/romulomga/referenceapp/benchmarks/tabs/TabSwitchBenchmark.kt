package com.romulomga.referenceapp.benchmarks.tabs

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.romulomga.referenceapp.benchmarks.PACKAGE
import com.romulomga.referenceapp.benchmarks.Tab
import com.romulomga.referenceapp.benchmarks.openApp
import com.romulomga.referenceapp.benchmarks.openTab
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A troca de aba (Feriados, Bancos, Ajustes e de volta a Itens) num processo recém-aberto, medida em quadros
 * (`FrameTimingMetric`: tempo de CPU e atraso de cada quadro), sem o perfil do app e com ele.
 */
@RunWith(AndroidJUnit4::class)
class TabSwitchBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun tabSwitchWithoutAppProfile() = tabSwitch(CompilationMode.None())

    @Test
    fun tabSwitchWithAppProfile() = tabSwitch(CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.Require))

    private fun tabSwitch(compilation: CompilationMode) = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = compilation,
        // Com um `StartupMode`, o processo morre depois do `setupBlock` (a medida é que abriria o app). Aqui o processo
        // novo vem do `killProcess`, e a medida é a primeira troca de cada aba, a que o perfil acelera.
        startupMode = null,
        iterations = ITERATIONS,
        setupBlock = {
            killProcess()
            openApp()
        }
    ) {
        openTab(Tab.HOLIDAYS)
        openTab(Tab.BANKS)
        openTab(Tab.SETTINGS)
        openTab(Tab.ITEMS)
    }
}

private const val ITERATIONS = 10
