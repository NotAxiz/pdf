package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import com.example.domain.model.ThumbnailSizePref
import com.example.domain.model.ToolbarAppearanceStyle
import com.example.domain.model.ToolbarLabelMode
import com.example.domain.model.UiDensity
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
    // Appearance
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DYNAMIC_COLORS = booleanPreferencesKey("dynamic_colors")
    val ACCENT_PRESET = stringPreferencesKey("accent_preset")
    val CUSTOM_PRIMARY_ARGB = longPreferencesKey("custom_primary_argb")
    val CUSTOM_BG_ARGB = longPreferencesKey("custom_bg_argb")
    val HAS_CUSTOM_BG = booleanPreferencesKey("has_custom_bg")
    val CUSTOM_SURFACE_ARGB = longPreferencesKey("custom_surface_argb")
    val HAS_CUSTOM_SURFACE = booleanPreferencesKey("has_custom_surface")
    val CORNER_RADIUS_DP = intPreferencesKey("corner_radius_dp")
    val COMPONENT_SHAPE = stringPreferencesKey("component_shape")
    val CARD_STYLE = stringPreferencesKey("card_style")
    val BUTTON_STYLE = stringPreferencesKey("button_style")
    val NAV_BAR_STYLE = stringPreferencesKey("nav_bar_style")
    val TOOLBAR_STYLE = stringPreferencesKey("toolbar_style")
    val ICON_STYLE = stringPreferencesKey("icon_style")
    val UI_DENSITY = stringPreferencesKey("ui_density")

    // Reader
    val DEFAULT_ZOOM = floatPreferencesKey("default_zoom")
    val READER_FIT_MODE = stringPreferencesKey("reader_fit_mode")
    val READING_DIRECTION = stringPreferencesKey("reading_direction")
    val PAGE_LAYOUT = stringPreferencesKey("page_layout")
    val PAGE_TRANSITION = stringPreferencesKey("page_transition")
    val LAYOUT_DIRECTION = stringPreferencesKey("layout_direction")
    val PAGE_SPACING_DP = intPreferencesKey("page_spacing_dp")
    val READER_READING_MODE = stringPreferencesKey("reader_reading_mode")
    val CUSTOM_PDF_BG_ARGB = longPreferencesKey("custom_pdf_bg_argb")
    val CUSTOM_PDF_TEXT_ARGB = longPreferencesKey("custom_pdf_text_argb")
    val APPLY_CUSTOM_PDF_TEXT_TINT = booleanPreferencesKey("apply_custom_pdf_text_tint")
    val AUTO_FIT = booleanPreferencesKey("auto_fit")
    val FULL_SCREEN_DEFAULT = booleanPreferencesKey("full_screen_default")
    val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
    val REMEMBER_LAST_POS = booleanPreferencesKey("remember_last_pos")
    val REMEMBER_ZOOM = booleanPreferencesKey("remember_zoom")
    val SAVED_ZOOM = floatPreferencesKey("saved_zoom")
    val SHOW_PAGE_NUMBERS = booleanPreferencesKey("show_page_numbers")
    val SHOW_READING_PROGRESS = booleanPreferencesKey("show_reading_progress")
    val SHOW_PAGE_THUMBNAILS = booleanPreferencesKey("show_page_thumbnails")
    val SHOW_BOOKMARKS_PANEL = booleanPreferencesKey("show_bookmarks_panel")
    val READER_BRIGHTNESS = floatPreferencesKey("reader_brightness")
    val DARK_READING_MODE = booleanPreferencesKey("dark_reading_mode")

    // Toolbar
    val TOOLBAR_ORDER = stringPreferencesKey("toolbar_order")
    val HIDDEN_TOOLBAR_ACTIONS = stringPreferencesKey("hidden_toolbar_actions")
    val QUICK_ACCESS_TOOLS = stringPreferencesKey("quick_access_tools")
    val TOOLBAR_LABEL_MODE = stringPreferencesKey("toolbar_label_mode")
    val COMPACT_TOOLBAR = booleanPreferencesKey("compact_toolbar")
    val QUICK_ACTION_MENU = stringPreferencesKey("quick_action_menu")

    // File Management
    val DEFAULT_FILE_VIEW = stringPreferencesKey("default_file_view")
    val GRID_COLUMNS = intPreferencesKey("grid_columns")
    val THUMBNAIL_SIZE = stringPreferencesKey("thumbnail_size")
    val FOLDER_DISPLAY_STYLE = stringPreferencesKey("folder_display_style")
    val DEFAULT_SORT_BY = stringPreferencesKey("default_sort_by")
    val DEFAULT_SORT_ASC = booleanPreferencesKey("default_sort_asc")
    val GROUP_FILES_BY = stringPreferencesKey("group_files_by")
    val SHOW_EXTENSIONS = booleanPreferencesKey("show_extensions")
    val SHOW_HIDDEN_FILES = booleanPreferencesKey("show_hidden_files")
    val SHOW_FILE_SIZES = booleanPreferencesKey("show_file_sizes")
    val SHOW_MOD_DATES = booleanPreferencesKey("show_mod_dates")
    val DEFAULT_SAVE_FOLDER = stringPreferencesKey("default_save_folder")
    val FILE_NAME_PREFIX = stringPreferencesKey("file_name_prefix")
    val RECENT_FILES_LIMIT = intPreferencesKey("recent_files_limit")
    val DEFAULT_OPEN_BEHAVIOR = stringPreferencesKey("default_open_behavior")
    val CONFIRM_BEFORE_DELETE = booleanPreferencesKey("confirm_before_delete")

    // PDF Processing
    val DEFAULT_COMPRESSION = stringPreferencesKey("default_compression")
    val DEFAULT_IMAGE_EXT = stringPreferencesKey("default_image_ext")
    val DEFAULT_IMAGE_QUALITY = intPreferencesKey("default_image_quality")
    val DEFAULT_PAGE_SIZE = stringPreferencesKey("default_page_size")
    val DEFAULT_ORIENTATION = stringPreferencesKey("default_orientation")
    val DEFAULT_MARGIN_PT = floatPreferencesKey("default_margin_pt")
    val DEFAULT_IMAGE_SCALE = stringPreferencesKey("default_image_scale")
    val OUTPUT_NAMING_PATTERN = stringPreferencesKey("output_naming_pattern")
    val PRESERVE_ORIGINALS = booleanPreferencesKey("preserve_originals")
    val AUTO_OPEN_PROCESSED = booleanPreferencesKey("auto_open_processed")
    val CONFIRM_OVERWRITE = booleanPreferencesKey("confirm_overwrite")

    // AI Assistant
    val AI_ENABLED = booleanPreferencesKey("ai_enabled")
    val AI_LANGUAGE = stringPreferencesKey("ai_language")
    val AI_RESPONSE_LENGTH = stringPreferencesKey("ai_response_length")
    val AI_SUMMARY_DETAIL = stringPreferencesKey("ai_summary_detail")
    val AI_EXPLANATION_STYLE = stringPreferencesKey("ai_explanation_style")
    val AI_DOC_CONTEXT = booleanPreferencesKey("ai_doc_context")
    val AI_PAGE_REFS = booleanPreferencesKey("ai_page_refs")
    val AI_AUTO_DETECT_LANG = booleanPreferencesKey("ai_auto_detect_lang")
    val REQUIRE_UPLOAD_CONSENT = booleanPreferencesKey("require_upload_consent")
    val AI_HISTORY_CLEARED_AT = longPreferencesKey("ai_history_cleared_at")

    // Privacy & Security
    val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
    val BIOMETRIC_UNLOCK = booleanPreferencesKey("biometric_unlock")
    val APP_PIN_HASH = stringPreferencesKey("app_pin_hash")
    val AUTO_LOCK_TIMEOUT = intPreferencesKey("auto_lock_timeout")
    val HIDE_SENSITIVE_THUMBS = booleanPreferencesKey("hide_sensitive_thumbs")
    val SECURE_EXTERNAL_OPEN = booleanPreferencesKey("secure_external_open")

    // Notifications
    val NOTIFY_DONE = booleanPreferencesKey("notify_done")
    val NOTIFY_FAILED = booleanPreferencesKey("notify_failed")
    val NOTIFY_OCR = booleanPreferencesKey("notify_ocr")
    val NOTIFY_CONVERT = booleanPreferencesKey("notify_convert")
    val NOTIFY_AI = booleanPreferencesKey("notify_ai")
    val NOTIFY_PROGRESS = booleanPreferencesKey("notify_progress")
    val NOTIFY_STORAGE = booleanPreferencesKey("notify_storage")

    // Storage & Performance
    val AUTO_CACHE_CLEANUP = booleanPreferencesKey("auto_cache_cleanup")
    val RENDER_QUALITY = stringPreferencesKey("render_quality")
    val THUMBNAIL_QUALITY = stringPreferencesKey("thumbnail_quality")
    val THUMBNAIL_CACHE_MB = intPreferencesKey("thumbnail_cache_mb")
    val MEMORY_OPTIMIZATION = booleanPreferencesKey("memory_optimization")
    val BATTERY_SAFE_WORK = booleanPreferencesKey("battery_safe_work")

    // Accessibility
    val FONT_SCALE_MULT = floatPreferencesKey("font_scale_mult")
    val LARGER_TOUCH_TARGETS = booleanPreferencesKey("larger_touch_targets")
    val HIGH_CONTRAST_MODE = booleanPreferencesKey("high_contrast_mode")
    val REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
    val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    val IMPROVED_ICON_LABELS = booleanPreferencesKey("improved_icon_labels")
  }

  private val defaults = AppPreferences()

  val preferences: Flow<AppPreferences> =
    context.dataStore.data.map { p ->
      AppPreferences(
        themeMode = p.enumOr(Keys.THEME_MODE, defaults.themeMode),
        dynamicColors = p[Keys.DYNAMIC_COLORS] ?: defaults.dynamicColors,
        accentPreset = p.enumOr(Keys.ACCENT_PRESET, defaults.accentPreset),
        customPrimaryArgb = p[Keys.CUSTOM_PRIMARY_ARGB] ?: defaults.customPrimaryArgb,
        customBackgroundArgb =
          if (p[Keys.HAS_CUSTOM_BG] == true) p[Keys.CUSTOM_BG_ARGB] else null,
        customSurfaceArgb =
          if (p[Keys.HAS_CUSTOM_SURFACE] == true) p[Keys.CUSTOM_SURFACE_ARGB] else null,
        cornerRadiusDp = p[Keys.CORNER_RADIUS_DP] ?: defaults.cornerRadiusDp,
        componentShapeStyle = p.enumOr(Keys.COMPONENT_SHAPE, defaults.componentShapeStyle),
        cardStyle = p.enumOr(Keys.CARD_STYLE, defaults.cardStyle),
        buttonStyle = p.enumOr(Keys.BUTTON_STYLE, defaults.buttonStyle),
        navBarStyle = p.enumOr(Keys.NAV_BAR_STYLE, defaults.navBarStyle),
        toolbarStyle = p.enumOr(Keys.TOOLBAR_STYLE, defaults.toolbarStyle),
        iconStyle = p.enumOr(Keys.ICON_STYLE, defaults.iconStyle),
        uiDensity = p.enumOr(Keys.UI_DENSITY, defaults.uiDensity),

        defaultZoom = p[Keys.DEFAULT_ZOOM] ?: defaults.defaultZoom,
        readerFitMode = p.enumOr(Keys.READER_FIT_MODE, defaults.readerFitMode),
        readingDirection = p.enumOr(Keys.READING_DIRECTION, defaults.readingDirection),
        pageLayout = p.enumOr(Keys.PAGE_LAYOUT, defaults.pageLayout),
        pageTransition = p.enumOr(Keys.PAGE_TRANSITION, defaults.pageTransition),
        layoutDirectionPref = p.enumOr(Keys.LAYOUT_DIRECTION, defaults.layoutDirectionPref),
        pageSpacingDp = p[Keys.PAGE_SPACING_DP] ?: defaults.pageSpacingDp,
        readerReadingMode = p.enumOr(Keys.READER_READING_MODE, defaults.readerReadingMode),
        customPdfBgArgb = p[Keys.CUSTOM_PDF_BG_ARGB] ?: defaults.customPdfBgArgb,
        customPdfTextTintArgb = p[Keys.CUSTOM_PDF_TEXT_ARGB] ?: defaults.customPdfTextTintArgb,
        applyCustomPdfTextTint =
          p[Keys.APPLY_CUSTOM_PDF_TEXT_TINT] ?: defaults.applyCustomPdfTextTint,
        autoFit = p[Keys.AUTO_FIT] ?: defaults.autoFit,
        fullScreenDefault = p[Keys.FULL_SCREEN_DEFAULT] ?: defaults.fullScreenDefault,
        keepScreenAwake = p[Keys.KEEP_SCREEN_AWAKE] ?: defaults.keepScreenAwake,
        rememberLastPosition = p[Keys.REMEMBER_LAST_POS] ?: defaults.rememberLastPosition,
        rememberZoomLevel = p[Keys.REMEMBER_ZOOM] ?: defaults.rememberZoomLevel,
        savedZoomLevel = p[Keys.SAVED_ZOOM] ?: defaults.savedZoomLevel,
        showPageNumbers = p[Keys.SHOW_PAGE_NUMBERS] ?: defaults.showPageNumbers,
        showReadingProgress = p[Keys.SHOW_READING_PROGRESS] ?: defaults.showReadingProgress,
        showPageThumbnails = p[Keys.SHOW_PAGE_THUMBNAILS] ?: defaults.showPageThumbnails,
        showBookmarksPanel = p[Keys.SHOW_BOOKMARKS_PANEL] ?: defaults.showBookmarksPanel,
        readerBrightness = p[Keys.READER_BRIGHTNESS] ?: defaults.readerBrightness,
        darkReadingMode = p[Keys.DARK_READING_MODE] ?: defaults.darkReadingMode,

        toolbarActionOrder =
          parseEnumList(p[Keys.TOOLBAR_ORDER], ReaderToolbarAction.entries).let { stored ->
            val missing = ReaderToolbarAction.entries.filterNot { it in stored }
            if (stored.isEmpty()) defaults.toolbarActionOrder else stored + missing
          },
        hiddenToolbarActions =
          parseEnumList(p[Keys.HIDDEN_TOOLBAR_ACTIONS], ReaderToolbarAction.entries).toSet(),
        quickAccessTools =
          p[Keys.QUICK_ACCESS_TOOLS]?.let { raw ->
            parseEnumList(raw, PdfToolId.entries).toSet().ifEmpty { defaults.quickAccessTools }
          } ?: defaults.quickAccessTools,
        toolbarLabelMode = p.enumOr(Keys.TOOLBAR_LABEL_MODE, defaults.toolbarLabelMode),
        compactToolbar = p[Keys.COMPACT_TOOLBAR] ?: defaults.compactToolbar,
        quickActionMenuItems =
          p[Keys.QUICK_ACTION_MENU]?.let { raw ->
            parseEnumList(raw, ReaderToolbarAction.entries).toSet()
          } ?: defaults.quickActionMenuItems,

        defaultFileView = p.enumOr(Keys.DEFAULT_FILE_VIEW, defaults.defaultFileView),
        gridColumnCount = (p[Keys.GRID_COLUMNS] ?: defaults.gridColumnCount).coerceIn(2, 4),
        thumbnailSize = p.enumOr(Keys.THUMBNAIL_SIZE, defaults.thumbnailSize),
        folderDisplayStyle = p.enumOr(Keys.FOLDER_DISPLAY_STYLE, defaults.folderDisplayStyle),
        defaultSortBy = p.enumOr(Keys.DEFAULT_SORT_BY, defaults.defaultSortBy),
        defaultSortAscending = p[Keys.DEFAULT_SORT_ASC] ?: defaults.defaultSortAscending,
        groupFilesBy = p.enumOr(Keys.GROUP_FILES_BY, defaults.groupFilesBy),
        showFileExtensions = p[Keys.SHOW_EXTENSIONS] ?: defaults.showFileExtensions,
        showHiddenFiles = p[Keys.SHOW_HIDDEN_FILES] ?: defaults.showHiddenFiles,
        showFileSizes = p[Keys.SHOW_FILE_SIZES] ?: defaults.showFileSizes,
        showModificationDates = p[Keys.SHOW_MOD_DATES] ?: defaults.showModificationDates,
        defaultSaveFolderName = p[Keys.DEFAULT_SAVE_FOLDER] ?: defaults.defaultSaveFolderName,
        fileNamePrefix = p[Keys.FILE_NAME_PREFIX] ?: defaults.fileNamePrefix,
        recentFilesLimit = p[Keys.RECENT_FILES_LIMIT] ?: defaults.recentFilesLimit,
        defaultOpenBehavior = p.enumOr(Keys.DEFAULT_OPEN_BEHAVIOR, defaults.defaultOpenBehavior),
        confirmBeforeDelete = p[Keys.CONFIRM_BEFORE_DELETE] ?: defaults.confirmBeforeDelete,

        defaultCompressionPreset =
          p.enumOr(Keys.DEFAULT_COMPRESSION, defaults.defaultCompressionPreset),
        defaultImageExportExt = p[Keys.DEFAULT_IMAGE_EXT] ?: defaults.defaultImageExportExt,
        defaultImageQuality = p[Keys.DEFAULT_IMAGE_QUALITY] ?: defaults.defaultImageQuality,
        defaultPageSize = p.enumOr(Keys.DEFAULT_PAGE_SIZE, defaults.defaultPageSize),
        defaultOrientation = p.enumOr(Keys.DEFAULT_ORIENTATION, defaults.defaultOrientation),
        defaultMarginPt = p[Keys.DEFAULT_MARGIN_PT] ?: defaults.defaultMarginPt,
        defaultImageScaleMode = p.enumOr(Keys.DEFAULT_IMAGE_SCALE, defaults.defaultImageScaleMode),
        outputNamingPattern = p.enumOr(Keys.OUTPUT_NAMING_PATTERN, defaults.outputNamingPattern),
        preserveOriginals = p[Keys.PRESERVE_ORIGINALS] ?: defaults.preserveOriginals,
        autoOpenProcessedPdf = p[Keys.AUTO_OPEN_PROCESSED] ?: defaults.autoOpenProcessedPdf,
        confirmBeforeOverwrite = p[Keys.CONFIRM_OVERWRITE] ?: defaults.confirmBeforeOverwrite,

        aiEnabled = p[Keys.AI_ENABLED] ?: defaults.aiEnabled,
        aiLanguage = p[Keys.AI_LANGUAGE] ?: defaults.aiLanguage,
        aiResponseLength = p.enumOr(Keys.AI_RESPONSE_LENGTH, defaults.aiResponseLength),
        aiSummaryDetail = p.enumOr(Keys.AI_SUMMARY_DETAIL, defaults.aiSummaryDetail),
        aiExplanationStyle = p.enumOr(Keys.AI_EXPLANATION_STYLE, defaults.aiExplanationStyle),
        aiIncludeDocumentContext = p[Keys.AI_DOC_CONTEXT] ?: defaults.aiIncludeDocumentContext,
        aiIncludePageReferences = p[Keys.AI_PAGE_REFS] ?: defaults.aiIncludePageReferences,
        aiAutoDetectLanguage = p[Keys.AI_AUTO_DETECT_LANG] ?: defaults.aiAutoDetectLanguage,
        requireUploadConsent = p[Keys.REQUIRE_UPLOAD_CONSENT] ?: defaults.requireUploadConsent,
        aiHistoryClearedAt = p[Keys.AI_HISTORY_CLEARED_AT] ?: defaults.aiHistoryClearedAt,

        appLockEnabled = p[Keys.APP_LOCK_ENABLED] ?: defaults.appLockEnabled,
        biometricUnlockEnabled = p[Keys.BIOMETRIC_UNLOCK] ?: defaults.biometricUnlockEnabled,
        appPinHash = p[Keys.APP_PIN_HASH]?.ifBlank { null },
        autoLockTimeoutSec = p[Keys.AUTO_LOCK_TIMEOUT] ?: defaults.autoLockTimeoutSec,
        hideSensitiveThumbnails =
          p[Keys.HIDE_SENSITIVE_THUMBS] ?: defaults.hideSensitiveThumbnails,
        secureExternalOpenPrompt = p[Keys.SECURE_EXTERNAL_OPEN] ?: defaults.secureExternalOpenPrompt,

        notifyProcessingCompleted = p[Keys.NOTIFY_DONE] ?: defaults.notifyProcessingCompleted,
        notifyProcessingFailed = p[Keys.NOTIFY_FAILED] ?: defaults.notifyProcessingFailed,
        notifyOcrCompleted = p[Keys.NOTIFY_OCR] ?: defaults.notifyOcrCompleted,
        notifyConversionCompleted = p[Keys.NOTIFY_CONVERT] ?: defaults.notifyConversionCompleted,
        notifyAiCompleted = p[Keys.NOTIFY_AI] ?: defaults.notifyAiCompleted,
        notifyBackgroundProgress = p[Keys.NOTIFY_PROGRESS] ?: defaults.notifyBackgroundProgress,
        notifyStorageWarnings = p[Keys.NOTIFY_STORAGE] ?: defaults.notifyStorageWarnings,

        autoCacheCleanup = p[Keys.AUTO_CACHE_CLEANUP] ?: defaults.autoCacheCleanup,
        renderQuality = p.enumOr(Keys.RENDER_QUALITY, defaults.renderQuality),
        thumbnailQuality = p.enumOr(Keys.THUMBNAIL_QUALITY, defaults.thumbnailQuality),
        thumbnailCacheMb = p[Keys.THUMBNAIL_CACHE_MB] ?: defaults.thumbnailCacheMb,
        memoryOptimization = p[Keys.MEMORY_OPTIMIZATION] ?: defaults.memoryOptimization,
        batterySafeBackgroundWork = p[Keys.BATTERY_SAFE_WORK] ?: defaults.batterySafeBackgroundWork,

        fontScaleMultiplier = p[Keys.FONT_SCALE_MULT] ?: defaults.fontScaleMultiplier,
        largerTouchTargets = p[Keys.LARGER_TOUCH_TARGETS] ?: defaults.largerTouchTargets,
        highContrastMode = p[Keys.HIGH_CONTRAST_MODE] ?: defaults.highContrastMode,
        reduceAnimations = p[Keys.REDUCE_ANIMATIONS] ?: defaults.reduceAnimations,
        hapticFeedbackEnabled = p[Keys.HAPTIC_FEEDBACK] ?: defaults.hapticFeedbackEnabled,
        improvedIconLabels = p[Keys.IMPROVED_ICON_LABELS] ?: defaults.improvedIconLabels,
      )
    }

  suspend fun saveAppearance(prefs: AppPreferences) {
    context.dataStore.edit { p ->
      p[Keys.THEME_MODE] = prefs.themeMode.name
      p[Keys.DYNAMIC_COLORS] = prefs.dynamicColors
      p[Keys.ACCENT_PRESET] = prefs.accentPreset.name
      p[Keys.CUSTOM_PRIMARY_ARGB] = prefs.customPrimaryArgb
      if (prefs.customBackgroundArgb != null) {
        p[Keys.HAS_CUSTOM_BG] = true
        p[Keys.CUSTOM_BG_ARGB] = prefs.customBackgroundArgb
      } else {
        p[Keys.HAS_CUSTOM_BG] = false
      }
      if (prefs.customSurfaceArgb != null) {
        p[Keys.HAS_CUSTOM_SURFACE] = true
        p[Keys.CUSTOM_SURFACE_ARGB] = prefs.customSurfaceArgb
      } else {
        p[Keys.HAS_CUSTOM_SURFACE] = false
      }
      p[Keys.CORNER_RADIUS_DP] = prefs.cornerRadiusDp
      p[Keys.COMPONENT_SHAPE] = prefs.componentShapeStyle.name
      p[Keys.CARD_STYLE] = prefs.cardStyle.name
      p[Keys.BUTTON_STYLE] = prefs.buttonStyle.name
      p[Keys.NAV_BAR_STYLE] = prefs.navBarStyle.name
      p[Keys.TOOLBAR_STYLE] = prefs.toolbarStyle.name
      p[Keys.ICON_STYLE] = prefs.iconStyle.name
      p[Keys.UI_DENSITY] = prefs.uiDensity.name
    }
  }

  suspend fun editPreferences(block: (MutablePreferences, KeysRef) -> Unit) {
    context.dataStore.edit { prefs -> block(prefs, KeysRef) }
  }

  object KeysRef {
    val THEME_MODE = Keys.THEME_MODE
    val DYNAMIC_COLORS = Keys.DYNAMIC_COLORS
    val ACCENT_PRESET = Keys.ACCENT_PRESET
    val CUSTOM_PRIMARY_ARGB = Keys.CUSTOM_PRIMARY_ARGB
    val HAS_CUSTOM_BG = Keys.HAS_CUSTOM_BG
    val CUSTOM_BG_ARGB = Keys.CUSTOM_BG_ARGB
    val HAS_CUSTOM_SURFACE = Keys.HAS_CUSTOM_SURFACE
    val CUSTOM_SURFACE_ARGB = Keys.CUSTOM_SURFACE_ARGB
    val CORNER_RADIUS_DP = Keys.CORNER_RADIUS_DP
    val COMPONENT_SHAPE = Keys.COMPONENT_SHAPE
    val CARD_STYLE = Keys.CARD_STYLE
    val BUTTON_STYLE = Keys.BUTTON_STYLE
    val NAV_BAR_STYLE = Keys.NAV_BAR_STYLE
    val TOOLBAR_STYLE = Keys.TOOLBAR_STYLE
    val ICON_STYLE = Keys.ICON_STYLE
    val UI_DENSITY = Keys.UI_DENSITY

    val DEFAULT_ZOOM = Keys.DEFAULT_ZOOM
    val READER_FIT_MODE = Keys.READER_FIT_MODE
    val READING_DIRECTION = Keys.READING_DIRECTION
    val PAGE_LAYOUT = Keys.PAGE_LAYOUT
    val PAGE_TRANSITION = Keys.PAGE_TRANSITION
    val LAYOUT_DIRECTION = Keys.LAYOUT_DIRECTION
    val PAGE_SPACING_DP = Keys.PAGE_SPACING_DP
    val READER_READING_MODE = Keys.READER_READING_MODE
    val CUSTOM_PDF_BG_ARGB = Keys.CUSTOM_PDF_BG_ARGB
    val CUSTOM_PDF_TEXT_ARGB = Keys.CUSTOM_PDF_TEXT_ARGB
    val APPLY_CUSTOM_PDF_TEXT_TINT = Keys.APPLY_CUSTOM_PDF_TEXT_TINT
    val AUTO_FIT = Keys.AUTO_FIT
    val FULL_SCREEN_DEFAULT = Keys.FULL_SCREEN_DEFAULT
    val KEEP_SCREEN_AWAKE = Keys.KEEP_SCREEN_AWAKE
    val REMEMBER_LAST_POS = Keys.REMEMBER_LAST_POS
    val REMEMBER_ZOOM = Keys.REMEMBER_ZOOM
    val SAVED_ZOOM = Keys.SAVED_ZOOM
    val SHOW_PAGE_NUMBERS = Keys.SHOW_PAGE_NUMBERS
    val SHOW_READING_PROGRESS = Keys.SHOW_READING_PROGRESS
    val SHOW_PAGE_THUMBNAILS = Keys.SHOW_PAGE_THUMBNAILS
    val SHOW_BOOKMARKS_PANEL = Keys.SHOW_BOOKMARKS_PANEL
    val READER_BRIGHTNESS = Keys.READER_BRIGHTNESS
    val DARK_READING_MODE = Keys.DARK_READING_MODE

    val TOOLBAR_ORDER = Keys.TOOLBAR_ORDER
    val HIDDEN_TOOLBAR_ACTIONS = Keys.HIDDEN_TOOLBAR_ACTIONS
    val QUICK_ACCESS_TOOLS = Keys.QUICK_ACCESS_TOOLS
    val TOOLBAR_LABEL_MODE = Keys.TOOLBAR_LABEL_MODE
    val COMPACT_TOOLBAR = Keys.COMPACT_TOOLBAR
    val QUICK_ACTION_MENU = Keys.QUICK_ACTION_MENU

    val DEFAULT_FILE_VIEW = Keys.DEFAULT_FILE_VIEW
    val GRID_COLUMNS = Keys.GRID_COLUMNS
    val THUMBNAIL_SIZE = Keys.THUMBNAIL_SIZE
    val FOLDER_DISPLAY_STYLE = Keys.FOLDER_DISPLAY_STYLE
    val DEFAULT_SORT_BY = Keys.DEFAULT_SORT_BY
    val DEFAULT_SORT_ASC = Keys.DEFAULT_SORT_ASC
    val GROUP_FILES_BY = Keys.GROUP_FILES_BY
    val SHOW_EXTENSIONS = Keys.SHOW_EXTENSIONS
    val SHOW_HIDDEN_FILES = Keys.SHOW_HIDDEN_FILES
    val SHOW_FILE_SIZES = Keys.SHOW_FILE_SIZES
    val SHOW_MOD_DATES = Keys.SHOW_MOD_DATES
    val DEFAULT_SAVE_FOLDER = Keys.DEFAULT_SAVE_FOLDER
    val FILE_NAME_PREFIX = Keys.FILE_NAME_PREFIX
    val RECENT_FILES_LIMIT = Keys.RECENT_FILES_LIMIT
    val DEFAULT_OPEN_BEHAVIOR = Keys.DEFAULT_OPEN_BEHAVIOR
    val CONFIRM_BEFORE_DELETE = Keys.CONFIRM_BEFORE_DELETE

    val DEFAULT_COMPRESSION = Keys.DEFAULT_COMPRESSION
    val DEFAULT_IMAGE_EXT = Keys.DEFAULT_IMAGE_EXT
    val DEFAULT_IMAGE_QUALITY = Keys.DEFAULT_IMAGE_QUALITY
    val DEFAULT_PAGE_SIZE = Keys.DEFAULT_PAGE_SIZE
    val DEFAULT_ORIENTATION = Keys.DEFAULT_ORIENTATION
    val DEFAULT_MARGIN_PT = Keys.DEFAULT_MARGIN_PT
    val DEFAULT_IMAGE_SCALE = Keys.DEFAULT_IMAGE_SCALE
    val OUTPUT_NAMING_PATTERN = Keys.OUTPUT_NAMING_PATTERN
    val PRESERVE_ORIGINALS = Keys.PRESERVE_ORIGINALS
    val AUTO_OPEN_PROCESSED = Keys.AUTO_OPEN_PROCESSED
    val CONFIRM_OVERWRITE = Keys.CONFIRM_OVERWRITE

    val AI_ENABLED = Keys.AI_ENABLED
    val AI_LANGUAGE = Keys.AI_LANGUAGE
    val AI_RESPONSE_LENGTH = Keys.AI_RESPONSE_LENGTH
    val AI_SUMMARY_DETAIL = Keys.AI_SUMMARY_DETAIL
    val AI_EXPLANATION_STYLE = Keys.AI_EXPLANATION_STYLE
    val AI_DOC_CONTEXT = Keys.AI_DOC_CONTEXT
    val AI_PAGE_REFS = Keys.AI_PAGE_REFS
    val AI_AUTO_DETECT_LANG = Keys.AI_AUTO_DETECT_LANG
    val REQUIRE_UPLOAD_CONSENT = Keys.REQUIRE_UPLOAD_CONSENT
    val AI_HISTORY_CLEARED_AT = Keys.AI_HISTORY_CLEARED_AT

    val APP_LOCK_ENABLED = Keys.APP_LOCK_ENABLED
    val BIOMETRIC_UNLOCK = Keys.BIOMETRIC_UNLOCK
    val APP_PIN_HASH = Keys.APP_PIN_HASH
    val AUTO_LOCK_TIMEOUT = Keys.AUTO_LOCK_TIMEOUT
    val HIDE_SENSITIVE_THUMBS = Keys.HIDE_SENSITIVE_THUMBS
    val SECURE_EXTERNAL_OPEN = Keys.SECURE_EXTERNAL_OPEN

    val NOTIFY_DONE = Keys.NOTIFY_DONE
    val NOTIFY_FAILED = Keys.NOTIFY_FAILED
    val NOTIFY_OCR = Keys.NOTIFY_OCR
    val NOTIFY_CONVERT = Keys.NOTIFY_CONVERT
    val NOTIFY_AI = Keys.NOTIFY_AI
    val NOTIFY_PROGRESS = Keys.NOTIFY_PROGRESS
    val NOTIFY_STORAGE = Keys.NOTIFY_STORAGE

    val AUTO_CACHE_CLEANUP = Keys.AUTO_CACHE_CLEANUP
    val RENDER_QUALITY = Keys.RENDER_QUALITY
    val THUMBNAIL_QUALITY = Keys.THUMBNAIL_QUALITY
    val THUMBNAIL_CACHE_MB = Keys.THUMBNAIL_CACHE_MB
    val MEMORY_OPTIMIZATION = Keys.MEMORY_OPTIMIZATION
    val BATTERY_SAFE_WORK = Keys.BATTERY_SAFE_WORK

    val FONT_SCALE_MULT = Keys.FONT_SCALE_MULT
    val LARGER_TOUCH_TARGETS = Keys.LARGER_TOUCH_TARGETS
    val HIGH_CONTRAST_MODE = Keys.HIGH_CONTRAST_MODE
    val REDUCE_ANIMATIONS = Keys.REDUCE_ANIMATIONS
    val HAPTIC_FEEDBACK = Keys.HAPTIC_FEEDBACK
    val IMPROVED_ICON_LABELS = Keys.IMPROVED_ICON_LABELS
  }

  suspend fun saveSavedZoom(zoom: Float) {
    context.dataStore.edit { it[Keys.SAVED_ZOOM] = zoom }
  }

  suspend fun markAiHistoryCleared() {
    context.dataStore.edit { it[Keys.AI_HISTORY_CLEARED_AT] = System.currentTimeMillis() }
  }

  suspend fun resetAll() {
    context.dataStore.edit { it.clear() }
  }

  suspend fun resetAppearance() = saveAppearance(AppPreferences())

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
    context.dataStore.edit {
      it[Keys.DARK_READING_MODE] = dark
      it[Keys.READER_READING_MODE] =
        if (dark) ReaderReadingMode.NIGHT.name else ReaderReadingMode.STANDARD.name
    }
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

  private inline fun <reified T : Enum<T>> Preferences.enumOr(
    key: Preferences.Key<String>,
    fallback: T,
  ): T {
    val raw = this[key] ?: return fallback
    return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
  }

  private fun <T : Enum<T>> parseEnumList(raw: String?, entries: List<T>): List<T> {
    if (raw.isNullOrBlank()) return emptyList()
    val map = entries.associateBy { it.name }
    return raw.split(",").mapNotNull { token -> map[token.trim()] }
  }
}
