package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Editorial Paper & Slate Navy Palette (Default)
val SlateNavyPrimary = Color(0xFF1B3B5A)
val SlateNavyOnPrimary = Color(0xFFFFFFFF)
val SlateNavyContainer = Color(0xFFD6E4F3)
val SlateNavyOnContainer = Color(0xFF0A2036)

val TerracottaSecondary = Color(0xFFC84B31)
val TerracottaOnSecondary = Color(0xFFFFFFFF)
val TerracottaContainer = Color(0xFFFFDAD2)
val TerracottaOnContainer = Color(0xFF3E0A00)

val SageTertiary = Color(0xFF2E6F64)
val SageOnTertiary = Color(0xFFFFFFFF)
val SageContainer = Color(0xFFB8EFE3)
val SageOnContainer = Color(0xFF042620)

val PaperBackgroundLight = Color(0xFFF9F8F5)
val PaperSurfaceLight = Color(0xFFFFFFFF)
val PaperSurfaceVariantLight = Color(0xFFECE9E2)
val InkOnBackgroundLight = Color(0xFF191C1F)
val InkSecondaryLight = Color(0xFF535B63)
val OutlineLight = Color(0xFFD2CFC7)

// Dark Theme Editorial Ink
val SlateNavyPrimaryDark = Color(0xFFA4C9EE)
val SlateNavyOnPrimaryDark = Color(0xFF0C2B47)
val SlateNavyContainerDark = Color(0xFF1D4164)
val SlateNavyOnContainerDark = Color(0xFFD6E4F3)

val TerracottaSecondaryDark = Color(0xFFFFB4A3)
val TerracottaOnSecondaryDark = Color(0xFF631606)
val TerracottaContainerDark = Color(0xFF8E2B16)
val TerracottaOnContainerDark = Color(0xFFFFDAD2)

val SageTertiaryDark = Color(0xFF8CD5C7)
val SageOnTertiaryDark = Color(0xFF063830)
val SageContainerDark = Color(0xFF185249)
val SageOnContainerDark = Color(0xFFB8EFE3)

val InkBackgroundDark = Color(0xFF111417)
val InkSurfaceDark = Color(0xFF181C20)
val InkSurfaceVariantDark = Color(0xFF252A30)
val PaperOnBackgroundDark = Color(0xFFE7E8EA)
val PaperSecondaryDark = Color(0xFFA7AFB8)
val OutlineDark = Color(0xFF3A4149)

enum class AccentPreset(
  val label: String,
  val primaryLight: Color,
  val primaryDark: Color,
  val containerLight: Color,
  val containerDark: Color,
) {
  SLATE_NAVY("Slate Navy", Color(0xFF1B3B5A), Color(0xFFA4C9EE), Color(0xFFD6E4F3), Color(0xFF1D4164)),
  TERRACOTTA("Editorial Coral", Color(0xFFB53D24), Color(0xFFFFB4A3), Color(0xFFFFDAD2), Color(0xFF802210)),
  FOREST_SAGE("Forest Sage", Color(0xFF236459), Color(0xFF8CD5C7), Color(0xFFB8EFE3), Color(0xFF154A41)),
  INDIGO_INK("Indigo Ink", Color(0xFF3949AB), Color(0xFFB9C3FF), Color(0xFFDDE1FF), Color(0xFF253282)),
  AMBER_OCHRE("Amber Ochre", Color(0xFF8F5400), Color(0xFFFFB96C), Color(0xFFFFDDB8), Color(0xFF683B00)),
  PLUM_VIOLET("Plum Berry", Color(0xFF6B3878), Color(0xFFE7B8F5), Color(0xFFF7D8FF), Color(0xFF52235F)),
  CUSTOM("Custom", Color(0xFF1B3B5A), Color(0xFFA4C9EE), Color(0xFFD6E4F3), Color(0xFF1D4164)),
}
