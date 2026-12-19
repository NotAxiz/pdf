package com.example.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppPreferences

@Composable
fun SettingsScreen(
  onOpenCategory: (SettingsCategory) -> Unit = {},
  modifier: Modifier = Modifier,
  viewModel: SettingsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val prefs = state.preferences
  val haptics = LocalHapticFeedback.current
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) { viewModel.refreshSystemMetrics() }

  LaunchedEffect(state.statusMessage) {
    state.statusMessage?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearMessage()
    }
  }

  val groupedCategories = remember {
    val groupOrder = listOf("LOOK & FEEL", "READING", "DOCUMENTS", "SYSTEM")
    groupOrder.mapNotNull { group ->
      val entries = SettingsCategory.entries.filter { it.sectionGroup == group }
      if (entries.isEmpty()) null else group to entries
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("settings_dashboard"),
      contentPadding = PaddingValues(top = 18.dp, bottom = 104.dp),
    ) {
      item {
        Text(
          text = "Settings",
          style = MaterialTheme.typography.headlineLarge,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )
      }

      items(groupedCategories, key = { it.first }) { (groupTitle, categories) ->
        Column(modifier = Modifier.padding(top = 18.dp)) {
          Text(
            text = groupTitle,
            style =
              MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 0.9.sp,
                fontWeight = FontWeight.SemiBold,
              ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
          )
          Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
          ) {
            Column {
              categories.forEachIndexed { idx, category ->
                val valueLabel = categoryValueLabel(category, prefs, state)
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .heightIn(min = 66.dp)
                      .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenCategory(category)
                      }
                      .padding(horizontal = 16.dp, vertical = 12.dp)
                      .testTag("settings_category_${category.name}"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                  Icon(
                    imageVector = category.roundedIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = category.title,
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = category.subtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    if (valueLabel.isNotBlank()) {
                      Text(
                        text = valueLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                      )
                    }
                    Icon(
                      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                      contentDescription = "Open ${category.title}",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
                if (idx < categories.lastIndex) {
                  HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(start = 54.dp, end = 16.dp),
                  )
                }
              }
            }
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(22.dp))
        Text(
          text = "FolioPDF ${state.appBuildMetadata.versionName}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
          modifier = Modifier.padding(horizontal = 24.dp),
        )
      }
    }
  }
}

private fun categoryValueLabel(
  category: SettingsCategory,
  prefs: AppPreferences,
  state: SettingsUiState,
): String {
  return when (category) {
    SettingsCategory.APPEARANCE -> prefs.themeMode.label
    SettingsCategory.PDF_READER ->
      when (prefs.readerReadingMode) {
        com.example.domain.model.ReaderReadingMode.STANDARD -> "Paper"
        com.example.domain.model.ReaderReadingMode.NIGHT -> "Night"
        com.example.domain.model.ReaderReadingMode.SEPIA -> "Sepia"
        com.example.domain.model.ReaderReadingMode.EYE_COMFORT -> "Warm"
        com.example.domain.model.ReaderReadingMode.CUSTOM -> "Custom"
      }
    SettingsCategory.TOOLBAR_CONTROLS ->
      "${prefs.toolbarActionOrder.size - prefs.hiddenToolbarActions.size}"
    SettingsCategory.FILE_MANAGEMENT -> prefs.defaultFileView.label
    SettingsCategory.PDF_PROCESSING ->
      prefs.defaultPageSize.label.substringBefore(" (")
    SettingsCategory.PRIVACY_SECURITY ->
      if (prefs.appLockEnabled) "Locked" else "Off"
    SettingsCategory.STORAGE_PERFORMANCE ->
      "${state.storageUsage.documentCount} files"
    SettingsCategory.ABOUT -> "v${state.appBuildMetadata.versionName}"
  }
}
