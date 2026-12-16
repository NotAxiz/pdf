package com.example.ui.screens.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CopyAll
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.OpenBehavior
import com.example.domain.model.PdfDocumentItem
import com.example.domain.model.PdfToolId
import com.example.ui.components.CreateBlankPdfDialog
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.DocumentGridCard
import com.example.ui.components.DocumentListRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FileDetailsDialog
import com.example.ui.components.FolderPickerDialog
import com.example.ui.components.RenameDocumentDialog
import com.example.ui.components.StorageUsageBar
import com.example.ui.components.icon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  onOpenDocument: (Long, Int) -> Unit,
  onOpenScanner: () -> Unit,
  onOpenTool: (PdfToolId) -> Unit,
  onOpenAllFiles: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: HomeViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  var showCreateDialog by remember { mutableStateOf(false) }
  var actionDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var renameDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var moveDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var copyDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var detailsDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var deleteDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }

  val importPdfLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        viewModel.importPdf(uri) { newId -> onOpenDocument(newId, 0) }
      }
    }

  LaunchedEffect(state.statusMessage) {
    state.statusMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessage()
    }
  }

  val quickTools =
    remember(state.preferences.quickAccessTools) {
      state.preferences.quickAccessTools.toList()
    }
  val openDocumentByPreference: (PdfDocumentItem) -> Unit = { doc ->
    when (state.preferences.defaultOpenBehavior) {
      OpenBehavior.RESUME_LAST_PAGE -> onOpenDocument(doc.id, doc.lastReadPage)
      OpenBehavior.ALWAYS_FIRST_PAGE -> onOpenDocument(doc.id, 0)
      OpenBehavior.SHOW_DETAILS_FIRST -> detailsDoc = doc
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // Top editorial header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "FolioPDF",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Document workspace",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = viewModel::toggleViewMode,
              modifier = Modifier.testTag("home_view_toggle"),
            ) {
              Icon(
                imageVector =
                  if (state.isGridView) Icons.AutoMirrored.Rounded.ViewList
                  else Icons.Rounded.GridView,
                contentDescription = if (state.isGridView) "Switch to list view" else "Switch to grid view",
              )
            }
          }
        }
      }

      // Search bar
      item {
        OutlinedTextField(
          value = state.searchQuery,
          onValueChange = viewModel::onSearchChange,
          modifier = Modifier.fillMaxWidth().testTag("home_search_input"),
          placeholder = { Text("Search recent PDFs or folders") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          trailingIcon = {
            if (state.searchQuery.isNotEmpty()) {
              IconButton(onClick = { viewModel.onSearchChange("") }) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = MaterialTheme.shapes.large,
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surface,
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
            ),
        )
      }

      if (state.isBusy) {
        item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(CircleShape)) }
      }

      // Primary actions: Import PDF, Create PDF, Scan
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FilledTonalButton(
            onClick = { importPdfLauncher.launch(arrayOf("application/pdf")) },
            modifier = Modifier.weight(1f).height(48.dp).testTag("home_import_pdf_btn"),
            shape = MaterialTheme.shapes.medium,
          ) {
            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Import", maxLines = 1)
          }
          OutlinedButton(
            onClick = { showCreateDialog = true },
            modifier = Modifier.weight(1f).height(48.dp).testTag("home_create_pdf_btn"),
            shape = MaterialTheme.shapes.medium,
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Create", maxLines = 1)
          }
          FilledTonalButton(
            onClick = onOpenScanner,
            modifier = Modifier.weight(1f).height(48.dp).testTag("home_scan_btn"),
            shape = MaterialTheme.shapes.medium,
          ) {
            Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Scan", maxLines = 1)
          }
        }
      }

      // If searching, show live search results immediately
      if (state.searchQuery.isNotBlank()) {
        item {
          SectionTitleRow(
            title = "Search Results (${state.allDocuments.size})",
            actionText = null,
            onAction = {},
          )
        }
        if (state.allDocuments.isEmpty()) {
          item {
            EmptyStateView(
              title = "No matching documents",
              subtitle = "No PDFs match \"${state.searchQuery}\". Try another keyword or import a document.",
              isSearch = true,
            )
          }
        } else {
          items(state.allDocuments, key = { "search_${it.id}" }) { doc ->
            DocumentListRow(
              document = doc,
              isSelectionMode = false,
              isSelected = false,
              onClick = { openDocumentByPreference(doc) },
              onLongClick = { actionDoc = doc },
              onTogglePin = { viewModel.togglePin(doc) },
              onToggleStar = { viewModel.toggleStar(doc) },
              onMoreClick = { actionDoc = doc },
              showExtension = state.preferences.showFileExtensions,
              showFileSize = state.preferences.showFileSizes,
              showModifiedDate = state.preferences.showModificationDates,
              hideThumbnail = state.preferences.hideSensitiveThumbnails,
              thumbnailSize = state.preferences.thumbnailSize,
            )
          }
        }
      } else {
        // Quick access to PDF tools
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitleRow(
              title = "Quick Tools",
              actionText = "All tools",
              onAction = { onOpenTool(PdfToolId.MERGE) },
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              items(quickTools) { tool ->
                QuickToolChipCard(
                  tool = tool,
                  onClick = {
                    viewModel.recordToolUse(tool)
                    onOpenTool(tool)
                  },
                )
              }
            }
          }
        }

        // Recently used tools (when recorded)
        if (state.recentTools.isNotEmpty()) {
          item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              SectionTitleRow(title = "Recently Used Tools", actionText = null, onAction = {})
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.recentTools) { tool ->
                  Surface(
                    modifier =
                      Modifier.clip(MaterialTheme.shapes.small)
                        .clickable {
                          viewModel.recordToolUse(tool)
                          onOpenTool(tool)
                        },
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        imageVector = tool.icon(),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                      )
                      Text(
                        text = tool.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Pinned documents
        if (state.pinnedDocuments.isNotEmpty()) {
          item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              SectionTitleRow(title = "Pinned", actionText = null, onAction = {})
              LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.pinnedDocuments, key = { "pin_${it.id}" }) { doc ->
                  DocumentGridCard(
                    document = doc,
                    isSelectionMode = false,
                    isSelected = false,
                    onClick = { openDocumentByPreference(doc) },
                    onLongClick = { actionDoc = doc },
                    onTogglePin = { viewModel.togglePin(doc) },
                    onToggleStar = { viewModel.toggleStar(doc) },
                    onMoreClick = { actionDoc = doc },
                    showExtension = state.preferences.showFileExtensions,
                    showFileSize = state.preferences.showFileSizes,
                    showModifiedDate = state.preferences.showModificationDates,
                    hideThumbnail = state.preferences.hideSensitiveThumbnails,
                    thumbnailSize = state.preferences.thumbnailSize,
                    modifier = Modifier.width(164.dp),
                  )
                }
              }
            }
          }
        }

        // Starred documents
        if (state.starredDocuments.isNotEmpty()) {
          item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              SectionTitleRow(title = "Starred", actionText = null, onAction = {})
              LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.starredDocuments, key = { "star_${it.id}" }) { doc ->
                  DocumentGridCard(
                    document = doc,
                    isSelectionMode = false,
                    isSelected = false,
                    onClick = { openDocumentByPreference(doc) },
                    onLongClick = { actionDoc = doc },
                    onTogglePin = { viewModel.togglePin(doc) },
                    onToggleStar = { viewModel.toggleStar(doc) },
                    onMoreClick = { actionDoc = doc },
                    showExtension = state.preferences.showFileExtensions,
                    showFileSize = state.preferences.showFileSizes,
                    showModifiedDate = state.preferences.showModificationDates,
                    hideThumbnail = state.preferences.hideSensitiveThumbnails,
                    thumbnailSize = state.preferences.thumbnailSize,
                    modifier = Modifier.width(164.dp),
                  )
                }
              }
            }
          }
        }

        // Storage usage indicator
        item { StorageUsageBar(storage = state.storageUsage) }

        // Recent PDFs / Recently opened
        item {
          SectionTitleRow(
            title = "Recent & Opened PDFs",
            actionText = if (state.recentDocuments.isNotEmpty()) "Browse files" else null,
            onAction = onOpenAllFiles,
          )
        }

        if (state.recentDocuments.isEmpty()) {
          item {
            EmptyStateView(
              title = "Your PDF workspace is ready",
              subtitle = "Import a PDF from your device, scan paper pages with the camera, or create a blank document to begin.",
              actionLabel = "Import PDF",
              onAction = { importPdfLauncher.launch(arrayOf("application/pdf")) },
            )
          }
        } else if (state.isGridView) {
          val cols = state.preferences.gridColumnCount.coerceIn(2, 4)
          val rows = state.recentDocuments.chunked(cols)
          items(rows, key = { "grid_${it.first().id}" }) { rowDocs ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              rowDocs.forEach { doc ->
                DocumentGridCard(
                  document = doc,
                  isSelectionMode = false,
                  isSelected = false,
                  onClick = { openDocumentByPreference(doc) },
                  onLongClick = { actionDoc = doc },
                  onTogglePin = { viewModel.togglePin(doc) },
                  onToggleStar = { viewModel.toggleStar(doc) },
                  onMoreClick = { actionDoc = doc },
                  showExtension = state.preferences.showFileExtensions,
                  showFileSize = state.preferences.showFileSizes,
                  showModifiedDate = state.preferences.showModificationDates,
                  hideThumbnail = state.preferences.hideSensitiveThumbnails,
                  thumbnailSize = state.preferences.thumbnailSize,
                  modifier = Modifier.weight(1f),
                )
              }
              repeat(cols - rowDocs.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
          }
        } else {
          items(state.recentDocuments, key = { "recent_${it.id}" }) { doc ->
            DocumentListRow(
              document = doc,
              isSelectionMode = false,
              isSelected = false,
              onClick = { openDocumentByPreference(doc) },
              onLongClick = { actionDoc = doc },
              onTogglePin = { viewModel.togglePin(doc) },
              onToggleStar = { viewModel.toggleStar(doc) },
              onMoreClick = { actionDoc = doc },
              showExtension = state.preferences.showFileExtensions,
              showFileSize = state.preferences.showFileSizes,
              showModifiedDate = state.preferences.showModificationDates,
              hideThumbnail = state.preferences.hideSensitiveThumbnails,
              thumbnailSize = state.preferences.thumbnailSize,
            )
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    CreateBlankPdfDialog(
      defaultPrefix = state.preferences.fileNamePrefix,
      onDismiss = { showCreateDialog = false },
      onCreate = { title, pages, size, landscape ->
        showCreateDialog = false
        viewModel.createBlankPdf(title, pages, size, landscape) { newId ->
          onOpenDocument(newId, 0)
        }
      },
    )
  }

  actionDoc?.let { doc ->
    ModalBottomSheet(onDismissRequest = { actionDoc = null }) {
      Column(modifier = Modifier.padding(bottom = 24.dp)) {
        Text(
          text = doc.title,
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        ListItem(
          headlineContent = { Text(if (doc.isPinned) "Unpin from Home" else "Pin to Home") },
          leadingContent = { Icon(Icons.Rounded.Add, contentDescription = null) },
          modifier =
            Modifier.clickable {
              viewModel.togglePin(doc)
              actionDoc = null
            },
        )
        ListItem(
          headlineContent = { Text("Share PDF") },
          leadingContent = { Icon(Icons.Rounded.Share, contentDescription = null) },
          modifier =
            Modifier.clickable {
              context.startActivity(
                android.content.Intent.createChooser(viewModel.shareIntent(doc), "Share PDF")
              )
              actionDoc = null
            },
        )
        ListItem(
          headlineContent = { Text("Rename") },
          leadingContent = { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null) },
          modifier =
            Modifier.clickable {
              renameDoc = doc
              actionDoc = null
            },
        )
        ListItem(
          headlineContent = { Text("Copy to folder") },
          leadingContent = { Icon(Icons.Rounded.CopyAll, contentDescription = null) },
          modifier =
            Modifier.clickable {
              copyDoc = doc
              actionDoc = null
            },
        )
        ListItem(
          headlineContent = { Text("Move to folder") },
          leadingContent = { Icon(Icons.Rounded.DriveFileMove, contentDescription = null) },
          modifier =
            Modifier.clickable {
              moveDoc = doc
              actionDoc = null
            },
        )
        ListItem(
          headlineContent = { Text("Details") },
          leadingContent = { Icon(Icons.Rounded.Info, contentDescription = null) },
          modifier =
            Modifier.clickable {
              detailsDoc = doc
              actionDoc = null
            },
        )
        ListItem(
          headlineContent = { Text("Delete", color = MaterialTheme.colorScheme.error) },
          leadingContent = {
            Icon(
              Icons.Rounded.DeleteOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
            )
          },
          modifier =
            Modifier.clickable {
              if (state.preferences.confirmBeforeDelete) {
                deleteDoc = doc
              } else {
                viewModel.deleteDocument(doc)
              }
              actionDoc = null
            },
        )
      }
    }
  }

  renameDoc?.let { doc ->
    RenameDocumentDialog(
      currentTitle = doc.title,
      onDismiss = { renameDoc = null },
      onConfirm = { newTitle ->
        viewModel.renameDocument(doc, newTitle)
        renameDoc = null
      },
    )
  }

  copyDoc?.let { doc ->
    FolderPickerDialog(
      title = "Copy to Folder",
      currentFolder = doc.folderName,
      onDismiss = { copyDoc = null },
      onConfirm = { folder ->
        viewModel.copyDocument(doc, folder)
        copyDoc = null
      },
    )
  }

  moveDoc?.let { doc ->
    FolderPickerDialog(
      title = "Move to Folder",
      currentFolder = doc.folderName,
      onDismiss = { moveDoc = null },
      onConfirm = { folder ->
        viewModel.moveDocument(doc, folder)
        moveDoc = null
      },
    )
  }

  detailsDoc?.let { doc ->
    FileDetailsDialog(
      document = doc,
      onDismiss = { detailsDoc = null },
      onOpenDocument = {
        onOpenDocument(
          doc.id,
          if (state.preferences.defaultOpenBehavior == com.example.domain.model.OpenBehavior.ALWAYS_FIRST_PAGE) 0
          else doc.lastReadPage,
        )
      },
    )
  }

  deleteDoc?.let { doc ->
    DeleteConfirmDialog(
      itemLabel = doc.title,
      onDismiss = { deleteDoc = null },
      onConfirm = {
        viewModel.deleteDocument(doc)
        deleteDoc = null
      },
    )
  }
}

@Composable
private fun SectionTitleRow(
  title: String,
  actionText: String?,
  onAction: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold,
    )
    AnimatedVisibility(visible = actionText != null) {
      if (actionText != null) {
        TextButton(onClick = onAction) { Text(actionText) }
      }
    }
  }
}

@Composable
private fun QuickToolChipCard(
  tool: PdfToolId,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      Modifier.width(126.dp)
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.size(36.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = tool.icon(),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(20.dp),
        )
      }
      Text(
        text = tool.title,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
