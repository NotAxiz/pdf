package com.example.ui.screens.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DocumentRepository
import com.example.data.local.PreferencesRepository
import com.example.data.pdf.AnnotationToolMode
import com.example.data.pdf.PdfAnnotationAndEditEngine
import com.example.data.pdf.PdfEditorElement
import com.example.data.pdf.PdfPageToolsEngine
import com.example.data.pdf.PdfReaderEngine
import com.example.data.pdf.PdfSearchMatch
import com.example.data.pdf.PdfWorkspaceStorage
import com.example.data.pdf.TextAlignOption
import com.example.domain.model.AppPreferences
import com.example.domain.model.BookmarkItem
import com.example.domain.model.OutlineNode
import com.example.domain.model.PageLayoutMode
import com.example.domain.model.PdfDocumentItem
import com.example.domain.model.PdfLinkItem
import com.example.domain.model.ReaderFitMode
import com.example.domain.model.ReaderReadingMode
import com.example.domain.model.ReadingDirection
import com.example.domain.model.SignatureAsset
import com.example.domain.model.SignatureType
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ReaderLoadState {
  data object Loading : ReaderLoadState

  data class NeedsPassword(val message: String?) : ReaderLoadState

  data object Ready : ReaderLoadState

  data class Error(val message: String) : ReaderLoadState
}

data class ReaderUiState(
  val document: PdfDocumentItem? = null,
  val loadState: ReaderLoadState = ReaderLoadState.Loading,
  val pageCount: Int = 0,
  val currentPage: Int = 0,
  val pageAspectRatios: List<Float> = emptyList(),
  val outline: List<OutlineNode> = emptyList(),
  val links: List<PdfLinkItem> = emptyList(),
  val bookmarks: List<BookmarkItem> = emptyList(),
  val signatures: List<SignatureAsset> = emptyList(),
  val readingDirection: ReadingDirection = ReadingDirection.VERTICAL,
  val pageLayout: PageLayoutMode = PageLayoutMode.CONTINUOUS,
  val darkReadingMode: Boolean = false,
  val fullScreen: Boolean = false,
  val zoom: Float = 1.0f,
  val fitModeLabel: String = "Fit Width",
  val brightnessOverride: Float = -1f,
  val searchQuery: String = "",
  val searchResults: List<PdfSearchMatch> = emptyList(),
  val isSearching: Boolean = false,
  val extractedPageText: String = "",
  val isEditMode: Boolean = false,
  val activeTool: AnnotationToolMode = AnnotationToolMode.NONE,
  val activeColorArgb: Int = 0xFFC84B31.toInt(),
  val strokeWidthRatio: Float = 0.0045f,
  val editorElements: List<PdfEditorElement> = emptyList(),
  val selectedElementId: String? = null,
  val canUndo: Boolean = false,
  val canRedo: Boolean = false,
  val isSavingEdits: Boolean = false,
  val preferences: AppPreferences = AppPreferences(),
  val statusMessage: String? = null,
)

@HiltViewModel
class PdfReaderViewModel @Inject constructor(
  @ApplicationContext private val context: Context,
  private val repository: DocumentRepository,
  private val preferencesRepository: PreferencesRepository,
  private val storage: PdfWorkspaceStorage,
  private val readerEngine: PdfReaderEngine,
  private val annotationEngine: PdfAnnotationAndEditEngine,
  private val pageToolsEngine: PdfPageToolsEngine,
) : ViewModel() {

  private val documentFlow = MutableStateFlow<PdfDocumentItem?>(null)
  private val loadStateFlow = MutableStateFlow<ReaderLoadState>(ReaderLoadState.Loading)
  private val pageCountFlow = MutableStateFlow(0)
  private val currentPageFlow = MutableStateFlow(0)
  private val aspectRatiosFlow = MutableStateFlow<List<Float>>(emptyList())
  private val outlineFlow = MutableStateFlow<List<OutlineNode>>(emptyList())
  private val linksFlow = MutableStateFlow<List<PdfLinkItem>>(emptyList())
  private val bookmarksFlow = MutableStateFlow<List<BookmarkItem>>(emptyList())
  private val readingDirectionFlow = MutableStateFlow(ReadingDirection.VERTICAL)
  private val pageLayoutFlow = MutableStateFlow(PageLayoutMode.CONTINUOUS)
  private val darkReadingFlow = MutableStateFlow(false)
  private val fullScreenFlow = MutableStateFlow(false)
  private val zoomFlow = MutableStateFlow(1.0f)
  private val fitLabelFlow = MutableStateFlow("Fit Width")
  private val brightnessFlow = MutableStateFlow(-1f)
  private val searchQueryFlow = MutableStateFlow("")
  private val searchResultsFlow = MutableStateFlow<List<PdfSearchMatch>>(emptyList())
  private val isSearchingFlow = MutableStateFlow(false)
  private val extractedPageTextFlow = MutableStateFlow("")
  private val isEditModeFlow = MutableStateFlow(false)
  private val activeToolFlow = MutableStateFlow(AnnotationToolMode.NONE)
  private val activeColorFlow = MutableStateFlow(0xFFC84B31.toInt())
  private val strokeWidthFlow = MutableStateFlow(0.0045f)
  private val editorElementsFlow = MutableStateFlow<List<PdfEditorElement>>(emptyList())
  private val selectedElementIdFlow = MutableStateFlow<String?>(null)
  private val undoStack = ArrayDeque<List<PdfEditorElement>>()
  private val redoStack = ArrayDeque<List<PdfEditorElement>>()
  private val undoRedoCountsFlow = MutableStateFlow(0 to 0)
  private val isSavingFlow = MutableStateFlow(false)
  private val statusMessageFlow = MutableStateFlow<String?>(null)

  private var loadedDocId: Long = -1L
  private var activePassword: String? = null
  private var activeRenderPath: String = ""

  val uiState: StateFlow<ReaderUiState> =
    combine(
        documentFlow,
        loadStateFlow,
        pageCountFlow,
        currentPageFlow,
        aspectRatiosFlow,
        outlineFlow,
        linksFlow,
        bookmarksFlow,
        repository.observeSignatures(),
        readingDirectionFlow,
        pageLayoutFlow,
        darkReadingFlow,
        fullScreenFlow,
        zoomFlow,
        fitLabelFlow,
        brightnessFlow,
        searchQueryFlow,
        searchResultsFlow,
        isSearchingFlow,
        extractedPageTextFlow,
        isEditModeFlow,
        activeToolFlow,
        activeColorFlow,
        strokeWidthFlow,
        editorElementsFlow,
        selectedElementIdFlow,
        undoRedoCountsFlow,
        isSavingFlow,
        preferencesRepository.preferences,
        statusMessageFlow,
      ) { arr ->
        @Suppress("UNCHECKED_CAST")
        ReaderUiState(
          document = arr[0] as PdfDocumentItem?,
          loadState = arr[1] as ReaderLoadState,
          pageCount = arr[2] as Int,
          currentPage = arr[3] as Int,
          pageAspectRatios = arr[4] as List<Float>,
          outline = arr[5] as List<OutlineNode>,
          links = arr[6] as List<PdfLinkItem>,
          bookmarks = arr[7] as List<BookmarkItem>,
          signatures = arr[8] as List<SignatureAsset>,
          readingDirection = arr[9] as ReadingDirection,
          pageLayout = arr[10] as PageLayoutMode,
          darkReadingMode = arr[11] as Boolean,
          fullScreen = arr[12] as Boolean,
          zoom = arr[13] as Float,
          fitModeLabel = arr[14] as String,
          brightnessOverride = arr[15] as Float,
          searchQuery = arr[16] as String,
          searchResults = arr[17] as List<PdfSearchMatch>,
          isSearching = arr[18] as Boolean,
          extractedPageText = arr[19] as String,
          isEditMode = arr[20] as Boolean,
          activeTool = arr[21] as AnnotationToolMode,
          activeColorArgb = arr[22] as Int,
          strokeWidthRatio = arr[23] as Float,
          editorElements = arr[24] as List<PdfEditorElement>,
          selectedElementId = arr[25] as String?,
          canUndo = (arr[26] as Pair<Int, Int>).first > 0,
          canRedo = (arr[26] as Pair<Int, Int>).second > 0,
          isSavingEdits = arr[27] as Boolean,
          preferences = arr[28] as AppPreferences,
          statusMessage = arr[29] as String?,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReaderUiState(),
      )

  fun initDocument(documentId: Long, initialPage: Int) {
    if (loadedDocId == documentId && loadStateFlow.value is ReaderLoadState.Ready) return
    loadedDocId = documentId

    viewModelScope.launch {
      repository.observeBookmarks(documentId).collect { list -> bookmarksFlow.value = list }
    }

    viewModelScope.launch {
      val prefs = preferencesRepository.preferences.first()
      readingDirectionFlow.value = prefs.readingDirection
      pageLayoutFlow.value = prefs.pageLayout
      darkReadingFlow.value =
        prefs.darkReadingMode || prefs.readerReadingMode == ReaderReadingMode.NIGHT
      fullScreenFlow.value = prefs.fullScreenDefault
      val initialZoom =
        when {
          prefs.rememberZoomLevel -> prefs.savedZoomLevel.coerceIn(0.75f, 3.5f)
          prefs.readerFitMode == ReaderFitMode.FIT_PAGE -> 0.88f
          prefs.readerFitMode == ReaderFitMode.FIT_WIDTH -> 1.0f
          else -> prefs.defaultZoom.coerceIn(0.75f, 3.5f)
        }
      zoomFlow.value = initialZoom
      fitLabelFlow.value = prefs.readerFitMode.label
      brightnessFlow.value = prefs.readerBrightness

      val doc = repository.getDocument(documentId)
      if (doc == null) {
        loadStateFlow.value = ReaderLoadState.Error("Document not found in workspace.")
        return@launch
      }
      documentFlow.value = doc
      val startPage = if (prefs.rememberLastPosition) initialPage else 0
      openWithPassword(doc, null, startPage)
    }
  }

  fun submitPassword(password: String) {
    val doc = documentFlow.value ?: return
    viewModelScope.launch { openWithPassword(doc, password, currentPageFlow.value) }
  }

  private suspend fun openWithPassword(doc: PdfDocumentItem, password: String?, targetPage: Int) {
    loadStateFlow.value = ReaderLoadState.Loading
    val file = File(doc.filePath)
    if (!file.exists()) {
      loadStateFlow.value = ReaderLoadState.Error("PDF file is missing on device storage.")
      return
    }
    val res = readerEngine.openDocument(file, password)
    res
      .onSuccess { info ->
        activePassword = password
        activeRenderPath = (info.unlockedTempFile ?: file).absolutePath
        pageCountFlow.value = info.pageCount
        aspectRatiosFlow.value = info.pageAspectRatios
        outlineFlow.value = info.outline
        linksFlow.value = info.links
        currentPageFlow.value = targetPage.coerceIn(0, (info.pageCount - 1).coerceAtLeast(0))
        loadStateFlow.value = ReaderLoadState.Ready
        repository.updateReadProgress(doc.id, currentPageFlow.value)
      }
      .onFailure { err ->
        if (err is SecurityException || err.message?.contains("Password", true) == true) {
          loadStateFlow.value =
            ReaderLoadState.NeedsPassword(
              if (password != null) "Incorrect password. Please try again." else null
            )
        } else {
          loadStateFlow.value =
            ReaderLoadState.Error(err.localizedMessage ?: "Unable to render PDF document.")
        }
      }
  }

  fun getBestCachedBitmap(pageIndex: Int, isThumbnail: Boolean = false): Bitmap? {
    val path = activeRenderPath.ifBlank { documentFlow.value?.filePath.orEmpty() }
    if (path.isBlank()) return null
    return readerEngine.getBestCachedBitmap(path, pageIndex, isThumbnail)
  }

  suspend fun renderPageBitmap(pageIndex: Int, widthPx: Int, isThumbnail: Boolean = false): Bitmap? {
    val path = activeRenderPath.ifBlank { documentFlow.value?.filePath.orEmpty() }
    if (path.isBlank()) return null
    val prefs = uiState.value.preferences
    val targetQuality = if (isThumbnail) prefs.thumbnailQuality else prefs.renderQuality
    return readerEngine.renderPage(
      filePath = path,
      pageIndex = pageIndex,
      widthPx = widthPx,
      quality = targetQuality,
      isThumbnail = isThumbnail,
    )
  }

  fun preloadAdjacentPages(centerPage: Int, widthPx: Int) {
    val path = activeRenderPath.ifBlank { documentFlow.value?.filePath.orEmpty() }
    if (path.isBlank() || pageCountFlow.value <= 0) return
    val quality = uiState.value.preferences.renderQuality
    viewModelScope.launch {
      listOf(centerPage + 1, centerPage - 1).forEach { target ->
        if (target in 0 until pageCountFlow.value) {
          readerEngine.renderPage(path, target, widthPx, quality, isThumbnail = false)
        }
      }
    }
  }

  fun onPageChanged(pageIndex: Int) {
    val clamped = pageIndex.coerceIn(0, (pageCountFlow.value - 1).coerceAtLeast(0))
    if (currentPageFlow.value != clamped) {
      currentPageFlow.value = clamped
      documentFlow.value?.let { doc ->
        viewModelScope.launch { repository.updateReadProgress(doc.id, clamped) }
      }
    }
  }

  fun toggleReadingDirection() {
    readingDirectionFlow.value =
      if (readingDirectionFlow.value == ReadingDirection.VERTICAL) ReadingDirection.HORIZONTAL
      else ReadingDirection.VERTICAL
  }

  fun togglePageLayout() {
    pageLayoutFlow.value =
      if (pageLayoutFlow.value == PageLayoutMode.CONTINUOUS) PageLayoutMode.SINGLE_PAGE
      else PageLayoutMode.CONTINUOUS
  }

  fun toggleDarkReadingMode() {
    darkReadingFlow.value = !darkReadingFlow.value
  }

  fun toggleFullScreen() {
    fullScreenFlow.value = !fullScreenFlow.value
  }

  fun setZoom(newZoom: Float, label: String = "Custom") {
    val clamped = newZoom.coerceIn(0.75f, 3.5f)
    zoomFlow.value = clamped
    fitLabelFlow.value = label
    if (uiState.value.preferences.rememberZoomLevel) {
      viewModelScope.launch { preferencesRepository.saveSavedZoom(clamped) }
    }
  }

  fun fitWidth() = setZoom(1.0f, "Fit Width")

  fun fitPage() = setZoom(0.88f, "Fit Page")

  fun setBrightness(value: Float) {
    brightnessFlow.value = value
  }

  fun toggleBookmarkCurrentPage() {
    val doc = documentFlow.value ?: return
    viewModelScope.launch {
      repository.toggleBookmark(doc.id, currentPageFlow.value, bookmarksFlow.value)
      val has = bookmarksFlow.value.any { it.pageIndex == currentPageFlow.value }
      statusMessageFlow.value =
        if (has) "Bookmark removed" else "Bookmarked page ${currentPageFlow.value + 1}"
    }
  }

  fun searchInPdf(query: String) {
    searchQueryFlow.value = query
    val doc = documentFlow.value ?: return
    if (query.isBlank()) {
      searchResultsFlow.value = emptyList()
      return
    }
    viewModelScope.launch {
      isSearchingFlow.value = true
      searchResultsFlow.value = readerEngine.searchInDocument(File(doc.filePath), query, activePassword)
      isSearchingFlow.value = false
    }
  }

  fun loadCurrentPageText() {
    val doc = documentFlow.value ?: return
    viewModelScope.launch {
      extractedPageTextFlow.value =
        readerEngine.extractPageText(File(doc.filePath), currentPageFlow.value, activePassword)
    }
  }

  fun rotateCurrentOrAllPages(allPages: Boolean) {
    val doc = documentFlow.value ?: return
    viewModelScope.launch {
      isSavingFlow.value = true
      val targets = if (allPages) null else setOf(currentPageFlow.value)
      val res =
        pageToolsEngine.rotatePages(
          doc = doc,
          degreesDelta = 90,
          targetZeroBasedPages = targets,
          outputTitle = "${doc.title}_rotated",
        )
      isSavingFlow.value = false
      res
        .onSuccess { rotated ->
          documentFlow.value = rotated
          readerEngine.clearMemoryCache()
          openWithPassword(rotated, null, currentPageFlow.value)
          statusMessageFlow.value = "Saved rotated copy \"${rotated.title}\""
        }
        .onFailure { statusMessageFlow.value = it.localizedMessage ?: "Rotate failed" }
    }
  }

  fun setEditMode(enabled: Boolean) {
    isEditModeFlow.value = enabled
    if (!enabled) {
      activeToolFlow.value = AnnotationToolMode.NONE
      selectedElementIdFlow.value = null
    } else if (activeToolFlow.value == AnnotationToolMode.NONE) {
      activeToolFlow.value = AnnotationToolMode.HIGHLIGHT
    }
  }

  fun selectTool(tool: AnnotationToolMode) {
    activeToolFlow.value = tool
    isEditModeFlow.value = tool != AnnotationToolMode.NONE
    if (tool != AnnotationToolMode.NONE) {
      selectedElementIdFlow.value = null
    }
  }

  fun setActiveColor(argb: Int) {
    activeColorFlow.value = argb
  }

  fun setStrokeWidth(ratio: Float) {
    strokeWidthFlow.value = ratio
  }

  fun selectElement(id: String?) {
    selectedElementIdFlow.value = id
  }

  fun addEditorElement(element: PdfEditorElement) {
    pushUndoSnapshot()
    editorElementsFlow.value = editorElementsFlow.value + element
    selectedElementIdFlow.value = element.id
  }

  fun updateEditorElement(updated: PdfEditorElement) {
    editorElementsFlow.value =
      editorElementsFlow.value.map { if (it.id == updated.id) updated else it }
  }

  fun removeEditorElement(id: String) {
    if (editorElementsFlow.value.none { it.id == id }) return
    pushUndoSnapshot()
    editorElementsFlow.value = editorElementsFlow.value.filterNot { it.id == id }
    if (selectedElementIdFlow.value == id) selectedElementIdFlow.value = null
  }

  fun addTextElement(
    pageIndex: Int,
    x: Float,
    y: Float,
    text: String,
    fontSize: Float,
    bold: Boolean,
    italic: Boolean,
    underline: Boolean,
    alignment: TextAlignOption,
    isBoxed: Boolean,
  ) {
    addEditorElement(
      PdfEditorElement.TextOverlay(
        pageIndex = pageIndex,
        x = x,
        y = y,
        text = text,
        fontSizePt = fontSize,
        colorArgb = activeColorFlow.value,
        isBold = bold,
        isItalic = italic,
        isUnderline = underline,
        alignment = alignment,
        isBoxed = isBoxed,
      )
    )
  }

  fun addStickyNote(pageIndex: Int, x: Float, y: Float, title: String, comment: String) {
    addEditorElement(
      PdfEditorElement.StickyNoteOverlay(
        pageIndex = pageIndex,
        x = x,
        y = y,
        title = title,
        comment = comment,
        colorArgb = 0xFFFBC02D.toInt(),
      )
    )
  }

  fun addStamp(pageIndex: Int, x: Float, y: Float, label: String) {
    addEditorElement(
      PdfEditorElement.StampOverlay(
        pageIndex = pageIndex,
        x = x,
        y = y,
        label = label,
        colorArgb = activeColorFlow.value,
      )
    )
  }

  fun addImageFromUri(pageIndex: Int, uri: Uri, isSignature: Boolean = false) {
    viewModelScope.launch(Dispatchers.IO) {
      val destFile = File(storage.tempRoot, "placed_${UUID.randomUUID()}.png")
      val copied =
        runCatching {
          val bmp =
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
              ?: return@runCatching false
          FileOutputStream(destFile).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 95, fos) }
          val aspect = bmp.height.toFloat() / bmp.width.coerceAtLeast(1)
          bmp.recycle()
          val wRatio = if (isSignature) 0.34f else 0.42f
          val hRatio = (wRatio * aspect * 0.72f).coerceIn(0.08f, 0.5f)
          withContext(Dispatchers.Main) {
            addEditorElement(
              PdfEditorElement.BitmapOverlay(
                pageIndex = pageIndex,
                x = 0.25f,
                y = 0.35f,
                widthRatio = wRatio,
                heightRatio = hRatio,
                imagePath = destFile.absolutePath,
                isSignature = isSignature,
              )
            )
          }
          true
        }.getOrDefault(false)
      if (!copied) {
        statusMessageFlow.value = "Failed to load selected image"
      }
    }
  }

  fun placeSavedSignature(pageIndex: Int, signature: SignatureAsset) {
    val file = File(signature.filePath)
    if (!file.exists()) return
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, opts)
    val aspect = opts.outHeight.toFloat() / opts.outWidth.coerceAtLeast(1)
    val wRatio = 0.34f
    val hRatio = (wRatio * aspect * 0.7f).coerceIn(0.08f, 0.32f)
    addEditorElement(
      PdfEditorElement.BitmapOverlay(
        pageIndex = pageIndex,
        x = 0.32f,
        y = 0.65f,
        widthRatio = wRatio,
        heightRatio = hRatio,
        imagePath = file.absolutePath,
        isSignature = true,
      )
    )
  }

  fun saveNewDrawnSignature(name: String, bitmap: Bitmap, type: SignatureType) {
    viewModelScope.launch(Dispatchers.IO) {
      val file = File(storage.signaturesRoot, "sig_${UUID.randomUUID()}.png")
      FileOutputStream(file).use { fos -> bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos) }
      repository.saveSignature(name.ifBlank { "Signature" }, file, type)
      withContext(Dispatchers.Main) { statusMessageFlow.value = "Saved signature \"$name\"" }
    }
  }

  fun saveTypedSignature(name: String, signatureText: String, colorArgb: Int, italic: Boolean) {
    viewModelScope.launch(Dispatchers.IO) {
      val bmp = Bitmap.createBitmap(640, 200, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bmp)
      val paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = colorArgb
          textSize = 74f
          typeface = Typeface.create(Typeface.SERIF, if (italic) Typeface.BOLD_ITALIC else Typeface.BOLD)
          textAlign = Paint.Align.CENTER
        }
      val yPos = (bmp.height / 2f) - ((paint.descent() + paint.ascent()) / 2f)
      canvas.drawText(signatureText, bmp.width / 2f, yPos, paint)
      val file = File(storage.signaturesRoot, "sig_${UUID.randomUUID()}.png")
      FileOutputStream(file).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 95, fos) }
      bmp.recycle()
      repository.saveSignature(name.ifBlank { signatureText }, file, SignatureType.TYPED)
      withContext(Dispatchers.Main) { statusMessageFlow.value = "Saved typed signature" }
    }
  }

  fun undo() {
    if (undoStack.isEmpty()) return
    redoStack.addLast(editorElementsFlow.value)
    editorElementsFlow.value = undoStack.removeLast()
    undoRedoCountsFlow.value = undoStack.size to redoStack.size
  }

  fun redo() {
    if (redoStack.isEmpty()) return
    undoStack.addLast(editorElementsFlow.value)
    editorElementsFlow.value = redoStack.removeLast()
    undoRedoCountsFlow.value = undoStack.size to redoStack.size
  }

  private fun pushUndoSnapshot() {
    undoStack.addLast(editorElementsFlow.value)
    if (undoStack.size > 30) undoStack.removeFirst()
    redoStack.clear()
    undoRedoCountsFlow.value = undoStack.size to redoStack.size
  }

  fun saveEdits(outputName: String, overwriteOriginal: Boolean) {
    val doc = documentFlow.value ?: return
    val elements = editorElementsFlow.value
    if (elements.isEmpty()) {
      statusMessageFlow.value = "No annotations to save"
      return
    }
    viewModelScope.launch {
      isSavingFlow.value = true
      val res =
        annotationEngine.saveAnnotatedCopy(
          sourceDoc = doc,
          elements = elements,
          outputName = outputName,
          overwriteOriginal = overwriteOriginal,
          password = activePassword,
        )
      isSavingFlow.value = false
      res
        .onSuccess { savedDoc ->
          editorElementsFlow.value = emptyList()
          undoStack.clear()
          redoStack.clear()
          undoRedoCountsFlow.value = 0 to 0
          isEditModeFlow.value = false
          activeToolFlow.value = AnnotationToolMode.NONE
          documentFlow.value = savedDoc
          readerEngine.clearMemoryCache()
          openWithPassword(savedDoc, null, currentPageFlow.value)
          statusMessageFlow.value = "Saved \"${savedDoc.title}\""
        }
        .onFailure { statusMessageFlow.value = it.localizedMessage ?: "Failed to save edits" }
    }
  }

  fun exportToUri(uri: Uri) {
    val doc = documentFlow.value ?: return
    viewModelScope.launch {
      storage
        .exportDocumentToUri(doc, uri)
        .onSuccess { statusMessageFlow.value = "Exported PDF successfully" }
        .onFailure { statusMessageFlow.value = it.localizedMessage ?: "Export failed" }
    }
  }

  fun shareIntent() = documentFlow.value?.let { storage.shareDocumentIntent(it) }

  fun printDocument(activityContext: Context) {
    val doc = documentFlow.value ?: return
    val file = File(activeRenderPath.ifBlank { doc.filePath })
    if (file.exists()) {
      readerEngine.printPdfFile(activityContext, file, doc.title)
    }
  }

  fun clearMessage() {
    statusMessageFlow.value = null
  }

  override fun onCleared() {
    super.onCleared()
    viewModelScope.launch { readerEngine.closeDocument() }
  }
}
