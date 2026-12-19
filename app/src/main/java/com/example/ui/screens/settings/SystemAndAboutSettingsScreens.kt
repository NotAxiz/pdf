package com.example.ui.screens.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppPreferences
import com.example.domain.model.RenderQuality
import com.example.ui.components.StorageUsageBar
import java.text.DecimalFormat

@Composable
fun StoragePerformanceSettingsContent(
  prefs: AppPreferences,
  state: SettingsUiState,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  val permLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      viewModel.refreshSystemMetrics()
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
    verticalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    item {
      PreferenceGroup(title = "Storage") {
        StorageUsageBar(storage = state.storageUsage)
        GroupDivider()
        InfoMetricRow("Thumbnails cache", formatSizeMb(state.storageUsage.thumbnailCacheBytes))
        InfoMetricRow("Temp files", formatSizeMb(state.storageUsage.tempBytes))
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = viewModel::clearTempFiles,
            modifier = Modifier.weight(1f).testTag("settings_clear_temp"),
          ) {
            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Clear temp")
          }
          OutlinedButton(
            onClick = viewModel::clearThumbnailAndCache,
            modifier = Modifier.weight(1f).testTag("settings_clear_cache"),
          ) {
            Text("Clear cache")
          }
        }
      }
    }

    item {
      PreferenceGroup(title = "Performance") {
        PreferenceSegmentedRow(
          title = "Render quality",
          options = RenderQuality.entries,
          selected = prefs.renderQuality,
          labelFor = { it.label.substringBefore(" ") },
          onSelect = viewModel::setRenderQuality,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Low-memory mode",
          subtitle = "Stream large PDFs directly from disk",
          checked = prefs.memoryOptimization,
          onCheckedChange = viewModel::setMemoryOptimization,
        )
      }
    }

    item {
      PreferenceGroup(title = "Notifications") {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !state.notificationPermissionGranted) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Alerts are blocked in system settings",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1f).padding(end = 10.dp),
            )
            FilledTonalButton(
              onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            ) { Text("Allow") }
          }
          GroupDivider()
        }
        PreferenceSwitchRow(
          title = "Job finished alerts",
          subtitle = "Notify when merge, compress or OCR finishes",
          leadingIcon = Icons.Rounded.NotificationsActive,
          checked = prefs.notifyProcessingCompleted,
          onCheckedChange = { enabled ->
            viewModel.setNotifyProcessingCompleted(enabled)
            viewModel.setNotifyOcrCompleted(enabled)
            viewModel.setNotifyConversionCompleted(enabled)
          },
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
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
    verticalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    item {
      PreferenceGroup(title = meta.appName) {
        InfoMetricRow("Version", "${meta.versionName} (${meta.versionCode})")
        GroupDivider()
        InfoMetricRow("Package", meta.packageName)
        GroupDivider()
        InfoMetricRow("Engines", "PdfRenderer, PDFBox, ML Kit")
      }
    }

    item {
      PreferenceGroup(title = "Privacy") {
        Text(
          text =
            "All PDF viewing, editing, signing, OCR, compression, and locking run locally on your device.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item {
      PreferenceGroup(title = "Reset") {
        PreferenceActionRow(
          title = "Reset all settings",
          subtitle = "Keeps your PDFs untouched",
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
      title = { Text("Reset all settings?") },
      text = {
        Text("All preferences return to defaults. Your PDFs stay untouched.")
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.resetAllSettings()
            showResetAllDialog = false
          }
        ) { Text("Reset") }
      },
      dismissButton = { TextButton(onClick = { showResetAllDialog = false }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun InfoMetricRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodyMedium)
  }
}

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
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("settings_category_back")) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
          )
        }
        if (category != SettingsCategory.ABOUT) {
          IconButton(
            onClick = { showResetDialog = true },
            modifier = Modifier.testTag("settings_category_reset"),
          ) {
            Icon(
              imageVector = Icons.Rounded.RestartAlt,
              contentDescription = "Reset ${category.title}",
            )
          }
        }
      }

      Text(
        text = category.title,
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
      )

      val contentModifier = Modifier.weight(1f).fillMaxWidth()
      when (category) {
        SettingsCategory.APPEARANCE ->
          AppearanceSettingsContent(state = state, viewModel = viewModel, modifier = contentModifier)
        SettingsCategory.PDF_READER ->
          PdfReaderSettingsContent(prefs = prefs, viewModel = viewModel, modifier = contentModifier)
        SettingsCategory.TOOLBAR_CONTROLS ->
          ToolbarSettingsContent(prefs = prefs, viewModel = viewModel, modifier = contentModifier)
        SettingsCategory.FILE_MANAGEMENT ->
          FilesSettingsContent(prefs = prefs, viewModel = viewModel, modifier = contentModifier)
        SettingsCategory.PDF_PROCESSING ->
          PdfProcessingSettingsContent(prefs = prefs, viewModel = viewModel, modifier = contentModifier)
        SettingsCategory.PRIVACY_SECURITY ->
          PrivacySecuritySettingsContent(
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
        SettingsCategory.ABOUT ->
          AboutSettingsContent(state = state, viewModel = viewModel, modifier = contentModifier)
      }
    }
  }

  if (showResetDialog) {
    AlertDialog(
      onDismissRequest = { showResetDialog = false },
      title = { Text("Reset ${category.title}?") },
      text = { Text("Restore this section back to defaults.") },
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
