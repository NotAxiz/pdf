package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppPreferences
import com.example.domain.model.RenderQuality
import com.example.domain.model.UiDensity
import com.example.ui.components.StorageUsageBar
import java.text.DecimalFormat
import kotlin.math.roundToInt

@Composable
fun StoragePerformanceSettingsContent(
  prefs: AppPreferences,
  state: SettingsUiState,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      PreferenceGroup(
        title = "Workspace & Cache Breakdown",
        subtitle = "Measured directly from app directories",
        icon = Icons.Rounded.Storage,
      ) {
        StorageUsageBar(storage = state.storageUsage)
        GroupDivider()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Thumbnail cache", style = MaterialTheme.typography.bodyMedium)
          Text(formatSizeMb(state.storageUsage.thumbnailCacheBytes), style = MaterialTheme.typography.labelLarge)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Temporary working files", style = MaterialTheme.typography.bodyMedium)
          Text(formatSizeMb(state.storageUsage.tempBytes), style = MaterialTheme.typography.labelLarge)
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = viewModel::clearTempFiles,
            modifier = Modifier.weight(1f).testTag("settings_clear_temp"),
          ) {
            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Clear Temp")
          }
          OutlinedButton(
            onClick = viewModel::clearThumbnailAndCache,
            modifier = Modifier.weight(1f).testTag("settings_clear_cache"),
          ) {
            Text("Clear Cache")
          }
        }
      }
    }

    item {
      PreferenceGroup(
        title = "Rendering & Cache Automation",
        subtitle = "Tune PDF sharpness, thumbnails, and memory footprint",
        icon = Icons.Rounded.Memory,
      ) {
        PreferenceChipGroup(
          title = "Reader rendering quality",
          options = RenderQuality.entries,
          selected = prefs.renderQuality,
          labelFor = { it.label },
          onSelect = viewModel::setRenderQuality,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Thumbnail generation quality",
          options = RenderQuality.entries,
          selected = prefs.thumbnailQuality,
          labelFor = { it.label.substringBefore(" ") },
          onSelect = viewModel::setThumbnailQuality,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Maximum thumbnail cache size",
          options = listOf(32, 64, 128, 256),
          selected = prefs.thumbnailCacheMb,
          labelFor = { "$it MB" },
          onSelect = viewModel::setThumbnailCacheMb,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Auto cache cleanup on startup",
          subtitle = "Trim oldest cached thumbnails and temp files when exceeding cache limit",
          checked = prefs.autoCacheCleanup,
          onCheckedChange = viewModel::setAutoCacheCleanup,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Low-memory temp-file streaming",
          subtitle = "Stream large PDFs via disk backing instead of holding full bitstreams in RAM",
          checked = prefs.memoryOptimization,
          onCheckedChange = viewModel::setMemoryOptimization,
        )
      }
    }

    item {
      PreferenceGroup(
        title = "Background Work & Battery",
        subtitle = "Control WorkManager constraints for batch jobs",
        icon = Icons.Rounded.BatteryChargingFull,
      ) {
        PreferenceSwitchRow(
          title = "Battery-safe batch scheduling",
          subtitle = "Pause non-urgent batch jobs when device battery is critically low",
          checked = prefs.batterySafeBackgroundWork,
          onCheckedChange = viewModel::setBatterySafeBackgroundWork,
        )
        GroupDivider()
        PreferenceActionRow(
          title = "Android battery optimization",
          subtitle =
            if (state.isBatteryOptimizationIgnored) "Unrestricted background execution enabled"
            else "Managed by Android battery saver (tap to adjust)",
          trailingBadge = if (state.isBatteryOptimizationIgnored) "Unrestricted" else "Standard",
          onClick = {
            runCatching {
              val intent =
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                  data = Uri.parse("package:${context.packageName}")
                }
              context.startActivity(intent)
            }.onFailure {
              runCatching {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
              }
            }
          },
        )
      }
    }
  }
}

@Composable
fun AccessibilitySettingsContent(
  prefs: AppPreferences,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item { AccessibilityLivePreviewCard(prefs = prefs) }

    item {
      PreferenceGroup(
        title = "Typography & Density",
        subtitle = "Adjust app-wide text magnification and layout spacing",
        icon = Icons.Rounded.FormatSize,
      ) {
        PreferenceSliderRow(
          title = "Text scale multiplier",
          valueLabel = "${(prefs.fontScaleMultiplier * 100).roundToInt()}%",
          value = prefs.fontScaleMultiplier,
          valueRange = 0.85f..1.4f,
          onValueChange = { viewModel.setFontScaleMultiplier((it * 20f).roundToInt() / 20f) },
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "UI density",
          options = UiDensity.entries,
          selected = prefs.uiDensity,
          labelFor = { it.label },
          onSelect = viewModel::setUiDensity,
        )
      }
    }

    item {
      PreferenceGroup(
        title = "Contrast, Touch & Motion",
        subtitle = "Improve legibility, hit targets, screen-reader cues & feedback",
        icon = Icons.Rounded.Contrast,
      ) {
        PreferenceSwitchRow(
          title = "Larger touch targets (56dp minimum)",
          subtitle = "Expand interactive controls for effortless tapping",
          checked = prefs.largerTouchTargets,
          onCheckedChange = viewModel::setLargerTouchTargets,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "High contrast mode",
          subtitle = "Boost text contrast and strengthen card & control borders",
          checked = prefs.highContrastMode,
          onCheckedChange = viewModel::setHighContrastMode,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Reduce motion & transitions",
          subtitle = "Minimize screen and preview animations",
          checked = prefs.reduceAnimations,
          onCheckedChange = viewModel::setReduceAnimations,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Haptic feedback",
          subtitle = "Subtle tactile confirmation when toggling switches and reordering tools",
          checked = prefs.hapticFeedbackEnabled,
          onCheckedChange = viewModel::setHapticFeedbackEnabled,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Improved icon & screen reader labels",
          subtitle = "Show explicit text labels alongside compact action icons",
          checked = prefs.improvedIconLabels,
          onCheckedChange = viewModel::setImprovedIconLabels,
        )
      }
    }
  }
}

@Composable
fun AboutSettingsContent(
  state: SettingsUiState,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  val meta = state.appBuildMetadata
  var showResetAllDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      PreferenceGroup(
        title = meta.appName,
        subtitle = "Material 3 Expressive PDF Workspace",
        icon = Icons.Rounded.Info,
      ) {
        InfoMetricRow("Version", "${meta.versionName} (${meta.versionCode})")
        GroupDivider()
        InfoMetricRow("Application ID", meta.packageName)
        GroupDivider()
        InfoMetricRow("SDK Compatibility", "Android ${meta.minSdk} - ${meta.targetSdk}")
        GroupDivider()
        InfoMetricRow("PDF Engines", "Android PdfRenderer, PdfDocument, PDFBox 2.0, ML Kit")
      }
    }

    item {
      PreferenceGroup(
        title = "Data & Privacy Commitment",
        subtitle = "Transparent on-device storage and processing",
        icon = Icons.Rounded.Security,
      ) {
        Text(
          text =
            "All PDF viewing, editing, signing, OCR text extraction, compression, merging, and encryption run locally on your device inside FolioPDF's private workspace.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item {
      PreferenceGroup(
        title = "Restore Defaults",
        subtitle = "Reset appearance, reader, toolbar, file browser, and system settings",
        icon = Icons.Rounded.RestartAlt,
      ) {
        PreferenceActionRow(
          title = "Reset all settings to factory defaults",
          subtitle = "Does not delete any PDF documents, bookmarks, or signatures",
          destructive = true,
          onClick = { showResetAllDialog = true },
          testTag = "reset_all_settings_btn",
        )
      }
    }
  }

  if (showResetAllDialog) {
    AlertDialog(
      onDismissRequest = { showResetAllDialog = false },
      title = { Text("Reset All Settings?") },
      text = {
        Text("All personalization, reader, toolbar, and system preferences will revert to defaults. Your PDFs stay untouched.")
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.resetAllSettings()
            showResetAllDialog = false
          }
        ) { Text("Reset All") }
      },
      dismissButton = { TextButton(onClick = { showResetAllDialog = false }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun InfoMetricRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.labelLarge)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsCategoryScreen(
  category: SettingsCategory,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: SettingsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val prefs = state.preferences
  val snackbarHostState = remember { SnackbarHostState() }
  var showResetDialog by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) { viewModel.refreshSystemMetrics() }

  LaunchedEffect(state.statusMessage) {
    state.statusMessage?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearMessage()
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(category.title, maxLines = 1)
            Text(
              text = category.sectionGroup,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("settings_category_back")) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back to Settings",
            )
          }
        },
        actions = {
          IconButton(
            onClick = { showResetDialog = true },
            modifier = Modifier.testTag("settings_category_reset"),
          ) {
            Icon(
              imageVector = Icons.Rounded.RestartAlt,
              contentDescription = "Reset ${category.title}",
            )
          }
        },
      )
    },
  ) { innerPadding ->
    val contentModifier = Modifier.fillMaxSize().padding(innerPadding)
    when (category) {
      SettingsCategory.APPEARANCE ->
        AppearanceSettingsContent(state = state, viewModel = viewModel, modifier = contentModifier)
      SettingsCategory.PDF_READER ->
        PdfReaderSettingsContent(prefs = prefs, viewModel = viewModel, modifier = contentModifier)
      SettingsCategory.READING_EXPERIENCE ->
        ReadingExperienceSettingsContent(prefs = prefs, viewModel = viewModel, modifier = contentModifier)
      SettingsCategory.TOOLBAR_CONTROLS ->
        ToolbarSettingsContent(prefs = prefs, viewModel = viewModel, modifier = contentModifier)
      SettingsCategory.FILE_MANAGEMENT ->
        FilesSettingsContent(prefs = prefs, viewModel = viewModel, modifier = contentModifier)
      SettingsCategory.PDF_PROCESSING ->
        PdfProcessingSettingsContent(prefs = prefs, viewModel = viewModel, modifier = contentModifier)
      SettingsCategory.AI_ASSISTANT ->
        AiAssistantSettingsContent(prefs = prefs, viewModel = viewModel, modifier = contentModifier)
      SettingsCategory.PRIVACY_SECURITY ->
        PrivacySecuritySettingsContent(
          prefs = prefs,
          state = state,
          viewModel = viewModel,
          modifier = contentModifier,
        )
      SettingsCategory.NOTIFICATIONS ->
        NotificationsSettingsContent(
          prefs = prefs,
          state = state,
          viewModel = viewModel,
          modifier = contentModifier,
        )
      SettingsCategory.STORAGE_PERFORMANCE ->
        StoragePerformanceSettingsContent(
          prefs = prefs,
          state = state,
          viewModel = viewModel,
          modifier = contentModifier,
        )
      SettingsCategory.ACCESSIBILITY ->
        AccessibilitySettingsContent(prefs = prefs, viewModel = viewModel, modifier = contentModifier)
      SettingsCategory.ABOUT ->
        AboutSettingsContent(state = state, viewModel = viewModel, modifier = contentModifier)
    }
  }

  if (showResetDialog) {
    AlertDialog(
      onDismissRequest = { showResetDialog = false },
      title = { Text("Reset ${category.title}?") },
      text = { Text("Restore settings in this section back to their defaults.") },
      confirmButton = {
        Button(
          onClick = {
            viewModel.resetCategory(category)
            showResetDialog = false
          }
        ) { Text("Reset") }
      },
      dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Cancel") } },
    )
  }
}

private fun formatSizeMb(bytes: Long): String {
  if (bytes <= 0L) return "0 KB"
  val kb = bytes / 1024.0
  if (kb < 1024.0) return "${DecimalFormat("#,##0.#").format(kb)} KB"
  return "${DecimalFormat("#,##0.##").format(kb / 1024.0)} MB"
}
