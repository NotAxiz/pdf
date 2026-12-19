package com.example.data.pdf

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class CachedDevicePdf(
  val uriString: String,
  val filePath: String?,
  val title: String,
  val displayName: String,
  val folderName: String,
  val sizeBytes: Long,
  val modifiedAtMs: Long,
  val relativePath: String,
)

data class DevicePdfIndex(
  val lastScanTimeMs: Long = 0L,
  val hasCompletedFullScan: Boolean = false,
  val entries: List<CachedDevicePdf> = emptyList(),
  val folderMtimes: Map<String, Long> = emptyMap(),
)

/**
 * Persistent cache & incremental scanner for device-wide PDFs.
 * Avoids rescanning the entire storage tree on every open by persisting discovered PDFs
 * and folder modification timestamps, updating only when MediaStore reports new/changed
 * PDFs or when a watched directory's lastModified timestamp changes.
 */
@Singleton
class DevicePdfCacheRepository @Inject constructor(
  @ApplicationContext private val context: Context,
) {
  private val cacheFile: File
    get() = File(context.filesDir, "device_pdf_index.json")

  private val skippedDirNames =
    setOf("data", "obb", ".thumbnails", ".cache", ".trash", "lost.dir", "cache")

  fun hasAllFilesAccess(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      Environment.isExternalStorageManager()
    } else {
      ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
        PackageManager.PERMISSION_GRANTED
    }
  }

  suspend fun loadCached(): DevicePdfIndex =
    withContext(Dispatchers.IO) {
      val file = cacheFile
      if (!file.exists()) return@withContext DevicePdfIndex()
      runCatching {
        val root = JSONObject(file.readText())
        val lastScan = root.optLong("lastScanTimeMs", 0L)
        val fullDone = root.optBoolean("hasCompletedFullScan", false)
        val entriesArr = root.optJSONArray("entries") ?: JSONArray()
        val entries = ArrayList<CachedDevicePdf>(entriesArr.length())
        for (i in 0 until entriesArr.length()) {
          val obj = entriesArr.optJSONObject(i) ?: continue
          val uriStr = obj.optString("uriString")
          val displayName = obj.optString("displayName")
          if (uriStr.isBlank() || displayName.isBlank()) continue
          entries.add(
            CachedDevicePdf(
              uriString = uriStr,
              filePath = obj.optString("filePath").takeIf { it.isNotBlank() },
              title = obj.optString("title", displayName.substringBeforeLast('.')),
              displayName = displayName,
              folderName = obj.optString("folderName", "Device"),
              sizeBytes = obj.optLong("sizeBytes", 0L),
              modifiedAtMs = obj.optLong("modifiedAtMs", 0L),
              relativePath = obj.optString("relativePath", ""),
            )
          )
        }
        val mtimesObj = root.optJSONObject("folderMtimes") ?: JSONObject()
        val mtimes = mutableMapOf<String, Long>()
        val keys = mtimesObj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          mtimes[k] = mtimesObj.optLong(k, 0L)
        }
        DevicePdfIndex(
          lastScanTimeMs = lastScan,
          hasCompletedFullScan = fullDone,
          entries = entries,
          folderMtimes = mtimes,
        )
      }.getOrDefault(DevicePdfIndex())
    }

  suspend fun saveIndex(index: DevicePdfIndex) =
    withContext(Dispatchers.IO) {
      runCatching {
        val root = JSONObject()
        root.put("lastScanTimeMs", index.lastScanTimeMs)
        root.put("hasCompletedFullScan", index.hasCompletedFullScan)
        val arr = JSONArray()
        index.entries.forEach { e ->
          val obj = JSONObject()
          obj.put("uriString", e.uriString)
          obj.put("filePath", e.filePath ?: "")
          obj.put("title", e.title)
          obj.put("displayName", e.displayName)
          obj.put("folderName", e.folderName)
          obj.put("sizeBytes", e.sizeBytes)
          obj.put("modifiedAtMs", e.modifiedAtMs)
          obj.put("relativePath", e.relativePath)
          arr.put(obj)
        }
        root.put("entries", arr)
        val mtimesObj = JSONObject()
        index.folderMtimes.forEach { (k, v) -> mtimesObj.put(k, v) }
        root.put("folderMtimes", mtimesObj)

        val tmp = File(context.filesDir, "device_pdf_index.tmp")
        tmp.writeText(root.toString())
        tmp.renameTo(cacheFile)
      }
    }

  suspend fun performFullScan(showHidden: Boolean = false): DevicePdfIndex =
    withContext(Dispatchers.IO) {
      val nowMs = System.currentTimeMillis()
      val byKey = LinkedHashMap<String, CachedDevicePdf>()
      val folderMtimes = LinkedHashMap<String, Long>()
      val allAccess = hasAllFilesAccess()

      if (allAccess) {
        val root = Environment.getExternalStorageDirectory()
        val rootPath = root.absolutePath.trimEnd('/')
        walkDirectoryForPdfs(
          dir = root,
          rootPath = rootPath,
          showHidden = showHidden,
          depth = 0,
          out = byKey,
          folderMtimes = folderMtimes,
        )
      }

      // Merge MediaStore entries (covers SD/scoped paths when without full access)
      queryMediaStore(sinceSec = 0L).forEach { entry ->
        val key = dedupeKey(entry)
        byKey.putIfAbsent(key, entry)
      }

      val index =
        DevicePdfIndex(
          lastScanTimeMs = nowMs,
          hasCompletedFullScan = allAccess,
          entries = byKey.values.sortedByDescending { it.modifiedAtMs },
          folderMtimes = folderMtimes,
        )
      saveIndex(index)
      index
    }

  /**
   * Incremental update: never walks the whole storage from scratch!
   * - If no full scan has ever been done and All Files Access is granted, runs once.
   * - Otherwise checks only MediaStore changes since lastScanTimeMs, prunes deleted files
   *   from the cached list, and re-lists only folders whose lastModified() actually changed.
   */
  suspend fun syncIncremental(
    current: DevicePdfIndex,
    showHidden: Boolean = false,
  ): Pair<DevicePdfIndex, Boolean> =
    withContext(Dispatchers.IO) {
      val allAccess = hasAllFilesAccess()
      if ((allAccess && !current.hasCompletedFullScan) || current.lastScanTimeMs == 0L) {
        return@withContext performFullScan(showHidden) to true
      }

      var changed = false
      val byKey = LinkedHashMap<String, CachedDevicePdf>()
      val updatedMtimes = current.folderMtimes.toMutableMap()

      // 1. Keep only existing entries (fast single stat check on cached files only)
      current.entries.forEach { e ->
        val fp = e.filePath
        if (fp != null && !File(fp).exists()) {
          changed = true
        } else {
          byKey[dedupeKey(e)] = e
        }
      }

      // 2. Delta query MediaStore for new or modified PDFs since last sync (5s overlap safety)
      val sinceSec = ((current.lastScanTimeMs / 1000L) - 5L).coerceAtLeast(0L)
      val deltas = queryMediaStore(sinceSec = sinceSec)
      deltas.forEach { e ->
        val k = dedupeKey(e)
        val prev = byKey[k]
        if (prev == null || prev.modifiedAtMs != e.modifiedAtMs || prev.sizeBytes != e.sizeBytes) {
          byKey[k] = e
          changed = true
        }
      }

      // 3. When All Files Access is enabled, check only known PDF folders + common top-level dirs
      //    and re-list ONLY those whose directory lastModified() actually changed.
      if (allAccess) {
        val root = Environment.getExternalStorageDirectory()
        val rootPath = root.absolutePath.trimEnd('/')
        val candidateDirs = LinkedHashSet<File>()
        candidateDirs.add(File(root, "Download"))
        candidateDirs.add(File(root, "Documents"))
        candidateDirs.add(File(root, "DCIM"))
        candidateDirs.add(File(root, "Pictures"))
        candidateDirs.add(File(root, "Telegram"))
        current.folderMtimes.keys.forEach { candidateDirs.add(File(it)) }

        candidateDirs.forEach { dir ->
          if (!dir.exists() || !dir.isDirectory) return@forEach
          val path = dir.absolutePath
          val prevMtime = updatedMtimes[path]
          val currentMtime = dir.lastModified()
          if (prevMtime == null || currentMtime != prevMtime) {
            updatedMtimes[path] = currentMtime
            val children = dir.listFiles() ?: return@forEach
            children.forEach { child ->
              if (child.isFile && child.name.endsWith(".pdf", ignoreCase = true)) {
                if (showHidden || !child.name.startsWith(".")) {
                  val entry = fileToEntry(child, rootPath)
                  val k = dedupeKey(entry)
                  val prev = byKey[k]
                  if (prev == null || prev.modifiedAtMs != entry.modifiedAtMs || prev.sizeBytes != entry.sizeBytes) {
                    byKey[k] = entry
                    changed = true
                  }
                }
              }
            }
          }
        }
      }

      if (!changed) {
        return@withContext current to false
      }

      val next =
        DevicePdfIndex(
          lastScanTimeMs = System.currentTimeMillis(),
          hasCompletedFullScan = current.hasCompletedFullScan || allAccess,
          entries = byKey.values.sortedByDescending { it.modifiedAtMs },
          folderMtimes = updatedMtimes,
        )
      saveIndex(next)
      next to true
    }

  suspend fun registerNewLocalPdf(file: File) {
    if (!file.exists() || !file.name.endsWith(".pdf", ignoreCase = true)) return
    val current = loadCached()
    val rootPath = Environment.getExternalStorageDirectory().absolutePath.trimEnd('/')
    val entry = fileToEntry(file, rootPath)
    val byKey = LinkedHashMap<String, CachedDevicePdf>()
    current.entries.forEach { byKey[dedupeKey(it)] = it }
    byKey[dedupeKey(entry)] = entry
    val next =
      current.copy(
        lastScanTimeMs = System.currentTimeMillis(),
        entries = byKey.values.sortedByDescending { it.modifiedAtMs },
      )
    saveIndex(next)
  }

  private fun walkDirectoryForPdfs(
    dir: File,
    rootPath: String,
    showHidden: Boolean,
    depth: Int,
    out: LinkedHashMap<String, CachedDevicePdf>,
    folderMtimes: LinkedHashMap<String, Long>,
  ) {
    if (depth > 10) return
    if (!dir.isDirectory || !dir.canRead()) return

    val dirName = dir.name.lowercase()
    if (depth > 0) {
      if (!showHidden && dirName.startsWith(".")) return
      if (dir.parentFile?.name.equals("Android", ignoreCase = true) && dirName in skippedDirNames) {
        return
      }
      if (dirName in setOf(".thumbnails", ".cache", ".trash", "lost.dir")) return
    }

    val children = runCatching { dir.listFiles() }.getOrNull() ?: return
    folderMtimes[dir.absolutePath] = dir.lastModified()
    for (child in children) {
      if (child.isDirectory) {
        walkDirectoryForPdfs(child, rootPath, showHidden, depth + 1, out, folderMtimes)
      } else if (child.isFile && child.name.endsWith(".pdf", ignoreCase = true)) {
        if (showHidden || !child.name.startsWith(".")) {
          val entry = fileToEntry(child, rootPath)
          out.putIfAbsent(dedupeKey(entry), entry)
        }
      }
    }
  }

  private fun fileToEntry(file: File, rootPath: String): CachedDevicePdf {
    val parent = file.parentFile
    val folderName = parent?.name?.takeIf { it.isNotBlank() } ?: "Device"
    val rel = file.absolutePath.removePrefix(rootPath).trimStart('/')
    return CachedDevicePdf(
      uriString = Uri.fromFile(file).toString(),
      filePath = file.absolutePath,
      title = file.name.substringBeforeLast('.'),
      displayName = file.name,
      folderName = folderName,
      sizeBytes = file.length().coerceAtLeast(0L),
      modifiedAtMs = file.lastModified().coerceAtLeast(0L),
      relativePath = rel.ifBlank { folderName },
    )
  }

  private fun queryMediaStore(sinceSec: Long): List<CachedDevicePdf> {
    val results = mutableListOf<CachedDevicePdf>()
    val uri = MediaStore.Files.getContentUri("external")
    val pathColName =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.MediaColumns.RELATIVE_PATH
      else MediaStore.MediaColumns.DATA
    val dataCol = MediaStore.MediaColumns.DATA
    val projection =
      arrayOf(
        MediaStore.Files.FileColumns._ID,
        MediaStore.Files.FileColumns.DISPLAY_NAME,
        MediaStore.Files.FileColumns.SIZE,
        MediaStore.Files.FileColumns.DATE_MODIFIED,
        pathColName,
        dataCol,
      )
    val baseSelection =
      "(${MediaStore.Files.FileColumns.MIME_TYPE} = ? OR LOWER(${MediaStore.Files.FileColumns.DISPLAY_NAME}) LIKE ?)"
    val selection =
      if (sinceSec > 0L) {
        "$baseSelection AND (${MediaStore.Files.FileColumns.DATE_ADDED} > ? OR ${MediaStore.Files.FileColumns.DATE_MODIFIED} > ?)"
      } else {
        baseSelection
      }
    val selectionArgs =
      if (sinceSec > 0L) {
        arrayOf("application/pdf", "%.pdf", sinceSec.toString(), sinceSec.toString())
      } else {
        arrayOf("application/pdf", "%.pdf")
      }
    val sortOrder = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"

    runCatching {
      context.contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)?.use { c ->
        val idIdx = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
        val nameIdx = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
        val sizeIdx = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
        val dateIdx = c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
        val pathIdx = c.getColumnIndex(pathColName)
        val dataIdx = c.getColumnIndex(dataCol)
        while (c.moveToNext()) {
          val id = c.getLong(idIdx)
          val displayName = c.getString(nameIdx) ?: continue
          val size = c.getLong(sizeIdx).coerceAtLeast(0L)
          val modifiedSec = c.getLong(dateIdx).coerceAtLeast(0L)
          val rawPath = if (pathIdx >= 0) c.getString(pathIdx).orEmpty() else ""
          val absPath = if (dataIdx >= 0) c.getString(dataIdx)?.takeIf { it.isNotBlank() } else null
          val cleanFolder =
            absPath?.let { File(it).parentFile?.name }
              ?: rawPath.trimEnd('/').substringAfterLast('/').ifBlank { "Device" }
          val fileUri = ContentUris.withAppendedId(uri, id)
          results.add(
            CachedDevicePdf(
              uriString = fileUri.toString(),
              filePath = absPath,
              title = displayName.substringBeforeLast('.'),
              displayName = displayName,
              folderName = cleanFolder,
              sizeBytes = size,
              modifiedAtMs = modifiedSec * 1000L,
              relativePath = rawPath.ifBlank { cleanFolder },
            )
          )
        }
      }
    }
    return results
  }

  private fun dedupeKey(entry: CachedDevicePdf): String {
    if (!entry.filePath.isNullOrBlank()) {
      return "p:${entry.filePath.lowercase()}"
    }
    return "m:${entry.folderName.lowercase()}/${entry.displayName.lowercase()}/${entry.sizeBytes}"
  }
}
