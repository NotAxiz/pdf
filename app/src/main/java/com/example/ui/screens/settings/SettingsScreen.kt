package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
    val groupOrder =
      listOf("Visuals & Controls", "Reading", "Workspace & Tools", "System & Safety", "Support & Info")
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
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Settings", style = MaterialTheme.typography.headlineMedium)
          Text(
            text = "Personalize your theme, reader canvas, tools, and security",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Summary Hero Card
      item {
        Surface(
          onClick = {
            if (appearance.hapticFeedbackEnabled) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onOpenCategory(SettingsCategory.APPEARANCE)
          },
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
          modifier = Modifier.fillMaxWidth().testTag("settings_appearance_hero"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Box(
              modifier =
                Modifier.size(46.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Theme Studio & Live Preview",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text =
                  "${prefs.themeMode.label}  ${if (prefs.dynamicColors) "Material You" else prefs.accentPreset.label}  ${prefs.cornerRadiusDp}dp radius",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (prefs.appLockEnabled) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "App lock enabled",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "Open Appearance",
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Find any setting category...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          shape = MaterialTheme.shapes.large,
          modifier = Modifier.fillMaxWidth().testTag("settings_search_input"),
        )
      }

      items(groupedCategories, key = { it.first }) { (groupTitle, categories) ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = groupTitle,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
          )
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
          ) {
            Column {
              categories.forEachIndexed { idx, category ->
                val badge = categoryStatusBadge(category, prefs, state)
                val icon =
                  if (prefs.iconStyle == IconPackStyle.ROUNDED) category.roundedIcon
                  else category.outlinedIcon

                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .heightIn(min = appearance.minTouchTarget.coerceAtLeast(64.dp))
                      .clickable {
                        if (appearance.hapticFeedbackEnabled) {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onOpenCategory(category)
                      }
                      .padding(horizontal = 14.dp, vertical = 12.dp)
                      .testTag("settings_category_${category.name}"),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.size(40.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = category.title,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text = category.subtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (badge != null) {
                    Surface(
                      shape = MaterialTheme.shapes.small,
                      color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                      Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                      )
                    }
                  }
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open ${category.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (idx < categories.lastIndex) {
                  HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f),
                    modifier = Modifier.padding(start = 66.dp, end = 14.dp),
                  )
                }
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

private fun categoryStatusBadge(
  category: SettingsCategory,
  prefs: AppPreferences,
  state: SettingsUiState,
): String? {
  return when (category) {
    SettingsCategory.APPEARANCE -> prefs.themeMode.label.substringBefore(" ")
    SettingsCategory.PDF_READER -> "${(prefs.defaultZoom * 100).toInt()}%"
    SettingsCategory.READING_EXPERIENCE -> prefs.readerReadingMode.label.substringBefore(" ")
    SettingsCategory.TOOLBAR_CONTROLS ->
      "${prefs.toolbarActionOrder.size - prefs.hiddenToolbarActions.size} shown"
    SettingsCategory.FILE_MANAGEMENT -> prefs.defaultFileView.label
    SettingsCategory.PDF_PROCESSING -> prefs.defaultCompressionPreset.label.substringBefore(" ")
    SettingsCategory.AI_ASSISTANT -> if (prefs.aiEnabled) "On" else "Off"
    SettingsCategory.PRIVACY_SECURITY -> if (prefs.appLockEnabled) "Locked" else "Open"
    SettingsCategory.NOTIFICATIONS ->
      if (state.notificationPermissionGranted) "Allowed" else "Muted"
    SettingsCategory.STORAGE_PERFORMANCE -> "${state.storageUsage.documentCount} docs"
    SettingsCategory.ACCESSIBILITY -> "${(prefs.fontScaleMultiplier * 100).toInt()}%"
    SettingsCategory.ABOUT -> "v${state.appBuildMetadata.versionName}"
  }
}
