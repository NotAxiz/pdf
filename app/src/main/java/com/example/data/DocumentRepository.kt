package com.example.data

import android.net.Uri
import com.example.data.local.BookmarkDao
import com.example.data.local.BookmarkEntity
import com.example.data.local.PdfDocumentDao
import com.example.data.local.RecentToolDao
import com.example.data.local.RecentToolEntity
import com.example.data.local.SavedFolderDao
import com.example.data.local.SavedFolderEntity
import com.example.data.local.SignatureDao
import com.example.data.local.SignatureEntity
import com.example.data.pdf.PdfWorkspaceStorage
import com.example.domain.model.BookmarkItem
import com.example.domain.model.PdfDocumentItem
import com.example.domain.model.PdfPageSize
import com.example.domain.model.PdfToolId
import com.example.domain.model.SavedFolderItem
import com.example.domain.model.SignatureAsset
import com.example.domain.model.SignatureType
import com.example.domain.model.StorageUsageInfo
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class DocumentRepository @Inject constructor(
  private val documentDao: PdfDocumentDao,
  private val bookmarkDao: BookmarkDao,
  private val signatureDao: SignatureDao,
  private val recentToolDao: RecentToolDao,
  private val savedFolderDao: SavedFolderDao,
  private val storage: PdfWorkspaceStorage,
) {
  fun observeAllDocuments(): Flow<List<PdfDocumentItem>> =
    documentDao.observeAllDocuments().map { list -> list.map { it.toDomain() } }

  fun observeRecentDocuments(limit: Int): Flow<List<PdfDocumentItem>> =
    documentDao.observeRecentDocuments(limit).map { list -> list.map { it.toDomain() } }

  fun observePinnedDocuments(): Flow<List<PdfDocumentItem>> =
    documentDao.observePinnedDocuments().map { list -> list.map { it.toDomain() } }

  fun observeStarredDocuments(): Flow<List<PdfDocumentItem>> =
    documentDao.observeStarredDocuments().map { list -> list.map { it.toDomain() } }

  fun observeDocument(id: Long): Flow<PdfDocumentItem?> =
    documentDao.observeDocumentById(id).map { it?.toDomain() }

  suspend fun getDocument(id: Long): PdfDocumentItem? = documentDao.getDocumentById(id)?.toDomain()

  fun observeBookmarks(documentId: Long): Flow<List<BookmarkItem>> =
    bookmarkDao.observeBookmarksForDocument(documentId).map { list -> list.map { it.toDomain() } }

  fun observeSignatures(): Flow<List<SignatureAsset>> =
    signatureDao.observeSignatures().map { list -> list.map { it.toDomain() } }

  fun observeRecentTools(): Flow<List<PdfToolId>> =
    recentToolDao.observeRecentTools().map { list ->
      list.mapNotNull { entity -> runCatching { PdfToolId.valueOf(entity.toolId) }.getOrNull() }
    }

  fun observeSavedFolders(): Flow<List<SavedFolderItem>> =
    savedFolderDao.observeSavedFolders().map { list -> list.map { it.toDomain() } }

  suspend fun recordToolUse(toolId: PdfToolId) {
    val existing = recentToolDao.getTool(toolId.name)
    recentToolDao.upsertTool(
      RecentToolEntity(
        toolId = toolId.name,
        lastUsedAt = System.currentTimeMillis(),
        useCount = (existing?.useCount ?: 0) + 1,
      )
    )
  }

  suspend fun importPdf(uri: Uri, folderName: String = "Workspace"): Result<PdfDocumentItem> =
    storage.importFromUri(uri, folderName)

  suspend fun createBlankPdf(
    title: String,
    pageCount: Int,
    pageSize: PdfPageSize,
    landscape: Boolean,
    folderName: String = "Workspace",
  ): Result<PdfDocumentItem> =
    storage.createBlankPdf(title, pageCount, pageSize, landscape, folderName)

  suspend fun togglePin(doc: PdfDocumentItem) = documentDao.setPinned(doc.id, !doc.isPinned)

  suspend fun toggleStar(doc: PdfDocumentItem) = documentDao.setStarred(doc.id, !doc.isStarred)

  suspend fun updateReadProgress(docId: Long, pageIndex: Int) =
    documentDao.updateReadProgress(docId, System.currentTimeMillis(), pageIndex)

  suspend fun clearRecentHistory() = documentDao.clearRecentHistory()

  suspend fun renameDocument(doc: PdfDocumentItem, newTitle: String): Result<PdfDocumentItem> =
    storage.renameDocument(doc, newTitle)

  suspend fun copyDocument(doc: PdfDocumentItem, folder: String): Result<PdfDocumentItem> =
    storage.copyDocument(doc, folder)

  suspend fun moveDocument(doc: PdfDocumentItem, folder: String): Result<PdfDocumentItem> =
    storage.moveDocument(doc, folder)

  suspend fun deleteDocument(doc: PdfDocumentItem) = storage.deleteDocument(doc)

  suspend fun toggleBookmark(documentId: Long, pageIndex: Int, existing: List<BookmarkItem>) {
    val match = existing.firstOrNull { it.pageIndex == pageIndex }
    if (match != null) {
      bookmarkDao.deleteBookmarkById(match.id)
    } else {
      bookmarkDao.insertBookmark(
        BookmarkEntity(
          documentId = documentId,
          pageIndex = pageIndex,
          label = "Page ${pageIndex + 1}",
          createdAt = System.currentTimeMillis(),
        )
      )
    }
  }

  suspend fun saveSignature(name: String, file: File, type: SignatureType): Long =
    signatureDao.insertSignature(
      SignatureEntity(
        name = name,
        filePath = file.absolutePath,
        type = type.name,
        createdAt = System.currentTimeMillis(),
      )
    )

  suspend fun deleteSignature(asset: SignatureAsset) {
    File(asset.filePath).takeIf { it.exists() }?.delete()
    signatureDao.deleteSignature(asset.id)
  }

  suspend fun addSavedFolder(uri: Uri, displayName: String) {
    savedFolderDao.insertFolder(
      SavedFolderEntity(
        uriString = uri.toString(),
        displayName = displayName,
        addedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun removeSavedFolder(uriString: String) = savedFolderDao.deleteFolder(uriString)

  suspend fun getStorageUsage(documentCount: Int): StorageUsageInfo =
    storage.getStorageUsage(documentCount)
}
