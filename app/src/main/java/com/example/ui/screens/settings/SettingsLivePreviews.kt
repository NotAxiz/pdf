package com.example.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AiExplanationStyle
import com.example.domain.model.AiResponseLength
import com.example.domain.model.AiSummaryDetail
import com.example.domain.model.AppPreferences
import com.example.domain.model.ButtonAppearanceStyle
import com.example.domain.model.CardAppearanceStyle
import com.example.domain.model.FileGroupBy
import com.example.domain.model.FileViewMode
import com.example.domain.model.FolderDisplayStyle
import com.example.domain.model.IconPackStyle
import com.example.domain.model.ImageScaleMode
import com.example.domain.model.LayoutDirectionPref
import com.example.domain.model.NavBarStyle
import com.example.domain.model.OutputNamingPattern
import com.example.domain.model.PageLayoutMode
import com.example.domain.model.PageOrientation
import com.example.domain.model.PdfPageSize
import com.example.domain.model.ReaderFitMode
import com.example.domain.model.ReaderReadingMode
import com.example.domain.model.ReaderToolbarAction
import com.example.domain.model.ReadingDirection
import com.example.domain.model.ToolbarAppearanceStyle
import com.example.domain.model.ToolbarLabelMode
import com.example.domain.model.UiDensity
import com.example.ui.theme.FolioPdfTheme

@Composable
fun AppearanceLivePreviewPanel(
  previewPrefs: AppPreferences,
  modifier: Modifier = Modifier,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var previewSwitchOn by remember { mutableStateOf(true) }
  var previewQuery by remember { mutableStateOf("Quarterly Report") }
  var previewNavIndex by remember { mutableIntStateOf(0) }
  var showSampleDialog by remember { mutableStateOf(false) }

  FolioPdfTheme(preferences = previewPrefs) {
    Surface(
      modifier = modifier.fillMaxWidth().testTag("appearance_live_preview"),
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.background,
      border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Preview Header Toolbar reflecting ToolbarAppearanceStyle
        val headerBg =
          when (previewPrefs.toolbarStyle) {
            ToolbarAppearanceStyle.SURFACE -> MaterialTheme.colorScheme.surfaceContainerLow
            ToolbarAppearanceStyle.PRIMARY_TINT -> MaterialTheme.colorScheme.primaryContainer
            ToolbarAppearanceStyle.MINIMAL -> MaterialTheme.colorScheme.background
          }
        val headerFg =
          if (previewPrefs.toolbarStyle == ToolbarAppearanceStyle.PRIMARY_TINT) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurface
          }

        Surface(color = headerBg, modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector =
                  if (previewPrefs.iconStyle == IconPackStyle.ROUNDED) Icons.Rounded.PictureAsPdf
                  else Icons.Outlined.PictureAsPdf,
                contentDescription = null,
                tint = headerFg,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Live Studio Preview",
                style = MaterialTheme.typography.titleSmall,
                color = headerFg,
              )
            }
            Surface(
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Text(
                text = previewPrefs.themeMode.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }

        TabRow(
          selectedTabIndex = selectedTab,
          containerColor = MaterialTheme.colorScheme.surface,
        ) {
          listOf("Controls", "PDF Card", "Colors").forEachIndexed { idx, label ->
            Tab(
              selected = selectedTab == idx,
              onClick = { selectedTab = idx },
              text = { Text(label, maxLines = 1) },
            )
          }
        }

        val innerPad = if (previewPrefs.uiDensity == UiDensity.COMPACT) 10.dp else 14.dp
        val gap = if (previewPrefs.uiDensity == UiDensity.COMPACT) 8.dp else 12.dp

        Column(
          modifier = Modifier.fillMaxWidth().padding(innerPad),
          verticalArrangement = Arrangement.spacedBy(gap),
        ) {
          when (selectedTab) {
            0 -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                PreviewButtonByStyle(
                  style = previewPrefs.buttonStyle,
                  label = "Action",
                  onClick = { showSampleDialog = true },
                  modifier = Modifier.weight(1f),
                )
                FilledTonalButton(
                  onClick = { showSampleDialog = true },
                  shape = MaterialTheme.shapes.medium,
                  modifier = Modifier.weight(1f),
                ) {
                  Text("Dialog", maxLines = 1)
                }
                Switch(checked = previewSwitchOn, onCheckedChange = { previewSwitchOn = it })
              }

              OutlinedTextField(
                value = previewQuery,
                onValueChange = { previewQuery = it },
                label = { Text("Sample Search Field") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                leadingIcon = {
                  Icon(
                    imageVector =
                      if (previewPrefs.iconStyle == IconPackStyle.ROUNDED) Icons.Rounded.Search
                      else Icons.Outlined.Search,
                    contentDescription = null,
                  )
                },
                modifier = Modifier.fillMaxWidth(),
              )
            }

            1 -> {
              PreviewStyledCard(style = previewPrefs.cardStyle) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(innerPad),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(width = 44.dp, height = 56.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector =
                          if (previewPrefs.iconStyle == IconPackStyle.ROUNDED)
                            Icons.Rounded.PictureAsPdf
                          else Icons.Outlined.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                    }
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Annual_Architecture_Spec.pdf",
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "24 pages  2.4 MB  Workspace",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Icon(
                    imageVector =
                      if (previewPrefs.iconStyle == IconPackStyle.ROUNDED) Icons.Rounded.Star
                      else Icons.Outlined.StarBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }

            else -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                ColorTokenSwatch("Primary", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                ColorTokenSwatch(
                  "Container",
                  MaterialTheme.colorScheme.primaryContainer,
                  Modifier.weight(1f),
                )
                ColorTokenSwatch("Surface", MaterialTheme.colorScheme.surface, Modifier.weight(1f))
                ColorTokenSwatch(
                  "Bg",
                  MaterialTheme.colorScheme.background,
                  Modifier.weight(1f),
                )
              }
            }
          }
        }

        // Bottom Navigation Preview
        val navItems =
          listOf(
            "Home" to (if (previewPrefs.iconStyle == IconPackStyle.ROUNDED) Icons.Rounded.Home else Icons.Outlined.Home),
            "Files" to (if (previewPrefs.iconStyle == IconPackStyle.ROUNDED) Icons.Rounded.Folder else Icons.Outlined.Folder),
            "Settings" to (if (previewPrefs.iconStyle == IconPackStyle.ROUNDED) Icons.Rounded.Settings else Icons.Outlined.Settings),
          )
        if (previewPrefs.navBarStyle == NavBarStyle.FLOATING) {
          Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
              navItems.forEachIndexed { idx, (label, icon) ->
                val selected = previewNavIndex == idx
                Surface(
                  onClick = { previewNavIndex = idx },
                  shape = MaterialTheme.shapes.large,
                  color =
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else Color.Transparent,
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = icon,
                      contentDescription = label,
                      tint =
                        if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(18.dp),
                    )
                    if (selected) {
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                    }
                  }
                }
              }
            }
          }
        } else {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            navItems.forEachIndexed { idx, (label, icon) ->
              NavigationBarItem(
                selected = previewNavIndex == idx,
                onClick = { previewNavIndex = idx },
                icon = { Icon(icon, contentDescription = label) },
                label =
                  if (previewPrefs.navBarStyle == NavBarStyle.LABELED) {
                    { Text(label, maxLines = 1) }
                  } else null,
                alwaysShowLabel = previewPrefs.navBarStyle == NavBarStyle.LABELED,
              )
            }
          }
        }
      }
    }

    if (showSampleDialog) {
      AlertDialog(
        onDismissRequest = { showSampleDialog = false },
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text("Sample Dialog") },
        text = {
          Text(
            "Dialogs automatically inherit your chosen surface tone, accent tint, and ${previewPrefs.cornerRadiusDp}dp corner curvature."
          )
        },
        confirmButton = {
          Button(onClick = { showSampleDialog = false }, shape = MaterialTheme.shapes.medium) {
            Text("Done")
          }
        },
      )
    }
  }
}

@Composable
private fun PreviewButtonByStyle(
  style: ButtonAppearanceStyle,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  when (style) {
    ButtonAppearanceStyle.FILLED ->
      Button(onClick = onClick, shape = MaterialTheme.shapes.medium, modifier = modifier) {
        Text(label, maxLines = 1)
      }
    ButtonAppearanceStyle.TONAL ->
      FilledTonalButton(onClick = onClick, shape = MaterialTheme.shapes.medium, modifier = modifier) {
        Text(label, maxLines = 1)
      }
    ButtonAppearanceStyle.OUTLINED ->
      OutlinedButton(onClick = onClick, shape = MaterialTheme.shapes.medium, modifier = modifier) {
        Text(label, maxLines = 1)
      }
  }
}

@Composable
private fun PreviewStyledCard(
  style: CardAppearanceStyle,
  content: @Composable () -> Unit,
) {
  when (style) {
    CardAppearanceStyle.FILLED ->
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        content = content,
      )
    CardAppearanceStyle.OUTLINED ->
      OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        content = { content() },
      )
    CardAppearanceStyle.ELEVATED ->
      ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
        content = { content() },
      )
  }
}

@Composable
private fun ColorTokenSwatch(label: String, color: Color, modifier: Modifier = Modifier) {
  val textColor = if (color.luminance() > 0.45f) Color(0xFF141619) else Color.White
  Surface(
    modifier = modifier.height(48.dp),
    shape = MaterialTheme.shapes.small,
    color = color,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = textColor)
    }
  }
}

@Composable
fun ReaderLivePreviewCard(
  prefs: AppPreferences,
  modifier: Modifier = Modifier,
) {
  val paperBg by
    animateColorAsState(
      targetValue =
        when (prefs.readerReadingMode) {
          ReaderReadingMode.STANDARD -> Color.White
          ReaderReadingMode.NIGHT -> Color(0xFF121418)
          ReaderReadingMode.SEPIA -> Color(0xFFF4E8CE)
          ReaderReadingMode.EYE_COMFORT -> Color(0xFFFAF3E0)
          ReaderReadingMode.CUSTOM -> Color(prefs.customPdfBgArgb)
        },
      label = "readerPaperBg",
    )

  val defaultInk =
    if (paperBg.luminance() < 0.45f) Color(0xFFE7E9EE)
    else if (prefs.readerReadingMode == ReaderReadingMode.SEPIA) Color(0xFF3D2E1E)
    else Color(0xFF1A1D21)

  val inkColor =
    if (prefs.readerReadingMode == ReaderReadingMode.CUSTOM && prefs.applyCustomPdfTextTint) {
      Color(prefs.customPdfTextTintArgb)
    } else defaultInk

  val effectiveZoom =
    when (prefs.readerFitMode) {
      ReaderFitMode.FIT_WIDTH -> 1.0f
      ReaderFitMode.FIT_PAGE -> 0.86f
      ReaderFitMode.CUSTOM_ZOOM -> prefs.defaultZoom.coerceIn(0.65f, 1.5f)
    }

  val isHorizontal = prefs.readingDirection == ReadingDirection.HORIZONTAL

  Surface(
    modifier = modifier.fillMaxWidth().testTag("reader_live_preview"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerHighest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Live Reader Preview",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text =
            "${prefs.readerFitMode.label}  ${(prefs.defaultZoom * 100).toInt()}%  ${prefs.pageTransition.label}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (prefs.showReadingProgress) {
        LinearProgressIndicator(progress = { 0.42f }, modifier = Modifier.fillMaxWidth().height(3.dp))
      }

      // Page viewport box
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(176.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(Color(0xFF1E2228).copy(alpha = 0.14f))
            .padding(10.dp),
        contentAlignment = Alignment.Center,
      ) {
        val gapDp = (prefs.pageSpacingDp / 2).coerceIn(2, 16).dp
        val pageWidthFraction = (0.72f * effectiveZoom).coerceIn(0.48f, 1.0f)

        @Composable
        fun SamplePage(pageNum: Int, modifier: Modifier = Modifier) {
          Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.extraSmall,
            color = paperBg,
            shadowElevation = 2.dp,
            border = BorderStroke(0.5.dp, Color.Gray.copy(alpha = 0.25f)),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
              horizontalAlignment =
                if (prefs.layoutDirectionPref == LayoutDirectionPref.RTL) Alignment.End
                else Alignment.Start,
            ) {
              Text(
                text = "Section $pageNum: Typography & Grid",
                fontSize = (11f * effectiveZoom.coerceAtLeast(0.85f)).sp,
                fontWeight = FontWeight.SemiBold,
                color = inkColor,
                textAlign =
                  if (prefs.layoutDirectionPref == LayoutDirectionPref.RTL) TextAlign.End
                  else TextAlign.Start,
              )
              Text(
                text =
                  "Previewing ${prefs.readerReadingMode.label} with ${prefs.pageSpacingDp}dp page spacing and ${prefs.layoutDirectionPref.label}.",
                fontSize = (9f * effectiveZoom.coerceAtLeast(0.8f)).sp,
                color = inkColor.copy(alpha = 0.82f),
                lineHeight = 12.sp,
                textAlign =
                  if (prefs.layoutDirectionPref == LayoutDirectionPref.RTL) TextAlign.End
                  else TextAlign.Start,
              )
              repeat(2) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth(if (it == 0) 0.9f else 0.65f)
                      .height(4.dp)
                      .background(inkColor.copy(alpha = 0.18f), MaterialTheme.shapes.extraSmall)
                )
              }
            }
          }
        }

        if (isHorizontal) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(gapDp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            SamplePage(pageNum = 1, modifier = Modifier.weight(1f).height(132.dp))
            if (prefs.pageLayout == PageLayoutMode.CONTINUOUS) {
              SamplePage(pageNum = 2, modifier = Modifier.width(64.dp).height(132.dp))
            }
          }
        } else {
          Column(
            verticalArrangement = Arrangement.spacedBy(gapDp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            SamplePage(pageNum = 1, modifier = Modifier.fillMaxWidth(pageWidthFraction).height(94.dp))
            if (prefs.pageLayout == PageLayoutMode.CONTINUOUS) {
              SamplePage(pageNum = 2, modifier = Modifier.fillMaxWidth(pageWidthFraction).height(44.dp))
            }
          }
        }

        if (prefs.showPageNumbers) {
          Surface(
            modifier = Modifier.align(Alignment.BottomEnd),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.85f),
          ) {
            Text(
              text = "4 / 18",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.inverseOnSurface,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
          }
        }

        if (prefs.showBookmarksPanel) {
          Surface(
            modifier = Modifier.align(Alignment.TopEnd),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Bookmark,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(12.dp),
              )
              Text("TOC", style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    }
  }
}

@Composable
fun ToolbarLivePreviewCard(
  prefs: AppPreferences,
  modifier: Modifier = Modifier,
) {
  val visibleActions =
    prefs.toolbarActionOrder.filterNot { it in prefs.hiddenToolbarActions }
  val isCompact = prefs.compactToolbar
  val showLabels = prefs.toolbarLabelMode == ToolbarLabelMode.ICON_AND_LABEL

  Surface(
    modifier = modifier.fillMaxWidth().testTag("toolbar_live_preview"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Live Reader Toolbar", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Text(
          text = "${visibleActions.size} visible  ${if (isCompact) "Compact" else "Standard"}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 8.dp, vertical = if (isCompact) 4.dp else 8.dp),
          horizontalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          visibleActions.forEach { action ->
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.padding(horizontal = if (isCompact) 4.dp else 6.dp),
            ) {
              Icon(
                imageVector = iconForToolbarAction(action, prefs.iconStyle == IconPackStyle.ROUNDED),
                contentDescription = action.label,
                modifier = Modifier.size(if (isCompact) 18.dp else 21.dp),
                tint = MaterialTheme.colorScheme.onSurface,
              )
              if (showLabels) {
                Text(
                  text = action.label,
                  style = MaterialTheme.typography.labelSmall,
                  maxLines = 1,
                )
              }
            }
          }
          if (prefs.quickActionMenuItems.isNotEmpty()) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.padding(horizontal = 6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.MoreHoriz,
                contentDescription = "Quick Menu",
                modifier = Modifier.size(if (isCompact) 18.dp else 21.dp),
                tint = MaterialTheme.colorScheme.primary,
              )
              if (showLabels) {
                Text("Menu (${prefs.quickActionMenuItems.size})", style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }
      }
    }
  }
}

fun iconForToolbarAction(action: ReaderToolbarAction, rounded: Boolean = true): ImageVector {
  return when (action) {
    ReaderToolbarAction.THUMBNAILS -> if (rounded) Icons.Rounded.ViewCarousel else Icons.Outlined.ViewCarousel
    ReaderToolbarAction.DIRECTION -> Icons.Rounded.SwapVert
    ReaderToolbarAction.LAYOUT -> Icons.Rounded.SwapHoriz
    ReaderToolbarAction.ZOOM -> if (rounded) Icons.Rounded.ZoomIn else Icons.Outlined.ZoomIn
    ReaderToolbarAction.BOOKMARK -> if (rounded) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder
    ReaderToolbarAction.SEARCH -> if (rounded) Icons.Rounded.Search else Icons.Outlined.Search
    ReaderToolbarAction.EDIT -> if (rounded) Icons.Rounded.Edit else Icons.Outlined.Edit
    ReaderToolbarAction.ROTATE -> if (rounded) Icons.Rounded.RotateRight else Icons.Outlined.RotateRight
    ReaderToolbarAction.FULLSCREEN -> Icons.Rounded.Fullscreen
    ReaderToolbarAction.PRINT -> if (rounded) Icons.Rounded.Print else Icons.Outlined.Print
    ReaderToolbarAction.SHARE -> if (rounded) Icons.Rounded.Share else Icons.Outlined.Share
    ReaderToolbarAction.ASK_AI -> if (rounded) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
  }
}

@Composable
fun FileManagerLivePreviewCard(
  prefs: AppPreferences,
  modifier: Modifier = Modifier,
) {
  val extSuffix = if (prefs.showFileExtensions) ".pdf" else ""
  val sampleFiles =
    buildList {
      add(Triple("Q4_Budget_Brief$extSuffix", "2.1 MB", "Today"))
      add(Triple("Signed_Contract$extSuffix", "840 KB", "Yesterday"))
      if (prefs.showHiddenFiles) {
        add(Triple(".draft_notes$extSuffix", "112 KB", "Hidden"))
      }
    }

  Surface(
    modifier = modifier.fillMaxWidth().testTag("files_live_preview"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Live File Browser Preview", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Text(
          text =
            "${prefs.defaultFileView.label}  ${prefs.defaultSortBy.label} ${if (prefs.defaultSortAscending) "Asc" else "Desc"}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (prefs.folderDisplayStyle == FolderDisplayStyle.CHIPS) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(selected = true, onClick = {}, label = { Text("All") })
          FilterChip(selected = false, onClick = {}, label = { Text(prefs.defaultSaveFolderName) })
        }
      } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.weight(1f),
          ) {
            Row(
              modifier = Modifier.padding(8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
              Text(prefs.defaultSaveFolderName, style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      }

      if (prefs.groupFilesBy != FileGroupBy.NONE) {
        Text(
          text =
            when (prefs.groupFilesBy) {
              FileGroupBy.DATE -> "Recent Group"
              FileGroupBy.TYPE -> "Standard PDFs"
              FileGroupBy.NAME -> "Q - S"
              FileGroupBy.NONE -> ""
            },
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      if (prefs.defaultFileView == FileViewMode.GRID) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val previewCols = prefs.gridColumnCount.coerceIn(2, 4)
          sampleFiles.take(previewCols).forEach { (name, size, date) ->
            Surface(
              modifier = Modifier.weight(1f),
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            ) {
              Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                  modifier =
                    Modifier.fillMaxWidth().aspectRatio(prefs.thumbnailSize.gridAspect),
                  shape = MaterialTheme.shapes.extraSmall,
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(20.dp))
                  }
                }
                Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta =
                  listOfNotNull(
                      size.takeIf { prefs.showFileSizes },
                      date.takeIf { prefs.showModificationDates },
                    )
                    .joinToString("  ")
                if (meta.isNotEmpty()) {
                  Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
              }
            }
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          sampleFiles.forEach { (name, size, date) ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                modifier = Modifier.size(prefs.thumbnailSize.listDp.dp),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer,
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(Icons.AutoMirrored.Rounded.InsertDriveFile, contentDescription = null, modifier = Modifier.size(18.dp))
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta =
                  listOfNotNull(
                      size.takeIf { prefs.showFileSizes },
                      date.takeIf { prefs.showModificationDates },
                    )
                    .joinToString("  ")
                if (meta.isNotEmpty()) {
                  Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun ProcessingLayoutPreviewCard(
  prefs: AppPreferences,
  modifier: Modifier = Modifier,
) {
  val sampleOutName =
    when (prefs.outputNamingPattern) {
      OutputNamingPattern.PREFIX_NAME -> "${prefs.fileNamePrefix}Contract.pdf"
      OutputNamingPattern.NAME_SUFFIX -> "Contract_processed.pdf"
      OutputNamingPattern.NAME_TIMESTAMP -> "Contract_20261216.pdf"
    }
  val aspect =
    when {
      prefs.defaultOrientation == PageOrientation.LANDSCAPE -> 1.41f
      prefs.defaultPageSize == PdfPageSize.LEGAL -> 0.61f
      prefs.defaultPageSize == PdfPageSize.LETTER -> 0.77f
      else -> 0.71f
    }

  Surface(
    modifier = modifier.fillMaxWidth().testTag("processing_live_preview"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val pageHeight = if (aspect > 1f) 70.dp else 94.dp
      val pageWidth = if (aspect > 1f) 96.dp else 68.dp
      Surface(
        modifier = Modifier.size(width = pageWidth, height = pageHeight),
        shape = MaterialTheme.shapes.extraSmall,
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
      ) {
        val marginPad = (prefs.defaultMarginPt / 6f).coerceIn(2f, 12f).dp
        Box(
          modifier =
            Modifier.padding(marginPad)
              .background(
                MaterialTheme.colorScheme.primaryContainer.copy(
                  alpha = if (prefs.defaultImageScaleMode == ImageScaleMode.FILL) 0.9f else 0.65f
                ),
                MaterialTheme.shapes.extraSmall,
              ),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = prefs.defaultPageSize.name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("Default Export Spec", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Text(
          text = "Compression: ${prefs.defaultCompressionPreset.label} (${prefs.defaultCompressionPreset.jpegQuality}% JPEG)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Image Export: ${prefs.defaultImageExportExt} @ ${prefs.defaultImageQuality}%",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Output: $sampleOutName",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun AiResponseLivePreviewCard(
  prefs: AppPreferences,
  modifier: Modifier = Modifier,
) {
  val styleTag =
    when (prefs.aiExplanationStyle) {
      AiExplanationStyle.PLAIN_LANGUAGE -> "Plain language"
      AiExplanationStyle.EXECUTIVE -> "Executive takeaway"
      AiExplanationStyle.ACADEMIC -> "Formal analysis"
      AiExplanationStyle.STEP_BY_STEP -> "1. Step-by-step"
    }
  val bodySample =
    when (prefs.aiResponseLength) {
      AiResponseLength.CONCISE ->
        "$styleTag in ${prefs.aiLanguage}: Renewal deadline is Oct 30 with standard 30-day termination notice."
      AiResponseLength.BALANCED ->
        "$styleTag (${prefs.aiSummaryDetail.label}, ${prefs.aiLanguage}): The agreement renews annually unless written notice is provided 30 days ahead. Payment terms are Net-30."
      AiResponseLength.DETAILED ->
        "$styleTag (${prefs.aiSummaryDetail.label}, ${prefs.aiLanguage}):\n• Renewal: Automatic annual term with 30-day opt-out.\n• Financials: Net-30 invoicing with 1.5% late fee cap.\n• Scope: Workspace and PDF deliverables remain client-owned."
    }

  Surface(
    modifier = modifier.fillMaxWidth().testTag("ai_live_preview"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text("Sample AI Output Format", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
      }
      Text(text = bodySample, style = MaterialTheme.typography.bodySmall)
      if (prefs.aiIncludePageReferences) {
        Text(
          text = "Sources: Page 2 (Renewal), Page 5 (Billing Terms)",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
fun AccessibilityLivePreviewCard(
  prefs: AppPreferences,
  modifier: Modifier = Modifier,
) {
  val previewPrefs = prefs
  FolioPdfTheme(preferences = previewPrefs) {
    Surface(
      modifier = modifier.fillMaxWidth().testTag("accessibility_live_preview"),
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Live Typography & Target Preview", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(
          text = "Body copy scales cleanly across reader controls and document cards (${(prefs.fontScaleMultiplier * 100).toInt()}%).",
          style = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Button(onClick = {}) {
            Text(if (prefs.largerTouchTargets) "56dp Target" else "48dp Target")
          }
          if (prefs.improvedIconLabels) {
            Text("Icon labels: ON", style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }
  }
}
