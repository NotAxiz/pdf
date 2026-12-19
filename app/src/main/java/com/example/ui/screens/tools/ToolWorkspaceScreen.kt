package com.example.ui.screens.tools

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.WorkInfo
import com.example.data.pdf.ImageExportFormat
import com.example.domain.model.CompressionPreset
import com.example.domain.model.ImageScaleMode
import com.example.domain.model.PageOrientation
import com.example.domain.model.PdfDocumentItem
import com.example.domain.model.PdfPageSize
import com.example.domain.model.PdfToolId
import com.example.ui.components.formatFileSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolWorkspaceScreen(
  toolId: PdfToolId,
  initialDocId: Long,
  onBack: () -> Unit,
  onOpenDocument: (Long) -> Unit,
  viewModel: ToolsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val prefs = state.preferences
  var autoOpenedResultId by remember(toolId) { mutableStateOf<Long?>(null) }

  DisposableEffect(toolId) {
    viewModel.resetTransientResults()
    onDispose { }
  }

  LaunchedEffect(state.statusMessage) {
    state.statusMessage?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearMessage()
    }
  }

  LaunchedEffect(state.resultDocument, prefs.autoOpenProcessedPdf) {
    val resultDoc = state.resultDocument
    if (resultDoc != null && prefs.autoOpenProcessedPdf && resultDoc.id != autoOpenedResultId) {
      autoOpenedResultId = resultDoc.id
      onOpenDocument(resultDoc.id)
    }
  }

  var selectedDoc by remember(state.documents, initialDocId) {
    mutableStateOf(
      state.documents.firstOrNull { it.id == initialDocId } ?: state.documents.firstOrNull()
    )
  }
  var secondDoc by remember(state.documents) {
    mutableStateOf(state.documents.getOrNull(1) ?: state.documents.firstOrNull())
  }
  val multiSelectedDocs = remember { mutableStateListOf<PdfDocumentItem>() }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = { Text(toolId.title, maxLines = 1) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = toolId.subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (state.isProcessing) {
        item {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(state.progressText ?: "Processing...", style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = viewModel::cancelCurrentJob) { Text("Cancel") }
              }
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
          }
        }
      }

      // Result Card whenever a PDF was produced
      state.resultDocument?.let { resultDoc ->
        item {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                  Text("Output ready", style = MaterialTheme.typography.labelLarge)
                }
                Text(resultDoc.title, style = MaterialTheme.typography.titleSmall)
                Text("${resultDoc.pageCount} pages • ${formatFileSize(resultDoc.fileSizeBytes)}", style = MaterialTheme.typography.bodySmall)
              }
              Button(onClick = { onOpenDocument(resultDoc.id) }) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Open")
              }
            }
          }
        }
      }

      // Tool-specific panels
      when (toolId) {
        PdfToolId.MERGE -> {
          item {
            var outName by remember(prefs.outputNamingPattern, prefs.fileNamePrefix) {
              mutableStateOf(viewModel.formatOutputName("Merged_${System.currentTimeMillis() % 10000}", "pdf", prefs))
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text("Select 2 or more PDFs in order (${multiSelectedDocs.size} selected):", style = MaterialTheme.typography.titleSmall)
              state.documents.forEach { doc ->
                val checked = multiSelectedDocs.any { it.id == doc.id }
                DocumentPickRow(doc, checked) {
                  if (checked) multiSelectedDocs.removeAll { it.id == doc.id }
                  else multiSelectedDocs.add(doc)
                }
              }
              OutlinedTextField(
                value = outName,
                onValueChange = { outName = it },
                label = { Text("Merged file name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              Button(
                onClick = { viewModel.runMerge(multiSelectedDocs.toList(), outName) },
                enabled = multiSelectedDocs.size >= 2 && !state.isProcessing,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Merge ${multiSelectedDocs.size} PDFs")
              }
            }
          }
        }

        PdfToolId.SPLIT -> {
          item {
            SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it }
          }
          selectedDoc?.let { doc ->
            item {
              var modeRange by remember { mutableStateOf(true) }
              var startP by remember { mutableStateOf("1") }
              var endP by remember { mutableStateOf(doc.pageCount.toString()) }
              var chunkSize by remember { mutableStateOf("2") }
              var outName by remember { mutableStateOf("${doc.title}_split") }
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  FilterChip(selected = modeRange, onClick = { modeRange = true }, label = { Text("Page range") })
                  FilterChip(selected = !modeRange, onClick = { modeRange = false }, label = { Text("Every N pages") })
                }
                if (modeRange) {
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startP, onValueChange = { startP = it }, label = { Text("From") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endP, onValueChange = { endP = it }, label = { Text("To (max ${doc.pageCount})") }, modifier = Modifier.weight(1f))
                  }
                  OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Output name") }, modifier = Modifier.fillMaxWidth())
                  Button(
                    onClick = {
                      viewModel.runSplitRange(doc, startP.toIntOrNull() ?: 1, endP.toIntOrNull() ?: doc.pageCount, outName)
                    },
                    enabled = !state.isProcessing,
                    modifier = Modifier.fillMaxWidth(),
                  ) { Text("Split Range") }
                } else {
                  OutlinedTextField(value = chunkSize, onValueChange = { chunkSize = it }, label = { Text("Pages per split file") }, modifier = Modifier.fillMaxWidth())
                  Button(
                    onClick = { viewModel.runSplitEveryN(doc, chunkSize.toIntOrNull() ?: 1) },
                    enabled = !state.isProcessing,
                    modifier = Modifier.fillMaxWidth(),
                  ) { Text("Split into Chunks") }
                }
              }
            }
          }
        }

        PdfToolId.EXTRACT_PAGES -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              var pagesSpec by remember { mutableStateOf("1") }
              var outName by remember { mutableStateOf("${doc.title}_extracted") }
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = pagesSpec, onValueChange = { pagesSpec = it }, label = { Text("Pages (e.g., 1, 3, 5-7)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Output name") }, modifier = Modifier.fillMaxWidth())
                Button(
                  onClick = { viewModel.runExtractPages(doc, pagesSpec, outName) },
                  enabled = !state.isProcessing,
                  modifier = Modifier.fillMaxWidth(),
                ) { Text("Extract Pages") }
              }
            }
          }
        }

        PdfToolId.ROTATE -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              var deg by remember { mutableIntStateOf(90) }
              var pagesSpec by remember { mutableStateOf("") }
              var outName by remember { mutableStateOf("${doc.title}_rotated") }
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  listOf(90, 180, 270).forEach { d ->
                    FilterChip(selected = deg == d, onClick = { deg = d }, label = { Text("${d}°") })
                  }
                }
                OutlinedTextField(value = pagesSpec, onValueChange = { pagesSpec = it }, label = { Text("Pages (blank = all ${doc.pageCount} pages)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Output name") }, modifier = Modifier.fillMaxWidth())
                Button(
                  onClick = { viewModel.runRotate(doc, deg, pagesSpec, outName) },
                  enabled = !state.isProcessing,
                  modifier = Modifier.fillMaxWidth(),
                ) { Text("Rotate PDF") }
              }
            }
          }
        }

        PdfToolId.CROP -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              var left by remember { mutableFloatStateOf(0.05f) }
              var top by remember { mutableFloatStateOf(0.05f) }
              var right by remember { mutableFloatStateOf(0.05f) }
              var bottom by remember { mutableFloatStateOf(0.05f) }
              var outName by remember { mutableStateOf("${doc.title}_cropped") }
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Left trim: ${(left * 100).toInt()}%")
                Slider(value = left, onValueChange = { left = it }, valueRange = 0f..0.3f)
                Text("Top trim: ${(top * 100).toInt()}%")
                Slider(value = top, onValueChange = { top = it }, valueRange = 0f..0.3f)
                Text("Right trim: ${(right * 100).toInt()}%")
                Slider(value = right, onValueChange = { right = it }, valueRange = 0f..0.3f)
                Text("Bottom trim: ${(bottom * 100).toInt()}%")
                Slider(value = bottom, onValueChange = { bottom = it }, valueRange = 0f..0.3f)
                OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Output name") }, modifier = Modifier.fillMaxWidth())
                Button(
                  onClick = { viewModel.runCrop(doc, left, top, right, bottom, outName) },
                  enabled = !state.isProcessing,
                  modifier = Modifier.fillMaxWidth(),
                ) { Text("Apply Crop") }
              }
            }
          }
        }

        PdfToolId.CREATE_BLANK -> {
          item {
            var title by remember(prefs.fileNamePrefix) { mutableStateOf("${prefs.fileNamePrefix}Blank_Document") }
            var count by remember { mutableStateOf("4") }
            var size by remember(prefs.defaultPageSize) {
              mutableStateOf(
                prefs.defaultPageSize.takeIf { it != PdfPageSize.FIT_IMAGE } ?: PdfPageSize.A4
              )
            }
            var landscape by remember(prefs.defaultOrientation) {
              mutableStateOf(prefs.defaultOrientation == PageOrientation.LANDSCAPE)
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
              OutlinedTextField(value = count, onValueChange = { count = it }, label = { Text("Page count") }, modifier = Modifier.fillMaxWidth())
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(PdfPageSize.A4, PdfPageSize.LETTER, PdfPageSize.LEGAL).forEach { s ->
                  FilterChip(selected = size == s, onClick = { size = s }, label = { Text(s.name) })
                }
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !landscape, onClick = { landscape = false }, label = { Text("Portrait") })
                FilterChip(selected = landscape, onClick = { landscape = true }, label = { Text("Landscape") })
              }
              Button(
                onClick = { viewModel.runCreateBlank(title, count.toIntOrNull() ?: 1, size, landscape) },
                modifier = Modifier.fillMaxWidth(),
              ) { Text("Create Blank PDF") }
            }
          }
        }

        PdfToolId.COMPRESS -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              var preset by remember(doc.id, prefs.defaultCompressionPreset) {
                mutableStateOf(prefs.defaultCompressionPreset)
              }
              var grayscale by remember { mutableStateOf(false) }
              var stripMeta by remember(doc.id, prefs.defaultCompressionPreset) {
                mutableStateOf(prefs.defaultCompressionPreset.stripMetadata)
              }
              var outName by remember(doc.id, prefs.outputNamingPattern, prefs.fileNamePrefix) {
                mutableStateOf(viewModel.formatOutputName(doc.title, "compressed", prefs))
              }
              var overwrite by remember(doc.id, prefs.preserveOriginals) {
                mutableStateOf(false)
              }
              var showOverwriteConfirm by remember { mutableStateOf(false) }

              if (showOverwriteConfirm) {
                androidx.compose.material3.AlertDialog(
                  onDismissRequest = { showOverwriteConfirm = false },
                  title = { Text("Replace original PDF?") },
                  text = { Text("\"${doc.title}\" will be permanently overwritten with the compressed file.") },
                  confirmButton = {
                    Button(
                      onClick = {
                        showOverwriteConfirm = false
                        viewModel.commitCompression(doc, outName, true)
                      }
                    ) { Text("Replace") }
                  },
                  dismissButton = {
                    TextButton(onClick = { showOverwriteConfirm = false }) { Text("Cancel") }
                  },
                )
              }

              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Compression Preset:", style = MaterialTheme.typography.titleSmall)
                CompressionPreset.entries.forEach { p ->
                  Surface(
                    modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable {
                      preset = p
                      stripMeta = p.stripMetadata
                    },
                    shape = MaterialTheme.shapes.small,
                    color = if (preset == p) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (preset == p) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                  ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                      Text(p.label, style = MaterialTheme.typography.titleSmall)
                      Text(p.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Text("Convert pages to grayscale")
                  Switch(checked = grayscale, onCheckedChange = { grayscale = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Text("Strip unnecessary metadata")
                  Switch(checked = stripMeta, onCheckedChange = { stripMeta = it })
                }
                Button(
                  onClick = { viewModel.runCompressionPreview(doc, preset, grayscale, stripMeta) },
                  enabled = !state.isProcessing,
                  modifier = Modifier.fillMaxWidth(),
                ) { Text("Calculate & Preview Size") }

                state.compressionPreview?.let { preview ->
                  val savedPct =
                    if (preview.originalBytes > 0) {
                      (((preview.originalBytes - preview.resultingBytes).toFloat() / preview.originalBytes) * 100f).toInt()
                    } else 0
                  Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                      Text("Size Comparison", style = MaterialTheme.typography.titleSmall)
                      Text("Original: ${formatFileSize(preview.originalBytes)} -> Resulting: ${formatFileSize(preview.resultingBytes)} (${savedPct}% change)")
                      if (!overwrite || prefs.preserveOriginals) {
                        OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Output name") }, modifier = Modifier.fillMaxWidth())
                      }
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !overwrite || prefs.preserveOriginals, onClick = { overwrite = false }, label = { Text("Save as copy") })
                        FilterChip(
                          selected = overwrite && !prefs.preserveOriginals,
                          enabled = !prefs.preserveOriginals,
                          onClick = { overwrite = true },
                          label = { Text("Replace original") },
                        )
                      }
                      if (prefs.preserveOriginals) {
                        Text(
                          "Originals protected by Settings -> PDF Processing.",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Button(
                        onClick = {
                          val willOverwrite = overwrite && !prefs.preserveOriginals
                          if (willOverwrite && prefs.confirmBeforeOverwrite) {
                            showOverwriteConfirm = true
                          } else {
                            viewModel.commitCompression(doc, outName, willOverwrite)
                          }
                        },
                        modifier = Modifier.fillMaxWidth(),
                      ) { Text("Save Compressed PDF") }
                    }
                  }
                }
              }
            }
          }
        }

        PdfToolId.REPAIR -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              var outName by remember { mutableStateOf("${doc.title}_repaired") }
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Repaired file name") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { viewModel.runRepair(doc, outName) }, enabled = !state.isProcessing, modifier = Modifier.fillMaxWidth()) {
                  Text("Repair & Rebuild PDF")
                }
              }
            }
          }
        }

        PdfToolId.FLATTEN -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              var outName by remember { mutableStateOf("${doc.title}_flattened") }
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Flattened file name") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { viewModel.runFlatten(doc, outName) }, enabled = !state.isProcessing, modifier = Modifier.fillMaxWidth()) {
                  Text("Flatten PDF")
                }
              }
            }
          }
        }

        PdfToolId.COMPARE -> {
          item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text("First PDF:", style = MaterialTheme.typography.titleSmall)
              SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it }
              Text("Second PDF:", style = MaterialTheme.typography.titleSmall)
              SingleDocPicker(state.documents, secondDoc) { secondDoc = it }
              Button(
                onClick = {
                  val a = selectedDoc
                  val b = secondDoc
                  if (a != null && b != null) viewModel.runCompare(a, b)
                },
                enabled = selectedDoc != null && secondDoc != null && !state.isProcessing,
                modifier = Modifier.fillMaxWidth(),
              ) { Text("Compare Documents") }
            }
          }
          state.comparisonResult?.let { cmp ->
            item {
              Text(
                "Pages: ${cmp.doc1Pages} vs ${cmp.doc2Pages}",
                style = MaterialTheme.typography.titleSmall,
              )
            }
            items(cmp.pageDiffs) { diff ->
              Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Text(
                    text = "Page ${diff.pageNumber} — ${if (diff.identical) "Match" else "Changed"}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (diff.identical) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                  )
                  Text(diff.summary, style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }
        }

        PdfToolId.IMAGES_TO_PDF -> {
          item {
            val imageUris = remember { mutableStateListOf<Uri>() }
            var pageSize by remember(prefs.defaultPageSize) { mutableStateOf(prefs.defaultPageSize) }
            var orientation by remember(prefs.defaultOrientation) { mutableStateOf(prefs.defaultOrientation) }
            var marginPt by remember(prefs.defaultMarginPt) { mutableFloatStateOf(prefs.defaultMarginPt) }
            var quality by remember(prefs.defaultImageQuality) { mutableFloatStateOf(prefs.defaultImageQuality.toFloat()) }
            var perPage by remember { mutableIntStateOf(1) }
            var scaleMode by remember(prefs.defaultImageScaleMode) { mutableStateOf(prefs.defaultImageScaleMode) }
            var outName by remember(prefs.outputNamingPattern, prefs.fileNamePrefix) {
              mutableStateOf(viewModel.formatOutputName("Images_${System.currentTimeMillis() % 10000}", "pdf", prefs))
            }

            val picker =
              rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
                imageUris.addAll(uris)
              }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Select JPG / PNG / WebP Images (${imageUris.size})")
              }
              if (imageUris.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Text("${imageUris.size} images queued")
                  TextButton(onClick = { imageUris.clear() }) { Text("Clear") }
                }
              }
              Text("Page Size", style = MaterialTheme.typography.labelLarge)
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PdfPageSize.entries.forEach { s ->
                  FilterChip(selected = pageSize == s, onClick = { pageSize = s }, label = { Text(s.name) })
                }
              }
              Text("Orientation", style = MaterialTheme.typography.labelLarge)
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PageOrientation.entries.forEach { o ->
                  FilterChip(selected = orientation == o, onClick = { orientation = o }, label = { Text(o.label) })
                }
              }
              Text("Images per page", style = MaterialTheme.typography.labelLarge)
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 2, 4).forEach { n ->
                  FilterChip(selected = perPage == n, onClick = { perPage = n }, label = { Text("$n / page") })
                }
              }
              Text("Scaling", style = MaterialTheme.typography.labelLarge)
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ImageScaleMode.entries.forEach { m ->
                  FilterChip(selected = scaleMode == m, onClick = { scaleMode = m }, label = { Text(m.label) })
                }
              }
              Text("Margin: ${marginPt.toInt()} pt | Quality: ${quality.toInt()}%")
              Slider(value = marginPt, onValueChange = { marginPt = it }, valueRange = 0f..64f)
              Slider(value = quality, onValueChange = { quality = it }, valueRange = 40f..98f)
              OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Output PDF name") }, modifier = Modifier.fillMaxWidth())
              Button(
                onClick = {
                  viewModel.runImagesToPdf(
                    imageUris.toList(),
                    pageSize,
                    orientation,
                    marginPt,
                    quality.toInt(),
                    perPage,
                    scaleMode,
                    outName,
                  )
                },
                enabled = imageUris.isNotEmpty() && !state.isProcessing,
                modifier = Modifier.fillMaxWidth(),
              ) { Text("Create PDF from Images") }
            }
          }
        }

        PdfToolId.PDF_TO_IMAGES -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              var format by remember(prefs.defaultImageExportExt) {
                mutableStateOf(
                  ImageExportFormat.entries.firstOrNull {
                    it.name.equals(prefs.defaultImageExportExt, ignoreCase = true)
                  } ?: ImageExportFormat.PNG
                )
              }
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  ImageExportFormat.entries.forEach { f ->
                    FilterChip(selected = format == f, onClick = { format = f }, label = { Text(f.name) })
                  }
                }
                Button(onClick = { viewModel.runPdfToImages(doc, format) }, enabled = !state.isProcessing, modifier = Modifier.fillMaxWidth()) {
                  Text("Export ${doc.pageCount} Pages as ${format.name}")
                }
              }
            }
          }
        }

        PdfToolId.TEXT_TO_PDF -> {
          item {
            var text by remember { mutableStateOf("") }
            var title by remember { mutableStateOf("Notes_${System.currentTimeMillis() % 10000}") }
            var size by remember { mutableStateOf(PdfPageSize.A4) }
            val txtLauncher =
              rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) viewModel.readTextFromUri(uri) { text = it }
              }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(onClick = { txtLauncher.launch(arrayOf("text/plain", "text/*")) }, modifier = Modifier.fillMaxWidth()) {
                Text("Load .txt / .md file")
              }
              OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("PDF title") }, modifier = Modifier.fillMaxWidth())
              OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Plain text content") }, minLines = 5, modifier = Modifier.fillMaxWidth())
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(PdfPageSize.A4, PdfPageSize.LETTER).forEach { s ->
                  FilterChip(selected = size == s, onClick = { size = s }, label = { Text(s.name) })
                }
              }
              Button(onClick = { viewModel.runTextToPdf(text, title, size) }, enabled = text.isNotBlank() && !state.isProcessing, modifier = Modifier.fillMaxWidth()) {
                Text("Convert Text to PDF")
              }
            }
          }
        }

        PdfToolId.HTML_TO_PDF -> {
          item {
            var html by remember { mutableStateOf("<h1>Document Title</h1><p>Enter or import HTML content to render into PDF pages.</p>") }
            var title by remember { mutableStateOf("WebPage_${System.currentTimeMillis() % 10000}") }
            val htmlLauncher =
              rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) viewModel.readTextFromUri(uri) { html = it }
              }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(onClick = { htmlLauncher.launch(arrayOf("text/html", "text/*")) }, modifier = Modifier.fillMaxWidth()) {
                Text("Load .html file")
              }
              OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("PDF title") }, modifier = Modifier.fillMaxWidth())
              OutlinedTextField(value = html, onValueChange = { html = it }, label = { Text("HTML markup") }, minLines = 5, modifier = Modifier.fillMaxWidth())
              Button(onClick = { viewModel.runHtmlToPdf(html, title) }, enabled = html.isNotBlank() && !state.isProcessing, modifier = Modifier.fillMaxWidth()) {
                Text("Convert HTML to PDF")
              }
            }
          }
        }

        PdfToolId.PDF_TO_TEXT -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              Button(onClick = { viewModel.runPdfToText(doc) }, enabled = !state.isProcessing, modifier = Modifier.fillMaxWidth()) {
                Text("Extract Full Document Text")
              }
            }
          }
          state.extractedTextResult?.let { txt ->
            item {
              Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Text(txt.ifBlank { "No embedded text found (run OCR for scanned PDFs)." }, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        }

        PdfToolId.PDF_TO_DOCX -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  "Note: Generates an editable OpenXML .docx containing extracted text paragraphs. Complex multi-column layouts or vector graphics require an external Office layout engine.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = { viewModel.runPdfToDocx(doc) }, enabled = !state.isProcessing, modifier = Modifier.fillMaxWidth()) {
                  Text("Export to .DOCX")
                }
              }
            }
          }
        }

        PdfToolId.EXTRACT_IMAGES -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              Button(onClick = { viewModel.runExtractImages(doc) }, enabled = !state.isProcessing, modifier = Modifier.fillMaxWidth()) {
                Text("Extract Embedded Images")
              }
            }
          }
        }

        PdfToolId.OCR_PDF -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              var outName by remember { mutableStateOf("${doc.title}_searchable") }
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Searchable PDF name") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { viewModel.runOcrSearchablePdf(doc, outName) }, enabled = !state.isProcessing, modifier = Modifier.fillMaxWidth()) {
                  Text("Run On-Device OCR (${doc.pageCount} pages)")
                }
              }
            }
          }
        }

        PdfToolId.PROTECT -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              var userPass by remember { mutableStateOf("") }
              var ownerPass by remember { mutableStateOf("") }
              var allowPrint by remember { mutableStateOf(true) }
              var allowCopy by remember { mutableStateOf(false) }
              var allowEdit by remember { mutableStateOf(false) }
              var outName by remember { mutableStateOf("${doc.title}_protected") }
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = userPass, onValueChange = { userPass = it }, label = { Text("Open password (User)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ownerPass, onValueChange = { ownerPass = it }, label = { Text("Permissions password (Owner)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Text("Allow printing")
                  Switch(checked = allowPrint, onCheckedChange = { allowPrint = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Text("Allow copying text & images")
                  Switch(checked = allowCopy, onCheckedChange = { allowCopy = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Text("Allow editing & annotations")
                  Switch(checked = allowEdit, onCheckedChange = { allowEdit = it })
                }
                OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Output name") }, modifier = Modifier.fillMaxWidth())
                Button(
                  onClick = { viewModel.runProtect(doc, userPass, ownerPass, allowPrint, allowCopy, allowEdit, outName) },
                  enabled = (userPass.isNotBlank() || ownerPass.isNotBlank()) && !state.isProcessing,
                  modifier = Modifier.fillMaxWidth(),
                ) { Text("Encrypt with AES-128") }
              }
            }
          }
        }

        PdfToolId.UNLOCK -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              var pass by remember { mutableStateOf("") }
              var outName by remember { mutableStateOf("${doc.title}_unlocked") }
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Authorization required: enter the valid document password to remove encryption.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Current password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Output name") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { viewModel.runUnlock(doc, pass, outName) }, enabled = pass.isNotBlank() && !state.isProcessing, modifier = Modifier.fillMaxWidth()) {
                  Text("Decrypt & Remove Password")
                }
              }
            }
          }
        }

        PdfToolId.REDACT -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                  Text(
                    "Permanent Redaction: Visual black bars alone do not protect sensitive text. FolioPDF permanently burns redacted regions into flattened page pixels so underlying text cannot be copied or extracted.",
                    style = MaterialTheme.typography.bodySmall,
                  )
                }
              }
            }
            item {
              Button(onClick = { onOpenDocument(doc.id) }, modifier = Modifier.fillMaxWidth()) {
                Text("Open in Editor & Select Redact Tool")
              }
            }
          }
        }

        PdfToolId.WATERMARK -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              var addMode by remember { mutableStateOf(true) }
              var text by remember { mutableStateOf("CONFIDENTIAL") }
              var opacity by remember { mutableFloatStateOf(0.22f) }
              var outName by remember { mutableStateOf("${doc.title}_watermarked") }
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  FilterChip(selected = addMode, onClick = { addMode = true }, label = { Text("Add Watermark") })
                  FilterChip(selected = !addMode, onClick = { addMode = false }, label = { Text("Remove Watermark") })
                }
                if (addMode) {
                  OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Watermark text") }, modifier = Modifier.fillMaxWidth())
                  Text("Opacity: ${(opacity * 100).toInt()}%")
                  Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.08f..0.7f)
                  OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Output name") }, modifier = Modifier.fillMaxWidth())
                  Button(onClick = { viewModel.runAddWatermark(doc, text, opacity, 52f, outName) }, enabled = text.isNotBlank() && !state.isProcessing, modifier = Modifier.fillMaxWidth()) {
                    Text("Apply Watermark")
                  }
                } else {
                  Text(
                    "Removes marked watermark streams (such as FolioPDF watermarks or Artifact-tagged watermarks). Watermarks baked into flattened images cannot be stripped automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Output name") }, modifier = Modifier.fillMaxWidth())
                  Button(onClick = { viewModel.runRemoveWatermark(doc, outName) }, enabled = !state.isProcessing, modifier = Modifier.fillMaxWidth()) {
                    Text("Attempt Supported Watermark Removal")
                  }
                }
              }
            }
          }
        }

        PdfToolId.REMOVE_METADATA -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              var outName by remember { mutableStateOf("${doc.title}_clean") }
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Output name") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { viewModel.runRemoveMetadata(doc, outName) }, enabled = !state.isProcessing, modifier = Modifier.fillMaxWidth()) {
                  Text("Strip All Metadata & XMP")
                }
              }
            }
          }
        }

        PdfToolId.PAGE_NUMBERS -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              var addNumbers by remember { mutableStateOf(true) }
              var header by remember { mutableStateOf("") }
              var footer by remember { mutableStateOf("") }
              var outName by remember { mutableStateOf("${doc.title}_numbered") }
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Text("Include page numbers (Page X of Y)")
                  Switch(checked = addNumbers, onCheckedChange = { addNumbers = it })
                }
                OutlinedTextField(value = header, onValueChange = { header = it }, label = { Text("Header text (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = footer, onValueChange = { footer = it }, label = { Text("Footer text (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = outName, onValueChange = { outName = it }, label = { Text("Output name") }, modifier = Modifier.fillMaxWidth())
                Button(
                  onClick = { viewModel.runPageNumbersAndHeaders(doc, addNumbers, header, footer, outName) },
                  enabled = (addNumbers || header.isNotBlank() || footer.isNotBlank()) && !state.isProcessing,
                  modifier = Modifier.fillMaxWidth(),
                ) { Text("Apply Page Numbers & Headers") }
              }
            }
          }
        }

        PdfToolId.BATCH_PROCESS -> {
          item {
            var mode by remember { mutableStateOf("COMPRESS") }
            var batchPreset by remember(prefs.defaultCompressionPreset) {
              mutableStateOf(prefs.defaultCompressionPreset)
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = mode == "COMPRESS", onClick = { mode = "COMPRESS" }, label = { Text("Batch Compress") })
                FilterChip(selected = mode == "OCR", onClick = { mode = "OCR" }, label = { Text("Batch OCR") })
              }
              if (mode == "COMPRESS") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  CompressionPreset.entries.forEach { presetOption ->
                    FilterChip(
                      selected = batchPreset == presetOption,
                      onClick = { batchPreset = presetOption },
                      label = { Text(presetOption.label.substringBefore(" ")) },
                    )
                  }
                }
              }
              state.documents.forEach { doc ->
                val checked = multiSelectedDocs.any { it.id == doc.id }
                DocumentPickRow(doc, checked) {
                  if (checked) multiSelectedDocs.removeAll { it.id == doc.id }
                  else multiSelectedDocs.add(doc)
                }
              }
              Button(
                onClick = { viewModel.enqueueBatch(mode, multiSelectedDocs.toList(), batchPreset) },
                enabled = multiSelectedDocs.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
              ) { Text("Start Background Job (${multiSelectedDocs.size} PDFs)") }

              state.batchWorkInfo?.let { info ->
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Job state: ${info.state.name}", style = MaterialTheme.typography.titleSmall)
                    if (info.state == WorkInfo.State.RUNNING) {
                      LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                      TextButton(onClick = viewModel::cancelBatchWork) { Text("Cancel Job") }
                    }
                  }
                }
              }
            }
          }
        }

        PdfToolId.ORGANIZE -> {
          item { SingleDocPicker(state.documents, selectedDoc) { selectedDoc = it } }
          selectedDoc?.let { doc ->
            item {
              Button(
                onClick = { onOpenDocument(doc.id) },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Open Page Organizer (${doc.pageCount} pages)")
              }
            }
          }
        }

        else -> Unit
      }

      // Exported files list (images, txt, docx)
      if (state.exportedFiles.isNotEmpty()) {
        item { Text("Exported Files (${state.exportedFiles.size})", style = MaterialTheme.typography.titleSmall) }
        items(state.exportedFiles) { file ->
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(file.name, style = MaterialTheme.typography.titleSmall)
                Text(formatFileSize(file.length()), style = MaterialTheme.typography.bodySmall)
              }
              IconButton(
                onClick = {
                  context.startActivity(
                    Intent.createChooser(viewModel.shareExportedFile(file), "Share exported file")
                  )
                }
              ) {
                Icon(Icons.Rounded.Share, contentDescription = "Share ${file.name}")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SingleDocPicker(
  documents: List<PdfDocumentItem>,
  selected: PdfDocumentItem?,
  onSelect: (PdfDocumentItem) -> Unit,
) {
  if (documents.isEmpty()) {
    Text(
      "No PDFs in workspace yet. Import or create a PDF first.",
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    return
  }
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text("Source PDF:", style = MaterialTheme.typography.titleSmall)
    documents.take(8).forEach { doc ->
      val isSel = doc.id == selected?.id
      Surface(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { onSelect(doc) },
        shape = MaterialTheme.shapes.small,
        color =
          if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
          else MaterialTheme.colorScheme.surfaceContainerLow,
        border =
          BorderStroke(
            1.dp,
            if (isSel) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
          ),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(doc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(
              "${doc.pageCount} pages • ${formatFileSize(doc.fileSizeBytes)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (isSel) Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
        }
      }
    }
  }
}

@Composable
private fun DocumentPickRow(
  doc: PdfDocumentItem,
  checked: Boolean,
  onToggle: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable(onClick = onToggle),
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
  ) {
    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
      Checkbox(checked = checked, onCheckedChange = { onToggle() })
      Column(modifier = Modifier.weight(1f)) {
        Text(doc.title, style = MaterialTheme.typography.titleSmall)
        Text("${doc.pageCount} pages • ${formatFileSize(doc.fileSizeBytes)}", style = MaterialTheme.typography.bodySmall)
      }
    }
  }
}
