package com.example.ui.screens.tools

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.DocumentRepository
import com.example.data.local.PreferencesRepository
import com.example.data.notifications.FolioNotificationCategory
import com.example.data.notifications.FolioNotificationManager
import com.example.data.pdf.CompressionPreviewResult
import com.example.data.pdf.ImageExportFormat
import com.example.data.pdf.PdfComparisonResult
import com.example.data.pdf.PdfConversionAndCompressionEngine
import com.example.data.pdf.PdfPageToolsEngine
import com.example.data.pdf.PdfReaderEngine
import com.example.data.pdf.PdfSecurityEngine
import com.example.data.pdf.PdfWorkspaceStorage
import com.example.data.work.PdfBatchWorker
import com.example.domain.model.AppPreferences
import com.example.domain.model.CompressionPreset
import com.example.domain.model.ImageScaleMode
import com.example.domain.model.OutputNamingPattern
import com.example.domain.model.PageOrientation
import com.example.domain.model.PdfDocumentItem
import com.example.domain.model.PdfPageSize
import com.example.domain.model.PdfToolId
import com.example.domain.model.RenderQuality
import com.example.domain.model.SignatureAsset
import com.example.domain.model.SignatureType
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ToolsUiState(
  val documents: List<PdfDocumentItem> = emptyList(),
  val signatures: List<SignatureAsset> = emptyList(),
  val preferences: AppPreferences = AppPreferences(),
  val isProcessing: Boolean = false,
  val progressText: String? = null,
  val resultDocument: PdfDocumentItem? = null,
  val compressionPreview: CompressionPreviewResult? = null,
  val comparisonResult: PdfComparisonResult? = null,
  val extractedTextResult: String? = null,
  val exportedFiles: List<File> = emptyList(),
  val batchWorkInfo: WorkInfo? = null,
  val statusMessage: String? = null,
)

@HiltViewModel
class ToolsViewModel @Inject constructor(
  @ApplicationContext private val context: Context,
  private val repository: DocumentRepository,
  private val preferencesRepository: PreferencesRepository,
  private val notificationManager: FolioNotificationManager,
  private val storage: PdfWorkspaceStorage,
  private val readerEngine: PdfReaderEngine,
  private val pageToolsEngine: PdfPageToolsEngine,
  private val conversionEngine: PdfConversionAndCompressionEngine,
  private val securityEngine: PdfSecurityEngine,
  private val workManager: WorkManager,
) : ViewModel() {

  private val isProcessing = MutableStateFlow(false)
  private val progressText = MutableStateFlow<String?>(null)
  private val resultDocument = MutableStateFlow<PdfDocumentItem?>(null)
  private val compressionPreview = MutableStateFlow<CompressionPreviewResult?>(null)
  private val comparisonResult = MutableStateFlow<PdfComparisonResult?>(null)
  private val extractedTextResult = MutableStateFlow<String?>(null)
  private val exportedFiles = MutableStateFlow<List<File>>(emptyList())
  private val batchWorkInfo = MutableStateFlow<WorkInfo?>(null)
  private val statusMessage = MutableStateFlow<String?>(null)
  private var activeJob: Job? = null
  private var activeWorkId: UUID? = null

  val uiState: StateFlow<ToolsUiState> =
    combine(
        repository.observeAllDocuments(),
        repository.observeSignatures(),
        preferencesRepository.preferences,
        isProcessing,
        progressText,
        resultDocument,
        compressionPreview,
        comparisonResult,
        extractedTextResult,
        exportedFiles,
        batchWorkInfo,
        statusMessage,
      ) { arr ->
        @Suppress("UNCHECKED_CAST")
        ToolsUiState(
          documents = arr[0] as List<PdfDocumentItem>,
          signatures = arr[1] as List<SignatureAsset>,
          preferences = arr[2] as AppPreferences,
          isProcessing = arr[3] as Boolean,
          progressText = arr[4] as String?,
          resultDocument = arr[5] as PdfDocumentItem?,
          compressionPreview = arr[6] as CompressionPreviewResult?,
          comparisonResult = arr[7] as PdfComparisonResult?,
          extractedTextResult = arr[8] as String?,
          exportedFiles = arr[9] as List<File>,
          batchWorkInfo = arr[10] as WorkInfo?,
          statusMessage = arr[11] as String?,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ToolsUiState(),
      )

  fun formatOutputName(
    baseName: String,
    suffix: String,
    prefs: AppPreferences = uiState.value.preferences,
  ): String {
    val cleanBase = baseName.removeSuffix(".pdf").ifBlank { "Document" }
    return when (prefs.outputNamingPattern) {
      OutputNamingPattern.PREFIX_NAME -> "${prefs.fileNamePrefix}${cleanBase}_$suffix"
      OutputNamingPattern.NAME_SUFFIX -> "${cleanBase}_$suffix"
      OutputNamingPattern.NAME_TIMESTAMP -> {
        val stamp = SimpleDateFormat("MMdd_HHmm", Locale.US).format(Date())
        "${cleanBase}_${suffix}_$stamp"
      }
    }
  }

  fun resetTransientResults() {
    resultDocument.value = null
    compressionPreview.value = null
    comparisonResult.value = null
    extractedTextResult.value = null
    exportedFiles.value = emptyList()
    progressText.value = null
    statusMessage.value = null
  }

  fun cancelCurrentJob() {
    activeJob?.cancel()
    isProcessing.value = false
    progressText.value = null
    statusMessage.value = "Operation cancelled"
  }

  fun recordToolUse(toolId: PdfToolId) {
    viewModelScope.launch { repository.recordToolUse(toolId) }
  }

  fun clearMessage() {
    statusMessage.value = null
  }

  fun runMerge(docs: List<PdfDocumentItem>, outputName: String) {
    launchToolTask("Merging ${docs.size} PDFs...") {
      pageToolsEngine.mergePdfs(docs, outputName)
        .onSuccess { doc ->
          resultDocument.value = doc
          statusMessage.value = "Merged into \"${doc.title}\""
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Merge failed" }
    }
  }

  fun runSplitRange(doc: PdfDocumentItem, startPage: Int, endPage: Int, outputName: String) {
    launchToolTask("Splitting pages $startPage–$endPage...") {
      pageToolsEngine.splitPdfByRange(doc, startPage, endPage, outputName)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Created \"${res.title}\""
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Split failed" }
    }
  }

  fun runSplitEveryN(doc: PdfDocumentItem, chunkSize: Int) {
    launchToolTask("Splitting every $chunkSize pages...") {
      pageToolsEngine.splitPdfEveryNPages(doc, chunkSize)
        .onSuccess { parts ->
          resultDocument.value = parts.firstOrNull()
          statusMessage.value = "Created ${parts.size} split PDF files"
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Split failed" }
    }
  }

  fun runExtractPages(doc: PdfDocumentItem, pagesSpec: String, outputName: String) {
    val parsed = parsePageSpec(pagesSpec, doc.pageCount)
    if (parsed.isEmpty()) {
      statusMessage.value = "Enter valid page numbers (e.g., 1, 3, 5-7)"
      return
    }
    launchToolTask("Extracting ${parsed.size} pages...") {
      pageToolsEngine.extractPages(doc, parsed, outputName)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Extracted to \"${res.title}\""
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Extract failed" }
    }
  }

  fun runRotate(doc: PdfDocumentItem, degrees: Int, pagesSpec: String, outputName: String) {
    val parsed =
      if (pagesSpec.isBlank()) null
      else parsePageSpec(pagesSpec, doc.pageCount).toSet().takeIf { it.isNotEmpty() }
    launchToolTask("Rotating PDF...") {
      pageToolsEngine.rotatePages(doc, degrees, parsed, outputName)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Saved rotated PDF \"${res.title}\""
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Rotate failed" }
    }
  }

  fun runCrop(
    doc: PdfDocumentItem,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    outputName: String,
  ) {
    launchToolTask("Cropping margins...") {
      pageToolsEngine.cropPages(doc, left, top, right, bottom, outputName)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Saved cropped PDF \"${res.title}\""
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Crop failed" }
    }
  }

  fun runCreateBlank(title: String, pageCount: Int, size: PdfPageSize, landscape: Boolean) {
    launchToolTask("Creating blank PDF...") {
      repository.createBlankPdf(title, pageCount, size, landscape)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Created \"${res.title}\""
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Creation failed" }
    }
  }

  fun runCompressionPreview(
    doc: PdfDocumentItem,
    preset: CompressionPreset,
    grayscale: Boolean,
    stripMetadata: Boolean,
  ) {
    launchToolTask("Compressing preview (${preset.label})...") {
      conversionEngine.generateCompressionPreview(doc, preset, grayscale, stripMetadata)
        .onSuccess { preview ->
          compressionPreview.value = preview
          statusMessage.value = "Compression preview ready"
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Compression failed" }
    }
  }

  fun commitCompression(
    doc: PdfDocumentItem,
    outputName: String,
    overwriteOriginal: Boolean,
  ) {
    val preview = compressionPreview.value ?: return
    val allowOverwrite = overwriteOriginal && !uiState.value.preferences.preserveOriginals
    launchToolTask("Saving compressed PDF...") {
      conversionEngine.commitCompressedPdf(preview, doc, outputName, allowOverwrite)
        .onSuccess { saved ->
          compressionPreview.value = null
          resultDocument.value = saved
          statusMessage.value = "Saved compressed PDF \"${saved.title}\""
          notificationManager.notifyIfEnabled(
            FolioNotificationCategory.PROCESSING_COMPLETED,
            "Compression complete",
            "Saved \"${saved.title}\"",
          )
        }
        .onFailure {
          val msg = it.localizedMessage ?: "Save failed"
          statusMessage.value = msg
          notificationManager.notifyIfEnabled(
            FolioNotificationCategory.PROCESSING_FAILED,
            "Compression failed",
            msg,
          )
        }
    }
  }

  fun runRepair(doc: PdfDocumentItem, outputName: String) {
    launchToolTask("Repairing PDF structure...") {
      pageToolsEngine.repairPdf(doc, outputName)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Repaired copy saved as \"${res.title}\""
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Repair failed" }
    }
  }

  fun runFlatten(doc: PdfDocumentItem, outputName: String) {
    launchToolTask("Flattening annotations and layers...") {
      pageToolsEngine.flattenPdf(doc, outputName)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Flattened PDF saved as \"${res.title}\""
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Flatten failed" }
    }
  }

  fun runCompare(doc1: PdfDocumentItem, doc2: PdfDocumentItem) {
    launchToolTask("Comparing PDFs...") {
      pageToolsEngine.compareTwoPdfs(doc1, doc2)
        .onSuccess { comparisonResult.value = it }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Comparison failed" }
    }
  }

  fun runImagesToPdf(
    uris: List<Uri>,
    pageSize: PdfPageSize,
    orientation: PageOrientation,
    marginPt: Float,
    quality: Int,
    perPage: Int,
    scaleMode: ImageScaleMode,
    outputName: String,
  ) {
    launchToolTask("Building PDF from ${uris.size} images...") {
      conversionEngine.imagesToPdf(
          imageUris = uris,
          pageSize = pageSize,
          orientation = orientation,
          marginPt = marginPt,
          jpegQuality = quality,
          itemsPerPage = perPage,
          scaleMode = scaleMode,
          outputTitle = outputName,
        )
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Created \"${res.title}\""
          notificationManager.notifyIfEnabled(
            FolioNotificationCategory.CONVERSION_COMPLETED,
            "Images converted to PDF",
            "Created \"${res.title}\"",
          )
        }
        .onFailure {
          val msg = it.localizedMessage ?: "Conversion failed"
          statusMessage.value = msg
          notificationManager.notifyIfEnabled(
            FolioNotificationCategory.PROCESSING_FAILED,
            "Image conversion failed",
            msg,
          )
        }
    }
  }

  fun runPdfToImages(doc: PdfDocumentItem, format: ImageExportFormat) {
    launchToolTask("Rendering pages to ${format.name}...") {
      conversionEngine.pdfToImages(doc, format)
        .onSuccess { files ->
          exportedFiles.value = files
          statusMessage.value = "Exported ${files.size} ${format.name} images"
          notificationManager.notifyIfEnabled(
            FolioNotificationCategory.CONVERSION_COMPLETED,
            "PDF exported as images",
            "Saved ${files.size} ${format.name} files",
          )
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Export failed" }
    }
  }

  fun runTextToPdf(text: String, outputName: String, size: PdfPageSize) {
    launchToolTask("Converting text to PDF...") {
      conversionEngine.textToPdf(text, outputName, size)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Created \"${res.title}\""
          notificationManager.notifyIfEnabled(
            FolioNotificationCategory.CONVERSION_COMPLETED,
            "Text converted to PDF",
            "Created \"${res.title}\"",
          )
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Conversion failed" }
    }
  }

  fun runHtmlToPdf(html: String, outputName: String) {
    launchToolTask("Rendering HTML to PDF...") {
      conversionEngine.htmlToPdf(html, outputName)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Created \"${res.title}\""
          notificationManager.notifyIfEnabled(
            FolioNotificationCategory.CONVERSION_COMPLETED,
            "HTML converted to PDF",
            "Created \"${res.title}\"",
          )
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Conversion failed" }
    }
  }

  fun runPdfToText(doc: PdfDocumentItem) {
    launchToolTask("Extracting text...") {
      pageToolsEngine.extractTextToFile(doc)
        .onSuccess { (file, text) ->
          exportedFiles.value = listOf(file)
          extractedTextResult.value = text
          statusMessage.value = "Extracted text to ${file.name}"
          notificationManager.notifyIfEnabled(
            FolioNotificationCategory.CONVERSION_COMPLETED,
            "Text extracted",
            "Saved ${file.name}",
          )
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Extraction failed" }
    }
  }

  fun runPdfToDocx(doc: PdfDocumentItem) {
    launchToolTask("Generating DOCX archive...") {
      conversionEngine.pdfToDocx(doc)
        .onSuccess { file ->
          exportedFiles.value = listOf(file)
          statusMessage.value = "Exported ${file.name}"
          notificationManager.notifyIfEnabled(
            FolioNotificationCategory.CONVERSION_COMPLETED,
            "DOCX export complete",
            "Saved ${file.name}",
          )
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "DOCX export failed" }
    }
  }

  fun runExtractImages(doc: PdfDocumentItem) {
    launchToolTask("Extracting embedded images...") {
      pageToolsEngine.extractImages(doc)
        .onSuccess { files ->
          exportedFiles.value = files
          statusMessage.value =
            if (files.isEmpty()) "No embedded raster images found in this PDF"
            else "Extracted ${files.size} images"
          if (files.isNotEmpty()) {
            notificationManager.notifyIfEnabled(
              FolioNotificationCategory.CONVERSION_COMPLETED,
              "Images extracted",
              "Extracted ${files.size} image(s) from ${doc.title}",
            )
          }
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Extraction failed" }
    }
  }

  fun runOcrSearchablePdf(doc: PdfDocumentItem, outputName: String) {
    launchToolTask("Running on-device OCR...") {
      conversionEngine.createSearchablePdfWithOcr(doc, outputName) { current, total ->
          progressText.value = "OCR page $current of $total..."
        }
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Searchable OCR PDF saved as \"${res.title}\""
          notificationManager.notifyIfEnabled(
            FolioNotificationCategory.OCR_COMPLETED,
            "OCR complete",
            "Searchable PDF \"${res.title}\" is ready",
          )
        }
        .onFailure {
          val msg = it.localizedMessage ?: "OCR failed"
          statusMessage.value = msg
          notificationManager.notifyIfEnabled(
            FolioNotificationCategory.PROCESSING_FAILED,
            "OCR failed",
            msg,
          )
        }
    }
  }

  fun runProtect(
    doc: PdfDocumentItem,
    userPass: String,
    ownerPass: String,
    allowPrint: Boolean,
    allowCopy: Boolean,
    allowEdit: Boolean,
    outputName: String,
  ) {
    launchToolTask("Encrypting PDF...") {
      securityEngine.protectPdf(doc, userPass, ownerPass, allowPrint, allowCopy, allowEdit, outputName)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Protected PDF saved as \"${res.title}\""
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Encryption failed" }
    }
  }

  fun runUnlock(doc: PdfDocumentItem, password: String, outputName: String) {
    launchToolTask("Decrypting PDF...") {
      securityEngine.unlockPdf(doc, password, outputName)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Unlocked PDF saved as \"${res.title}\""
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Unlock failed" }
    }
  }

  fun runAddWatermark(
    doc: PdfDocumentItem,
    text: String,
    opacity: Float,
    fontSize: Float,
    outputName: String,
  ) {
    launchToolTask("Adding watermark...") {
      pageToolsEngine.addWatermark(doc, text, opacity, fontSize, outputName)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Watermarked PDF saved as \"${res.title}\""
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Watermark failed" }
    }
  }

  fun runRemoveWatermark(doc: PdfDocumentItem, outputName: String) {
    launchToolTask("Scanning & removing supported watermarks...") {
      pageToolsEngine.removeSupportedWatermarks(doc, outputName)
        .onSuccess { (res, count) ->
          resultDocument.value = res
          statusMessage.value =
            if (count > 0) "Removed $count watermark stream(s) in \"${res.title}\""
            else "No removable marked watermark streams detected; baked raster watermarks cannot be stripped automatically."
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Operation failed" }
    }
  }

  fun runRemoveMetadata(doc: PdfDocumentItem, outputName: String) {
    launchToolTask("Stripping document metadata...") {
      securityEngine.removeMetadata(doc, outputName)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Metadata removed in \"${res.title}\""
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Metadata removal failed" }
    }
  }

  fun runPageNumbersAndHeaders(
    doc: PdfDocumentItem,
    pageNumbers: Boolean,
    header: String,
    footer: String,
    outputName: String,
  ) {
    launchToolTask("Adding page numbers & headers...") {
      pageToolsEngine.addPageNumbersAndHeaders(doc, pageNumbers, header, footer, outputName)
        .onSuccess { res ->
          resultDocument.value = res
          statusMessage.value = "Saved \"${res.title}\""
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Operation failed" }
    }
  }

  fun enqueueBatch(mode: String, docs: List<PdfDocumentItem>, preset: CompressionPreset) {
    if (docs.isEmpty()) return
    val constraints =
      Constraints.Builder()
        .setRequiresBatteryNotLow(uiState.value.preferences.batterySafeBackgroundWork)
        .build()
    val request =
      OneTimeWorkRequestBuilder<PdfBatchWorker>()
        .setConstraints(constraints)
        .setInputData(
          workDataOf(
            PdfBatchWorker.KEY_MODE to mode,
            PdfBatchWorker.KEY_DOC_IDS to docs.map { it.id }.toLongArray(),
            PdfBatchWorker.KEY_PRESET to preset.name,
          )
        )
        .build()
    activeWorkId = request.id
    workManager.enqueue(request)
    viewModelScope.launch {
      workManager.getWorkInfoByIdFlow(request.id).collect { info -> batchWorkInfo.value = info }
    }
  }

  fun cancelBatchWork() {
    activeWorkId?.let { workManager.cancelWorkById(it) }
  }

  fun shareExportedFile(file: File): Intent {
    val uri = storage.shareUriForFile(file)
    val mime =
      when (file.extension.lowercase()) {
        "png", "jpg", "jpeg", "webp" -> "image/*"
        "txt" -> "text/plain"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        else -> "application/pdf"
      }
    return Intent(Intent.ACTION_SEND).apply {
      type = mime
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  }

  fun readTextFromUri(uri: Uri, onLoaded: (String) -> Unit) {
    viewModelScope.launch(Dispatchers.IO) {
      val content =
        runCatching {
          context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull().orEmpty()
      withContext(Dispatchers.Main) { onLoaded(content) }
    }
  }

  // Page Organizer support
  suspend fun renderOrganizerThumbnail(filePath: String, pageIdx: Int): Bitmap? {
    readerEngine.openDocument(File(filePath), null)
    return readerEngine.renderPage(filePath, pageIdx, 260, RenderQuality.BALANCED, isThumbnail = true)
  }

  fun saveOrganizedPages(
    doc: PdfDocumentItem,
    plan: List<Pair<Int, Int>>,
    replaceMap: Map<Int, Pair<File, Int>>,
    outputName: String,
    onSaved: (Long) -> Unit,
  ) {
    launchToolTask("Rebuilding document pages...") {
      pageToolsEngine.applyPageOrganization(doc, plan, replaceMap, outputName)
        .onSuccess { saved ->
          resultDocument.value = saved
          statusMessage.value = "Saved \"${saved.title}\""
          onSaved(saved.id)
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Failed to organize pages" }
    }
  }

  // Signature library management
  fun saveSignature(name: String, bitmap: Bitmap, type: SignatureType) {
    viewModelScope.launch(Dispatchers.IO) {
      val file = File(storage.signaturesRoot, "sig_${UUID.randomUUID()}.png")
      FileOutputStream(file).use { fos -> bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos) }
      repository.saveSignature(name.ifBlank { "Signature" }, file, type)
    }
  }

  fun importSignatureImage(uri: Uri) {
    viewModelScope.launch(Dispatchers.IO) {
      val bmp =
        context.contentResolver.openInputStream(uri)?.use {
          android.graphics.BitmapFactory.decodeStream(it)
        } ?: return@launch
      val file = File(storage.signaturesRoot, "sig_${UUID.randomUUID()}.png")
      FileOutputStream(file).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 95, fos) }
      bmp.recycle()
      repository.saveSignature("Imported Signature", file, SignatureType.IMAGE)
    }
  }

  fun deleteSignature(asset: SignatureAsset) {
    viewModelScope.launch { repository.deleteSignature(asset) }
  }

  private fun launchToolTask(message: String, block: suspend () -> Unit) {
    activeJob?.cancel()
    activeJob =
      viewModelScope.launch {
        isProcessing.value = true
        progressText.value = message
        block()
        isProcessing.value = false
        progressText.value = null
      }
  }

  private fun parsePageSpec(spec: String, maxPages: Int): List<Int> {
    val result = mutableListOf<Int>()
    spec.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { token ->
      if ("-" in token) {
        val parts = token.split("-")
        val a = parts.getOrNull(0)?.trim()?.toIntOrNull()
        val b = parts.getOrNull(1)?.trim()?.toIntOrNull()
        if (a != null && b != null) {
          val start = a.coerceIn(1, maxPages)
          val end = b.coerceIn(start, maxPages)
          for (p in start..end) result.add(p - 1)
        }
      } else {
        token.toIntOrNull()?.let { p ->
          if (p in 1..maxPages) result.add(p - 1)
        }
      }
    }
    return result.distinct()
  }
}
