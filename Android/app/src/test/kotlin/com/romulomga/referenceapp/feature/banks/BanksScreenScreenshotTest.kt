package com.romulomga.referenceapp.feature.banks

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import com.romulomga.referenceapp.support.ScreenshotTest
import com.romulomga.referenceapp.support.screenshot
import org.junit.Test

class BanksScreenScreenshotTest : ScreenshotTest() {
    @Test
    fun banks() = screenshot("BanksScreen_banks") {
        BanksScreen(BanksSamples.banks, "", remember { SnackbarHostState() }, {}, {}, {})
    }

    @Test
    fun offlineCopy() = screenshot("BanksScreen_offlineCopy") {
        BanksScreen(BanksSamples.offlineCopy, "", remember { SnackbarHostState() }, {}, {}, {})
    }

    @Test
    fun loading() = screenshot("BanksScreen_loading") {
        BanksScreen(BanksSamples.loading, "", remember { SnackbarHostState() }, {}, {}, {})
    }

    @Test
    fun needsConnection() = screenshot("BanksScreen_needsConnection") {
        BanksScreen(BanksSamples.needsConnection, "", remember { SnackbarHostState() }, {}, {}, {})
    }

    @Test
    fun unavailable() = screenshot("BanksScreen_unavailable") {
        BanksScreen(BanksSamples.unavailable, "", remember { SnackbarHostState() }, {}, {}, {})
    }

    @Test
    fun noMatch() = screenshot("BanksScreen_noMatch") {
        BanksScreen(BanksSamples.noMatch, "zzz", remember { SnackbarHostState() }, {}, {}, {})
    }
}
