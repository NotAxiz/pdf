package com.example.ui.screens.home

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DocumentRepository
import com.example.data.local.PreferencesRepository
import com.example.data.pdf.PdfWorkspaceStorage
import com.example.domain.model.AppPreferences
import com.example.domain.model.FileViewMode
import com.example.domain.model.PdfDocumentItem
import com.example.domain.model.PdfPageSize
import com.example.domain.model.PdfToolId
import com.example.domain.model.StorageUsageInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
  val searchQuery: String = "",
  val isGridView: Boolean = false,
  val pinnedDocuments: List<PdfDocumentItem> = emptyList(),
  val starredDocuments: List<PdfDocumentItem> = emptyList(),
  val recentDocuments: List<PdfDocumentItem> = emptyList(),
  val allDocuments: List<PdfDocumentItem> = emptyList(),
  val recentTools: List<PdfToolId> = emptyList(),
  val storageUsage: StorageUsageInfo = StorageUsageInfo(0L, 0L, 0L, 1L, 0),
  val preferences: AppPreferences = AppPreferences(),
  val isBusy: Boolean = false,
  val statusMessage: String? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
  private val repository: DocumentRepository,
  private val preferencesRepository: PreferencesRepository,
  private val storage: PdfWorkspaceStorage,
) : ViewModel() {

  private val searchQuery = MutableStateFlow("")
  private val isGridView = MutableStateFlow(false)
  private val isBusy = MutableStateFlow(false)
  private val statusMessage = MutableStateFlow<String?>(null)
  private val storageRefresh = MutableStateFlow(0)

  init {
    viewModelScope.launch {
      isGridView.value = preferencesRepository.preferences.first().defaultFileView == FileViewMode.GRID
    }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  private val recentDocsFlow =
    preferencesRepository.preferences.flatMapLatest { prefs ->
      repository.observeRecentDocuments(prefs.recentFilesLimit)
    }

  val uiState: StateFlow<HomeUiState> =
    combine(
        searchQuery,
        isGridView,
        repository.observePinnedDocuments(),
        repository.observeStarredDocuments(),
        recentDocsFlow,
        repository.observeAllDocuments(),
        repository.observeRecentTools(),
        preferencesRepository.preferences,
        isBusy,
        statusMessage,
        storageRefresh,
      ) { values ->
        val query = values[0] as String
        val grid = values[1] as Boolean
        @Suppress("UNCHECKED_CAST") val pinned = values[2] as List<PdfDocumentItem>
        @Suppress("UNCHECKED_CAST") val starred = values[3] as List<PdfDocumentItem>
        @Suppress("UNCHECKED_CAST") val recent = values[4] as List<PdfDocumentItem>
        @Suppress("UNCHECKED_CAST") val all = values[5] as List<PdfDocumentItem>
        @Suppress("UNCHECKED_CAST") val tools = values[6] as List<PdfToolId>
        val prefs = values[7] as AppPreferences
        val busy = values[8] as Boolean
        val msg = values[9] as String?

        val filtered =
          if (query.isBlank()) all
          else all.filter {
            it.title.contains(query, ignoreCase = true) ||
              it.folderName.contains(query, ignoreCase = true)
          }

        val usage = repository.getStorageUsage(all.size)
        HomeUiState(
          searchQuery = query,
          isGridView = grid,
          pinnedDocuments = pinned,
          starredDocuments = starred,
          recentDocuments = recent,
          allDocuments = filtered,
          recentTools = tools,
          storageUsage = usage,
          preferences = prefs,
          isBusy = busy,
          statusMessage = msg,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(),
      )

  fun onSearchChange(q: String) {
    searchQuery.value = q
  }

  fun toggleViewMode() {
    isGridView.value = !isGridView.value
  }

  fun clearMessage() {
    statusMessage.value = null
  }

  fun importPdf(uri: Uri, onImported: (Long) -> Unit = {}) {
    viewModelScope.launch {
      isBusy.value = true
      val res = repository.importPdf(uri, uiState.value.preferences.defaultSaveFolderName)
      isBusy.value = false
      res
        .onSuccess { doc ->
          storageRefresh.value++
          statusMessage.value = "Imported \"${doc.title}\""
          onImported(doc.id)
        }
        .onFailure { err ->
          statusMessage.value = err.localizedMessage ?: "Failed to import PDF"
        }
    }
  }

  fun createBlankPdf(
    title: String,
    pages: Int,
    size: PdfPageSize,
    landscape: Boolean,
    onCreated: (Long) -> Unit,
  ) {
    viewModelScope.launch {
      isBusy.value = true
      val res =
        repository.createBlankPdf(
          title = title,
          pageCount = pages,
          pageSize = size,
          landscape = landscape,
          folderName = uiState.value.preferences.defaultSaveFolderName,
        )
      isBusy.value = false
      res
        .onSuccess { doc ->
          storageRefresh.value++
          onCreated(doc.id)
        }
        .onFailure { err ->
          statusMessage.value = err.localizedMessage ?: "Could not create PDF"
        }
    }
  }

  fun togglePin(doc: PdfDocumentItem) {
    viewModelScope.launch { repository.togglePin(doc) }
  }

  fun toggleStar(doc: PdfDocumentItem) {
    viewModelScope.launch { repository.toggleStar(doc) }
  }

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
          storageRefresh.value++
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
      storageRefresh.value++
      statusMessage.value = "Deleted \"${doc.title}\""
    }
  }

  fun recordToolUse(toolId: PdfToolId) {
    viewModelScope.launch { repository.recordToolUse(toolId) }
  }

  fun shareIntent(doc: PdfDocumentItem) = storage.shareDocumentIntent(doc)
}
