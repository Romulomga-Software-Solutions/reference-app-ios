package com.romulomga.referenceapp.feature.storerecovery

import com.romulomga.referenceapp.R
import com.romulomga.referenceapp.data.store.StoreFiles
import com.romulomga.referenceapp.support.collecting
import io.github.romulomga.corekit.testing.MainDispatcherRule
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class StoreRecoveryViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun theCheckSaysWhatItFound() = runTest {
        val reachable = StoreRecoveryViewModel(StoreFiles(File.createTempFile("store", ".db")))
        val unreachable = StoreRecoveryViewModel(StoreFiles(File("/no/such/folder/app.db")))

        collecting(reachable.state)
        collecting(unreachable.state)

        assertNull(reachable.state.value.checkMessage)

        reachable.checkAgain()
        unreachable.checkAgain()

        assertEquals(R.string.recovery_reachable, reachable.state.value.checkMessage)
        assertEquals(R.string.recovery_unreachable, unreachable.state.value.checkMessage)
    }
}
