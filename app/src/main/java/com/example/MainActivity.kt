package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
import com.example.data.pdf.PdfWorkspaceStorage
import com.example.domain.model.AppPreferences
import com.example.domain.model.PdfToolId
import com.example.ui.navigation.AiAssistantRoute
import com.example.ui.navigation.FilesRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.PageOrganizerRoute
import com.example.ui.navigation.ReaderRoute
import com.example.ui.navigation.ScannerRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.SignatureLibraryRoute
import com.example.ui.navigation.ToolWorkspaceRoute
import com.example.ui.navigation.ToolsRoute
import com.example.ui.screens.ai.AiAssistantScreen
import com.example.ui.screens.files.FilesScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.reader.PdfReaderScreen
import com.example.ui.screens.scanner.CameraScannerScreen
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
class MainActivity : ComponentActivity() {

  @Inject lateinit var preferencesRepository: PreferencesRepository
  @Inject lateinit var workspaceStorage: PdfWorkspaceStorage

  private var pendingExternalDocId by mutableStateOf<Long?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleIncomingIntent(intent)

    setContent {
      val prefs by
        preferencesRepository.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())

      FolioPdfTheme(
        themeMode = prefs.themeMode,
        dynamicColor = prefs.dynamicColors,
        accentPreset = prefs.accentPreset,
      ) {
        FolioAppShell(
          pendingExternalDocId = pendingExternalDocId,
          onConsumedExternalDoc = { pendingExternalDocId = null },
        )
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
        val folder = preferencesRepository.preferences.first().defaultSaveFolderName
        workspaceStorage.importFromUri(uri, folderName = folder, takePersistable = false).onSuccess {
          doc ->
          pendingExternalDocId = doc.id
        }
      }
    }
  }
}

private data class TopLevelDestination(
  val route: Any,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String,
)

@Composable
private fun FolioAppShell(
  pendingExternalDocId: Long?,
  onConsumedExternalDoc: () -> Unit,
) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination

  val topLevelDestinations =
    listOf(
      TopLevelDestination(
        route = HomeRoute,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        tag = "nav_home",
      ),
      TopLevelDestination(
        route = FilesRoute,
        labelRes = R.string.nav_files,
        selectedIcon = Icons.Rounded.Folder,
        unselectedIcon = Icons.Outlined.Folder,
        tag = "nav_files",
      ),
      TopLevelDestination(
        route = ToolsRoute,
        labelRes = R.string.nav_tools,
        selectedIcon = Icons.Rounded.Build,
        unselectedIcon = Icons.Outlined.Build,
        tag = "nav_tools",
      ),
      TopLevelDestination(
        route = AiAssistantRoute(),
        labelRes = R.string.nav_ai,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        tag = "nav_ai",
      ),
      TopLevelDestination(
        route = SettingsRoute,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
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
          NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            topLevelDestinations.forEach { dest ->
              val selected =
                when (dest.route) {
                  is HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
                  is FilesRoute -> currentDestination?.hasRoute<FilesRoute>() == true
                  is ToolsRoute -> currentDestination?.hasRoute<ToolsRoute>() == true
                  is AiAssistantRoute -> currentDestination?.hasRoute<AiAssistantRoute>() == true
                  is SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                  else -> false
                }
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTopLevel(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(dest.labelRes),
                  )
                },
                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                modifier = Modifier.testTag(dest.tag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (showTopLevelChrome && useNavRail) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            topLevelDestinations.forEach { dest ->
              val selected =
                when (dest.route) {
                  is HomeRoute -> currentDestination?.hasRoute<HomeRoute>() == true
                  is FilesRoute -> currentDestination?.hasRoute<FilesRoute>() == true
                  is ToolsRoute -> currentDestination?.hasRoute<ToolsRoute>() == true
                  is AiAssistantRoute -> currentDestination?.hasRoute<AiAssistantRoute>() == true
                  is SettingsRoute -> currentDestination?.hasRoute<SettingsRoute>() == true
                  else -> false
                }
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTopLevel(dest.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(dest.labelRes),
                  )
                },
                label = { Text(stringResource(dest.labelRes)) },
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

          composable<SettingsRoute> { SettingsScreen() }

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
