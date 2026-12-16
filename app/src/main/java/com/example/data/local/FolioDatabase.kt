package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PdfDocumentDao {
  @Query("SELECT * FROM pdf_documents ORDER BY lastOpenedAt DESC")
  fun observeAllDocuments(): Flow<List<PdfDocumentEntity>>

  @Query("SELECT * FROM pdf_documents WHERE lastOpenedAt > 0 ORDER BY lastOpenedAt DESC LIMIT :limit")
  fun observeRecentDocuments(limit: Int): Flow<List<PdfDocumentEntity>>

  @Query("SELECT * FROM pdf_documents WHERE isPinned = 1 ORDER BY lastOpenedAt DESC")
  fun observePinnedDocuments(): Flow<List<PdfDocumentEntity>>

  @Query("SELECT * FROM pdf_documents WHERE isStarred = 1 ORDER BY lastOpenedAt DESC")
  fun observeStarredDocuments(): Flow<List<PdfDocumentEntity>>

  @Query("SELECT * FROM pdf_documents WHERE id = :id")
  suspend fun getDocumentById(id: Long): PdfDocumentEntity?

  @Query("SELECT * FROM pdf_documents WHERE id = :id")
  fun observeDocumentById(id: Long): Flow<PdfDocumentEntity?>

  @Query("SELECT * FROM pdf_documents WHERE filePath = :path LIMIT 1")
  suspend fun getDocumentByPath(path: String): PdfDocumentEntity?

  @Query("SELECT * FROM pdf_documents WHERE sourceUri = :uri LIMIT 1")
  suspend fun getDocumentByUri(uri: String): PdfDocumentEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDocument(doc: PdfDocumentEntity): Long

  @Update
  suspend fun updateDocument(doc: PdfDocumentEntity)

  @Query("DELETE FROM pdf_documents WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("UPDATE pdf_documents SET isPinned = :pinned WHERE id = :id")
  suspend fun setPinned(id: Long, pinned: Boolean)

  @Query("UPDATE pdf_documents SET isStarred = :starred WHERE id = :id")
  suspend fun setStarred(id: Long, starred: Boolean)

  @Query("UPDATE pdf_documents SET lastOpenedAt = :timestamp, lastReadPage = :page WHERE id = :id")
  suspend fun updateReadProgress(id: Long, timestamp: Long, page: Int)

  @Query("UPDATE pdf_documents SET lastOpenedAt = 0")
  suspend fun clearRecentHistory()
}

@Dao
interface BookmarkDao {
  @Query("SELECT * FROM bookmarks WHERE documentId = :documentId ORDER BY pageIndex ASC")
  fun observeBookmarksForDocument(documentId: Long): Flow<List<BookmarkEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBookmark(bookmark: BookmarkEntity): Long

  @Query("DELETE FROM bookmarks WHERE id = :id")
  suspend fun deleteBookmarkById(id: Long)

  @Query("DELETE FROM bookmarks WHERE documentId = :documentId AND pageIndex = :pageIndex")
  suspend fun deleteBookmarkAtPage(documentId: Long, pageIndex: Int)
}

@Dao
interface SignatureDao {
  @Query("SELECT * FROM signatures ORDER BY createdAt DESC")
  fun observeSignatures(): Flow<List<SignatureEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSignature(signature: SignatureEntity): Long

  @Query("DELETE FROM signatures WHERE id = :id")
  suspend fun deleteSignature(id: Long)
}

@Dao
interface RecentToolDao {
  @Query("SELECT * FROM recent_tools ORDER BY lastUsedAt DESC LIMIT 8")
  fun observeRecentTools(): Flow<List<RecentToolEntity>>

  @Query("SELECT * FROM recent_tools WHERE toolId = :toolId")
  suspend fun getTool(toolId: String): RecentToolEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTool(tool: RecentToolEntity)
}

@Dao
interface SavedFolderDao {
  @Query("SELECT * FROM saved_folders ORDER BY addedAt DESC")
  fun observeSavedFolders(): Flow<List<SavedFolderEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFolder(folder: SavedFolderEntity)

  @Query("DELETE FROM saved_folders WHERE uriString = :uriString")
  suspend fun deleteFolder(uriString: String)
}

@Database(
  entities =
    [
      PdfDocumentEntity::class,
      BookmarkEntity::class,
      SignatureEntity::class,
      RecentToolEntity::class,
      SavedFolderEntity::class,
    ],
  version = 1,
  exportSchema = false,
)
abstract class FolioDatabase : RoomDatabase() {
  abstract fun pdfDocumentDao(): PdfDocumentDao

  abstract fun bookmarkDao(): BookmarkDao

  abstract fun signatureDao(): SignatureDao

  abstract fun recentToolDao(): RecentToolDao

  abstract fun savedFolderDao(): SavedFolderDao
}
