package com.romulomga.referenceapp.benchmarks.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import com.romulomga.referenceapp.benchmarks.PACKAGE
import com.romulomga.referenceapp.benchmarks.Tab
import com.romulomga.referenceapp.benchmarks.openApp
import com.romulomga.referenceapp.benchmarks.openTab
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A aba Itens (`TopLevelDestination.ITEMS`): abrir o app e chegar à raiz dela. */
@RunWith(AndroidJUnit4::class)
class ItemsBaselineProfile {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(PACKAGE) {
        openApp()

        // A raiz já é Itens: o caminho principal da aba é abrir o editor e voltar.
        device.findObject(By.desc("Novo item")).click()
        device.wait(Until.hasObject(By.text("Novo item")), 5_000)
        device.pressBack()

        openTab(Tab.ITEMS)
    }
}
