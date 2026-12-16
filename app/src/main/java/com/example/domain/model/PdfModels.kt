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
)

data class AppPreferences(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val dynamicColors: Boolean = false,
  val accentPreset: AccentPreset = AccentPreset.SLATE_NAVY,
  val defaultZoom: Float = 1.0f,
  val readingDirection: ReadingDirection = ReadingDirection.VERTICAL,
  val pageLayout: PageLayoutMode = PageLayoutMode.CONTINUOUS,
  val autoFit: Boolean = true,
  val fullScreenDefault: Boolean = false,
  val readerBrightness: Float = -1f,
  val darkReadingMode: Boolean = false,
  val defaultSaveFolderName: String = "Workspace",
  val fileNamePrefix: String = "Folio_",
  val recentFilesLimit: Int = 20,
  val confirmBeforeDelete: Boolean = true,
  val renderQuality: RenderQuality = RenderQuality.HIGH,
  val thumbnailCacheMb: Int = 64,
  val memoryOptimization: Boolean = true,
  val aiEnabled: Boolean = true,
  val aiLanguage: String = "English",
  val aiResponseLength: AiResponseLength = AiResponseLength.BALANCED,
  val requireUploadConsent: Boolean = true,
)
