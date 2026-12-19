package com.example.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.ui.graphics.vector.ImageVector

enum class SettingsCategory(
  val title: String,
  val subtitle: String,
  val roundedIcon: ImageVector,
  val outlinedIcon: ImageVector,
  val sectionGroup: String,
) {
  APPEARANCE(
    title = "Appearance",
    subtitle = "Theme, dynamic color and accent",
    roundedIcon = Icons.Rounded.Palette,
    outlinedIcon = Icons.Outlined.Palette,
    sectionGroup = "LOOK & FEEL",
  ),
  PDF_READER(
    title = "Reader",
    subtitle = "Fit, layout, paper tone and screen",
    roundedIcon = Icons.Rounded.MenuBook,
    outlinedIcon = Icons.Outlined.MenuBook,
    sectionGroup = "READING",
  ),
  TOOLBAR_CONTROLS(
    title = "Toolbar",
    subtitle = "Reader buttons, order and labels",
    roundedIcon = Icons.Rounded.ViewCarousel,
    outlinedIcon = Icons.Outlined.ViewCarousel,
    sectionGroup = "READING",
  ),
  FILE_MANAGEMENT(
    title = "Files",
    subtitle = "Layout, sorting and delete prompt",
    roundedIcon = Icons.Rounded.FolderOpen,
    outlinedIcon = Icons.Outlined.FolderOpen,
    sectionGroup = "DOCUMENTS",
  ),
  PDF_PROCESSING(
    title = "PDF defaults",
    subtitle = "Compression, page size and format",
    roundedIcon = Icons.Rounded.Tune,
    outlinedIcon = Icons.Outlined.Tune,
    sectionGroup = "DOCUMENTS",
  ),
  PRIVACY_SECURITY(
    title = "Security & privacy",
    subtitle = "App lock, PIN and thumbnails",
    roundedIcon = Icons.Rounded.Lock,
    outlinedIcon = Icons.Outlined.Lock,
    sectionGroup = "SYSTEM",
  ),
  STORAGE_PERFORMANCE(
    title = "Storage & alerts",
    subtitle = "Cache, render quality and notifications",
    roundedIcon = Icons.Rounded.Storage,
    outlinedIcon = Icons.Outlined.Storage,
    sectionGroup = "SYSTEM",
  ),
  ABOUT(
    title = "About",
    subtitle = "Version, privacy and reset",
    roundedIcon = Icons.Rounded.Info,
    outlinedIcon = Icons.Outlined.Info,
    sectionGroup = "SYSTEM",
  );

  companion object {
    fun fromRouteArg(raw: String): SettingsCategory {
      return entries.firstOrNull { it.name == raw } ?: APPEARANCE
    }
  }
}
