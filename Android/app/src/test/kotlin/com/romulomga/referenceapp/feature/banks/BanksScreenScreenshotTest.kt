package com.romulomga.referenceapp.feature.banks

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import com.romulomga.referenceapp.designsystem.AppScreenshotTest
import com.romulomga.referenceapp.designsystem.AppTheme
import io.github.romulomga.dskit.captureDSScreen
import org.junit.Test

class BanksScreenScreenshotTest : AppScreenshotTest() {
    @Test
    fun banks() = captureDSScreen("BanksScreen_banks", theme = { AppTheme(it) }) {
        BanksScreen(BanksSamples.banks, "", remember { SnackbarHostState() }, {}, {}, {})
    }

    @Test
    fun offlineCopy() = captureDSScreen("BanksScreen_offlineCopy", theme = { AppTheme(it) }) {
        BanksScreen(BanksSamples.offlineCopy, "", remember { SnackbarHostState() }, {}, {}, {})
    }

    @Test
    fun loading() = captureDSScreen("BanksScreen_loading", theme = { AppTheme(it) }) {
        BanksScreen(BanksSamples.loading, "", remember { SnackbarHostState() }, {}, {}, {})
    }

    @Test
    fun needsConnection() = captureDSScreen("BanksScreen_needsConnection", theme = { AppTheme(it) }) {
        BanksScreen(BanksSamples.needsConnection, "", remember { SnackbarHostState() }, {}, {}, {})
    }

    @Test
    fun unavailable() = captureDSScreen("BanksScreen_unavailable", theme = { AppTheme(it) }) {
        BanksScreen(BanksSamples.unavailable, "", remember { SnackbarHostState() }, {}, {}, {})
    }

    @Test
    fun noMatch() = captureDSScreen("BanksScreen_noMatch", theme = { AppTheme(it) }) {
        BanksScreen(BanksSamples.noMatch, "zzz", remember { SnackbarHostState() }, {}, {}, {})
    }
}
