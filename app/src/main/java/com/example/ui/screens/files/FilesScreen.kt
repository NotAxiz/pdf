package com.example.ui.screens.files

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.CopyAll
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.FileGroupBy
import com.example.domain.model.FolderDisplayStyle
import com.example.domain.model.OpenBehavior
import com.example.domain.model.PdfDocumentItem
import com.example.domain.model.SortBy
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.DocumentGridCard
import com.example.ui.components.DocumentListRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FileDetailsDialog
import com.example.ui.components.FolderPickerDialog
import com.example.ui.components.RenameDocumentDialog
import com.example.ui.components.StorageUsageBar
import com.example.ui.components.formatFileSize
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesScreen(
  onOpenDocument: (Long, Int) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: FilesViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  var showSortMenu by remember { mutableStateOf(false) }
  var actionDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var renameDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var copyDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var moveDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var detailsDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var deleteDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
  var showBatchDeleteConfirm by remember { mutableStateOf(false) }

  val isSelectionMode = state.selectedIds.isNotEmpty()
  if (isSelectionMode) {
    BackHandler { viewModel.clearSelection() }
  }
  val openDocumentByPreference: (PdfDocumentItem) -> Unit = { doc ->
    when (state.preferences.defaultOpenBehavior) {
      OpenBehavior.RESUME_LAST_PAGE -> onOpenDocument(doc.id, doc.lastReadPage)
      OpenBehavior.ALWAYS_FIRST_PAGE -> onOpenDocument(doc.id, 0)
      OpenBehavior.SHOW_DETAILS_FIRST -> detailsDoc = doc
    }
  }

  val importFileLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        viewModel.importFileUri(uri) { docId -> onOpenDocument(docId, 0) }
      }
    }

  val folderTreeLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
      if (uri != null) {
        viewModel.addAndBrowseSafFolder(uri)
      }
    }

  val legacyStorageLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      viewModel.checkPermissionAndSync()
    }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.checkPermissionAndSync()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val requestAllFilesAccess: () -> Unit = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val opened =
        runCatching {
          context.startActivity(
            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
              data = Uri.parse("package:${context.packageName}")
            }
          )
        }.isSuccess
      if (!opened) {
        runCatching {
          context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
      }
    } else {
      legacyStorageLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
  }

  LaunchedEffect(state.statusMessage) {
    state.statusMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessage()
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    floatingActionButton = {
      if (!isSelectionMode && state.sourceTab == FilesSourceTab.WORKSPACE) {
        FloatingActionButton(
          onClick = {
            importFileLauncher.launch(
              arrayOf(
                "application/pdf",
                "image/*",
                "text/plain",
                "text/html",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
              )
            )
          },
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.padding(bottom = 78.dp).testTag("files_import_fab"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Import file")
        }
      }
    },
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      // Header or Selection Action Bar
      if (isSelectionMode) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = viewModel::clearSelection) {
                Icon(Icons.Rounded.Close, contentDescription = "Exit selection")
              }
              Text(
                text = "${state.selectedIds.size} selected",
                style = MaterialTheme.typography.titleMedium,
              )
            }
            Row {
              IconButton(onClick = viewModel::selectAll) {
                Icon(Icons.Rounded.SelectAll, contentDescription = "Select all")
              }
              IconButton(
                onClick = { viewModel.mergeSelected { id -> onOpenDocument(id, 0) } }
              ) {
                Icon(Icons.Rounded.MergeType, contentDescription = "Merge selected")
              }
              IconButton(onClick = { viewModel.enqueueBatchWork("COMPRESS") }) {
                Icon(Icons.Rounded.Compress, contentDescription = "Batch compress")
              }
              IconButton(
                onClick = {
                  viewModel.shareSelectedIntent()?.let { intent ->
                    context.startActivity(Intent.createChooser(intent, "Share PDFs"))
                  }
                }
              ) {
                Icon(Icons.Rounded.Share, contentDescription = "Share selected")
              }
              IconButton(
                onClick = {
                  if (state.preferences.confirmBeforeDelete) showBatchDeleteConfirm = true
                  else viewModel.deleteSelected()
                }
              ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete selected")
              }
            }
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 16.dp, bottom = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "Files",
              style = MaterialTheme.typography.headlineLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                if (state.sourceTab == FilesSourceTab.DEVICE_PDFS) {
                  "${state.devicePdfs.size} PDFs on device"
                } else {
                  "${state.documents.size} documents"
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (state.sourceTab == FilesSourceTab.DEVICE_PDFS) {
              IconButton(
                onClick = viewModel::refreshDevicePdfs,
                modifier = Modifier.testTag("files_refresh_device_pdfs"),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh device PDFs")
              }
            }
            IconButton(onClick = { folderTreeLauncher.launch(null) }) {
              Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Browse device folder")
            }
            IconButton(onClick = { showSortMenu = true }) {
              Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort files")
            }
            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
              SortBy.entries.forEach { option ->
                DropdownMenuItem(
                  text = {
                    val arrow =
                      if (state.sortBy == option) {
                        if (state.sortAscending) " (Asc)" else " (Desc)"
                      } else ""
                    Text("${option.label}$arrow")
                  },
                  onClick = {
                    viewModel.setSort(option)
                    showSortMenu = false
                  },
                )
              }
            }
            if (state.sourceTab == FilesSourceTab.WORKSPACE) {
              IconButton(onClick = viewModel::toggleGridView) {
                Icon(
                  imageVector =
                    if (state.isGridView) Icons.AutoMirrored.Rounded.ViewList
                    else Icons.Rounded.GridView,
                  contentDescription = "Toggle layout",
                )
              }
            }
          }
        }
      }

      if (state.isBusy) {
        LinearProgressIndicator(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(CircleShape)
        )
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Segmented switch: Workspace vs All Device PDFs
        item {
          SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().testTag("files_source_tabs"),
          ) {
            SegmentedButton(
              selected = state.sourceTab == FilesSourceTab.WORKSPACE,
              onClick = { viewModel.selectSourceTab(FilesSourceTab.WORKSPACE) },
              shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
              modifier = Modifier.testTag("files_tab_workspace"),
            ) {
              Text("Workspace", maxLines = 1)
            }
            SegmentedButton(
              selected = state.sourceTab == FilesSourceTab.DEVICE_PDFS,
              onClick = { viewModel.selectSourceTab(FilesSourceTab.DEVICE_PDFS) },
              shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
              modifier = Modifier.testTag("files_tab_device"),
            ) {
              Text(
                if (state.devicePdfCount > 0) "Device PDFs (${state.devicePdfCount})"
                else "Device PDFs",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // Search box
        item {
          TextField(
            value = state.searchQuery,
            onValueChange = viewModel::onSearchChange,
            modifier = Modifier.fillMaxWidth().testTag("files_search_input"),
            placeholder = {
              Text(
                if (state.sourceTab == FilesSourceTab.DEVICE_PDFS) "Search all device PDFs"
                else "Search files"
              )
            },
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
                  Icon(Icons.Rounded.Close, contentDescription = "Clear filter")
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
          )
        }

        if (state.sourceTab == FilesSourceTab.DEVICE_PDFS) {
          // All Files Access prompt card when not granted
          if (!state.hasAllFilesAccess) {
            item {
              Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth().testTag("device_all_files_prompt"),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(40.dp)
                          .clip(CircleShape)
                          .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                      )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "Allow all files access",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                      Text(
                        text = "Find every PDF across Downloads, WhatsApp, Documents & more. Scans once and stays cached.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                      )
                    }
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    TextButton(onClick = { folderTreeLauncher.launch(null) }) {
                      Text(
                        "Pick folder",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                    }
                    Spacer(Modifier.width(6.dp))
                    Button(
                      onClick = requestAllFilesAccess,
                      modifier = Modifier.testTag("device_all_files_allow_btn"),
                    ) {
                      Text("Allow access")
                    }
                  }
                }
              }
            }
          }

          // Quiet cached index status line
          if (state.lastDeviceScanMs > 0L || state.isLoadingDevicePdfs) {
            item {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text =
                    when {
                      state.isLoadingDevicePdfs -> "Scanning storage..."
                      state.hasCompletedFullDeviceScan ->
                        "Cached · ${formatRelativeScanTime(state.lastDeviceScanMs)}"
                      else ->
                        "Partial index · ${formatRelativeScanTime(state.lastDeviceScanMs)}"
                    },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.isLoadingDevicePdfs) {
                  CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 1.8.dp)
                }
              }
            }
          }

          if (state.deviceFolders.size > 1) {
            item {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.deviceFolders, key = { it }) { folder ->
                  FilterChip(
                    selected = state.selectedDeviceFolder == folder,
                    onClick = { viewModel.selectDeviceFolder(folder) },
                    label = { Text(folder, maxLines = 1) },
                  )
                }
              }
            }
          }

          if (state.isLoadingDevicePdfs && state.devicePdfs.isEmpty()) {
            item {
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                  text = "Scanning device PDFs...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else if (state.devicePdfs.isEmpty()) {
            item {
              Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(36.dp),
                  )
                  Text(
                    text =
                      if (state.searchQuery.isNotBlank()) "No matching PDFs"
                      else "No PDFs found yet",
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text =
                      if (state.searchQuery.isNotBlank()) {
                        "Try a different name or folder filter."
                      } else {
                        "Pick a folder like Downloads or Documents to list all PDFs stored there."
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                      onClick = { folderTreeLauncher.launch(null) },
                      modifier = Modifier.testTag("device_pdfs_scan_folder_btn"),
                    ) {
                      Text("Add folder")
                    }
                    OutlinedButton(
                      onClick = { importFileLauncher.launch(arrayOf("application/pdf")) },
                    ) {
                      Text("Pick PDF")
                    }
                  }
                }
              }
            }
          } else {
            item {
              Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth().testTag("device_pdfs_list"),
              ) {
                Column {
                  state.devicePdfs.forEachIndexed { idx, entry ->
                    val dateLabel =
                      remember(entry.modifiedAtMs) {
                        if (entry.modifiedAtMs > 0L) {
                          SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                            .format(Date(entry.modifiedAtMs))
                        } else ""
                      }
                    val meta =
                      buildList {
                        add(entry.folderName)
                        if (entry.sizeBytes > 0L) add(formatFileSize(entry.sizeBytes))
                        if (dateLabel.isNotBlank()) add(dateLabel)
                      }.joinToString(" · ")

                      Row(
                        modifier =
                          Modifier.fillMaxWidth()
                            .clickable {
                              viewModel.importFileUri(entry.uri) { docId -> onOpenDocument(docId, 0) }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                      ) {
                        Box(
                          modifier =
                            Modifier.size(40.dp)
                              .clip(RoundedCornerShape(12.dp))
                              .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                          contentAlignment = Alignment.Center,
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                          )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text =
                              if (state.preferences.showFileExtensions) entry.displayName
                              else entry.title,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                      if (idx < state.devicePdfs.lastIndex) {
                        HorizontalDivider(
                          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                          modifier = Modifier.padding(start = 66.dp, end = 14.dp),
                        )
                      }
                  }
                }
              }
            }

            item {
              Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
              ) {
                TextButton(onClick = { folderTreeLauncher.launch(null) }) {
                  Icon(
                    imageVector = Icons.Rounded.CreateNewFolder,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Add another folder")
                }
              }
            }
          }
          return@LazyColumn
        }

        // Workspace folder chips / cards + SAF folders
        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.folders) { folder ->
              val selected = state.activeSafFolder == null && state.selectedFolder == folder
              if (state.preferences.folderDisplayStyle == FolderDisplayStyle.COMPACT_CARDS) {
                Surface(
                  onClick = { viewModel.selectFolder(folder) },
                  shape = MaterialTheme.shapes.medium,
                  color =
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                  border =
                    BorderStroke(
                      1.dp,
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    ),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(folder, style = MaterialTheme.typography.labelLarge)
                  }
                }
              } else {
                FilterChip(
                  selected = selected,
                  onClick = { viewModel.selectFolder(folder) },
                  label = { Text(folder) },
                )
              }
            }
            items(state.savedSafFolders) { saf ->
              FilterChip(
                selected = state.activeSafFolder?.uriString == saf.uriString,
                onClick = { viewModel.openSafFolder(saf) },
                leadingIcon = {
                  Icon(
                    Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = { Text(saf.displayName) },
              )
            }
          }
        }

        // Storage usage indicator
        item { StorageUsageBar(storage = state.storageUsage) }

        if (state.activeSafFolder != null) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Device folder: ${state.activeSafFolder?.displayName}",
                style = MaterialTheme.typography.titleSmall,
              )
              TextButton(onClick = { state.activeSafFolder?.let(viewModel::removeSafFolder) }) {
                Text("Remove shortcut")
              }
            }
          }
          if (state.safEntries.isEmpty()) {
            item {
              EmptyStateView(
                title = "No supported documents found",
                subtitle = "Select another folder or pick a PDF, image, TXT, HTML, or DOCX file directly.",
              )
            }
          } else {
            items(state.safEntries, key = { it.uri.toString() }) { entry ->
              Surface(
                modifier =
                  Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable {
                    viewModel.importFileUri(entry.uri) { id -> onOpenDocument(id, 0) }
                  },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    Icons.Rounded.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = entry.name,
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${formatFileSize(entry.sizeBytes)} • Tap to import & open",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Icon(Icons.Rounded.FileOpen, contentDescription = "Import")
                }
              }
            }
          }
        } else {
          if (state.documents.isEmpty()) {
            item {
              EmptyStateView(
                title = if (state.searchQuery.isNotBlank()) "No matching files" else "Folder is empty",
                subtitle =
                  if (state.searchQuery.isNotBlank())
                    "Try a different filename or switch folders."
                  else
                    "Tap + to import PDFs, images, text, HTML, or DOCX files into this folder.",
                isSearch = state.searchQuery.isNotBlank(),
              )
            }
          } else {
            val groupedDocs =
              when (state.preferences.groupFilesBy) {
                FileGroupBy.NONE -> listOf("" to state.documents)
                FileGroupBy.DATE -> {
                  val now = System.currentTimeMillis()
                  state.documents
                    .groupBy { doc ->
                      val ageDays = (now - doc.modifiedAt) / 86_400_000L
                      when {
                        ageDays < 1L -> "Today"
                        ageDays < 7L -> "This Week"
                        else -> "Earlier"
                      }
                    }
                    .toList()
                }
                FileGroupBy.TYPE ->
                  state.documents
                    .groupBy { doc ->
                      if (doc.isEncrypted) "Protected PDFs" else "Standard PDFs"
                    }
                    .toList()
                FileGroupBy.NAME ->
                  state.documents
                    .groupBy { doc ->
                      doc.title.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                    }
                    .toList()
              }

            groupedDocs.forEach { (header, groupList) ->
              if (header.isNotEmpty()) {
                item(key = "grp_$header") {
                  Text(
                    text = header,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                  )
                }
              }
              if (state.isGridView) {
                val cols = state.preferences.gridColumnCount.coerceIn(2, 4)
                val rows = groupList.chunked(cols)
                items(rows, key = { "fg_${header}_${it.first().id}" }) { rowDocs ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    rowDocs.forEach { doc ->
                      DocumentGridCard(
                        document = doc,
                        isSelectionMode = isSelectionMode,
                        isSelected = doc.id in state.selectedIds,
                        onClick = {
                          if (isSelectionMode) viewModel.toggleSelection(doc.id)
                          else openDocumentByPreference(doc)
                        },
                        onLongClick = { viewModel.toggleSelection(doc.id) },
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
                items(groupList, key = { "fl_${header}_${it.id}" }) { doc ->
                  DocumentListRow(
                    document = doc,
                    isSelectionMode = isSelectionMode,
                    isSelected = doc.id in state.selectedIds,
                    onClick = {
                      if (isSelectionMode) viewModel.toggleSelection(doc.id)
                      else openDocumentByPreference(doc)
                    },
                    onLongClick = { viewModel.toggleSelection(doc.id) },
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
          headlineContent = { Text("Share") },
          leadingContent = { Icon(Icons.Rounded.Share, contentDescription = null) },
          modifier =
            Modifier.clickable {
              context.startActivity(Intent.createChooser(viewModel.shareIntent(doc), "Share PDF"))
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

  if (showBatchDeleteConfirm) {
    DeleteConfirmDialog(
      itemLabel = "${state.selectedIds.size} selected documents",
      onDismiss = { showBatchDeleteConfirm = false },
      onConfirm = {
        viewModel.deleteSelected()
        showBatchDeleteConfirm = false
      },
    )
  }
}

private fun formatRelativeScanTime(scanMs: Long): String {
  if (scanMs <= 0L) return "Not scanned yet"
  val diffMin = ((System.currentTimeMillis() - scanMs) / 60_000L).coerceAtLeast(0L)
  return when {
    diffMin < 1L -> "Updated just now"
    diffMin < 60L -> "Updated ${diffMin}m ago"
    diffMin < 1_440L -> "Updated ${diffMin / 60L}h ago"
    else -> "Updated ${diffMin / 1_440L}d ago"
  }
}
