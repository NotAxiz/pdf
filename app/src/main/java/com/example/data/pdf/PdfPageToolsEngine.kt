package com.example.data.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.domain.model.PdfDocumentItem
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.multipdf.Splitter
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.util.Matrix
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PageCompareDiff(
  val pageNumber: Int,
  val doc1Chars: Int,
  val doc2Chars: Int,
  val identical: Boolean,
  val summary: String,
)

data class PdfComparisonResult(
  val doc1Pages: Int,
  val doc2Pages: Int,
  val pageDiffs: List<PageCompareDiff>,
)

@Singleton
class PdfPageToolsEngine @Inject constructor(
  private val storage: PdfWorkspaceStorage,
) {
  suspend fun mergePdfs(
    docs: List<PdfDocumentItem>,
    outputTitle: String,
    folderName: String = "Workspace",
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(docs.size >= 2) { "Select at least 2 PDF files to merge." }
        val outFile = storage.allocateOutputFile(outputTitle, folderName, "pdf")
        val merger = PDFMergerUtility()
        merger.destinationFileName = outFile.absolutePath
        docs.forEach { doc ->
          val file = File(doc.filePath)
          require(file.exists()) { "Missing file: ${doc.title}" }
          merger.addSource(file)
        }
        merger.mergeDocuments(MemoryUsageSetting.setupTempFileOnly())
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = folderName)
      }
    }

  suspend fun splitPdfByRange(
    doc: PdfDocumentItem,
    startPageOneBased: Int,
    endPageOneBased: Int,
    outputTitle: String,
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
          val total = pdDoc.numberOfPages
          val start = startPageOneBased.coerceIn(1, total)
          val end = endPageOneBased.coerceIn(start, total)
          val splitter =
            Splitter().apply {
              setStartPage(start)
              setEndPage(end)
              setSplitAtPage(end - start + 1)
            }
          val parts = splitter.split(pdDoc)
          require(parts.isNotEmpty()) { "No pages matched range $start-$end." }
          parts.first().use { part -> part.save(outFile) }
          parts.drop(1).forEach { it.close() }
        }
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = doc.folderName)
      }
    }

  suspend fun splitPdfEveryNPages(
    doc: PdfDocumentItem,
    chunkSize: Int,
  ): Result<List<PdfDocumentItem>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val results = mutableListOf<PdfDocumentItem>()
        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
          val splitter = Splitter().apply { setSplitAtPage(chunkSize.coerceAtLeast(1)) }
          val parts = splitter.split(pdDoc)
          parts.forEachIndexed { idx, partDoc ->
            partDoc.use { p ->
              val outFile =
                storage.allocateOutputFile("${doc.title}_part${idx + 1}", doc.folderName, "pdf")
              p.save(outFile)
              results.add(
                storage.registerLocalPdfFile(
                  outFile,
                  outFile.nameWithoutExtension,
                  folderName = doc.folderName,
                )
              )
            }
          }
        }
        results
      }
    }

  suspend fun extractPages(
    doc: PdfDocumentItem,
    zeroBasedPages: List<Int>,
    outputTitle: String,
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(zeroBasedPages.isNotEmpty()) { "Select at least one page to extract." }
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { srcDoc ->
          PDDocument().use { newDoc ->
            zeroBasedPages.distinct().sorted().forEach { idx ->
              if (idx in 0 until srcDoc.numberOfPages) {
                newDoc.importPage(srcDoc.getPage(idx))
              }
            }
            newDoc.save(outFile)
          }
        }
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = doc.folderName)
      }
    }

  suspend fun rotatePages(
    doc: PdfDocumentItem,
    degreesDelta: Int,
    targetZeroBasedPages: Set<Int>?,
    outputTitle: String,
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
          for (i in 0 until pdDoc.numberOfPages) {
            if (targetZeroBasedPages == null || i in targetZeroBasedPages) {
              val page = pdDoc.getPage(i)
              page.rotation = ((page.rotation + degreesDelta) % 360 + 360) % 360
            }
          }
          pdDoc.save(outFile)
        }
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = doc.folderName)
      }
    }

  suspend fun cropPages(
    doc: PdfDocumentItem,
    leftRatio: Float,
    topRatio: Float,
    rightRatio: Float,
    bottomRatio: Float,
    outputTitle: String,
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
          for (i in 0 until pdDoc.numberOfPages) {
            val page = pdDoc.getPage(i)
            val orig = page.cropBox ?: page.mediaBox
            val newL = orig.lowerLeftX + orig.width * leftRatio.coerceIn(0f, 0.4f)
            val newB = orig.lowerLeftY + orig.height * bottomRatio.coerceIn(0f, 0.4f)
            val newR = orig.upperRightX - orig.width * rightRatio.coerceIn(0f, 0.4f)
            val newT = orig.upperRightY - orig.height * topRatio.coerceIn(0f, 0.4f)
            if (newR - newL > 40f && newT - newB > 40f) {
              page.cropBox = PDRectangle(newL, newB, newR - newL, newT - newB)
            }
          }
          pdDoc.save(outFile)
        }
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = doc.folderName)
      }
    }

  /**
   * Applies an organized page plan: each entry is Pair(originalZeroBasedIndex or -1 for blank page, rotationDegrees).
   */
  suspend fun applyPageOrganization(
    doc: PdfDocumentItem,
    plan: List<Pair<Int, Int>>,
    replaceFromOtherPdf: Map<Int, Pair<File, Int>> = emptyMap(),
    outputTitle: String,
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        require(plan.isNotEmpty()) { "Document must keep at least 1 page." }
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        val externalDocs = mutableMapOf<File, PDDocument>()
        try {
          PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { srcDoc ->
            PDDocument().use { outDoc ->
              plan.forEachIndexed { position, (origIdx, rot) ->
                val replacement = replaceFromOtherPdf[position]
                if (replacement != null) {
                  val extDoc =
                    externalDocs.getOrPut(replacement.first) {
                      PDDocument.load(replacement.first, MemoryUsageSetting.setupTempFileOnly())
                    }
                  val extIdx = replacement.second.coerceIn(0, extDoc.numberOfPages - 1)
                  val imported = outDoc.importPage(extDoc.getPage(extIdx))
                  imported.rotation = rot
                } else if (origIdx < 0) {
                  val blank = PDPage(PDRectangle.A4)
                  blank.rotation = rot
                  outDoc.addPage(blank)
                } else if (origIdx in 0 until srcDoc.numberOfPages) {
                  val imported = outDoc.importPage(srcDoc.getPage(origIdx))
                  imported.rotation = rot
                }
              }
              outDoc.save(outFile)
            }
          }
        } finally {
          externalDocs.values.forEach { runCatching { it.close() } }
        }
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = doc.folderName)
      }
    }

  suspend fun addWatermark(
    doc: PdfDocumentItem,
    watermarkText: String,
    opacity: Float = 0.22f,
    fontSize: Float = 52f,
    outputTitle: String,
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val cleanText = watermarkText.trim().filter { it.code in 32..126 }
        require(cleanText.isNotEmpty()) { "Watermark text cannot be empty." }
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
          val font = PDType1Font.HELVETICA_BOLD
          for (i in 0 until pdDoc.numberOfPages) {
            val page = pdDoc.getPage(i)
            val box = page.cropBox ?: page.mediaBox
            val cx = box.lowerLeftX + box.width / 2f
            val cy = box.lowerLeftY + box.height / 2f
            val textW = font.getStringWidth(cleanText) / 1000f * fontSize
            PDPageContentStream(pdDoc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
              cs.beginMarkedContent(com.tom_roush.pdfbox.cos.COSName.getPDFName("FolioWatermark"))
              val gs = PDExtendedGraphicsState().apply { nonStrokingAlphaConstant = opacity.coerceIn(0.05f, 0.85f) }
              cs.setGraphicsStateParameters(gs)
              cs.setNonStrokingColor(120, 128, 140)
              cs.beginText()
              cs.setFont(font, fontSize)
              val rad = Math.toRadians(38.0)
              val tx = cx - (textW / 2f) * kotlin.math.cos(rad).toFloat()
              val ty = cy - (textW / 2f) * kotlin.math.sin(rad).toFloat()
              cs.setTextMatrix(Matrix.getRotateInstance(rad, tx, ty))
              cs.showText(cleanText)
              cs.endText()
              cs.endMarkedContent()
            }
          }
          pdDoc.save(outFile)
        }
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = doc.folderName)
      }
    }

  suspend fun removeSupportedWatermarks(
    doc: PdfDocumentItem,
    outputTitle: String,
  ): Result<Pair<PdfDocumentItem, Int>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        var removedCount = 0
        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
          for (i in 0 until pdDoc.numberOfPages) {
            val page = pdDoc.getPage(i)
            val contents = page.contentStreams
            val streamsList = mutableListOf<com.tom_roush.pdfbox.pdmodel.common.PDStream>()
            while (contents.hasNext()) {
              val stream = contents.next()
              val raw = stream.toByteArray().toString(Charsets.ISO_8859_1)
              if (raw.contains("FolioWatermark") || raw.contains("/Artifact") && raw.contains("Watermark")) {
                removedCount++
              } else {
                streamsList.add(stream)
              }
            }
            if (removedCount > 0) {
              page.setContents(streamsList)
            }
          }
          pdDoc.save(outFile)
        }
        val item = storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = doc.folderName)
        item to removedCount
      }
    }

  suspend fun addPageNumbersAndHeaders(
    doc: PdfDocumentItem,
    includePageNumbers: Boolean,
    headerText: String,
    footerText: String,
    outputTitle: String,
  ): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
          val total = pdDoc.numberOfPages
          val font = PDType1Font.HELVETICA
          for (i in 0 until total) {
            val page = pdDoc.getPage(i)
            val box = page.cropBox ?: page.mediaBox
            PDPageContentStream(pdDoc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
              cs.setNonStrokingColor(70, 78, 88)
              if (headerText.isNotBlank()) {
                val safe = headerText.filter { it.code in 32..126 }
                cs.beginText()
                cs.setFont(font, 10f)
                cs.newLineAtOffset(box.lowerLeftX + 36f, box.upperRightY - 26f)
                cs.showText(safe)
                cs.endText()
              }
              val combinedFooter =
                buildString {
                  if (footerText.isNotBlank()) append(footerText.filter { it.code in 32..126 })
                  if (includePageNumbers) {
                    if (isNotEmpty()) append("   |   ")
                    append("Page ${i + 1} of $total")
                  }
                }
              if (combinedFooter.isNotEmpty()) {
                val w = font.getStringWidth(combinedFooter) / 1000f * 10f
                cs.beginText()
                cs.setFont(font, 10f)
                cs.newLineAtOffset(box.lowerLeftX + (box.width - w) / 2f, box.lowerLeftY + 22f)
                cs.showText(combinedFooter)
                cs.endText()
              }
            }
          }
          pdDoc.save(outFile)
        }
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = doc.folderName)
      }
    }

  suspend fun flattenPdf(doc: PdfDocumentItem, outputTitle: String): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
          PdfRenderer(pfd).use { renderer ->
            PDDocument().use { outDoc ->
              for (i in 0 until renderer.pageCount) {
                renderer.openPage(i).use { page ->
                  val targetW = (page.width * 2f).toInt().coerceIn(720, 2000)
                  val targetH = (page.height * 2f).toInt().coerceIn(720, 2800)
                  val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                  Canvas(bmp).drawColor(Color.WHITE)
                  page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                  val imgFile = File(storage.tempRoot, "flat_$i.jpg")
                  FileOutputStream(imgFile).use { fos -> bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos) }
                  bmp.recycle()

                  val pdPage = PDPage(PDRectangle(page.width.toFloat(), page.height.toFloat()))
                  outDoc.addPage(pdPage)
                  val pdImg = JPEGFactory.createFromStream(outDoc, imgFile.inputStream())
                  PDPageContentStream(outDoc, pdPage).use { cs ->
                    cs.drawImage(pdImg, 0f, 0f, page.width.toFloat(), page.height.toFloat())
                  }
                  imgFile.delete()
                }
              }
              outDoc.save(outFile)
            }
          }
        }
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = doc.folderName)
      }
    }

  suspend fun repairPdf(doc: PdfDocumentItem, outputTitle: String): Result<PdfDocumentItem> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val outFile = storage.allocateOutputFile(outputTitle, doc.folderName, "pdf")
        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
          pdDoc.save(outFile)
        }
        storage.registerLocalPdfFile(outFile, outFile.nameWithoutExtension, folderName = doc.folderName)
      }
    }

  suspend fun extractImages(doc: PdfDocumentItem): Result<List<File>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val outDir = File(storage.exportsRoot, "${doc.title}_images").apply { mkdirs() }
        val saved = mutableListOf<File>()
        PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
          var imgCounter = 1
          for (i in 0 until pdDoc.numberOfPages) {
            val resources = pdDoc.getPage(i).resources ?: continue
            for (name in resources.xObjectNames) {
              val xObj = runCatching { resources.getXObject(name) }.getOrNull()
              if (xObj is PDImageXObject) {
                val bmp = runCatching { xObj.image }.getOrNull() ?: continue
                val imgFile = File(outDir, "page${i + 1}_img${imgCounter++}.png")
                FileOutputStream(imgFile).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 95, fos) }
                bmp.recycle()
                saved.add(imgFile)
              }
            }
          }
        }
        saved
      }
    }

  suspend fun extractTextToFile(doc: PdfDocumentItem): Result<Pair<File, String>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val src = File(doc.filePath)
        val text =
          PDDocument.load(src, MemoryUsageSetting.setupTempFileOnly()).use { pdDoc ->
            PDFTextStripper().apply { sortByPosition = true }.getText(pdDoc)
          }
        val outFile = File(storage.exportsRoot, "${doc.title}_extracted.txt")
        outFile.writeText(text)
        outFile to text
      }
    }

  suspend fun compareTwoPdfs(doc1: PdfDocumentItem, doc2: PdfDocumentItem): Result<PdfComparisonResult> =
    withContext(Dispatchers.IO) {
      runCatching {
        val f1 = File(doc1.filePath)
        val f2 = File(doc2.filePath)
        PDDocument.load(f1, MemoryUsageSetting.setupTempFileOnly()).use { pd1 ->
          PDDocument.load(f2, MemoryUsageSetting.setupTempFileOnly()).use { pd2 ->
            val maxPages = maxOf(pd1.numberOfPages, pd2.numberOfPages)
            val s1 = PDFTextStripper().apply { sortByPosition = true }
            val s2 = PDFTextStripper().apply { sortByPosition = true }
            val diffs =
              (0 until maxPages).map { idx ->
                val t1 =
                  if (idx < pd1.numberOfPages) {
                    s1.startPage = idx + 1; s1.endPage = idx + 1; s1.getText(pd1).trim()
                  } else ""
                val t2 =
                  if (idx < pd2.numberOfPages) {
                    s2.startPage = idx + 1; s2.endPage = idx + 1; s2.getText(pd2).trim()
                  } else ""
                val same = t1 == t2
                val summary =
                  when {
                    idx >= pd1.numberOfPages -> "Page added in second document (${t2.length} chars)"
                    idx >= pd2.numberOfPages -> "Page removed in second document (${t1.length} chars)"
                    same -> "Identical text content"
                    else -> {
                      val w1 = t1.split(Regex("\\s+")).filter { it.isNotBlank() }.toSet()
                      val w2 = t2.split(Regex("\\s+")).filter { it.isNotBlank() }.toSet()
                      val added = (w2 - w1).take(6).joinToString(", ")
                      val removed = (w1 - w2).take(6).joinToString(", ")
                      buildString {
                        if (added.isNotEmpty()) append("Added words: $added. ")
                        if (removed.isNotEmpty()) append("Removed words: $removed.")
                        if (isEmpty()) append("Formatting/whitespace differences detected.")
                      }
                    }
                  }
                PageCompareDiff(
                  pageNumber = idx + 1,
                  doc1Chars = t1.length,
                  doc2Chars = t2.length,
                  identical = same,
                  summary = summary,
                )
              }
            PdfComparisonResult(pd1.numberOfPages, pd2.numberOfPages, diffs)
          }
        }
      }
    }
}
