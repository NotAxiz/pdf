package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.PdfDocumentItem
import com.example.domain.model.PdfPageSize
import com.example.domain.model.StorageUsageInfo
import com.example.domain.model.ThumbnailSizePref
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DocumentGridCard(
  document: PdfDocumentItem,
  isSelectionMode: Boolean,
  isSelected: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onTogglePin: () -> Unit,
  onToggleStar: () -> Unit,
  onMoreClick: () -> Unit,
  modifier: Modifier = Modifier,
  showExtension: Boolean = false,
  showFileSize: Boolean = true,
  showModifiedDate: Boolean = true,
  hideThumbnail: Boolean = false,
  thumbnailSize: ThumbnailSizePref = ThumbnailSizePref.MEDIUM,
) {
  val haptics = LocalHapticFeedback.current
  Card(
    modifier =
      modifier
        .testTag("doc_grid_${document.id}")
        .clip(MaterialTheme.shapes.medium)
        .combinedClickable(
          onClick = onClick,
          onLongClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongClick()
          },
        ),
    shape = MaterialTheme.shapes.medium,
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
          else MaterialTheme.colorScheme.surfaceContainerLow
      ),
    border =
      BorderStroke(
        width = if (isSelected) 2.dp else 1.dp,
        color =
          if (isSelected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
      ),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(thumbnailSize.gridAspect)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surface),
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
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = if (document.isEncrypted) Icons.Rounded.Lock else Icons.Rounded.PictureAsPdf,
              contentDescription = null,
              modifier = Modifier.size(36.dp),
              tint =
                if (document.isEncrypted) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.primary,
            )
            if (document.isEncrypted) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Protected",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
              )
            }
          }
        }

        // Top badges
        Row(
          modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (document.isPinned) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
            ) {
              Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = "Pinned",
                modifier = Modifier.padding(4.dp).size(12.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
          if (document.isStarred) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
            ) {
              Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = "Starred",
                modifier = Modifier.padding(4.dp).size(12.dp),
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
          }
        }

        if (isSelectionMode) {
          Icon(
            imageVector =
              if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (isSelected) "Selected" else "Not selected",
            tint =
              if (isSelected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(24.dp),
          )
        } else {
          Surface(
            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
          ) {
            Text(
              text = "${document.pageCount}p",
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      val displayTitle =
        if (showExtension && !document.title.endsWith(".pdf", ignoreCase = true)) {
          "${document.title}.pdf"
        } else document.title
      Text(
        text = displayTitle,
        style = MaterialTheme.typography.titleSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        val metaText =
          listOfNotNull(
              formatFileSize(document.fileSizeBytes).takeIf { showFileSize },
              formatRelativeDate(document.modifiedAt).takeIf { showModifiedDate },
            )
            .joinToString(" • ")
            .ifBlank { "${document.pageCount} pages" }
        Text(
          text = metaText,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (!isSelectionMode) {
          IconButton(onClick = onMoreClick) {
            Icon(
              imageVector = Icons.Rounded.MoreVert,
              contentDescription = "More actions for ${document.title}",
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DocumentListRow(
  document: PdfDocumentItem,
  isSelectionMode: Boolean,
  isSelected: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onTogglePin: () -> Unit,
  onToggleStar: () -> Unit,
  onMoreClick: () -> Unit,
  modifier: Modifier = Modifier,
  showExtension: Boolean = false,
  showFileSize: Boolean = true,
  showModifiedDate: Boolean = true,
  hideThumbnail: Boolean = false,
  thumbnailSize: ThumbnailSizePref = ThumbnailSizePref.MEDIUM,
) {
  val haptics = LocalHapticFeedback.current
  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .testTag("doc_row_${document.id}")
        .clip(MaterialTheme.shapes.medium)
        .combinedClickable(
          onClick = onClick,
          onLongClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongClick()
          },
        ),
    shape = MaterialTheme.shapes.medium,
    color =
      if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
      else MaterialTheme.colorScheme.surfaceContainerLow,
    border =
      BorderStroke(
        width = if (isSelected) 1.5.dp else 1.dp,
        color =
          if (isSelected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
      ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (isSelectionMode) {
        Icon(
          imageVector =
            if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
          contentDescription = if (isSelected) "Selected" else "Not selected",
          tint =
            if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(end = 10.dp).size(24.dp),
        )
      }

      Box(
        modifier =
          Modifier.size(width = thumbnailSize.listDp.dp, height = (thumbnailSize.listDp * 1.28f).toInt().dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
      ) {
        if (!hideThumbnail && !document.thumbnailPath.isNullOrBlank() && File(document.thumbnailPath).exists()) {
          AsyncImage(
            model = File(document.thumbnailPath),
            contentDescription = "${document.title} thumbnail",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
          )
        } else {
          Icon(
            imageVector = if (document.isEncrypted) Icons.Rounded.Lock else Icons.Rounded.PictureAsPdf,
            contentDescription = null,
            tint =
              if (document.isEncrypted) MaterialTheme.colorScheme.secondary
              else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        val displayTitle =
          if (showExtension && !document.title.endsWith(".pdf", ignoreCase = true)) {
            "${document.title}.pdf"
          } else document.title
        Text(
          text = displayTitle,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        val subLine =
          listOfNotNull(
              "${document.pageCount} pages",
              formatFileSize(document.fileSizeBytes).takeIf { showFileSize },
              document.folderName,
            )
            .joinToString(" • ")
        Text(
          text = subLine,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (showModifiedDate) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Modified ${formatRelativeDate(document.modifiedAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
          )
        }
      }

      if (!isSelectionMode) {
        IconButton(onClick = onTogglePin) {
          Icon(
            imageVector = if (document.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
            contentDescription = if (document.isPinned) "Unpin document" else "Pin document",
            tint =
              if (document.isPinned) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onToggleStar) {
          Icon(
            imageVector = if (document.isStarred) Icons.Rounded.Star else Icons.Outlined.StarBorder,
            contentDescription = if (document.isStarred) "Remove star" else "Star document",
            tint =
              if (document.isStarred) MaterialTheme.colorScheme.secondary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onMoreClick) {
          Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = "Document options",
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
fun StorageUsageBar(
  storage: StorageUsageInfo,
  modifier: Modifier = Modifier,
) {
  val usedRatio =
    if (storage.totalDeviceBytes > 0L) {
      ((storage.totalDeviceBytes - storage.availableDeviceBytes).toFloat() /
          storage.totalDeviceBytes.toFloat())
        .coerceIn(0.02f, 1f)
    } else 0.1f

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Workspace Storage",
          style = MaterialTheme.typography.titleSmall,
        )
        Text(
          text = "${storage.documentCount} PDFs • ${formatFileSize(storage.workspaceBytes)}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      LinearProgressIndicator(
        progress = { usedRatio },
        modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Cache: ${formatFileSize(storage.cacheBytes)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "${formatFileSize(storage.availableDeviceBytes)} free on device",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun EmptyStateView(
  title: String,
  subtitle: String,
  isSearch: Boolean = false,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Image(
      painter =
        painterResource(
          id = if (isSearch) R.drawable.ic_empty_search else R.drawable.ic_empty_documents
        ),
      contentDescription = null,
      modifier = Modifier.size(120.dp),
    )
    Spacer(modifier = Modifier.height(14.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    if (actionLabel != null && onAction != null) {
      Spacer(modifier = Modifier.height(18.dp))
      Button(onClick = onAction, modifier = Modifier.testTag("empty_state_action")) {
        Text(actionLabel)
      }
    }
  }
}

@Composable
fun CreateBlankPdfDialog(
  defaultPrefix: String,
  onDismiss: () -> Unit,
  onCreate: (title: String, pages: Int, size: PdfPageSize, landscape: Boolean) -> Unit,
) {
  var title by remember { mutableStateOf("${defaultPrefix}Document") }
  var pages by remember { mutableIntStateOf(3) }
  var selectedSize by remember { mutableStateOf(PdfPageSize.A4) }
  var landscape by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Blank PDF") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Document name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Pages: $pages", style = MaterialTheme.typography.titleSmall)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { if (pages > 1) pages-- }) { Text("-1") }
            TextButton(onClick = { if (pages < 100) pages++ }) { Text("+1") }
            TextButton(onClick = { if (pages <= 95) pages += 5 }) { Text("+5") }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(PdfPageSize.A4, PdfPageSize.LETTER, PdfPageSize.LEGAL).forEach { sz ->
            FilterChip(
              selected = selectedSize == sz,
              onClick = { selectedSize = sz },
              label = { Text(sz.name) },
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = !landscape,
            onClick = { landscape = false },
            label = { Text("Portrait") },
          )
          FilterChip(
            selected = landscape,
            onClick = { landscape = true },
            label = { Text("Landscape") },
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onCreate(title.ifBlank { "Document" }, pages, selectedSize, landscape) },
        modifier = Modifier.testTag("confirm_create_pdf"),
      ) {
        Text("Create")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
fun RenameDocumentDialog(
  currentTitle: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var text by remember { mutableStateOf(currentTitle) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Rename Document") },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("File name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      Button(onClick = { if (text.isNotBlank()) onConfirm(text.trim()) }) { Text("Rename") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
fun FolderPickerDialog(
  title: String,
  currentFolder: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  val presets = listOf("Workspace", "Work", "Study", "Scans", "Personal", "Exports")
  var customFolder by remember { mutableStateOf(currentFolder) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = customFolder,
          onValueChange = { customFolder = it },
          label = { Text("Folder name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          presets.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              row.forEach { folder ->
                FilterChip(
                  selected = customFolder == folder,
                  onClick = { customFolder = folder },
                  label = { Text(folder) },
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = { onConfirm(customFolder.ifBlank { "Workspace" }) }) { Text("Confirm") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
fun DeleteConfirmDialog(
  itemLabel: String,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Delete Document?") },
    text = {
      Text(
        "Remove \"$itemLabel\" from your FolioPDF workspace? This permanently deletes the local workspace copy."
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
      ) {
        Text("Delete")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
fun FileDetailsDialog(
  document: PdfDocumentItem,
  onDismiss: () -> Unit,
  onOpenDocument: (() -> Unit)? = null,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(document.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DetailRow("Pages", "${document.pageCount}")
        DetailRow("Size", formatFileSize(document.fileSizeBytes))
        DetailRow("Folder", document.folderName)
        DetailRow("Security", if (document.isEncrypted) "Password protected" else "Standard PDF")
        DetailRow("Last opened", formatRelativeDate(document.lastOpenedAt))
        DetailRow("Last modified", formatRelativeDate(document.modifiedAt))
        DetailRow("Path", document.filePath)
      }
    },
    confirmButton = {
      if (onOpenDocument != null) {
        Button(
          onClick = {
            onDismiss()
            onOpenDocument()
          }
        ) {
          Text("Open PDF")
        }
      } else {
        TextButton(onClick = onDismiss) { Text("Close") }
      }
    },
    dismissButton =
      if (onOpenDocument != null) {
        { TextButton(onClick = onDismiss) { Text("Close") } }
      } else null,
  )
}

@Composable
private fun DetailRow(label: String, value: String) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Medium,
    )
  }
}
