package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppPreferences
import com.example.domain.model.PageLayoutMode
import com.example.domain.model.ReaderFitMode
import com.example.domain.model.ReaderReadingMode
import com.example.domain.model.ReadingDirection

@Composable
fun PdfReaderSettingsContent(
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
      PreferenceGroup(title = "Reading layout") {
        PreferenceSegmentedRow(
          title = "Fit mode",
          options = listOf(ReaderFitMode.FIT_WIDTH, ReaderFitMode.FIT_PAGE),
          selected = if (prefs.readerFitMode == ReaderFitMode.FIT_PAGE) ReaderFitMode.FIT_PAGE else ReaderFitMode.FIT_WIDTH,
          labelFor = {
            if (it == ReaderFitMode.FIT_PAGE) "Fit page" else "Fit width"
          },
          onSelect = viewModel::setReaderFitMode,
        )
        GroupDivider()
        PreferenceSegmentedRow(
          title = "Page layout",
          options = PageLayoutMode.entries,
          selected = prefs.pageLayout,
          labelFor = {
            when (it) {
              PageLayoutMode.CONTINUOUS -> "Continuous"
              PageLayoutMode.SINGLE_PAGE -> "Single page"
            }
          },
          onSelect = viewModel::setPageLayout,
        )
        GroupDivider()
        PreferenceSegmentedRow(
          title = "Scroll direction",
          options = ReadingDirection.entries,
          selected = prefs.readingDirection,
          labelFor = { it.label },
          onSelect = viewModel::setReadingDirection,
        )
      }
    }

    item {
      PreferenceGroup(title = "Paper tone") {
        PreferenceChipGroup(
          title = "Reading mode",
          options = listOf(
            ReaderReadingMode.STANDARD,
            ReaderReadingMode.NIGHT,
            ReaderReadingMode.SEPIA,
            ReaderReadingMode.EYE_COMFORT,
          ),
          selected = if (prefs.readerReadingMode == ReaderReadingMode.CUSTOM) ReaderReadingMode.STANDARD else prefs.readerReadingMode,
          labelFor = {
            when (it) {
              ReaderReadingMode.STANDARD -> "Paper"
              ReaderReadingMode.NIGHT -> "Night"
              ReaderReadingMode.SEPIA -> "Sepia"
              ReaderReadingMode.EYE_COMFORT -> "Warm"
              ReaderReadingMode.CUSTOM -> "Custom"
            }
          },
          onSelect = viewModel::setReaderReadingMode,
        )
      }
    }

    item {
      PreferenceGroup(title = "Behavior") {
        PreferenceSwitchRow(
          title = "Keep screen awake",
          subtitle = "Prevent sleep while reading",
          checked = prefs.keepScreenAwake,
          onCheckedChange = viewModel::setKeepScreenAwake,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Remember last page",
          subtitle = "Resume where you stopped",
          checked = prefs.rememberLastPosition,
          onCheckedChange = viewModel::setRememberLastPosition,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Show page numbers",
          checked = prefs.showPageNumbers,
          onCheckedChange = viewModel::setShowPageNumbers,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Open full screen",
          subtitle = "Tap page to show controls",
          checked = prefs.fullScreenDefault,
          onCheckedChange = viewModel::setFullScreenDefault,
        )
      }
    }
  }
}
