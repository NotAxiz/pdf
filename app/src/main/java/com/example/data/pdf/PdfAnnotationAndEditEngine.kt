package com.example.data.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.domain.model.PdfDocumentItem
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationText
import com.tom_roush.pdfbox.util.Matrix
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AnnotationToolMode(val label: String) {
  NONE("View"),
  HIGHLIGHT("Highlight"),
  UNDERLINE("Underline"),
  STRIKETHROUGH("Strike"),
  PEN("Pencil"),
  ERASER("Eraser"),
  LINE("Line"),
  ARROW("Arrow"),
  RECTANGLE("Rectangle"),
  CIRCLE("Circle"),
  TEXT("Add Text"),
  TEXT_BOX("Text Box"),
  STICKY_NOTE("Sticky Note"),
  STAMP("Stamp"),
  IMAGE("Add Image"),
  SIGNATURE("Signature"),
  REDACT("Redact"),
}

enum class TextAlignOption(val label: String) {
  LEFT("Left"),
  CENTER("Center"),
  RIGHT("Right"),
}

sealed interface PdfEditorElement {
  val id: String
  val pageIndex: Int

  data class FreehandStroke(
    override val id: String = UUID.randomUUID().toString(),
    override val pageIndex: Int,
    val points: List<Pair<Float, Float>>, // normalized 0..1
    val colorArgb: Int,
    val strokeWidthRatio: Float = 0.004f,
    val alpha: Float = 1f,
  ) : PdfEditorElement

  data class TextMarkup(
    override val id: String = UUID.randomUUID().toString(),
    override val pageIndex: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val kind: MarkupKind,
    val colorArgb: Int,
  ) : PdfEditorElement {
    enum class MarkupKind {
      HIGHLIGHT,
      UNDERLINE,
      STRIKETHROUGH,
    }
  }

  data class ShapeOverlay(
    override val id: String = UUID.randomUUID().toString(),
    override val pageIndex: Int,
    val kind: ShapeKind,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val colorArgb: Int,
    val strokeWidthRatio: Float = 0.0035f,
  ) : PdfEditorElement {
    enum class ShapeKind {
      LINE,
      ARROW,
      RECTANGLE,
      CIRCLE,
    }
  }

  data class TextOverlay(
    override val id: String = UUID.randomUUID().toString(),
    override val pageIndex: Int,
    val x: Float,
    val y: Float,
    val widthRatio: Float = 0.45f,
    val text: String,
    val fontSizePt: Float = 14f,
    val colorArgb: Int = 0xFF191C1F.toInt(),
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val alignment: TextAlignOption = TextAlignOption.LEFT,
    val isBoxed: Boolean = false,
    val rotationDeg: Float = 0f,
  ) : PdfEditorElement

  data class StickyNoteOverlay(
    override val id: String = UUID.randomUUID().toString(),
    override val pageIndex: Int,
    val x: Float,
    val y: Float,
    val title: String,
    val comment: String,
    val colorArgb: Int = 0xFFFBC02D.toInt(),
  ) : PdfEditorElement

  data class StampOverlay(
    override val id: String = UUID.randomUUID().toString(),
    override val pageIndex: Int,
    val x: Float,
    val y: Float,
    val label: String,
    val colorArgb: Int = 0xFFC84B31.toInt(),
    val rotationDeg: Float = -12f,
  ) : PdfEditorElement

  data class BitmapOverlay(
    override val id: String = UUID.randomUUID().toString(),
    override val pageIndex: Int,
    val x: Float,
    val y: Float,
    val widthRatio: Float,
    val heightRatio: Float,
    val imagePath: String,
    val rotationDeg: Float = 0f,
    val isSignature: Boolean = false,
  ) : PdfEditorElement

  data class RedactionBox(
    override val id: String = UUID.randomUUID().toString(),
    override val pageIndex: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
  ) : PdfEditorElement
}

@Singleton
class PdfAnnotationAndEditEngine @Inject constructor(
  private val storage: PdfWorkspaceStorage,
) {
  suspend fun saveAnnotatedCopy(
    sourceDoc: PdfDocumentItem,
    elements: List<PdfEditorElement>,
    outputName: String,
    overwriteOriginal: Boolean,
    password: String? = null,
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val srcFile = File(sourceDoc.filePath)
        require(srcFile.exists()) { "Source PDF not found." }
        val tempOut = File(storage.tempRoot, "edited_${System.currentTimeMillis()}.pdf")

        // Separate redaction boxes (require permanent raster burn) from vector annotations
        val redactionsByPage =
          elements.filterIsInstance<PdfEditorElement.RedactionBox>().groupBy { it.pageIndex }
        val nonRedactionsByPage =
          elements.filter { it !is PdfEditorElement.RedactionBox }.groupBy { it.pageIndex }

        PDDocument.load(srcFile, password.orEmpty(), MemoryUsageSetting.setupTempFileOnly()).use { doc ->
          if (doc.isEncrypted) {
            doc.isAllSecurityToBeRemoved = true
          }

          for ((pageIdx, pageElements) in nonRedactionsByPage) {
            if (pageIdx !in 0 until doc.numberOfPages) continue
            val page = doc.getPage(pageIdx)
            bakeElementsOntoPage(doc, page, pageElements)
          }
          doc.save(tempOut)
        }

        // If any page has redaction boxes, permanently burn them by rasterizing ONLY redacted pages
        val finalTemp =
          if (redactionsByPage.isNotEmpty()) {
            val burned = File(storage.tempRoot, "redacted_${System.currentTimeMillis()}.pdf")
            applyPermanentRedactions(tempOut, burned, redactionsByPage)
            tempOut.delete()
            burned
          } else {
            tempOut
          }

        val destFile =
          if (overwriteOriginal) {
            finalTemp.copyTo(srcFile, overwrite = true)
            finalTemp.delete()
            srcFile
          } else {
            val allocated = storage.allocateOutputFile(outputName, sourceDoc.folderName, "pdf")
            finalTemp.copyTo(allocated, overwrite = true)
            finalTemp.delete()
            allocated
          }

        storage.registerLocalPdfFile(
          file = destFile,
          title = destFile.nameWithoutExtension,
          folderName = sourceDoc.folderName,
        )
      }
    }

  private fun applyPermanentRedactions(
    sourcePdf: File,
    destPdf: File,
    redactionsByPage: Map<Int, List<PdfEditorElement.RedactionBox>>,
  ) {
    val renderedRedactedPages = mutableMapOf<Int, File>()
    ParcelFileDescriptor.open(sourcePdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
      PdfRenderer(pfd).use { renderer ->
        for ((pageIdx, boxes) in redactionsByPage) {
          if (pageIdx !in 0 until renderer.pageCount) continue
          renderer.openPage(pageIdx).use { page ->
            val targetW = (page.width * 2.2f).toInt().coerceIn(800, 2200)
            val targetH = (page.height * 2.2f).toInt().coerceIn(800, 3100)
            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(android.graphics.Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

            val paint =
              Paint().apply {
                color = android.graphics.Color.BLACK
                style = Paint.Style.FILL
              }
            boxes.forEach { box ->
              val l = min(box.left, box.right) * targetW
              val r = max(box.left, box.right) * targetW
              val t = min(box.top, box.bottom) * targetH
              val b = max(box.top, box.bottom) * targetH
              canvas.drawRect(l, t, r, b, paint)
            }
            val imgFile = File(storage.tempRoot, "redact_page_${pageIdx}.jpg")
            imgFile.outputStream().use { out -> bmp.compress(Bitmap.CompressFormat.JPEG, 92, out) }
            bmp.recycle()
            renderedRedactedPages[pageIdx] = imgFile
          }
        }
      }
    }

    PDDocument.load(sourcePdf, MemoryUsageSetting.setupTempFileOnly()).use { doc ->
      for ((pageIdx, imgFile) in renderedRedactedPages) {
        if (pageIdx !in 0 until doc.numberOfPages) continue
        val origPage = doc.getPage(pageIdx)
        val box = origPage.cropBox ?: origPage.mediaBox
        val newPage = PDPage(PDRectangle(box.width, box.height))
        val img = JPEGFactory.createFromStream(doc, imgFile.inputStream())
        PDPageContentStream(doc, newPage).use { cs ->
          cs.drawImage(img, 0f, 0f, box.width, box.height)
        }
        doc.pages.insertBefore(newPage, origPage)
        doc.removePage(origPage)
        imgFile.delete()
      }
      doc.save(destPdf)
    }
  }

  private fun bakeElementsOntoPage(
    doc: PDDocument,
    page: PDPage,
    elements: List<PdfEditorElement>,
  ) {
    val box = page.cropBox ?: page.mediaBox
    val pageW = box.width
    val pageH = box.height
    val baseX = box.lowerLeftX
    val baseY = box.lowerLeftY

    PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
      elements.forEach { el ->
        when (el) {
          is PdfEditorElement.FreehandStroke -> {
            if (el.points.size >= 2) {
              val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = el.alpha; strokingAlphaConstant = el.alpha }
              cs.setGraphicsStateParameters(gs)
              setStrokingArgb(cs, el.colorArgb)
              cs.setLineWidth((el.strokeWidthRatio * pageW).coerceAtLeast(1.2f))
              cs.setLineCapStyle(1)
              cs.setLineJoinStyle(1)
              val first = el.points.first()
              cs.moveTo(baseX + first.first * pageW, baseY + (1f - first.second) * pageH)
              el.points.drop(1).forEach { pt ->
                cs.lineTo(baseX + pt.first * pageW, baseY + (1f - pt.second) * pageH)
              }
              cs.stroke()
            }
          }

          is PdfEditorElement.TextMarkup -> {
            val l = baseX + min(el.left, el.right) * pageW
            val r = baseX + max(el.left, el.right) * pageW
            val topPdf = baseY + (1f - min(el.top, el.bottom)) * pageH
            val botPdf = baseY + (1f - max(el.top, el.bottom)) * pageH
            when (el.kind) {
              PdfEditorElement.TextMarkup.MarkupKind.HIGHLIGHT -> {
                val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = 0.35f }
                cs.setGraphicsStateParameters(gs)
                setNonStrokingArgb(cs, el.colorArgb)
                cs.addRect(l, botPdf, (r - l).coerceAtLeast(4f), (topPdf - botPdf).coerceAtLeast(6f))
                cs.fill()
              }
              PdfEditorElement.TextMarkup.MarkupKind.UNDERLINE -> {
                val gs = PDExtendedGraphicsState().apply { strokingAlphaConstant = 0.95f }
                cs.setGraphicsStateParameters(gs)
                setStrokingArgb(cs, el.colorArgb)
                cs.setLineWidth(1.8f)
                cs.moveTo(l, botPdf)
                cs.lineTo(r, botPdf)
                cs.stroke()
              }
              PdfEditorElement.TextMarkup.MarkupKind.STRIKETHROUGH -> {
                val gs = PDExtendedGraphicsState().apply { strokingAlphaConstant = 0.95f }
                cs.setGraphicsStateParameters(gs)
                setStrokingArgb(cs, el.colorArgb)
                cs.setLineWidth(1.8f)
                val midY = (topPdf + botPdf) / 2f
                cs.moveTo(l, midY)
                cs.lineTo(r, midY)
                cs.stroke()
              }
            }
          }

          is PdfEditorElement.ShapeOverlay -> {
            val gs = PDExtendedGraphicsState().apply { strokingAlphaConstant = 1f }
            cs.setGraphicsStateParameters(gs)
            setStrokingArgb(cs, el.colorArgb)
            cs.setLineWidth((el.strokeWidthRatio * pageW).coerceAtLeast(1.5f))
            val x1 = baseX + el.startX * pageW
            val y1 = baseY + (1f - el.startY) * pageH
            val x2 = baseX + el.endX * pageW
            val y2 = baseY + (1f - el.endY) * pageH
            when (el.kind) {
              PdfEditorElement.ShapeOverlay.ShapeKind.LINE -> {
                cs.moveTo(x1, y1)
                cs.lineTo(x2, y2)
                cs.stroke()
              }
              PdfEditorElement.ShapeOverlay.ShapeKind.ARROW -> {
                cs.moveTo(x1, y1)
                cs.lineTo(x2, y2)
                cs.stroke()
                val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
                val headLen = 12.0
                val a1 = angle - Math.PI / 6
                val a2 = angle + Math.PI / 6
                cs.moveTo(x2, y2)
                cs.lineTo((x2 - headLen * cos(a1)).toFloat(), (y2 - headLen * sin(a1)).toFloat())
                cs.moveTo(x2, y2)
                cs.lineTo((x2 - headLen * cos(a2)).toFloat(), (y2 - headLen * sin(a2)).toFloat())
                cs.stroke()
              }
              PdfEditorElement.ShapeOverlay.ShapeKind.RECTANGLE -> {
                val rx = min(x1, x2)
                val ry = min(y1, y2)
                cs.addRect(rx, ry, kotlin.math.abs(x2 - x1), kotlin.math.abs(y2 - y1))
                cs.stroke()
              }
              PdfEditorElement.ShapeOverlay.ShapeKind.CIRCLE -> {
                val cx = (x1 + x2) / 2f
                val cy = (y1 + y2) / 2f
                val rx = (kotlin.math.abs(x2 - x1) / 2f).coerceAtLeast(4f)
                val ry = (kotlin.math.abs(y2 - y1) / 2f).coerceAtLeast(4f)
                val k = 0.55228475f
                cs.moveTo(cx + rx, cy)
                cs.curveTo(cx + rx, cy + ry * k, cx + rx * k, cy + ry, cx, cy + ry)
                cs.curveTo(cx - rx * k, cy + ry, cx - rx, cy + ry * k, cx - rx, cy)
                cs.curveTo(cx - rx, cy - ry * k, cx - rx * k, cy - ry, cx, cy - ry)
                cs.curveTo(cx + rx * k, cy - ry, cx + rx, cy - ry * k, cx + rx, cy)
                cs.stroke()
              }
            }
          }

          is PdfEditorElement.TextOverlay -> {
            val font =
              when {
                el.isBold && el.isItalic -> PDType1Font.HELVETICA_BOLD_OBLIQUE
                el.isBold -> PDType1Font.HELVETICA_BOLD
                el.isItalic -> PDType1Font.HELVETICA_OBLIQUE
                else -> PDType1Font.HELVETICA
              }
            val safeText = sanitizePdfText(el.text)
            val tx = baseX + el.x * pageW
            val ty = baseY + (1f - el.y) * pageH
            val boxW = (el.widthRatio * pageW).coerceAtLeast(80f)
            val lines = wrapText(safeText, font, el.fontSizePt, boxW - 12f)
            val lineHeight = el.fontSizePt * 1.28f
            val boxH = (lines.size * lineHeight + 12f).coerceAtLeast(28f)

            if (el.isBoxed) {
              val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = 0.92f }
              cs.setGraphicsStateParameters(gs)
              cs.setNonStrokingColor(250, 248, 242)
              cs.addRect(tx - 4f, ty - boxH + el.fontSizePt, boxW, boxH)
              cs.fill()
              setStrokingArgb(cs, el.colorArgb)
              cs.setLineWidth(1.2f)
              cs.addRect(tx - 4f, ty - boxH + el.fontSizePt, boxW, boxH)
              cs.stroke()
            }

            val gsText = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = 1f }
            cs.setGraphicsStateParameters(gsText)
            setNonStrokingArgb(cs, el.colorArgb)
            lines.forEachIndexed { idx, line ->
              val lineWidth = font.getStringWidth(line) / 1000f * el.fontSizePt
              val xOffset =
                when (el.alignment) {
                  TextAlignOption.LEFT -> 0f
                  TextAlignOption.CENTER -> ((boxW - 12f - lineWidth) / 2f).coerceAtLeast(0f)
                  TextAlignOption.RIGHT -> (boxW - 12f - lineWidth).coerceAtLeast(0f)
                }
              val lineY = ty - idx * lineHeight
              cs.beginText()
              cs.setFont(font, el.fontSizePt)
              if (el.rotationDeg != 0f) {
                val rad = Math.toRadians((-el.rotationDeg).toDouble())
                cs.setTextMatrix(Matrix.getRotateInstance(rad, tx + xOffset, lineY))
              } else {
                cs.newLineAtOffset(tx + xOffset, lineY)
              }
              cs.showText(line)
              cs.endText()

              if (el.isUnderline) {
                setStrokingArgb(cs, el.colorArgb)
                cs.setLineWidth(0.9f)
                cs.moveTo(tx + xOffset, lineY - 2f)
                cs.lineTo(tx + xOffset + lineWidth, lineY - 2f)
                cs.stroke()
              }
            }
          }

          is PdfEditorElement.StickyNoteOverlay -> {
            val nx = baseX + el.x * pageW
            val ny = baseY + (1f - el.y) * pageH
            val note =
              PDAnnotationText().apply {
                rectangle = PDRectangle(nx, ny - 22f, 22f, 22f)
                titlePopup = sanitizePdfText(el.title.ifBlank { "Note" })
                contents = sanitizePdfText(el.comment)
                name = PDAnnotationText.NAME_NOTE
              }
            page.annotations.add(note)
            // Also draw clean subtle sticky note badge so standard viewers display it immediately
            val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = 0.9f }
            cs.setGraphicsStateParameters(gs)
            setNonStrokingArgb(cs, el.colorArgb)
            cs.addRect(nx, ny - 20f, 20f, 20f)
            cs.fill()
          }

          is PdfEditorElement.StampOverlay -> {
            val sx = baseX + el.x * pageW
            val sy = baseY + (1f - el.y) * pageH
            val safeLabel = sanitizePdfText(el.label.uppercase())
            val font = PDType1Font.HELVETICA_BOLD
            val fontSize = 18f
            val textW = font.getStringWidth(safeLabel) / 1000f * fontSize
            val padX = 12f
            val boxW = textW + padX * 2
            val boxH = 30f
            cs.saveGraphicsState()
            val rad = Math.toRadians((-el.rotationDeg).toDouble())
            cs.transform(Matrix.getRotateInstance(rad, sx, sy))
            val gs = PDExtendedGraphicsState().apply { strokingAlphaConstant = 0.85f; nonStrokingAlphaConstant = 0.85f }
            cs.setGraphicsStateParameters(gs)
            setStrokingArgb(cs, el.colorArgb)
            cs.setLineWidth(2.2f)
            cs.addRect(0f, 0f, boxW, boxH)
            cs.stroke()
            setNonStrokingArgb(cs, el.colorArgb)
            cs.beginText()
            cs.setFont(font, fontSize)
            cs.newLineAtOffset(padX, 9f)
            cs.showText(safeLabel)
            cs.endText()
            cs.restoreGraphicsState()
          }

          is PdfEditorElement.BitmapOverlay -> {
            val imgFile = File(el.imagePath)
            if (imgFile.exists()) {
              val bmp = BitmapFactory.decodeFile(imgFile.absolutePath)
              if (bmp != null) {
                val pdImage = LosslessFactory.createFromImage(doc, bmp)
                val ix = baseX + el.x * pageW
                val iw = (el.widthRatio * pageW).coerceAtLeast(24f)
                val ih = (el.heightRatio * pageH).coerceAtLeast(24f)
                val iy = baseY + (1f - el.y) * pageH - ih
                cs.saveGraphicsState()
                if (el.rotationDeg != 0f) {
                  val cx = ix + iw / 2f
                  val cy = iy + ih / 2f
                  cs.transform(Matrix.getTranslateInstance(cx, cy))
                  cs.transform(Matrix.getRotateInstance(Math.toRadians((-el.rotationDeg).toDouble()), 0f, 0f))
                  cs.drawImage(pdImage, -iw / 2f, -ih / 2f, iw, ih)
                } else {
                  cs.drawImage(pdImage, ix, iy, iw, ih)
                }
                cs.restoreGraphicsState()
                bmp.recycle()
              }
            }
          }

          is PdfEditorElement.RedactionBox -> Unit
        }
      }
    }
  }

  private fun setStrokingArgb(cs: PDPageContentStream, argb: Int) {
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    cs.setStrokingColor(r, g, b)
  }

  private fun setNonStrokingArgb(cs: PDPageContentStream, argb: Int) {
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    cs.setNonStrokingColor(r, g, b)
  }

  private fun wrapText(text: String, font: PDType1Font, fontSize: Float, maxWidth: Float): List<String> {
    if (text.isEmpty()) return listOf("")
    val result = mutableListOf<String>()
    text.split("\n").forEach { para ->
      val words = para.split(" ")
      var current = ""
      for (word in words) {
        val candidate = if (current.isEmpty()) word else "$current $word"
        val w = runCatching { font.getStringWidth(candidate) / 1000f * fontSize }.getOrDefault(0f)
        if (w <= maxWidth || current.isEmpty()) {
          current = candidate
        } else {
          result.add(current)
          current = word
        }
      }
      result.add(current)
    }
    return result
  }

  private fun sanitizePdfText(input: String): String =
    buildString {
      for (ch in input) {
        append(if (ch.code in 32..126 || ch == '\n') ch else ' ')
      }
    }
}
