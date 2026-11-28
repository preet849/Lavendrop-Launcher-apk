package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.LauncherPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lavendropDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lavendrop_preferences"
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LAYOUT_SEEDED = booleanPreferencesKey("layout_seeded")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val GRID_ROWS = intPreferencesKey("grid_rows")
        val PAGE_COUNT = intPreferencesKey("page_count")
    }

    val preferences: Flow<LauncherPrefs> = context.lavendropDataStore.data.map { prefs ->
        LauncherPrefs(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            layoutSeeded = prefs[Keys.LAYOUT_SEEDED] ?: false,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: LauncherPrefs.DEFAULT_COLUMNS)
                .coerceIn(LauncherPrefs.MIN_COLUMNS, LauncherPrefs.MAX_COLUMNS),
            gridRows = (prefs[Keys.GRID_ROWS] ?: LauncherPrefs.DEFAULT_ROWS)
                .coerceIn(LauncherPrefs.MIN_ROWS, LauncherPrefs.MAX_ROWS),
            pageCount = (prefs[Keys.PAGE_COUNT] ?: LauncherPrefs.DEFAULT_PAGES)
                .coerceIn(LauncherPrefs.MIN_PAGES, LauncherPrefs.MAX_PAGES)
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.lavendropDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLayoutSeeded(seeded: Boolean) {
        context.lavendropDataStore.edit { it[Keys.LAYOUT_SEEDED] = seeded }
    }

    suspend fun setGridSize(columns: Int, rows: Int) {
        context.lavendropDataStore.edit {
            it[Keys.GRID_COLUMNS] = columns.coerceIn(LauncherPrefs.MIN_COLUMNS, LauncherPrefs.MAX_COLUMNS)
            it[Keys.GRID_ROWS] = rows.coerceIn(LauncherPrefs.MIN_ROWS, LauncherPrefs.MAX_ROWS)
        }
    }

    suspend fun setPageCount(pages: Int) {
        context.lavendropDataStore.edit {
            it[Keys.PAGE_COUNT] = pages.coerceIn(LauncherPrefs.MIN_PAGES, LauncherPrefs.MAX_PAGES)
        }
    }
}
