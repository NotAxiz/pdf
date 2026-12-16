package com.example.ui.screens.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DocumentRepository
import com.example.data.local.PreferencesRepository
import com.example.data.pdf.PdfConversionAndCompressionEngine
import com.example.domain.model.PdfToolId
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ScanFilterMode(val label: String) {
  ORIGINAL("Original"),
  ENHANCED("Enhanced"),
  GRAYSCALE("Grayscale"),
  BW("B&W Document"),
}

data class ScannedPageItem(
  val id: String = UUID.randomUUID().toString(),
  val sourceBitmap: Bitmap,
  val processedBitmap: Bitmap,
  val filterMode: ScanFilterMode = ScanFilterMode.ENHANCED,
  val cropLeft: Float = 0.04f,
  val cropTop: Float = 0.04f,
  val cropRight: Float = 0.96f,
  val cropBottom: Float = 0.96f,
  val ocrText: String? = null,
)

data class ScannerUiState(
  val pages: List<ScannedPageItem> = emptyList(),
  val activePageIndex: Int = 0,
  val isReviewMode: Boolean = false,
  val isBusy: Boolean = false,
  val isOcrRunning: Boolean = false,
  val flashEnabled: Boolean = false,
  val runOcrOnSave: Boolean = true,
  val statusMessage: String? = null,
)

@HiltViewModel
class ScannerViewModel @Inject constructor(
  @ApplicationContext private val context: Context,
  private val conversionEngine: PdfConversionAndCompressionEngine,
  private val documentRepository: DocumentRepository,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(ScannerUiState())
  val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

  fun toggleFlash() {
    _uiState.update { it.copy(flashEnabled = !it.flashEnabled) }
  }

  fun setReviewMode(review: Boolean) {
    _uiState.update { it.copy(isReviewMode = review) }
  }

  fun selectPage(index: Int) {
    _uiState.update {
      it.copy(activePageIndex = index.coerceIn(0, (it.pages.size - 1).coerceAtLeast(0)))
    }
  }

  fun setRunOcrOnSave(enabled: Boolean) {
    _uiState.update { it.copy(runOcrOnSave = enabled) }
  }

  fun addCapturedImage(imageProxy: ImageProxy) {
    viewModelScope.launch {
      _uiState.update { it.copy(isBusy = true) }
      val decoded =
        withContext(Dispatchers.IO) {
          runCatching {
            val buffer = imageProxy.planes[0].buffer
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)
            val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
            val rotated = rotateBitmapIfNeeded(raw, imageProxy.imageInfo.rotationDegrees)
            if (rotated !== raw) raw.recycle()
            downscaleBitmap(rotated, 1800)
          }.getOrNull()
        }
      imageProxy.close()
      if (decoded != null) {
        addBitmapPage(decoded)
      } else {
        _uiState.update { it.copy(isBusy = false, statusMessage = "Could not process captured frame.") }
      }
    }
  }

  fun addFromUri(uri: Uri) {
    viewModelScope.launch {
      _uiState.update { it.copy(isBusy = true) }
      val decoded =
        withContext(Dispatchers.IO) {
          runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 1800 || bounds.outHeight / sample > 1800) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
              BitmapFactory.decodeStream(it, null, opts)
            }
          }.getOrNull()
        }
      if (decoded != null) {
        addBitmapPage(decoded)
      } else {
        _uiState.update { it.copy(isBusy = false, statusMessage = "Failed to load selected image.") }
      }
    }
  }

  private suspend fun addBitmapPage(source: Bitmap) {
    val defaultFilter = ScanFilterMode.ENHANCED
    val processed =
      withContext(Dispatchers.Default) {
        applyCropAndFilter(source, 0.04f, 0.04f, 0.96f, 0.96f, defaultFilter)
      }
    val item =
      ScannedPageItem(
        sourceBitmap = source,
        processedBitmap = processed,
        filterMode = defaultFilter,
      )
    _uiState.update { state ->
      val updated = state.pages + item
      state.copy(
        pages = updated,
        activePageIndex = updated.lastIndex,
        isBusy = false,
        isReviewMode = true,
        statusMessage = "Page ${updated.size} captured",
      )
    }
  }

  fun applyFilterToActive(filter: ScanFilterMode) {
    val state = _uiState.value
    val idx = state.activePageIndex
    val item = state.pages.getOrNull(idx) ?: return
    viewModelScope.launch {
      val updatedBmp =
        withContext(Dispatchers.Default) {
          applyCropAndFilter(
            item.sourceBitmap,
            item.cropLeft,
            item.cropTop,
            item.cropRight,
            item.cropBottom,
            filter,
          )
        }
      _uiState.update { current ->
        val list = current.pages.toMutableList()
        if (idx in list.indices) {
          list[idx] = item.copy(processedBitmap = updatedBmp, filterMode = filter)
        }
        current.copy(pages = list)
      }
    }
  }

  fun updateCropBounds(left: Float, top: Float, right: Float, bottom: Float) {
    val state = _uiState.value
    val idx = state.activePageIndex
    val item = state.pages.getOrNull(idx) ?: return
    val l = left.coerceIn(0f, 0.45f)
    val t = top.coerceIn(0f, 0.45f)
    val r = right.coerceIn(l + 0.2f, 1f)
    val b = bottom.coerceIn(t + 0.2f, 1f)
    viewModelScope.launch {
      val updatedBmp =
        withContext(Dispatchers.Default) {
          applyCropAndFilter(item.sourceBitmap, l, t, r, b, item.filterMode)
        }
      _uiState.update { current ->
        val list = current.pages.toMutableList()
        if (idx in list.indices) {
          list[idx] =
            item.copy(
              processedBitmap = updatedBmp,
              cropLeft = l,
              cropTop = t,
              cropRight = r,
              cropBottom = b,
            )
        }
        current.copy(pages = list)
      }
    }
  }

  fun rotateActivePage90() {
    val state = _uiState.value
    val idx = state.activePageIndex
    val item = state.pages.getOrNull(idx) ?: return
    viewModelScope.launch {
      val rotatedSource = withContext(Dispatchers.Default) { rotateBitmapIfNeeded(item.sourceBitmap, 90) }
      val processed =
        withContext(Dispatchers.Default) {
          applyCropAndFilter(
            rotatedSource,
            item.cropLeft,
            item.cropTop,
            item.cropRight,
            item.cropBottom,
            item.filterMode,
          )
        }
      _uiState.update { current ->
        val list = current.pages.toMutableList()
        if (idx in list.indices) {
          list[idx] = item.copy(sourceBitmap = rotatedSource, processedBitmap = processed)
        }
        current.copy(pages = list)
      }
    }
  }

  fun deleteActivePage() {
    _uiState.update { current ->
      if (current.pages.isEmpty()) return@update current
      val idx = current.activePageIndex.coerceIn(current.pages.indices)
      val remaining = current.pages.toMutableList().apply { removeAt(idx) }
      current.copy(
        pages = remaining,
        activePageIndex = (idx - 1).coerceAtLeast(0),
        isReviewMode = remaining.isNotEmpty(),
      )
    }
  }

  fun moveActivePage(delta: Int) {
    _uiState.update { current ->
      val idx = current.activePageIndex
      val target = idx + delta
      if (idx !in current.pages.indices || target !in current.pages.indices) return@update current
      val list = current.pages.toMutableList()
      val moved = list.removeAt(idx)
      list.add(target, moved)
      current.copy(pages = list, activePageIndex = target)
    }
  }

  fun runOcrPreviewOnActive() {
    val state = _uiState.value
    val idx = state.activePageIndex
    val item = state.pages.getOrNull(idx) ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isOcrRunning = true) }
      val text = conversionEngine.ocrBitmap(item.processedBitmap)
      _uiState.update { current ->
        val list = current.pages.toMutableList()
        if (idx in list.indices) {
          list[idx] = list[idx].copy(ocrText = text.ifBlank { "No recognizable text found on this scan." })
        }
        current.copy(pages = list, isOcrRunning = false)
      }
    }
  }

  fun saveScanAsPdf(outputTitle: String, onSaved: (Long) -> Unit) {
    val pages = _uiState.value.pages
    if (pages.isEmpty()) return
    viewModelScope.launch {
      _uiState.update { it.copy(isBusy = true) }
      val prefs = preferencesRepository.preferences.first()
      val title = outputTitle.ifBlank { "${prefs.fileNamePrefix}Scan_${System.currentTimeMillis() % 10000}" }
      val result =
        conversionEngine.createSearchablePdfFromBitmaps(
          bitmaps = pages.map { it.processedBitmap },
          outputTitle = title,
          runOcr = _uiState.value.runOcrOnSave,
          folderName = "Scans",
        )
      result
        .onSuccess { doc ->
          documentRepository.recordToolUse(PdfToolId.SCAN_CAMERA)
          _uiState.update {
            it.copy(isBusy = false, statusMessage = "Saved ${doc.title}.pdf (${doc.pageCount}p)")
          }
          onSaved(doc.id)
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(isBusy = false, statusMessage = err.localizedMessage ?: "Failed to save scan.")
          }
        }
    }
  }

  fun clearMessage() {
    _uiState.update { it.copy(statusMessage = null) }
  }

  private fun rotateBitmapIfNeeded(bmp: Bitmap, degrees: Int): Bitmap {
    if (degrees % 360 == 0) return bmp
    val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
    return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
  }

  private fun downscaleBitmap(bmp: Bitmap, maxDim: Int): Bitmap {
    if (bmp.width <= maxDim && bmp.height <= maxDim) return bmp
    val scale = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height)
    val out =
      Bitmap.createScaledBitmap(
        bmp,
        (bmp.width * scale).toInt().coerceAtLeast(1),
        (bmp.height * scale).toInt().coerceAtLeast(1),
        true,
      )
    if (out !== bmp) bmp.recycle()
    return out
  }

  private fun applyCropAndFilter(
    source: Bitmap,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    filter: ScanFilterMode,
  ): Bitmap {
    val x = (left * source.width).toInt().coerceIn(0, source.width - 2)
    val y = (top * source.height).toInt().coerceIn(0, source.height - 2)
    val w = ((right - left) * source.width).toInt().coerceIn(2, source.width - x)
    val h = ((bottom - top) * source.height).toInt().coerceIn(2, source.height - y)
    val cropped = Bitmap.createBitmap(source, x, y, w, h)
    if (filter == ScanFilterMode.ORIGINAL) return cropped

    val out = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val matrix =
      when (filter) {
        ScanFilterMode.ORIGINAL -> ColorMatrix()
        ScanFilterMode.ENHANCED ->
          ColorMatrix(
            floatArrayOf(
              1.22f, 0f, 0f, 0f, -18f,
              0f, 1.22f, 0f, 0f, -18f,
              0f, 0f, 1.22f, 0f, -18f,
              0f, 0f, 0f, 1f, 0f,
            )
          )
        ScanFilterMode.GRAYSCALE -> ColorMatrix().apply { setSaturation(0f) }
        ScanFilterMode.BW -> {
          val gray = ColorMatrix().apply { setSaturation(0f) }
          val contrast =
            ColorMatrix(
              floatArrayOf(
                2.1f, 0f, 0f, 0f, -135f,
                0f, 2.1f, 0f, 0f, -135f,
                0f, 0f, 2.1f, 0f, -135f,
                0f, 0f, 0f, 1f, 0f,
              )
            )
          gray.postConcat(contrast)
          gray
        }
      }
    paint.colorFilter = ColorMatrixColorFilter(matrix)
    canvas.drawBitmap(cropped, 0f, 0f, paint)
    cropped.recycle()
    return out
  }
}
