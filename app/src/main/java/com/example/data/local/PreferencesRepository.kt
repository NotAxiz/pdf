package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AiResponseLength
import com.example.domain.model.AppPreferences
import com.example.domain.model.PageLayoutMode
import com.example.domain.model.ReadingDirection
import com.example.domain.model.RenderQuality
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "folio_prefs")

@Singleton
class PreferencesRepository @Inject constructor(
  @ApplicationContext private val context: Context,
) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DYNAMIC_COLORS = booleanPreferencesKey("dynamic_colors")
    val ACCENT_PRESET = stringPreferencesKey("accent_preset")
    val DEFAULT_ZOOM = floatPreferencesKey("default_zoom")
    val READING_DIRECTION = stringPreferencesKey("reading_direction")
    val PAGE_LAYOUT = stringPreferencesKey("page_layout")
    val AUTO_FIT = booleanPreferencesKey("auto_fit")
    val FULL_SCREEN_DEFAULT = booleanPreferencesKey("full_screen_default")
    val READER_BRIGHTNESS = floatPreferencesKey("reader_brightness")
    val DARK_READING_MODE = booleanPreferencesKey("dark_reading_mode")
    val DEFAULT_SAVE_FOLDER = stringPreferencesKey("default_save_folder")
    val FILE_NAME_PREFIX = stringPreferencesKey("file_name_prefix")
    val RECENT_FILES_LIMIT = intPreferencesKey("recent_files_limit")
    val CONFIRM_BEFORE_DELETE = booleanPreferencesKey("confirm_before_delete")
    val RENDER_QUALITY = stringPreferencesKey("render_quality")
    val THUMBNAIL_CACHE_MB = intPreferencesKey("thumbnail_cache_mb")
    val MEMORY_OPTIMIZATION = booleanPreferencesKey("memory_optimization")
    val AI_ENABLED = booleanPreferencesKey("ai_enabled")
    val AI_LANGUAGE = stringPreferencesKey("ai_language")
    val AI_RESPONSE_LENGTH = stringPreferencesKey("ai_response_length")
    val REQUIRE_UPLOAD_CONSENT = booleanPreferencesKey("require_upload_consent")
  }

  val preferences: Flow<AppPreferences> =
    context.dataStore.data.map { prefs ->
      AppPreferences(
        themeMode =
          prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM,
        dynamicColors = prefs[Keys.DYNAMIC_COLORS] ?: false,
        accentPreset =
          prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() }
            ?: AccentPreset.SLATE_NAVY,
        defaultZoom = prefs[Keys.DEFAULT_ZOOM] ?: 1.0f,
        readingDirection =
          prefs[Keys.READING_DIRECTION]?.let {
            runCatching { ReadingDirection.valueOf(it) }.getOrNull()
          } ?: ReadingDirection.VERTICAL,
        pageLayout =
          prefs[Keys.PAGE_LAYOUT]?.let { runCatching { PageLayoutMode.valueOf(it) }.getOrNull() }
            ?: PageLayoutMode.CONTINUOUS,
        autoFit = prefs[Keys.AUTO_FIT] ?: true,
        fullScreenDefault = prefs[Keys.FULL_SCREEN_DEFAULT] ?: false,
        readerBrightness = prefs[Keys.READER_BRIGHTNESS] ?: -1f,
        darkReadingMode = prefs[Keys.DARK_READING_MODE] ?: false,
        defaultSaveFolderName = prefs[Keys.DEFAULT_SAVE_FOLDER] ?: "Workspace",
        fileNamePrefix = prefs[Keys.FILE_NAME_PREFIX] ?: "Folio_",
        recentFilesLimit = prefs[Keys.RECENT_FILES_LIMIT] ?: 20,
        confirmBeforeDelete = prefs[Keys.CONFIRM_BEFORE_DELETE] ?: true,
        renderQuality =
          prefs[Keys.RENDER_QUALITY]?.let { runCatching { RenderQuality.valueOf(it) }.getOrNull() }
            ?: RenderQuality.HIGH,
        thumbnailCacheMb = prefs[Keys.THUMBNAIL_CACHE_MB] ?: 64,
        memoryOptimization = prefs[Keys.MEMORY_OPTIMIZATION] ?: true,
        aiEnabled = prefs[Keys.AI_ENABLED] ?: true,
        aiLanguage = prefs[Keys.AI_LANGUAGE] ?: "English",
        aiResponseLength =
          prefs[Keys.AI_RESPONSE_LENGTH]?.let {
            runCatching { AiResponseLength.valueOf(it) }.getOrNull()
          } ?: AiResponseLength.BALANCED,
        requireUploadConsent = prefs[Keys.REQUIRE_UPLOAD_CONSENT] ?: true,
      )
    }

  suspend fun updateThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun updateDynamicColors(enabled: Boolean) {
    context.dataStore.edit { it[Keys.DYNAMIC_COLORS] = enabled }
  }

  suspend fun updateAccentPreset(preset: AccentPreset) {
    context.dataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
  }

  suspend fun updateDefaultZoom(zoom: Float) {
    context.dataStore.edit { it[Keys.DEFAULT_ZOOM] = zoom }
  }

  suspend fun updateReadingDirection(direction: ReadingDirection) {
    context.dataStore.edit { it[Keys.READING_DIRECTION] = direction.name }
  }

  suspend fun updatePageLayout(layout: PageLayoutMode) {
    context.dataStore.edit { it[Keys.PAGE_LAYOUT] = layout.name }
  }

  suspend fun updateAutoFit(autoFit: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_FIT] = autoFit }
  }

  suspend fun updateFullScreenDefault(fullScreen: Boolean) {
    context.dataStore.edit { it[Keys.FULL_SCREEN_DEFAULT] = fullScreen }
  }

  suspend fun updateReaderBrightness(brightness: Float) {
    context.dataStore.edit { it[Keys.READER_BRIGHTNESS] = brightness }
  }

  suspend fun updateDarkReadingMode(dark: Boolean) {
    context.dataStore.edit { it[Keys.DARK_READING_MODE] = dark }
  }

  suspend fun updateDefaultSaveFolder(folder: String) {
    context.dataStore.edit { it[Keys.DEFAULT_SAVE_FOLDER] = folder }
  }

  suspend fun updateFileNamePrefix(prefix: String) {
    context.dataStore.edit { it[Keys.FILE_NAME_PREFIX] = prefix }
  }

  suspend fun updateRecentFilesLimit(limit: Int) {
    context.dataStore.edit { it[Keys.RECENT_FILES_LIMIT] = limit }
  }

  suspend fun updateConfirmBeforeDelete(confirm: Boolean) {
    context.dataStore.edit { it[Keys.CONFIRM_BEFORE_DELETE] = confirm }
  }

  suspend fun updateRenderQuality(quality: RenderQuality) {
    context.dataStore.edit { it[Keys.RENDER_QUALITY] = quality.name }
  }

  suspend fun updateThumbnailCacheMb(mb: Int) {
    context.dataStore.edit { it[Keys.THUMBNAIL_CACHE_MB] = mb }
  }

  suspend fun updateMemoryOptimization(enabled: Boolean) {
    context.dataStore.edit { it[Keys.MEMORY_OPTIMIZATION] = enabled }
  }

  suspend fun updateAiEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AI_ENABLED] = enabled }
  }

  suspend fun updateAiLanguage(language: String) {
    context.dataStore.edit { it[Keys.AI_LANGUAGE] = language }
  }

  suspend fun updateAiResponseLength(length: AiResponseLength) {
    context.dataStore.edit { it[Keys.AI_RESPONSE_LENGTH] = length.name }
  }

  suspend fun updateRequireUploadConsent(require: Boolean) {
    context.dataStore.edit { it[Keys.REQUIRE_UPLOAD_CONSENT] = require }
  }
}
