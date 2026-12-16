package com.example.ui.screens.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.AiActionType
import com.example.domain.model.AiMessage
import com.example.domain.model.AiUiState
import com.example.ui.components.EmptyStateView

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
  documentId: Long,
  initialPrompt: String,
  onOpenDocumentPage: (docId: Long, pageIndex: Int) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: AiAssistantViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var promptInput by remember { mutableStateOf("") }
  var showDocPicker by remember { mutableStateOf(false) }
  var showRangeDialog by remember { mutableStateOf(false) }
  var showContextEditor by remember { mutableStateOf(false) }

  LaunchedEffect(documentId, initialPrompt) {
    viewModel.initFromRoute(documentId, initialPrompt)
  }

  Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      // Top header
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_ai_spark),
            contentDescription = null,
            modifier = Modifier.size(30.dp),
          )
          Column {
            Text("PDF AI Assistant", style = MaterialTheme.typography.titleLarge)
            Text(
              text =
                if (state.isLiveGeminiEnabled) "Connected to Gemini • ${state.summaryDetail.label}"
                else {
                  val langLabel = if (state.autoDetectLanguage) "Auto-lang" else state.aiLanguage
                  "Sample Preview Mode • $langLabel • ${state.explanationStyle.label}"
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        if (state.messages.isNotEmpty()) {
          IconButton(onClick = viewModel::clearConversation) {
            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear chat")
          }
        }
      }

      // Firebase AI Logic clear transparency notice banner
      if (!state.isLiveGeminiEnabled) {
        Surface(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = stringResource(R.string.ai_firebase_notice),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }

      // Document & Scope Controls
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          modifier =
            Modifier.weight(1f).clickable { showDocPicker = true }.testTag("ai_doc_picker"),
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Description,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = state.selectedDocument?.title ?: "Select a PDF document",
              style = MaterialTheme.typography.labelLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp))
          }
        }

        if (state.selectedDocument != null) {
          FilterChip(
            selected = true,
            onClick = { showRangeDialog = true },
            label = { Text("pp.${state.startPage}-${state.endPage}") },
          )
        }
        FilterChip(
          selected = state.selectedTextContext.isNotBlank(),
          onClick = { showContextEditor = true },
          label = { Text(if (state.selectedTextContext.isNotBlank()) "Text added" else "+ Excerpt") },
        )
      }

      // Quick AI Actions
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(AiActionType.entries.filter { it != AiActionType.ASK_QUESTION }) { action ->
          AssistChip(
            onClick = { viewModel.triggerAction(action) },
            label = { Text(action.label) },
          )
        }
      }

      if (state.uiState is AiUiState.Loading) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
      }

      val err = (state.uiState as? AiUiState.Error)?.message
      if (err != null) {
        Text(
          text = err,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
      }

      // Conversation Transcript
      LazyColumn(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (state.messages.isEmpty()) {
          item {
            EmptyStateView(
              title = "Ask About Your PDF",
              subtitle =
                if (!state.aiEnabled)
                  "AI Assistant is currently disabled in Settings."
                else
                  "Pick an action chip above—Summarize, Study Notes, Key Info, Quiz, Translate—or ask a question below.",
            )
          }
        } else {
          items(state.messages, key = { it.id }) { msg ->
            AiChatBubble(
              message = msg,
              onPageChipClick = { pageNum ->
                state.selectedDocument?.let { doc ->
                  onOpenDocumentPage(doc.id, (pageNum - 1).coerceAtLeast(0))
                }
              },
            )
          }
        }
      }

      // Prompt Composer
      Surface(tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = promptInput,
            onValueChange = { promptInput = it },
            placeholder = { Text("Ask a question about this PDF...") },
            maxLines = 3,
            modifier = Modifier.weight(1f).testTag("ai_prompt_input"),
            shape = MaterialTheme.shapes.large,
          )
          IconButton(
            onClick = {
              val q = promptInput.trim()
              if (q.isNotEmpty()) {
                promptInput = ""
                viewModel.triggerAction(AiActionType.ASK_QUESTION, q)
              }
            },
            enabled = promptInput.isNotBlank() && state.aiEnabled && state.uiState !is AiUiState.Loading,
            modifier = Modifier.testTag("ai_send_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Send,
              contentDescription = "Send question",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }

  // Document Selector Sheet
  if (showDocPicker) {
    ModalBottomSheet(onDismissRequest = { showDocPicker = false }) {
      Text(
        text = "Select Document for AI",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
      )
      if (state.documents.isEmpty()) {
        Text(
          text = "No PDFs in workspace yet. Import or scan a PDF first.",
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(20.dp),
        )
      } else {
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
          items(state.documents, key = { it.id }) { doc ->
            ListItem(
              headlineContent = { Text(doc.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
              supportingContent = { Text("${doc.pageCount} pages • ${doc.folderName}") },
              leadingContent = { Icon(Icons.Rounded.Description, contentDescription = null) },
              modifier =
                Modifier.clickable {
                  viewModel.selectDocument(doc)
                  showDocPicker = false
                },
            )
          }
        }
      }
    }
  }

  // Page Range Dialog
  state.selectedDocument?.let { doc ->
    if (showRangeDialog) {
      var start by remember(doc.id) { mutableIntStateOf(state.startPage) }
      var end by remember(doc.id) { mutableIntStateOf(state.endPage) }
      val max = doc.pageCount.coerceAtLeast(1)
      AlertDialog(
        onDismissRequest = { showRangeDialog = false },
        title = { Text("Select Page Scope (1–$max)") },
        text = {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Start page: $start")
              Row {
                TextButton(onClick = { if (start > 1) start-- }) { Text("-1") }
                TextButton(onClick = { if (start < end) start++ }) { Text("+1") }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("End page: $end")
              Row {
                TextButton(onClick = { if (end > start) end-- }) { Text("-1") }
                TextButton(onClick = { if (end < max) end++ }) { Text("+1") }
              }
            }
          }
        },
        confirmButton = {
          Button(
            onClick = {
              viewModel.updatePageRange(start, end)
              showRangeDialog = false
            }
          ) {
            Text("Apply")
          }
        },
        dismissButton = { TextButton(onClick = { showRangeDialog = false }) { Text("Cancel") } },
      )
    }
  }

  // Excerpt / Paragraph Input Dialog
  if (showContextEditor) {
    var text by remember { mutableStateOf(state.selectedTextContext) }
    AlertDialog(
      onDismissRequest = { showContextEditor = false },
      title = { Text("Excerpt or Table Context") },
      text = {
        OutlinedTextField(
          value = text,
          onValueChange = { text = it },
          label = { Text("Paste paragraph, table, or snippet") },
          minLines = 4,
          maxLines = 8,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.updateSelectedTextContext(text)
            showContextEditor = false
          }
        ) {
          Text("Save Excerpt")
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            viewModel.updateSelectedTextContext("")
            showContextEditor = false
          }
        ) {
          Text("Clear")
        }
      },
    )
  }

  // Explicit Upload Consent Gate
  if (state.pendingAction != null) {
    AlertDialog(
      onDismissRequest = viewModel::dismissConsentDialog,
      title = { Text("Analyze Document Content?") },
      text = {
        Text(
          "FolioPDF will extract text from pages ${state.startPage}–${state.endPage} of \"${state.selectedDocument?.title ?: "your excerpt"}\" to run \"${state.pendingAction?.action?.label}\". " +
            if (state.isLiveGeminiEnabled) "Text is sent to Gemini via Firebase AI Logic."
            else "Currently running in local sample preview mode (no data is sent externally)."
        )
      },
      confirmButton = {
        Button(
          onClick = viewModel::confirmConsentAndExecute,
          modifier = Modifier.testTag("ai_consent_confirm"),
        ) {
          Text("Continue")
        }
      },
      dismissButton = { TextButton(onClick = viewModel::dismissConsentDialog) { Text("Cancel") } },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiChatBubble(
  message: AiMessage,
  onPageChipClick: (Int) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
  ) {
    Surface(
      modifier = Modifier.widthIn(max = 520.dp),
      shape =
        RoundedCornerShape(
          topStart = 18.dp,
          topEnd = 18.dp,
          bottomStart = if (message.isUser) 18.dp else 4.dp,
          bottomEnd = if (message.isUser) 4.dp else 18.dp,
        ),
      color =
        if (message.isUser) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow,
      border =
        if (message.isUser) null
        else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!message.isUser && message.isSamplePlaceholder) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Text(
              text = "Sample Preview",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = message.text,
          style = MaterialTheme.typography.bodyMedium,
          color =
            if (message.isUser) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface,
        )
        if (!message.isUser && message.referencedPages.isNotEmpty()) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            message.referencedPages.forEach { pageNum ->
              AssistChip(
                onClick = { onPageChipClick(pageNum) },
                label = { Text("Jump to Page $pageNum") },
              )
            }
          }
        }
      }
    }
  }
}
