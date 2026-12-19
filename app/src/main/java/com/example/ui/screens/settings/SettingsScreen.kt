package com.example.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppPreferences
import com.example.domain.model.IconPackStyle
import com.example.ui.theme.LocalAppAppearance

@Composable
fun SettingsScreen(
  onOpenCategory: (SettingsCategory) -> Unit = {},
  modifier: Modifier = Modifier,
  viewModel: SettingsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val prefs = state.preferences
  val appearance = LocalAppAppearance.current
  val haptics = LocalHapticFeedback.current
  val snackbarHostState = remember { SnackbarHostState() }
  var searchQuery by rememberSaveable { mutableStateOf("") }

  LaunchedEffect(Unit) { viewModel.refreshSystemMetrics() }

  LaunchedEffect(state.statusMessage) {
    state.statusMessage?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearMessage()
    }
  }

  val groupedCategories = remember(searchQuery) {
    val filtered =
      if (searchQuery.isBlank()) SettingsCategory.entries
      else {
        val q = searchQuery.trim()
        SettingsCategory.entries.filter {
          it.title.contains(q, ignoreCase = true) ||
            it.subtitle.contains(q, ignoreCase = true) ||
            it.sectionGroup.contains(q, ignoreCase = true)
        }
      }
    val groupOrder = listOf("Personalize", "Reading", "Documents", "System", "More")
    groupOrder.mapNotNull { group ->
      val entries = filtered.filter { it.sectionGroup == group }
      if (entries.isEmpty()) null else group to entries
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("settings_dashboard"),
      contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
    ) {
      item {
        Text(
          text = "Settings",
          style = MaterialTheme.typography.headlineMedium,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )
      }

      item {
        TextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search settings") },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Clear search",
                )
              }
            }
          },
          singleLine = true,
          shape = MaterialTheme.shapes.extraLarge,
          colors =
            TextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              focusedIndicatorColor = Color.Transparent,
              unfocusedIndicatorColor = Color.Transparent,
              disabledIndicatorColor = Color.Transparent,
            ),
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 4.dp)
              .testTag("settings_search_input"),
        )
      }

      if (groupedCategories.isEmpty()) {
        item {
          Text(
            text = "No settings match \"$searchQuery\"",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 32.dp),
          )
        }
      }

      items(groupedCategories, key = { it.first }) { (groupTitle, categories) ->
        Column(modifier = Modifier.padding(top = 18.dp)) {
          Text(
            text = groupTitle,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
          )
          Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
          ) {
            Column {
              categories.forEachIndexed { idx, category ->
                val summary = categorySummary(category, prefs, state)
                val icon =
                  if (prefs.iconStyle == IconPackStyle.ROUNDED) category.roundedIcon
                  else category.outlinedIcon

                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .heightIn(min = appearance.minTouchTarget.coerceAtLeast(62.dp))
                      .clickable {
                        if (appearance.hapticFeedbackEnabled) {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onOpenCategory(category)
                      }
                      .padding(horizontal = 16.dp, vertical = 12.dp)
                      .testTag("settings_category_${category.name}"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                  Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = category.title,
                      style = MaterialTheme.typography.bodyLarge,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = summary,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open ${category.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(20.dp),
                  )
                }
                if (idx < categories.lastIndex) {
                  HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(start = 56.dp, end = 16.dp),
                  )
                }
              }
            }
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(24.dp))
        Text(
          text = "FolioPDF ${state.appBuildMetadata.versionName}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
          modifier = Modifier.padding(horizontal = 24.dp),
        )
      }
    }
  }
}

private fun categorySummary(
  category: SettingsCategory,
  prefs: AppPreferences,
  state: SettingsUiState,
): String {
  return when (category) {
    SettingsCategory.APPEARANCE -> {
      val palette = if (prefs.dynamicColors) "Dynamic color" else prefs.accentPreset.label
      "${prefs.themeMode.label} · $palette"
    }
    SettingsCategory.TOOLBAR_CONTROLS -> {
      val count = prefs.toolbarActionOrder.size - prefs.hiddenToolbarActions.size
      "$count buttons shown"
    }
    SettingsCategory.PDF_READER ->
      "${prefs.pageLayout.label} · ${(prefs.defaultZoom * 100).toInt()}% zoom"
    SettingsCategory.READING_EXPERIENCE -> prefs.readerReadingMode.label
    SettingsCategory.FILE_MANAGEMENT ->
      "${prefs.defaultFileView.label} view · Sort by ${prefs.defaultSortBy.label.lowercase()}"
    SettingsCategory.PDF_PROCESSING ->
      "${prefs.defaultCompressionPreset.label} · ${prefs.defaultPageSize.label.substringBefore(" (")}"
    SettingsCategory.PRIVACY_SECURITY ->
      if (prefs.appLockEnabled) "App lock on" else "App lock off"
    SettingsCategory.NOTIFICATIONS ->
      if (state.notificationPermissionGranted) "Enabled" else "Off in system settings"
    SettingsCategory.STORAGE_PERFORMANCE ->
      "${state.storageUsage.documentCount} files · ${prefs.renderQuality.label}"
    SettingsCategory.ACCESSIBILITY ->
      if (prefs.fontScaleMultiplier != 1.0f) "Text ${(prefs.fontScaleMultiplier * 100).toInt()}%"
      else "Default text size"
    SettingsCategory.ABOUT -> "Version ${state.appBuildMetadata.versionName}"
  }
}
