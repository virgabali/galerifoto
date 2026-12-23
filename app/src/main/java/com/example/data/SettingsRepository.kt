package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "photo_gallery_prefs"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val FAVORITE_FILTERS = stringSetPreferencesKey("favorite_filters")
        val HIDDEN_ALBUM_IDS = stringSetPreferencesKey("hidden_album_ids")
        val CREATED_ALBUM_NAMES = stringSetPreferencesKey("created_album_names")
        val FOLDER_SORT_FIELD = stringPreferencesKey("folder_sort_field")
        val FOLDER_SORT_ASCENDING = booleanPreferencesKey("folder_sort_ascending")
        val JPEG_QUALITY = intPreferencesKey("jpeg_quality")
    }

    val themeModeFlow: Flow<ThemeMode> = context.settingsDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.LIGHT
    }

    val languageModeFlow: Flow<LanguageMode> = context.settingsDataStore.data.map { prefs ->
        val raw = prefs[Keys.LANGUAGE_MODE]
        LanguageMode.entries.firstOrNull { it.name == raw } ?: LanguageMode.SYSTEM
    }

    val gridColumnsFlow: Flow<Int> = context.settingsDataStore.data.map { prefs ->
        (prefs[Keys.GRID_COLUMNS] ?: 3).coerceIn(2, 5)
    }

    val favoriteFiltersFlow: Flow<Set<String>> = context.settingsDataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_FILTERS] ?: emptySet()
    }

    val hiddenAlbumIdsFlow: Flow<Set<Long>> = context.settingsDataStore.data.map { prefs ->
        (prefs[Keys.HIDDEN_ALBUM_IDS] ?: emptySet()).mapNotNull { it.toLongOrNull() }.toSet()
    }

    val createdAlbumsFlow: Flow<Set<String>> = context.settingsDataStore.data.map { prefs ->
        prefs[Keys.CREATED_ALBUM_NAMES] ?: emptySet()
    }

    val folderSortFieldFlow: Flow<FolderSortField> = context.settingsDataStore.data.map { prefs ->
        val raw = prefs[Keys.FOLDER_SORT_FIELD]
        FolderSortField.entries.firstOrNull { it.name == raw } ?: FolderSortField.DATE_TAKEN
    }

    val folderSortAscendingFlow: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[Keys.FOLDER_SORT_ASCENDING] ?: false
    }

    val jpegQualityFlow: Flow<Int> = context.settingsDataStore.data.map { prefs ->
        val raw = prefs[Keys.JPEG_QUALITY] ?: 95
        JpegQuality.fromPercent(raw).percent
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE_MODE] = mode.name }
    }

    suspend fun setGridColumns(columns: Int) {
        context.settingsDataStore.edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(2, 5) }
    }

    suspend fun toggleFavoriteFilter(filterName: String) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_FILTERS] ?: emptySet()
            prefs[Keys.FAVORITE_FILTERS] = if (filterName in current) {
                current - filterName
            } else {
                current + filterName
            }
        }
    }

    suspend fun hideAlbums(bucketIds: Collection<Long>) {
        if (bucketIds.isEmpty()) return
        val strIds = bucketIds.map { it.toString() }.toSet()
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_ALBUM_IDS] ?: emptySet()
            prefs[Keys.HIDDEN_ALBUM_IDS] = current + strIds
        }
    }

    suspend fun unhideAlbums(bucketIds: Collection<Long>) {
        if (bucketIds.isEmpty()) return
        val strIds = bucketIds.map { it.toString() }.toSet()
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_ALBUM_IDS] ?: emptySet()
            prefs[Keys.HIDDEN_ALBUM_IDS] = current - strIds
        }
    }

    suspend fun addCreatedAlbum(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.CREATED_ALBUM_NAMES] ?: emptySet()
            prefs[Keys.CREATED_ALBUM_NAMES] = current + trimmed
        }
    }

    suspend fun removeCreatedAlbums(names: Collection<String>) {
        if (names.isEmpty()) return
        val lower = names.map { it.lowercase() }.toSet()
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.CREATED_ALBUM_NAMES] ?: emptySet()
            prefs[Keys.CREATED_ALBUM_NAMES] = current.filterNot { it.lowercase() in lower }.toSet()
        }
    }

    suspend fun setFolderSortField(field: FolderSortField) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.FOLDER_SORT_FIELD] = field.name
        }
    }

    suspend fun setFolderSortAscending(ascending: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.FOLDER_SORT_ASCENDING] = ascending
        }
    }

    suspend fun setJpegQuality(qualityPercent: Int) {
        val safe = JpegQuality.fromPercent(qualityPercent).percent
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.JPEG_QUALITY] = safe
        }
    }
}
