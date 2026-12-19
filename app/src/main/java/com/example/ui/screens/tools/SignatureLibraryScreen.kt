package com.example.ui.screens.tools

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import com.example.domain.model.SignatureType
import com.example.ui.components.EmptyStateView
import com.example.ui.screens.reader.SignaturePickerDialog
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignatureLibraryScreen(
  onBack: () -> Unit,
  viewModel: ToolsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var showCreateDialog by remember { mutableStateOf(false) }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        title = { Text("Saved Signatures") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
    floatingActionButton = {
      FloatingActionButton(onClick = { showCreateDialog = true }) {
        Icon(Icons.Rounded.Add, contentDescription = "Create signature")
      }
    },
  ) { innerPadding ->
    if (state.signatures.isEmpty()) {
      EmptyStateView(
        title = "No saved signatures",
        subtitle = "Create a drawn, typed, or imported signature to reuse across any PDF.",
        actionLabel = "Create Signature",
        onAction = { showCreateDialog = true },
        modifier = Modifier.padding(innerPadding),
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(state.signatures, key = { it.id }) { sig ->
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = Color.White,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Image(
                painter = rememberAsyncImagePainter(File(sig.filePath)),
                contentDescription = sig.name,
                modifier = Modifier.width(140.dp).height(56.dp),
                contentScale = ContentScale.Fit,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(sig.name, style = MaterialTheme.typography.titleSmall, color = Color.Black)
                Text(sig.type.name, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
              }
              IconButton(onClick = { viewModel.deleteSignature(sig) }) {
                Icon(
                  Icons.Rounded.DeleteOutline,
                  contentDescription = "Delete signature",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    SignaturePickerDialog(
      signatures = state.signatures,
      onDismiss = { showCreateDialog = false },
      onSelectSaved = { showCreateDialog = false },
      onSaveDrawn = { name, bmp, type -> viewModel.saveSignature(name, bmp, type) },
      onSaveTyped = { name, txt, color, italic ->
        val bmp = Bitmap.createBitmap(640, 200, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        val p =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = 72f
            typeface = Typeface.create(Typeface.SERIF, if (italic) Typeface.BOLD_ITALIC else Typeface.BOLD)
            textAlign = Paint.Align.CENTER
          }
        val yPos = (bmp.height / 2f) - ((p.descent() + p.ascent()) / 2f)
        c.drawText(txt, bmp.width / 2f, yPos, p)
        viewModel.saveSignature(name, bmp, SignatureType.TYPED)
      },
      onImportImageUri = { uri -> viewModel.importSignatureImage(uri) },
    )
  }
}
