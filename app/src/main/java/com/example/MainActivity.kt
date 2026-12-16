package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.PreferencesRepository
import com.example.data.notifications.FolioNotificationManager
import com.example.data.pdf.PdfWorkspaceStorage
import com.example.data.security.AppLockManager
import com.example.domain.model.AppPreferences
import com.example.domain.model.IconPackStyle
import com.example.domain.model.NavBarStyle
import com.example.domain.model.PdfToolId
import com.example.ui.navigation.AiAssistantRoute
import com.example.ui.navigation.FilesRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.PageOrganizerRoute
import com.example.ui.navigation.ReaderRoute
import com.example.ui.navigation.ScannerRoute
import com.example.ui.navigation.SettingsCategoryRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.SignatureLibraryRoute
import com.example.ui.navigation.ToolWorkspaceRoute
import com.example.ui.navigation.ToolsRoute
import com.example.ui.screens.ai.AiAssistantScreen
import com.example.ui.screens.files.FilesScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.reader.PdfReaderScreen
import com.example.ui.screens.scanner.CameraScannerScreen
import com.example.ui.screens.settings.SettingsCategory
import com.example.ui.screens.settings.SettingsCategoryScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.tools.PageOrganizerScreen
import com.example.ui.screens.tools.SignatureLibraryScreen
import com.example.ui.screens.tools.ToolWorkspaceScreen
import com.example.ui.screens.tools.ToolsScreen
import com.example.ui.theme.FolioPdfTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

  @Inject lateinit var preferencesRepository: PreferencesRepository
  @Inject lateinit var workspaceStorage: PdfWorkspaceStorage
  @Inject lateinit var appLockManager: AppLockManager
  @Inject lateinit var notificationManager: FolioNotificationManager

  private var pendingExternalDocId by mutableStateOf<Long?>(null)
  private var pendingExternalUriConfirm by mutableStateOf<Uri?>(null)
  private var isAppLocked by mutableStateOf(false)
  private var lastBackgroundedAtMs: Long = 0L

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    notificationManager.ensureChannels()

    lifecycleScope.launch {
      val initialPrefs = preferencesRepository.preferences.first()
      if (initialPrefs.appLockEnabled && !initialPrefs.appPinHash.isNullOrBlank()) {
        isAppLocked = true
      }
      if (initialPrefs.autoCacheCleanup) {
        workspaceStorage.autoTrimCacheIfNeeded(initialPrefs.thumbnailCacheMb)
      }
    }

    handleIncomingIntent(intent)

    setContent {
      val prefs by
        preferencesRepository.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())

      FolioPdfTheme(preferences = prefs) {
        if (isAppLocked && prefs.appLockEnabled && !prefs.appPinHash.isNullOrBlank()) {
          AppLockOverlay(
            prefs = prefs,
            appLockManager = appLockManager,
            onRequestBiometric = { onResult ->
              appLockManager.promptBiometric(
                activity = this@MainActivity,
                onSuccess = {
                  isAppLocked = false
                  onResult(null)
                },
                onError = { err -> onResult(err) },
              )
            },
            onPinSubmit = { pin ->
              if (appLockManager.verifyPin(pin, prefs.appPinHash)) {
                isAppLocked = false
                true
              } else false
            },
          )
        } else {
          FolioAppShell(
            prefs = prefs,
            pendingExternalDocId = pendingExternalDocId,
            onConsumedExternalDoc = { pendingExternalDocId = null },
          )

          pendingExternalUriConfirm?.let { uri ->
            AlertDialog(
              onDismissRequest = { pendingExternalUriConfirm = null },
              title = { Text("Open External PDF?") },
              text = {
                Text(
                  "Import ${workspaceStorage.resolveDisplayName(uri) ?: "selected PDF"} into your workspace so you can read and annotate it?"
                )
              },
              confirmButton = {
                Button(
                  onClick = {
                    val target = uri
                    pendingExternalUriConfirm = null
                    importExternalUri(target)
                  }
                ) { Text("Import & Open") }
              },
              dismissButton = {
                TextButton(onClick = { pendingExternalUriConfirm = null }) { Text("Cancel") }
              },
            )
          }
        }
      }
    }
  }

  override fun onStop() {
    super.onStop()
    lastBackgroundedAtMs = System.currentTimeMillis()
  }

  override fun onStart() {
    super.onStart()
    if (lastBackgroundedAtMs > 0L) {
      val elapsedMs = System.currentTimeMillis() - lastBackgroundedAtMs
      lastBackgroundedAtMs = 0L
      lifecycleScope.launch {
        val prefs = preferencesRepository.preferences.first()
        if (
          prefs.appLockEnabled &&
            !prefs.appPinHash.isNullOrBlank() &&
            elapsedMs >= prefs.autoLockTimeoutSec * 1000L
        ) {
          isAppLocked = true
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handleIncomingIntent(intent)
  }

  private fun handleIncomingIntent(intent: Intent?) {
    if (intent?.action == Intent.ACTION_VIEW) {
      val uri: Uri = intent.data ?: return
      lifecycleScope.launch {
        val prefs = preferencesRepository.preferences.first()
        if (prefs.secureExternalOpenPrompt) {
          pendingExternalUriConfirm = uri
        } else {
          importExternalUri(uri)
        }
      }
    }
  }

  private fun importExternalUri(uri: Uri) {
    lifecycleScope.launch {
      val folder = preferencesRepository.preferences.first().defaultSaveFolderName
      workspaceStorage.importFromUri(uri, folderName = folder, takePersistable = false).onSuccess {
        doc ->
        pendingExternalDocId = doc.id
      }
    }
  }
}

@Composable
private fun AppLockOverlay(
  prefs: AppPreferences,
  appLockManager: AppLockManager,
  onRequestBiometric: ((String?) -> Unit) -> Unit,
  onPinSubmit: (String) -> Boolean,
) {
  var pin by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }
  val canUseBiometrics = prefs.biometricUnlockEnabled && appLockManager.isBiometricReady()

  LaunchedEffect(canUseBiometrics) {
    if (canUseBiometrics) {
      onRequestBiometric { err -> errorText = err }
    }
  }

  Surface(
    modifier = Modifier.fillMaxSize().testTag("app_lock_overlay"),
    color = MaterialTheme.colorScheme.background,
  ) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
      Column(
        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier =
            Modifier.size(64.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "FolioPDF Locked",
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(30.dp),
          )
        }

        Text("FolioPDF Locked", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(
          text = "Enter your workspace PIN to continue",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        OutlinedTextField(
          value = pin,
          onValueChange = {
            if (it.length <= 8 && it.all(Char::isDigit)) {
              pin = it
              errorText = null
            }
          },
          label = { Text("PIN") },
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
          keyboardActions =
            KeyboardActions(
              onDone = {
                if (!onPinSubmit(pin)) {
                  errorText = "Incorrect PIN. Please try again."
                  pin = ""
                }
              }
            ),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("lock_pin_input"),
        )

        if (errorText != null) {
          Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Button(
          onClick = {
            if (!onPinSubmit(pin)) {
              errorText = "Incorrect PIN. Please try again."
              pin = ""
            }
          },
          enabled = pin.length >= 4,
          modifier = Modifier.fillMaxWidth().testTag("lock_unlock_btn"),
        ) {
          Text("Unlock Workspace")
        }

        if (canUseBiometrics) {
          OutlinedButton(
            onClick = { onRequestBiometric { err -> errorText = err } },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text("Use Biometrics")
          }
        }
      }
    }
  }
}

private data class TopLevelDestination(
  val route: Any,
  val labelRes: Int,
  val roundedIcon: ImageVector,
  val outlinedIcon: ImageVector,
  val tag: String,
)

@Composable
private fun FolioAppShell(
  prefs: AppPreferences,
  pendingExternalDocId: Long?,
  onConsumedExternalDoc: () -> Unit,
) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val useRoundedIcons = prefs.iconStyle == IconPackStyle.ROUNDED

  val topLevelDestinations =
    listOf(
      TopLevelDestination(
        route = HomeRoute,
        labelRes = R.string.nav_home,
        roundedIcon = Icons.Rounded.Home,
        outlinedIcon = Icons.Outlined.Home,
        tag = "nav_home",
      ),
      TopLevelDestination(
        route = FilesRoute,
        labelRes = R.string.nav_files,
        roundedIcon = Icons.Rounded.Folder,
        outlinedIcon = Icons.Outlined.Folder,
        tag = "nav_files",
      ),
      TopLevelDestination(
        route = ToolsRoute,
        labelRes = R.string.nav_tools,
        roundedIcon = Icons.Rounded.Build,
        outlinedIcon = Icons.Outlined.Build,
        tag = "nav_tools",
      ),
      TopLevelDestination(
        route = AiAssistantRoute(),
        labelRes = R.string.nav_ai,
        roundedIcon = Icons.Rounded.AutoAwesome,
        outlinedIcon = Icons.Outlined.AutoAwesome,
        tag = "nav_ai",
      ),
      TopLevelDestination(
        route = SettingsRoute,
        labelRes = R.string.nav_settings,
        roundedIcon = Icons.Rounded.Settings,
        outlinedIcon = Icons.Outlined.Settings,
        tag = "nav_settings",
      ),
    )

  val showTopLevelChrome =
    currentDestination == null ||
      currentDestination.hasRoute<HomeRoute>() ||
      currentDestination.hasRoute<FilesRoute>() ||
      currentDestination.hasRoute<ToolsRoute>() ||
      currentDestination.hasRoute<AiAssistantRoute>() ||
      currentDestination.hasRoute<SettingsRoute>()

  LaunchedEffect(pendingExternalDocId) {
    val docId = pendingExternalDocId ?: return@LaunchedEffect
    navController.navigate(ReaderRoute(documentId = docId, initialPage = 0))
    onConsumedExternalDoc()
  }

  val navigateTopLevel: (Any) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  val launchToolRoute: (PdfToolId) -> Unit = { toolId ->
    when (toolId) {
      PdfToolId.SCAN_CAMERA -> navController.navigate(ScannerRoute)
      PdfToolId.SIGNATURES -> navController.navigate(SignatureLibraryRoute)
      else -> navController.navigate(ToolWorkspaceRoute(toolId = toolId.name))
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (showTopLevelChrome && !useNavRail) {
          if (prefs.navBarStyle == NavBarStyle.FLOATING) {
            Box(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                  topLevelDestinations.forEach { dest ->
                    val selected = isRouteSelected(dest.route, currentDestination)
                    Surface(
                      onClick = { navigateTopLevel(dest.route) },
                      shape = MaterialTheme.shapes.large,
                      color =
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else Color.Transparent,
                      modifier = Modifier.testTag(dest.tag),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Icon(
                          imageVector =
                            if (selected && useRoundedIcons) dest.roundedIcon else dest.outlinedIcon,
                          contentDescription = stringResource(dest.labelRes),
                          tint =
                            if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.size(20.dp),
                        )
                        if (selected) {
                          Text(
                            text = stringResource(dest.labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          } else {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
              topLevelDestinations.forEach { dest ->
                val selected = isRouteSelected(dest.route, currentDestination)
                val showLabel = prefs.navBarStyle == NavBarStyle.LABELED || prefs.improvedIconLabels
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTopLevel(dest.route) },
                  icon = {
                    Icon(
                      imageVector =
                        if (selected && useRoundedIcons) dest.roundedIcon else dest.outlinedIcon,
                      contentDescription = stringResource(dest.labelRes),
                    )
                  },
                  label =
                    if (showLabel) {
                      { Text(stringResource(dest.labelRes), maxLines = 1) }
                    } else null,
                  alwaysShowLabel = showLabel,
                  modifier = Modifier.testTag(dest.tag),
                )
              }
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (showTopLevelChrome && useNavRail) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            topLevelDestinations.forEach { dest ->
              val selected = isRouteSelected(dest.route, currentDestination)
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTopLevel(dest.route) },
                icon = {
                  Icon(
                    imageVector =
                      if (selected && useRoundedIcons) dest.roundedIcon else dest.outlinedIcon,
                    contentDescription = stringResource(dest.labelRes),
                  )
                },
                label =
                  if (prefs.navBarStyle != NavBarStyle.ICON_ONLY || prefs.improvedIconLabels) {
                    { Text(stringResource(dest.labelRes)) }
                  } else null,
                modifier = Modifier.testTag(dest.tag),
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = HomeRoute,
          modifier = Modifier.weight(1f).fillMaxSize(),
        ) {
          composable<HomeRoute> {
            HomeScreen(
              onOpenDocument = { id, page -> navController.navigate(ReaderRoute(id, page)) },
              onOpenScanner = { navController.navigate(ScannerRoute) },
              onOpenTool = launchToolRoute,
              onOpenAllFiles = { navigateTopLevel(FilesRoute) },
            )
          }

          composable<FilesRoute> {
            FilesScreen(
              onOpenDocument = { id, page -> navController.navigate(ReaderRoute(id, page)) },
            )
          }

          composable<ToolsRoute> {
            ToolsScreen(onLaunchTool = launchToolRoute)
          }

          composable<AiAssistantRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<AiAssistantRoute>()
            AiAssistantScreen(
              documentId = args.documentId,
              initialPrompt = args.initialPrompt,
              onOpenDocumentPage = { docId, pageIdx ->
                navController.navigate(ReaderRoute(docId, pageIdx))
              },
            )
          }

          composable<SettingsRoute> {
            SettingsScreen(
              onOpenCategory = { category ->
                navController.navigate(SettingsCategoryRoute(category.name))
              }
            )
          }

          composable<SettingsCategoryRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<SettingsCategoryRoute>()
            SettingsCategoryScreen(
              category = SettingsCategory.fromRouteArg(args.category),
              onBack = { navController.popBackStack() },
            )
          }

          composable<ReaderRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<ReaderRoute>()
            PdfReaderScreen(
              documentId = args.documentId,
              initialPage = args.initialPage,
              onBack = { navController.popBackStack() },
              onAskAiWithText = { docId, text ->
                navController.navigate(AiAssistantRoute(documentId = docId, initialPrompt = text))
              },
              onOpenOrganizer = { docId ->
                navController.navigate(PageOrganizerRoute(documentId = docId))
              },
            )
          }

          composable<ScannerRoute> {
            CameraScannerScreen(
              onBack = { navController.popBackStack() },
              onOpenDocument = { docId ->
                navController.popBackStack()
                navController.navigate(ReaderRoute(docId, 0))
              },
            )
          }

          composable<ToolWorkspaceRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<ToolWorkspaceRoute>()
            val toolId =
              runCatching { PdfToolId.valueOf(args.toolId) }.getOrDefault(PdfToolId.COMPRESS)
            ToolWorkspaceScreen(
              toolId = toolId,
              initialDocId = args.documentId,
              onBack = { navController.popBackStack() },
              onOpenDocument = { docId ->
                if (toolId == PdfToolId.ORGANIZE) {
                  navController.navigate(PageOrganizerRoute(documentId = docId))
                } else {
                  navController.navigate(ReaderRoute(docId, 0))
                }
              },
            )
          }

          composable<PageOrganizerRoute> { backStackEntry ->
            val args = backStackEntry.toRoute<PageOrganizerRoute>()
            PageOrganizerScreen(
              documentId = args.documentId,
              onBack = { navController.popBackStack() },
              onOpenDocument = { docId ->
                navController.popBackStack()
                navController.navigate(ReaderRoute(docId, 0))
              },
            )
          }

          composable<SignatureLibraryRoute> {
            SignatureLibraryScreen(onBack = { navController.popBackStack() })
          }
        }
      }
    }
  }
}

private fun isRouteSelected(
  route: Any,
  currentDestination: androidx.navigation.NavDestination?,
): Boolean {
  return when (route) {
    is HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
    is FilesRoute -> currentDestination?.hasRoute<FilesRoute>() == true
    is ToolsRoute -> currentDestination?.hasRoute<ToolsRoute>() == true
    is AiAssistantRoute -> currentDestination?.hasRoute<AiAssistantRoute>() == true
    is SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
    else -> false
  }
}
