package com.example.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DocumentRepository
import com.example.data.local.PreferencesRepository
import com.example.data.pdf.PdfReaderEngine
import com.example.data.pdf.PdfWorkspaceStorage
import com.example.domain.model.AiResponseLength
import com.example.domain.model.AppPreferences
import com.example.domain.model.PageLayoutMode
import com.example.domain.model.ReadingDirection
import com.example.domain.model.RenderQuality
import com.example.domain.model.StorageUsageInfo
import com.example.ui.components.formatFileSize
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
  val preferences: AppPreferences = AppPreferences(),
  val storageUsage: StorageUsageInfo = StorageUsageInfo(0L, 0L, 0L, 1L, 0),
  val statusMessage: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
  private val preferencesRepository: PreferencesRepository,
  private val documentRepository: DocumentRepository,
  private val storage: PdfWorkspaceStorage,
  private val readerEngine: PdfReaderEngine,
) : ViewModel() {

  private val refreshTick = MutableStateFlow(0)
  private val statusMessage = MutableStateFlow<String?>(null)

  val uiState: StateFlow<SettingsUiState> =
    combine(
        preferencesRepository.preferences,
        documentRepository.observeAllDocuments(),
        refreshTick,
        statusMessage,
      ) { prefs, docs, _, msg ->
        SettingsUiState(
          preferences = prefs,
          storageUsage = storage.getStorageUsage(docs.size),
          statusMessage = msg,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
      )

  fun clearMessage() {
    statusMessage.value = null
  }

  fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { preferencesRepository.updateThemeMode(mode) }

  fun setDynamicColors(enabled: Boolean) = viewModelScope.launch { preferencesRepository.updateDynamicColors(enabled) }

  fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { preferencesRepository.updateAccentPreset(preset) }

  fun setDefaultZoom(zoom: Float) = viewModelScope.launch { preferencesRepository.updateDefaultZoom(zoom) }

  fun setReadingDirection(dir: ReadingDirection) = viewModelScope.launch { preferencesRepository.updateReadingDirection(dir) }

  fun setPageLayout(layout: PageLayoutMode) = viewModelScope.launch { preferencesRepository.updatePageLayout(layout) }

  fun setAutoFit(autoFit: Boolean) = viewModelScope.launch { preferencesRepository.updateAutoFit(autoFit) }

  fun setFullScreenDefault(enabled: Boolean) = viewModelScope.launch { preferencesRepository.updateFullScreenDefault(enabled) }

  fun setReaderBrightness(brightness: Float) = viewModelScope.launch { preferencesRepository.updateReaderBrightness(brightness) }

  fun setDarkReadingMode(enabled: Boolean) = viewModelScope.launch { preferencesRepository.updateDarkReadingMode(enabled) }

  fun setDefaultSaveFolder(folder: String) = viewModelScope.launch { preferencesRepository.updateDefaultSaveFolder(folder) }

  fun setFileNamePrefix(prefix: String) = viewModelScope.launch { preferencesRepository.updateFileNamePrefix(prefix) }

  fun setRecentFilesLimit(limit: Int) = viewModelScope.launch { preferencesRepository.updateRecentFilesLimit(limit) }

  fun setConfirmBeforeDelete(confirm: Boolean) = viewModelScope.launch { preferencesRepository.updateConfirmBeforeDelete(confirm) }

  fun setRenderQuality(quality: RenderQuality) = viewModelScope.launch { preferencesRepository.updateRenderQuality(quality) }

  fun setThumbnailCacheMb(mb: Int) = viewModelScope.launch { preferencesRepository.updateThumbnailCacheMb(mb) }

  fun setMemoryOptimization(enabled: Boolean) = viewModelScope.launch { preferencesRepository.updateMemoryOptimization(enabled) }

  fun setAiEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.updateAiEnabled(enabled) }

  fun setAiLanguage(lang: String) = viewModelScope.launch { preferencesRepository.updateAiLanguage(lang) }

  fun setAiResponseLength(length: AiResponseLength) = viewModelScope.launch { preferencesRepository.updateAiResponseLength(length) }

  fun setRequireUploadConsent(require: Boolean) = viewModelScope.launch { preferencesRepository.updateRequireUploadConsent(require) }

  fun clearTempFiles() {
    viewModelScope.launch {
      val freed = storage.clearTemporaryFiles()
      refreshTick.value++
      statusMessage.value = "Cleared ${formatFileSize(freed)} of temporary files."
    }
  }

  fun clearThumbnailAndCache() {
    viewModelScope.launch {
      readerEngine.clearMemoryCache()
      val freed = storage.clearThumbnailAndCache()
      refreshTick.value++
      statusMessage.value = "Cleared ${formatFileSize(freed)} of thumbnail & render cache."
    }
  }
}
