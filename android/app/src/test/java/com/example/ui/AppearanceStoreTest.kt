package com.example.ui

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class AppearanceStoreTest {
    @get:Rule
    val folder = TemporaryFolder(File("build"))

    private suspend fun open(
        file: String,
        readLegacy: (() -> String?)? = null,
        check: suspend (StoredAppearance, DataStore<Preferences>) -> Unit
    ) {
        val job = SupervisorJob()
        val store = PreferenceDataStoreFactory.create(
            migrations = readLegacy?.let { listOf(AppearanceMigration(it)) }.orEmpty(),
            scope = CoroutineScope(Dispatchers.IO + job),
            produceFile = { File(folder.root, "$file.preferences_pb") }
        )
        try {
            withTimeout(10_000) { check(StoredAppearance(store), store) }
        } finally {
            job.cancelAndJoin()
        }
    }

    @Test
    fun oldDarkBecomesOledAndExplicitSystemNeverImportsAgain() = runBlocking {
        for ((legacy, expected) in listOf(
            null to ThemeMode.SYSTEM, "system" to ThemeMode.SYSTEM, "bad" to ThemeMode.SYSTEM,
            "dark" to ThemeMode.OLED, "light" to ThemeMode.LIGHT
        )) {
            val file = legacy ?: "absent"
            var reads = 0
            open(file, { reads++; legacy }) { source, store ->
                assertEquals(Appearance(expected), source.states.first())
                val snapshot = store.data.first()
                assertEquals(legacy, snapshot[originalKey])
                assertEquals(true, snapshot[importedKey])
                assertEquals(expected.storageValue, snapshot[appearanceKey])
                source.save(ThemeMode.SYSTEM)
            }
            open(file, { reads++; "dark" }) { source, store ->
                assertEquals(Appearance(ThemeMode.SYSTEM), source.states.first())
                assertEquals(legacy, store.data.first()[originalKey])
            }
            assertEquals(1, reads)
        }
    }

    @Test
    fun newRecordWinsAndInvalidValuesDoNotFallBackToLegacy() = runBlocking {
        for (mode in listOf("dark", "light", "oled", "system", "bad")) {
            open(mode) { _, store -> store.edit { it[appearanceKey] = mode } }
            open(mode, { error("Existing choice must win") }) { source, store ->
                assertEquals(Appearance(ThemeMode.fromStorage(mode)), source.states.first())
                assertEquals(mode, store.data.first()[appearanceKey])
                assertEquals(true, store.data.first()[importedKey])
            }
        }
    }

    @Test
    fun migrationFailureDoesNotMarkTheFileOrOverwritePreferences() = runBlocking {
        var blocked = true
        open("failed", { if (blocked) throw IOException("fixture") else "dark" }) { source, store ->
            assertEquals(Appearance(ThemeMode.SYSTEM, readFailed = true), source.states.first())
            val failure = runCatching { source.save(ThemeMode.LIGHT) }.exceptionOrNull()
            assertTrue(failure is IOException)
            blocked = false
            source.retryRead()
            assertEquals(Appearance(ThemeMode.OLED), source.states.first())
            assertEquals("dark", store.data.first()[originalKey])
            source.save(ThemeMode.LIGHT)
            assertEquals(Appearance(ThemeMode.LIGHT), source.states.first())
        }
        open("failed", { error("Unexpected second import") }) { source, _ ->
            assertEquals(Appearance(ThemeMode.LIGHT), source.states.first())
        }
    }

    @Test
    fun corruptedFileIsReportedButNeverReplacedByAnEmptyStore() = runBlocking {
        val file = File(folder.root, "broken.preferences_pb")
        val bytes = byteArrayOf(0x0a, 0x7f, 0x12)
        file.writeBytes(bytes)
        open("broken", { error("Never import over unreadable data") }) { source, _ ->
            assertEquals(Appearance(ThemeMode.SYSTEM, readFailed = true), source.states.first())
            assertTrue(runCatching { source.save(ThemeMode.SYSTEM) }.exceptionOrNull() is IOException)
        }
        assertTrue(file.readBytes().contentEquals(bytes))
    }

    @Test
    fun deliberateRollbackKeepsModernChoiceUnlessLegacyWasEdited() = runBlocking {
        for (choice in ThemeMode.entries) {
            val projection = AppearanceMigration.projection(choice)
            assertEquals(when (choice) {
                ThemeMode.DARK, ThemeMode.OLED -> "dark"
                ThemeMode.SYSTEM -> "system"
                ThemeMode.LIGHT -> "light"
            }, projection)
            for (changed in listOf(false, true)) {
                val file = choice.name + changed
                open(file, { "light" }) { source, store ->
                    source.save(choice)
                    // Only the future compatibility version writes this flag after a projection.
                    store.edit { it[AppearanceMigration.rollbackKey] = projection }
                }
                val legacy = if (!changed) projection else if (projection == "dark") "light" else "dark"
                open(file, { legacy }) { source, store ->
                    val expected = if (changed) ThemeMode.fromLegacy(legacy) else choice
                    assertEquals(Appearance(expected), source.states.first())
                    assertEquals("light", store.data.first()[originalKey])
                    assertFalse(store.data.first().contains(AppearanceMigration.rollbackKey))
                }
            }
        }
    }
}
