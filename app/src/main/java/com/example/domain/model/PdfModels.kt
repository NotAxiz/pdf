package com.example.domain.model

import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode

enum class ReadingDirection(val label: String) {
  VERTICAL("Vertical"),
  HORIZONTAL("Horizontal"),
}

enum class PageLayoutMode(val label: String) {
  CONTINUOUS("Continuous scroll"),
  SINGLE_PAGE("Single page"),
}

enum class ReaderFitMode(val label: String) {
  FIT_WIDTH("Fit Width"),
  FIT_PAGE("Fit Page"),
  CUSTOM_ZOOM("Custom Zoom"),
}

enum class PageTransitionStyle(val label: String) {
  SLIDE("Slide"),
  FADE("Crossfade"),
  NONE("Instant"),
}

enum class LayoutDirectionPref(val label: String) {
  LTR("Left to Right"),
  RTL("Right to Left"),
}

enum class ReaderReadingMode(val label: String, val defaultBgArgb: Long) {
  STANDARD("Standard Paper", 0xFFFFFFFFL),
  NIGHT("Night Invert", 0xFF0E1013L),
  SEPIA("Warm Sepia", 0xFFF5EAD4L),
  EYE_COMFORT("Eye Comfort", 0xFFFAF3E0L),
  CUSTOM("Custom Tint", 0xFFFDFCF9L),
}

enum class ComponentShapeStyle(val label: String) {
  ROUNDED("Rounded"),
  PILL("Pill Soft"),
  SUBTLE("Subtle Cut"),
  SHARP("Architectural"),
}

enum class CardAppearanceStyle(val label: String) {
  FILLED("Soft Tonal"),
  OUTLINED("Crisp Border"),
  ELEVATED("Elevated"),
}

enum class ButtonAppearanceStyle(val label: String) {
  FILLED("Filled"),
  TONAL("Tonal"),
  OUTLINED("Outlined"),
}

enum class NavBarStyle(val label: String) {
  LABELED("Icons & Labels"),
  ICON_ONLY("Icons Only"),
  FLOATING("Floating Pill"),
}

enum class ToolbarAppearanceStyle(val label: String) {
  SURFACE("Clean Surface"),
  PRIMARY_TINT("Tinted Header"),
  MINIMAL("Flat Minimal"),
}

enum class IconPackStyle(val label: String) {
  ROUNDED("Rounded"),
  OUTLINED("Outlined"),
}

enum class UiDensity(val label: String) {
  COMFORTABLE("Comfortable"),
  COMPACT("Compact"),
}

enum class ToolbarLabelMode(val label: String) {
  ICON_AND_LABEL("Icons + Labels"),
  ICON_ONLY("Icons Only"),
}

enum class ReaderToolbarAction(val label: String) {
  THUMBNAILS("Thumbnails"),
  DIRECTION("Scroll Dir"),
  LAYOUT("Page Mode"),
  ZOOM("Zoom"),
  BOOKMARK("Bookmark"),
  SEARCH("Search"),
  EDIT("Annotate"),
  ROTATE("Rotate"),
  FULLSCREEN("Full Screen"),
  PRINT("Print"),
  SHARE("Share"),
  ASK_AI("Ask AI"),
}

enum class FileViewMode(val label: String) {
  LIST("List"),
  GRID("Grid"),
}

enum class ThumbnailSizePref(val label: String, val listDp: Int, val gridAspect: Float) {
  SMALL("Compact", 40, 0.95f),
  MEDIUM("Standard", 48, 0.82f),
  LARGE("Large", 60, 0.72f),
}

enum class FolderDisplayStyle(val label: String) {
  CHIPS("Filter Chips"),
  COMPACT_CARDS("Folder Cards"),
}

enum class FileGroupBy(val label: String) {
  NONE("No Grouping"),
  DATE("By Date"),
  TYPE("By Protection"),
  NAME("Alphabetical"),
}

enum class OpenBehavior(val label: String) {
  RESUME_LAST_PAGE("Resume Last Page"),
  ALWAYS_FIRST_PAGE("Always Page 1"),
  SHOW_DETAILS_FIRST("Show File Details"),
}

enum class OutputNamingPattern(val label: String) {
  PREFIX_NAME("Prefix + Name"),
  NAME_SUFFIX("Name + _processed"),
  NAME_TIMESTAMP("Name + Timestamp"),
}

enum class RenderQuality(val label: String, val scaleFactor: Float) {
  BALANCED("Balanced (Fast)", 1.35f),
  HIGH("High (Sharp)", 1.85f),
  ULTRA("Ultra (Print DPI)", 2.5f),
}

enum class AiResponseLength(val label: String) {
  CONCISE("Concise"),
  BALANCED("Balanced"),
  DETAILED("Detailed"),
}

enum class AiSummaryDetail(val label: String) {
  KEY_BULLETS("Key Bullets"),
  SECTION_OVERVIEW("Section Overview"),
  COMPREHENSIVE("Comprehensive"),
}

enum class AiExplanationStyle(val label: String) {
  PLAIN_LANGUAGE("Plain Language"),
  EXECUTIVE("Executive Brief"),
  ACADEMIC("Academic"),
  STEP_BY_STEP("Step-by-Step"),
}

enum class SortBy(val label: String) {
  DATE("Date modified"),
  NAME("Name"),
  SIZE("Size"),
  TYPE("Type"),
}

enum class CompressionPreset(
  val label: String,
  val description: String,
  val jpegQuality: Int,
  val maxImageDimension: Int,
  val stripMetadata: Boolean,
) {
  LOW(
    label = "Low compression",
    description = "Preserves near-original clarity with light stream optimization",
    jpegQuality = 88,
    maxImageDimension = 2200,
    stripMetadata = false,
  ),
  RECOMMENDED(
    label = "Recommended",
    description = "Balanced visual crispness and 40-65% smaller file size",
    jpegQuality = 68,
    maxImageDimension = 1500,
    stripMetadata = true,
  ),
  HIGH(
    label = "High compression",
    description = "Maximum size reduction for email and quick sharing",
    jpegQuality = 45,
    maxImageDimension = 1100,
    stripMetadata = true,
  ),
}

enum class PdfPageSize(val label: String, val widthPt: Float, val heightPt: Float) {
  A4("A4 (210 x 297 mm)", 595f, 842f),
  LETTER("US Letter (8.5 x 11 in)", 612f, 792f),
  LEGAL("US Legal (8.5 x 14 in)", 612f, 1008f),
  FIT_IMAGE("Fit to Image", 0f, 0f),
}

enum class PageOrientation(val label: String) {
  PORTRAIT("Portrait"),
  LANDSCAPE("Landscape"),
  AUTO("Auto"),
}

enum class ImageScaleMode(val label: String) {
  FIT("Fit within margins"),
  FILL("Fill page"),
  ORIGINAL("Original size"),
}

enum class SignatureType {
  DRAWN,
  TYPED,
  IMAGE,
}

enum class PdfToolId(
  val title: String,
  val subtitle: String,
  val category: ToolCategory,
) {
  MERGE("Merge PDF", "Combine multiple PDFs into one", ToolCategory.ORGANIZE),
  SPLIT("Split PDF", "Split by page range or chunks", ToolCategory.ORGANIZE),
  ORGANIZE("Organize Pages", "Reorder, rotate, duplicate, delete", ToolCategory.ORGANIZE),
  ROTATE("Rotate PDF", "Rotate all or selected pages", ToolCategory.ORGANIZE),
  CROP("Crop PDF", "Trim page margins cleanly", ToolCategory.ORGANIZE),
  EXTRACT_PAGES("Extract Pages", "Save selected pages as new PDF", ToolCategory.ORGANIZE),
  CREATE_BLANK("Create Blank PDF", "Generate custom blank pages", ToolCategory.ORGANIZE),
  COMPRESS("Compress PDF", "Reduce size with live preview", ToolCategory.OPTIMIZE),
  REPAIR("Repair PDF", "Recover damaged PDF structure", ToolCategory.OPTIMIZE),
  FLATTEN("Flatten PDF", "Bake annotations and forms flat", ToolCategory.OPTIMIZE),
  COMPARE("Compare PDFs", "Side-by-side text and page diff", ToolCategory.OPTIMIZE),
  IMAGES_TO_PDF("Images to PDF", "JPG, PNG, WebP with layout control", ToolCategory.CONVERT),
  PDF_TO_IMAGES("PDF to Images", "Export pages as PNG or JPG", ToolCategory.CONVERT),
  TEXT_TO_PDF("Text to PDF", "Convert TXT or Markdown to PDF", ToolCategory.CONVERT),
  HTML_TO_PDF("HTML to PDF", "Render HTML snippets to PDF", ToolCategory.CONVERT),
  PDF_TO_TEXT("PDF to Text", "Extract clean readable text", ToolCategory.CONVERT),
  PDF_TO_DOCX("PDF to DOCX", "Export editable Word document", ToolCategory.CONVERT),
  EXTRACT_IMAGES("Extract Images", "Pull embedded photos from PDF", ToolCategory.CONVERT),
  OCR_PDF("OCR Searchable PDF", "Embed searchable text via OCR", ToolCategory.CONVERT),
  SCAN_CAMERA("Camera Scanner", "Scan, crop, filter, and OCR", ToolCategory.CONVERT),
  PROTECT("Protect & Permissions", "Password, AES encryption, restrictions", ToolCategory.SECURITY),
  UNLOCK("Unlock PDF", "Remove password when authorized", ToolCategory.SECURITY),
  REDACT("Permanent Redact", "Permanently destroy sensitive areas", ToolCategory.SECURITY),
  WATERMARK("Watermark", "Add or remove supported watermarks", ToolCategory.SECURITY),
  REMOVE_METADATA("Remove Metadata", "Strip author, creator, XMP data", ToolCategory.SECURITY),
  PAGE_NUMBERS("Page Numbers & Headers", "Add numbering, headers, footers", ToolCategory.ORGANIZE),
  BATCH_PROCESS("Batch Processing", "Compress or OCR multiple files", ToolCategory.OPTIMIZE),
  SIGNATURES("Signature Library", "Draw, type, or import signatures", ToolCategory.EDIT),
}

enum class ToolCategory(val title: String) {
  ORGANIZE("Organize & Pages"),
  CONVERT("Convert & Scan"),
  OPTIMIZE("Optimize & Inspect"),
  SECURITY("Security & Privacy"),
  EDIT("Sign & Author"),
}

data class PdfDocumentItem(
  val id: Long = 0L,
  val title: String,
  val filePath: String,
  val sourceUri: String? = null,
  val fileSizeBytes: Long,
  val pageCount: Int,
  val createdAt: Long,
  val modifiedAt: Long,
  val lastOpenedAt: Long,
  val isPinned: Boolean = false,
  val isStarred: Boolean = false,
  val isEncrypted: Boolean = false,
  val lastReadPage: Int = 0,
  val thumbnailPath: String? = null,
  val folderName: String = "Workspace",
)

data class BookmarkItem(
  val id: Long = 0L,
  val documentId: Long,
  val pageIndex: Int,
  val label: String,
  val createdAt: Long,
)

data class OutlineNode(
  val title: String,
  val pageIndex: Int,
  val level: Int,
)

data class PdfLinkItem(
  val pageIndex: Int,
  val label: String,
  val url: String?,
  val targetPage: Int?,
)

data class SignatureAsset(
  val id: Long = 0L,
  val name: String,
  val filePath: String,
  val type: SignatureType,
  val createdAt: Long,
)

data class SavedFolderItem(
  val uriString: String,
  val displayName: String,
  val addedAt: Long,
)

data class StorageUsageInfo(
  val workspaceBytes: Long,
  val cacheBytes: Long,
  val availableDeviceBytes: Long,
  val totalDeviceBytes: Long,
  val documentCount: Int,
  val thumbnailCacheBytes: Long = 0L,
  val tempBytes: Long = 0L,
)

data class AppPreferences(
  // 1. Appearance & Personalization
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val dynamicColors: Boolean = false,
  val accentPreset: AccentPreset = AccentPreset.SLATE_NAVY,
  val customPrimaryArgb: Long = 0xFF1B3B5AL,
  val customBackgroundArgb: Long? = null,
  val customSurfaceArgb: Long? = null,
  val cornerRadiusDp: Int = 18,
  val componentShapeStyle: ComponentShapeStyle = ComponentShapeStyle.ROUNDED,
  val cardStyle: CardAppearanceStyle = CardAppearanceStyle.FILLED,
  val buttonStyle: ButtonAppearanceStyle = ButtonAppearanceStyle.FILLED,
  val navBarStyle: NavBarStyle = NavBarStyle.LABELED,
  val toolbarStyle: ToolbarAppearanceStyle = ToolbarAppearanceStyle.SURFACE,
  val iconStyle: IconPackStyle = IconPackStyle.ROUNDED,
  val uiDensity: UiDensity = UiDensity.COMFORTABLE,

  // 2. PDF Reader & Reading Experience
  val defaultZoom: Float = 1.0f,
  val readerFitMode: ReaderFitMode = ReaderFitMode.FIT_WIDTH,
  val readingDirection: ReadingDirection = ReadingDirection.VERTICAL,
  val pageLayout: PageLayoutMode = PageLayoutMode.CONTINUOUS,
  val pageTransition: PageTransitionStyle = PageTransitionStyle.SLIDE,
  val layoutDirectionPref: LayoutDirectionPref = LayoutDirectionPref.LTR,
  val pageSpacingDp: Int = 12,
  val readerReadingMode: ReaderReadingMode = ReaderReadingMode.STANDARD,
  val customPdfBgArgb: Long = 0xFFFFFFFFL,
  val customPdfTextTintArgb: Long = 0xFF191C1FL,
  val applyCustomPdfTextTint: Boolean = false,
  val autoFit: Boolean = true,
  val fullScreenDefault: Boolean = false,
  val keepScreenAwake: Boolean = false,
  val rememberLastPosition: Boolean = true,
  val rememberZoomLevel: Boolean = false,
  val savedZoomLevel: Float = 1.0f,
  val showPageNumbers: Boolean = true,
  val showReadingProgress: Boolean = true,
  val showPageThumbnails: Boolean = false,
  val showBookmarksPanel: Boolean = true,
  val readerBrightness: Float = -1f,
  val darkReadingMode: Boolean = false,

  // 3. Toolbar & Controls
  val toolbarActionOrder: List<ReaderToolbarAction> = ReaderToolbarAction.entries,
  val hiddenToolbarActions: Set<ReaderToolbarAction> = emptySet(),
  val quickAccessTools: Set<PdfToolId> =
    setOf(
      PdfToolId.MERGE,
      PdfToolId.COMPRESS,
      PdfToolId.IMAGES_TO_PDF,
      PdfToolId.SPLIT,
      PdfToolId.PROTECT,
      PdfToolId.OCR_PDF,
    ),
  val toolbarLabelMode: ToolbarLabelMode = ToolbarLabelMode.ICON_ONLY,
  val compactToolbar: Boolean = false,
  val quickActionMenuItems: Set<ReaderToolbarAction> =
    setOf(
      ReaderToolbarAction.ASK_AI,
      ReaderToolbarAction.ROTATE,
      ReaderToolbarAction.PRINT,
      ReaderToolbarAction.SHARE,
    ),

  // 4. File Management
  val defaultFileView: FileViewMode = FileViewMode.LIST,
  val gridColumnCount: Int = 2,
  val thumbnailSize: ThumbnailSizePref = ThumbnailSizePref.MEDIUM,
  val folderDisplayStyle: FolderDisplayStyle = FolderDisplayStyle.CHIPS,
  val defaultSortBy: SortBy = SortBy.DATE,
  val defaultSortAscending: Boolean = false,
  val groupFilesBy: FileGroupBy = FileGroupBy.NONE,
  val showFileExtensions: Boolean = false,
  val showHiddenFiles: Boolean = false,
  val showFileSizes: Boolean = true,
  val showModificationDates: Boolean = true,
  val defaultSaveFolderName: String = "Workspace",
  val fileNamePrefix: String = "Folio_",
  val recentFilesLimit: Int = 20,
  val defaultOpenBehavior: OpenBehavior = OpenBehavior.RESUME_LAST_PAGE,
  val confirmBeforeDelete: Boolean = true,

  // 5. PDF Processing
  val defaultCompressionPreset: CompressionPreset = CompressionPreset.RECOMMENDED,
  val defaultImageExportExt: String = "PNG",
  val defaultImageQuality: Int = 88,
  val defaultPageSize: PdfPageSize = PdfPageSize.A4,
  val defaultOrientation: PageOrientation = PageOrientation.AUTO,
  val defaultMarginPt: Float = 24f,
  val defaultImageScaleMode: ImageScaleMode = ImageScaleMode.FIT,
  val outputNamingPattern: OutputNamingPattern = OutputNamingPattern.NAME_SUFFIX,
  val preserveOriginals: Boolean = true,
  val autoOpenProcessedPdf: Boolean = false,
  val confirmBeforeOverwrite: Boolean = true,

  // 6. AI Assistant
  val aiEnabled: Boolean = true,
  val aiLanguage: String = "English",
  val aiResponseLength: AiResponseLength = AiResponseLength.BALANCED,
  val aiSummaryDetail: AiSummaryDetail = AiSummaryDetail.SECTION_OVERVIEW,
  val aiExplanationStyle: AiExplanationStyle = AiExplanationStyle.PLAIN_LANGUAGE,
  val aiIncludeDocumentContext: Boolean = true,
  val aiIncludePageReferences: Boolean = true,
  val aiAutoDetectLanguage: Boolean = false,
  val requireUploadConsent: Boolean = true,
  val aiHistoryClearedAt: Long = 0L,

  // 7. Privacy & Security
  val appLockEnabled: Boolean = false,
  val biometricUnlockEnabled: Boolean = false,
  val appPinHash: String? = null,
  val autoLockTimeoutSec: Int = 60,
  val hideSensitiveThumbnails: Boolean = false,
  val secureExternalOpenPrompt: Boolean = true,

  // 8. Notifications
  val notifyProcessingCompleted: Boolean = true,
  val notifyProcessingFailed: Boolean = true,
  val notifyOcrCompleted: Boolean = true,
  val notifyConversionCompleted: Boolean = true,
  val notifyAiCompleted: Boolean = false,
  val notifyBackgroundProgress: Boolean = true,
  val notifyStorageWarnings: Boolean = true,

  // 9. Storage & Performance
  val autoCacheCleanup: Boolean = false,
  val renderQuality: RenderQuality = RenderQuality.HIGH,
  val thumbnailQuality: RenderQuality = RenderQuality.BALANCED,
  val thumbnailCacheMb: Int = 64,
  val memoryOptimization: Boolean = true,
  val batterySafeBackgroundWork: Boolean = true,

  // 10. Accessibility
  val fontScaleMultiplier: Float = 1.0f,
  val largerTouchTargets: Boolean = false,
  val highContrastMode: Boolean = false,
  val reduceAnimations: Boolean = false,
  val hapticFeedbackEnabled: Boolean = true,
  val improvedIconLabels: Boolean = false,
)
