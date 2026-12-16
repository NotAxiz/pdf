package com.example.ui.screens.settings

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ButtonAppearanceStyle
import com.example.domain.model.CardAppearanceStyle
import com.example.domain.model.ComponentShapeStyle
import com.example.domain.model.IconPackStyle
import com.example.domain.model.NavBarStyle
import com.example.domain.model.ToolbarAppearanceStyle
import com.example.domain.model.UiDensity
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlin.math.roundToInt

private enum class ActiveColorTarget {
  ACCENT,
  BACKGROUND,
  SURFACE,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsContent(
  state: SettingsUiState,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  val draft = state.appearanceDraft
  var colorTarget by remember { mutableStateOf<ActiveColorTarget?>(null) }

  Column(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth().testTag("appearance_settings_list"),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Live Preview
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Interactive Live Preview",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            if (state.hasUnsavedAppearanceChanges) {
              Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.tertiaryContainer,
              ) {
                Text(
                  text = "Unsaved Changes",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          }
          AppearanceLivePreviewPanel(previewPrefs = draft)
        }
      }

      // Theme Mode
      item {
        PreferenceGroup(
          title = "Theme Mode",
          subtitle = "Light, Dark, System sync, or battery-saving pure AMOLED Black",
          icon = Icons.Rounded.ColorLens,
        ) {
          PreferenceChipGroup(
            title = "Surface polarity",
            options = ThemeMode.entries,
            selected = draft.themeMode,
            labelFor = { it.label },
            onSelect = { mode -> viewModel.updateAppearanceDraft { it.copy(themeMode = mode) } },
            testTagPrefix = "appearance_theme",
          )
        }
      }

      // Color Customization
      item {
        PreferenceGroup(
          title = "Color Customization",
          subtitle = "Material You, curated presets, custom accent, background & surface tones",
          icon = Icons.Rounded.Brush,
          trailing = {
            TextButton(onClick = viewModel::resetAppearanceColors) {
              Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Reset Colors")
            }
          },
        ) {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PreferenceSwitchRow(
              title = "Material You dynamic colors",
              subtitle = "Generate system palette automatically from your device wallpaper",
              checked = draft.dynamicColors,
              onCheckedChange = { enabled ->
                viewModel.updateAppearanceDraft { it.copy(dynamicColors = enabled) }
              },
              testTag = "appearance_dynamic_colors",
            )
            GroupDivider()
          }

          if (!draft.dynamicColors) {
            Text("Preset Color Palettes", style = MaterialTheme.typography.titleSmall)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              AccentPreset.entries.filter { it != AccentPreset.CUSTOM }.forEach { preset ->
                val selected = draft.accentPreset == preset
                Surface(
                  onClick = {
                    viewModel.updateAppearanceDraft {
                      it.copy(accentPreset = preset, customPrimaryArgb = preset.primaryLight.value.toLong())
                    }
                  },
                  shape = MaterialTheme.shapes.medium,
                  color =
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface,
                  border =
                    BorderStroke(
                      width = if (selected) 2.dp else 1.dp,
                      color =
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                    ),
                  modifier = Modifier.testTag("palette_${preset.name}"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(22.dp)
                          .clip(CircleShape)
                          .background(preset.primaryLight)
                          .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (selected) {
                        Icon(
                          imageVector = Icons.Rounded.Check,
                          contentDescription = null,
                          tint = Color.White,
                          modifier = Modifier.size(14.dp),
                        )
                      }
                    }
                    Text(preset.label, style = MaterialTheme.typography.labelLarge)
                  }
                }
              }
            }

            GroupDivider()
            ColorSwatchActionRow(
              title = "Custom Accent Color",
              subtitle =
                if (draft.accentPreset == AccentPreset.CUSTOM) "Using custom hex color"
                else "Pick any custom primary accent color",
              color =
                if (draft.accentPreset == AccentPreset.CUSTOM) Color(draft.customPrimaryArgb)
                else draft.accentPreset.primaryLight,
              onClick = { colorTarget = ActiveColorTarget.ACCENT },
              testTag = "pick_custom_accent",
            )
          }

          GroupDivider()
          ColorSwatchActionRow(
            title = "Custom Background Color",
            subtitle =
              if (draft.customBackgroundArgb != null) "Custom background override active"
              else "Using theme default background",
            color = draft.customBackgroundArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.background,
            onClick = { colorTarget = ActiveColorTarget.BACKGROUND },
            testTag = "pick_custom_bg",
          )

          GroupDivider()
          ColorSwatchActionRow(
            title = "Custom Surface Color",
            subtitle =
              if (draft.customSurfaceArgb != null) "Custom card/surface override active"
              else "Using theme default surface",
            color = draft.customSurfaceArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.surface,
            onClick = { colorTarget = ActiveColorTarget.SURFACE },
            testTag = "pick_custom_surface",
          )
        }
      }

      // Shapes & UI Customization
      item {
        PreferenceGroup(
          title = "Shapes & UI Structure",
          subtitle = "Corner curvature, cards, buttons, navigation bar, icons & density",
          icon = Icons.Rounded.RoundedCorner,
        ) {
          PreferenceSliderRow(
            title = "Corner radius",
            subtitle = "Scales cards, sheets, dialogs, and buttons across the app",
            valueLabel = "${draft.cornerRadiusDp} dp",
            value = draft.cornerRadiusDp.toFloat(),
            valueRange = 0f..28f,
            steps = 6,
            onValueChange = { v ->
              viewModel.updateAppearanceDraft { it.copy(cornerRadiusDp = v.roundToInt()) }
            },
          )

          GroupDivider()
          PreferenceChipGroup(
            title = "Component shape geometry",
            options = ComponentShapeStyle.entries,
            selected = draft.componentShapeStyle,
            labelFor = { it.label },
            onSelect = { style ->
              viewModel.updateAppearanceDraft { it.copy(componentShapeStyle = style) }
            },
          )

          GroupDivider()
          PreferenceChipGroup(
            title = "Card appearance",
            options = CardAppearanceStyle.entries,
            selected = draft.cardStyle,
            labelFor = { it.label },
            onSelect = { style -> viewModel.updateAppearanceDraft { it.copy(cardStyle = style) } },
          )

          GroupDivider()
          PreferenceChipGroup(
            title = "Button appearance",
            options = ButtonAppearanceStyle.entries,
            selected = draft.buttonStyle,
            labelFor = { it.label },
            onSelect = { style -> viewModel.updateAppearanceDraft { it.copy(buttonStyle = style) } },
          )
        }
      }

      // Navigation, Toolbars & Density
      item {
        PreferenceGroup(
          title = "Bars, Icons & Density",
          subtitle = "Control bottom bar presentation, toolbars, icon style & spacing",
          icon = Icons.Rounded.DashboardCustomize,
        ) {
          PreferenceChipGroup(
            title = "Bottom navigation bar style",
            options = NavBarStyle.entries,
            selected = draft.navBarStyle,
            labelFor = { it.label },
            onSelect = { style -> viewModel.updateAppearanceDraft { it.copy(navBarStyle = style) } },
          )

          GroupDivider()
          PreferenceChipGroup(
            title = "Toolbar appearance",
            options = ToolbarAppearanceStyle.entries,
            selected = draft.toolbarStyle,
            labelFor = { it.label },
            onSelect = { style -> viewModel.updateAppearanceDraft { it.copy(toolbarStyle = style) } },
          )

          GroupDivider()
          PreferenceChipGroup(
            title = "Icon style",
            options = IconPackStyle.entries,
            selected = draft.iconStyle,
            labelFor = { it.label },
            onSelect = { style -> viewModel.updateAppearanceDraft { it.copy(iconStyle = style) } },
          )

          GroupDivider()
          PreferenceChipGroup(
            title = "UI density",
            options = UiDensity.entries,
            selected = draft.uiDensity,
            labelFor = { it.label },
            onSelect = { density -> viewModel.updateAppearanceDraft { it.copy(uiDensity = density) } },
          )
        }
      }
    }

    // Apply / Discard Bar
    AnimatedVisibility(visible = state.hasUnsavedAppearanceChanges) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = viewModel::discardAppearanceDraft,
            modifier = Modifier.weight(1f).testTag("appearance_discard_btn"),
          ) {
            Text("Discard")
          }
          Button(
            onClick = viewModel::applyAppearanceDraft,
            modifier = Modifier.weight(1f).testTag("appearance_apply_btn"),
          ) {
            Text("Apply Theme")
          }
        }
      }
    }
  }

  when (colorTarget) {
    ActiveColorTarget.ACCENT ->
      ColorPickerDialog(
        title = "Custom Accent Color",
        initialArgb = draft.customPrimaryArgb,
        onDismiss = { colorTarget = null },
        onConfirm = { argb ->
          viewModel.updateAppearanceDraft {
            it.copy(
              dynamicColors = false,
              accentPreset = AccentPreset.CUSTOM,
              customPrimaryArgb = argb,
            )
          }
          colorTarget = null
        },
      )
    ActiveColorTarget.BACKGROUND ->
      ColorPickerDialog(
        title = "Custom Background Color",
        initialArgb = draft.customBackgroundArgb ?: 0xFFF9F8F5L,
        allowResetToDefault = true,
        onResetDefault = {
          viewModel.updateAppearanceDraft { it.copy(customBackgroundArgb = null) }
        },
        onDismiss = { colorTarget = null },
        onConfirm = { argb ->
          viewModel.updateAppearanceDraft { it.copy(customBackgroundArgb = argb) }
          colorTarget = null
        },
      )
    ActiveColorTarget.SURFACE ->
      ColorPickerDialog(
        title = "Custom Surface Color",
        initialArgb = draft.customSurfaceArgb ?: 0xFFFFFFFFL,
        allowResetToDefault = true,
        onResetDefault = {
          viewModel.updateAppearanceDraft { it.copy(customSurfaceArgb = null) }
        },
        onDismiss = { colorTarget = null },
        onConfirm = { argb ->
          viewModel.updateAppearanceDraft { it.copy(customSurfaceArgb = argb) }
          colorTarget = null
        },
      )
    null -> Unit
  }
}

@Composable
private fun ColorSwatchActionRow(
  title: String,
  subtitle: String,
  color: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.small)
        .clickable(onClick = onClick)
        .padding(vertical = 8.dp)
        .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Box(
      modifier =
        Modifier.size(34.dp)
          .clip(CircleShape)
          .background(color)
          .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
    )
  }
}
