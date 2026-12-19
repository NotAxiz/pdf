package com.example.ui.screens.settings

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DragHandle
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.domain.model.AppPreferences
import com.example.domain.model.ToolbarLabelMode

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
  val itemHeightPx = with(LocalDensity.current) { 62.dp.toPx() }
  val visibleCount = actions.count { it !in prefs.hiddenToolbarActions }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("toolbar_settings_list"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      PreferenceGroup(title = "Style") {
        PreferenceSegmentedRow(
          title = "Button labels",
          options = ToolbarLabelMode.entries,
          selected = prefs.toolbarLabelMode,
          labelFor = {
            when (it) {
              ToolbarLabelMode.ICON_AND_LABEL -> "Icons + text"
              ToolbarLabelMode.ICON_ONLY -> "Icons only"
            }
          },
          onSelect = viewModel::setToolbarLabelMode,
        )
        GroupDivider()
        PreferenceSwitchRow(
          title = "Compact height",
          checked = prefs.compactToolbar,
          onCheckedChange = viewModel::setCompactToolbar,
        )
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "BUTTONS ORDER",
          style =
            MaterialTheme.typography.labelMedium.copy(
              letterSpacing = 0.9.sp,
              fontWeight = FontWeight.SemiBold,
            ),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "$visibleCount of ${actions.size} shown",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
        shape = RoundedCornerShape(20.dp),
        color =
          if (isDragging) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surfaceContainerLow,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.DragHandle,
            contentDescription = "Drag to reorder ${action.label}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(20.dp),
          )
          Icon(
            imageVector = iconForToolbarAction(action, true),
            contentDescription = null,
            tint =
              if (visible) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = action.label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
            color =
              if (visible) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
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
  }
}
