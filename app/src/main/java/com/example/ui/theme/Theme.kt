package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

val ExpressiveShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

enum class ThemeMode(val label: String) {
  SYSTEM("System default"),
  LIGHT("Light"),
  DARK("Dark"),
}

@Composable
fun FolioPdfTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  dynamicColor: Boolean = false,
  accentPreset: AccentPreset = AccentPreset.SLATE_NAVY,
  content: @Composable () -> Unit,
) {
  val darkTheme =
    when (themeMode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }

  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme ->
        darkColorScheme(
          primary = accentPreset.primaryDark,
          onPrimary = SlateNavyOnPrimaryDark,
          primaryContainer = accentPreset.containerDark,
          onPrimaryContainer = SlateNavyOnContainerDark,
          secondary = TerracottaSecondaryDark,
          onSecondary = TerracottaOnSecondaryDark,
          secondaryContainer = TerracottaContainerDark,
          onSecondaryContainer = TerracottaOnContainerDark,
          tertiary = SageTertiaryDark,
          onTertiary = SageOnTertiaryDark,
          tertiaryContainer = SageContainerDark,
          onTertiaryContainer = SageOnContainerDark,
          background = InkBackgroundDark,
          onBackground = PaperOnBackgroundDark,
          surface = InkSurfaceDark,
          onSurface = PaperOnBackgroundDark,
          surfaceVariant = InkSurfaceVariantDark,
          onSurfaceVariant = PaperSecondaryDark,
          surfaceContainerLow = ColorTokens.surfaceLowDark,
          surfaceContainer = ColorTokens.surfaceMidDark,
          surfaceContainerHigh = ColorTokens.surfaceHighDark,
          outline = OutlineDark,
        )
      else ->
        lightColorScheme(
          primary = accentPreset.primaryLight,
          onPrimary = SlateNavyOnPrimary,
          primaryContainer = accentPreset.containerLight,
          onPrimaryContainer = SlateNavyOnContainer,
          secondary = TerracottaSecondary,
          onSecondary = TerracottaOnSecondary,
          secondaryContainer = TerracottaContainer,
          onSecondaryContainer = TerracottaOnContainer,
          tertiary = SageTertiary,
          onTertiary = SageOnTertiary,
          tertiaryContainer = SageContainer,
          onTertiaryContainer = SageOnContainer,
          background = PaperBackgroundLight,
          onBackground = InkOnBackgroundLight,
          surface = PaperSurfaceLight,
          onSurface = InkOnBackgroundLight,
          surfaceVariant = PaperSurfaceVariantLight,
          onSurfaceVariant = InkSecondaryLight,
          surfaceContainerLow = ColorTokens.surfaceLowLight,
          surfaceContainer = ColorTokens.surfaceMidLight,
          surfaceContainerHigh = ColorTokens.surfaceHighLight,
          outline = OutlineLight,
        )
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = ExpressiveShapes,
    content = content,
  )
}

private object ColorTokens {
  val surfaceLowLight = androidx.compose.ui.graphics.Color(0xFFF4F2EC)
  val surfaceMidLight = androidx.compose.ui.graphics.Color(0xFFEEECE5)
  val surfaceHighLight = androidx.compose.ui.graphics.Color(0xFFE7E4DC)
  val surfaceLowDark = androidx.compose.ui.graphics.Color(0xFF15191D)
  val surfaceMidDark = androidx.compose.ui.graphics.Color(0xFF1C2127)
  val surfaceHighDark = androidx.compose.ui.graphics.Color(0xFF232930)
}
