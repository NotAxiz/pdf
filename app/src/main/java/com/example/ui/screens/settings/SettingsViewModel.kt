package com.example.ui.screens.settings

import android.content.Context
import android.content.pm.PackageInfo
import android.os.Build
import android.os.PowerManager
import androidx.datastore.preferences.core.MutablePreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DocumentRepository
import com.example.data.local.PreferencesRepository
import com.example.data.notifications.FolioNotificationCategory
import com.example.data.notifications.FolioNotificationManager
import com.example.data.pdf.PdfWorkspaceStorage
import com.example.data.security.AppLockManager
import com.example.domain.model.AiExplanationStyle
import com.example.domain.model.AiResponseLength
import com.example.domain.model.AiSummaryDetail
import com.example.domain.model.AppPreferences
import com.example.domain.model.ButtonAppearanceStyle
import com.example.domain.model.CardAppearanceStyle
import com.example.domain.model.ComponentShapeStyle
import com.example.domain.model.CompressionPreset
import com.example.domain.model.FileGroupBy
import com.example.domain.model.FileViewMode
import com.example.domain.model.FolderDisplayStyle
import com.example.domain.model.IconPackStyle
import com.example.domain.model.ImageScaleMode
import com.example.domain.model.LayoutDirectionPref
import com.example.domain.model.NavBarStyle
import com.example.domain.model.OpenBehavior
import com.example.domain.model.OutputNamingPattern
import com.example.domain.model.PageLayoutMode
import com.example.domain.model.PageOrientation
import com.example.domain.model.PageTransitionStyle
import com.example.domain.model.PdfPageSize
import com.example.domain.model.PdfToolId
import com.example.domain.model.ReaderFitMode
import com.example.domain.model.ReaderReadingMode
import com.example.domain.model.ReaderToolbarAction
import com.example.domain.model.ReadingDirection
import com.example.domain.model.RenderQuality
import com.example.domain.model.SortBy
import com.example.domain.model.StorageUsageInfo
import com.example.domain.model.ThumbnailSizePref
import com.example.domain.model.ToolbarAppearanceStyle
import com.example.domain.model.ToolbarLabelMode
import com.example.domain.model.UiDensity
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.DecimalFormat
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppBuildMetadata(
  val appName: String = "FolioPDF",
  val versionName: String = "1.0",
  val versionCode: Long = 1L,
  val packageName: String = "com.example",
  val minSdk: Int = 24,
  val targetSdk: Int = 36,
)

data class SettingsUiState(
  val preferences: AppPreferences = AppPreferences(),
  val appearanceDraft: AppPreferences = AppPreferences(),
  val hasUnsavedAppearanceChanges: Boolean = false,
  val storageUsage: StorageUsageInfo = StorageUsageInfo(0L, 0L, 0L, 1L, 0, 0L, 0L),
  val biometricAvailable: Boolean = false,
  val notificationPermissionGranted: Boolean = true,
  val isBatteryOptimizationIgnored: Boolean = false,
  val appBuildMetadata: AppBuildMetadata = AppBuildMetadata(),
  val statusMessage: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
  @ApplicationContext private val context: Context,
  private val preferencesRepository: PreferencesRepository,
  private val documentRepository: DocumentRepository,
  private val storage: PdfWorkspaceStorage,
  private val appLockManager: AppLockManager,
  private val notificationManager: FolioNotificationManager,
) : ViewModel() {

  private val _draftAppearance = MutableStateFlow<AppPreferences?>(null)
  private val _statusMessage = MutableStateFlow<String?>(null)
  private val _storageUsage = MutableStateFlow(StorageUsageInfo(0L, 0L, 0L, 1L, 0, 0L, 0L))
  private val _uiState = MutableStateFlow(SettingsUiState())
  val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

  init {
    val buildMeta = readPackageMetadata()
    viewModelScope.launch {
      combine(
        preferencesRepository.preferences,
        _draftAppearance,
        _storageUsage,
        _statusMessage,
      ) { prefs, draft, usage, msg ->
        val effectiveDraft = draft ?: prefs
        val dirty = draft != null && hasAppearanceDiff(draft, prefs)
        SettingsUiState(
          preferences = prefs,
          appearanceDraft = effectiveDraft,
          hasUnsavedAppearanceChanges = dirty,
          storageUsage = usage,
          biometricAvailable = appLockManager.isBiometricReady(),
          notificationPermissionGranted = notificationManager.hasNotificationPermission(),
          isBatteryOptimizationIgnored = checkBatteryOptimizationIgnored(),
          appBuildMetadata = buildMeta,
          statusMessage = msg,
        )
      }.collect { _uiState.value = it }
    }
    refreshSystemMetrics()
  }

  fun refreshSystemMetrics() {
    viewModelScope.launch {
      val count = documentRepository.observeAllDocuments().first().size
      _storageUsage.value = storage.getStorageUsage(count)
      _uiState.update {
        it.copy(
          biometricAvailable = appLockManager.isBiometricReady(),
          notificationPermissionGranted = notificationManager.hasNotificationPermission(),
          isBatteryOptimizationIgnored = checkBatteryOptimizationIgnored(),
        )
      }
    }
  }

  fun clearMessage() {
    _statusMessage.value = null
  }

  // --- Appearance Live Draft & Apply / Reset ---

  fun updateAppearanceDraft(transform: (AppPreferences) -> AppPreferences) {
    val base = _draftAppearance.value ?: _uiState.value.preferences
    _draftAppearance.value = transform(base)
  }

  fun applyAppearanceDraft() {
    val draft = _draftAppearance.value ?: return
    viewModelScope.launch {
      preferencesRepository.saveAppearance(draft)
      _draftAppearance.value = null
      _statusMessage.value = "Appearance theme applied"
    }
  }

  fun discardAppearanceDraft() {
    _draftAppearance.value = null
  }

  fun resetAppearanceColors() {
    updateAppearanceDraft {
      it.copy(
        dynamicColors = false,
        accentPreset = AccentPreset.SLATE_NAVY,
        customPrimaryArgb = 0xFF1B3B5AL,
        customBackgroundArgb = null,
        customSurfaceArgb = null,
      )
    }
  }

  fun resetAllAppearance() {
    viewModelScope.launch {
      preferencesRepository.resetAppearance()
      _draftAppearance.value = null
      _statusMessage.value = "Appearance reset to defaults"
    }
  }

  // --- Generic Preference Mutation Helper ---

  private fun mutatePrefs(block: (MutablePreferences, PreferencesRepository.KeysRef) -> Unit) {
    viewModelScope.launch { preferencesRepository.editPreferences(block) }
  }

  // --- Reader & Reading Experience ---

  fun setDefaultZoom(zoom: Float) =
    mutatePrefs { p, k -> p[k.DEFAULT_ZOOM] = zoom.coerceIn(0.5f, 3.0f) }

  fun setReaderFitMode(mode: ReaderFitMode) =
    mutatePrefs { p, k ->
      p[k.READER_FIT_MODE] = mode.name
      p[k.AUTO_FIT] = mode != ReaderFitMode.CUSTOM_ZOOM
    }

  fun setReadingDirection(dir: ReadingDirection) =
    mutatePrefs { p, k -> p[k.READING_DIRECTION] = dir.name }

  fun setPageLayout(layout: PageLayoutMode) =
    mutatePrefs { p, k -> p[k.PAGE_LAYOUT] = layout.name }

  fun setPageTransition(style: PageTransitionStyle) =
    mutatePrefs { p, k -> p[k.PAGE_TRANSITION] = style.name }

  fun setLayoutDirectionPref(dir: LayoutDirectionPref) =
    mutatePrefs { p, k -> p[k.LAYOUT_DIRECTION] = dir.name }

  fun setPageSpacingDp(dp: Int) =
    mutatePrefs { p, k -> p[k.PAGE_SPACING_DP] = dp.coerceIn(0, 32) }

  fun setReaderReadingMode(mode: ReaderReadingMode) =
    mutatePrefs { p, k ->
      p[k.READER_READING_MODE] = mode.name
      p[k.DARK_READING_MODE] = mode == ReaderReadingMode.NIGHT
    }

  fun setCustomPdfBgArgb(argb: Long) =
    mutatePrefs { p, k ->
      p[k.CUSTOM_PDF_BG_ARGB] = argb
      p[k.READER_READING_MODE] = ReaderReadingMode.CUSTOM.name
    }

  fun setCustomPdfTextTintArgb(argb: Long) =
    mutatePrefs { p, k ->
      p[k.CUSTOM_PDF_TEXT_ARGB] = argb
      p[k.APPLY_CUSTOM_PDF_TEXT_TINT] = true
    }

  fun setApplyCustomPdfTextTint(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.APPLY_CUSTOM_PDF_TEXT_TINT] = enabled }

  fun setFullScreenDefault(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.FULL_SCREEN_DEFAULT] = enabled }

  fun setKeepScreenAwake(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.KEEP_SCREEN_AWAKE] = enabled }

  fun setRememberLastPosition(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.REMEMBER_LAST_POS] = enabled }

  fun setRememberZoomLevel(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.REMEMBER_ZOOM] = enabled }

  fun setShowPageNumbers(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.SHOW_PAGE_NUMBERS] = enabled }

  fun setShowReadingProgress(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.SHOW_READING_PROGRESS] = enabled }

  fun setShowPageThumbnails(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.SHOW_PAGE_THUMBNAILS] = enabled }

  fun setShowBookmarksPanel(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.SHOW_BOOKMARKS_PANEL] = enabled }

  fun setReaderBrightness(brightness: Float) =
    mutatePrefs { p, k -> p[k.READER_BRIGHTNESS] = brightness }

  // --- Toolbar & Controls ---

  fun toggleToolbarActionVisibility(action: ReaderToolbarAction) {
    val current = _uiState.value.preferences.hiddenToolbarActions
    val next =
      if (action in current) current - action
      else if (ReaderToolbarAction.entries.size - current.size > 2) current + action
      else {
        _statusMessage.value = "Keep at least 2 toolbar actions visible"
        return
      }
    mutatePrefs { p, k -> p[k.HIDDEN_TOOLBAR_ACTIONS] = next.joinToString(",") { it.name } }
  }

  fun moveToolbarAction(fromIndex: Int, toIndex: Int) {
    val list = _uiState.value.preferences.toolbarActionOrder.toMutableList()
    if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
    val moved = list.removeAt(fromIndex)
    list.add(toIndex, moved)
    mutatePrefs { p, k -> p[k.TOOLBAR_ORDER] = list.joinToString(",") { it.name } }
  }

  fun toggleQuickAccessTool(toolId: PdfToolId) {
    val current = _uiState.value.preferences.quickAccessTools
    val next =
      if (toolId in current) {
        if (current.size <= 2) {
          _statusMessage.value = "Keep at least 2 quick tools pinned"
          return
        }
        current - toolId
      } else {
        current + toolId
      }
    mutatePrefs { p, k -> p[k.QUICK_ACCESS_TOOLS] = next.joinToString(",") { it.name } }
  }

  fun toggleQuickActionMenuItem(action: ReaderToolbarAction) {
    val current = _uiState.value.preferences.quickActionMenuItems
    val next = if (action in current) current - action else current + action
    mutatePrefs { p, k -> p[k.QUICK_ACTION_MENU] = next.joinToString(",") { it.name } }
  }

  fun setToolbarLabelMode(mode: ToolbarLabelMode) =
    mutatePrefs { p, k -> p[k.TOOLBAR_LABEL_MODE] = mode.name }

  fun setCompactToolbar(compact: Boolean) =
    mutatePrefs { p, k -> p[k.COMPACT_TOOLBAR] = compact }

  // --- File Management ---

  fun setDefaultFileView(mode: FileViewMode) =
    mutatePrefs { p, k -> p[k.DEFAULT_FILE_VIEW] = mode.name }

  fun setGridColumnCount(cols: Int) =
    mutatePrefs { p, k -> p[k.GRID_COLUMNS] = cols.coerceIn(2, 4) }

  fun setThumbnailSize(size: ThumbnailSizePref) =
    mutatePrefs { p, k -> p[k.THUMBNAIL_SIZE] = size.name }

  fun setFolderDisplayStyle(style: FolderDisplayStyle) =
    mutatePrefs { p, k -> p[k.FOLDER_DISPLAY_STYLE] = style.name }

  fun setDefaultSortBy(sortBy: SortBy) =
    mutatePrefs { p, k -> p[k.DEFAULT_SORT_BY] = sortBy.name }

  fun setDefaultSortAscending(asc: Boolean) =
    mutatePrefs { p, k -> p[k.DEFAULT_SORT_ASC] = asc }

  fun setGroupFilesBy(groupBy: FileGroupBy) =
    mutatePrefs { p, k -> p[k.GROUP_FILES_BY] = groupBy.name }

  fun setShowFileExtensions(show: Boolean) =
    mutatePrefs { p, k -> p[k.SHOW_EXTENSIONS] = show }

  fun setShowHiddenFiles(show: Boolean) =
    mutatePrefs { p, k -> p[k.SHOW_HIDDEN_FILES] = show }

  fun setShowFileSizes(show: Boolean) =
    mutatePrefs { p, k -> p[k.SHOW_FILE_SIZES] = show }

  fun setShowModificationDates(show: Boolean) =
    mutatePrefs { p, k -> p[k.SHOW_MOD_DATES] = show }

  fun setDefaultSaveFolder(folder: String) =
    mutatePrefs { p, k -> p[k.DEFAULT_SAVE_FOLDER] = folder }

  fun setFileNamePrefix(prefix: String) =
    mutatePrefs { p, k -> p[k.FILE_NAME_PREFIX] = prefix.ifBlank { "Folio_" } }

  fun setRecentFilesLimit(limit: Int) =
    mutatePrefs { p, k -> p[k.RECENT_FILES_LIMIT] = limit }

  fun setDefaultOpenBehavior(behavior: OpenBehavior) =
    mutatePrefs { p, k -> p[k.DEFAULT_OPEN_BEHAVIOR] = behavior.name }

  fun setConfirmBeforeDelete(confirm: Boolean) =
    mutatePrefs { p, k -> p[k.CONFIRM_BEFORE_DELETE] = confirm }

  // --- PDF Processing ---

  fun setDefaultCompressionPreset(preset: CompressionPreset) =
    mutatePrefs { p, k -> p[k.DEFAULT_COMPRESSION] = preset.name }

  fun setDefaultImageExportExt(ext: String) =
    mutatePrefs { p, k -> p[k.DEFAULT_IMAGE_EXT] = ext }

  fun setDefaultImageQuality(quality: Int) =
    mutatePrefs { p, k -> p[k.DEFAULT_IMAGE_QUALITY] = quality.coerceIn(40, 100) }

  fun setDefaultPageSize(size: PdfPageSize) =
    mutatePrefs { p, k -> p[k.DEFAULT_PAGE_SIZE] = size.name }

  fun setDefaultOrientation(orientation: PageOrientation) =
    mutatePrefs { p, k -> p[k.DEFAULT_ORIENTATION] = orientation.name }

  fun setDefaultMarginPt(marginPt: Float) =
    mutatePrefs { p, k -> p[k.DEFAULT_MARGIN_PT] = marginPt.coerceIn(0f, 72f) }

  fun setDefaultImageScaleMode(mode: ImageScaleMode) =
    mutatePrefs { p, k -> p[k.DEFAULT_IMAGE_SCALE] = mode.name }

  fun setOutputNamingPattern(pattern: OutputNamingPattern) =
    mutatePrefs { p, k -> p[k.OUTPUT_NAMING_PATTERN] = pattern.name }

  fun setPreserveOriginals(preserve: Boolean) =
    mutatePrefs { p, k -> p[k.PRESERVE_ORIGINALS] = preserve }

  fun setAutoOpenProcessedPdf(autoOpen: Boolean) =
    mutatePrefs { p, k -> p[k.AUTO_OPEN_PROCESSED] = autoOpen }

  fun setConfirmBeforeOverwrite(confirm: Boolean) =
    mutatePrefs { p, k -> p[k.CONFIRM_OVERWRITE] = confirm }

  // --- AI Assistant ---

  fun setAiEnabled(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.AI_ENABLED] = enabled }

  fun setAiLanguage(lang: String) =
    mutatePrefs { p, k -> p[k.AI_LANGUAGE] = lang }

  fun setAiResponseLength(len: AiResponseLength) =
    mutatePrefs { p, k -> p[k.AI_RESPONSE_LENGTH] = len.name }

  fun setAiSummaryDetail(detail: AiSummaryDetail) =
    mutatePrefs { p, k -> p[k.AI_SUMMARY_DETAIL] = detail.name }

  fun setAiExplanationStyle(style: AiExplanationStyle) =
    mutatePrefs { p, k -> p[k.AI_EXPLANATION_STYLE] = style.name }

  fun setAiIncludeDocumentContext(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.AI_DOC_CONTEXT] = enabled }

  fun setAiIncludePageReferences(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.AI_PAGE_REFS] = enabled }

  fun setAiAutoDetectLanguage(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.AI_AUTO_DETECT_LANG] = enabled }

  fun setRequireUploadConsent(required: Boolean) =
    mutatePrefs { p, k -> p[k.REQUIRE_UPLOAD_CONSENT] = required }

  fun clearAiHistory() {
    viewModelScope.launch {
      preferencesRepository.markAiHistoryCleared()
      _statusMessage.value = "AI conversation history cleared"
    }
  }

  // --- Privacy & Security ---

  fun setPinAndEnableLock(pin: String) {
    if (pin.length !in 4..8 || !pin.all { it.isDigit() }) {
      _statusMessage.value = "PIN must be 4 to 8 digits"
      return
    }
    val hash = appLockManager.hashPin(pin)
    mutatePrefs { p, k ->
      p[k.APP_PIN_HASH] = hash
      p[k.APP_LOCK_ENABLED] = true
    }
    _statusMessage.value = "App PIN protection enabled"
  }

  fun disableAppLock() {
    mutatePrefs { p, k ->
      p[k.APP_LOCK_ENABLED] = false
      p[k.BIOMETRIC_UNLOCK] = false
      p[k.APP_PIN_HASH] = ""
    }
    _statusMessage.value = "App Lock disabled"
  }

  fun setAppLockEnabled(enabled: Boolean) {
    if (enabled && _uiState.value.preferences.appPinHash.isNullOrBlank()) {
      _statusMessage.value = "Set a 4-digit PIN first to turn on App Lock"
      return
    }
    mutatePrefs { p, k -> p[k.APP_LOCK_ENABLED] = enabled }
  }

  fun setBiometricUnlockEnabled(enabled: Boolean) {
    if (enabled && !appLockManager.isBiometricReady()) {
      _statusMessage.value = "No enrolled biometrics detected on this device"
      return
    }
    mutatePrefs { p, k -> p[k.BIOMETRIC_UNLOCK] = enabled }
  }

  fun setAutoLockTimeoutSec(seconds: Int) =
    mutatePrefs { p, k -> p[k.AUTO_LOCK_TIMEOUT] = seconds }

  fun setHideSensitiveThumbnails(hide: Boolean) =
    mutatePrefs { p, k -> p[k.HIDE_SENSITIVE_THUMBS] = hide }

  fun setSecureExternalOpenPrompt(prompt: Boolean) =
    mutatePrefs { p, k -> p[k.SECURE_EXTERNAL_OPEN] = prompt }

  fun clearRecentDocumentsHistory() {
    viewModelScope.launch {
      documentRepository.clearRecentHistory()
      _statusMessage.value = "Recent reading history cleared"
    }
  }

  // --- Notifications ---

  fun setNotifyProcessingCompleted(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.NOTIFY_DONE] = enabled }

  fun setNotifyProcessingFailed(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.NOTIFY_FAILED] = enabled }

  fun setNotifyOcrCompleted(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.NOTIFY_OCR] = enabled }

  fun setNotifyConversionCompleted(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.NOTIFY_CONVERT] = enabled }

  fun setNotifyAiCompleted(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.NOTIFY_AI] = enabled }

  fun setNotifyBackgroundProgress(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.NOTIFY_PROGRESS] = enabled }

  fun setNotifyStorageWarnings(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.NOTIFY_STORAGE] = enabled }

  fun sendTestNotification() {
    viewModelScope.launch {
      if (!notificationManager.hasNotificationPermission()) {
        _statusMessage.value = "Grant notification permission first"
        return@launch
      }
      notificationManager.notifyIfEnabled(
        category = FolioNotificationCategory.PROCESSING_COMPLETED,
        title = "FolioPDF Alerts Active",
        message = "You will be notified here when batch PDF tasks finish.",
        notificationId = 999,
      )
      _statusMessage.value = "Test notification dispatched (if Processing Completed is enabled)"
    }
  }

  // --- Storage & Performance ---

  fun setAutoCacheCleanup(enabled: Boolean) {
    mutatePrefs { p, k -> p[k.AUTO_CACHE_CLEANUP] = enabled }
    if (enabled) {
      viewModelScope.launch {
        storage.autoTrimCacheIfNeeded(_uiState.value.preferences.thumbnailCacheMb)
        refreshSystemMetrics()
      }
    }
  }

  fun setRenderQuality(quality: RenderQuality) =
    mutatePrefs { p, k -> p[k.RENDER_QUALITY] = quality.name }

  fun setThumbnailQuality(quality: RenderQuality) =
    mutatePrefs { p, k -> p[k.THUMBNAIL_QUALITY] = quality.name }

  fun setThumbnailCacheMb(mb: Int) =
    mutatePrefs { p, k -> p[k.THUMBNAIL_CACHE_MB] = mb }

  fun setMemoryOptimization(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.MEMORY_OPTIMIZATION] = enabled }

  fun setBatterySafeBackgroundWork(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.BATTERY_SAFE_WORK] = enabled }

  fun clearTempFiles() {
    viewModelScope.launch {
      val freed = storage.clearTemporaryFiles()
      refreshSystemMetrics()
      _statusMessage.value = "Cleared ${formatBytes(freed)} of temporary files"
    }
  }

  fun clearThumbnailAndCache() {
    viewModelScope.launch {
      val freed = storage.clearThumbnailAndCache()
      refreshSystemMetrics()
      _statusMessage.value = "Cleared ${formatBytes(freed)} of thumbnails and cache"
    }
  }

  // --- Accessibility ---

  fun setFontScaleMultiplier(scale: Float) =
    mutatePrefs { p, k -> p[k.FONT_SCALE_MULT] = scale.coerceIn(0.85f, 1.4f) }

  fun setUiDensity(density: UiDensity) =
    mutatePrefs { p, k -> p[k.UI_DENSITY] = density.name }

  fun setLargerTouchTargets(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.LARGER_TOUCH_TARGETS] = enabled }

  fun setHighContrastMode(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.HIGH_CONTRAST_MODE] = enabled }

  fun setReduceAnimations(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.REDUCE_ANIMATIONS] = enabled }

  fun setHapticFeedbackEnabled(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.HAPTIC_FEEDBACK] = enabled }

  fun setImprovedIconLabels(enabled: Boolean) =
    mutatePrefs { p, k -> p[k.IMPROVED_ICON_LABELS] = enabled }

  // --- Category & Global Resets ---

  fun resetCategory(category: SettingsCategory) {
    val def = AppPreferences()
    when (category) {
      SettingsCategory.APPEARANCE -> resetAllAppearance()
      SettingsCategory.PDF_READER ->
        mutatePrefs { p, k ->
          p[k.DEFAULT_ZOOM] = def.defaultZoom
          p[k.READER_FIT_MODE] = def.readerFitMode.name
          p[k.READING_DIRECTION] = def.readingDirection.name
          p[k.PAGE_LAYOUT] = def.pageLayout.name
          p[k.PAGE_TRANSITION] = def.pageTransition.name
          p[k.LAYOUT_DIRECTION] = def.layoutDirectionPref.name
          p[k.PAGE_SPACING_DP] = def.pageSpacingDp
          p[k.AUTO_FIT] = def.autoFit
          _statusMessage.value = "PDF Reader layout reset to defaults"
        }
      SettingsCategory.READING_EXPERIENCE ->
        mutatePrefs { p, k ->
          p[k.READER_READING_MODE] = def.readerReadingMode.name
          p[k.CUSTOM_PDF_BG_ARGB] = def.customPdfBgArgb
          p[k.CUSTOM_PDF_TEXT_ARGB] = def.customPdfTextTintArgb
          p[k.APPLY_CUSTOM_PDF_TEXT_TINT] = def.applyCustomPdfTextTint
          p[k.FULL_SCREEN_DEFAULT] = def.fullScreenDefault
          p[k.KEEP_SCREEN_AWAKE] = def.keepScreenAwake
          p[k.REMEMBER_LAST_POS] = def.rememberLastPosition
          p[k.REMEMBER_ZOOM] = def.rememberZoomLevel
          p[k.SHOW_PAGE_NUMBERS] = def.showPageNumbers
          p[k.SHOW_READING_PROGRESS] = def.showReadingProgress
          p[k.SHOW_PAGE_THUMBNAILS] = def.showPageThumbnails
          p[k.SHOW_BOOKMARKS_PANEL] = def.showBookmarksPanel
          p[k.READER_BRIGHTNESS] = def.readerBrightness
          p[k.DARK_READING_MODE] = def.darkReadingMode
          _statusMessage.value = "Reading experience reset to defaults"
        }
      SettingsCategory.TOOLBAR_CONTROLS ->
        mutatePrefs { p, k ->
          p[k.TOOLBAR_ORDER] = def.toolbarActionOrder.joinToString(",") { it.name }
          p[k.HIDDEN_TOOLBAR_ACTIONS] = ""
          p[k.QUICK_ACCESS_TOOLS] = def.quickAccessTools.joinToString(",") { it.name }
          p[k.TOOLBAR_LABEL_MODE] = def.toolbarLabelMode.name
          p[k.COMPACT_TOOLBAR] = def.compactToolbar
          p[k.QUICK_ACTION_MENU] = def.quickActionMenuItems.joinToString(",") { it.name }
          _statusMessage.value = "Toolbar & Controls reset to defaults"
        }
      SettingsCategory.FILE_MANAGEMENT ->
        mutatePrefs { p, k ->
          p[k.DEFAULT_FILE_VIEW] = def.defaultFileView.name
          p[k.GRID_COLUMNS] = def.gridColumnCount
          p[k.THUMBNAIL_SIZE] = def.thumbnailSize.name
          p[k.FOLDER_DISPLAY_STYLE] = def.folderDisplayStyle.name
          p[k.DEFAULT_SORT_BY] = def.defaultSortBy.name
          p[k.DEFAULT_SORT_ASC] = def.defaultSortAscending
          p[k.GROUP_FILES_BY] = def.groupFilesBy.name
          p[k.SHOW_EXTENSIONS] = def.showFileExtensions
          p[k.SHOW_HIDDEN_FILES] = def.showHiddenFiles
          p[k.SHOW_FILE_SIZES] = def.showFileSizes
          p[k.SHOW_MOD_DATES] = def.showModificationDates
          p[k.DEFAULT_SAVE_FOLDER] = def.defaultSaveFolderName
          p[k.FILE_NAME_PREFIX] = def.fileNamePrefix
          p[k.RECENT_FILES_LIMIT] = def.recentFilesLimit
          p[k.DEFAULT_OPEN_BEHAVIOR] = def.defaultOpenBehavior.name
          p[k.CONFIRM_BEFORE_DELETE] = def.confirmBeforeDelete
          _statusMessage.value = "File Management settings reset"
        }
      SettingsCategory.PDF_PROCESSING ->
        mutatePrefs { p, k ->
          p[k.DEFAULT_COMPRESSION] = def.defaultCompressionPreset.name
          p[k.DEFAULT_IMAGE_EXT] = def.defaultImageExportExt
          p[k.DEFAULT_IMAGE_QUALITY] = def.defaultImageQuality
          p[k.DEFAULT_PAGE_SIZE] = def.defaultPageSize.name
          p[k.DEFAULT_ORIENTATION] = def.defaultOrientation.name
          p[k.DEFAULT_MARGIN_PT] = def.defaultMarginPt
          p[k.DEFAULT_IMAGE_SCALE] = def.defaultImageScaleMode.name
          p[k.OUTPUT_NAMING_PATTERN] = def.outputNamingPattern.name
          p[k.PRESERVE_ORIGINALS] = def.preserveOriginals
          p[k.AUTO_OPEN_PROCESSED] = def.autoOpenProcessedPdf
          p[k.CONFIRM_OVERWRITE] = def.confirmBeforeOverwrite
          _statusMessage.value = "PDF Processing defaults restored"
        }
      SettingsCategory.AI_ASSISTANT ->
        mutatePrefs { p, k ->
          p[k.AI_ENABLED] = def.aiEnabled
          p[k.AI_LANGUAGE] = def.aiLanguage
          p[k.AI_RESPONSE_LENGTH] = def.aiResponseLength.name
          p[k.AI_SUMMARY_DETAIL] = def.aiSummaryDetail.name
          p[k.AI_EXPLANATION_STYLE] = def.aiExplanationStyle.name
          p[k.AI_DOC_CONTEXT] = def.aiIncludeDocumentContext
          p[k.AI_PAGE_REFS] = def.aiIncludePageReferences
          p[k.AI_AUTO_DETECT_LANG] = def.aiAutoDetectLanguage
          p[k.REQUIRE_UPLOAD_CONSENT] = def.requireUploadConsent
          _statusMessage.value = "AI preferences restored"
        }
      SettingsCategory.PRIVACY_SECURITY ->
        mutatePrefs { p, k ->
          p[k.AUTO_LOCK_TIMEOUT] = def.autoLockTimeoutSec
          p[k.HIDE_SENSITIVE_THUMBS] = def.hideSensitiveThumbnails
          p[k.SECURE_EXTERNAL_OPEN] = def.secureExternalOpenPrompt
          _statusMessage.value = "Privacy options reset (PIN preserved)"
        }
      SettingsCategory.NOTIFICATIONS ->
        mutatePrefs { p, k ->
          p[k.NOTIFY_DONE] = def.notifyProcessingCompleted
          p[k.NOTIFY_FAILED] = def.notifyProcessingFailed
          p[k.NOTIFY_OCR] = def.notifyOcrCompleted
          p[k.NOTIFY_CONVERT] = def.notifyConversionCompleted
          p[k.NOTIFY_AI] = def.notifyAiCompleted
          p[k.NOTIFY_PROGRESS] = def.notifyBackgroundProgress
          p[k.NOTIFY_STORAGE] = def.notifyStorageWarnings
          _statusMessage.value = "Notification preferences restored"
        }
      SettingsCategory.STORAGE_PERFORMANCE ->
        mutatePrefs { p, k ->
          p[k.AUTO_CACHE_CLEANUP] = def.autoCacheCleanup
          p[k.RENDER_QUALITY] = def.renderQuality.name
          p[k.THUMBNAIL_QUALITY] = def.thumbnailQuality.name
          p[k.THUMBNAIL_CACHE_MB] = def.thumbnailCacheMb
          p[k.MEMORY_OPTIMIZATION] = def.memoryOptimization
          p[k.BATTERY_SAFE_WORK] = def.batterySafeBackgroundWork
          _statusMessage.value = "Storage & Performance reset"
        }
      SettingsCategory.ACCESSIBILITY ->
        mutatePrefs { p, k ->
          p[k.FONT_SCALE_MULT] = def.fontScaleMultiplier
          p[k.UI_DENSITY] = def.uiDensity.name
          p[k.LARGER_TOUCH_TARGETS] = def.largerTouchTargets
          p[k.HIGH_CONTRAST_MODE] = def.highContrastMode
          p[k.REDUCE_ANIMATIONS] = def.reduceAnimations
          p[k.HAPTIC_FEEDBACK] = def.hapticFeedbackEnabled
          p[k.IMPROVED_ICON_LABELS] = def.improvedIconLabels
          _statusMessage.value = "Accessibility settings reset"
        }
      SettingsCategory.ABOUT -> resetAllSettings()
    }
  }

  fun resetAllSettings() {
    viewModelScope.launch {
      preferencesRepository.resetAll()
      _draftAppearance.value = null
      _statusMessage.value = "All settings restored to factory defaults"
    }
  }

  private fun hasAppearanceDiff(a: AppPreferences, b: AppPreferences): Boolean {
    return a.themeMode != b.themeMode ||
      a.dynamicColors != b.dynamicColors ||
      a.accentPreset != b.accentPreset ||
      a.customPrimaryArgb != b.customPrimaryArgb ||
      a.customBackgroundArgb != b.customBackgroundArgb ||
      a.customSurfaceArgb != b.customSurfaceArgb ||
      a.cornerRadiusDp != b.cornerRadiusDp ||
      a.componentShapeStyle != b.componentShapeStyle ||
      a.cardStyle != b.cardStyle ||
      a.buttonStyle != b.buttonStyle ||
      a.navBarStyle != b.navBarStyle ||
      a.toolbarStyle != b.toolbarStyle ||
      a.iconStyle != b.iconStyle ||
      a.uiDensity != b.uiDensity
  }

  private fun checkBatteryOptimizationIgnored(): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
    return pm.isIgnoringBatteryOptimizations(context.packageName)
  }

  @Suppress("DEPRECATION")
  private fun readPackageMetadata(): AppBuildMetadata {
    return runCatching {
      val pm = context.packageManager
      val info: PackageInfo = pm.getPackageInfo(context.packageName, 0)
      val code =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode
        else info.versionCode.toLong()
      val target = context.applicationInfo.targetSdkVersion
      val min =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) context.applicationInfo.minSdkVersion
        else 24
      AppBuildMetadata(
        appName = context.applicationInfo.loadLabel(pm).toString(),
        versionName = info.versionName ?: "1.0",
        versionCode = code,
        packageName = context.packageName,
        minSdk = min,
        targetSdk = target,
      )
    }.getOrDefault(AppBuildMetadata())
  }

  private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "${DecimalFormat("#,##0.#").format(kb)} KB"
    val mb = kb / 1024.0
    return "${DecimalFormat("#,##0.##").format(mb)} MB"
  }
}
