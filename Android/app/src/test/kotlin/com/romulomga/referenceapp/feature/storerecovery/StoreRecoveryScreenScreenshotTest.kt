package com.romulomga.referenceapp.feature.storerecovery

import com.romulomga.referenceapp.designsystem.AppTheme
import io.github.romulomga.dskit.DSScreenshotTest
import io.github.romulomga.dskit.captureDSScreen
import org.junit.Test

class StoreRecoveryScreenScreenshotTest : DSScreenshotTest() {
    @Test
    fun unchecked() = captureDSScreen("StoreRecoveryScreen_unchecked", theme = { AppTheme(it) }) {
        StoreRecoveryScreen(StoreRecoverySamples.unchecked, onCheckAgain = {})
    }

    @Test
    fun stillUnreachable() = captureDSScreen("StoreRecoveryScreen_stillUnreachable", theme = { AppTheme(it) }) {
        StoreRecoveryScreen(StoreRecoverySamples.stillUnreachable, onCheckAgain = {})
    }

    @Test
    fun reachable() = captureDSScreen("StoreRecoveryScreen_reachable", theme = { AppTheme(it) }) {
        StoreRecoveryScreen(StoreRecoverySamples.reachable, onCheckAgain = {})
    }
}
