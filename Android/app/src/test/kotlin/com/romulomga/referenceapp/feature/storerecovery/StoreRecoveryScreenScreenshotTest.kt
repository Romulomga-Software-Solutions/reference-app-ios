package com.romulomga.referenceapp.feature.storerecovery

import com.romulomga.referenceapp.support.ScreenshotTest
import com.romulomga.referenceapp.support.screenshot
import org.junit.Test

class StoreRecoveryScreenScreenshotTest : ScreenshotTest() {
    @Test
    fun unchecked() = screenshot("StoreRecoveryScreen_unchecked") {
        StoreRecoveryScreen(StoreRecoverySamples.unchecked, onCheckAgain = {})
    }

    @Test
    fun stillUnreachable() = screenshot("StoreRecoveryScreen_stillUnreachable") {
        StoreRecoveryScreen(StoreRecoverySamples.stillUnreachable, onCheckAgain = {})
    }

    @Test
    fun reachable() = screenshot("StoreRecoveryScreen_reachable") {
        StoreRecoveryScreen(StoreRecoverySamples.reachable, onCheckAgain = {})
    }
}
