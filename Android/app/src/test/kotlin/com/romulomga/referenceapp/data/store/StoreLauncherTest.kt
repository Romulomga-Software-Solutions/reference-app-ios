package com.romulomga.referenceapp.data.store

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.romulomga.corekit.AppDispatchers
import io.github.romulomga.corekit.database.KeepCorruptDatabaseFactory
import io.github.romulomga.corekit.testing.RecordingAnalyticsSink
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A abertura do banco: pronta, a recuperação forçada, e um arquivo que não abre fica onde está. */
@RunWith(RobolectricTestRunner::class)
class StoreLauncherTest {
    private val file = File.createTempFile("store", ".db").also { it.delete() }
    private val analytics = RecordingAnalyticsSink()
    private val database = Room.databaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java, file.absolutePath)
        .openHelperFactory(KeepCorruptDatabaseFactory())
        .build()

    @After
    fun close() {
        database.close()
        file.delete()
    }

    @Test
    fun aHealthyDatabaseOpensOnce() = runTest {
        val launcher = StoreLauncher(database, analytics, AppDispatchers.all(Dispatchers.IO), backgroundScope)

        launcher.open()
        launcher.open(forceDegraded = true)

        assertTrue(launcher.ready())
        assertEquals(StoreLaunch.Ready, launcher.state.value)
    }

    @Test
    fun theRecoveryCanBeForced() = runTest {
        val launcher = StoreLauncher(database, analytics, AppDispatchers.all(Dispatchers.IO), backgroundScope)

        launcher.open(forceDegraded = true)

        assertFalse(launcher.ready())
    }

    @Test
    fun aFileThatDoesNotOpenIsKeptAndReported() = runTest {
        file.writeText("this is not a database, but someone's data")

        val launcher = StoreLauncher(database, analytics, AppDispatchers.all(Dispatchers.IO), backgroundScope)

        launcher.open()

        assertFalse(launcher.ready())
        assertTrue(file.readText().startsWith("this is not a database"))
        assertEquals(listOf("database did not open"), analytics.errors.map { it.context })
    }

    @Test
    fun theCheckLooksAtTheFolderAndTheFile() {
        assertTrue(StoreFiles(file).isReachable())
        assertFalse(StoreFiles(File("/no/such/folder/app.db")).isReachable())
    }
}
