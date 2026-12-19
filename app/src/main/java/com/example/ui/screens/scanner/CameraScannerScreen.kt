package com.example.ui.screens.scanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScannerScreen(
  onBack: () -> Unit,
  onOpenDocument: (Long) -> Unit,
  viewModel: ScannerViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasCameraPermission = granted
    }
  val galleryLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) viewModel.addFromUri(uri)
    }

  var showSaveDialog by remember { mutableStateOf(false) }
  var showCropSheet by remember { mutableStateOf(false) }
  var showOcrSheet by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  LaunchedEffect(state.statusMessage) {
    state.statusMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessage()
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = {
          Text(
            if (state.isReviewMode && state.pages.isNotEmpty())
              "Review Scan (${state.activePageIndex + 1}/${state.pages.size})"
            else "Document Scanner"
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        colors =
          if (!state.isReviewMode) {
            TopAppBarDefaults.topAppBarColors(
              containerColor = Color.Black.copy(alpha = 0.72f),
              titleContentColor = Color.White,
              navigationIconContentColor = Color.White,
              actionIconContentColor = Color.White,
            )
          } else TopAppBarDefaults.topAppBarColors(),
        actions = {
          if (!state.isReviewMode) {
            IconButton(onClick = viewModel::toggleFlash) {
              Icon(
                imageVector = if (state.flashEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                contentDescription = if (state.flashEnabled) "Flash on" else "Flash off",
              )
            }
          } else if (state.pages.isNotEmpty()) {
            IconButton(onClick = { viewModel.setReviewMode(false) }) {
              Icon(Icons.Rounded.AddAPhoto, contentDescription = "Capture another page")
            }
            Button(
              onClick = { showSaveDialog = true },
              modifier = Modifier.padding(end = 8.dp).testTag("scanner_save_pdf"),
              enabled = !state.isBusy,
            ) {
              Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Save PDF")
            }
          }
        },
      )
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      if (!state.isReviewMode || state.pages.isEmpty()) {
        if (hasCameraPermission) {
          CameraCapturePane(
            flashEnabled = state.flashEnabled,
            capturedCount = state.pages.size,
            isBusy = state.isBusy,
            onCapture = viewModel::addCapturedImage,
            onPickGallery = {
              galleryLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            onOpenReview = { viewModel.setReviewMode(true) },
          )
        } else {
          PermissionDeniedScannerState(
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = {
              context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                  data = Uri.fromParts("package", context.packageName, null)
                }
              )
            },
            onPickGallery = {
              galleryLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
          )
        }
      } else {
        ScanReviewPane(
          state = state,
          onSelectPage = viewModel::selectPage,
          onFilterSelect = viewModel::applyFilterToActive,
          onRotate = viewModel::rotateActivePage90,
          onOpenCrop = { showCropSheet = true },
          onDelete = viewModel::deleteActivePage,
          onMoveLeft = { viewModel.moveActivePage(-1) },
          onMoveRight = { viewModel.moveActivePage(1) },
          onRunOcr = {
            viewModel.runOcrPreviewOnActive()
            showOcrSheet = true
          },
        )
      }

      if (state.isBusy) {
        Surface(
          modifier = Modifier.align(Alignment.Center),
          shape = MaterialTheme.shapes.large,
          tonalElevation = 8.dp,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
            Text("Processing scan...")
          }
        }
      }
    }
  }

  val activePage = state.pages.getOrNull(state.activePageIndex)
  if (showCropSheet && activePage != null) {
    var left by remember(activePage.id) { mutableFloatStateOf(activePage.cropLeft) }
    var top by remember(activePage.id) { mutableFloatStateOf(activePage.cropTop) }
    var right by remember(activePage.id) { mutableFloatStateOf(activePage.cropRight) }
    var bottom by remember(activePage.id) { mutableFloatStateOf(activePage.cropBottom) }

    ModalBottomSheet(onDismissRequest = { showCropSheet = false }) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Adjust Scan Crop Bounds", style = MaterialTheme.typography.titleMedium)
        Text("Left margin: ${(left * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(value = left, onValueChange = { left = it.coerceAtMost(right - 0.25f) }, valueRange = 0f..0.45f)
        Text("Top margin: ${(top * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(value = top, onValueChange = { top = it.coerceAtMost(bottom - 0.25f) }, valueRange = 0f..0.45f)
        Text("Right edge: ${(right * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(value = right, onValueChange = { right = it.coerceAtLeast(left + 0.25f) }, valueRange = 0.55f..1f)
        Text("Bottom edge: ${(bottom * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        Slider(value = bottom, onValueChange = { bottom = it.coerceAtLeast(top + 0.25f) }, valueRange = 0.55f..1f)

        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = { showCropSheet = false }) { Text("Cancel") }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              viewModel.updateCropBounds(left, top, right, bottom)
              showCropSheet = false
            }
          ) {
            Text("Apply Crop")
          }
        }
      }
    }
  }

  if (showOcrSheet && activePage != null) {
    ModalBottomSheet(onDismissRequest = { showOcrSheet = false }) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("ML Kit OCR Text Preview", style = MaterialTheme.typography.titleMedium)
        if (state.isOcrRunning) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Text("Recognizing text on scan...", style = MaterialTheme.typography.bodyMedium)
          }
        } else {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = activePage.ocrText ?: "Tap Run OCR to extract text.",
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.padding(14.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (showSaveDialog) {
    var title by remember { mutableStateOf("Scan_${System.currentTimeMillis() % 10000}") }
    AlertDialog(
      onDismissRequest = { showSaveDialog = false },
      title = { Text("Save Scanned PDF") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Document title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Embed searchable OCR layer", style = MaterialTheme.typography.titleSmall)
              Text(
                "Allows searching and selecting scanned text",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = state.runOcrOnSave,
              onCheckedChange = viewModel::setRunOcrOnSave,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showSaveDialog = false
            viewModel.saveScanAsPdf(title) { docId -> onOpenDocument(docId) }
          }
        ) {
          Text("Save & Open")
        }
      },
      dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun CameraCapturePane(
  flashEnabled: Boolean,
  capturedCount: Int,
  isBusy: Boolean,
  onCapture: (ImageProxy) -> Unit,
  onPickGallery: () -> Unit,
  onOpenReview: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

  val imageCapture = remember {
    ImageCapture.Builder()
      .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
      .build()
  }

  LaunchedEffect(flashEnabled) {
    imageCapture.flashMode =
      if (flashEnabled) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_AUTO
  }

  Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
    AndroidView(
      factory = { ctx ->
        PreviewView(ctx).apply {
          layoutParams =
            ViewGroup.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            )
          scaleType = PreviewView.ScaleType.FILL_CENTER
        }
      },
      modifier = Modifier.fillMaxSize(),
      update = { previewView ->
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener(
          {
            runCatching {
              val cameraProvider = cameraProviderFuture.get()
              val preview =
                Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
              cameraProvider.unbindAll()
              cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageCapture,
              )
            }
          },
          mainExecutor,
        )
      },
    )

    DisposableEffect(Unit) {
      onDispose {
        runCatching {
          ProcessCameraProvider.getInstance(context).get().unbindAll()
        }
      }
    }

    // Document alignment guide overlay
    Canvas(modifier = Modifier.fillMaxSize()) {
      val padX = size.width * 0.1f
      val padY = size.height * 0.14f
      val rectW = size.width - padX * 2
      val rectH = size.height - padY * 2.2f
      drawRect(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset(padX, padY),
        size = Size(rectW, rectH),
        style = Stroke(width = 3f),
      )
    }

    Surface(
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp),
      shape = CircleShape,
      color = Color.Black.copy(alpha = 0.62f),
    ) {
      Text(
        text = "Align document inside frame",
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
      )
    }

    // Bottom camera control bar
    Surface(
      modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
      color = Color.Black.copy(alpha = 0.72f),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onPickGallery, enabled = !isBusy) {
          Icon(
            imageVector = Icons.Rounded.PhotoLibrary,
            contentDescription = "Import image from gallery",
            tint = Color.White,
            modifier = Modifier.size(28.dp),
          )
        }

        FloatingActionButton(
          onClick = {
            if (!isBusy) {
              imageCapture.takePicture(
                mainExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                  override fun onCaptureSuccess(image: ImageProxy) {
                    onCapture(image)
                  }

                  override fun onError(exception: ImageCaptureException) {
                    // Handled gracefully if camera unavailable on headless device
                  }
                },
              )
            }
          },
          shape = CircleShape,
          containerColor = Color.White,
          contentColor = Color.Black,
          modifier = Modifier.size(68.dp).testTag("scanner_shutter_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CameraAlt,
            contentDescription = "Capture document page",
            modifier = Modifier.size(30.dp),
          )
        }

        if (capturedCount > 0) {
          Surface(
            modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenReview),
            color = MaterialTheme.colorScheme.primary,
          ) {
            Text(
              text = "Review ($capturedCount)",
              color = MaterialTheme.colorScheme.onPrimary,
              style = MaterialTheme.typography.labelLarge,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
          }
        } else {
          Spacer(modifier = Modifier.width(48.dp))
        }
      }
    }
  }
}

@Composable
private fun ScanReviewPane(
  state: ScannerUiState,
  onSelectPage: (Int) -> Unit,
  onFilterSelect: (ScanFilterMode) -> Unit,
  onRotate: () -> Unit,
  onOpenCrop: () -> Unit,
  onDelete: () -> Unit,
  onMoveLeft: () -> Unit,
  onMoveRight: () -> Unit,
  onRunOcr: () -> Unit,
) {
  val active = state.pages.getOrNull(state.activePageIndex) ?: return

  Column(modifier = Modifier.fillMaxSize()) {
    Box(
      modifier =
        Modifier.weight(1f)
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surfaceContainerLow)
          .padding(16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        bitmap = active.processedBitmap.asImageBitmap(),
        contentDescription = "Scanned page ${state.activePageIndex + 1}",
        modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.medium),
        contentScale = ContentScale.Fit,
      )
    }

    // Page strip if multiple pages
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      itemsIndexed(state.pages, key = { _, item -> item.id }) { idx, item ->
        val selected = idx == state.activePageIndex
        Surface(
          modifier =
            Modifier.size(width = 56.dp, height = 74.dp)
              .clip(RoundedCornerShape(8.dp))
              .clickable { onSelectPage(idx) },
          border =
            BorderStroke(
              width = if (selected) 2.dp else 1.dp,
              color =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            ),
        ) {
          Box {
            Image(
              bitmap = item.processedBitmap.asImageBitmap(),
              contentDescription = "Page ${idx + 1}",
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop,
            )
            Surface(
              modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
              shape = RoundedCornerShape(4.dp),
            ) {
              Text(
                text = "${idx + 1}",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 4.dp),
              )
            }
          }
        }
      }
    }

    // Filters
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      itemsIndexed(ScanFilterMode.entries) { _, mode ->
        FilterChip(
          selected = active.filterMode == mode,
          onClick = { onFilterSelect(mode) },
          label = { Text(mode.label) },
        )
      }
    }

    // Action Bar
    Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onOpenCrop) {
          Icon(Icons.Rounded.Crop, contentDescription = "Crop scan")
        }
        IconButton(onClick = onRotate) {
          Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate 90 degrees")
        }
        IconButton(onClick = onRunOcr) {
          Icon(Icons.Rounded.TextFields, contentDescription = "Preview OCR text")
        }
        IconButton(onClick = onMoveLeft, enabled = state.activePageIndex > 0) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move page left")
        }
        IconButton(onClick = onMoveRight, enabled = state.activePageIndex < state.pages.lastIndex) {
          Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move page right")
        }
        IconButton(onClick = onDelete) {
          Icon(
            Icons.Rounded.DeleteOutline,
            contentDescription = "Delete page",
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }
    }
  }
}

@Composable
private fun PermissionDeniedScannerState(
  onRequestPermission: () -> Unit,
  onOpenSettings: () -> Unit,
  onPickGallery: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxSize().padding(28.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = Icons.Rounded.DocumentScanner,
      contentDescription = null,
      modifier = Modifier.size(64.dp),
      tint = MaterialTheme.colorScheme.primary,
    )
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = "Camera Access Needed",
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.SemiBold,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text =
        "Allow camera permission to scan paper documents directly into PDFs, or import existing photos from your gallery.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(20.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Button(onClick = onRequestPermission) { Text("Grant Camera") }
      OutlinedButton(onClick = onOpenSettings) { Text("App Settings") }
    }
    Spacer(modifier = Modifier.height(12.dp))
    TextButton(onClick = onPickGallery) {
      Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text("Import Scan Photo Instead")
    }
  }
}
