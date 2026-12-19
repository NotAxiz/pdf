package com.example.ui.screens.tools

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.PdfDocumentItem
import java.io.File
import java.util.UUID

data class OrganizerPageSlot(
  val uid: String = UUID.randomUUID().toString(),
  val originalZeroBasedIndex: Int, // -1 = blank inserted page
  val rotationDegrees: Int = 0,
  val isSelected: Boolean = false,
  val labelOverride: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageOrganizerScreen(
  documentId: Long,
  onBack: () -> Unit,
  onOpenDocument: (Long) -> Unit,
  viewModel: ToolsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val haptics = LocalHapticFeedback.current
  val snackbarHostState = remember { SnackbarHostState() }

  val doc = state.documents.firstOrNull { it.id == documentId }
  val slots = remember { mutableStateListOf<OrganizerPageSlot>() }
  val replaceMap = remember { mutableStateMapOf<Int, Pair<File, Int>>() }
  var showSaveDialog by remember { mutableStateOf(false) }
  var replaceTargetPosition by remember { mutableStateOf<Int?>(null) }

  LaunchedEffect(doc?.id, doc?.pageCount) {
    if (doc != null && slots.isEmpty()) {
      for (i in 0 until doc.pageCount) {
        slots.add(OrganizerPageSlot(originalZeroBasedIndex = i))
      }
    }
  }

  LaunchedEffect(state.statusMessage) {
    state.statusMessage?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearMessage()
    }
  }

  val selectedIndices = slots.mapIndexedNotNull { index, slot -> if (slot.isSelected) index else null }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = {
          Column {
            Text("Organize Pages", style = MaterialTheme.typography.titleMedium)
            Text(
              text = "${slots.size} pages • Long-press to reorder",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(onClick = { slots.add(OrganizerPageSlot(originalZeroBasedIndex = -1)) }) {
            Icon(Icons.Rounded.Add, contentDescription = "Insert blank page")
          }
          IconButton(
            onClick = { showSaveDialog = true },
            enabled = slots.isNotEmpty() && doc != null,
          ) {
            Icon(Icons.Rounded.Save, contentDescription = "Save organized PDF")
          }
        },
      )
    },
    bottomBar = {
      if (selectedIndices.isNotEmpty()) {
        Surface(tonalElevation = 4.dp, shadowElevation = 6.dp) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            IconButton(
              onClick = {
                selectedIndices.forEach { idx ->
                  val cur = slots[idx]
                  slots[idx] = cur.copy(rotationDegrees = (cur.rotationDegrees + 90) % 360)
                }
              }
            ) {
              Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate selected")
            }
            IconButton(
              onClick = {
                selectedIndices.reversed().forEach { idx ->
                  slots.add(idx + 1, slots[idx].copy(uid = UUID.randomUUID().toString(), isSelected = false))
                }
              }
            ) {
              Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate selected")
            }
            if (selectedIndices.size == 1) {
              IconButton(onClick = { replaceTargetPosition = selectedIndices.first() }) {
                Icon(Icons.Rounded.FindReplace, contentDescription = "Replace page")
              }
            }
            IconButton(
              onClick = {
                if (doc != null) {
                  val origPages =
                    selectedIndices.mapNotNull { idx ->
                      slots[idx].originalZeroBasedIndex.takeIf { it >= 0 }
                    }
                  if (origPages.isNotEmpty()) {
                    viewModel.runExtractPages(
                      doc,
                      origPages.joinToString(",") { "${it + 1}" },
                      "${doc.title}_extracted",
                    )
                  }
                }
              }
            ) {
              Icon(Icons.Rounded.FileCopy, contentDescription = "Extract selected pages")
            }
            IconButton(
              onClick = {
                if (slots.size - selectedIndices.size >= 1) {
                  selectedIndices.reversed().forEach { idx -> slots.removeAt(idx) }
                }
              }
            ) {
              Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = "Delete selected",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
    },
  ) { innerPadding ->
    if (doc == null) {
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
        Text("Select a PDF document first.")
      }
    } else {
      var draggingIdx by remember { mutableIntStateOf(-1) }
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 112.dp),
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentPadding = PaddingValues(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        itemsIndexed(slots, key = { _, item -> item.uid }) { idx, slot ->
          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable {
                  slots[idx] = slot.copy(isSelected = !slot.isSelected)
                }
                .pointerInput(slot.uid) {
                  detectDragGesturesAfterLongPress(
                    onDragStart = {
                      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                      draggingIdx = idx
                    },
                    onDrag = { change, dragAmount ->
                      change.consume()
                      val current = draggingIdx
                      if (current in slots.indices) {
                        val target =
                          when {
                            dragAmount.x > 36f && current + 1 < slots.size -> current + 1
                            dragAmount.x < -36f && current - 1 >= 0 -> current - 1
                            dragAmount.y > 48f && current + 3 < slots.size -> current + 3
                            dragAmount.y < -48f && current - 3 >= 0 -> current - 3
                            else -> current
                          }
                        if (target != current) {
                          val moved = slots.removeAt(current)
                          slots.add(target, moved)
                          draggingIdx = target
                        }
                      }
                    },
                    onDragEnd = { draggingIdx = -1 },
                    onDragCancel = { draggingIdx = -1 },
                  )
                },
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border =
              BorderStroke(
                width = if (slot.isSelected) 2.dp else 1.dp,
                color =
                  if (slot.isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
              ),
          ) {
            Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .aspectRatio(0.75f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center,
              ) {
                if (slot.originalZeroBasedIndex < 0) {
                  Text(
                    text = slot.labelOverride ?: "Blank",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.Gray,
                  )
                } else {
                  OrganizerThumbnail(
                    filePath = doc.filePath,
                    pageIndex = slot.originalZeroBasedIndex,
                    rotation = slot.rotationDegrees,
                    renderer = { path, p -> viewModel.renderOrganizerThumbnail(path, p) },
                  )
                }
                Icon(
                  imageVector =
                    if (slot.isSelected) Icons.Rounded.CheckCircle
                    else Icons.Rounded.RadioButtonUnchecked,
                  contentDescription = "Select page ${idx + 1}",
                  tint =
                    if (slot.isSelected) MaterialTheme.colorScheme.primary
                    else Color.Gray.copy(alpha = 0.7f),
                  modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp),
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Page ${idx + 1}",
                  style = MaterialTheme.typography.labelSmall,
                )
                if (idx > 0) {
                  TextButton(
                    onClick = {
                      val moved = slots.removeAt(idx)
                      slots.add(idx - 1, moved)
                    },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                  ) {
                    Text("<", style = MaterialTheme.typography.labelSmall)
                  }
                }
                if (idx < slots.lastIndex) {
                  TextButton(
                    onClick = {
                      val moved = slots.removeAt(idx)
                      slots.add(idx + 1, moved)
                    },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                  ) {
                    Text(">", style = MaterialTheme.typography.labelSmall)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  replaceTargetPosition?.let { targetPos ->
    AlertDialog(
      onDismissRequest = { replaceTargetPosition = null },
      title = { Text("Replace Page ${targetPos + 1}") },
      text = {
        Column(modifier = Modifier.height(240.dp)) {
          Text("Choose a document whose first page will replace this page:", style = MaterialTheme.typography.bodySmall)
          Spacer(modifier = Modifier.height(8.dp))
          androidx.compose.foundation.lazy.LazyColumn {
            items(state.documents.size) { i ->
              val candidate = state.documents[i]
              ListItem(
                headlineContent = { Text(candidate.title) },
                supportingContent = { Text("${candidate.pageCount} pages") },
                modifier =
                  Modifier.clickable {
                    replaceMap[targetPos] = File(candidate.filePath) to 0
                    slots[targetPos] =
                      slots[targetPos].copy(
                        originalZeroBasedIndex = -1,
                        labelOverride = "From ${candidate.title.take(10)}",
                      )
                    replaceTargetPosition = null
                  },
              )
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { replaceTargetPosition = null }) { Text("Cancel") } },
    )
  }

  if (showSaveDialog && doc != null) {
    var outName by remember { mutableStateOf("${doc.title}_organized") }
    AlertDialog(
      onDismissRequest = { showSaveDialog = false },
      title = { Text("Save Organized PDF") },
      text = {
        OutlinedTextField(
          value = outName,
          onValueChange = { outName = it },
          label = { Text("Output file name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showSaveDialog = false
            val plan = slots.map { it.originalZeroBasedIndex to it.rotationDegrees }
            viewModel.saveOrganizedPages(doc, plan, replaceMap.toMap(), outName) { newId ->
              onOpenDocument(newId)
            }
          }
        ) {
          Text("Save & Open")
        }
      },
      dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun OrganizerThumbnail(
  filePath: String,
  pageIndex: Int,
  rotation: Int,
  renderer: suspend (String, Int) -> Bitmap?,
) {
  var bmp by remember(filePath, pageIndex) { mutableStateOf<Bitmap?>(null) }
  LaunchedEffect(filePath, pageIndex) { bmp = renderer(filePath, pageIndex) }

  val current = bmp
  if (current != null && !current.isRecycled) {
    Image(
      bitmap = current.asImageBitmap(),
      contentDescription = "Page ${pageIndex + 1}",
      modifier = Modifier.fillMaxSize().padding(2.dp),
      contentScale = ContentScale.Fit,
    )
  } else {
    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
  }
}
