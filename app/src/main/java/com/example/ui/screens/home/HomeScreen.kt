package com.example.ui.screens.home

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.CopyAll
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.domain.model.OpenBehavior
import com.example.domain.model.PdfDocumentItem
import com.example.domain.model.PdfToolId
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.DocumentListRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FileDetailsDialog
import com.example.ui.components.FolderPickerDialog
import com.example.ui.components.RenameDocumentDialog
import com.example.ui.components.formatFileSize
import java.io.File

private data class HomeQuickTileSpec(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val tag: String,
  val highlight: Boolean = false,
  val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  onOpenDocument: (Long, Int) -> Unit,
  onOpenScanner: () -> Unit,
  onOpenCreateGallery: () -> Unit,
  onOpenTool: (PdfToolId) -> Unit,
  onOpenAllFiles: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: HomeViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  var actionDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var renameDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var moveDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var copyDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var detailsDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var deleteDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var searchExpanded by remember { mutableStateOf(false) }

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

  val openDocumentByPreference: (PdfDocumentItem) -> Unit = { doc ->
    when (state.preferences.defaultOpenBehavior) {
      OpenBehavior.RESUME_LAST_PAGE -> onOpenDocument(doc.id, doc.lastReadPage)
      OpenBehavior.ALWAYS_FIRST_PAGE -> onOpenDocument(doc.id, 0)
      OpenBehavior.SHOW_DETAILS_FIRST -> detailsDoc = doc
    }
  }

  val quickTiles =
    listOf(
      HomeQuickTileSpec(
        title = "Import PDF",
        subtitle = "Open local file",
        icon = Icons.Rounded.FileOpen,
        tag = "home_import_pdf_btn",
        onClick = { importPdfLauncher.launch(arrayOf("application/pdf")) },
      ),
      HomeQuickTileSpec(
        title = "From photos",
        subtitle = "Build from gallery",
        icon = Icons.Rounded.AddPhotoAlternate,
        tag = "home_create_pdf_btn",
        highlight = true,
        onClick = onOpenCreateGallery,
      ),
      HomeQuickTileSpec(
        title = "Scan",
        subtitle = "Camera scanner",
        icon = Icons.Rounded.DocumentScanner,
        tag = "home_scan_btn",
        onClick = onOpenScanner,
      ),
      HomeQuickTileSpec(
        title = "All PDFs",
        subtitle = "Browse device",
        icon = Icons.Rounded.FolderOpen,
        tag = "home_all_files_tile",
        onClick = onOpenAllFiles,
      ),
      HomeQuickTileSpec(
        title = "Merge",
        subtitle = "Combine files",
        icon = Icons.Rounded.MergeType,
        tag = "home_merge_tile",
        onClick = {
          viewModel.recordToolUse(PdfToolId.MERGE)
          onOpenTool(PdfToolId.MERGE)
        },
      ),
      HomeQuickTileSpec(
        title = "Compress",
        subtitle = "Reduce file size",
        icon = Icons.Rounded.Compress,
        tag = "home_compress_tile",
        onClick = {
          viewModel.recordToolUse(PdfToolId.COMPRESS)
          onOpenTool(PdfToolId.COMPRESS)
        },
      ),
      HomeQuickTileSpec(
        title = "Split",
        subtitle = "Extract pages",
        icon = Icons.Rounded.Splitscreen,
        tag = "home_split_tile",
        onClick = {
          viewModel.recordToolUse(PdfToolId.SPLIT)
          onOpenTool(PdfToolId.SPLIT)
        },
      ),
      HomeQuickTileSpec(
        title = "Protect",
        subtitle = "Add password",
        icon = Icons.Rounded.Lock,
        tag = "home_protect_tile",
        onClick = {
          viewModel.recordToolUse(PdfToolId.PROTECT)
          onOpenTool(PdfToolId.PROTECT)
        },
      ),
    )

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(top = 18.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      // Bold clean header matching reference UI
      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "FolioPDF",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Surface(
            onClick = {
              searchExpanded = !searchExpanded
              if (!searchExpanded) viewModel.onSearchChange("")
            },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
          ) {
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                contentDescription = if (searchExpanded) "Close search" else "Search PDFs",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      if (searchExpanded || state.searchQuery.isNotBlank()) {
        item {
          TextField(
            value = state.searchQuery,
            onValueChange = viewModel::onSearchChange,
            placeholder = { Text("Search PDFs") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            trailingIcon = {
              if (state.searchQuery.isNotEmpty()) {
                IconButton(onClick = { viewModel.onSearchChange("") }) {
                  Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                }
              }
            },
            singleLine = true,
            shape = CircleShape,
            colors =
              TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("home_search_input"),
          )
        }
      }

      if (state.isBusy) {
        item {
          LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(CircleShape)
          )
        }
      }

      if (state.searchQuery.isNotBlank()) {
        item {
          HomeSectionHeader(
            title = "Results (${state.allDocuments.size})",
            actionText = null,
            onAction = {},
          )
        }
        if (state.allDocuments.isEmpty()) {
          item {
            EmptyStateView(
              title = "No matching PDFs",
              subtitle = "Try a different keyword or import a document.",
              isSearch = true,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
          }
        } else {
          items(state.allDocuments, key = { "search_${it.id}" }) { doc ->
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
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
      } else {
        // 2-column compact quick-action grid (reference screenshot style)
        item {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            quickTiles.chunked(2).forEach { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                pair.forEach { spec ->
                  CompactActionTile(
                    spec = spec,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
          }
        }

        // Recently opened — borderless portrait rounded cover carousel (matching reference!)
        item {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeSectionHeader(
              title = "Recently opened",
              actionText = "Show all",
              onAction = onOpenAllFiles,
            )
            if (state.recentDocuments.isEmpty()) {
              EmptyStateView(
                title = "No PDFs yet",
                subtitle = "Import a PDF, scan pages, or build one from photos.",
                actionLabel = "Import PDF",
                onAction = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                modifier = Modifier.padding(horizontal = 16.dp),
              )
            } else {
              LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                items(state.recentDocuments.take(10), key = { "recent_${it.id}" }) { doc ->
                  CoverCarouselCard(
                    document = doc,
                    hideThumbnail = state.preferences.hideSensitiveThumbnails,
                    showExtension = state.preferences.showFileExtensions,
                    onClick = { openDocumentByPreference(doc) },
                    onLongClick = { actionDoc = doc },
                  )
                }
              }
            }
          }
        }

        // Pinned documents carousel
        if (state.pinnedDocuments.isNotEmpty()) {
          item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              HomeSectionHeader(
                title = "Pinned",
                actionText = "Show all",
                onAction = onOpenAllFiles,
              )
              LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                items(state.pinnedDocuments, key = { "pin_${it.id}" }) { doc ->
                  CoverCarouselCard(
                    document = doc,
                    hideThumbnail = state.preferences.hideSensitiveThumbnails,
                    showExtension = state.preferences.showFileExtensions,
                    onClick = { openDocumentByPreference(doc) },
                    onLongClick = { actionDoc = doc },
                  )
                }
              }
            }
          }
        }
      }
    }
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
          leadingContent = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
          modifier =
            Modifier.clickable {
              viewModel.togglePin(doc)
              actionDoc = null
            },
        )
        ListItem(
          headlineContent = { Text("Share") },
          leadingContent = { Icon(Icons.Rounded.Share, contentDescription = null) },
          modifier =
            Modifier.clickable {
              context.startActivity(
                Intent.createChooser(viewModel.shareIntent(doc), "Share PDF")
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
              if (state.preferences.confirmBeforeDelete) deleteDoc = doc
              else viewModel.deleteDocument(doc)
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
          if (state.preferences.defaultOpenBehavior == OpenBehavior.ALWAYS_FIRST_PAGE) 0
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
private fun CompactActionTile(
  spec: HomeQuickTileSpec,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = spec.onClick,
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = modifier.testTag(spec.tag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
              if (spec.highlight) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = spec.icon,
          contentDescription = null,
          tint =
            if (spec.highlight) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(20.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = spec.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = spec.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun HomeSectionHeader(
  title: String,
  actionText: String?,
  onAction: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (actionText != null) {
      TextButton(onClick = onAction) {
        Text(
          text = actionText,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
private fun CoverCarouselCard(
  document: PdfDocumentItem,
  hideThumbnail: Boolean,
  showExtension: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
) {
  Column(
    modifier =
      Modifier.width(146.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag("home_cover_${document.id}"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .aspectRatio(0.82f)
          .clip(RoundedCornerShape(16.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerLow),
      contentAlignment = Alignment.Center,
    ) {
      if (!hideThumbnail && !document.thumbnailPath.isNullOrBlank() && File(document.thumbnailPath).exists()) {
        AsyncImage(
          model = File(document.thumbnailPath),
          contentDescription = "${document.title} preview",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
        )
      } else {
        Icon(
          imageVector = if (document.isEncrypted) Icons.Rounded.Lock else Icons.Rounded.PictureAsPdf,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
          modifier = Modifier.size(36.dp),
        )
      }
    }
    Column(modifier = Modifier.padding(horizontal = 2.dp)) {
      val displayTitle =
        if (showExtension && !document.title.endsWith(".pdf", ignoreCase = true)) {
          "${document.title}.pdf"
        } else document.title
      Text(
        text = displayTitle,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${document.pageCount}p · ${formatFileSize(document.fileSizeBytes)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
