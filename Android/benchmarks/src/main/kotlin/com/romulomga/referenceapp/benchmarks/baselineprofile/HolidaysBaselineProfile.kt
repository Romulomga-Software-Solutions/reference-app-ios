package com.romulomga.referenceapp.benchmarks.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.romulomga.referenceapp.benchmarks.PACKAGE
import com.romulomga.referenceapp.benchmarks.Tab
import com.romulomga.referenceapp.benchmarks.openApp
import com.romulomga.referenceapp.benchmarks.openTab
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A aba Feriados (`TopLevelDestination.HOLIDAYS`): abrir o app e chegar à raiz dela. */
@RunWith(AndroidJUnit4::class)
class HolidaysBaselineProfile {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(PACKAGE) {
        openApp()

        openTab(Tab.HOLIDAYS)
    }
}
