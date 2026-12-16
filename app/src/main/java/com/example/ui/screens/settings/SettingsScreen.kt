package com.example.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.AiResponseLength
import com.example.domain.model.PageLayoutMode
import com.example.domain.model.ReadingDirection
import com.example.domain.model.RenderQuality
import com.example.ui.components.FolderPickerDialog
import com.example.ui.components.StorageUsageBar
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
  modifier: Modifier = Modifier,
  viewModel: SettingsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val prefs = state.preferences
  val snackbarHostState = remember { SnackbarHostState() }

  var showFolderDialog by remember { mutableStateOf(false) }
  var showPrefixDialog by remember { mutableStateOf(false) }
  var showLanguageDialog by remember { mutableStateOf(false) }

  LaunchedEffect(state.statusMessage) {
    state.statusMessage?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearMessage()
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Column {
          Text("Settings", style = MaterialTheme.typography.headlineMedium)
          Text(
            text = "Customize reading ergonomics, workspace storage, and rendering",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // 1. Appearance
      item {
        SettingsSectionCard(title = "Appearance", icon = Icons.Rounded.Palette) {
          Text("Theme mode", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
              FilterChip(
                selected = prefs.themeMode == mode,
                onClick = { viewModel.setThemeMode(mode) },
                label = { Text(mode.label.substringBefore(" ")) },
                modifier = Modifier.testTag("theme_chip_${mode.name}"),
              )
            }
          }

          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SettingsSwitchRow(
              title = "Dynamic color",
              subtitle = "Adapt palette from system wallpaper",
              checked = prefs.dynamicColors,
              onCheckedChange = viewModel::setDynamicColors,
            )
          }

          if (!prefs.dynamicColors) {
            Text("Accent color", style = MaterialTheme.typography.labelLarge)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              AccentPreset.entries.forEach { preset ->
                val selected = prefs.accentPreset == preset
                Box(
                  modifier =
                    Modifier.size(48.dp)
                      .clip(CircleShape)
                      .background(preset.primaryLight)
                      .border(
                        width = if (selected) 3.dp else 1.dp,
                        color =
                          if (selected) MaterialTheme.colorScheme.onSurface
                          else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        shape = CircleShape,
                      )
                      .clickable { viewModel.setAccentPreset(preset) },
                  contentAlignment = Alignment.Center,
                ) {
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = "${preset.label} selected",
                      tint = MaterialTheme.colorScheme.surface,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // 2. PDF Reader
      item {
        SettingsSectionCard(title = "PDF Reader", icon = Icons.Rounded.MenuBook) {
          Text(
            text = "Default zoom: ${(prefs.defaultZoom * 100).toInt()}%",
            style = MaterialTheme.typography.labelLarge,
          )
          Slider(
            value = prefs.defaultZoom,
            onValueChange = viewModel::setDefaultZoom,
            valueRange = 0.75f..2.5f,
          )

          Text("Reading direction", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReadingDirection.entries.forEach { dir ->
              FilterChip(
                selected = prefs.readingDirection == dir,
                onClick = { viewModel.setReadingDirection(dir) },
                label = { Text(dir.label) },
              )
            }
          }

          Text("Page layout", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PageLayoutMode.entries.forEach { layout ->
              FilterChip(
                selected = prefs.pageLayout == layout,
                onClick = { viewModel.setPageLayout(layout) },
                label = { Text(layout.label) },
              )
            }
          }

          SettingsSwitchRow(
            title = "Auto-fit page width",
            subtitle = "Scale pages to match viewport automatically",
            checked = prefs.autoFit,
            onCheckedChange = viewModel::setAutoFit,
          )
          SettingsSwitchRow(
            title = "Open in full-screen",
            subtitle = "Hide reader chrome on launch until tapped",
            checked = prefs.fullScreenDefault,
            onCheckedChange = viewModel::setFullScreenDefault,
          )
          SettingsSwitchRow(
            title = "Default dark reading mode",
            subtitle = "Invert bright white pages for comfortable night reading",
            checked = prefs.darkReadingMode,
            onCheckedChange = viewModel::setDarkReadingMode,
          )

          val customBright = prefs.readerBrightness >= 0f
          SettingsSwitchRow(
            title = "Override reader brightness",
            subtitle =
              if (customBright) "Pinned at ${(prefs.readerBrightness * 100).toInt()}%"
              else "Follow system display brightness",
            checked = customBright,
            onCheckedChange = { enabled ->
              viewModel.setReaderBrightness(if (enabled) 0.7f else -1f)
            },
          )
          if (customBright) {
            Slider(
              value = prefs.readerBrightness.coerceIn(0.1f, 1f),
              onValueChange = viewModel::setReaderBrightness,
              valueRange = 0.1f..1f,
            )
          }
        }
      }

      // 3. File Management
      item {
        SettingsSectionCard(title = "File Management", icon = Icons.Rounded.Folder) {
          ListItem(
            headlineContent = { Text("Default save folder") },
            supportingContent = { Text(prefs.defaultSaveFolderName) },
            modifier = Modifier.clickable { showFolderDialog = true },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
          ListItem(
            headlineContent = { Text("Default file naming prefix") },
            supportingContent = { Text(prefs.fileNamePrefix) },
            modifier = Modifier.clickable { showPrefixDialog = true },
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))

          Column(modifier = Modifier.padding(top = 6.dp)) {
            Text(
              text = "Recent files limit: ${prefs.recentFilesLimit}",
              style = MaterialTheme.typography.labelLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(10, 20, 35, 50).forEach { limit ->
                FilterChip(
                  selected = prefs.recentFilesLimit == limit,
                  onClick = { viewModel.setRecentFilesLimit(limit) },
                  label = { Text("$limit") },
                )
              }
            }
          }

          SettingsSwitchRow(
            title = "Confirm before deletion",
            subtitle = "Ask for confirmation before removing workspace PDFs",
            checked = prefs.confirmBeforeDelete,
            onCheckedChange = viewModel::setConfirmBeforeDelete,
          )
        }
      }

      // 4. Performance & Storage
      item {
        SettingsSectionCard(title = "Performance & Storage", icon = Icons.Rounded.Memory) {
          StorageUsageBar(storage = state.storageUsage)

          Text("Rendering quality", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RenderQuality.entries.forEach { q ->
              FilterChip(
                selected = prefs.renderQuality == q,
                onClick = { viewModel.setRenderQuality(q) },
                label = { Text(q.label.substringBefore(" ")) },
              )
            }
          }

          Text(
            text = "Thumbnail cache limit: ${prefs.thumbnailCacheMb} MB",
            style = MaterialTheme.typography.labelLarge,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(32, 64, 128, 256).forEach { mb ->
              FilterChip(
                selected = prefs.thumbnailCacheMb == mb,
                onClick = { viewModel.setThumbnailCacheMb(mb) },
                label = { Text("${mb}MB") },
              )
            }
          }

          SettingsSwitchRow(
            title = "Low-memory optimization",
            subtitle = "Stream large PDFs via disk temp backing instead of full RAM buffering",
            checked = prefs.memoryOptimization,
            onCheckedChange = viewModel::setMemoryOptimization,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = viewModel::clearTempFiles,
              modifier = Modifier.weight(1f).testTag("settings_clear_temp"),
            ) {
              Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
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

      // 5. AI Assistant
      item {
        SettingsSectionCard(title = "AI Assistant", icon = Icons.Rounded.AutoAwesome) {
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = stringResource(R.string.ai_firebase_notice),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(10.dp),
            )
          }

          SettingsSwitchRow(
            title = "Enable AI Assistant tab & actions",
            subtitle = "Turn document summaries, Q&A, and Ask AI shortcuts on or off",
            checked = prefs.aiEnabled,
            onCheckedChange = viewModel::setAiEnabled,
          )

          ListItem(
            headlineContent = { Text("Preferred AI language") },
            supportingContent = { Text(prefs.aiLanguage) },
            modifier = Modifier.clickable { showLanguageDialog = true },
          )

          Text("Response length", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiResponseLength.entries.forEach { len ->
              FilterChip(
                selected = prefs.aiResponseLength == len,
                onClick = { viewModel.setAiResponseLength(len) },
                label = { Text(len.label) },
              )
            }
          }

          SettingsSwitchRow(
            title = "Require consent before processing text",
            subtitle = "Ask permission before extracting document text for AI analysis",
            checked = prefs.requireUploadConsent,
            onCheckedChange = viewModel::setRequireUploadConsent,
          )
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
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
    var prefix by remember { mutableStateOf(prefs.fileNamePrefix) }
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
        ) {
          Text("Save")
        }
      },
      dismissButton = { TextButton(onClick = { showPrefixDialog = false }) { Text("Cancel") } },
    )
  }

  if (showLanguageDialog) {
    val languages = listOf("English", "Spanish", "French", "German", "Portuguese", "Japanese", "Hindi")
    AlertDialog(
      onDismissRequest = { showLanguageDialog = false },
      title = { Text("AI Response Language") },
      text = {
        Column {
          languages.forEach { lang ->
            ListItem(
              headlineContent = { Text(lang) },
              trailingContent = {
                if (prefs.aiLanguage == lang) Icon(Icons.Rounded.Check, contentDescription = null)
              },
              modifier =
                Modifier.clickable {
                  viewModel.setAiLanguage(lang)
                  showLanguageDialog = false
                },
            )
          }
        }
      },
      confirmButton = { TextButton(onClick = { showLanguageDialog = false }) { Text("Close") } },
    )
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  icon: ImageVector,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
      }
      content()
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleSmall)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
