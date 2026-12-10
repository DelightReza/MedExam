package com.medexam.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CachedQuestionEntity::class,
        CachedPaperEntity::class,
        CachedImageBankEntity::class,
        QuestionAttemptEntity::class,
        FlashcardEntity::class,
        BookmarkFolderEntity::class,
        BookmarkEntryEntity::class,
        PaperProgressEntity::class,
        CustomPresetEntity::class,
        TestHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MedExamDatabase : RoomDatabase() {
    abstract fun medExamDao(): MedExamDao

    companion object {
        @Volatile
        private var INSTANCE: MedExamDatabase? = null

        fun getInstance(context: Context): MedExamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MedExamDatabase::class.java,
                    "medexam_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
