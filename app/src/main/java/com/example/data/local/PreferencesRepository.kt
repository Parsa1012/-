package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.SortDirection
import com.example.data.model.SortOption
import com.example.data.model.ThemeMode
import com.example.data.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sfm_settings")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val SORT_DIRECTION = stringPreferencesKey("sort_direction")
        val SHOW_HIDDEN = booleanPreferencesKey("show_hidden")
        val USE_RECYCLE_BIN = booleanPreferencesKey("use_recycle_bin")
        val TRASH_DAYS = intPreferencesKey("trash_days")
        val SAF_TREE_URIS = stringSetPreferencesKey("saf_tree_uris")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            language = prefs[Keys.LANGUAGE] ?: "fa",
            themeMode = ThemeMode.entries.find { it.id == prefs[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM,
            viewMode = ViewMode.entries.find { it.id == prefs[Keys.VIEW_MODE] } ?: ViewMode.LIST,
            defaultSortOption = SortOption.entries.find { it.id == prefs[Keys.SORT_OPTION] } ?: SortOption.NAME,
            defaultSortDirection = SortDirection.entries.find { it.id == prefs[Keys.SORT_DIRECTION] } ?: SortDirection.ASC,
            showHiddenFiles = prefs[Keys.SHOW_HIDDEN] ?: false,
            useRecycleBin = prefs[Keys.USE_RECYCLE_BIN] ?: true,
            autoKeepTrashDays = prefs[Keys.TRASH_DAYS] ?: 30
        )
    }

    val safTreeUris: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.SAF_TREE_URIS] ?: emptySet()
    }

    suspend fun setLanguage(lang: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = lang }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setViewMode(mode: ViewMode) {
        context.dataStore.edit { it[Keys.VIEW_MODE] = mode.id }
    }

    suspend fun setDefaultSort(option: SortOption, direction: SortDirection) {
        context.dataStore.edit {
            it[Keys.SORT_OPTION] = option.id
            it[Keys.SORT_DIRECTION] = direction.id
        }
    }

    suspend fun setShowHiddenFiles(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_HIDDEN] = show }
    }

    suspend fun setUseRecycleBin(use: Boolean) {
        context.dataStore.edit { it[Keys.USE_RECYCLE_BIN] = use }
    }

    suspend fun setTrashDays(days: Int) {
        context.dataStore.edit { it[Keys.TRASH_DAYS] = days }
    }

    suspend fun addSafTreeUri(uri: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SAF_TREE_URIS]?.toMutableSet() ?: mutableSetOf()
            current.add(uri)
            prefs[Keys.SAF_TREE_URIS] = current
        }
    }

    suspend fun removeSafTreeUri(uri: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SAF_TREE_URIS]?.toMutableSet() ?: mutableSetOf()
            current.remove(uri)
            prefs[Keys.SAF_TREE_URIS] = current
        }
    }

    suspend fun resetSettings() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.THEME_MODE)
            prefs.remove(Keys.VIEW_MODE)
            prefs.remove(Keys.SORT_OPTION)
            prefs.remove(Keys.SORT_DIRECTION)
            prefs.remove(Keys.SHOW_HIDDEN)
            prefs.remove(Keys.USE_RECYCLE_BIN)
            prefs.remove(Keys.TRASH_DAYS)
        }
    }
}
