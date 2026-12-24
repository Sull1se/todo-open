package com.example.ui

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import design0.platform.D0Preference
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

enum class ThemeMode(val storageValue: String, val preference: D0Preference) {
    SYSTEM("system", D0Preference.System),
    LIGHT("light", D0Preference.Light),
    DARK("dark", D0Preference.Dark),
    OLED("oled", D0Preference.Oled);

    companion object {
        fun fromStorage(value: String?) = entries.firstOrNull { it.storageValue == value } ?: SYSTEM

        // The old "dark" option explicitly promised pure black. System dark did not.
        internal fun fromLegacy(value: String?) = when (value) {
            "dark" -> OLED
            "light" -> LIGHT
            else -> SYSTEM
        }
    }
}

data class Appearance(val mode: ThemeMode, val readFailed: Boolean = false)

interface AppearanceSource {
    val states: Flow<Appearance>
    suspend fun save(mode: ThemeMode)
    fun retryRead()
}

internal val appearanceKey = stringPreferencesKey("theme")
internal val importedKey = booleanPreferencesKey("legacy_imported")
internal val originalKey = stringPreferencesKey("legacy_snapshot")

/** One DataStore transaction records the original setting, the new preference and the marker.
 *  A future compatibility build may explicitly request re-import after a round trip to old code.
 *  Without that flag even an explicit System selection must never consult SharedPreferences again.
 */
internal class AppearanceMigration(private val readLegacy: () -> String?) : DataMigration<Preferences> {
    companion object {
        internal val rollbackKey = stringPreferencesKey("legacy_projection")

        internal fun projection(mode: ThemeMode): String =
            if (mode == ThemeMode.OLED) "dark" else mode.storageValue
    }

    override suspend fun shouldMigrate(currentData: Preferences) =
        currentData.asMap()[importedKey] != true || currentData.asMap().containsKey(rollbackKey)

    override suspend fun migrate(currentData: Preferences): Preferences {
        val next = currentData.toMutablePreferences()
        val projection = currentData.asMap()[rollbackKey] as? String
        if (!currentData.asMap().containsKey(appearanceKey) || projection != null) {
            val old = readLegacy()
            if (projection == null && old != null) next[originalKey] = old
            if (projection == null || old != projection || !currentData.asMap().containsKey(appearanceKey)) {
                next[appearanceKey] = ThemeMode.fromLegacy(old).storageValue
            }
        }
        next.remove(rollbackKey)
        next[importedKey] = true
        return next.toPreferences()
    }

    override suspend fun cleanUp() = Unit // Keep the old key intact for compatibility.
}

private val Context.todoAppearanceStore by preferencesDataStore(
    name = "todo_design0",
    produceMigrations = { context ->
        listOf(AppearanceMigration {
            context.getSharedPreferences("todo_prefs", Context.MODE_PRIVATE)
                .all["appearance_mode"] as? String
        })
    }
)

internal class StoredAppearance(private val store: DataStore<Preferences>) : AppearanceSource {
    private val revision = MutableStateFlow(0L)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override val states = revision.flatMapLatest {
        store.data.map { data ->
            Appearance(ThemeMode.fromStorage(data.asMap()[appearanceKey] as? String))
        }.catch { error ->
            if (error !is IOException && error !is SecurityException) throw error
            // Do not replace the unreadable file or mark the legacy import complete.
            emit(Appearance(ThemeMode.SYSTEM, readFailed = true))
        }
    }.distinctUntilChanged()

    override suspend fun save(mode: ThemeMode) {
        store.edit {
            it[appearanceKey] = mode.storageValue
            it[importedKey] = true
        }
        retryRead() // Reactivate any collectors whose last read failed.
    }

    override fun retryRead() = revision.update { it + 1 }

    companion object {
        @Volatile private var instance: StoredAppearance? = null

        fun get(context: Context): StoredAppearance = instance ?: synchronized(this) {
            instance ?: StoredAppearance(context.applicationContext.todoAppearanceStore)
                .also { instance = it }
        }
    }
}
