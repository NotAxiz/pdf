package com.example.ui.screens.create

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.domain.model.PageOrientation
import com.example.domain.model.PdfPageSize
import kotlin.math.ceil
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePdfGalleryScreen(
  onBack: () -> Unit,
  onOpenDocument: (Long) -> Unit,
  onOpenBlankPdf: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: CreatePdfGalleryViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  var requestedOnce by remember { mutableStateOf(false) }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
      viewModel.refreshPermissionAndLoad()
    }

  val systemPickerLauncher =
    rememberLauncherForActivityResult(
      ActivityResultContracts.PickMultipleVisualMedia(maxItems = 100)
    ) { uris ->
      if (uris.isNotEmpty()) {
        viewModel.addPickedUris(uris)
      }
    }

  // Ask for all media access right when entering the Create PDF screen
  LaunchedEffect(state.accessState) {
    if (!requestedOnce && state.accessState == MediaAccessState.DENIED) {
      requestedOnce = true
      permissionLauncher.launch(viewModel.requiredPermissions())
    }
  }

  LaunchedEffect(state.errorMessage) {
    state.errorMessage?.let {
      snackbarHostState.showSnackbar(it)
      viewModel.clearError()
    }
  }

  BackHandler(enabled = state.isReorderStep) {
    viewModel.setReorderStep(false)
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = {
          Text(
            text = if (state.isReorderStep) "Arrange pages" else "Select images",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = {
              if (state.isReorderStep) viewModel.setReorderStep(false) else onBack()
            },
            modifier = Modifier.testTag("gallery_back_btn"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back",
            )
          }
        },
        actions = {
          if (!state.isReorderStep) {
            TextButton(
              onClick = onOpenBlankPdf,
              modifier = Modifier.testTag("gallery_blank_pdf_btn"),
            ) {
              Icon(
                imageVector = Icons.Rounded.NoteAdd,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text("Blank")
            }
          } else {
            TextButton(
              onClick = {
                systemPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
            ) {
              Text("Add more")
            }
          }
        },
      )
    },
    bottomBar = {
      if (!state.isReorderStep && state.selectedUris.isNotEmpty()) {
        SelectedStripBottomBar(
          selectedUris = state.selectedUris,
          onRemove = viewModel::removeSelectedUri,
          onClear = viewModel::clearSelection,
          onNext = { viewModel.setReorderStep(true) },
        )
      } else if (state.isReorderStep) {
        Surface(
          tonalElevation = 3.dp,
          shadowElevation = 6.dp,
          color = MaterialTheme.colorScheme.surface,
        ) {
          Button(
            onClick = { viewModel.createPdf(onOpenDocument) },
            enabled = state.selectedUris.isNotEmpty() && !state.isCreating,
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .height(52.dp)
                .testTag("gallery_create_pdf_btn"),
          ) {
            if (state.isCreating) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text("Creating PDF...")
            } else {
              Text("Create PDF (${state.selectedUris.size} ${if (state.selectedUris.size == 1) "page" else "pages"})")
            }
          }
        }
      }
    },
  ) { innerPadding ->
    if (state.isReorderStep) {
      ArrangeAndExportContent(
        state = state,
        onMove = viewModel::moveSelected,
        onRemove = viewModel::removeSelectedUri,
        onTitleChange = viewModel::setOutputTitle,
        onPageSizeChange = viewModel::setPageSize,
        onOrientationChange = viewModel::setOrientation,
        onMarginChange = viewModel::setMarginPt,
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      )
    } else {
      GallerySelectionContent(
        state = state,
        onRequestPermission = { permissionLauncher.launch(viewModel.requiredPermissions()) },
        onLaunchSystemPicker = {
          systemPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
          )
        },
        onSelectAlbum = viewModel::selectAlbum,
        onToggleImage = viewModel::toggleImageSelection,
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      )
    }
  }
}

@Composable
private fun GallerySelectionContent(
  state: CreatePdfGalleryUiState,
  onRequestPermission: () -> Unit,
  onLaunchSystemPicker: () -> Unit,
  onSelectAlbum: (String) -> Unit,
  onToggleImage: (Uri) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    if (state.accessState == MediaAccessState.DENIED) {
      Box(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.PhotoLibrary,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp),
          )
          Text(
            text = "Allow access to photos",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
          )
          Text(
            text = "Let FolioPDF browse your gallery so you can pick images in the exact order you want.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Button(
            onClick = onRequestPermission,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gallery_allow_btn"),
          ) {
            Text("Allow all photos")
          }
          OutlinedButton(
            onClick = onLaunchSystemPicker,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gallery_system_picker_btn"),
          ) {
            Text("Choose photos instead")
          }
        }
      }
      return
    }

    if (state.accessState == MediaAccessState.PARTIAL) {
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Showing selected photos only",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.weight(1f),
          )
          TextButton(onClick = onRequestPermission) {
            Text("Allow more")
          }
        }
      }
    }

    if (state.albums.size > 1) {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(state.albums, key = { it }) { album ->
          FilterChip(
            selected = state.selectedAlbum == album,
            onClick = { onSelectAlbum(album) },
            label = { Text(album, maxLines = 1) },
          )
        }
      }
    }

    when {
      state.isLoadingGallery -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      state.visibleImages.isEmpty() -> {
        Box(
          modifier = Modifier.fillMaxSize().padding(28.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "No images found",
              style = MaterialTheme.typography.titleMedium,
            )
            OutlinedButton(onClick = onLaunchSystemPicker) {
              Text("Pick images")
            }
          }
        }
      }
      else -> {
        val selectionMap =
          remember(state.selectedUris) {
            state.selectedUris.withIndex().associate { (index, uri) -> uri to (index + 1) }
          }
        LazyVerticalGrid(
          columns = GridCells.Fixed(3),
          contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(3.dp),
          verticalArrangement = Arrangement.spacedBy(3.dp),
          modifier = Modifier.fillMaxSize().testTag("gallery_image_grid"),
        ) {
          items(state.visibleImages, key = { it.id }) { item ->
            val orderNum = selectionMap[item.uri]
            val isSelected = orderNum != null
            val scale by animateFloatAsState(
              targetValue = if (isSelected) 0.91f else 1f,
              animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
              label = "tileScale",
            )
            val borderColor by animateColorAsState(
              targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
              label = "tileBorder",
            )

            Box(
              modifier =
                Modifier.aspectRatio(1f)
                  .clip(RoundedCornerShape(6.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                  .clickable { onToggleImage(item.uri) }
                  .testTag("gallery_tile_${item.id}"),
            ) {
              AsyncImage(
                model = item.uri,
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier.fillMaxSize()
                    .graphicsLayer {
                      scaleX = scale
                      scaleY = scale
                    }
                    .clip(RoundedCornerShape(6.dp))
                    .border(
                      width = if (isSelected) 2.5.dp else 0.dp,
                      color = borderColor,
                      shape = RoundedCornerShape(6.dp),
                    ),
              )

              if (isSelected) {
                Box(
                  modifier =
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                )
              }

              // Order badge
              Box(
                modifier =
                  Modifier.align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                      if (isSelected) MaterialTheme.colorScheme.primary
                      else Color.Black.copy(alpha = 0.35f)
                    )
                    .border(
                      width = 1.5.dp,
                      color = Color.White,
                      shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
              ) {
                if (orderNum != null) {
                  Text(
                    text = orderNum.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SelectedStripBottomBar(
  selectedUris: List<Uri>,
  onRemove: (Uri) -> Unit,
  onClear: () -> Unit,
  onNext: () -> Unit,
) {
  Surface(
    tonalElevation = 4.dp,
    shadowElevation = 8.dp,
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        itemsIndexed(selectedUris, key = { _, uri -> uri.toString() }) { index, uri ->
          Box(modifier = Modifier.size(52.dp)) {
            AsyncImage(
              model = uri,
              contentDescription = "Selected page ${index + 1}",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
            )
            Box(
              modifier =
                Modifier.align(Alignment.BottomStart)
                  .padding(2.dp)
                  .size(18.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            }
            Box(
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .size(20.dp)
                  .clip(CircleShape)
                  .background(Color.Black.copy(alpha = 0.65f))
                  .clickable { onRemove(uri) },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove page ${index + 1}",
                tint = Color.White,
                modifier = Modifier.size(12.dp),
              )
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        TextButton(onClick = onClear) {
          Text("Clear")
        }
        Button(
          onClick = onNext,
          modifier = Modifier.height(48.dp).testTag("gallery_next_btn"),
        ) {
          Text("Next (${selectedUris.size})")
          Spacer(modifier = Modifier.width(6.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ArrangeAndExportContent(
  state: CreatePdfGalleryUiState,
  onMove: (Int, Int) -> Unit,
  onRemove: (Uri) -> Unit,
  onTitleChange: (String) -> Unit,
  onPageSizeChange: (PdfPageSize) -> Unit,
  onOrientationChange: (PageOrientation) -> Unit,
  onMarginChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.DragIndicator,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = "Long-press and drag any page to reorder",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    SmoothDragReorderGrid(
      items = state.selectedUris,
      columns = 2,
      onMove = onMove,
      onRemove = onRemove,
    )

    OutlinedTextField(
      value = state.outputTitle,
      onValueChange = onTitleChange,
      label = { Text("PDF file name") },
      singleLine = true,
      shape = MaterialTheme.shapes.medium,
      modifier = Modifier.fillMaxWidth().testTag("gallery_pdf_name_input"),
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = "Page size",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(PdfPageSize.entries) { size ->
          FilterChip(
            selected = state.pageSize == size,
            onClick = { onPageSizeChange(size) },
            label = { Text(size.label.substringBefore(" (")) },
          )
        }
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = "Orientation",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PageOrientation.entries.forEach { orient ->
          FilterChip(
            selected = state.orientation == orient,
            onClick = { onOrientationChange(orient) },
            label = { Text(orient.label) },
          )
        }
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = "Margins",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      val marginOptions = listOf(0f to "None", 12f to "Small", 24f to "Normal")
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        marginOptions.forEach { (pt, label) ->
          FilterChip(
            selected = kotlin.math.abs(state.marginPt - pt) < 2f,
            onClick = { onMarginChange(pt) },
            label = { Text(label) },
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
  }
}

@Composable
private fun SmoothDragReorderGrid(
  items: List<Uri>,
  columns: Int,
  onMove: (Int, Int) -> Unit,
  onRemove: (Uri) -> Unit,
) {
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val latestItems by rememberUpdatedState(items)
  val latestOnMove by rememberUpdatedState(onMove)

  var draggingUri by remember { mutableStateOf<Uri?>(null) }
  var dragOffsetX by remember { mutableFloatStateOf(0f) }
  var dragOffsetY by remember { mutableFloatStateOf(0f) }
  var startCenterX by remember { mutableFloatStateOf(0f) }
  var startCenterY by remember { mutableFloatStateOf(0f) }

  BoxWithConstraints(modifier = Modifier.fillMaxWidth().testTag("gallery_reorder_grid")) {
    val gapPx = with(density) { 12.dp.toPx() }
    val totalWidthPx = with(density) { maxWidth.toPx() }
    val cellWidthPx = (totalWidthPx - gapPx * (columns - 1)) / columns
    val cellHeightPx = cellWidthPx * 1.24f
    val rows = ceil(items.size / columns.toFloat()).toInt().coerceAtLeast(1)
    val totalHeightDp =
      with(density) { (rows * cellHeightPx + (rows - 1).coerceAtLeast(0) * gapPx).toDp() }
    val cellWidthDp = with(density) { cellWidthPx.toDp() }
    val cellHeightDp = with(density) { cellHeightPx.toDp() }

    Box(modifier = Modifier.fillMaxWidth().height(totalHeightDp)) {
      items.forEachIndexed { index, uri ->
        key(uri.toString()) {
          val isDragging = draggingUri == uri
          val col = index % columns
          val row = index / columns
          val targetX = (col * (cellWidthPx + gapPx)).roundToInt()
          val targetY = (row * (cellHeightPx + gapPx)).roundToInt()

          val animatedOffset by
            animateIntOffsetAsState(
              targetValue = IntOffset(targetX, targetY),
              animationSpec =
                spring(
                  dampingRatio = Spring.DampingRatioNoBouncy,
                  stiffness = Spring.StiffnessMedium,
                ),
              label = "cardPos",
            )
          val dragScale by
            animateFloatAsState(
              targetValue = if (isDragging) 1.05f else 1f,
              animationSpec = spring(stiffness = Spring.StiffnessMedium),
              label = "cardScale",
            )

          val finalX = if (isDragging) (startCenterX - cellWidthPx / 2f + dragOffsetX).roundToInt() else animatedOffset.x
          val finalY = if (isDragging) (startCenterY - cellHeightPx / 2f + dragOffsetY).roundToInt() else animatedOffset.y

          Surface(
            modifier =
              Modifier.offset { IntOffset(finalX, finalY) }
                .size(width = cellWidthDp, height = cellHeightDp)
                .zIndex(if (isDragging) 10f else 0f)
                .graphicsLayer {
                  scaleX = dragScale
                  scaleY = dragScale
                  shadowElevation = if (isDragging) 18f else 2f
                }
                .pointerInput(uri) {
                  detectDragGesturesAfterLongPress(
                    onDragStart = {
                      val currentIdx = latestItems.indexOf(uri)
                      if (currentIdx >= 0) {
                        val c = currentIdx % columns
                        val r = currentIdx / columns
                        startCenterX = c * (cellWidthPx + gapPx) + cellWidthPx / 2f
                        startCenterY = r * (cellHeightPx + gapPx) + cellHeightPx / 2f
                        dragOffsetX = 0f
                        dragOffsetY = 0f
                        draggingUri = uri
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                      }
                    },
                    onDrag = { change, dragAmount ->
                      change.consume()
                      dragOffsetX += dragAmount.x
                      dragOffsetY += dragAmount.y

                      val curIdx = latestItems.indexOf(uri)
                      if (curIdx >= 0) {
                        val centerX = startCenterX + dragOffsetX
                        val centerY = startCenterY + dragOffsetY
                        val targetCol =
                          ((centerX) / (cellWidthPx + gapPx)).toInt().coerceIn(0, columns - 1)
                        val targetRow =
                          ((centerY) / (cellHeightPx + gapPx)).toInt().coerceAtLeast(0)
                        val targetIdx =
                          (targetRow * columns + targetCol).coerceIn(0, latestItems.lastIndex)
                        if (targetIdx != curIdx) {
                          latestOnMove(curIdx, targetIdx)
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                      }
                    },
                    onDragEnd = {
                      draggingUri = null
                      dragOffsetX = 0f
                      dragOffsetY = 0f
                    },
                    onDragCancel = {
                      draggingUri = null
                      dragOffsetX = 0f
                      dragOffsetY = 0f
                    },
                  )
                },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border =
              BorderStroke(
                width = if (isDragging) 2.dp else 1.dp,
                color =
                  if (isDragging) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
              ),
          ) {
            Box(modifier = Modifier.fillMaxSize()) {
              AsyncImage(
                model = uri,
                contentDescription = "Page ${index + 1}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().padding(6.dp).clip(RoundedCornerShape(8.dp)),
              )

              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp).size(26.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                }
              }

              Box(
                modifier =
                  Modifier.align(Alignment.TopEnd)
                    .size(48.dp)
                    .clickable { onRemove(uri) },
                contentAlignment = Alignment.TopEnd,
              ) {
                Surface(
                  shape = CircleShape,
                  color = Color.Black.copy(alpha = 0.62f),
                  modifier = Modifier.padding(10.dp).size(26.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = "Remove page ${index + 1}",
                      tint = Color.White,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
