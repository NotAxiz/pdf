package com.example.ui.screens.reader

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.data.pdf.AnnotationToolMode
import com.example.data.pdf.PdfEditorElement
import java.io.File
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun PageEditorOverlayLayer(
  pageIndex: Int,
  elements: List<PdfEditorElement>,
  activeTool: AnnotationToolMode,
  activeColorArgb: Int,
  strokeWidthRatio: Float,
  selectedElementId: String?,
  onSelectElement: (String?) -> Unit,
  onAddElement: (PdfEditorElement) -> Unit,
  onUpdateElement: (PdfEditorElement) -> Unit,
  onRemoveElement: (String) -> Unit,
  onRequestAddTextAt: (x: Float, y: Float) -> Unit,
  onRequestAddNoteAt: (x: Float, y: Float) -> Unit,
  onRequestAddStampAt: (x: Float, y: Float) -> Unit,
  onStickyNoteClick: (PdfEditorElement.StickyNoteOverlay) -> Unit,
  modifier: Modifier = Modifier,
) {
  var boxSize by remember { mutableStateOf(IntSize(1, 1)) }
  var livePoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
  var dragStartNorm by remember { mutableStateOf<Pair<Float, Float>?>(null) }
  var dragEndNorm by remember { mutableStateOf<Pair<Float, Float>?>(null) }

  val pageElements = remember(elements, pageIndex) { elements.filter { it.pageIndex == pageIndex } }

  Box(
    modifier =
      modifier.fillMaxSize().onSizeChanged { boxSize = it }.let { base ->
        if (activeTool == AnnotationToolMode.NONE) {
          base
        } else {
          base
            .pointerInput(activeTool, pageIndex, pageElements) {
              detectTapGestures { offset ->
                val nx = (offset.x / boxSize.width.coerceAtLeast(1)).coerceIn(0.02f, 0.95f)
                val ny = (offset.y / boxSize.height.coerceAtLeast(1)).coerceIn(0.02f, 0.95f)
                when (activeTool) {
                  AnnotationToolMode.TEXT,
                  AnnotationToolMode.TEXT_BOX -> onRequestAddTextAt(nx, ny)
                  AnnotationToolMode.STICKY_NOTE -> onRequestAddNoteAt(nx, ny)
                  AnnotationToolMode.STAMP -> onRequestAddStampAt(nx, ny)
                  AnnotationToolMode.ERASER -> {
                    findNearestElement(pageElements, nx, ny)?.let { onRemoveElement(it.id) }
                  }
                  else -> onSelectElement(null)
                }
              }
            }
            .pointerInput(activeTool, activeColorArgb, strokeWidthRatio, pageIndex) {
              val isDragTool =
                activeTool in
                  setOf(
                    AnnotationToolMode.PEN,
                    AnnotationToolMode.HIGHLIGHT,
                    AnnotationToolMode.UNDERLINE,
                    AnnotationToolMode.STRIKETHROUGH,
                    AnnotationToolMode.LINE,
                    AnnotationToolMode.ARROW,
                    AnnotationToolMode.RECTANGLE,
                    AnnotationToolMode.CIRCLE,
                    AnnotationToolMode.REDACT,
                  )
              if (isDragTool) {
                detectDragGestures(
                  onDragStart = { start ->
                    val nx = (start.x / boxSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val ny = (start.y / boxSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    if (activeTool == AnnotationToolMode.PEN) {
                      livePoints = listOf(nx to ny)
                    } else {
                      dragStartNorm = nx to ny
                      dragEndNorm = nx to ny
                    }
                  },
                  onDrag = { change, _ ->
                    change.consume()
                    val nx = (change.position.x / boxSize.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val ny = (change.position.y / boxSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    if (activeTool == AnnotationToolMode.PEN) {
                      livePoints = livePoints + (nx to ny)
                    } else {
                      dragEndNorm = nx to ny
                    }
                  },
                  onDragEnd = {
                    if (activeTool == AnnotationToolMode.PEN && livePoints.size >= 2) {
                      onAddElement(
                        PdfEditorElement.FreehandStroke(
                          pageIndex = pageIndex,
                          points = livePoints,
                          colorArgb = activeColorArgb,
                          strokeWidthRatio = strokeWidthRatio,
                        )
                      )
                    } else {
                      val s = dragStartNorm
                      val e = dragEndNorm
                      if (s != null && e != null) {
                        when (activeTool) {
                          AnnotationToolMode.HIGHLIGHT ->
                            onAddElement(
                              PdfEditorElement.TextMarkup(
                                pageIndex = pageIndex,
                                left = min(s.first, e.first),
                                top = min(s.second, e.second),
                                right = max(s.first, e.first).coerceAtLeast(min(s.first, e.first) + 0.03f),
                                bottom = max(s.second, e.second).coerceAtLeast(min(s.second, e.second) + 0.02f),
                                kind = PdfEditorElement.TextMarkup.MarkupKind.HIGHLIGHT,
                                colorArgb = activeColorArgb,
                              )
                            )
                          AnnotationToolMode.UNDERLINE ->
                            onAddElement(
                              PdfEditorElement.TextMarkup(
                                pageIndex = pageIndex,
                                left = min(s.first, e.first),
                                top = min(s.second, e.second),
                                right = max(s.first, e.first).coerceAtLeast(min(s.first, e.first) + 0.03f),
                                bottom = max(s.second, e.second).coerceAtLeast(min(s.second, e.second) + 0.012f),
                                kind = PdfEditorElement.TextMarkup.MarkupKind.UNDERLINE,
                                colorArgb = activeColorArgb,
                              )
                            )
                          AnnotationToolMode.STRIKETHROUGH ->
                            onAddElement(
                              PdfEditorElement.TextMarkup(
                                pageIndex = pageIndex,
                                left = min(s.first, e.first),
                                top = min(s.second, e.second),
                                right = max(s.first, e.first).coerceAtLeast(min(s.first, e.first) + 0.03f),
                                bottom = max(s.second, e.second).coerceAtLeast(min(s.second, e.second) + 0.015f),
                                kind = PdfEditorElement.TextMarkup.MarkupKind.STRIKETHROUGH,
                                colorArgb = activeColorArgb,
                              )
                            )
                          AnnotationToolMode.LINE ->
                            onAddElement(
                              PdfEditorElement.ShapeOverlay(
                                pageIndex = pageIndex,
                                kind = PdfEditorElement.ShapeOverlay.ShapeKind.LINE,
                                startX = s.first,
                                startY = s.second,
                                endX = e.first,
                                endY = e.second,
                                colorArgb = activeColorArgb,
                                strokeWidthRatio = strokeWidthRatio,
                              )
                            )
                          AnnotationToolMode.ARROW ->
                            onAddElement(
                              PdfEditorElement.ShapeOverlay(
                                pageIndex = pageIndex,
                                kind = PdfEditorElement.ShapeOverlay.ShapeKind.ARROW,
                                startX = s.first,
                                startY = s.second,
                                endX = e.first,
                                endY = e.second,
                                colorArgb = activeColorArgb,
                                strokeWidthRatio = strokeWidthRatio,
                              )
                            )
                          AnnotationToolMode.RECTANGLE ->
                            onAddElement(
                              PdfEditorElement.ShapeOverlay(
                                pageIndex = pageIndex,
                                kind = PdfEditorElement.ShapeOverlay.ShapeKind.RECTANGLE,
                                startX = s.first,
                                startY = s.second,
                                endX = e.first,
                                endY = e.second,
                                colorArgb = activeColorArgb,
                                strokeWidthRatio = strokeWidthRatio,
                              )
                            )
                          AnnotationToolMode.CIRCLE ->
                            onAddElement(
                              PdfEditorElement.ShapeOverlay(
                                pageIndex = pageIndex,
                                kind = PdfEditorElement.ShapeOverlay.ShapeKind.CIRCLE,
                                startX = s.first,
                                startY = s.second,
                                endX = e.first,
                                endY = e.second,
                                colorArgb = activeColorArgb,
                                strokeWidthRatio = strokeWidthRatio,
                              )
                            )
                          AnnotationToolMode.REDACT ->
                            onAddElement(
                              PdfEditorElement.RedactionBox(
                                pageIndex = pageIndex,
                                left = min(s.first, e.first),
                                top = min(s.second, e.second),
                                right = max(s.first, e.first).coerceAtLeast(min(s.first, e.first) + 0.04f),
                                bottom = max(s.second, e.second).coerceAtLeast(min(s.second, e.second) + 0.02f),
                              )
                            )
                          else -> Unit
                        }
                      }
                    }
                    livePoints = emptyList()
                    dragStartNorm = null
                    dragEndNorm = null
                  },
                )
              }
            }
        }
      }
  ) {
    // Vector Canvas layer for strokes, markups, shapes, redactions, text, and stamps
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      pageElements.forEach { el ->
        when (el) {
          is PdfEditorElement.FreehandStroke -> {
            if (el.points.size >= 2) {
              val path = Path().apply {
                moveTo(el.points.first().first * w, el.points.first().second * h)
                el.points.drop(1).forEach { lineTo(it.first * w, it.second * h) }
              }
              drawPath(
                path = path,
                color = Color(el.colorArgb).copy(alpha = el.alpha),
                style = Stroke(width = (el.strokeWidthRatio * w).coerceAtLeast(3f), cap = StrokeCap.Round, join = StrokeJoin.Round),
              )
            }
          }

          is PdfEditorElement.TextMarkup -> {
            val l = el.left * w
            val t = el.top * h
            val r = el.right * w
            val b = el.bottom * h
            when (el.kind) {
              PdfEditorElement.TextMarkup.MarkupKind.HIGHLIGHT ->
                drawRect(
                  color = Color(el.colorArgb).copy(alpha = 0.35f),
                  topLeft = Offset(l, t),
                  size = Size(r - l, b - t),
                )
              PdfEditorElement.TextMarkup.MarkupKind.UNDERLINE ->
                drawLine(
                  color = Color(el.colorArgb),
                  start = Offset(l, b),
                  end = Offset(r, b),
                  strokeWidth = 4f,
                )
              PdfEditorElement.TextMarkup.MarkupKind.STRIKETHROUGH ->
                drawLine(
                  color = Color(el.colorArgb),
                  start = Offset(l, (t + b) / 2f),
                  end = Offset(r, (t + b) / 2f),
                  strokeWidth = 4f,
                )
            }
          }

          is PdfEditorElement.ShapeOverlay -> {
            val x1 = el.startX * w
            val y1 = el.startY * h
            val x2 = el.endX * w
            val y2 = el.endY * h
            val strokeW = (el.strokeWidthRatio * w).coerceAtLeast(3f)
            val color = Color(el.colorArgb)
            when (el.kind) {
              PdfEditorElement.ShapeOverlay.ShapeKind.LINE ->
                drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeW)
              PdfEditorElement.ShapeOverlay.ShapeKind.ARROW -> {
                drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeW)
                val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
                val head = 24.0
                drawLine(
                  color = color,
                  start = Offset(x2, y2),
                  end = Offset((x2 - head * cos(angle - Math.PI / 6)).toFloat(), (y2 - head * sin(angle - Math.PI / 6)).toFloat()),
                  strokeWidth = strokeW,
                )
                drawLine(
                  color = color,
                  start = Offset(x2, y2),
                  end = Offset((x2 - head * cos(angle + Math.PI / 6)).toFloat(), (y2 - head * sin(angle + Math.PI / 6)).toFloat()),
                  strokeWidth = strokeW,
                )
              }
              PdfEditorElement.ShapeOverlay.ShapeKind.RECTANGLE ->
                drawRect(
                  color = color,
                  topLeft = Offset(min(x1, x2), min(y1, y2)),
                  size = Size(kotlin.math.abs(x2 - x1), kotlin.math.abs(y2 - y1)),
                  style = Stroke(width = strokeW),
                )
              PdfEditorElement.ShapeOverlay.ShapeKind.CIRCLE ->
                drawOval(
                  color = color,
                  topLeft = Offset(min(x1, x2), min(y1, y2)),
                  size = Size(kotlin.math.abs(x2 - x1), kotlin.math.abs(y2 - y1)),
                  style = Stroke(width = strokeW),
                )
            }
          }

          is PdfEditorElement.RedactionBox -> {
            drawRect(
              color = Color.Black.copy(alpha = 0.88f),
              topLeft = Offset(el.left * w, el.top * h),
              size = Size((el.right - el.left) * w, (el.bottom - el.top) * h),
            )
          }

          is PdfEditorElement.TextOverlay -> {
            val pxSize = (el.fontSizePt * (w / 595f)).coerceAtLeast(18f)
            val paint =
              Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = el.colorArgb
                textSize = pxSize
                isUnderlineText = el.isUnderline
                typeface =
                  Typeface.create(
                    Typeface.SANS_SERIF,
                    when {
                      el.isBold && el.isItalic -> Typeface.BOLD_ITALIC
                      el.isBold -> Typeface.BOLD
                      el.isItalic -> Typeface.ITALIC
                      else -> Typeface.NORMAL
                    },
                  )
              }
            val tx = el.x * w
            val ty = el.y * h
            if (el.isBoxed) {
              drawRect(
                color = Color(0xFFFDFBF4),
                topLeft = Offset(tx - 8f, ty - pxSize),
                size = Size(el.widthRatio * w, pxSize * 1.6f),
              )
              drawRect(
                color = Color(el.colorArgb),
                topLeft = Offset(tx - 8f, ty - pxSize),
                size = Size(el.widthRatio * w, pxSize * 1.6f),
                style = Stroke(2f),
              )
            }
            rotate(degrees = el.rotationDeg, pivot = Offset(tx, ty)) {
              drawContext.canvas.nativeCanvas.drawText(el.text, tx, ty, paint)
            }
          }

          is PdfEditorElement.StampOverlay -> {
            val sx = el.x * w
            val sy = el.y * h
            val pxSize = (18f * (w / 595f)).coerceAtLeast(22f)
            val paint =
              Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = el.colorArgb
                textSize = pxSize
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
              }
            val textW = paint.measureText(el.label.uppercase())
            rotate(degrees = el.rotationDeg, pivot = Offset(sx, sy)) {
              drawRect(
                color = Color(el.colorArgb).copy(alpha = 0.85f),
                topLeft = Offset(sx - 12f, sy - pxSize - 8f),
                size = Size(textW + 24f, pxSize + 18f),
                style = Stroke(width = 4f),
              )
              drawContext.canvas.nativeCanvas.drawText(el.label.uppercase(), sx, sy, paint)
            }
          }

          is PdfEditorElement.BitmapOverlay,
          is PdfEditorElement.StickyNoteOverlay -> Unit
        }
      }

      // Live gesture preview
      if (livePoints.size >= 2) {
        val path = Path().apply {
          moveTo(livePoints.first().first * w, livePoints.first().second * h)
          livePoints.drop(1).forEach { lineTo(it.first * w, it.second * h) }
        }
        drawPath(
          path = path,
          color = Color(activeColorArgb),
          style = Stroke(width = (strokeWidthRatio * w).coerceAtLeast(3f), cap = StrokeCap.Round),
        )
      }
      val s = dragStartNorm
      val e = dragEndNorm
      if (s != null && e != null) {
        val x1 = s.first * w
        val y1 = s.second * h
        val x2 = e.first * w
        val y2 = e.second * h
        when (activeTool) {
          AnnotationToolMode.HIGHLIGHT ->
            drawRect(
              color = Color(activeColorArgb).copy(alpha = 0.35f),
              topLeft = Offset(min(x1, x2), min(y1, y2)),
              size = Size(kotlin.math.abs(x2 - x1), kotlin.math.abs(y2 - y1)),
            )
          AnnotationToolMode.REDACT ->
            drawRect(
              color = Color.Black.copy(alpha = 0.7f),
              topLeft = Offset(min(x1, x2), min(y1, y2)),
              size = Size(kotlin.math.abs(x2 - x1), kotlin.math.abs(y2 - y1)),
            )
          else ->
            drawRect(
              color = Color(activeColorArgb).copy(alpha = 0.75f),
              topLeft = Offset(min(x1, x2), min(y1, y2)),
              size = Size(kotlin.math.abs(x2 - x1), kotlin.math.abs(y2 - y1)),
              style = Stroke(width = 3f),
            )
        }
      }
    }

    // Interactive Sticky Note badges
    pageElements.filterIsInstance<PdfEditorElement.StickyNoteOverlay>().forEach { note ->
      Surface(
        modifier =
          Modifier.offset {
              IntOffset((note.x * boxSize.width).roundToInt(), (note.y * boxSize.height).roundToInt())
            }
            .size(32.dp)
            .pointerInput(note.id) {
              detectDragGestures { change, dragAmount ->
                change.consume()
                val nx = (note.x + dragAmount.x / boxSize.width.coerceAtLeast(1)).coerceIn(0f, 0.92f)
                val ny = (note.y + dragAmount.y / boxSize.height.coerceAtLeast(1)).coerceIn(0f, 0.92f)
                onUpdateElement(note.copy(x = nx, y = ny))
              }
            },
        shape = RoundedCornerShape(8.dp),
        color = Color(note.colorArgb),
        shadowElevation = 3.dp,
        onClick = { onStickyNoteClick(note) },
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.Rounded.StickyNote2,
            contentDescription = "Sticky note: ${note.title}",
            tint = Color(0xFF3E2723),
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }

    // Interactive Movable / Resizable / Rotatable Images & Signatures
    val density = LocalDensity.current
    pageElements.filterIsInstance<PdfEditorElement.BitmapOverlay>().forEach { bmpEl ->
      val isSelected = selectedElementId == bmpEl.id
      val widthDp = with(density) { (bmpEl.widthRatio * boxSize.width).toDp().coerceAtLeast(48.dp) }
      val heightDp = with(density) { (bmpEl.heightRatio * boxSize.height).toDp().coerceAtLeast(36.dp) }
      Box(
        modifier =
          Modifier.offset {
              IntOffset(
                (bmpEl.x * boxSize.width).roundToInt(),
                (bmpEl.y * boxSize.height).roundToInt(),
              )
            }
            .size(widthDp, heightDp)
            .graphicsLayer { rotationZ = bmpEl.rotationDeg }
            .then(
              if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
              else Modifier
            )
            .pointerInput(bmpEl.id) {
              detectTapGestures { onSelectElement(bmpEl.id) }
            }
            .pointerInput(bmpEl.id, boxSize) {
              detectDragGestures { change, dragAmount ->
                change.consume()
                onSelectElement(bmpEl.id)
                val nx = (bmpEl.x + dragAmount.x / boxSize.width.coerceAtLeast(1)).coerceIn(0f, 0.9f)
                val ny = (bmpEl.y + dragAmount.y / boxSize.height.coerceAtLeast(1)).coerceIn(0f, 0.9f)
                onUpdateElement(bmpEl.copy(x = nx, y = ny))
              }
            }
      ) {
        Image(
          painter = rememberAsyncImagePainter(File(bmpEl.imagePath)),
          contentDescription = if (bmpEl.isSignature) "Placed signature" else "Placed image",
          modifier = Modifier.fillMaxSize().padding(4.dp),
          contentScale = ContentScale.Fit,
        )
        if (isSelected) {
          IconButton(
            onClick = { onRemoveElement(bmpEl.id) },
            modifier = Modifier.align(Alignment.TopStart).background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(50)),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = Color.Red, modifier = Modifier.size(16.dp))
          }
          IconButton(
            onClick = { onUpdateElement(bmpEl.copy(rotationDeg = (bmpEl.rotationDeg + 15f) % 360f)) },
            modifier = Modifier.align(Alignment.TopEnd).background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(50)),
          ) {
            Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate", tint = Color.Black, modifier = Modifier.size(16.dp))
          }
          Box(
            modifier =
              Modifier.align(Alignment.BottomEnd)
                .size(28.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                .pointerInput(bmpEl.id, boxSize) {
                  detectDragGestures { change, dragAmount ->
                    change.consume()
                    val dw = dragAmount.x / boxSize.width.coerceAtLeast(1)
                    val dh = dragAmount.y / boxSize.height.coerceAtLeast(1)
                    onUpdateElement(
                      bmpEl.copy(
                        widthRatio = (bmpEl.widthRatio + dw).coerceIn(0.12f, 0.85f),
                        heightRatio = (bmpEl.heightRatio + dh).coerceIn(0.06f, 0.75f),
                      )
                    )
                  }
                },
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.OpenWith, contentDescription = "Resize", tint = Color.White, modifier = Modifier.size(14.dp))
          }
        }
      }
    }
  }
}

private fun findNearestElement(
  elements: List<PdfEditorElement>,
  nx: Float,
  ny: Float,
): PdfEditorElement? {
  return elements.lastOrNull { el ->
    when (el) {
      is PdfEditorElement.FreehandStroke -> el.points.any { hypot(it.first - nx, it.second - ny) < 0.06f }
      is PdfEditorElement.TextMarkup -> nx in (el.left - 0.03f)..(el.right + 0.03f) && ny in (el.top - 0.03f)..(el.bottom + 0.03f)
      is PdfEditorElement.ShapeOverlay ->
        nx in (min(el.startX, el.endX) - 0.04f)..(max(el.startX, el.endX) + 0.04f) &&
          ny in (min(el.startY, el.endY) - 0.04f)..(max(el.startY, el.endY) + 0.04f)
      is PdfEditorElement.TextOverlay -> hypot(el.x - nx, el.y - ny) < 0.12f
      is PdfEditorElement.StickyNoteOverlay -> hypot(el.x - nx, el.y - ny) < 0.08f
      is PdfEditorElement.StampOverlay -> hypot(el.x - nx, el.y - ny) < 0.12f
      is PdfEditorElement.BitmapOverlay ->
        nx in el.x..(el.x + el.widthRatio) && ny in el.y..(el.y + el.heightRatio)
      is PdfEditorElement.RedactionBox -> nx in el.left..el.right && ny in el.top..el.bottom
    }
  }
}
