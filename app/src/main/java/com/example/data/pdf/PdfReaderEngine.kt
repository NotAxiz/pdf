package com.example.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.util.LruCache
import com.example.domain.model.OutlineNode
import com.example.domain.model.PdfLinkItem
import com.example.domain.model.RenderQuality
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionGoTo
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.destination.PDPageDestination
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.text.PDFTextStripper
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class PdfSearchMatch(
  val pageIndex: Int,
  val snippet: String,
  val matchCountOnPage: Int,
)

data class PdfOpenInfo(
  val pageCount: Int,
  val pageAspectRatios: List<Float>,
  val outline: List<OutlineNode>,
  val links: List<PdfLinkItem>,
  val unlockedTempFile: File? = null,
)

@Singleton
class PdfReaderEngine @Inject constructor(
  @ApplicationContext private val context: Context,
  private val storage: PdfWorkspaceStorage,
) {
  private val renderMutex = Mutex()
  private var activeFile: File? = null
  private var activePfd: ParcelFileDescriptor? = null
  private var activeRenderer: PdfRenderer? = null

  private val bitmapCache =
    object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 1024L / 6L).toInt().coerceIn(24 * 1024, 128 * 1024)) {
      override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }
  private val latestKeyByPage = java.util.concurrent.ConcurrentHashMap<String, String>()

  fun getBestCachedBitmap(
    filePath: String,
    pageIndex: Int,
    isThumbnail: Boolean = false,
  ): Bitmap? {
    val pageKey = "${filePath}_${pageIndex}_$isThumbnail"
    val latest = latestKeyByPage[pageKey] ?: return null
    val bmp = bitmapCache.get(latest)
    return if (bmp != null && !bmp.isRecycled) bmp else null
  }

  suspend fun openDocument(file: File, password: String? = null): Result<PdfOpenInfo> =
    withContext(Dispatchers.IO) {
      runCatching {
        closeDocument()
        var targetFile = file
        var unlockedTemp: File? = null

        // Check if encrypted or password provided
        val loadAttempt =
          try {
            PDDocument.load(file, password.orEmpty(), MemoryUsageSetting.setupTempFileOnly())
          } catch (e: InvalidPasswordException) {
            throw SecurityException("Password required or incorrect password.")
          }

        val outlineNodes = mutableListOf<OutlineNode>()
        val linkItems = mutableListOf<PdfLinkItem>()
        val aspectRatios = mutableListOf<Float>()

        loadAttempt.use { pdDoc ->
          if (pdDoc.isEncrypted) {
            pdDoc.isAllSecurityToBeRemoved = true
            val temp = File(storage.tempRoot, "unlocked_${System.currentTimeMillis()}.pdf")
            pdDoc.save(temp)
            targetFile = temp
            unlockedTemp = temp
          }

          // Extract Table of Contents
          pdDoc.documentCatalog.documentOutline?.let { outline ->
            var item = outline.firstChild
            while (item != null) {
              collectOutline(item, pdDoc, 0, outlineNodes)
              item = item.nextSibling
            }
          }

          // Extract aspect ratios & links
          for (i in 0 until pdDoc.numberOfPages) {
            val page = pdDoc.getPage(i)
            val box = page.cropBox ?: page.mediaBox
            val rotation = page.rotation
            val w = if (rotation == 90 || rotation == 270) box.height else box.width
            val h = if (rotation == 90 || rotation == 270) box.width else box.height
            aspectRatios.add((w / h.coerceAtLeast(1f)).coerceIn(0.35f, 3.0f))

            page.annotations.filterIsInstance<PDAnnotationLink>().forEach { link ->
              when (val action = link.action) {
                is PDActionURI -> {
                  val uriStr = action.uri
                  if (!uriStr.isNullOrBlank()) {
                    linkItems.add(
                      PdfLinkItem(pageIndex = i, label = uriStr, url = uriStr, targetPage = null)
                    )
                  }
                }
                is PDActionGoTo -> {
                  val dest = action.destination
                  if (dest is PDPageDestination) {
                    val destPage = dest.retrievePageNumber()
                    if (destPage >= 0) {
                      linkItems.add(
                        PdfLinkItem(
                          pageIndex = i,
                          label = "Go to page ${destPage + 1}",
                          url = null,
                          targetPage = destPage,
                        )
                      )
                    }
                  }
                }
              }
            }
          }
        }

        renderMutex.withLock {
          val pfd = ParcelFileDescriptor.open(targetFile, ParcelFileDescriptor.MODE_READ_ONLY)
          val renderer = PdfRenderer(pfd)
          activeFile = targetFile
          activePfd = pfd
          activeRenderer = renderer
          PdfOpenInfo(
            pageCount = renderer.pageCount,
            pageAspectRatios = aspectRatios.ifEmpty { List(renderer.pageCount) { 0.707f } },
            outline = outlineNodes,
            links = linkItems,
            unlockedTempFile = unlockedTemp,
          )
        }
      }
    }

  suspend fun renderPage(
    filePath: String,
    pageIndex: Int,
    widthPx: Int,
    quality: RenderQuality,
    isThumbnail: Boolean = false,
  ): Bitmap? =
    withContext(Dispatchers.IO) {
      val maxForQuality =
        when {
          isThumbnail -> 280
          quality == RenderQuality.BALANCED -> 1440
          quality == RenderQuality.HIGH -> 1840
          else -> 2160
        }
      val targetW = widthPx.coerceIn(if (isThumbnail) 120 else 480, maxForQuality)
      // Bucket to nearest 64px so minor layout variations share cache entries
      val bucketedW = if (isThumbnail) targetW else ((targetW + 32) / 64) * 64
      val cacheKey = "${filePath}_${pageIndex}_${bucketedW}_$isThumbnail"
      bitmapCache.get(cacheKey)?.let { cached ->
        if (!cached.isRecycled) return@withContext cached
      }

      renderMutex.withLock {
        // Re-check after acquiring mutex in case another coroutine just rendered it
        bitmapCache.get(cacheKey)?.let { cached ->
          if (!cached.isRecycled) return@withLock cached
        }
        val renderer = activeRenderer ?: return@withLock null
        if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withLock null
        runCatching {
          renderer.openPage(pageIndex).use { page ->
            val aspect = page.height.toFloat() / page.width.coerceAtLeast(1)
            val targetH = (bucketedW * aspect).toInt().coerceIn(120, 3200)
            val bmp = Bitmap.createBitmap(bucketedW, targetH, Bitmap.Config.ARGB_8888)
            Canvas(bmp).drawColor(Color.WHITE)
            page.render(
              bmp,
              null,
              null,
              PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY,
            )
            bitmapCache.put(cacheKey, bmp)
            val pageKey = "${filePath}_${pageIndex}_$isThumbnail"
            val prev = latestKeyByPage[pageKey]?.let { bitmapCache.get(it) }
            if (prev == null || prev.isRecycled || bmp.width >= prev.width) {
              latestKeyByPage[pageKey] = cacheKey
            }
            bmp
          }
        }.getOrNull()
      }
    }

  suspend fun extractPageText(file: File, pageIndex: Int, password: String? = null): String =
    withContext(Dispatchers.IO) {
      runCatching {
        PDDocument.load(file, password.orEmpty(), MemoryUsageSetting.setupTempFileOnly()).use { doc ->
          if (pageIndex !in 0 until doc.numberOfPages) return@use ""
          PDFTextStripper().apply {
            startPage = pageIndex + 1
            endPage = pageIndex + 1
            sortByPosition = true
          }.getText(doc).trim()
        }
      }.getOrDefault("")
    }

  suspend fun extractAllPagesText(
    file: File,
    password: String? = null,
    maxPages: Int = 60,
  ): List<Pair<Int, String>> =
    withContext(Dispatchers.IO) {
      runCatching {
        PDDocument.load(file, password.orEmpty(), MemoryUsageSetting.setupTempFileOnly()).use { doc ->
          val total = doc.numberOfPages.coerceAtMost(maxPages)
          val stripper = PDFTextStripper().apply { sortByPosition = true }
          (0 until total).map { idx ->
            stripper.startPage = idx + 1
            stripper.endPage = idx + 1
            idx to stripper.getText(doc).trim()
          }
        }
      }.getOrDefault(emptyList())
    }

  suspend fun searchInDocument(
    file: File,
    query: String,
    password: String? = null,
  ): List<PdfSearchMatch> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      if (trimmed.isEmpty()) return@withContext emptyList()
      runCatching {
        PDDocument.load(file, password.orEmpty(), MemoryUsageSetting.setupTempFileOnly()).use { doc ->
          val stripper = PDFTextStripper().apply { sortByPosition = true }
          val matches = mutableListOf<PdfSearchMatch>()
          for (i in 0 until doc.numberOfPages) {
            stripper.startPage = i + 1
            stripper.endPage = i + 1
            val pageText = stripper.getText(doc)
            val lower = pageText.lowercase()
            val needle = trimmed.lowercase()
            var count = 0
            var firstIdx = -1
            var cursor = 0
            while (true) {
              val found = lower.indexOf(needle, cursor)
              if (found < 0) break
              if (firstIdx < 0) firstIdx = found
              count++
              cursor = found + needle.length
            }
            if (count > 0) {
              val start = (firstIdx - 40).coerceAtLeast(0)
              val end = (firstIdx + needle.length + 70).coerceAtMost(pageText.length)
              val snippet =
                pageText
                  .substring(start, end)
                  .replace(Regex("\\s+"), " ")
                  .trim()
              matches.add(PdfSearchMatch(pageIndex = i, snippet = snippet, matchCountOnPage = count))
            }
          }
          matches
        }
      }.getOrDefault(emptyList())
    }

  suspend fun closeDocument() {
    renderMutex.withLock {
      runCatching { activeRenderer?.close() }
      runCatching { activePfd?.close() }
      activeRenderer = null
      activePfd = null
      activeFile = null
      bitmapCache.evictAll()
    }
  }

  fun clearMemoryCache() {
    bitmapCache.evictAll()
  }

  fun printPdfFile(activityContext: Context, file: File, jobName: String) {
    val printManager = activityContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val adapter =
      object : PrintDocumentAdapter() {
        override fun onLayout(
          oldAttributes: PrintAttributes?,
          newAttributes: PrintAttributes?,
          cancellationSignal: CancellationSignal?,
          callback: LayoutResultCallback?,
          extras: Bundle?,
        ) {
          if (cancellationSignal?.isCanceled == true) {
            callback?.onLayoutCancelled()
            return
          }
          val info =
            PrintDocumentInfo.Builder(jobName.ifBlank { "document.pdf" })
              .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
              .build()
          callback?.onLayoutFinished(info, true)
        }

        override fun onWrite(
          pages: Array<out PageRange>?,
          destination: ParcelFileDescriptor?,
          cancellationSignal: CancellationSignal?,
          callback: WriteResultCallback?,
        ) {
          if (cancellationSignal?.isCanceled == true) {
            callback?.onWriteCancelled()
            return
          }
          try {
            file.inputStream().use { input ->
              FileOutputStream(destination?.fileDescriptor).use { output ->
                input.copyTo(output)
              }
            }
            callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
          } catch (e: Exception) {
            callback?.onWriteFailed(e.localizedMessage)
          }
        }
      }
    printManager.print(jobName, adapter, PrintAttributes.Builder().build())
  }

  private fun collectOutline(
    item: PDOutlineItem,
    doc: PDDocument,
    level: Int,
    out: MutableList<OutlineNode>,
  ) {
    val destPage = runCatching { item.findDestinationPage(doc) }.getOrNull()
    val pageIdx = if (destPage != null) doc.pages.indexOf(destPage).coerceAtLeast(0) else 0
    val title = item.title?.trim()
    if (!title.isNullOrEmpty()) {
      out.add(OutlineNode(title = title, pageIndex = pageIdx, level = level))
    }
    var child = item.firstChild
    while (child != null && level < 4) {
      collectOutline(child, doc, level + 1, out)
      child = child.nextSibling
    }
  }
}
