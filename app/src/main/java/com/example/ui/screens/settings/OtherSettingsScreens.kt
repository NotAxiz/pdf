package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppPreferences
import com.example.domain.model.CompressionPreset
import com.example.domain.model.PdfPageSize

@Composable
fun PdfProcessingSettingsContent(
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
      PreferenceGroup(title = "Defaults") {
        PreferenceSegmentedRow(
          title = "Compression",
          subtitle = prefs.defaultCompressionPreset.description,
          options = CompressionPreset.entries,
          selected = prefs.defaultCompressionPreset,
          labelFor = {
            when (it) {
              CompressionPreset.LOW -> "Low"
              CompressionPreset.RECOMMENDED -> "Balanced"
              CompressionPreset.HIGH -> "Max"
            }
          },
          onSelect = viewModel::setDefaultCompressionPreset,
        )
        GroupDivider()
        PreferenceSegmentedRow(
          title = "Page size",
          options = PdfPageSize.entries,
          selected = prefs.defaultPageSize,
          labelFor = {
            when (it) {
              PdfPageSize.A4 -> "A4"
              PdfPageSize.LETTER -> "Letter"
              PdfPageSize.LEGAL -> "Legal"
              PdfPageSize.FIT_IMAGE -> "Fit"
            }
          },
          onSelect = viewModel::setDefaultPageSize,
        )
        GroupDivider()
        PreferenceSegmentedRow(
          title = "Image format",
          options = listOf("PNG", "JPG"),
          selected = prefs.defaultImageExportExt,
          labelFor = { it },
          onSelect = viewModel::setDefaultImageExportExt,
        )
      }
    }

    item {
      PreferenceGroup(title = "Output") {
        PreferenceSwitchRow(
          title = "Keep original file",
          subtitle = "Save edits as a new copy",
          checked = prefs.preserveOriginals,
          onCheckedChange = viewModel::setPreserveOriginals,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Open PDF when done",
          checked = prefs.autoOpenProcessedPdf,
          onCheckedChange = viewModel::setAutoOpenProcessedPdf,
        )
      }
    }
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
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
    verticalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    item {
      PreferenceGroup(title = "App lock") {
        PreferenceSwitchRow(
          title = "Require lock",
          subtitle =
            if (prefs.appPinHash.isNullOrBlank()) "Set a PIN first"
            else "Ask when opening app",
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
          title = if (prefs.appPinHash.isNullOrBlank()) "Set PIN" else "Change PIN",
          leadingIcon = Icons.Rounded.Pin,
          trailingBadge = if (prefs.appPinHash.isNullOrBlank()) "Off" else "Set",
          onClick = { showPinDialog = true },
          testTag = "privacy_set_pin_btn",
        )
        if (!prefs.appPinHash.isNullOrBlank()) {
          GroupDivider()
          PreferenceActionRow(
            title = "Remove PIN",
            destructive = true,
            onClick = viewModel::disableAppLock,
          )
        }
        GroupDivider()
        PreferenceSwitchRow(
          title = "Biometric unlock",
          subtitle =
            if (state.biometricAvailable) "Fingerprint or face"
            else "Not set up on device",
          checked = prefs.biometricUnlockEnabled,
          enabled = state.biometricAvailable && !prefs.appPinHash.isNullOrBlank(),
          onCheckedChange = viewModel::setBiometricUnlockEnabled,
        )
      }
    }

    item {
      PreferenceGroup(title = "Privacy") {
        PreferenceSwitchRow(
          title = "Hide thumbnails",
          subtitle = "Use plain icons instead of previews",
          checked = prefs.hideSensitiveThumbnails,
          onCheckedChange = viewModel::setHideSensitiveThumbnails,
        )
        GroupDivider()
        PreferenceActionRow(
          title = "Clear recent history",
          subtitle = "Keeps all PDF files safe",
          leadingIcon = Icons.Rounded.History,
          onClick = { showClearRecentsDialog = true },
          testTag = "privacy_clear_recents",
        )
        GroupDivider()
        PreferenceActionRow(
          title = "Clear temp files",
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
      title = { Text("App PIN") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = pin1,
            onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin1 = it },
            label = { Text("New PIN (4–8 digits)") },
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
              pin1.length < 4 -> err = "Enter at least 4 digits"
              pin1 != pin2 -> err = "PINs don't match"
              else -> {
                viewModel.setPinAndEnableLock(pin1)
                showPinDialog = false
              }
            }
          },
          modifier = Modifier.testTag("pin_save_btn"),
        ) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } },
    )
  }

  if (showClearRecentsDialog) {
    AlertDialog(
      onDismissRequest = { showClearRecentsDialog = false },
      title = { Text("Clear recent history?") },
      text = { Text("Your PDFs won't be deleted.") },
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
      title = { Text("Clear temp files?") },
      text = { Text("Removes temporary scratch files only.") },
      confirmButton = {
        Button(
          onClick = {
            viewModel.clearTempFiles()
            showClearTempDialog = false
          }
        ) { Text("Clear") }
      },
      dismissButton = { TextButton(onClick = { showClearTempDialog = false }) { Text("Cancel") } },
    )
  }
}
