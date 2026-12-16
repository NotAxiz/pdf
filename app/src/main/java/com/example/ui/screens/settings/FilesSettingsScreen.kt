package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppPreferences
import com.example.domain.model.FileGroupBy
import com.example.domain.model.FileViewMode
import com.example.domain.model.FolderDisplayStyle
import com.example.domain.model.OpenBehavior
import com.example.domain.model.SortBy
import com.example.domain.model.ThumbnailSizePref
import com.example.ui.components.FolderPickerDialog

@Composable
fun FilesSettingsContent(
  prefs: AppPreferences,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  var showFolderDialog by remember { mutableStateOf(false) }
  var showPrefixDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item { FileManagerLivePreviewCard(prefs = prefs) }

    item {
      PreferenceGroup(
        title = "Layout & Thumbnails",
        subtitle = "Configure browser density, columns & folder layout",
        icon = Icons.Rounded.GridView,
      ) {
        PreferenceChipGroup(
          title = "Default file view",
          options = FileViewMode.entries,
          selected = prefs.defaultFileView,
          labelFor = { it.label },
          onSelect = viewModel::setDefaultFileView,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Grid column count",
          options = listOf(2, 3, 4),
          selected = prefs.gridColumnCount,
          labelFor = { "$it Columns" },
          onSelect = viewModel::setGridColumnCount,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "File thumbnail size",
          options = ThumbnailSizePref.entries,
          selected = prefs.thumbnailSize,
          labelFor = { it.label },
          onSelect = viewModel::setThumbnailSize,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Folder display style",
          options = FolderDisplayStyle.entries,
          selected = prefs.folderDisplayStyle,
          labelFor = { it.label },
          onSelect = viewModel::setFolderDisplayStyle,
        )
      }
    }

    item {
      PreferenceGroup(
        title = "Sorting & Grouping",
        subtitle = "Control default sort order and document grouping headers",
        icon = Icons.Rounded.SortByAlpha,
      ) {
        PreferenceChipGroup(
          title = "Default sort method",
          options = SortBy.entries,
          selected = prefs.defaultSortBy,
          labelFor = { it.label },
          onSelect = viewModel::setDefaultSortBy,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Sort direction",
          options = listOf(true, false),
          selected = prefs.defaultSortAscending,
          labelFor = { if (it) "Ascending (A-Z / Oldest)" else "Descending (Z-A / Newest)" },
          onSelect = viewModel::setDefaultSortAscending,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Group files by",
          options = FileGroupBy.entries,
          selected = prefs.groupFilesBy,
          labelFor = { it.label },
          onSelect = viewModel::setGroupFilesBy,
        )
      }
    }

    item {
      PreferenceGroup(
        title = "Metadata Visibility",
        subtitle = "Decide what file details appear in lists and grids",
        icon = Icons.Rounded.Visibility,
      ) {
        PreferenceSwitchRow(
          title = "Show file extensions",
          subtitle = "Display .pdf suffix after document names",
          checked = prefs.showFileExtensions,
          onCheckedChange = viewModel::setShowFileExtensions,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Show hidden dot-files",
          subtitle = "Include files starting with '.' when scanning authorized folders",
          checked = prefs.showHiddenFiles,
          onCheckedChange = viewModel::setShowHiddenFiles,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Show file sizes",
          subtitle = "Display document size in KB or MB",
          checked = prefs.showFileSizes,
          onCheckedChange = viewModel::setShowFileSizes,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Show modification dates",
          subtitle = "Display last modified timestamp on document cards",
          checked = prefs.showModificationDates,
          onCheckedChange = viewModel::setShowModificationDates,
        )
      }
    }

    item {
      PreferenceGroup(
        title = "Storage Defaults & Opening Behavior",
        subtitle = "Workspace folders, prefixes, history depth & deletion safety",
        icon = Icons.Rounded.CreateNewFolder,
      ) {
        PreferenceActionRow(
          title = "Default save folder",
          subtitle = "New scans, exports, and imported PDFs go here",
          trailingBadge = prefs.defaultSaveFolderName,
          onClick = { showFolderDialog = true },
        )
        GroupDivider()
        PreferenceActionRow(
          title = "File naming prefix",
          subtitle = "Used when generating prefixed outputs",
          trailingBadge = prefs.fileNamePrefix,
          onClick = { showPrefixDialog = true },
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Recent files limit",
          options = listOf(10, 20, 35, 50),
          selected = prefs.recentFilesLimit,
          labelFor = { "$it docs" },
          onSelect = viewModel::setRecentFilesLimit,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Default opening behavior",
          options = OpenBehavior.entries,
          selected = prefs.defaultOpenBehavior,
          labelFor = { it.label },
          onSelect = viewModel::setDefaultOpenBehavior,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Confirm before deletion",
          subtitle = "Prompt for confirmation before removing workspace PDFs",
          checked = prefs.confirmBeforeDelete,
          onCheckedChange = viewModel::setConfirmBeforeDelete,
        )
      }
    }
  }

  if (showFolderDialog) {
    FolderPickerDialog(
      title = "Default Save Folder",
      currentFolder = prefs.defaultSaveFolderName,
      onDismiss = { showFolderDialog = false },
      onConfirm = {
        viewModel.setDefaultSaveFolder(it)
        showFolderDialog = false
      },
    )
  }

  if (showPrefixDialog) {
    var prefix by remember(prefs.fileNamePrefix) { mutableStateOf(prefs.fileNamePrefix) }
    AlertDialog(
      onDismissRequest = { showPrefixDialog = false },
      title = { Text("File Naming Prefix") },
      text = {
        OutlinedTextField(
          value = prefix,
          onValueChange = { prefix = it },
          label = { Text("Prefix (e.g. Folio_)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.setFileNamePrefix(prefix.ifBlank { "Folio_" })
            showPrefixDialog = false
          }
        ) { Text("Save") }
      },
      dismissButton = {
        TextButton(onClick = { showPrefixDialog = false }) { Text("Cancel") }
      },
    )
  }
}
