package com.example.ui.screens.reader

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.domain.model.SignatureAsset
import com.example.domain.model.SignatureType
import java.io.File

@Composable
fun SignaturePickerDialog(
  signatures: List<SignatureAsset>,
  onDismiss: () -> Unit,
  onSelectSaved: (SignatureAsset) -> Unit,
  onSaveDrawn: (name: String, bitmap: Bitmap, type: SignatureType) -> Unit,
  onSaveTyped: (name: String, text: String, colorArgb: Int, italic: Boolean) -> Unit,
  onImportImageUri: (android.net.Uri) -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(if (signatures.isNotEmpty()) 0 else 1) }
  var sigName by remember { mutableStateOf("My Signature") }
  var typedText by remember { mutableStateOf("") }
  var typedItalic by remember { mutableStateOf(true) }
  var inkColorArgb by remember { mutableIntStateOf(0xFF1B3B5A.toInt()) }
  val strokes = remember { mutableStateListOf<List<Offset>>() }
  var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
  var padSize by remember { mutableStateOf(IntSize(600, 260)) }

  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        onImportImageUri(uri)
        onDismiss()
      }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Signatures") },
    text = {
      Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TabRow(selectedTabIndex = selectedTab) {
          Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Saved") })
          Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Draw") })
          Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Type") })
        }

        when (selectedTab) {
          0 -> {
            if (signatures.isEmpty()) {
              Text(
                text = "No saved signatures yet. Draw, type, or import one to reuse across PDFs.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
              )
            } else {
              LazyColumn(
                modifier = Modifier.height(210.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                items(signatures, key = { it.id }) { sig ->
                  Surface(
                    modifier =
                      Modifier.fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable {
                          onSelectSaved(sig)
                          onDismiss()
                        },
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    color = Color.White,
                  ) {
                    Row(
                      modifier = Modifier.padding(10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Image(
                        painter = rememberAsyncImagePainter(File(sig.filePath)),
                        contentDescription = sig.name,
                        modifier = Modifier.width(120.dp).height(48.dp),
                        contentScale = ContentScale.Fit,
                      )
                      Spacer(modifier = Modifier.width(10.dp))
                      Column {
                        Text(sig.name, style = MaterialTheme.typography.titleSmall, color = Color.Black)
                        Text(
                          sig.type.name.lowercase().replaceFirstChar { it.uppercase() },
                          style = MaterialTheme.typography.labelSmall,
                          color = Color.Gray,
                        )
                      }
                    }
                  }
                }
              }
            }
            OutlinedButton(
              onClick = {
                photoPicker.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Import signature image")
            }
          }

          1 -> {
            OutlinedTextField(
              value = sigName,
              onValueChange = { sigName = it },
              label = { Text("Signature label") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              listOf(0xFF1B3B5A.toInt(), 0xFF111417.toInt(), 0xFFC84B31.toInt()).forEach { argb ->
                Surface(
                  modifier =
                    Modifier.size(28.dp).clip(CircleShape).clickable { inkColorArgb = argb },
                  color = Color(argb),
                  border =
                    if (inkColorArgb == argb) BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
                    else null,
                ) {}
              }
              Spacer(modifier = Modifier.weight(1f))
              TextButton(
                onClick = {
                  strokes.clear()
                  activeStroke = emptyList()
                }
              ) {
                Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Clear")
              }
            }
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(170.dp)
                  .clip(MaterialTheme.shapes.small)
                  .background(Color.White)
                  .onSizeChanged { padSize = it }
                  .pointerInput(Unit) {
                    detectDragGestures(
                      onDragStart = { start -> activeStroke = listOf(start) },
                      onDrag = { change, _ ->
                        change.consume()
                        activeStroke = activeStroke + change.position
                      },
                      onDragEnd = {
                        if (activeStroke.size > 1) strokes.add(activeStroke)
                        activeStroke = emptyList()
                      },
                    )
                  }
            ) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                val all = strokes + listOf(activeStroke)
                all.forEach { pts ->
                  if (pts.size > 1) {
                    val path = Path().apply {
                      moveTo(pts.first().x, pts.first().y)
                      pts.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(
                      path = path,
                      color = Color(inkColorArgb),
                      style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                  }
                }
              }
            }
            Button(
              onClick = {
                if (strokes.isNotEmpty() && padSize.width > 0 && padSize.height > 0) {
                  val bmp = Bitmap.createBitmap(padSize.width, padSize.height, Bitmap.Config.ARGB_8888)
                  val c = AndroidCanvas(bmp)
                  val paint =
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                      color = inkColorArgb
                      strokeWidth = 8f
                      style = Paint.Style.STROKE
                      strokeCap = Paint.Cap.ROUND
                      strokeJoin = Paint.Join.ROUND
                    }
                  strokes.forEach { pts ->
                    if (pts.size > 1) {
                      val p = AndroidPath().apply {
                        moveTo(pts.first().x, pts.first().y)
                        pts.drop(1).forEach { lineTo(it.x, it.y) }
                      }
                      c.drawPath(p, paint)
                    }
                  }
                  onSaveDrawn(sigName, bmp, SignatureType.DRAWN)
                  strokes.clear()
                  selectedTab = 0
                }
              },
              enabled = strokes.isNotEmpty(),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Save Drawn Signature")
            }
          }

          2 -> {
            OutlinedTextField(
              value = typedText,
              onValueChange = { typedText = it },
              label = { Text("Type your signature") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = typedItalic,
                onClick = { typedItalic = true },
                label = { Text("Cursive Italic") },
              )
              FilterChip(
                selected = !typedItalic,
                onClick = { typedItalic = false },
                label = { Text("Formal Serif") },
              )
            }
            Surface(
              modifier = Modifier.fillMaxWidth().height(90.dp),
              color = Color.White,
              shape = MaterialTheme.shapes.small,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = typedText.ifBlank { "Signature Preview" },
                  color = Color(inkColorArgb),
                  style = MaterialTheme.typography.headlineSmall,
                  fontStyle = if (typedItalic) FontStyle.Italic else FontStyle.Normal,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            Button(
              onClick = {
                if (typedText.isNotBlank()) {
                  onSaveTyped(typedText.trim(), typedText.trim(), inkColorArgb, typedItalic)
                  typedText = ""
                  selectedTab = 0
                }
              },
              enabled = typedText.isNotBlank(),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Save Typed Signature")
            }
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
  )
}
