package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.CardAppearanceStyle
import com.example.ui.theme.LocalAppAppearance
import kotlin.math.roundToInt

@Composable
fun PreferenceGroup(
  title: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  trailing: (@Composable () -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val appearance = LocalAppAppearance.current
  val innerContent: @Composable ColumnScope.() -> Unit = {
    Column(
      modifier = Modifier.fillMaxWidth().padding(appearance.cardPadding + 2.dp),
      verticalArrangement = Arrangement.spacedBy(appearance.itemSpacing),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.size(34.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          Column {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            if (subtitle != null) {
              Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        if (trailing != null) trailing()
      }
      content()
    }
  }

  when (appearance.cardStyle) {
    CardAppearanceStyle.FILLED ->
      Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
        content = { Column(content = innerContent) },
      )
    CardAppearanceStyle.OUTLINED ->
      OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        content = innerContent,
      )
    CardAppearanceStyle.ELEVATED ->
      ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        content = innerContent,
      )
  }
}

@Composable
fun GroupDivider() {
  HorizontalDivider(
    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
    modifier = Modifier.padding(vertical = 2.dp),
  )
}

@Composable
fun PreferenceSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  testTag: String? = null,
) {
  val appearance = LocalAppAppearance.current
  val haptics = LocalHapticFeedback.current

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = appearance.minTouchTarget)
        .clip(MaterialTheme.shapes.small)
        .clickable(enabled = enabled) {
          if (appearance.hapticFeedbackEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          }
          onCheckedChange(!checked)
        }
        .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color =
          if (enabled) MaterialTheme.colorScheme.onSurface
          else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.5f),
      )
    }
    Switch(
      checked = checked,
      enabled = enabled,
      onCheckedChange = { next ->
        if (appearance.hapticFeedbackEnabled) {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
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
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        if (subtitle != null) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
      ) {
        Text(
          text = valueLabel,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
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
  val appearance = LocalAppAppearance.current
  val haptics = LocalHapticFeedback.current

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(text = title, style = MaterialTheme.typography.titleSmall)
    if (subtitle != null) {
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      options.forEach { option ->
        val isSelected = option == selected
        FilterChip(
          selected = isSelected,
          onClick = {
            if (appearance.hapticFeedbackEnabled) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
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
            Modifier.heightIn(min = appearance.minTouchTarget).let { mod ->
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
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null,
  trailingBadge: String? = null,
  destructive: Boolean = false,
  testTag: String? = null,
) {
  val appearance = LocalAppAppearance.current
  val rowModifier =
    modifier
      .fillMaxWidth()
      .heightIn(min = appearance.minTouchTarget)
      .clip(MaterialTheme.shapes.small)
      .clickable(onClick = onClick)
      .padding(vertical = 6.dp, horizontal = 2.dp)
      .let { if (testTag != null) it.testTag(testTag) else it }

  Row(
    modifier = rowModifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f).padding(end = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint =
            if (destructive) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color =
            if (destructive) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      if (trailingBadge != null) {
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
          Text(
            text = trailingBadge,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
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
                .clip(MaterialTheme.shapes.medium)
                .background(previewColor)
                .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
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
            label = { Text("Hex (#RRGGBB)") },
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
                      else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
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

        Column {
          Text("Red: $red", style = MaterialTheme.typography.labelSmall)
          Slider(
            value = red.toFloat(),
            onValueChange = {
              red = it.roundToInt()
              hexText = String.format("%02X%02X%02X", red, green, blue)
            },
            valueRange = 0f..255f,
          )
          Text("Green: $green", style = MaterialTheme.typography.labelSmall)
          Slider(
            value = green.toFloat(),
            onValueChange = {
              green = it.roundToInt()
              hexText = String.format("%02X%02X%02X", red, green, blue)
            },
            valueRange = 0f..255f,
          )
          Text("Blue: $blue", style = MaterialTheme.typography.labelSmall)
          Slider(
            value = blue.toFloat(),
            onValueChange = {
              blue = it.roundToInt()
              hexText = String.format("%02X%02X%02X", red, green, blue)
            },
            valueRange = 0f..255f,
          )
        }
      }
    },
    confirmButton = {
      Button(onClick = { onConfirm(computedArgb) }) { Text("Apply Color") }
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
    0xFF1B3B5AL,
    0xFFB53D24L,
    0xFF236459L,
    0xFF3949ABL,
    0xFF8F5400L,
    0xFF6B3878L,
    0xFFF9F8F5L,
    0xFF111417L,
    0xFFF5EAD4L,
    0xFF000000L,
  )
