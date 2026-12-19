package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppPreferences
import com.example.domain.model.FileViewMode
import com.example.domain.model.SortBy

@Composable
fun FilesSettingsContent(
  prefs: AppPreferences,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
    verticalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    item {
      PreferenceGroup(title = "Layout") {
        PreferenceSegmentedRow(
          title = "Default view",
          options = FileViewMode.entries,
          selected = prefs.defaultFileView,
          labelFor = { it.label },
          onSelect = viewModel::setDefaultFileView,
        )
        GroupDivider()
        PreferenceSegmentedRow(
          title = "Grid columns",
          options = listOf(2, 3),
          selected = prefs.gridColumnCount.coerceIn(2, 3),
          labelFor = { "$it" },
          onSelect = viewModel::setGridColumnCount,
        )
        GroupDivider()
        PreferenceSegmentedRow(
          title = "Sort by",
          options = listOf(SortBy.DATE, SortBy.NAME, SortBy.SIZE),
          selected = if (prefs.defaultSortBy == SortBy.TYPE) SortBy.DATE else prefs.defaultSortBy,
          labelFor = {
            when (it) {
              SortBy.DATE -> "Date"
              SortBy.NAME -> "Name"
              SortBy.SIZE -> "Size"
              SortBy.TYPE -> "Type"
            }
          },
          onSelect = viewModel::setDefaultSortBy,
        )
      }
    }

    item {
      PreferenceGroup(title = "Display & safety") {
        PreferenceSwitchRow(
          title = "Show file extensions",
          subtitle = "Display .pdf after file names",
          checked = prefs.showFileExtensions,
          onCheckedChange = viewModel::setShowFileExtensions,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Show file size",
          checked = prefs.showFileSizes,
          onCheckedChange = viewModel::setShowFileSizes,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Confirm before delete",
          checked = prefs.confirmBeforeDelete,
          onCheckedChange = viewModel::setConfirmBeforeDelete,
        )
      }
    }
  }
}
