package com.example.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AutoAwesome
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
import androidx.compose.material.icons.rounded.AutoAwesome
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
    title = "Appearance & Personalization",
    subtitle = "Themes, AMOLED black, custom palettes, shapes & live UI preview",
    roundedIcon = Icons.Rounded.Palette,
    outlinedIcon = Icons.Outlined.Palette,
    sectionGroup = "Visuals & Controls",
  ),
  PDF_READER(
    title = "PDF Reader",
    subtitle = "Zoom, page layout, scrolling, spacing & live page preview",
    roundedIcon = Icons.Rounded.MenuBook,
    outlinedIcon = Icons.Outlined.MenuBook,
    sectionGroup = "Reading",
  ),
  READING_EXPERIENCE(
    title = "Reading Experience",
    subtitle = "Paper modes, custom page tints, brightness, awake lock & resume",
    roundedIcon = Icons.Rounded.ChromeReaderMode,
    outlinedIcon = Icons.Outlined.ChromeReaderMode,
    sectionGroup = "Reading",
  ),
  TOOLBAR_CONTROLS(
    title = "Toolbar & Controls",
    subtitle = "Drag-and-drop button order, quick tools & toolbar density",
    roundedIcon = Icons.Rounded.ViewCarousel,
    outlinedIcon = Icons.Outlined.ViewCarousel,
    sectionGroup = "Visuals & Controls",
  ),
  FILE_MANAGEMENT(
    title = "File Management",
    subtitle = "Grid/List defaults, columns, sorting, grouping & visibility",
    roundedIcon = Icons.Rounded.FolderOpen,
    outlinedIcon = Icons.Outlined.FolderOpen,
    sectionGroup = "Workspace & Tools",
  ),
  PDF_PROCESSING(
    title = "PDF Processing",
    subtitle = "Compression presets, export formats, page sizes & naming",
    roundedIcon = Icons.Rounded.Tune,
    outlinedIcon = Icons.Outlined.Tune,
    sectionGroup = "Workspace & Tools",
  ),
  AI_ASSISTANT(
    title = "AI Assistant",
    subtitle = "Response tone, detail level, page references & history",
    roundedIcon = Icons.Rounded.AutoAwesome,
    outlinedIcon = Icons.Outlined.AutoAwesome,
    sectionGroup = "Workspace & Tools",
  ),
  PRIVACY_SECURITY(
    title = "Privacy & Security",
    subtitle = "App PIN lock, biometrics, thumbnail privacy & history cleanup",
    roundedIcon = Icons.Rounded.Lock,
    outlinedIcon = Icons.Outlined.Lock,
    sectionGroup = "System & Safety",
  ),
  NOTIFICATIONS(
    title = "Notifications",
    subtitle = "Alerts for compression, OCR, conversions, AI & low storage",
    roundedIcon = Icons.Rounded.Notifications,
    outlinedIcon = Icons.Outlined.Notifications,
    sectionGroup = "System & Safety",
  ),
  STORAGE_PERFORMANCE(
    title = "Storage & Performance",
    subtitle = "Cache limits, render sharpness, memory & battery controls",
    roundedIcon = Icons.Rounded.Storage,
    outlinedIcon = Icons.Outlined.Storage,
    sectionGroup = "System & Safety",
  ),
  ACCESSIBILITY(
    title = "Accessibility",
    subtitle = "Text scaling, large touch targets, contrast, motion & haptics",
    roundedIcon = Icons.Rounded.AccessibilityNew,
    outlinedIcon = Icons.Outlined.AccessibilityNew,
    sectionGroup = "Support & Info",
  ),
  ABOUT(
    title = "About & App Information",
    subtitle = "Version details, PDF engines, local privacy & reset options",
    roundedIcon = Icons.Rounded.Info,
    outlinedIcon = Icons.Outlined.Info,
    sectionGroup = "Support & Info",
  );

  companion object {
    fun fromRouteArg(raw: String): SettingsCategory {
      return entries.firstOrNull { it.name == raw } ?: APPEARANCE
    }
  }
}
