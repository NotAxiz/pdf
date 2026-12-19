package com.example.ui.screens.create

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesRepository
import com.example.data.pdf.PdfConversionAndCompressionEngine
import com.example.domain.model.ImageScaleMode
import com.example.domain.model.PageOrientation
import com.example.domain.model.PdfPageSize
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MediaAccessState {
  UNKNOWN,
  FULL,
  PARTIAL,
  DENIED,
}

data class GalleryImageItem(
  val id: Long,
  val uri: Uri,
  val displayName: String,
  val album: String,
  val dateModifiedSec: Long,
)

data class CreatePdfGalleryUiState(
  val accessState: MediaAccessState = MediaAccessState.UNKNOWN,
  val isLoadingGallery: Boolean = false,
  val allImages: List<GalleryImageItem> = emptyList(),
  val albums: List<String> = listOf("All"),
  val selectedAlbum: String = "All",
  // Ordered list of selected image URIs (selection order == PDF page order)
  val selectedUris: List<Uri> = emptyList(),
  val isReorderStep: Boolean = false,
  val outputTitle: String = "",
  val pageSize: PdfPageSize = PdfPageSize.A4,
  val orientation: PageOrientation = PageOrientation.AUTO,
  val marginPt: Float = 16f,
  val isCreating: Boolean = false,
  val errorMessage: String? = null,
) {
  val visibleImages: List<GalleryImageItem>
    get() =
      if (selectedAlbum == "All") allImages
      else allImages.filter { it.album.equals(selectedAlbum, ignoreCase = true) }
}

@HiltViewModel
class CreatePdfGalleryViewModel @Inject constructor(
  @ApplicationContext private val context: Context,
  private val engine: PdfConversionAndCompressionEngine,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(CreatePdfGalleryUiState(outputTitle = defaultFileName()))
  val uiState: StateFlow<CreatePdfGalleryUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      val prefs = preferencesRepository.preferences.first()
      _uiState.update {
        it.copy(
          pageSize = prefs.defaultPageSize,
          orientation = prefs.defaultOrientation,
          marginPt = prefs.defaultMarginPt,
        )
      }
      refreshPermissionAndLoad()
    }
  }

  fun requiredPermissions(): Array<String> {
    return when {
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
        arrayOf(
          Manifest.permission.READ_MEDIA_IMAGES,
          Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
      else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
  }

  fun computeAccessState(): MediaAccessState {
    return when {
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
        val full =
          ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
            PackageManager.PERMISSION_GRANTED
        val partial =
          ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
          ) == PackageManager.PERMISSION_GRANTED
        when {
          full -> MediaAccessState.FULL
          partial -> MediaAccessState.PARTIAL
          else -> MediaAccessState.DENIED
        }
      }
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
        val granted =
          ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) MediaAccessState.FULL else MediaAccessState.DENIED
      }
      else -> {
        val granted =
          ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) MediaAccessState.FULL else MediaAccessState.DENIED
      }
    }
  }

  fun refreshPermissionAndLoad() {
    val access = computeAccessState()
    _uiState.update { it.copy(accessState = access) }
    if (access == MediaAccessState.FULL || access == MediaAccessState.PARTIAL) {
      loadGalleryImages()
    }
  }

  private fun loadGalleryImages() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingGallery = true, errorMessage = null) }
      val images = queryDeviceImages()
      val albumCounts = images.groupingBy { it.album }.eachCount()
      val sortedAlbums =
        listOf("All") +
          albumCounts.entries
            .sortedByDescending { it.value }
            .map { it.key }
      _uiState.update { state ->
        state.copy(
          isLoadingGallery = false,
          allImages = images,
          albums = sortedAlbums,
          selectedAlbum = if (state.selectedAlbum in sortedAlbums) state.selectedAlbum else "All",
        )
      }
    }
  }

  private suspend fun queryDeviceImages(): List<GalleryImageItem> =
    withContext(Dispatchers.IO) {
      val result = mutableListOf<GalleryImageItem>()
      val projection =
        arrayOf(
          MediaStore.Images.Media._ID,
          MediaStore.Images.Media.DISPLAY_NAME,
          MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
          MediaStore.Images.Media.DATE_MODIFIED,
        )
      val sortOrder = "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
      runCatching {
        context.contentResolver
          .query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder,
          )
          ?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
            while (cursor.moveToNext()) {
              val id = cursor.getLong(idCol)
              val uri =
                ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
              val name = cursor.getString(nameCol) ?: "Image"
              val album = cursor.getString(albumCol)?.takeIf { it.isNotBlank() } ?: "Other"
              val modified = cursor.getLong(dateCol)
              result.add(
                GalleryImageItem(
                  id = id,
                  uri = uri,
                  displayName = name,
                  album = album,
                  dateModifiedSec = modified,
                )
              )
            }
          }
      }
      result
    }

  fun selectAlbum(album: String) {
    _uiState.update { it.copy(selectedAlbum = album) }
  }

  fun toggleImageSelection(uri: Uri) {
    _uiState.update { state ->
      val current = state.selectedUris
      val next =
        if (uri in current) current - uri
        else current + uri
      state.copy(selectedUris = next)
    }
  }

  fun addPickedUris(uris: List<Uri>) {
    if (uris.isEmpty()) return
    _uiState.update { state ->
      val existing = state.selectedUris.toMutableList()
      uris.forEach { uri ->
        if (uri !in existing) existing.add(uri)
      }
      state.copy(selectedUris = existing)
    }
  }

  fun removeSelectedUri(uri: Uri) {
    _uiState.update { state ->
      val next = state.selectedUris - uri
      state.copy(
        selectedUris = next,
        isReorderStep = if (next.isEmpty()) false else state.isReorderStep,
      )
    }
  }

  fun clearSelection() {
    _uiState.update { it.copy(selectedUris = emptyList(), isReorderStep = false) }
  }

  fun moveSelected(fromIndex: Int, toIndex: Int) {
    _uiState.update { state ->
      val list = state.selectedUris.toMutableList()
      if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
        return@update state
      }
      val item = list.removeAt(fromIndex)
      list.add(toIndex, item)
      state.copy(selectedUris = list)
    }
  }

  fun setReorderStep(enabled: Boolean) {
    _uiState.update { state ->
      if (enabled && state.selectedUris.isEmpty()) state
      else state.copy(isReorderStep = enabled)
    }
  }

  fun setOutputTitle(title: String) {
    _uiState.update { it.copy(outputTitle = title) }
  }

  fun setPageSize(size: PdfPageSize) {
    _uiState.update { it.copy(pageSize = size) }
  }

  fun setOrientation(orientation: PageOrientation) {
    _uiState.update { it.copy(orientation = orientation) }
  }

  fun setMarginPt(margin: Float) {
    _uiState.update { it.copy(marginPt = margin) }
  }

  fun clearError() {
    _uiState.update { it.copy(errorMessage = null) }
  }

  fun createPdf(onSuccess: (Long) -> Unit) {
    val state = _uiState.value
    if (state.selectedUris.isEmpty() || state.isCreating) return

    viewModelScope.launch {
      _uiState.update { it.copy(isCreating = true, errorMessage = null) }
      val prefs = preferencesRepository.preferences.first()
      val title = state.outputTitle.trim().ifBlank { defaultFileName() }
      val result =
        engine.imagesToPdf(
          imageUris = state.selectedUris,
          pageSize = state.pageSize,
          orientation = state.orientation,
          marginPt = state.marginPt,
          jpegQuality = prefs.defaultImageQuality,
          itemsPerPage = 1,
          scaleMode = ImageScaleMode.FIT,
          outputTitle = title,
          folderName = prefs.defaultSaveFolderName,
        )
      result
        .onSuccess { doc ->
          _uiState.update { it.copy(isCreating = false) }
          onSuccess(doc.id)
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              isCreating = false,
              errorMessage = err.localizedMessage ?: "Couldn't create PDF from selected images.",
            )
          }
        }
    }
  }

  private fun defaultFileName(): String {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    return "Scan_$stamp"
  }
}
