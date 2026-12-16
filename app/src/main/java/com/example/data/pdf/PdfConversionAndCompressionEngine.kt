package com.example.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.text.HtmlCompat
import com.example.domain.model.CompressionPreset
import com.example.domain.model.ImageScaleMode
import com.example.domain.model.PageOrientation
import com.example.domain.model.PdfDocumentItem
import com.example.domain.model.PdfPageSize
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.state.RenderingMode
import com.tom_roush.pdfbox.text.PDFTextStripper
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class CompressionPreviewResult(
  val stagedFile: File,
  val originalBytes: Long,
  val resultingBytes: Long,
  val pageCount: Int,
)

enum class ImageExportFormat(val ext: String, val compressFormat: Bitmap.CompressFormat) {
  PNG("png", Bitmap.CompressFormat.PNG),
  JPG("jpg", Bitmap.CompressFormat.JPEG),
  WEBP("webp", Bitmap.CompressFormat.WEBP_LOSSY),
}

@Singleton
class PdfConversionAndCompressionEngine @Inject constructor(
  @ApplicationContext private val context: Context,
  private val storage: PdfWorkspaceStorage,
) {
  private val textRecognizer by lazy {
    TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
  }

  suspend fun imagesToPdf(
    imageUris: List<Uri>,
    pageSize: PdfPageSize,
    orientation: PageOrientation,
    marginPt: Float,
    jpegQuality: Int,
    itemsPerPage: Int, // 1, 2, or 4
    scaleMode: ImageScaleMode,
    outputTitle: String,
    folderName: String = "Workspace",
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(imageUris.isNotEmpty()) { "Select at least one image." }
        val outFile = storage.allocateOutputFile(outputTitle, folderName, "pdf")
        val perPage = itemsPerPage.coerceIn(1, 4)

        PDDocument().use { doc ->
          val chunks = imageUris.chunked(perPage)
          chunks.forEach { chunk ->
            val firstBmp = decodeScaledBitmap(chunk.first(), 1800) ?: error("Could not decode image.")
            val pageRect =
              resolvePageRect(
                pageSize = pageSize,
                orientation = orientation,
                imgW = firstBmp.width.toFloat(),
                imgH = firstBmp.height.toFloat(),
              )
            val page = PDPage(pageRect)
            doc.addPage(page)

            val cols = if (perPage == 4) 2 else 1
            val rows =
              when (perPage) {
                2 -> 2
                4 -> 2
                else -> 1
              }
            val availW = (pageRect.width - marginPt * 2f).coerceAtLeast(60f)
            val availH = (pageRect.height - marginPt * 2f).coerceAtLeast(60f)
            val gap = if (perPage > 1) 12f else 0f
            val cellW = (availW - gap * (cols - 1)) / cols
            val cellH = (availH - gap * (rows - 1)) / rows

            PDPageContentStream(doc, page).use { cs ->
              chunk.forEachIndexed { idx, uri ->
                val bmp =
                  if (idx == 0) firstBmp
                  else decodeScaledBitmap(uri, 1800) ?: return@forEachIndexed
                val compressedBytes = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(35, 98), compressedBytes)
                val pdImg = JPEGFactory.createFromByteArray(doc, compressedBytes.toByteArray())

                val col = idx % cols
                val row = idx / cols
                val cellX = marginPt + col * (cellW + gap)
                val cellY = pageRect.height - marginPt - (row + 1) * cellH - row * gap

                val imgW = bmp.width.toFloat().coerceAtLeast(1f)
                val imgH = bmp.height.toFloat().coerceAtLeast(1f)
                val (drawW, drawH) =
                  when (scaleMode) {
                    ImageScaleMode.FIT -> {
                      val ratio = min(cellW / imgW, cellH / imgH)
                      imgW * ratio to imgH * ratio
                    }
                    ImageScaleMode.FILL -> {
                      cellW to cellH
                    }
                    ImageScaleMode.ORIGINAL -> {
                      val ptW = (imgW * 0.75f).coerceAtMost(cellW)
                      val ptH = (imgH * 0.75f).coerceAtMost(cellH)
                      val r = min(ptW / imgW, ptH / imgH)
                      imgW * r to imgH * r
                    }
                  }
                val drawX = cellX + (cellW - drawW) / 2f
                val drawY = cellY + (cellH - drawH) / 2f
                cs.drawImage(pdImg, drawX, drawY, drawW, drawH)
                bmp.recycle()
              }
            }
          }
          doc.save(outFile)
        }
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = folderName)
      }
    }

  suspend fun pdfToImages(
    doc: PdfDocumentItem,
    format: ImageExportFormat,
    quality: Int = 90,
  ): Result<List<File>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val outDir = File(storage.exportsRoot, "${doc.title}_pages").apply { mkdirs() }
        val exported = mutableListOf<File>()
        ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
          PdfRenderer(pfd).use { renderer ->
            for (i in 0 until renderer.pageCount) {
              renderer.openPage(i).use { page ->
                val targetW = (page.width * 2f).toInt().coerceIn(720, 2000)
                val targetH = (page.height * 2f).toInt().coerceIn(720, 2800)
                val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                Canvas(bmp).drawColor(Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                val file = File(outDir, "${doc.title}_page_${i + 1}.${format.ext}")
                FileOutputStream(file).use { fos ->
                  bmp.compress(format.compressFormat, quality.coerceIn(50, 100), fos)
                }
                bmp.recycle()
                exported.add(file)
              }
            }
          }
        }
        exported
      }
    }

  suspend fun textToPdf(
    text: String,
    outputTitle: String,
    pageSize: PdfPageSize = PdfPageSize.A4,
    fontSizePt: Float = 11.5f,
    folderName: String = "Workspace",
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(text.isNotBlank()) { "Text content cannot be empty." }
        val outFile = storage.allocateOutputFile(outputTitle, folderName, "pdf")
        val rect =
          when (pageSize) {
            PdfPageSize.LETTER -> PDRectangle.LETTER
            PdfPageSize.LEGAL -> PDRectangle.LEGAL
            else -> PDRectangle.A4
          }
        val margin = 48f
        val usableW = rect.width - margin * 2
        val lineHeight = fontSizePt * 1.4f
        val font = PDType1Font.HELVETICA
        val lines = wrapPlainText(text, font, fontSizePt, usableW)
        val linesPerPage = ((rect.height - margin * 2) / lineHeight).toInt().coerceAtLeast(10)

        PDDocument().use { doc ->
          lines.chunked(linesPerPage).forEach { pageLines ->
            val page = PDPage(rect)
            doc.addPage(page)
            PDPageContentStream(doc, page).use { cs ->
              cs.setNonStrokingColor(28, 32, 38)
              var y = rect.height - margin - fontSizePt
              pageLines.forEach { line ->
                cs.beginText()
                cs.setFont(font, fontSizePt)
                cs.newLineAtOffset(margin, y)
                cs.showText(line)
                cs.endText()
                y -= lineHeight
              }
            }
          }
          doc.save(outFile)
        }
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = folderName)
      }
    }

  suspend fun htmlToPdf(
    htmlContent: String,
    outputTitle: String,
    folderName: String = "Workspace",
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(htmlContent.isNotBlank()) { "HTML content cannot be empty." }
        val outFile = storage.allocateOutputFile(outputTitle, folderName, "pdf")
        val spanned = HtmlCompat.fromHtml(htmlContent, HtmlCompat.FROM_HTML_MODE_LEGACY)
        val pageWidth = 595
        val pageHeight = 842
        val margin = 44
        val textPaint =
          TextPaint().apply {
            color = Color.parseColor("#191C1F")
            textSize = 13f
            isAntiAlias = true
          }
        val layout =
          StaticLayout.Builder.obtain(
              spanned,
              0,
              spanned.length,
              textPaint,
              pageWidth - margin * 2,
            )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.25f)
            .build()

        val pdfDoc = PdfDocument()
        val usableH = pageHeight - margin * 2
        var currentLine = 0
        var pageNum = 1
        while (currentLine < layout.lineCount) {
          val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum++).create()
          val page = pdfDoc.startPage(pageInfo)
          val canvas = page.canvas
          canvas.drawColor(Color.WHITE)

          val startTop = layout.getLineTop(currentLine)
          var lastLine = currentLine
          while (lastLine < layout.lineCount && (layout.getLineBottom(lastLine) - startTop) <= usableH) {
            lastLine++
          }
          if (lastLine == currentLine) lastLine++

          canvas.save()
          canvas.translate(margin.toFloat(), (margin - startTop).toFloat())
          canvas.clipRect(0, startTop, pageWidth - margin * 2, layout.getLineBottom(lastLine - 1))
          layout.draw(canvas)
          canvas.restore()

          pdfDoc.finishPage(page)
          currentLine = lastLine
        }
        FileOutputStream(outFile).use { fos -> pdfDoc.writeTo(fos) }
        pdfDoc.close()
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = folderName)
      }
    }

  suspend fun extractDocxTextAndConvertToPdf(
    uri: Uri,
    outputTitle: String,
    folderName: String = "Workspace",
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val textBuilder = StringBuilder()
        context.contentResolver.openInputStream(uri)?.use { input ->
          ZipInputStream(input).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
              if (entry.name == "word/document.xml") {
                val xml = zis.readBytes().toString(Charsets.UTF_8)
                textBuilder.append(parseDocxDocumentXml(xml))
                break
              }
              entry = zis.nextEntry
            }
          }
        } ?: error("Cannot read document URI.")
        val extracted = textBuilder.toString().trim()
        require(extracted.isNotEmpty()) {
          "No readable Word XML text found. Full binary Office formatting requires an external LibreOffice/Cloud conversion engine."
        }
        textToPdf(extracted, outputTitle, folderName = folderName).getOrThrow()
      }
    }

  suspend fun pdfToDocx(doc: PdfDocumentItem): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val paragraphs = mutableListOf<String>()
        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
          val stripper = PDFTextStripper().apply { sortByPosition = true }
          for (i in 0 until pdDoc.numberOfPages) {
            stripper.startPage = i + 1
            stripper.endPage = i + 1
            val pageText = stripper.getText(pdDoc).trim()
            if (pageText.isNotEmpty()) {
              paragraphs.add("--- Page ${i + 1} ---")
              pageText.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.forEach { paragraphs.add(it) }
            }
          }
        }
        val outFile = File(storage.exportsRoot, "${doc.title}.docx")
        writeMinimalDocx(outFile, paragraphs)
        outFile
      }
    }

  suspend fun generateCompressionPreview(
    doc: PdfDocumentItem,
    preset: CompressionPreset,
    grayscale: Boolean,
    removeMetadata: Boolean,
  ): Result<CompressionPreviewResult> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        require(src.exists()) { "Source file not found." }
        val stagedFile = File(storage.tempRoot, "compress_preview_${System.currentTimeMillis()}.pdf")

        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
          if (removeMetadata || preset.stripMetadata) {
            pdDoc.documentInformation = PDDocumentInformation()
            pdDoc.documentCatalog.metadata = null
          }

          if (grayscale) {
            // Re-render pages as grayscale compressed JPEGs for consistent grayscale + reduction
            PDDocument().use { grayDoc ->
              ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                  for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                      val scale =
                        when (preset) {
                          CompressionPreset.LOW -> 2.0f
                          CompressionPreset.RECOMMENDED -> 1.55f
                          CompressionPreset.HIGH -> 1.15f
                        }
                      val w = (page.width * scale).toInt().coerceIn(500, preset.maxImageDimension)
                      val h = (page.height * scale).toInt().coerceIn(500, (preset.maxImageDimension * 1.6f).toInt())
                      val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                      Canvas(bmp).drawColor(Color.WHITE)
                      page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                      val grayBmp = toGrayscaleBitmap(bmp)
                      bmp.recycle()
                      val bos = ByteArrayOutputStream()
                      grayBmp.compress(Bitmap.CompressFormat.JPEG, preset.jpegQuality, bos)
                      grayBmp.recycle()

                      val pdPage = PDPage(PDRectangle(page.width.toFloat(), page.height.toFloat()))
                      grayDoc.addPage(pdPage)
                      val pdImg = JPEGFactory.createFromByteArray(grayDoc, bos.toByteArray())
                      PDPageContentStream(grayDoc, pdPage).use { cs ->
                        cs.drawImage(pdImg, 0f, 0f, page.width.toFloat(), page.height.toFloat())
                      }
                    }
                  }
                }
              }
              grayDoc.save(stagedFile)
            }
          } else {
            // Re-compress embedded raster images inside existing PDF structure without destroying vector text
            for (i in 0 until pdDoc.numberOfPages) {
              val resources = pdDoc.getPage(i).resources ?: continue
              for (name in resources.xObjectNames) {
                val xObj = runCatching { resources.getXObject(name) }.getOrNull()
                if (xObj is PDImageXObject) {
                  val bmp = runCatching { xObj.image }.getOrNull() ?: continue
                  val resized = downscaleIfNeeded(bmp, preset.maxImageDimension)
                  val bos = ByteArrayOutputStream()
                  resized.compress(Bitmap.CompressFormat.JPEG, preset.jpegQuality, bos)
                  if (resized !== bmp) resized.recycle()
                  bmp.recycle()
                  val replacement = JPEGFactory.createFromByteArray(pdDoc, bos.toByteArray())
                  resources.put(name, replacement)
                }
              }
            }
            pdDoc.save(stagedFile)
          }
        }

        CompressionPreviewResult(
          stagedFile = stagedFile,
          originalBytes = src.length(),
          resultingBytes = stagedFile.length(),
          pageCount = doc.pageCount,
        )
      }
    }

  suspend fun commitCompressedPdf(
    preview: CompressionPreviewResult,
    sourceDoc: PdfDocumentItem,
    outputTitle: String,
    overwriteOriginal: Boolean,
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(preview.stagedFile.exists()) { "Staged compressed file expired." }
        val destFile =
          if (overwriteOriginal) {
            val orig = File(sourceDoc.filePath)
            preview.stagedFile.copyTo(orig, overwrite = true)
            preview.stagedFile.delete()
            orig
          } else {
            val out = storage.allocateOutputFile(outputTitle, sourceDoc.folderName, "pdf")
            preview.stagedFile.copyTo(out, overwrite = true)
            preview.stagedFile.delete()
            out
          }
        storage.registerLocalPdfFile(
          file = destFile,
          title = destFile.nameWithoutExtension,
          folderName = sourceDoc.folderName,
        )
      }
    }

  suspend fun ocrBitmap(bitmap: Bitmap): String =
    withContext(Dispatchers.IO) {
      runCatching {
        val image = InputImage.fromBitmap(bitmap, 0)
        textRecognizer.process(image).await().text
      }.getOrDefault("")
    }

  suspend fun createSearchablePdfWithOcr(
    doc: PdfDocumentItem,
    outputTitle: String,
    onProgress: (Int, Int) -> Unit = { _, _ -> },
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
          PdfRenderer(pfd).use { renderer ->
            val total = renderer.pageCount
            PDDocument().use { outDoc ->
              val font = PDType1Font.HELVETICA
              for (i in 0 until total) {
                onProgress(i + 1, total)
                renderer.openPage(i).use { page ->
                  val renderW = (page.width * 2f).toInt().coerceIn(900, 1800)
                  val renderH = (page.height * 2f).toInt().coerceIn(900, 2600)
                  val bmp = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                  Canvas(bmp).drawColor(Color.WHITE)
                  page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                  val recognized =
                    runCatching {
                      textRecognizer.process(InputImage.fromBitmap(bmp, 0)).await()
                    }.getOrNull()

                  val bos = ByteArrayOutputStream()
                  bmp.compress(Bitmap.CompressFormat.JPEG, 88, bos)
                  bmp.recycle()

                  val pageW = page.width.toFloat()
                  val pageH = page.height.toFloat()
                  val pdPage = PDPage(PDRectangle(pageW, pageH))
                  outDoc.addPage(pdPage)
                  val pdImg = JPEGFactory.createFromByteArray(outDoc, bos.toByteArray())

                  PDPageContentStream(outDoc, pdPage).use { cs ->
                    cs.drawImage(pdImg, 0f, 0f, pageW, pageH)
                    // Embed invisible searchable OCR text layer aligned to recognized lines
                    recognized?.textBlocks?.forEach { block ->
                      block.lines.forEach { line ->
                        val box = line.boundingBox ?: return@forEach
                        val safe = line.text.filter { it.code in 32..126 }.trim()
                        if (safe.isEmpty()) return@forEach
                        val pdfX = (box.left.toFloat() / renderW) * pageW
                        val pdfY = (1f - (box.bottom.toFloat() / renderH)) * pageH
                        val boxHeightPt = ((box.height().toFloat() / renderH) * pageH).coerceIn(6f, 36f)
                        cs.beginText()
                        cs.setRenderingMode(RenderingMode.NEITHER)
                        cs.setFont(font, boxHeightPt * 0.85f)
                        cs.newLineAtOffset(pdfX, pdfY)
                        cs.showText(safe)
                        cs.endText()
                      }
                    }
                  }
                }
              }
              outDoc.save(outFile)
            }
          }
        }
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = doc.folderName)
      }
    }

  suspend fun createSearchablePdfFromBitmaps(
    bitmaps: List<Bitmap>,
    outputTitle: String,
    runOcr: Boolean,
    folderName: String = "Scans",
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(bitmaps.isNotEmpty()) { "Capture at least one scan page." }
        val outFile = storage.allocateOutputFile(outputTitle, folderName, "pdf")
        PDDocument().use { outDoc ->
          val font = PDType1Font.HELVETICA
          bitmaps.forEach { bmp ->
            val pageW = 595f
            val pageH = (595f * (bmp.height.toFloat() / bmp.width.coerceAtLeast(1))).coerceIn(320f, 1200f)
            val pdPage = PDPage(PDRectangle(pageW, pageH))
            outDoc.addPage(pdPage)

            val recognized =
              if (runOcr) {
                runCatching { textRecognizer.process(InputImage.fromBitmap(bmp, 0)).await() }.getOrNull()
              } else null

            val bos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 88, bos)
            val pdImg = JPEGFactory.createFromByteArray(outDoc, bos.toByteArray())

            PDPageContentStream(outDoc, pdPage).use { cs ->
              cs.drawImage(pdImg, 0f, 0f, pageW, pageH)
              recognized?.textBlocks?.forEach { block ->
                block.lines.forEach { line ->
                  val box = line.boundingBox ?: return@forEach
                  val safe = line.text.filter { it.code in 32..126 }.trim()
                  if (safe.isEmpty()) return@forEach
                  val pdfX = (box.left.toFloat() / bmp.width) * pageW
                  val pdfY = (1f - (box.bottom.toFloat() / bmp.height)) * pageH
                  val boxHeightPt = ((box.height().toFloat() / bmp.height) * pageH).coerceIn(6f, 32f)
                  cs.beginText()
                  cs.setRenderingMode(RenderingMode.NEITHER)
                  cs.setFont(font, boxHeightPt * 0.85f)
                  cs.newLineAtOffset(pdfX, pdfY)
                  cs.showText(safe)
                  cs.endText()
                }
              }
            }
          }
          outDoc.save(outFile)
        }
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = folderName)
      }
    }

  private fun decodeScaledBitmap(uri: Uri, maxDim: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
      sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return context.contentResolver.openInputStream(uri)?.use {
      BitmapFactory.decodeStream(it, null, opts)
    }
  }

  private fun downscaleIfNeeded(bmp: Bitmap, maxDim: Int): Bitmap {
    if (bmp.width <= maxDim && bmp.height <= maxDim) return bmp
    val ratio = min(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height)
    return Bitmap.createScaledBitmap(
      bmp,
      (bmp.width * ratio).toInt().coerceAtLeast(1),
      (bmp.height * ratio).toInt().coerceAtLeast(1),
      true,
    )
  }

  private fun toGrayscaleBitmap(src: Bitmap): Bitmap {
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val paint =
      Paint().apply {
        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
      }
    canvas.drawBitmap(src, 0f, 0f, paint)
    return out
  }

  private fun resolvePageRect(
    pageSize: PdfPageSize,
    orientation: PageOrientation,
    imgW: Float,
    imgH: Float,
  ): PDRectangle {
    if (pageSize == PdfPageSize.FIT_IMAGE) {
      val maxPt = 842f
      val scale = min(maxPt / imgW, maxPt / imgH).coerceAtMost(1f)
      return PDRectangle((imgW * scale).coerceAtLeast(200f), (imgH * scale).coerceAtLeast(200f))
    }
    val baseW = pageSize.widthPt
    val baseH = pageSize.heightPt
    val useLandscape =
      when (orientation) {
        PageOrientation.LANDSCAPE -> true
        PageOrientation.PORTRAIT -> false
        PageOrientation.AUTO -> imgW > imgH
      }
    return if (useLandscape) PDRectangle(baseH, baseW) else PDRectangle(baseW, baseH)
  }

  private fun wrapPlainText(
    text: String,
    font: PDType1Font,
    fontSize: Float,
    maxWidth: Float,
  ): List<String> {
    val out = mutableListOf<String>()
    val clean =
      buildString {
        for (c in text) {
          append(if (c.code in 32..126 || c == '\n') c else ' ')
        }
      }
    clean.split("\n").forEach { para ->
      if (para.isBlank()) {
        out.add("")
      } else {
        var current = ""
        para.split(" ").forEach { word ->
          val candidate = if (current.isEmpty()) word else "$current $word"
          val w = runCatching { font.getStringWidth(candidate) / 1000f * fontSize }.getOrDefault(0f)
          if (w <= maxWidth || current.isEmpty()) {
            current = candidate
          } else {
            out.add(current)
            current = word
          }
        }
        if (current.isNotEmpty()) out.add(current)
      }
    }
    return out
  }

  private fun parseDocxDocumentXml(xml: String): String {
    val factory = XmlPullParserFactory.newInstance()
    val parser = factory.newPullParser()
    parser.setInput(xml.reader())
    val out = StringBuilder()
    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT) {
      when (event) {
        XmlPullParser.TEXT -> out.append(parser.text)
        XmlPullParser.END_TAG -> {
          if (parser.name == "p" || parser.name == "w:p") out.append("\n")
        }
      }
      event = parser.next()
    }
    return out.toString()
  }

  private fun writeMinimalDocx(outFile: File, paragraphs: List<String>) {
    val escapedParagraphs =
      paragraphs.joinToString("\n") { para ->
        val esc =
          para
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
        "<w:p><w:r><w:t xml:space=\"preserve\">$esc</w:t></w:r></w:p>"
      }

    val contentTypes =
      """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

    val rels =
      """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

    val documentXml =
      """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    $escapedParagraphs
    <w:sectPr/>
  </w:body>
</w:document>"""

    ZipOutputStream(FileOutputStream(outFile)).use { zos ->
      zos.putNextEntry(ZipEntry("[Content_Types].xml"))
      zos.write(contentTypes.toByteArray(Charsets.UTF_8))
      zos.closeEntry()

      zos.putNextEntry(ZipEntry("_rels/.rels"))
      zos.write(rels.toByteArray(Charsets.UTF_8))
      zos.closeEntry()

      zos.putNextEntry(ZipEntry("word/document.xml"))
      zos.write(documentXml.toByteArray(Charsets.UTF_8))
      zos.closeEntry()
    }
  }
}
