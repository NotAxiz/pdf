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

val InkBackgroundDark = Color(0xFF141210)
val InkSurfaceDark = Color(0xFF1B1815)
val InkSurfaceVariantDark = Color(0xFF2B2621)
val PaperOnBackgroundDark = Color(0xFFF1ECE4)
val PaperSecondaryDark = Color(0xFFB3ABA0)
val OutlineDark = Color(0xFF3E3831)

enum class AccentPreset(
  val label: String,
  val primaryLight: Color,
  val primaryDark: Color,
  val containerLight: Color,
  val containerDark: Color,
) {
  SLATE_NAVY("Warm Sand", Color(0xFF6B5335), Color(0xFFEADCC6), Color(0xFFF1E6D6), Color(0xFF3E3325)),
  TERRACOTTA("Coral", Color(0xFFB53D24), Color(0xFFFFB4A3), Color(0xFFFFDAD2), Color(0xFF6D2618)),
  FOREST_SAGE("Sage", Color(0xFF236459), Color(0xFF8CD5C7), Color(0xFFB8EFE3), Color(0xFF1B453E)),
  INDIGO_INK("Slate Blue", Color(0xFF3949AB), Color(0xFFB9C3FF), Color(0xFFDDE1FF), Color(0xFF29315F)),
  AMBER_OCHRE("Amber", Color(0xFF8F5400), Color(0xFFFFC580), Color(0xFFFFDDB8), Color(0xFF56340C)),
  PLUM_VIOLET("Plum", Color(0xFF6B3878), Color(0xFFE7B8F5), Color(0xFFF7D8FF), Color(0xFF472850)),
  CUSTOM("Custom", Color(0xFF6B5335), Color(0xFFEADCC6), Color(0xFFF1E6D6), Color(0xFF3E3325)),
}
