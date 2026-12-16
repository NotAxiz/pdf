package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.MenuOpen
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.domain.model.AppPreferences
import com.example.domain.model.IconPackStyle
import com.example.domain.model.PdfToolId
import com.example.domain.model.ReaderToolbarAction
import com.example.domain.model.ToolbarLabelMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolbarSettingsContent(
  prefs: AppPreferences,
  viewModel: SettingsViewModel,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val actions = prefs.toolbarActionOrder
  var draggingIndex by remember { mutableIntStateOf(-1) }
  var dragOffsetY by remember { mutableFloatStateOf(0f) }
  val itemHeightPx = with(LocalDensity.current) { 64.dp.toPx() }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("toolbar_settings_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item { ToolbarLivePreviewCard(prefs = prefs) }

    item {
      PreferenceGroup(
        title = "Bottom Toolbar Layout",
        subtitle = "Customize button presentation and toolbar footprint",
        icon = Icons.Rounded.Tune,
      ) {
        PreferenceChipGroup(
          title = "Button label mode",
          options = ToolbarLabelMode.entries,
          selected = prefs.toolbarLabelMode,
          labelFor = { it.label },
          onSelect = viewModel::setToolbarLabelMode,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Compact toolbar mode",
          subtitle = "Tighter vertical padding and icon spacing in the reader",
          checked = prefs.compactToolbar,
          onCheckedChange = viewModel::setCompactToolbar,
        )
      }
    }

    item {
      PreferenceGroup(
        title = "Toolbar Actions Order",
        subtitle = "Long-press & drag handle or tap arrows to reorder; toggle to show/hide",
        icon = Icons.Rounded.ViewCarousel,
      ) {
        Text(
          text = "Visible: ${actions.size - prefs.hiddenToolbarActions.size} of ${actions.size}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    itemsIndexed(actions, key = { _, action -> action.name }) { index, action ->
      val visible = action !in prefs.hiddenToolbarActions
      val isDragging = draggingIndex == index

      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
              translationY = if (isDragging) dragOffsetY else 0f
              scaleX = if (isDragging) 1.02f else 1f
              scaleY = if (isDragging) 1.02f else 1f
            }
            .pointerInput(index, actions) {
              detectDragGesturesAfterLongPress(
                onDragStart = {
                  draggingIndex = index
                  dragOffsetY = 0f
                  if (prefs.hapticFeedbackEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  }
                },
                onDragEnd = {
                  draggingIndex = -1
                  dragOffsetY = 0f
                },
                onDragCancel = {
                  draggingIndex = -1
                  dragOffsetY = 0f
                },
                onDrag = { change, dragAmount ->
                  change.consume()
                  dragOffsetY += dragAmount.y
                  val stepShift = (dragOffsetY / itemHeightPx).toInt()
                  if (stepShift != 0 && draggingIndex in actions.indices) {
                    val target = (draggingIndex + stepShift).coerceIn(0, actions.lastIndex)
                    if (target != draggingIndex) {
                      viewModel.moveToolbarAction(draggingIndex, target)
                      draggingIndex = target
                      dragOffsetY -= stepShift * itemHeightPx
                    }
                  }
                },
              )
            },
        shape = MaterialTheme.shapes.medium,
        color =
          if (isDragging) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
          else MaterialTheme.colorScheme.surfaceContainerLow,
        border =
          BorderStroke(
            width = if (isDragging) 1.5.dp else 1.dp,
            color =
              if (isDragging) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
          ),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.DragHandle,
            contentDescription = "Drag to reorder ${action.label}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
          Icon(
            imageVector = iconForToolbarAction(action, prefs.iconStyle == IconPackStyle.ROUNDED),
            contentDescription = null,
            tint =
              if (visible) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = action.label,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
            color =
              if (visible) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
          )
          IconButton(
            onClick = { viewModel.moveToolbarAction(index, (index - 1).coerceAtLeast(0)) },
            enabled = index > 0,
          ) {
            Icon(
              imageVector = Icons.Rounded.ArrowUpward,
              contentDescription = "Move ${action.label} up",
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = {
              viewModel.moveToolbarAction(index, (index + 1).coerceAtMost(actions.lastIndex))
            },
            enabled = index < actions.lastIndex,
          ) {
            Icon(
              imageVector = Icons.Rounded.ArrowDownward,
              contentDescription = "Move ${action.label} down",
              modifier = Modifier.size(18.dp),
            )
          }
          Switch(
            checked = visible,
            onCheckedChange = { viewModel.toggleToolbarActionVisibility(action) },
          )
        }
      }
    }

    item {
      PreferenceGroup(
        title = "Frequently Used Quick Tools",
        subtitle = "Choose which tools appear in the Home screen Quick Actions strip",
        icon = Icons.Rounded.Build,
      ) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          PdfToolId.entries.take(14).forEach { tool ->
            val selected = tool in prefs.quickAccessTools
            FilterChip(
              selected = selected,
              onClick = { viewModel.toggleQuickAccessTool(tool) },
              label = { Text(tool.title) },
            )
          }
        }
      }
    }

    item {
      PreferenceGroup(
        title = "Quick Action Overflow Menu",
        subtitle = "Pin secondary shortcuts inside the reader overflow menu",
        icon = Icons.Rounded.MenuOpen,
      ) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ReaderToolbarAction.entries.forEach { action ->
            FilterChip(
              selected = action in prefs.quickActionMenuItems,
              onClick = { viewModel.toggleQuickActionMenuItem(action) },
              label = { Text(action.label) },
            )
          }
        }
      }
    }
  }
}
