package com.example.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode

@Composable
fun AppearanceSettingsContent(
  state: SettingsUiState,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  val prefs = state.preferences
  val haptics = LocalHapticFeedback.current

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("appearance_settings_list"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
    verticalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    item {
      PreferenceGroup(title = "Theme") {
        PreferenceSegmentedRow(
          title = "Appearance mode",
          options = ThemeMode.entries,
          selected = prefs.themeMode,
          labelFor = { it.label },
          onSelect = { mode -> viewModel.updateAppearanceDraft { it.copy(themeMode = mode) } },
          testTagPrefix = "appearance_theme",
        )
      }
    }

    item {
      PreferenceGroup(title = "Color") {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          PreferenceSwitchRow(
            title = "Dynamic color",
            subtitle = "Use colors from your wallpaper",
            checked = prefs.dynamicColors,
            onCheckedChange = { enabled ->
              viewModel.updateAppearanceDraft { it.copy(dynamicColors = enabled) }
            },
            testTag = "appearance_dynamic_colors",
          )
        }

        if (!prefs.dynamicColors || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GroupDivider()
          Text(
            text = "Accent palette",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 4.dp),
          )
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 6.dp),
          ) {
            items(AccentPreset.entries.filter { it != AccentPreset.CUSTOM }) { preset ->
              val selected = prefs.accentPreset == preset
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier =
                  Modifier.clip(MaterialTheme.shapes.small)
                    .clickable {
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      viewModel.updateAppearanceDraft {
                        it.copy(
                          accentPreset = preset,
                          customPrimaryArgb = preset.primaryLight.value.toLong(),
                        )
                      }
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("palette_${preset.name}"),
              ) {
                Box(
                  modifier =
                    Modifier.size(48.dp)
                      .clip(CircleShape)
                      .background(preset.containerDark)
                      .border(
                        width = if (selected) 2.5.dp else 0.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = CircleShape,
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  Box(
                    modifier =
                      Modifier.size(28.dp)
                        .clip(CircleShape)
                        .background(preset.primaryDark),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (selected) {
                      Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = if (preset.primaryDark.luminance() > 0.5f) Color.Black else Color.White,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                }
                Text(
                  text = preset.label.substringBefore(" "),
                  style = MaterialTheme.typography.labelSmall,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}
