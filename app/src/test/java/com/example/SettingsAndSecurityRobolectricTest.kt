package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PreferencesRepository
import com.example.data.security.AppLockManager
import com.example.domain.model.AppPreferences
import com.example.domain.model.ButtonAppearanceStyle
import com.example.domain.model.CardAppearanceStyle
import com.example.domain.model.ComponentShapeStyle
import com.example.domain.model.IconPackStyle
import com.example.domain.model.NavBarStyle
import com.example.domain.model.ReaderReadingMode
import com.example.domain.model.ReaderToolbarAction
import com.example.domain.model.ToolbarAppearanceStyle
import com.example.domain.model.UiDensity
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsAndSecurityRobolectricTest {

  @Test
  fun `app lock manager hashes pin with salt and verifies accurately`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val lockManager = AppLockManager(context)

    val hash1 = lockManager.hashPin("4829")
    val hash2 = lockManager.hashPin("4829")

    assertEquals(hash1, hash2)
    assertNotEquals("4829", hash1)
    assertTrue(hash1.length == 64)
    assertTrue(lockManager.verifyPin("4829", hash1))
    assertFalse(lockManager.verifyPin("0000", hash1))
    assertFalse(lockManager.verifyPin("4829", null))
    assertFalse(lockManager.verifyPin("4829", ""))
  }

  @Test
  fun `preferences repository persists appearance, reader, toolbar, and security settings`() =
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val repo = PreferencesRepository(context)
      val lockManager = AppLockManager(context)

      repo.resetAll()
      val initial = repo.preferences.first()
      assertEquals(ThemeMode.SYSTEM, initial.themeMode)
      assertEquals(18, initial.cornerRadiusDp)

      val customAppearance =
        initial.copy(
          themeMode = ThemeMode.AMOLED,
          dynamicColors = false,
          accentPreset = AccentPreset.CUSTOM,
          customPrimaryArgb = 0xFF7C3AEDL,
          customBackgroundArgb = 0xFF000000L,
          customSurfaceArgb = 0xFF14161BL,
          cornerRadiusDp = 10,
          componentShapeStyle = ComponentShapeStyle.SHARP,
          cardStyle = CardAppearanceStyle.OUTLINED,
          buttonStyle = ButtonAppearanceStyle.TONAL,
          navBarStyle = NavBarStyle.FLOATING,
          toolbarStyle = ToolbarAppearanceStyle.PRIMARY_TINT,
          iconStyle = IconPackStyle.OUTLINED,
          uiDensity = UiDensity.COMPACT,
        )
      repo.saveAppearance(customAppearance)

      val pinHash = lockManager.hashPin("1357")
      val reorderedToolbar =
        listOf(ReaderToolbarAction.BOOKMARK, ReaderToolbarAction.SEARCH) +
          ReaderToolbarAction.entries.filterNot {
            it == ReaderToolbarAction.BOOKMARK || it == ReaderToolbarAction.SEARCH
          }

      repo.editPreferences { prefs, keys ->
        prefs[keys.READER_READING_MODE] = ReaderReadingMode.SEPIA.name
        prefs[keys.TOOLBAR_ORDER] = reorderedToolbar.joinToString(",") { it.name }
        prefs[keys.HIDDEN_TOOLBAR_ACTIONS] = ReaderToolbarAction.PRINT.name
        prefs[keys.APP_LOCK_ENABLED] = true
        prefs[keys.APP_PIN_HASH] = pinHash
      }

      val loaded = repo.preferences.first()
      assertEquals(ThemeMode.AMOLED, loaded.themeMode)
      assertEquals(AccentPreset.CUSTOM, loaded.accentPreset)
      assertEquals(0xFF7C3AEDL, loaded.customPrimaryArgb)
      assertEquals(0xFF000000L, loaded.customBackgroundArgb)
      assertEquals(0xFF14161BL, loaded.customSurfaceArgb)
      assertEquals(10, loaded.cornerRadiusDp)
      assertEquals(ComponentShapeStyle.SHARP, loaded.componentShapeStyle)
      assertEquals(CardAppearanceStyle.OUTLINED, loaded.cardStyle)
      assertEquals(ButtonAppearanceStyle.TONAL, loaded.buttonStyle)
      assertEquals(NavBarStyle.FLOATING, loaded.navBarStyle)
      assertEquals(ToolbarAppearanceStyle.PRIMARY_TINT, loaded.toolbarStyle)
      assertEquals(IconPackStyle.OUTLINED, loaded.iconStyle)
      assertEquals(UiDensity.COMPACT, loaded.uiDensity)
      assertEquals(ReaderReadingMode.SEPIA, loaded.readerReadingMode)
      assertEquals(ReaderToolbarAction.BOOKMARK, loaded.toolbarActionOrder.first())
      assertTrue(ReaderToolbarAction.PRINT in loaded.hiddenToolbarActions)
      assertTrue(loaded.appLockEnabled)
      assertTrue(lockManager.verifyPin("1357", loaded.appPinHash))

      // Resetting appearance keeps reader/security settings intact
      repo.resetAppearance()
      val afterAppearanceReset = repo.preferences.first()
      assertEquals(AppPreferences().themeMode, afterAppearanceReset.themeMode)
      assertNull(afterAppearanceReset.customBackgroundArgb)
      assertEquals(ReaderReadingMode.SEPIA, afterAppearanceReset.readerReadingMode)
      assertTrue(afterAppearanceReset.appLockEnabled)

      // Full reset restores everything cleanly
      repo.resetAll()
      val afterResetAll = repo.preferences.first()
      assertEquals(AppPreferences(), afterResetAll)
    }
}
