package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ChromeReaderMode
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppPreferences
import com.example.domain.model.LayoutDirectionPref
import com.example.domain.model.PageLayoutMode
import com.example.domain.model.PageTransitionStyle
import com.example.domain.model.ReaderFitMode
import com.example.domain.model.ReaderReadingMode
import com.example.domain.model.ReadingDirection
import kotlin.math.roundToInt

@Composable
fun PdfReaderSettingsContent(
  prefs: AppPreferences,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item { ReaderLivePreviewCard(prefs = prefs) }

    item {
      PreferenceGroup(
        title = "Zoom & Fit",
        subtitle = "Initial viewport scaling when opening a PDF",
        icon = Icons.Rounded.ZoomIn,
      ) {
        PreferenceChipGroup(
          title = "Fit mode",
          options = ReaderFitMode.entries,
          selected = prefs.readerFitMode,
          labelFor = { it.label },
          onSelect = viewModel::setReaderFitMode,
        )
        GroupDivider()
        PreferenceSliderRow(
          title = "Default zoom level",
          valueLabel = "${(prefs.defaultZoom * 100).toInt()}%",
          value = prefs.defaultZoom,
          valueRange = 0.75f..2.5f,
          onValueChange = viewModel::setDefaultZoom,
        )
      }
    }

    item {
      PreferenceGroup(
        title = "Layout & Navigation Flow",
        subtitle = "Scroll axis, page separation, transition & reading direction",
        icon = Icons.Rounded.AutoStories,
      ) {
        PreferenceChipGroup(
          title = "Page layout",
          options = PageLayoutMode.entries,
          selected = prefs.pageLayout,
          labelFor = { it.label },
          onSelect = viewModel::setPageLayout,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Scrolling direction",
          options = ReadingDirection.entries,
          selected = prefs.readingDirection,
          labelFor = { it.label },
          onSelect = viewModel::setReadingDirection,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Page transition animation",
          options = PageTransitionStyle.entries,
          selected = prefs.pageTransition,
          labelFor = { it.label },
          onSelect = viewModel::setPageTransition,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Reading direction",
          options = LayoutDirectionPref.entries,
          selected = prefs.layoutDirectionPref,
          labelFor = { it.label },
          onSelect = viewModel::setLayoutDirectionPref,
        )
        GroupDivider()
        PreferenceSliderRow(
          title = "Page spacing",
          valueLabel = "${prefs.pageSpacingDp} dp",
          value = prefs.pageSpacingDp.toFloat(),
          valueRange = 0f..32f,
          steps = 7,
          onValueChange = { viewModel.setPageSpacingDp(it.roundToInt()) },
        )
      }
    }
  }
}

private enum class ReaderColorTarget {
  PAGE_BG,
  TEXT_TINT,
}

@Composable
fun ReadingExperienceSettingsContent(
  prefs: AppPreferences,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  var colorTarget by remember { mutableStateOf<ReaderColorTarget?>(null) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item { ReaderLivePreviewCard(prefs = prefs) }

    item {
      PreferenceGroup(
        title = "Paper & Reading Modes",
        subtitle = "Standard, Night invert, Sepia, Eye Comfort, or custom colors",
        icon = Icons.Rounded.ChromeReaderMode,
      ) {
        PreferenceChipGroup(
          title = "Reading color mode",
          options = ReaderReadingMode.entries,
          selected = prefs.readerReadingMode,
          labelFor = { it.label },
          onSelect = viewModel::setReaderReadingMode,
        )

        GroupDivider()
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(MaterialTheme.shapes.small)
              .clickable { colorTarget = ReaderColorTarget.PAGE_BG }
              .padding(vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Custom PDF background color", style = MaterialTheme.typography.titleSmall)
            Text(
              "Automatically switches to Custom Tint paper mode",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Box(
            modifier =
              Modifier.size(32.dp)
                .clip(CircleShape)
                .background(Color(prefs.customPdfBgArgb))
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
          )
        }

        GroupDivider()
        PreferenceSwitchRow(
          title = "Apply custom text & ink tint",
          subtitle = "Tint dark PDF ink in Custom Tint mode for reduced glare",
          checked = prefs.applyCustomPdfTextTint,
          onCheckedChange = viewModel::setApplyCustomPdfTextTint,
        )
        if (prefs.applyCustomPdfTextTint) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable { colorTarget = ReaderColorTarget.TEXT_TINT }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Pick custom ink color", style = MaterialTheme.typography.titleSmall)
            Box(
              modifier =
                Modifier.size(32.dp)
                  .clip(CircleShape)
                  .background(Color(prefs.customPdfTextTintArgb))
                  .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
          }
        }
      }
    }

    item {
      PreferenceGroup(
        title = "Display, Wake & Session Memory",
        subtitle = "Keep screen awake, remember page position, zoom, and brightness",
        icon = Icons.Rounded.Brightness6,
      ) {
        PreferenceSwitchRow(
          title = "Full-screen reading by default",
          subtitle = "Hide reader chrome until you tap the page",
          checked = prefs.fullScreenDefault,
          onCheckedChange = viewModel::setFullScreenDefault,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Keep screen awake while reading",
          subtitle = "Prevent display timeout during long documents",
          checked = prefs.keepScreenAwake,
          onCheckedChange = viewModel::setKeepScreenAwake,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Remember last reading position",
          subtitle = "Re-open documents on your last read page",
          checked = prefs.rememberLastPosition,
          onCheckedChange = viewModel::setRememberLastPosition,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Remember zoom level",
          subtitle = "Restore your preferred zoom scale across reader sessions",
          checked = prefs.rememberZoomLevel,
          onCheckedChange = viewModel::setRememberZoomLevel,
        )
        GroupDivider()
        val customBright = prefs.readerBrightness >= 0f
        PreferenceSwitchRow(
          title = "Override reader brightness",
          subtitle =
            if (customBright) "Pinned to ${(prefs.readerBrightness * 100).toInt()}%"
            else "Follow system display brightness",
          checked = customBright,
          onCheckedChange = { enabled -> viewModel.setReaderBrightness(if (enabled) 0.7f else -1f) },
        )
        if (customBright) {
          PreferenceSliderRow(
            title = "Reader brightness",
            valueLabel = "${(prefs.readerBrightness * 100).toInt()}%",
            value = prefs.readerBrightness.coerceIn(0.1f, 1f),
            valueRange = 0.1f..1f,
            onValueChange = viewModel::setReaderBrightness,
          )
        }
      }
    }

    item {
      PreferenceGroup(
        title = "Reader Overlays & Panels",
        subtitle = "Choose which page indicators and quick panels appear",
        icon = Icons.Rounded.Visibility,
      ) {
        PreferenceSwitchRow(
          title = "Show page numbers",
          subtitle = "Display floating current / total page pill",
          checked = prefs.showPageNumbers,
          onCheckedChange = viewModel::setShowPageNumbers,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Show reading progress bar",
          subtitle = "Display thin progress indicator along the reader edge",
          checked = prefs.showReadingProgress,
          onCheckedChange = viewModel::setShowReadingProgress,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Open page thumbnails strip",
          subtitle = "Reveal quick page scrubber strip when launching reader",
          checked = prefs.showPageThumbnails,
          onCheckedChange = viewModel::setShowPageThumbnails,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Show bookmarks & outline panel shortcut",
          subtitle = "Enable direct bookmarks and TOC drawer access",
          checked = prefs.showBookmarksPanel,
          onCheckedChange = viewModel::setShowBookmarksPanel,
        )
      }
    }
  }

  when (colorTarget) {
    ReaderColorTarget.PAGE_BG ->
      ColorPickerDialog(
        title = "Custom PDF Paper Color",
        initialArgb = prefs.customPdfBgArgb,
        swatches =
          listOf(
            0xFFFFFFFFL,
            0xFFFAF3E0L,
            0xFFF5EAD4L,
            0xFFE9F0ECL,
            0xFF121418L,
            0xFF1F242DL,
          ),
        onDismiss = { colorTarget = null },
        onConfirm = { argb ->
          viewModel.setCustomPdfBgArgb(argb)
          colorTarget = null
        },
      )
    ReaderColorTarget.TEXT_TINT ->
      ColorPickerDialog(
        title = "Custom Ink Tint",
        initialArgb = prefs.customPdfTextTintArgb,
        swatches =
          listOf(
            0xFF191C1FL,
            0xFF3D2E1EL,
            0xFF0A2036L,
            0xFFE7E9EEL,
            0xFFFFDFB8L,
          ),
        onDismiss = { colorTarget = null },
        onConfirm = { argb ->
          viewModel.setCustomPdfTextTintArgb(argb)
          colorTarget = null
        },
      )
    null -> Unit
  }
}
