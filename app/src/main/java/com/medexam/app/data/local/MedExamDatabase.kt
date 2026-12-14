package com.medexam.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    version = 3,
    exportSchema = false
)
abstract class MedExamDatabase : RoomDatabase() {
    abstract fun medExamDao(): MedExamDao

    companion object {
        @Volatile
        private var INSTANCE: MedExamDatabase? = null

        /**
         * Non-destructive migration from v2 -> v3: adds SQLite indexes on `questions_cache`
         * for fast 100k+ question lookups while preserving all user study history,
         * bookmarks, flashcards, presets, and cached questions intact.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_questions_cache_subjectId` ON `questions_cache` (`subjectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_questions_cache_examName_year` ON `questions_cache` (`examName`, `year`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_questions_cache_topicId` ON `questions_cache` (`topicId`)")
            }
        }

        fun getInstance(context: Context): MedExamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MedExamDatabase::class.java,
                    "medexam_local.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
