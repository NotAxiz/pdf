package com.example.ui.screens.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AiExplanationStyle
import com.example.domain.model.AiResponseLength
import com.example.domain.model.AiSummaryDetail
import com.example.domain.model.AppPreferences
import com.example.domain.model.CompressionPreset
import com.example.domain.model.ImageScaleMode
import com.example.domain.model.OutputNamingPattern
import com.example.domain.model.PageOrientation
import com.example.domain.model.PdfPageSize
import kotlin.math.roundToInt

@Composable
fun PdfProcessingSettingsContent(
  prefs: AppPreferences,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item { ProcessingLayoutPreviewCard(prefs = prefs) }

    item {
      PreferenceGroup(
        title = "Compression & Image Export",
        subtitle = "Default presets used when compressing PDFs or exporting pages",
        icon = Icons.Rounded.Compress,
      ) {
        PreferenceChipGroup(
          title = "Default compression preset",
          subtitle = prefs.defaultCompressionPreset.description,
          options = CompressionPreset.entries,
          selected = prefs.defaultCompressionPreset,
          labelFor = { it.label },
          onSelect = viewModel::setDefaultCompressionPreset,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Export image format",
          options = listOf("PNG", "JPG"),
          selected = prefs.defaultImageExportExt,
          labelFor = { it },
          onSelect = viewModel::setDefaultImageExportExt,
        )
        GroupDivider()
        PreferenceSliderRow(
          title = "Image export & scan quality",
          valueLabel = "${prefs.defaultImageQuality}%",
          value = prefs.defaultImageQuality.toFloat(),
          valueRange = 40f..100f,
          onValueChange = { viewModel.setDefaultImageQuality(it.roundToInt()) },
        )
      }
    }

    item {
      PreferenceGroup(
        title = "Page Geometry & Image Scaling",
        subtitle = "Defaults for blank PDFs, Image-to-PDF conversion & scans",
        icon = Icons.Rounded.PhotoLibrary,
      ) {
        PreferenceChipGroup(
          title = "Default page size",
          options = PdfPageSize.entries,
          selected = prefs.defaultPageSize,
          labelFor = { it.label.substringBefore(" (") },
          onSelect = viewModel::setDefaultPageSize,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Page orientation",
          options = PageOrientation.entries,
          selected = prefs.defaultOrientation,
          labelFor = { it.label },
          onSelect = viewModel::setDefaultOrientation,
        )
        GroupDivider()
        PreferenceSliderRow(
          title = "Default page margins",
          valueLabel = "${prefs.defaultMarginPt.roundToInt()} pt",
          value = prefs.defaultMarginPt,
          valueRange = 0f..64f,
          onValueChange = { viewModel.setDefaultMarginPt(it.roundToInt().toFloat()) },
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Image scaling behavior",
          options = ImageScaleMode.entries,
          selected = prefs.defaultImageScaleMode,
          labelFor = { it.label },
          onSelect = viewModel::setDefaultImageScaleMode,
        )
      }
    }

    item {
      PreferenceGroup(
        title = "Output Files & Safety",
        subtitle = "Naming pattern, copy safety & auto-launch options",
        icon = Icons.Rounded.Description,
      ) {
        PreferenceChipGroup(
          title = "Output naming pattern",
          options = OutputNamingPattern.entries,
          selected = prefs.outputNamingPattern,
          labelFor = { it.label },
          onSelect = viewModel::setOutputNamingPattern,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Preserve original files",
          subtitle = "Always write processed PDFs as new workspace copies",
          checked = prefs.preserveOriginals,
          onCheckedChange = viewModel::setPreserveOriginals,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Auto-open processed PDF",
          subtitle = "Jump straight into the PDF Reader when a tool finishes",
          checked = prefs.autoOpenProcessedPdf,
          onCheckedChange = viewModel::setAutoOpenProcessedPdf,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Confirm before overwriting",
          subtitle = "Show confirmation before replacing any existing output file",
          checked = prefs.confirmBeforeOverwrite,
          onCheckedChange = viewModel::setConfirmBeforeOverwrite,
        )
      }
    }
  }
}

@Composable
fun AiAssistantSettingsContent(
  prefs: AppPreferences,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  var showLanguageDialog by remember { mutableStateOf(false) }
  var showClearDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = stringResource(R.string.ai_firebase_notice),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.padding(14.dp),
        )
      }
    }

    item { AiResponseLivePreviewCard(prefs = prefs) }

    item {
      PreferenceGroup(
        title = "Assistant Availability & Language",
        subtitle = "Control AI entry points and response language",
        icon = Icons.Rounded.AutoAwesome,
      ) {
        PreferenceSwitchRow(
          title = "Enable AI Assistant",
          subtitle = "Show the AI tab and 'Ask AI' shortcuts in Reader & Files",
          checked = prefs.aiEnabled,
          onCheckedChange = viewModel::setAiEnabled,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Auto-detect document language",
          subtitle = "Match summary language to extracted PDF text when possible",
          checked = prefs.aiAutoDetectLanguage,
          onCheckedChange = viewModel::setAiAutoDetectLanguage,
        )
        GroupDivider()
        PreferenceActionRow(
          title = "Preferred response language",
          subtitle = "Used when auto-detect is off or ambiguous",
          trailingBadge = prefs.aiLanguage,
          onClick = { showLanguageDialog = true },
        )
      }
    }

    item {
      PreferenceGroup(
        title = "Output Style & Context",
        subtitle = "Shape how summaries, answers, and citations are formatted",
        icon = Icons.Rounded.Psychology,
      ) {
        PreferenceChipGroup(
          title = "Response length",
          options = AiResponseLength.entries,
          selected = prefs.aiResponseLength,
          labelFor = { it.label },
          onSelect = viewModel::setAiResponseLength,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Summary detail level",
          options = AiSummaryDetail.entries,
          selected = prefs.aiSummaryDetail,
          labelFor = { it.label },
          onSelect = viewModel::setAiSummaryDetail,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Explanation style",
          options = AiExplanationStyle.entries,
          selected = prefs.aiExplanationStyle,
          labelFor = { it.label },
          onSelect = viewModel::setAiExplanationStyle,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Include document context",
          subtitle = "Send relevant page snippets with your question",
          checked = prefs.aiIncludeDocumentContext,
          onCheckedChange = viewModel::setAiIncludeDocumentContext,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Include page references",
          subtitle = "Cite matching page numbers in assistant replies",
          checked = prefs.aiIncludePageReferences,
          onCheckedChange = viewModel::setAiIncludePageReferences,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Require consent before extracting text",
          subtitle = "Prompt before sending document text to assistant workflows",
          checked = prefs.requireUploadConsent,
          onCheckedChange = viewModel::setRequireUploadConsent,
        )
        GroupDivider()
        PreferenceActionRow(
          title = "Clear AI conversation history",
          subtitle = "Reset in-app assistant chat messages",
          leadingIcon = Icons.Rounded.DeleteSweep,
          destructive = true,
          onClick = { showClearDialog = true },
        )
      }
    }
  }

  if (showLanguageDialog) {
    val languages = listOf("English", "Spanish", "French", "German", "Portuguese", "Japanese", "Hindi")
    AlertDialog(
      onDismissRequest = { showLanguageDialog = false },
      title = { Text("Preferred AI Language") },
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

  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      title = { Text("Clear AI History?") },
      text = { Text("Current AI chat turns and extracted context buffer will be cleared.") },
      confirmButton = {
        Button(
          onClick = {
            viewModel.clearAiHistory()
            showClearDialog = false
          }
        ) { Text("Clear") }
      },
      dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("Cancel") } },
    )
  }
}

@Composable
fun PrivacySecuritySettingsContent(
  prefs: AppPreferences,
  state: SettingsUiState,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  var showPinDialog by remember { mutableStateOf(false) }
  var showClearRecentsDialog by remember { mutableStateOf(false) }
  var showClearTempDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      PreferenceGroup(
        title = "App Access Lock",
        subtitle = "Gate app launch and resume with a local salted PIN or device biometrics",
        icon = Icons.Rounded.Lock,
      ) {
        PreferenceSwitchRow(
          title = "Enable App Lock",
          subtitle =
            if (prefs.appPinHash.isNullOrBlank()) "Configure a 4-8 digit PIN below first"
            else "Require authentication when opening or resuming FolioPDF",
          checked = prefs.appLockEnabled,
          onCheckedChange = { want ->
            if (want && prefs.appPinHash.isNullOrBlank()) {
              showPinDialog = true
            } else {
              viewModel.setAppLockEnabled(want)
            }
          },
          testTag = "privacy_app_lock_switch",
        )
        GroupDivider()
        PreferenceActionRow(
          title = if (prefs.appPinHash.isNullOrBlank()) "Set App PIN" else "Change App PIN",
          subtitle = "Local SHA-256 salted PIN access gate (does not encrypt filesystem)",
          leadingIcon = Icons.Rounded.Pin,
          trailingBadge = if (prefs.appPinHash.isNullOrBlank()) "Not Set" else "Active",
          onClick = { showPinDialog = true },
          testTag = "privacy_set_pin_btn",
        )
        if (!prefs.appPinHash.isNullOrBlank()) {
          GroupDivider()
          PreferenceActionRow(
            title = "Remove PIN & Disable Lock",
            subtitle = "Clear stored PIN hash and turn off app lock",
            destructive = true,
            onClick = viewModel::disableAppLock,
          )
        }
        GroupDivider()
        PreferenceSwitchRow(
          title = "Biometric unlock",
          subtitle =
            if (state.biometricAvailable) "Use fingerprint or face unlock with PIN fallback"
            else "No biometric credentials enrolled on this device",
          checked = prefs.biometricUnlockEnabled,
          enabled = state.biometricAvailable && !prefs.appPinHash.isNullOrBlank(),
          onCheckedChange = viewModel::setBiometricUnlockEnabled,
        )
        GroupDivider()
        PreferenceChipGroup(
          title = "Auto-lock after backgrounding",
          options = listOf(0, 30, 60, 300),
          selected = prefs.autoLockTimeoutSec,
          labelFor = {
            when (it) {
              0 -> "Immediately"
              60 -> "1 min"
              300 -> "5 min"
              else -> "${it}s"
            }
          },
          onSelect = viewModel::setAutoLockTimeoutSec,
        )
      }
    }

    item {
      PreferenceGroup(
        title = "Document Privacy & Cleanup",
        subtitle = "Mask thumbnails, confirm external files, and clear traces",
        icon = Icons.Rounded.Shield,
      ) {
        PreferenceSwitchRow(
          title = "Hide sensitive thumbnails",
          subtitle = "Show clean neutral badges instead of page previews for locked/private docs",
          checked = prefs.hideSensitiveThumbnails,
          onCheckedChange = viewModel::setHideSensitiveThumbnails,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Confirm before importing external PDFs",
          subtitle = "Verify storage copy when opening files from other apps",
          checked = prefs.secureExternalOpenPrompt,
          onCheckedChange = viewModel::setSecureExternalOpenPrompt,
        )
        GroupDivider()
        PreferenceActionRow(
          title = "Clear recent documents history",
          subtitle = "Reset 'Recently Opened' timestamps without deleting your PDFs",
          leadingIcon = Icons.Rounded.History,
          onClick = { showClearRecentsDialog = true },
          testTag = "privacy_clear_recents",
        )
        GroupDivider()
        PreferenceActionRow(
          title = "Clear temporary processing files",
          subtitle = "Delete working cache used during merge, compress & OCR",
          leadingIcon = Icons.Rounded.CleaningServices,
          onClick = { showClearTempDialog = true },
        )
      }
    }
  }

  if (showPinDialog) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    AlertDialog(
      onDismissRequest = { showPinDialog = false },
      title = { Text("Configure App PIN") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Enter a 4 to 8 digit PIN used to gate access to FolioPDF.",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = pin1,
            onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin1 = it },
            label = { Text("New PIN") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("pin_input_1"),
          )
          OutlinedTextField(
            value = pin2,
            onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin2 = it },
            label = { Text("Confirm PIN") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("pin_input_2"),
          )
          if (err != null) {
            Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            when {
              pin1.length < 4 -> err = "PIN must be at least 4 digits"
              pin1 != pin2 -> err = "PIN entries do not match"
              else -> {
                viewModel.setPinAndEnableLock(pin1)
                showPinDialog = false
              }
            }
          },
          modifier = Modifier.testTag("pin_save_btn"),
        ) { Text("Save PIN") }
      },
      dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } },
    )
  }

  if (showClearRecentsDialog) {
    AlertDialog(
      onDismissRequest = { showClearRecentsDialog = false },
      title = { Text("Clear Recent History?") },
      text = { Text("All PDF files remain in your workspace; only 'Recently Opened' records are cleared.") },
      confirmButton = {
        Button(
          onClick = {
            viewModel.clearRecentDocumentsHistory()
            showClearRecentsDialog = false
          }
        ) { Text("Clear") }
      },
      dismissButton = { TextButton(onClick = { showClearRecentsDialog = false }) { Text("Cancel") } },
    )
  }

  if (showClearTempDialog) {
    AlertDialog(
      onDismissRequest = { showClearTempDialog = false },
      title = { Text("Clear Temp Cache?") },
      text = { Text("Removes temporary scratch files safely without affecting saved PDFs.") },
      confirmButton = {
        Button(
          onClick = {
            viewModel.clearTempFiles()
            showClearTempDialog = false
          }
        ) { Text("Clear Temp") }
      },
      dismissButton = { TextButton(onClick = { showClearTempDialog = false }) { Text("Cancel") } },
    )
  }
}

@Composable
fun NotificationsSettingsContent(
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
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !state.notificationPermissionGranted) {
      item {
        Surface(
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
              Text(
                text = "Notifications Permission Needed",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              Text(
                text = "Grant Android notification permission so task alerts can appear.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
            FilledTonalButton(
              onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            ) {
              Text("Allow")
            }
          }
        }
      }
    }

    item {
      PreferenceGroup(
        title = "Task & Processing Alerts",
        subtitle = "Choose which workspace events trigger notifications",
        icon =
          if (state.notificationPermissionGranted) Icons.Rounded.NotificationsActive
          else Icons.Rounded.NotificationsOff,
        trailing = {
          OutlinedButton(onClick = viewModel::sendTestNotification) {
            Text("Test")
          }
        },
      ) {
        PreferenceSwitchRow(
          title = "PDF processing completed",
          subtitle = "Notify when merge, split, compress, or protect finishes",
          checked = prefs.notifyProcessingCompleted,
          onCheckedChange = viewModel::setNotifyProcessingCompleted,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "PDF processing failed",
          subtitle = "Alert immediately if a batch job encounters an error",
          checked = prefs.notifyProcessingFailed,
          onCheckedChange = viewModel::setNotifyProcessingFailed,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "OCR completed",
          subtitle = "Notify when searchable text recognition finishes",
          checked = prefs.notifyOcrCompleted,
          onCheckedChange = viewModel::setNotifyOcrCompleted,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Conversion completed",
          subtitle = "Notify when DOCX, HTML, Image, or Text exports finish",
          checked = prefs.notifyConversionCompleted,
          onCheckedChange = viewModel::setNotifyConversionCompleted,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "AI task completed",
          subtitle = "Alert when background document analysis completes",
          checked = prefs.notifyAiCompleted,
          onCheckedChange = viewModel::setNotifyAiCompleted,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Background task progress",
          subtitle = "Show ongoing progress alerts for multi-file batches",
          checked = prefs.notifyBackgroundProgress,
          onCheckedChange = viewModel::setNotifyBackgroundProgress,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Low storage & cache warnings",
          subtitle = "Warn before free device storage or cache limits run low",
          checked = prefs.notifyStorageWarnings,
          onCheckedChange = viewModel::setNotifyStorageWarnings,
        )
      }
    }
  }
}
