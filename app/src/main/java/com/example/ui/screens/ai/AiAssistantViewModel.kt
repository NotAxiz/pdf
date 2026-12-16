package com.example.ui.screens.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DocumentRepository
import com.example.data.ai.AiRepository
import com.example.data.local.PreferencesRepository
import com.example.data.notifications.FolioNotificationCategory
import com.example.data.notifications.FolioNotificationManager
import com.example.data.pdf.PdfReaderEngine
import com.example.domain.model.AiActionType
import com.example.domain.model.AiExplanationStyle
import com.example.domain.model.AiMessage
import com.example.domain.model.AiResponseLength
import com.example.domain.model.AiSummaryDetail
import com.example.domain.model.AiUiState
import com.example.domain.model.AppPreferences
import com.example.domain.model.PdfDocumentItem
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingAiAction(
  val action: AiActionType,
  val prompt: String,
)

data class AiAssistantUiState(
  val documents: List<PdfDocumentItem> = emptyList(),
  val selectedDocument: PdfDocumentItem? = null,
  val startPage: Int = 1,
  val endPage: Int = 1,
  val selectedTextContext: String = "",
  val messages: List<AiMessage> = emptyList(),
  val uiState: AiUiState = AiUiState.Idle,
  val aiEnabled: Boolean = true,
  val aiLanguage: String = "English",
  val responseLength: AiResponseLength = AiResponseLength.BALANCED,
  val summaryDetail: AiSummaryDetail = AiSummaryDetail.SECTION_OVERVIEW,
  val explanationStyle: AiExplanationStyle = AiExplanationStyle.PLAIN_LANGUAGE,
  val includeDocumentContext: Boolean = true,
  val includePageReferences: Boolean = true,
  val autoDetectLanguage: Boolean = false,
  val requireUploadConsent: Boolean = true,
  val consentGrantedForSession: Boolean = false,
  val pendingAction: PendingAiAction? = null,
  val isLiveGeminiEnabled: Boolean = false,
)

@HiltViewModel
class AiAssistantViewModel @Inject constructor(
  documentRepository: DocumentRepository,
  private val preferencesRepository: PreferencesRepository,
  private val notificationManager: FolioNotificationManager,
  private val pdfReaderEngine: PdfReaderEngine,
  private val aiRepository: AiRepository,
) : ViewModel() {

  private val selectedDocId = MutableStateFlow<Long?>(null)
  private val pageRangeState = MutableStateFlow(1 to 1)
  private val selectedTextState = MutableStateFlow("")
  private val messagesState = MutableStateFlow<List<AiMessage>>(emptyList())
  private val aiRunState = MutableStateFlow<AiUiState>(AiUiState.Idle)
  private val consentGrantedState = MutableStateFlow(false)
  private val pendingActionState = MutableStateFlow<PendingAiAction?>(null)
  private var initializedFromArgs = false

  init {
    viewModelScope.launch {
      preferencesRepository.preferences
        .map { it.aiHistoryClearedAt }
        .distinctUntilChanged()
        .drop(1)
        .collect {
          messagesState.value = emptyList()
          aiRunState.value = AiUiState.Idle
        }
    }
  }

  val uiState: StateFlow<AiAssistantUiState> =
    combine(
        documentRepository.observeAllDocuments(),
        preferencesRepository.preferences,
        selectedDocId,
        pageRangeState,
        selectedTextState,
        messagesState,
        aiRunState,
        consentGrantedState,
        pendingActionState,
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        val docs = values[0] as List<PdfDocumentItem>
        val prefs = values[1] as AppPreferences
        val targetId = values[2] as Long?
        @Suppress("UNCHECKED_CAST")
        val range = values[3] as Pair<Int, Int>
        val textCtx = values[4] as String
        @Suppress("UNCHECKED_CAST")
        val msgs = values[5] as List<AiMessage>
        val runState = values[6] as AiUiState
        val consented = values[7] as Boolean
        val pending = values[8] as PendingAiAction?

        val activeDoc =
          docs.firstOrNull { it.id == targetId } ?: docs.firstOrNull()
        val maxPage = (activeDoc?.pageCount ?: 1).coerceAtLeast(1)
        val clampedStart = range.first.coerceIn(1, maxPage)
        val clampedEnd = range.second.coerceIn(clampedStart, maxPage)

        AiAssistantUiState(
          documents = docs,
          selectedDocument = activeDoc,
          startPage = clampedStart,
          endPage = clampedEnd,
          selectedTextContext = textCtx,
          messages = msgs,
          uiState = runState,
          aiEnabled = prefs.aiEnabled,
          aiLanguage = prefs.aiLanguage,
          responseLength = prefs.aiResponseLength,
          summaryDetail = prefs.aiSummaryDetail,
          explanationStyle = prefs.aiExplanationStyle,
          includeDocumentContext = prefs.aiIncludeDocumentContext,
          includePageReferences = prefs.aiIncludePageReferences,
          autoDetectLanguage = prefs.aiAutoDetectLanguage,
          requireUploadConsent = prefs.requireUploadConsent,
          consentGrantedForSession = consented,
          pendingAction = pending,
          isLiveGeminiEnabled = aiRepository.isLiveGeminiEnabled,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AiAssistantUiState(isLiveGeminiEnabled = aiRepository.isLiveGeminiEnabled),
      )

  fun initFromRoute(documentId: Long, initialPrompt: String) {
    if (initializedFromArgs && documentId <= 0L && initialPrompt.isBlank()) return
    initializedFromArgs = true
    if (documentId > 0L) {
      selectedDocId.value = documentId
    }
    if (initialPrompt.isNotBlank()) {
      selectedTextState.value = initialPrompt.take(800)
    }
  }

  fun selectDocument(doc: PdfDocumentItem) {
    selectedDocId.value = doc.id
    pageRangeState.value = 1 to doc.pageCount.coerceAtLeast(1)
    consentGrantedState.value = false
  }

  fun updatePageRange(start: Int, end: Int) {
    pageRangeState.value = start to end
  }

  fun updateSelectedTextContext(text: String) {
    selectedTextState.value = text
  }

  fun clearConversation() {
    messagesState.value = emptyList()
    aiRunState.value = AiUiState.Idle
  }

  fun dismissConsentDialog() {
    pendingActionState.value = null
  }

  fun confirmConsentAndExecute() {
    consentGrantedState.value = true
    val pending = pendingActionState.value ?: return
    pendingActionState.value = null
    executeAction(pending.action, pending.prompt)
  }

  fun triggerAction(action: AiActionType, customPrompt: String = "") {
    val current = uiState.value
    if (!current.aiEnabled) {
      aiRunState.value = AiUiState.Error("AI Assistant is disabled in Settings.")
      return
    }
    if (current.selectedDocument == null && current.selectedTextContext.isBlank()) {
      aiRunState.value = AiUiState.Error("Select a PDF document or paste text first.")
      return
    }
    if (current.requireUploadConsent && !current.consentGrantedForSession) {
      pendingActionState.value = PendingAiAction(action, customPrompt)
      return
    }
    executeAction(action, customPrompt)
  }

  private fun executeAction(action: AiActionType, customPrompt: String) {
    val current = uiState.value
    val doc = current.selectedDocument
    val promptText = customPrompt.trim().ifBlank { action.label }

    val userMsg =
      AiMessage(
        id = UUID.randomUUID().toString(),
        isUser = true,
        actionType = action,
        text =
          if (customPrompt.isNotBlank()) customPrompt.trim()
          else "${action.label} (${doc?.title ?: "Selected text"}, pp. ${current.startPage}–${current.endPage})",
        isSamplePlaceholder = false,
      )
    messagesState.update { it + userMsg }
    aiRunState.value = AiUiState.Loading

    viewModelScope.launch {
      runCatching {
        val pagesText =
          if (doc != null && current.includeDocumentContext) {
            pdfReaderEngine.extractAllPagesText(File(doc.filePath), maxPages = 60)
          } else {
            emptyList()
          }
        val range =
          if (action == AiActionType.SUMMARIZE_PAGES || current.startPage > 1 || (doc != null && current.endPage < doc.pageCount)) {
            current.startPage..current.endPage
          } else null

        aiRepository.runDocumentAction(
          docTitle = doc?.title ?: "Pasted Excerpt",
          pagesText = pagesText,
          action = action,
          userPrompt = promptText,
          selectedText = current.selectedTextContext.ifBlank { null },
          pageRange = range,
          language = current.aiLanguage,
          responseLength = current.responseLength,
          summaryDetail = current.summaryDetail,
          explanationStyle = current.explanationStyle,
          includeDocumentContext = current.includeDocumentContext,
          includePageReferences = current.includePageReferences,
          autoDetectLanguage = current.autoDetectLanguage,
        )
      }
        .onSuccess { response ->
          messagesState.update { it + response }
          aiRunState.value = AiUiState.Success(response)
          notificationManager.notifyIfEnabled(
            FolioNotificationCategory.AI_COMPLETED,
            "AI ${action.label} ready",
            "Completed analysis for \"${doc?.title ?: "your excerpt"}\"",
          )
        }
        .onFailure { err ->
          aiRunState.value = AiUiState.Error(err.localizedMessage ?: "Failed to analyze document.")
        }
    }
  }
}
