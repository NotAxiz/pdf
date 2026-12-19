package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppPreferences
import com.example.domain.model.ButtonAppearanceStyle
import com.example.domain.model.CardAppearanceStyle
import com.example.domain.model.ComponentShapeStyle
import com.example.domain.model.IconPackStyle
import com.example.domain.model.NavBarStyle
import com.example.domain.model.ToolbarAppearanceStyle
import com.example.domain.model.UiDensity

val ExpressiveShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
  AMOLED("AMOLED"),
}

@Immutable
data class AppAppearanceTokens(
  val cornerRadiusDp: Int = 20,
  val componentShapeStyle: ComponentShapeStyle = ComponentShapeStyle.ROUNDED,
  val cardStyle: CardAppearanceStyle = CardAppearanceStyle.FILLED,
  val buttonStyle: ButtonAppearanceStyle = ButtonAppearanceStyle.FILLED,
  val navBarStyle: NavBarStyle = NavBarStyle.FLOATING,
  val toolbarStyle: ToolbarAppearanceStyle = ToolbarAppearanceStyle.SURFACE,
  val iconStyle: IconPackStyle = IconPackStyle.ROUNDED,
  val uiDensity: UiDensity = UiDensity.COMFORTABLE,
  val largerTouchTargets: Boolean = false,
  val highContrastMode: Boolean = false,
  val reduceAnimations: Boolean = false,
  val hapticFeedbackEnabled: Boolean = true,
  val improvedIconLabels: Boolean = false,
) {
  val minTouchTarget: Dp
    get() = if (largerTouchTargets) 56.dp else 48.dp

  val itemSpacing: Dp
    get() = if (uiDensity == UiDensity.COMPACT) 8.dp else 14.dp

  val cardPadding: Dp
    get() = if (uiDensity == UiDensity.COMPACT) 10.dp else 14.dp
}

val LocalAppAppearance = staticCompositionLocalOf { AppAppearanceTokens() }

@Composable
fun FolioPdfTheme(
  preferences: AppPreferences,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val isDark =
    when (preferences.themeMode) {
      ThemeMode.SYSTEM -> systemDark
      ThemeMode.LIGHT -> false
      ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
  val isAmoled = preferences.themeMode == ThemeMode.AMOLED

  val baseScheme =
    buildColorScheme(
      preferences = preferences,
      darkTheme = isDark,
      amoledBlack = isAmoled,
    )

  val colorScheme =
    if (preferences.highContrastMode) applyHighContrast(baseScheme, isDark) else baseScheme

  val shapes = buildShapes(preferences.cornerRadiusDp, preferences.componentShapeStyle)

  val tokens =
    AppAppearanceTokens(
      cornerRadiusDp = preferences.cornerRadiusDp,
      componentShapeStyle = preferences.componentShapeStyle,
      cardStyle = preferences.cardStyle,
      buttonStyle = preferences.buttonStyle,
      navBarStyle = preferences.navBarStyle,
      toolbarStyle = preferences.toolbarStyle,
      iconStyle = preferences.iconStyle,
      uiDensity = preferences.uiDensity,
      largerTouchTargets = preferences.largerTouchTargets,
      highContrastMode = preferences.highContrastMode,
      reduceAnimations = preferences.reduceAnimations,
      hapticFeedbackEnabled = preferences.hapticFeedbackEnabled,
      improvedIconLabels = preferences.improvedIconLabels,
    )

  val currentDensity = LocalDensity.current
  val scaledDensity =
    Density(
      density = currentDensity.density,
      fontScale = currentDensity.fontScale * preferences.fontScaleMultiplier.coerceIn(0.8f, 1.5f),
    )

  CompositionLocalProvider(
    LocalAppAppearance provides tokens,
    LocalDensity provides scaledDensity,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = shapes,
      content = content,
    )
  }
}

@Composable
fun FolioPdfTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  dynamicColor: Boolean = true,
  accentPreset: AccentPreset = AccentPreset.SLATE_NAVY,
  content: @Composable () -> Unit,
) {
  FolioPdfTheme(
    preferences =
      AppPreferences(
        themeMode = themeMode,
        dynamicColors = dynamicColor,
        accentPreset = accentPreset,
      ),
    content = content,
  )
}

@Composable
private fun buildColorScheme(
  preferences: AppPreferences,
  darkTheme: Boolean,
  amoledBlack: Boolean,
): ColorScheme {
  val context = LocalContext.current
  val customPrimary = Color(preferences.customPrimaryArgb)
  val isCustomAccent = preferences.accentPreset == AccentPreset.CUSTOM

  val resolvedPrimary =
    if (isCustomAccent) {
      if (darkTheme) lerp(customPrimary, Color.White, 0.32f) else customPrimary
    } else {
      if (darkTheme) preferences.accentPreset.primaryDark else preferences.accentPreset.primaryLight
    }

  val resolvedOnPrimary =
    if (resolvedPrimary.luminance() > 0.5f) Color(0xFF101316) else Color.White

  val resolvedContainer =
    if (isCustomAccent) {
      if (darkTheme) lerp(customPrimary, Color.Black, 0.55f) else lerp(customPrimary, Color.White, 0.78f)
    } else {
      if (darkTheme) preferences.accentPreset.containerDark
      else preferences.accentPreset.containerLight
    }

  val resolvedOnContainer =
    if (resolvedContainer.luminance() > 0.5f) Color(0xFF101316) else Color(0xFFF2F4F8)

  val resolvedSecondaryDark = lerp(resolvedPrimary, Color(0xFFC5CDD6), 0.42f)
  val resolvedSecondaryContainerDark = lerp(resolvedPrimary, Color(0xFF1A1E24), 0.68f)
  val resolvedOnSecondaryContainerDark = lerp(resolvedPrimary, Color.White, 0.78f)
  val resolvedTertiaryDark = lerp(resolvedPrimary, Color(0xFF9FB4C4), 0.50f)
  val resolvedTertiaryContainerDark = lerp(resolvedPrimary, Color(0xFF1B2127), 0.65f)
  val resolvedOnTertiaryContainerDark = lerp(resolvedPrimary, Color.White, 0.80f)

  val resolvedSecondaryLight = lerp(resolvedPrimary, Color(0xFF4A5560), 0.45f)
  val resolvedSecondaryContainerLight = lerp(resolvedPrimary, Color(0xFFEDF0F4), 0.76f)
  val resolvedOnSecondaryContainerLight = lerp(resolvedPrimary, Color(0xFF111417), 0.55f)
  val resolvedTertiaryLight = lerp(resolvedPrimary, Color(0xFF566872), 0.48f)
  val resolvedTertiaryContainerLight = lerp(resolvedPrimary, Color(0xFFF1F4F7), 0.74f)
  val resolvedOnTertiaryContainerLight = lerp(resolvedPrimary, Color(0xFF111417), 0.55f)

  val baseScheme =
    when {
      preferences.dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val dyn = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (amoledBlack) {
          dyn.copy(
            background = Color.Black,
            surface = Color(0xFF050507),
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0B0C0F),
            surfaceContainer = Color(0xFF121418),
            surfaceContainerHigh = Color(0xFF1A1D22),
            surfaceContainerHighest = Color(0xFF23272E),
            outlineVariant = Color(0xFF2D323A),
          )
        } else dyn
      }
      darkTheme ->
        darkColorScheme(
          primary = resolvedPrimary,
          onPrimary = resolvedOnPrimary,
          primaryContainer = resolvedContainer,
          onPrimaryContainer = resolvedOnContainer,
          secondary = resolvedSecondaryDark,
          onSecondary = if (resolvedSecondaryDark.luminance() > 0.45f) Color(0xFF12161B) else Color.White,
          secondaryContainer = resolvedSecondaryContainerDark,
          onSecondaryContainer = resolvedOnSecondaryContainerDark,
          tertiary = resolvedTertiaryDark,
          onTertiary = if (resolvedTertiaryDark.luminance() > 0.45f) Color(0xFF12161B) else Color.White,
          tertiaryContainer = resolvedTertiaryContainerDark,
          onTertiaryContainer = resolvedOnTertiaryContainerDark,
          background = if (amoledBlack) Color.Black else InkBackgroundDark,
          onBackground = PaperOnBackgroundDark,
          surface = if (amoledBlack) Color(0xFF050608) else InkSurfaceDark,
          onSurface = PaperOnBackgroundDark,
          surfaceVariant = if (amoledBlack) Color(0xFF14161A) else InkSurfaceVariantDark,
          onSurfaceVariant = PaperSecondaryDark,
          surfaceContainerLowest = if (amoledBlack) Color.Black else Color(0xFF0F0D0B),
          surfaceContainerLow = if (amoledBlack) Color(0xFF0D0C0A) else ColorTokens.surfaceLowDark,
          surfaceContainer = if (amoledBlack) Color(0xFF151311) else ColorTokens.surfaceMidDark,
          surfaceContainerHigh = if (amoledBlack) Color(0xFF1F1C19) else ColorTokens.surfaceHighDark,
          surfaceContainerHighest = if (amoledBlack) Color(0xFF2A2622) else Color(0xFF332E28),
          outline = if (amoledBlack) Color(0xFF474139) else OutlineDark,
          outlineVariant = if (amoledBlack) Color(0xFF2A2621) else Color(0xFF2F2A24),
        )
      else ->
        lightColorScheme(
          primary = resolvedPrimary,
          onPrimary = resolvedOnPrimary,
          primaryContainer = resolvedContainer,
          onPrimaryContainer = resolvedOnContainer,
          secondary = resolvedSecondaryLight,
          onSecondary = Color.White,
          secondaryContainer = resolvedSecondaryContainerLight,
          onSecondaryContainer = resolvedOnSecondaryContainerLight,
          tertiary = resolvedTertiaryLight,
          onTertiary = Color.White,
          tertiaryContainer = resolvedTertiaryContainerLight,
          onTertiaryContainer = resolvedOnTertiaryContainerLight,
          background = PaperBackgroundLight,
          onBackground = InkOnBackgroundLight,
          surface = PaperSurfaceLight,
          onSurface = InkOnBackgroundLight,
          surfaceVariant = PaperSurfaceVariantLight,
          onSurfaceVariant = InkSecondaryLight,
          surfaceContainerLowest = Color.White,
          surfaceContainerLow = ColorTokens.surfaceLowLight,
          surfaceContainer = ColorTokens.surfaceMidLight,
          surfaceContainerHigh = ColorTokens.surfaceHighLight,
          surfaceContainerHighest = Color(0xFFE0DDD5),
          outline = OutlineLight,
          outlineVariant = Color(0xFFDCD8CE),
        )
    }

  val customBg = preferences.customBackgroundArgb?.let { Color(it) }
  val customSurface = preferences.customSurfaceArgb?.let { Color(it) }

  return baseScheme.copy(
    background = customBg ?: baseScheme.background,
    onBackground =
      if (customBg != null) {
        if (customBg.luminance() > 0.5f) Color(0xFF111417) else Color(0xFFF3F4F6)
      } else baseScheme.onBackground,
    surface = customSurface ?: baseScheme.surface,
    onSurface =
      if (customSurface != null) {
        if (customSurface.luminance() > 0.5f) Color(0xFF111417) else Color(0xFFF3F4F6)
      } else baseScheme.onSurface,
    surfaceContainerLow =
      if (customSurface != null) {
        if (customSurface.luminance() > 0.5f) lerp(customSurface, Color.Black, 0.03f)
        else lerp(customSurface, Color.White, 0.05f)
      } else baseScheme.surfaceContainerLow,
  )
}

private fun applyHighContrast(scheme: ColorScheme, darkTheme: Boolean): ColorScheme {
  return if (darkTheme) {
    scheme.copy(
      onBackground = Color.White,
      onSurface = Color.White,
      onSurfaceVariant = Color(0xFFE0E4EC),
      outline = Color(0xFFAEB8C4),
    )
  } else {
    scheme.copy(
      onBackground = Color.Black,
      onSurface = Color.Black,
      onSurfaceVariant = Color(0xFF1F2429),
      outline = Color(0xFF424950),
    )
  }
}

private fun buildShapes(radiusDp: Int, style: ComponentShapeStyle): Shapes {
  val base = radiusDp.coerceIn(0, 28)
  val xs = (base * 0.45f).toInt().coerceAtLeast(if (style == ComponentShapeStyle.SHARP) 0 else 4)
  val sm = (base * 0.7f).toInt().coerceAtLeast(if (style == ComponentShapeStyle.SHARP) 0 else 6)
  val md = base
  val lg = (base * 1.3f).toInt().coerceAtMost(32)
  val xl = (base * 1.6f).toInt().coerceAtMost(36)

  return when (style) {
    ComponentShapeStyle.ROUNDED ->
      Shapes(
        extraSmall = RoundedCornerShape(xs.dp),
        small = RoundedCornerShape(sm.dp),
        medium = RoundedCornerShape(md.dp),
        large = RoundedCornerShape(lg.dp),
        extraLarge = RoundedCornerShape(xl.dp),
      )
    ComponentShapeStyle.PILL ->
      Shapes(
        extraSmall = RoundedCornerShape((xs + 4).dp),
        small = RoundedCornerShape((sm + 6).dp),
        medium = RoundedCornerShape((md + 8).coerceAtMost(32).dp),
        large = RoundedCornerShape((lg + 8).coerceAtMost(36).dp),
        extraLarge = RoundedCornerShape(40.dp),
      )
    ComponentShapeStyle.SUBTLE ->
      Shapes(
        extraSmall = CutCornerShape((xs / 2).dp),
        small = CutCornerShape((sm / 2).dp),
        medium = CutCornerShape((md / 2).coerceAtMost(14).dp),
        large = CutCornerShape((lg / 2).coerceAtMost(18).dp),
        extraLarge = CutCornerShape(20.dp),
      )
    ComponentShapeStyle.SHARP ->
      Shapes(
        extraSmall = RoundedCornerShape(2.dp),
        small = RoundedCornerShape(3.dp),
        medium = RoundedCornerShape(4.dp),
        large = RoundedCornerShape(6.dp),
        extraLarge = RoundedCornerShape(8.dp),
      )
  }
}

private object ColorTokens {
  val surfaceLowLight = Color(0xFFF3F0EA)
  val surfaceMidLight = Color(0xFFECE8E0)
  val surfaceHighLight = Color(0xFFE4DFD5)
  val surfaceLowDark = Color(0xFF201D19)
  val surfaceMidDark = Color(0xFF26221D)
  val surfaceHighDark = Color(0xFF2F2A24)
}
