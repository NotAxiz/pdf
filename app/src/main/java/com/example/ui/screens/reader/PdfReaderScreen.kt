package com.example.ui.screens.reader

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.pdf.AnnotationToolMode
import com.example.data.pdf.PdfEditorElement
import com.example.data.pdf.TextAlignOption
import com.example.domain.model.IconPackStyle
import com.example.domain.model.LayoutDirectionPref
import com.example.domain.model.PageLayoutMode
import com.example.domain.model.ReaderReadingMode
import com.example.domain.model.ReaderToolbarAction
import com.example.domain.model.ReadingDirection
import com.example.domain.model.ToolbarAppearanceStyle
import com.example.domain.model.ToolbarLabelMode
import com.example.ui.screens.settings.iconForToolbarAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
  documentId: Long,
  initialPage: Int,
  onBack: () -> Unit,
  onOpenOrganizer: (docId: Long) -> Unit,
  viewModel: PdfReaderViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  LaunchedEffect(documentId) {
    viewModel.initDocument(documentId, initialPage)
  }

  // Apply optional brightness override cleanly while reader is open
  val activity = context as? Activity
  DisposableEffect(state.brightnessOverride, activity) {
    val window = activity?.window
    val originalBrightness = window?.attributes?.screenBrightness ?: -1f
    if (window != null && state.brightnessOverride >= 0f) {
      val lp = window.attributes
      lp.screenBrightness = state.brightnessOverride.coerceIn(0.05f, 1f)
      window.attributes = lp
    }
    onDispose {
      if (window != null) {
        val lp = window.attributes
        lp.screenBrightness = originalBrightness
        window.attributes = lp
      }
    }
  }

  // Apply keep-screen-awake preference while reader is open
  val hostView = LocalView.current
  DisposableEffect(state.preferences.keepScreenAwake, hostView) {
    val prevKeep = hostView.keepScreenOn
    hostView.keepScreenOn = state.preferences.keepScreenAwake
    onDispose { hostView.keepScreenOn = prevKeep }
  }

  LaunchedEffect(state.statusMessage) {
    state.statusMessage?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearMessage()
    }
  }

  var showOverflow by remember { mutableStateOf(false) }
  var showSearchSheet by remember { mutableStateOf(false) }
  var showNavDrawerSheet by remember { mutableStateOf(false) }
  var showThumbnailsStrip by remember(state.preferences.showPageThumbnails) {
    mutableStateOf(state.preferences.showPageThumbnails)
  }
  var showBrightnessDialog by remember { mutableStateOf(false) }
  var showTextSelectionSheet by remember { mutableStateOf(false) }
  var showSaveDialog by remember { mutableStateOf(false) }
  var showSignatureDialog by remember { mutableStateOf(false) }
  var pendingTextPos by remember { mutableStateOf<Pair<Float, Float>?>(null) }
  var pendingNotePos by remember { mutableStateOf<Pair<Float, Float>?>(null) }
  var pendingStampPos by remember { mutableStateOf<Pair<Float, Float>?>(null) }
  var viewingNote by remember { mutableStateOf<PdfEditorElement.StickyNoteOverlay?>(null) }
  var passwordInput by remember { mutableStateOf("") }

  val imagePlaceLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        viewModel.addImageFromUri(state.currentPage, uri, isSignature = false)
      }
    }

  val exportPdfLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
      if (uri != null) viewModel.exportToUri(uri)
    }

  if (state.fullScreen) {
    BackHandler { viewModel.toggleFullScreen() }
  }

  val listState = rememberLazyListState()
  val pagerState =
    rememberPagerState(
      initialPage = state.currentPage.coerceAtLeast(0),
      pageCount = { state.pageCount.coerceAtLeast(1) },
    )

  // Sync page changes from vertical LazyColumn
  LaunchedEffect(listState, state.readingDirection, state.pageLayout) {
    if (state.readingDirection == ReadingDirection.VERTICAL && state.pageLayout == PageLayoutMode.CONTINUOUS) {
      snapshotFlow { listState.firstVisibleItemIndex }
        .distinctUntilChanged()
        .collect { idx -> viewModel.onPageChanged(idx) }
    }
  }

  // Sync page changes from HorizontalPager
  LaunchedEffect(pagerState, state.readingDirection, state.pageLayout) {
    if (state.readingDirection == ReadingDirection.HORIZONTAL || state.pageLayout == PageLayoutMode.SINGLE_PAGE) {
      snapshotFlow { pagerState.currentPage }
        .distinctUntilChanged()
        .collect { idx -> viewModel.onPageChanged(idx) }
    }
  }

  fun jumpToPage(target: Int) {
    val clamped = target.coerceIn(0, (state.pageCount - 1).coerceAtLeast(0))
    viewModel.onPageChanged(clamped)
    scope.launch {
      if (state.readingDirection == ReadingDirection.VERTICAL && state.pageLayout == PageLayoutMode.CONTINUOUS) {
        listState.animateScrollToItem(clamped)
      } else {
        pagerState.animateScrollToPage(clamped)
      }
    }
  }

  val isBookmarked = state.bookmarks.any { it.pageIndex == state.currentPage }

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      if (!state.fullScreen) {
        TopAppBar(
          title = {
            Column {
              Text(
                text = state.document?.title ?: "PDF Reader",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (state.pageCount > 0) {
                Text(
                  text = "Page ${state.currentPage + 1} of ${state.pageCount}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_btn")) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
          },
          actions = {
            if (state.isEditMode) {
              IconButton(onClick = viewModel::undo, enabled = state.canUndo) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
              }
              IconButton(onClick = viewModel::redo, enabled = state.canRedo) {
                Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
              }
              IconButton(
                onClick = { showSaveDialog = true },
                modifier = Modifier.testTag("reader_save_edits_btn"),
              ) {
                Icon(Icons.Rounded.Save, contentDescription = "Save edits")
              }
            } else {
              IconButton(onClick = { showSearchSheet = true }) {
                Icon(Icons.Rounded.Search, contentDescription = "Search inside PDF")
              }
              IconButton(onClick = viewModel::toggleBookmarkCurrentPage) {
                Icon(
                  imageVector =
                    if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                  contentDescription = "Toggle bookmark",
                  tint =
                    if (isBookmarked) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.onSurface,
                )
              }
              if (state.preferences.showBookmarksPanel) {
                IconButton(onClick = { showNavDrawerSheet = true }) {
                  Icon(Icons.AutoMirrored.Rounded.ListAlt, contentDescription = "Outline & bookmarks")
                }
              }
            }
            IconButton(
              onClick = { viewModel.setEditMode(!state.isEditMode) },
              modifier = Modifier.testTag("reader_toggle_edit_btn"),
            ) {
              Icon(
                imageVector = if (state.isEditMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                contentDescription = if (state.isEditMode) "Finish editing" else "Edit & annotate",
              )
            }
            IconButton(onClick = { showOverflow = true }) {
              Icon(Icons.Rounded.MoreVert, contentDescription = "More reader options")
            }
            DropdownMenu(expanded = showOverflow, onDismissRequest = { showOverflow = false }) {
              DropdownMenuItem(
                text = { Text("Select & copy page text") },
                leadingIcon = { Icon(Icons.Rounded.SelectAll, contentDescription = null) },
                onClick = {
                  showOverflow = false
                  viewModel.loadCurrentPageText()
                  showTextSelectionSheet = true
                },
              )
              DropdownMenuItem(
                text = { Text(if (state.darkReadingMode) "Standard paper mode" else "Dark reading mode") },
                leadingIcon = { Icon(Icons.Rounded.DarkMode, contentDescription = null) },
                onClick = {
                  showOverflow = false
                  viewModel.toggleDarkReadingMode()
                },
              )
              DropdownMenuItem(
                text = { Text("Screen brightness") },
                leadingIcon = { Icon(Icons.Rounded.Brightness6, contentDescription = null) },
                onClick = {
                  showOverflow = false
                  showBrightnessDialog = true
                },
              )
              DropdownMenuItem(
                text = { Text("Rotate current page +90°") },
                leadingIcon = { Icon(Icons.Rounded.RotateRight, contentDescription = null) },
                onClick = {
                  showOverflow = false
                  viewModel.rotateCurrentOrAllPages(allPages = false)
                },
              )
              DropdownMenuItem(
                text = { Text("Organize / Reorder pages") },
                leadingIcon = { Icon(Icons.Rounded.ViewAgenda, contentDescription = null) },
                onClick = {
                  showOverflow = false
                  onOpenOrganizer(documentId)
                },
              )
              DropdownMenuItem(
                text = { Text("Print PDF") },
                leadingIcon = { Icon(Icons.Rounded.Print, contentDescription = null) },
                onClick = {
                  showOverflow = false
                  viewModel.printDocument(context)
                },
              )
              DropdownMenuItem(
                text = { Text("Share PDF") },
                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                onClick = {
                  showOverflow = false
                  viewModel.shareIntent()?.let { intent ->
                    context.startActivity(Intent.createChooser(intent, "Share PDF"))
                  }
                },
              )
              DropdownMenuItem(
                text = { Text("Save copy to device") },
                leadingIcon = { Icon(Icons.Rounded.Save, contentDescription = null) },
                onClick = {
                  showOverflow = false
                  exportPdfLauncher.launch("${state.document?.title ?: "Document"}.pdf")
                },
              )
            }
          },
        )
      }
    },
    bottomBar = {
      if (!state.fullScreen && state.loadState is ReaderLoadState.Ready) {
        Surface(
          tonalElevation = 3.dp,
          shadowElevation = 6.dp,
          color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            if (state.isEditMode) {
              // Edit & Annotation Toolbar
              LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                val tools =
                  listOf(
                    AnnotationToolMode.HIGHLIGHT,
                    AnnotationToolMode.UNDERLINE,
                    AnnotationToolMode.STRIKETHROUGH,
                    AnnotationToolMode.PEN,
                    AnnotationToolMode.ERASER,
                    AnnotationToolMode.TEXT,
                    AnnotationToolMode.TEXT_BOX,
                    AnnotationToolMode.STICKY_NOTE,
                    AnnotationToolMode.ARROW,
                    AnnotationToolMode.LINE,
                    AnnotationToolMode.RECTANGLE,
                    AnnotationToolMode.CIRCLE,
                    AnnotationToolMode.STAMP,
                    AnnotationToolMode.IMAGE,
                    AnnotationToolMode.SIGNATURE,
                    AnnotationToolMode.REDACT,
                  )
                items(tools) { tool ->
                  FilterChip(
                    selected = state.activeTool == tool,
                    onClick = {
                      when (tool) {
                        AnnotationToolMode.IMAGE ->
                          imagePlaceLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                          )
                        AnnotationToolMode.SIGNATURE -> showSignatureDialog = true
                        else -> viewModel.selectTool(tool)
                      }
                    },
                    label = { Text(tool.label) },
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text("Color:", style = MaterialTheme.typography.labelSmall)
                listOf(
                    0xFFC84B31.toInt(),
                    0xFFFFD54F.toInt(),
                    0xFF1B3B5A.toInt(),
                    0xFF2E6F64.toInt(),
                    0xFF191C1F.toInt(),
                  )
                  .forEach { argb ->
                    Surface(
                      modifier =
                        Modifier.size(24.dp).clip(CircleShape).clickable {
                          viewModel.setActiveColor(argb)
                        },
                      color = Color(argb),
                      border =
                        if (state.activeColorArgb == argb)
                          BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
                        else null,
                    ) {}
                  }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                  text = "${state.editorElements.size} edits",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            } else {
              // Thumbnail Strip when expanded
              AnimatedVisibility(visible = showThumbnailsStrip && state.pageCount > 0) {
                LazyRow(
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  items(state.pageCount) { idx ->
                    val selected = idx == state.currentPage
                    Surface(
                      modifier =
                        Modifier.size(width = 58.dp, height = 78.dp)
                          .clip(RoundedCornerShape(8.dp))
                          .clickable { jumpToPage(idx) },
                      border =
                        BorderStroke(
                          if (selected) 2.dp else 1.dp,
                          if (selected) MaterialTheme.colorScheme.primary
                          else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        ),
                      shape = RoundedCornerShape(8.dp),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        PdfPageBitmapView(
                          pageIndex = idx,
                          widthPx = 180,
                          isThumbnail = true,
                          darkReadingMode = state.darkReadingMode,
                          renderProvider = { p, w, t -> viewModel.renderPageBitmap(p, w, t) },
                        )
                        Surface(
                          modifier = Modifier.align(Alignment.BottomCenter).padding(3.dp),
                          shape = RoundedCornerShape(4.dp),
                          color = Color.Black.copy(alpha = 0.65f),
                        ) {
                          Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }

              // Reading progress indicator
              if (state.preferences.showReadingProgress) {
                val progress =
                  if (state.pageCount > 1) state.currentPage.toFloat() / (state.pageCount - 1) else 1f
                LinearProgressIndicator(
                  progress = { progress },
                  modifier = Modifier.fillMaxWidth().height(3.dp),
                )
              }

              val visibleActions =
                state.preferences.toolbarActionOrder.filterNot {
                  it in state.preferences.hiddenToolbarActions
                }
              val showBarLabels =
                state.preferences.toolbarLabelMode == ToolbarLabelMode.ICON_AND_LABEL ||
                  state.preferences.improvedIconLabels
              val useCompactBar = state.preferences.compactToolbar
              val useRounded = state.preferences.iconStyle == IconPackStyle.ROUNDED

              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = if (useCompactBar) 0.dp else 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (useCompactBar) 2.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                visibleActions.forEach { action ->
                  val onActionClick: () -> Unit = {
                    when (action) {
                      ReaderToolbarAction.THUMBNAILS ->
                        showThumbnailsStrip = !showThumbnailsStrip
                      ReaderToolbarAction.DIRECTION -> viewModel.toggleReadingDirection()
                      ReaderToolbarAction.LAYOUT -> viewModel.togglePageLayout()
                      ReaderToolbarAction.ZOOM ->
                        if (state.fitModeLabel == "Fit Width") viewModel.fitPage()
                        else viewModel.fitWidth()
                      ReaderToolbarAction.BOOKMARK -> viewModel.toggleBookmarkCurrentPage()
                      ReaderToolbarAction.SEARCH -> showSearchSheet = true
                      ReaderToolbarAction.EDIT -> viewModel.setEditMode(!state.isEditMode)
                      ReaderToolbarAction.ROTATE -> viewModel.rotateCurrentOrAllPages(allPages = false)
                      ReaderToolbarAction.FULLSCREEN -> viewModel.toggleFullScreen()
                      ReaderToolbarAction.PRINT -> viewModel.printDocument(context)
                      ReaderToolbarAction.SHARE ->
                        viewModel.shareIntent()?.let { intent ->
                          context.startActivity(Intent.createChooser(intent, "Share PDF"))
                        }
                    }
                  }
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 2.dp),
                  ) {
                    IconButton(onClick = onActionClick) {
                      Icon(
                        imageVector = iconForToolbarAction(action, useRounded),
                        contentDescription = action.label,
                        tint =
                          if (action == ReaderToolbarAction.BOOKMARK && isBookmarked)
                            MaterialTheme.colorScheme.secondary
                          else MaterialTheme.colorScheme.onSurface,
                      )
                    }
                    if (showBarLabels) {
                      Text(
                        text =
                          if (action == ReaderToolbarAction.ZOOM) "${(state.zoom * 100).toInt()}%"
                          else action.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    val effectiveReadingMode =
      if (state.darkReadingMode) ReaderReadingMode.NIGHT
      else state.preferences.readerReadingMode
    val canvasBackground =
      when (effectiveReadingMode) {
        ReaderReadingMode.NIGHT -> Color(0xFF0E1013)
        ReaderReadingMode.SEPIA -> Color(0xFFE7D9BE)
        ReaderReadingMode.EYE_COMFORT -> Color(0xFFEDE4CE)
        ReaderReadingMode.CUSTOM -> Color(state.preferences.customPdfBgArgb).copy(alpha = 0.85f)
        ReaderReadingMode.STANDARD -> MaterialTheme.colorScheme.surfaceContainerHighest
      }

    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .background(canvasBackground)
    ) {
      when (val load = state.loadState) {
        is ReaderLoadState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              CircularProgressIndicator()
              Spacer(modifier = Modifier.height(12.dp))
              Text("Opening PDF...", style = MaterialTheme.typography.bodyMedium)
            }
          }
        }

        is ReaderLoadState.NeedsPassword -> {
          AlertDialog(
            onDismissRequest = onBack,
            title = { Text("Protected PDF") },
            text = {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(load.message ?: "Enter password to unlock and read this PDF.")
                OutlinedTextField(
                  value = passwordInput,
                  onValueChange = { passwordInput = it },
                  label = { Text("Password") },
                  visualTransformation = PasswordVisualTransformation(),
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            },
            confirmButton = {
              Button(onClick = { viewModel.submitPassword(passwordInput) }) { Text("Unlock") }
            },
            dismissButton = { TextButton(onClick = onBack) { Text("Cancel") } },
          )
        }

        is ReaderLoadState.Error -> {
          Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(load.message, color = MaterialTheme.colorScheme.error)
              Spacer(modifier = Modifier.height(12.dp))
              Button(onClick = onBack) { Text("Back") }
            }
          }
        }

        is ReaderLoadState.Ready -> {
          var localZoom by remember { mutableFloatStateOf(state.zoom) }
          var panX by remember { mutableFloatStateOf(0f) }
          var panY by remember { mutableFloatStateOf(0f) }
          var settledZoomTier by remember { mutableIntStateOf(0) }

          // Keep localZoom in sync when user changes zoom via toolbar buttons / fit modes
          LaunchedEffect(state.zoom) {
            if (kotlin.math.abs(state.zoom - localZoom) > 0.04f) {
              localZoom = state.zoom
              if (state.zoom <= 1.04f) {
                panX = 0f
                panY = 0f
              }
            }
          }

          // Debounce bitmap resolution tier upgrade & ViewModel zoom sync after gesture settles
          LaunchedEffect(localZoom) {
            delay(160)
            val desiredTier = if (localZoom > 1.32f) 1 else 0
            settledZoomTier = desiredTier
            if (kotlin.math.abs(localZoom - state.zoom) > 0.02f) {
              viewModel.setZoom(localZoom, "Pinch")
            }
          }

          BoxWithConstraints(
            modifier =
              Modifier.fillMaxSize().let { base ->
                if (!state.isEditMode) {
                  base
                    .pointerInput(Unit) {
                      detectTapGestures(
                        onDoubleTap = {
                          if (localZoom > 1.25f) {
                            localZoom = 1f
                            panX = 0f
                            panY = 0f
                          } else {
                            localZoom = 2.1f
                          }
                        }
                      )
                    }
                    .pointerInput(Unit) {
                      detectTransformGestures { _, pan, zoomDelta, _ ->
                        val nextZoom = (localZoom * zoomDelta).coerceIn(0.85f, 3.5f)
                        localZoom = nextZoom
                        if (nextZoom > 1.04f) {
                          val maxPanX = (size.width * (nextZoom - 1f)) / 2f
                          val maxPanY = (size.height * (nextZoom - 1f)) / 2f
                          panX = (panX + pan.x).coerceIn(-maxPanX, maxPanX)
                          panY = (panY + pan.y).coerceIn(-maxPanY, maxPanY)
                        } else {
                          panX = 0f
                          panY = 0f
                        }
                      }
                    }
                } else base
              }
          ) {
            val containerWidthPx =
              with(androidx.compose.ui.platform.LocalDensity.current) { maxWidth.toPx().toInt() }
            val baseRenderWidthPx = containerWidthPx.coerceIn(720, 1280)
            val zoomedRenderWidthPx = (baseRenderWidthPx * 1.55f).toInt().coerceAtMost(1920)
            val effectiveRenderWidthPx =
              if (settledZoomTier > 0) zoomedRenderWidthPx else baseRenderWidthPx

            // Preload adjacent pages silently so scrolling feels instant
            LaunchedEffect(state.currentPage, baseRenderWidthPx) {
              viewModel.preloadAdjacentPages(state.currentPage, baseRenderWidthPx)
            }

            val pageRenderModifier =
              Modifier.graphicsLayer {
                scaleX = localZoom
                scaleY = localZoom
                translationX = panX
                translationY = panY
              }

            val layoutDir =
              if (state.preferences.layoutDirectionPref == LayoutDirectionPref.RTL) LayoutDirection.Rtl
              else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
              if (state.readingDirection == ReadingDirection.VERTICAL &&
                  state.pageLayout == PageLayoutMode.CONTINUOUS) {
                LazyColumn(
                  state = listState,
                  modifier = Modifier.fillMaxSize().then(pageRenderModifier),
                  contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp),
                  verticalArrangement = Arrangement.spacedBy(state.preferences.pageSpacingDp.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  items(state.pageCount, key = { it }) { pageIdx ->
                    val ratio = state.pageAspectRatios.getOrElse(pageIdx) { 0.707f }
                    val targetWidth =
                      if (pageIdx == state.currentPage) effectiveRenderWidthPx else baseRenderWidthPx
                    PdfPageWithEditorCard(
                      pageIndex = pageIdx,
                      aspectRatio = ratio,
                      renderWidthPx = targetWidth,
                      darkReadingMode = state.darkReadingMode,
                      state = state,
                      viewModel = viewModel,
                      onRequestAddTextAt = { x, y -> pendingTextPos = x to y },
                      onRequestAddNoteAt = { x, y -> pendingNotePos = x to y },
                      onRequestAddStampAt = { x, y -> pendingStampPos = x to y },
                      onStickyNoteClick = { viewingNote = it },
                    )
                  }
                }
              } else {
                HorizontalPager(
                  state = pagerState,
                  pageSpacing = state.preferences.pageSpacingDp.dp,
                  modifier = Modifier.fillMaxSize().then(pageRenderModifier),
                ) { pageIdx ->
                  val ratio = state.pageAspectRatios.getOrElse(pageIdx) { 0.707f }
                  val targetWidth =
                    if (pageIdx == state.currentPage) effectiveRenderWidthPx else baseRenderWidthPx
                  Box(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    PdfPageWithEditorCard(
                      pageIndex = pageIdx,
                      aspectRatio = ratio,
                      renderWidthPx = targetWidth,
                      darkReadingMode = state.darkReadingMode,
                      state = state,
                      viewModel = viewModel,
                      onRequestAddTextAt = { x, y -> pendingTextPos = x to y },
                      onRequestAddNoteAt = { x, y -> pendingNotePos = x to y },
                      onRequestAddStampAt = { x, y -> pendingStampPos = x to y },
                      onStickyNoteClick = { viewingNote = it },
                    )
                  }
                }
              }
            }
          }

          if (state.preferences.showPageNumbers && state.pageCount > 0) {
            Surface(
              modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.82f),
            ) {
              Text(
                text = "${state.currentPage + 1} / ${state.pageCount}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }

          if (state.fullScreen) {
            Surface(
              modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
              shape = CircleShape,
              color = Color.Black.copy(alpha = 0.6f),
            ) {
              IconButton(onClick = viewModel::toggleFullScreen) {
                Icon(
                  Icons.Rounded.FullscreenExit,
                  contentDescription = "Exit full screen",
                  tint = Color.White,
                )
              }
            }
          }
        }
      }

      if (state.isSavingEdits) {
        Box(
          modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)),
          contentAlignment = Alignment.Center,
        ) {
          Surface(shape = MaterialTheme.shapes.medium, tonalElevation = 6.dp) {
            Row(
              modifier = Modifier.padding(20.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(24.dp))
              Text("Saving PDF changes...")
            }
          }
        }
      }
    }
  }

  // Search Sheet
  if (showSearchSheet) {
    ModalBottomSheet(onDismissRequest = { showSearchSheet = false }) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Search in Document", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
          value = state.searchQuery,
          onValueChange = viewModel::searchInPdf,
          placeholder = { Text("Enter phrase or keyword") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (state.isSearching) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        LazyColumn(modifier = Modifier.height(280.dp)) {
          items(state.searchResults) { match ->
            ListItem(
              headlineContent = {
                Text("Page ${match.pageIndex + 1} (${match.matchCountOnPage} matches)")
              },
              supportingContent = { Text(match.snippet, maxLines = 2, overflow = TextOverflow.Ellipsis) },
              modifier =
                Modifier.clickable {
                  jumpToPage(match.pageIndex)
                  showSearchSheet = false
                },
            )
          }
        }
      }
    }
  }

  // Outline / Bookmarks / Links Sheet
  if (showNavDrawerSheet) {
    var navTab by remember { mutableIntStateOf(0) }
    ModalBottomSheet(onDismissRequest = { showNavDrawerSheet = false }) {
      Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        TabRow(selectedTabIndex = navTab) {
          Tab(selected = navTab == 0, onClick = { navTab = 0 }, text = { Text("Contents (${state.outline.size})") })
          Tab(selected = navTab == 1, onClick = { navTab = 1 }, text = { Text("Bookmarks (${state.bookmarks.size})") })
          Tab(selected = navTab == 2, onClick = { navTab = 2 }, text = { Text("Links (${state.links.size})") })
        }
        LazyColumn(modifier = Modifier.height(300.dp)) {
          when (navTab) {
            0 -> {
              if (state.outline.isEmpty()) {
                item {
                  Text(
                    "This PDF has no embedded Table of Contents.",
                    modifier = Modifier.padding(20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              } else {
                items(state.outline) { node ->
                  ListItem(
                    headlineContent = {
                      Text(
                        text = node.title,
                        modifier = Modifier.padding(start = (node.level * 14).dp),
                      )
                    },
                    trailingContent = { Text("p.${node.pageIndex + 1}") },
                    modifier =
                      Modifier.clickable {
                        jumpToPage(node.pageIndex)
                        showNavDrawerSheet = false
                      },
                  )
                }
              }
            }
            1 -> {
              if (state.bookmarks.isEmpty()) {
                item {
                  Text(
                    "No bookmarks yet. Tap the bookmark icon in the toolbar to save a page.",
                    modifier = Modifier.padding(20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              } else {
                items(state.bookmarks) { bm ->
                  ListItem(
                    headlineContent = { Text(bm.label) },
                    leadingContent = { Icon(Icons.Rounded.Bookmark, contentDescription = null) },
                    modifier =
                      Modifier.clickable {
                        jumpToPage(bm.pageIndex)
                        showNavDrawerSheet = false
                      },
                  )
                }
              }
            }
            2 -> {
              if (state.links.isEmpty()) {
                item {
                  Text(
                    "No internal or external hyperlinks found in this PDF.",
                    modifier = Modifier.padding(20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              } else {
                items(state.links) { link ->
                  ListItem(
                    headlineContent = { Text(link.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { Text("On page ${link.pageIndex + 1}") },
                    leadingContent = { Icon(Icons.Rounded.Link, contentDescription = null) },
                    modifier =
                      Modifier.clickable {
                        if (link.targetPage != null) {
                          jumpToPage(link.targetPage)
                        } else if (link.url != null) {
                          runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                          }
                        }
                        showNavDrawerSheet = false
                      },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  // Page Text Selection, Copy & Ask AI Sheet
  if (showTextSelectionSheet) {
    ModalBottomSheet(onDismissRequest = { showTextSelectionSheet = false }) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Page ${state.currentPage + 1} Text", style = MaterialTheme.typography.titleMedium)
          TextButton(
            onClick = {
              clipboard.setText(AnnotatedString(state.extractedPageText))
            },
            enabled = state.extractedPageText.isNotBlank(),
          ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Copy All")
          }
        }
        Surface(
          modifier = Modifier.fillMaxWidth().height(260.dp),
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
          LazyColumn(contentPadding = PaddingValues(12.dp)) {
            item {
              SelectionContainer {
                Text(
                  text =
                    state.extractedPageText.ifBlank {
                      "No selectable text layer found on this page. Use the OCR Searchable PDF tool for scanned pages."
                    },
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showBrightnessDialog) {
    var b by remember { mutableFloatStateOf(if (state.brightnessOverride < 0f) 0.7f else state.brightnessOverride) }
    AlertDialog(
      onDismissRequest = { showBrightnessDialog = false },
      title = { Text("Reading Brightness") },
      text = {
        Column {
          Slider(value = b, onValueChange = { b = it; viewModel.setBrightness(it) }, valueRange = 0.08f..1f)
          TextButton(onClick = { viewModel.setBrightness(-1f); showBrightnessDialog = false }) {
            Text("Use system brightness")
          }
        }
      },
      confirmButton = { TextButton(onClick = { showBrightnessDialog = false }) { Text("Done") } },
    )
  }

  // Add Text / Text Box Dialog
  pendingTextPos?.let { (nx, ny) ->
    var txt by remember { mutableStateOf("") }
    var fontSize by remember { mutableFloatStateOf(14f) }
    var bold by remember { mutableStateOf(false) }
    var italic by remember { mutableStateOf(false) }
    var underline by remember { mutableStateOf(false) }
    var align by remember { mutableStateOf(TextAlignOption.LEFT) }
    val boxed = state.activeTool == AnnotationToolMode.TEXT_BOX
    AlertDialog(
      onDismissRequest = { pendingTextPos = null },
      title = { Text(if (boxed) "Add Text Box" else "Add Text") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = txt,
            onValueChange = { txt = it },
            label = { Text("Text") },
            modifier = Modifier.fillMaxWidth(),
          )
          Text("Size: ${fontSize.toInt()} pt", style = MaterialTheme.typography.labelSmall)
          Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 10f..28f)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = bold, onClick = { bold = !bold }, label = { Text("Bold") })
            FilterChip(selected = italic, onClick = { italic = !italic }, label = { Text("Italic") })
            FilterChip(selected = underline, onClick = { underline = !underline }, label = { Text("Underline") })
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextAlignOption.entries.forEach { opt ->
              FilterChip(selected = align == opt, onClick = { align = opt }, label = { Text(opt.label) })
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (txt.isNotBlank()) {
              viewModel.addTextElement(
                pageIndex = state.currentPage,
                x = nx,
                y = ny,
                text = txt.trim(),
                fontSize = fontSize,
                bold = bold,
                italic = italic,
                underline = underline,
                alignment = align,
                isBoxed = boxed,
              )
            }
            pendingTextPos = null
          }
        ) {
          Text("Place")
        }
      },
      dismissButton = { TextButton(onClick = { pendingTextPos = null }) { Text("Cancel") } },
    )
  }

  pendingNotePos?.let { (nx, ny) ->
    var title by remember { mutableStateOf("Note") }
    var comment by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { pendingNotePos = null },
      title = { Text("Add Sticky Note") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
          OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("Comment") })
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (comment.isNotBlank()) viewModel.addStickyNote(state.currentPage, nx, ny, title, comment)
            pendingNotePos = null
          }
        ) {
          Text("Add")
        }
      },
      dismissButton = { TextButton(onClick = { pendingNotePos = null }) { Text("Cancel") } },
    )
  }

  pendingStampPos?.let { (nx, ny) ->
    val stamps = listOf("APPROVED", "CONFIDENTIAL", "DRAFT", "REVIEWED", "FINAL")
    AlertDialog(
      onDismissRequest = { pendingStampPos = null },
      title = { Text("Choose Stamp") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          stamps.forEach { label ->
            Surface(
              modifier =
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable {
                  viewModel.addStamp(state.currentPage, nx, ny, label)
                  pendingStampPos = null
                },
              shape = MaterialTheme.shapes.small,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { pendingStampPos = null }) { Text("Cancel") } },
    )
  }

  viewingNote?.let { note ->
    AlertDialog(
      onDismissRequest = { viewingNote = null },
      title = { Text(note.title) },
      text = { Text(note.comment) },
      confirmButton = { TextButton(onClick = { viewingNote = null }) { Text("Close") } },
      dismissButton = {
        TextButton(
          onClick = {
            viewModel.removeEditorElement(note.id)
            viewingNote = null
          }
        ) {
          Text("Delete", color = MaterialTheme.colorScheme.error)
        }
      },
    )
  }

  if (showSignatureDialog) {
    SignaturePickerDialog(
      signatures = state.signatures,
      onDismiss = { showSignatureDialog = false },
      onSelectSaved = { sig -> viewModel.placeSavedSignature(state.currentPage, sig) },
      onSaveDrawn = { name, bmp, type -> viewModel.saveNewDrawnSignature(name, bmp, type) },
      onSaveTyped = { name, text, color, italic -> viewModel.saveTypedSignature(name, text, color, italic) },
      onImportImageUri = { uri -> viewModel.addImageFromUri(state.currentPage, uri, isSignature = true) },
    )
  }

  if (showSaveDialog) {
    var outName by remember { mutableStateOf("${state.document?.title ?: "Document"}_edited") }
    var overwrite by remember { mutableStateOf(false) }
    AlertDialog(
      onDismissRequest = { showSaveDialog = false },
      title = { Text("Save Annotated PDF") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (!overwrite) {
            OutlinedTextField(
              value = outName,
              onValueChange = { outName = it },
              label = { Text("New file name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = !overwrite,
              onClick = { overwrite = false },
              label = { Text("Save as copy") },
            )
            FilterChip(
              selected = overwrite,
              onClick = { overwrite = true },
              label = { Text("Overwrite original") },
            )
          }
          if (state.editorElements.any { it is PdfEditorElement.RedactionBox }) {
            Text(
              "Redaction notice: Redacted regions will be permanently burned into flattened page pixels so underlying text cannot be recovered.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showSaveDialog = false
            viewModel.saveEdits(outName, overwrite)
          }
        ) {
          Text("Save")
        }
      },
      dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun PdfPageWithEditorCard(
  pageIndex: Int,
  aspectRatio: Float,
  renderWidthPx: Int,
  darkReadingMode: Boolean,
  state: ReaderUiState,
  viewModel: PdfReaderViewModel,
  onRequestAddTextAt: (Float, Float) -> Unit,
  onRequestAddNoteAt: (Float, Float) -> Unit,
  onRequestAddStampAt: (Float, Float) -> Unit,
  onStickyNoteClick: (PdfEditorElement.StickyNoteOverlay) -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().aspectRatio(aspectRatio.coerceIn(0.4f, 2.2f)),
    shape = RoundedCornerShape(4.dp),
    shadowElevation = 3.dp,
    color = Color.White,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      PdfPageBitmapView(
        pageIndex = pageIndex,
        widthPx = renderWidthPx.coerceIn(480, 1920),
        isThumbnail = false,
        darkReadingMode = darkReadingMode,
        readingMode = state.preferences.readerReadingMode,
        customBgArgb = state.preferences.customPdfBgArgb,
        cachedProvider = { p, t -> viewModel.getBestCachedBitmap(p, t) },
        renderProvider = { p, w, t -> viewModel.renderPageBitmap(p, w, t) },
      )
      PageEditorOverlayLayer(
        pageIndex = pageIndex,
        elements = state.editorElements,
        activeTool = state.activeTool,
        activeColorArgb = state.activeColorArgb,
        strokeWidthRatio = state.strokeWidthRatio,
        selectedElementId = state.selectedElementId,
        onSelectElement = viewModel::selectElement,
        onAddElement = viewModel::addEditorElement,
        onUpdateElement = viewModel::updateEditorElement,
        onRemoveElement = viewModel::removeEditorElement,
        onRequestAddTextAt = onRequestAddTextAt,
        onRequestAddNoteAt = onRequestAddNoteAt,
        onRequestAddStampAt = onRequestAddStampAt,
        onStickyNoteClick = onStickyNoteClick,
      )
    }
  }
}

@Composable
private fun PdfPageBitmapView(
  pageIndex: Int,
  widthPx: Int,
  isThumbnail: Boolean,
  darkReadingMode: Boolean,
  readingMode: ReaderReadingMode = ReaderReadingMode.STANDARD,
  customBgArgb: Long = 0xFFFFFFFFL,
  cachedProvider: ((Int, Boolean) -> Bitmap?)? = null,
  renderProvider: suspend (Int, Int, Boolean) -> Bitmap?,
) {
  var bitmap by remember(pageIndex, isThumbnail) {
    mutableStateOf(cachedProvider?.invoke(pageIndex, isThumbnail))
  }

  LaunchedEffect(pageIndex, widthPx, isThumbnail) {
    val existing = bitmap
    if (existing != null && !existing.isRecycled && existing.width >= widthPx) {
      return@LaunchedEffect
    }
    val rendered = renderProvider(pageIndex, widthPx, isThumbnail)
    if (rendered != null && !rendered.isRecycled) {
      if (existing == null || existing.isRecycled || rendered.width >= existing.width) {
        bitmap = rendered
      }
    }
  }

  val effectiveMode = if (darkReadingMode) ReaderReadingMode.NIGHT else readingMode
  val paperFilter =
    remember(effectiveMode, customBgArgb) {
      when (effectiveMode) {
        ReaderReadingMode.STANDARD -> null
        ReaderReadingMode.NIGHT ->
          ColorFilter.colorMatrix(
            ColorMatrix(
              floatArrayOf(
                -1f, 0f, 0f, 0f, 240f,
                0f, -1f, 0f, 0f, 240f,
                0f, 0f, -1f, 0f, 240f,
                0f, 0f, 0f, 1f, 0f,
              )
            )
          )
        ReaderReadingMode.SEPIA ->
          ColorFilter.colorMatrix(
            ColorMatrix(
              floatArrayOf(
                0.96f, 0f, 0f, 0f, -6f,
                0f, 0.90f, 0f, 0f, -12f,
                0f, 0f, 0.78f, 0f, -20f,
                0f, 0f, 0f, 1f, 0f,
              )
            )
          )
        ReaderReadingMode.EYE_COMFORT ->
          ColorFilter.colorMatrix(
            ColorMatrix(
              floatArrayOf(
                0.98f, 0f, 0f, 0f, -2f,
                0f, 0.96f, 0f, 0f, -5f,
                0f, 0f, 0.87f, 0f, -14f,
                0f, 0f, 0f, 1f, 0f,
              )
            )
          )
        ReaderReadingMode.CUSTOM -> {
          val bg = Color(customBgArgb)
          if (bg.luminance() < 0.45f) {
            ColorFilter.colorMatrix(
              ColorMatrix(
                floatArrayOf(
                  -1f, 0f, 0f, 0f, bg.red * 255f + 220f,
                  0f, -1f, 0f, 0f, bg.green * 255f + 220f,
                  0f, 0f, -1f, 0f, bg.blue * 255f + 220f,
                  0f, 0f, 0f, 1f, 0f,
                )
              )
            )
          } else {
            ColorFilter.colorMatrix(
              ColorMatrix(
                floatArrayOf(
                  bg.red, 0f, 0f, 0f, 0f,
                  0f, bg.green, 0f, 0f, 0f,
                  0f, 0f, bg.blue, 0f, 0f,
                  0f, 0f, 0f, 1f, 0f,
                )
              )
            )
          }
        }
      }
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    val bmp = bitmap
    if (bmp != null && !bmp.isRecycled) {
      Image(
        bitmap = bmp.asImageBitmap(),
        contentDescription = "PDF page ${pageIndex + 1}",
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Fit,
        colorFilter = paperFilter,
      )
    } else {
      CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
    }
  }
}
