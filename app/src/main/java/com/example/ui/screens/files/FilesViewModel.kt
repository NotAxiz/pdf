package com.example.ui.screens.files

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.DocumentRepository
import com.example.data.local.PreferencesRepository
import com.example.data.pdf.CachedDevicePdf
import com.example.data.pdf.DevicePdfCacheRepository
import com.example.data.pdf.DevicePdfIndex
import com.example.data.pdf.PdfConversionAndCompressionEngine
import com.example.data.pdf.PdfPageToolsEngine
import com.example.data.pdf.PdfWorkspaceStorage
import com.example.data.work.PdfBatchWorker
import com.example.domain.model.AppPreferences
import com.example.domain.model.FileViewMode
import com.example.domain.model.PdfDocumentItem
import com.example.domain.model.SavedFolderItem
import com.example.domain.model.SortBy
import com.example.domain.model.StorageUsageInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class FilesSourceTab {
  WORKSPACE,
  DEVICE_PDFS,
}

data class DevicePdfEntry(
  val uri: Uri,
  val title: String,
  val displayName: String,
  val folderName: String,
  val sizeBytes: Long,
  val modifiedAtMs: Long,
  val relativePath: String,
)

data class ExternalSafEntry(
  val uri: Uri,
  val name: String,
  val mimeType: String,
  val sizeBytes: Long,
)

data class FilesUiState(
  val sourceTab: FilesSourceTab = FilesSourceTab.WORKSPACE,
  val documents: List<PdfDocumentItem> = emptyList(),
  val folders: List<String> = listOf("All", "Workspace", "Work", "Study", "Scans", "Exports"),
  val selectedFolder: String = "All",
  val devicePdfs: List<DevicePdfEntry> = emptyList(),
  val devicePdfCount: Int = 0,
  val deviceFolders: List<String> = listOf("All"),
  val selectedDeviceFolder: String = "All",
  val hasAllFilesAccess: Boolean = false,
  val hasCompletedFullDeviceScan: Boolean = false,
  val lastDeviceScanMs: Long = 0L,
  val isLoadingDevicePdfs: Boolean = false,
  val savedSafFolders: List<SavedFolderItem> = emptyList(),
  val activeSafFolder: SavedFolderItem? = null,
  val safEntries: List<ExternalSafEntry> = emptyList(),
  val searchQuery: String = "",
  val sortBy: SortBy = SortBy.DATE,
  val sortAscending: Boolean = false,
  val isGridView: Boolean = false,
  val selectedIds: Set<Long> = emptySet(),
  val storageUsage: StorageUsageInfo = StorageUsageInfo(0L, 0L, 0L, 1L, 0),
  val preferences: AppPreferences = AppPreferences(),
  val isBusy: Boolean = false,
  val statusMessage: String? = null,
)

@HiltViewModel
class FilesViewModel @Inject constructor(
  @ApplicationContext private val context: Context,
  private val repository: DocumentRepository,
  private val preferencesRepository: PreferencesRepository,
  private val storage: PdfWorkspaceStorage,
  private val devicePdfCache: DevicePdfCacheRepository,
  private val pageToolsEngine: PdfPageToolsEngine,
  private val conversionEngine: PdfConversionAndCompressionEngine,
  private val workManager: WorkManager,
) : ViewModel() {

  private val sourceTab = MutableStateFlow(FilesSourceTab.WORKSPACE)
  private val selectedFolder = MutableStateFlow("All")
  private val selectedDeviceFolder = MutableStateFlow("All")
  private val cachedIndex = MutableStateFlow(DevicePdfIndex())
  private val allDevicePdfs = MutableStateFlow<List<DevicePdfEntry>>(emptyList())
  private val hasAllFilesAccess = MutableStateFlow(devicePdfCache.hasAllFilesAccess())
  private val isLoadingDevicePdfs = MutableStateFlow(false)
  private val activeSafFolder = MutableStateFlow<SavedFolderItem?>(null)
  private val safEntries = MutableStateFlow<List<ExternalSafEntry>>(emptyList())
  private val searchQuery = MutableStateFlow("")
  private val sortBy = MutableStateFlow(SortBy.DATE)
  private val sortAscending = MutableStateFlow(false)
  private val isGridView = MutableStateFlow(false)
  private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())
  private val isBusy = MutableStateFlow(false)
  private val statusMessage = MutableStateFlow<String?>(null)
  private val refreshSignal = MutableStateFlow(0)

  private var observerDebounceJob: Job? = null
  private var mediaObserver: ContentObserver? = null

  private data class DevicePdfBundle(
    val tab: FilesSourceTab,
    val selectedFolder: String,
    val allEntries: List<DevicePdfEntry>,
    val isLoading: Boolean,
    val allAccess: Boolean,
    val fullScanDone: Boolean,
    val lastScanMs: Long,
  )

  private val devicePdfBundle =
    combine(
      sourceTab,
      selectedDeviceFolder,
      allDevicePdfs,
      isLoadingDevicePdfs,
      hasAllFilesAccess,
      cachedIndex,
    ) { values ->
      @Suppress("UNCHECKED_CAST") val entries = values[2] as List<DevicePdfEntry>
      val idx = values[5] as DevicePdfIndex
      DevicePdfBundle(
        tab = values[0] as FilesSourceTab,
        selectedFolder = values[1] as String,
        allEntries = entries,
        isLoading = values[3] as Boolean,
        allAccess = values[4] as Boolean,
        fullScanDone = idx.hasCompletedFullScan,
        lastScanMs = idx.lastScanTimeMs,
      )
    }

  init {
    viewModelScope.launch {
      val prefs = preferencesRepository.preferences.first()
      sortBy.value = prefs.defaultSortBy
      sortAscending.value = prefs.defaultSortAscending
      isGridView.value = prefs.defaultFileView == FileViewMode.GRID

      // Load persistent cache immediately with zero full-device scanning
      val cached = devicePdfCache.loadCached()
      cachedIndex.value = cached
      if (cached.entries.isNotEmpty()) {
        allDevicePdfs.value = mergeWithSaf(cached.entries)
      }
      // Run incremental delta sync (or first full scan if never scanned with full access)
      syncDevicePdfsIncremental()
    }
    registerMediaObserver()
  }

  private fun registerMediaObserver() {
    val observer =
      object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
          observerDebounceJob?.cancel()
          observerDebounceJob =
            viewModelScope.launch {
              delay(1500L)
              syncDevicePdfsIncremental()
            }
        }
      }
    mediaObserver = observer
    runCatching {
      context.contentResolver.registerContentObserver(
        MediaStore.Files.getContentUri("external"),
        true,
        observer,
      )
    }
  }

  override fun onCleared() {
    mediaObserver?.let { obs ->
      runCatching { context.contentResolver.unregisterContentObserver(obs) }
    }
    observerDebounceJob?.cancel()
    super.onCleared()
  }

  val uiState: StateFlow<FilesUiState> =
    combine(
        repository.observeAllDocuments(),
        repository.observeSavedFolders(),
        selectedFolder,
        activeSafFolder,
        safEntries,
        searchQuery,
        sortBy,
        sortAscending,
        isGridView,
        selectedIds,
        preferencesRepository.preferences,
        isBusy,
        statusMessage,
        refreshSignal,
        devicePdfBundle,
      ) { values ->
        @Suppress("UNCHECKED_CAST") val allDocs = values[0] as List<PdfDocumentItem>
        @Suppress("UNCHECKED_CAST") val safFolders = values[1] as List<SavedFolderItem>
        val folder = values[2] as String
        val currentSaf = values[3] as SavedFolderItem?
        @Suppress("UNCHECKED_CAST") val entries = values[4] as List<ExternalSafEntry>
        val query = values[5] as String
        val sort = values[6] as SortBy
        val asc = values[7] as Boolean
        val grid = values[8] as Boolean
        @Suppress("UNCHECKED_CAST") val selected = values[9] as Set<Long>
        val prefs = values[10] as AppPreferences
        val busy = values[11] as Boolean
        val msg = values[12] as String?
        val devBundle = values[14] as DevicePdfBundle

        val dynamicFolders =
          (listOf("All", "Workspace", "Work", "Study", "Scans", "Exports") +
              allDocs.map { it.folderName })
            .distinct()

        val filtered =
          allDocs
            .filter { doc ->
              (prefs.showHiddenFiles || !doc.title.startsWith(".")) &&
                (folder == "All" || doc.folderName.equals(folder, ignoreCase = true)) &&
                (query.isBlank() ||
                  doc.title.contains(query, ignoreCase = true) ||
                  doc.folderName.contains(query, ignoreCase = true))
            }
            .let { list ->
              val sorted =
                when (sort) {
                  SortBy.NAME -> list.sortedBy { it.title.lowercase() }
                  SortBy.DATE -> list.sortedBy { it.modifiedAt }
                  SortBy.SIZE -> list.sortedBy { it.fileSizeBytes }
                  SortBy.TYPE -> list.sortedBy { it.isEncrypted }
                }
              if (asc) sorted else sorted.reversed()
            }

        val devFolderCounts = devBundle.allEntries.groupingBy { it.folderName }.eachCount()
        val devFolders =
          listOf("All") + devFolderCounts.entries.sortedByDescending { it.value }.map { it.key }
        val filteredDevPdfs =
          devBundle.allEntries
            .filter { item ->
              (devBundle.selectedFolder == "All" ||
                item.folderName.equals(devBundle.selectedFolder, ignoreCase = true)) &&
                (query.isBlank() ||
                  item.displayName.contains(query, ignoreCase = true) ||
                  item.folderName.contains(query, ignoreCase = true) ||
                  item.relativePath.contains(query, ignoreCase = true))
            }
            .let { list ->
              val sorted =
                when (sort) {
                  SortBy.NAME -> list.sortedBy { it.displayName.lowercase() }
                  SortBy.DATE -> list.sortedBy { it.modifiedAtMs }
                  SortBy.SIZE -> list.sortedBy { it.sizeBytes }
                  SortBy.TYPE -> list.sortedBy { it.folderName.lowercase() }
                }
              if (asc) sorted else sorted.reversed()
            }

        val usage = repository.getStorageUsage(allDocs.size)
        FilesUiState(
          sourceTab = devBundle.tab,
          documents = filtered,
          folders = dynamicFolders,
          selectedFolder = folder,
          devicePdfs = filteredDevPdfs,
          devicePdfCount = devBundle.allEntries.size,
          deviceFolders = devFolders,
          selectedDeviceFolder =
            if (devBundle.selectedFolder in devFolders) devBundle.selectedFolder else "All",
          hasAllFilesAccess = devBundle.allAccess,
          hasCompletedFullDeviceScan = devBundle.fullScanDone,
          lastDeviceScanMs = devBundle.lastScanMs,
          isLoadingDevicePdfs = devBundle.isLoading,
          savedSafFolders = safFolders,
          activeSafFolder = currentSaf,
          safEntries = entries,
          searchQuery = query,
          sortBy = sort,
          sortAscending = asc,
          isGridView = grid,
          selectedIds = selected,
          storageUsage = usage,
          preferences = prefs,
          isBusy = busy,
          statusMessage = msg,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FilesUiState(),
      )

  fun onSearchChange(q: String) {
    searchQuery.value = q
  }

  fun selectSourceTab(tab: FilesSourceTab) {
    sourceTab.value = tab
    selectedIds.value = emptySet()
    if (tab == FilesSourceTab.DEVICE_PDFS) {
      checkPermissionAndSync()
    }
  }

  fun selectDeviceFolder(folder: String) {
    selectedDeviceFolder.value = folder
  }

  /**
   * Called on ON_RESUME after user visits Android Settings for All Files Access.
   * Only runs a full scan if permission was just granted and no full scan exists yet.
   */
  fun checkPermissionAndSync() {
    val prevAccess = hasAllFilesAccess.value
    val nowAccess = devicePdfCache.hasAllFilesAccess()
    hasAllFilesAccess.value = nowAccess
    if (nowAccess && (!prevAccess || !cachedIndex.value.hasCompletedFullScan)) {
      forceFullDeviceRescan()
    } else {
      syncDevicePdfsIncremental()
    }
  }

  fun syncDevicePdfsIncremental() {
    if (isLoadingDevicePdfs.value) return
    viewModelScope.launch {
      val showHidden = preferencesRepository.preferences.first().showHiddenFiles
      val current = cachedIndex.value
      val showSpinner = current.entries.isEmpty()
      if (showSpinner) isLoadingDevicePdfs.value = true
      val (updated, changed) = devicePdfCache.syncIncremental(current, showHidden)
      cachedIndex.value = updated
      if (changed || allDevicePdfs.value.isEmpty()) {
        allDevicePdfs.value = mergeWithSaf(updated.entries)
      }
      if (showSpinner) isLoadingDevicePdfs.value = false
    }
  }

  fun forceFullDeviceRescan() {
    viewModelScope.launch {
      isLoadingDevicePdfs.value = true
      val showHidden = preferencesRepository.preferences.first().showHiddenFiles
      val index = devicePdfCache.performFullScan(showHidden)
      cachedIndex.value = index
      allDevicePdfs.value = mergeWithSaf(index.entries)
      isLoadingDevicePdfs.value = false
      statusMessage.value = "Found ${allDevicePdfs.value.size} PDFs"
    }
  }

  fun refreshDevicePdfs() = forceFullDeviceRescan()

  private suspend fun mergeWithSaf(cachedEntries: List<CachedDevicePdf>): List<DevicePdfEntry> {
    val base =
      cachedEntries.map { c ->
        DevicePdfEntry(
          uri = Uri.parse(c.uriString),
          title = c.title,
          displayName = c.displayName,
          folderName = c.folderName,
          sizeBytes = c.sizeBytes,
          modifiedAtMs = c.modifiedAtMs,
          relativePath = c.relativePath,
        )
      }
    val safFolders = repository.observeSavedFolders().first()
    if (safFolders.isEmpty()) return base
    val safPdfs = mutableListOf<DevicePdfEntry>()
    safFolders.forEach { folder ->
      val entries = querySafFolder(Uri.parse(folder.uriString))
      entries
        .filter { it.mimeType.contains("pdf", true) || it.name.endsWith(".pdf", true) }
        .forEach { e ->
          safPdfs.add(
            DevicePdfEntry(
              uri = e.uri,
              title = e.name.substringBeforeLast('.'),
              displayName = e.name,
              folderName = folder.displayName,
              sizeBytes = e.sizeBytes,
              modifiedAtMs = 0L,
              relativePath = folder.displayName,
            )
          )
        }
    }
    val seen = base.map { "${it.folderName}/${it.displayName}".lowercase() }.toMutableSet()
    val merged = base.toMutableList()
    safPdfs.forEach { sp ->
      val key = "${sp.folderName}/${sp.displayName}".lowercase()
      if (seen.add(key)) merged.add(sp)
    }
    return merged
  }

  fun selectFolder(folder: String) {
    activeSafFolder.value = null
    safEntries.value = emptyList()
    selectedFolder.value = folder
  }

  fun setSort(newSort: SortBy) {
    if (sortBy.value == newSort) {
      sortAscending.value = !sortAscending.value
    } else {
      sortBy.value = newSort
      sortAscending.value = newSort == SortBy.NAME
    }
  }

  fun toggleGridView() {
    isGridView.value = !isGridView.value
  }

  fun toggleSelection(id: Long) {
    val current = selectedIds.value
    selectedIds.value = if (id in current) current - id else current + id
  }

  fun selectAll() {
    selectedIds.value = uiState.value.documents.map { it.id }.toSet()
  }

  fun clearSelection() {
    selectedIds.value = emptySet()
  }

  fun clearMessage() {
    statusMessage.value = null
  }

  fun addAndBrowseSafFolder(treeUri: Uri) {
    viewModelScope.launch {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          treeUri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      }
      val name =
        treeUri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/')?.ifBlank { "Folder" }
          ?: "Selected Folder"
      repository.addSavedFolder(treeUri, name)
      openSafFolder(SavedFolderItem(treeUri.toString(), name, System.currentTimeMillis()))
      allDevicePdfs.value = mergeWithSaf(cachedIndex.value.entries)
    }
  }

  fun openSafFolder(folder: SavedFolderItem) {
    activeSafFolder.value = folder
    viewModelScope.launch {
      isBusy.value = true
      val entries = querySafFolder(Uri.parse(folder.uriString))
      safEntries.value = entries
      isBusy.value = false
    }
  }

  fun removeSafFolder(folder: SavedFolderItem) {
    viewModelScope.launch {
      repository.removeSavedFolder(folder.uriString)
      if (activeSafFolder.value?.uriString == folder.uriString) {
        activeSafFolder.value = null
        safEntries.value = emptyList()
      }
    }
  }

  fun importFileUri(uri: Uri, onOpenDoc: (Long) -> Unit) {
    viewModelScope.launch {
      isBusy.value = true
      val mime = context.contentResolver.getType(uri).orEmpty()
      val name = storage.resolveDisplayName(uri) ?: "Imported_${System.currentTimeMillis()}"
      val targetFolder =
        uiState.value.selectedFolder.takeIf { it != "All" }
          ?: uiState.value.preferences.defaultSaveFolderName

      val result =
        when {
          mime.contains("pdf") || name.endsWith(".pdf", ignoreCase = true) -> {
            repository.importPdf(uri, targetFolder)
          }
          mime.startsWith("image/") ||
            name.endsWith(".jpg", true) ||
            name.endsWith(".jpeg", true) ||
            name.endsWith(".png", true) ||
            name.endsWith(".webp", true) -> {
            conversionEngine.imagesToPdf(
              imageUris = listOf(uri),
              pageSize = com.example.domain.model.PdfPageSize.A4,
              orientation = com.example.domain.model.PageOrientation.AUTO,
              marginPt = 24f,
              jpegQuality = 88,
              itemsPerPage = 1,
              scaleMode = com.example.domain.model.ImageScaleMode.FIT,
              outputTitle = name.substringBeforeLast('.'),
              folderName = targetFolder,
            )
          }
          mime.contains("html") || name.endsWith(".html", true) || name.endsWith(".htm", true) -> {
            val html =
              withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                  .orEmpty()
              }
            conversionEngine.htmlToPdf(html, name.substringBeforeLast('.'), targetFolder)
          }
          name.endsWith(".docx", true) -> {
            conversionEngine.extractDocxTextAndConvertToPdf(
              uri,
              name.substringBeforeLast('.'),
              targetFolder,
            )
          }
          else -> {
            val text =
              withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                  .orEmpty()
              }
            conversionEngine.textToPdf(
              text = text,
              outputTitle = name.substringBeforeLast('.'),
              folderName = targetFolder,
            )
          }
        }

      isBusy.value = false
      result
        .onSuccess { doc ->
          refreshSignal.value++
          onOpenDoc(doc.id)
        }
        .onFailure { err ->
          statusMessage.value = err.localizedMessage ?: "Unsupported or unreadable file"
        }
    }
  }

  fun togglePin(doc: PdfDocumentItem) = viewModelScope.launch { repository.togglePin(doc) }

  fun toggleStar(doc: PdfDocumentItem) = viewModelScope.launch { repository.toggleStar(doc) }

  fun renameDocument(doc: PdfDocumentItem, newTitle: String) {
    viewModelScope.launch {
      repository
        .renameDocument(doc, newTitle)
        .onSuccess { statusMessage.value = "Renamed to \"$newTitle\"" }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Rename failed" }
    }
  }

  fun copyDocument(doc: PdfDocumentItem, folder: String) {
    viewModelScope.launch {
      repository
        .copyDocument(doc, folder)
        .onSuccess {
          refreshSignal.value++
          statusMessage.value = "Copied to $folder"
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Copy failed" }
    }
  }

  fun moveDocument(doc: PdfDocumentItem, folder: String) {
    viewModelScope.launch {
      repository
        .moveDocument(doc, folder)
        .onSuccess { statusMessage.value = "Moved to $folder" }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Move failed" }
    }
  }

  fun deleteDocument(doc: PdfDocumentItem) {
    viewModelScope.launch {
      repository.deleteDocument(doc)
      refreshSignal.value++
      statusMessage.value = "Deleted \"${doc.title}\""
    }
  }

  fun deleteSelected() {
    val ids = selectedIds.value
    val toDelete = uiState.value.documents.filter { it.id in ids }
    viewModelScope.launch {
      toDelete.forEach { repository.deleteDocument(it) }
      selectedIds.value = emptySet()
      refreshSignal.value++
      statusMessage.value = "Deleted ${toDelete.size} documents"
    }
  }

  fun mergeSelected(onMerged: (Long) -> Unit) {
    val ids = selectedIds.value
    val docs = uiState.value.documents.filter { it.id in ids }
    if (docs.size < 2) {
      statusMessage.value = "Select at least 2 PDFs to merge"
      return
    }
    viewModelScope.launch {
      isBusy.value = true
      val res = pageToolsEngine.mergePdfs(docs, "Merged_${System.currentTimeMillis()}")
      isBusy.value = false
      res
        .onSuccess { merged ->
          selectedIds.value = emptySet()
          refreshSignal.value++
          statusMessage.value = "Merged into \"${merged.title}\""
          onMerged(merged.id)
        }
        .onFailure { statusMessage.value = it.localizedMessage ?: "Merge failed" }
    }
  }

  fun enqueueBatchWork(mode: String) {
    val ids = selectedIds.value.toLongArray()
    if (ids.isEmpty()) return
    val prefs = uiState.value.preferences
    val constraints =
      Constraints.Builder()
        .setRequiresBatteryNotLow(prefs.batterySafeBackgroundWork)
        .build()
    val request =
      OneTimeWorkRequestBuilder<PdfBatchWorker>()
        .setConstraints(constraints)
        .setInputData(
          workDataOf(
            PdfBatchWorker.KEY_MODE to mode,
            PdfBatchWorker.KEY_DOC_IDS to ids,
            PdfBatchWorker.KEY_PRESET to prefs.defaultCompressionPreset.name,
          )
        )
        .build()
    workManager.enqueue(request)
    selectedIds.value = emptySet()
    statusMessage.value = "Queued background $mode job for ${ids.size} PDFs"
  }

  fun shareIntent(doc: PdfDocumentItem) = storage.shareDocumentIntent(doc)

  fun shareSelectedIntent(): Intent? {
    val docs = uiState.value.documents.filter { it.id in selectedIds.value }
    if (docs.isEmpty()) return null
    return if (docs.size == 1) storage.shareDocumentIntent(docs.first())
    else storage.shareMultipleDocumentsIntent(docs)
  }

  private suspend fun querySafFolder(treeUri: Uri): List<ExternalSafEntry> =
    withContext(Dispatchers.IO) {
      val showHidden = preferencesRepository.preferences.first().showHiddenFiles
      runCatching {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        val projection =
          arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
          )
        val results = mutableListOf<ExternalSafEntry>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
          val idIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
          val nameIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
          val mimeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
          val sizeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
          while (c.moveToNext()) {
            val childId = c.getString(idIdx)
            val name = c.getString(nameIdx) ?: "File"
            val mime = c.getString(mimeIdx) ?: ""
            val size = if (sizeIdx >= 0) c.getLong(sizeIdx) else 0L
            if (
              mime != DocumentsContract.Document.MIME_TYPE_DIR &&
                (showHidden || !name.startsWith(".")) &&
                isSupportedImport(name, mime)
            ) {
              val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
              results.add(ExternalSafEntry(childUri, name, mime, size))
            }
          }
        }
        results.sortedBy { it.name.lowercase() }
      }.getOrDefault(emptyList())
    }

  private fun isSupportedImport(name: String, mime: String): Boolean {
    val lower = name.lowercase()
    return mime.contains("pdf") ||
      mime.startsWith("image/") ||
      mime.startsWith("text/") ||
      lower.endsWith(".pdf") ||
      lower.endsWith(".jpg") ||
      lower.endsWith(".jpeg") ||
      lower.endsWith(".png") ||
      lower.endsWith(".webp") ||
      lower.endsWith(".txt") ||
      lower.endsWith(".md") ||
      lower.endsWith(".html") ||
      lower.endsWith(".docx")
  }
}
