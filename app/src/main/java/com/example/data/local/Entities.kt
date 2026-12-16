package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.BookmarkItem
import com.example.domain.model.PdfDocumentItem
import com.example.domain.model.SavedFolderItem
import com.example.domain.model.SignatureAsset
import com.example.domain.model.SignatureType

@Entity(tableName = "pdf_documents")
data class PdfDocumentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val filePath: String,
  val sourceUri: String? = null,
  val fileSizeBytes: Long,
  val pageCount: Int,
  val createdAt: Long,
  val modifiedAt: Long,
  val lastOpenedAt: Long,
  val isPinned: Boolean = false,
  val isStarred: Boolean = false,
  val isEncrypted: Boolean = false,
  val lastReadPage: Int = 0,
  val thumbnailPath: String? = null,
  val folderName: String = "Workspace",
) {
  fun toDomain(): PdfDocumentItem =
    PdfDocumentItem(
      id = id,
      title = title,
      filePath = filePath,
      sourceUri = sourceUri,
      fileSizeBytes = fileSizeBytes,
      pageCount = pageCount,
      createdAt = createdAt,
      modifiedAt = modifiedAt,
      lastOpenedAt = lastOpenedAt,
      isPinned = isPinned,
      isStarred = isStarred,
      isEncrypted = isEncrypted,
      lastReadPage = lastReadPage,
      thumbnailPath = thumbnailPath,
      folderName = folderName,
    )
}

fun PdfDocumentItem.toEntity(): PdfDocumentEntity =
  PdfDocumentEntity(
    id = id,
    title = title,
    filePath = filePath,
    sourceUri = sourceUri,
    fileSizeBytes = fileSizeBytes,
    pageCount = pageCount,
    createdAt = createdAt,
    modifiedAt = modifiedAt,
    lastOpenedAt = lastOpenedAt,
    isPinned = isPinned,
    isStarred = isStarred,
    isEncrypted = isEncrypted,
    lastReadPage = lastReadPage,
    thumbnailPath = thumbnailPath,
    folderName = folderName,
  )

@Entity(
  tableName = "bookmarks",
  foreignKeys =
    [
      ForeignKey(
        entity = PdfDocumentEntity::class,
        parentColumns = ["id"],
        childColumns = ["documentId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("documentId")],
)
data class BookmarkEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val documentId: Long,
  val pageIndex: Int,
  val label: String,
  val createdAt: Long,
) {
  fun toDomain(): BookmarkItem =
    BookmarkItem(
      id = id,
      documentId = documentId,
      pageIndex = pageIndex,
      label = label,
      createdAt = createdAt,
    )
}

@Entity(tableName = "signatures")
data class SignatureEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val filePath: String,
  val type: String,
  val createdAt: Long,
) {
  fun toDomain(): SignatureAsset =
    SignatureAsset(
      id = id,
      name = name,
      filePath = filePath,
      type = runCatching { SignatureType.valueOf(type) }.getOrDefault(SignatureType.DRAWN),
      createdAt = createdAt,
    )
}

@Entity(tableName = "recent_tools")
data class RecentToolEntity(
  @PrimaryKey val toolId: String,
  val lastUsedAt: Long,
  val useCount: Int,
)

@Entity(tableName = "saved_folders")
data class SavedFolderEntity(
  @PrimaryKey val uriString: String,
  val displayName: String,
  val addedAt: Long,
) {
  fun toDomain(): SavedFolderItem =
    SavedFolderItem(uriString = uriString, displayName = displayName, addedAt = addedAt)
}
