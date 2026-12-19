package com.example.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.ChromeReaderMode
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.ChromeReaderMode
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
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
    subtitle = "Theme, colors, shapes and density",
    roundedIcon = Icons.Rounded.Palette,
    outlinedIcon = Icons.Outlined.Palette,
    sectionGroup = "Personalize",
  ),
  TOOLBAR_CONTROLS(
    title = "Toolbar",
    subtitle = "Buttons, order and quick tools",
    roundedIcon = Icons.Rounded.ViewCarousel,
    outlinedIcon = Icons.Outlined.ViewCarousel,
    sectionGroup = "Personalize",
  ),
  PDF_READER(
    title = "Reader",
    subtitle = "Zoom, layout, scrolling and spacing",
    roundedIcon = Icons.Rounded.MenuBook,
    outlinedIcon = Icons.Outlined.MenuBook,
    sectionGroup = "Reading",
  ),
  READING_EXPERIENCE(
    title = "Display & Comfort",
    subtitle = "Paper tint, brightness and screen awake",
    roundedIcon = Icons.Rounded.ChromeReaderMode,
    outlinedIcon = Icons.Outlined.ChromeReaderMode,
    sectionGroup = "Reading",
  ),
  FILE_MANAGEMENT(
    title = "Files",
    subtitle = "View mode, sorting and defaults",
    roundedIcon = Icons.Rounded.FolderOpen,
    outlinedIcon = Icons.Outlined.FolderOpen,
    sectionGroup = "Documents",
  ),
  PDF_PROCESSING(
    title = "PDF Defaults",
    subtitle = "Compression, page size and exports",
    roundedIcon = Icons.Rounded.Tune,
    outlinedIcon = Icons.Outlined.Tune,
    sectionGroup = "Documents",
  ),
  PRIVACY_SECURITY(
    title = "Privacy & Lock",
    subtitle = "App PIN, biometrics and history",
    roundedIcon = Icons.Rounded.Lock,
    outlinedIcon = Icons.Outlined.Lock,
    sectionGroup = "System",
  ),
  NOTIFICATIONS(
    title = "Notifications",
    subtitle = "Task completion and storage alerts",
    roundedIcon = Icons.Rounded.Notifications,
    outlinedIcon = Icons.Outlined.Notifications,
    sectionGroup = "System",
  ),
  STORAGE_PERFORMANCE(
    title = "Storage",
    subtitle = "Cache, render quality and memory",
    roundedIcon = Icons.Rounded.Storage,
    outlinedIcon = Icons.Outlined.Storage,
    sectionGroup = "System",
  ),
  ACCESSIBILITY(
    title = "Accessibility",
    subtitle = "Text size, contrast, motion and haptics",
    roundedIcon = Icons.Rounded.AccessibilityNew,
    outlinedIcon = Icons.Outlined.AccessibilityNew,
    sectionGroup = "More",
  ),
  ABOUT(
    title = "About",
    subtitle = "Version, licenses and reset",
    roundedIcon = Icons.Rounded.Info,
    outlinedIcon = Icons.Outlined.Info,
    sectionGroup = "More",
  );

  companion object {
    fun fromRouteArg(raw: String): SettingsCategory {
      return entries.firstOrNull { it.name == raw } ?: APPEARANCE
    }
  }
}
