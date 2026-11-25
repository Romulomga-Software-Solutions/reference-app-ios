package com.romulomga.referenceapp.benchmarks.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.romulomga.referenceapp.benchmarks.PACKAGE
import com.romulomga.referenceapp.benchmarks.openApp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A abertura até a raiz da primeira aba: também o startup profile (a ordem do DEX). */
@RunWith(AndroidJUnit4::class)
class StartupBaselineProfile {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(PACKAGE, includeInStartupProfile = true) {
        openApp()
    }
}
