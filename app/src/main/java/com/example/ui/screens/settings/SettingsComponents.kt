package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Clean grouped settings section matching the editorial reference:
 * tracked uppercase section header above a borderless rounded tonal group card.
 */
@Composable
fun PreferenceGroup(
  title: String,
  modifier: Modifier = Modifier,
  trailing: (@Composable () -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = title.uppercase(),
        style =
          MaterialTheme.typography.labelMedium.copy(
            letterSpacing = 0.9.sp,
            fontWeight = FontWeight.SemiBold,
          ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (trailing != null) trailing()
    }

    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
      )
    }
  }
}

@Composable
fun GroupDivider(modifier: Modifier = Modifier) {
  HorizontalDivider(
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
    modifier = modifier.padding(vertical = 2.dp),
  )
}

@Composable
fun PreferenceSwitchRow(
  title: String,
  subtitle: String? = null,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null,
  enabled: Boolean = true,
  testTag: String? = null,
) {
  val haptics = LocalHapticFeedback.current

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 54.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(enabled = enabled) {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onCheckedChange(!checked)
        }
        .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f).padding(end = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint =
            if (enabled) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
          modifier = Modifier.size(22.dp),
        )
      }
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyLarge,
          color =
            if (enabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color =
              MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 0.9f else 0.45f),
          )
        }
      }
    }
    Switch(
      checked = checked,
      enabled = enabled,
      onCheckedChange = { next ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onCheckedChange(next)
      },
      modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
    )
  }
}

@Composable
fun PreferenceSliderRow(
  title: String,
  valueLabel: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
  steps: Int = 0,
  subtitle: String? = null,
  enabled: Boolean = true,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Text(
        text = valueLabel,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Slider(
      value = value.coerceIn(valueRange.start, valueRange.endInclusive),
      onValueChange = onValueChange,
      valueRange = valueRange,
      steps = steps,
      enabled = enabled,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> PreferenceSegmentedRow(
  title: String,
  options: List<T>,
  selected: T,
  labelFor: (T) -> String,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  testTagPrefix: String? = null,
) {
  val haptics = LocalHapticFeedback.current

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(text = title, style = MaterialTheme.typography.bodyLarge)
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
      options.forEachIndexed { index, option ->
        val isSelected = option == selected
        SegmentedButton(
          selected = isSelected,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelect(option)
          },
          shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
          icon = {},
          modifier =
            Modifier.heightIn(min = 48.dp).let { mod ->
              if (testTagPrefix != null) mod.testTag("${testTagPrefix}_${option.toString()}") else mod
            },
          label = {
            Text(
              text = labelFor(option),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              style = MaterialTheme.typography.labelMedium,
            )
          },
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> PreferenceChipGroup(
  title: String,
  options: List<T>,
  selected: T,
  labelFor: (T) -> String,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  testTagPrefix: String? = null,
) {
  val haptics = LocalHapticFeedback.current

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(text = title, style = MaterialTheme.typography.bodyLarge)
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      options.forEach { option ->
        val isSelected = option == selected
        FilterChip(
          selected = isSelected,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelect(option)
          },
          leadingIcon =
            if (isSelected) {
              {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              }
            } else null,
          label = { Text(labelFor(option), maxLines = 1) },
          modifier =
            Modifier.heightIn(min = 48.dp).let { mod ->
              if (testTagPrefix != null) mod.testTag("${testTagPrefix}_${option.toString()}") else mod
            },
        )
      }
    }
  }
}

@Composable
fun PreferenceActionRow(
  title: String,
  subtitle: String? = null,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null,
  trailingBadge: String? = null,
  destructive: Boolean = false,
  testTag: String? = null,
) {
  val rowModifier =
    modifier
      .fillMaxWidth()
      .heightIn(min = 54.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp)
      .let { if (testTag != null) it.testTag(testTag) else it }

  Row(
    modifier = rowModifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f).padding(end = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint =
            if (destructive) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(22.dp),
        )
      }
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyLarge,
          color =
            if (destructive) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurface,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (!trailingBadge.isNullOrBlank()) {
        Text(
          text = trailingBadge,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerDialog(
  title: String,
  initialArgb: Long,
  swatches: List<Long> = defaultColorSwatches,
  allowResetToDefault: Boolean = false,
  onResetDefault: (() -> Unit)? = null,
  onDismiss: () -> Unit,
  onConfirm: (Long) -> Unit,
) {
  val initialColor = Color(initialArgb)
  var red by remember { mutableIntStateOf((initialColor.red * 255f).roundToInt().coerceIn(0, 255)) }
  var green by remember { mutableIntStateOf((initialColor.green * 255f).roundToInt().coerceIn(0, 255)) }
  var blue by remember { mutableIntStateOf((initialColor.blue * 255f).roundToInt().coerceIn(0, 255)) }
  var hexText by remember {
    mutableStateOf(String.format("%02X%02X%02X", red, green, blue))
  }

  val previewColor = Color(red / 255f, green / 255f, blue / 255f, 1f)
  val computedArgb = (0xFFL shl 24) or (red.toLong() shl 16) or (green.toLong() shl 8) or blue.toLong()

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(previewColor)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
          )
          OutlinedTextField(
            value = hexText,
            onValueChange = { raw ->
              val cleaned = raw.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
              hexText = cleaned
              if (cleaned.length == 6) {
                red = cleaned.substring(0, 2).toInt(16)
                green = cleaned.substring(2, 4).toInt(16)
                blue = cleaned.substring(4, 6).toInt(16)
              }
            },
            label = { Text("Hex") },
            prefix = { Text("#") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          swatches.forEach { swatchArgb ->
            val selected = (swatchArgb and 0xFFFFFFL) == (computedArgb and 0xFFFFFFL)
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .background(Color(swatchArgb))
                  .border(
                    width = if (selected) 3.dp else 1.dp,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outlineVariant,
                    shape = CircleShape,
                  )
                  .clickable {
                    val c = Color(swatchArgb)
                    red = (c.red * 255f).roundToInt()
                    green = (c.green * 255f).roundToInt()
                    blue = (c.blue * 255f).roundToInt()
                    hexText = String.format("%02X%02X%02X", red, green, blue)
                  },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = { onConfirm(computedArgb) }) { Text("Apply") }
    },
    dismissButton = {
      Row {
        if (allowResetToDefault && onResetDefault != null) {
          TextButton(
            onClick = {
              onResetDefault()
              onDismiss()
            }
          ) { Text("Reset") }
        }
        TextButton(onClick = onDismiss) { Text("Cancel") }
      }
    },
  )
}

private val defaultColorSwatches =
  listOf(
    0xFF6B5335L,
    0xFFB53D24L,
    0xFF236459L,
    0xFF3949ABL,
    0xFF8F5400L,
    0xFF6B3878L,
    0xFFF9F8F5L,
    0xFF141210L,
  )
