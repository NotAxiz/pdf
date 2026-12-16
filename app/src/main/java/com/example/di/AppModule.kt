package com.example.di

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.example.data.ai.AiRepository
import com.example.data.ai.PlaceholderAiRepository
import com.example.data.local.BookmarkDao
import com.example.data.local.FolioDatabase
import com.example.data.local.PdfDocumentDao
import com.example.data.local.RecentToolDao
import com.example.data.local.SavedFolderDao
import com.example.data.local.SignatureDao
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
  @Provides
  @Singleton
  fun provideFolioDatabase(@ApplicationContext context: Context): FolioDatabase =
    Room.databaseBuilder(context, FolioDatabase::class.java, "foliopdf.db")
      .fallbackToDestructiveMigration(false)
      .build()

  @Provides fun providePdfDocumentDao(db: FolioDatabase): PdfDocumentDao = db.pdfDocumentDao()

  @Provides fun provideBookmarkDao(db: FolioDatabase): BookmarkDao = db.bookmarkDao()

  @Provides fun provideSignatureDao(db: FolioDatabase): SignatureDao = db.signatureDao()

  @Provides fun provideRecentToolDao(db: FolioDatabase): RecentToolDao = db.recentToolDao()

  @Provides fun provideSavedFolderDao(db: FolioDatabase): SavedFolderDao = db.savedFolderDao()

  @Provides
  @Singleton
  fun provideWorkManager(@ApplicationContext context: Context): WorkManager =
    WorkManager.getInstance(context)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AiModule {
  @Binds
  @Singleton
  abstract fun bindAiRepository(impl: PlaceholderAiRepository): AiRepository
}
