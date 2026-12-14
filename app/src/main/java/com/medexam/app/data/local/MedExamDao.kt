package com.medexam.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class CachedQuestionMeta(
    val id: String,
    val subjectId: String,
    val packId: String
)

@Dao
interface MedExamDao {
    // --- Remote GitHub Content Cache Tables ---
    @Query("SELECT * FROM questions_cache ORDER BY year DESC, id ASC")
    fun observeCachedQuestions(): Flow<List<CachedQuestionEntity>>

    @Query("SELECT COUNT(*) FROM questions_cache")
    suspend fun countCachedQuestions(): Int

    @Query("SELECT id, subjectId, packId FROM questions_cache")
    suspend fun getCachedQuestionMeta(): List<CachedQuestionMeta>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedQuestions(questions: List<CachedQuestionEntity>)

    @Query("DELETE FROM questions_cache WHERE id IN (:ids)")
    suspend fun deleteCachedQuestionsByIds(ids: List<String>)

    @Query("DELETE FROM questions_cache")
    suspend fun clearCachedQuestions()

    @Transaction
    suspend fun replaceCachedQuestions(questions: List<CachedQuestionEntity>) {
        clearCachedQuestions()
        if (questions.isNotEmpty()) {
            questions.chunked(500).forEach { batch ->
                upsertCachedQuestions(batch)
            }
        }
    }

    @Query("SELECT * FROM papers_cache ORDER BY year DESC, title ASC")
    fun observeCachedPapers(): Flow<List<CachedPaperEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedPapers(papers: List<CachedPaperEntity>)

    @Query("DELETE FROM papers_cache")
    suspend fun clearCachedPapers()

    @Transaction
    suspend fun replaceCachedPapers(papers: List<CachedPaperEntity>) {
        clearCachedPapers()
        if (papers.isNotEmpty()) {
            upsertCachedPapers(papers)
        }
    }

    @Query("SELECT * FROM image_bank_cache ORDER BY id ASC")
    fun observeCachedImages(): Flow<List<CachedImageBankEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedImages(images: List<CachedImageBankEntity>)

    @Query("DELETE FROM image_bank_cache")
    suspend fun clearCachedImages()

    @Transaction
    suspend fun replaceCachedImages(images: List<CachedImageBankEntity>) {
        clearCachedImages()
        if (images.isNotEmpty()) {
            upsertCachedImages(images)
        }
    }

    // --- User Study State Tables ---
    @Query("SELECT * FROM question_attempts ORDER BY updatedAtMillis DESC")
    fun observeAllAttempts(): Flow<List<QuestionAttemptEntity>>

    @Query("SELECT * FROM question_attempts WHERE questionId = :questionId LIMIT 1")
    suspend fun getAttempt(questionId: String): QuestionAttemptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttempt(attempt: QuestionAttemptEntity)

    @Query("DELETE FROM question_attempts")
    suspend fun clearAllAttempts()

    @Query("SELECT * FROM flashcards ORDER BY dueAtMillis ASC")
    fun observeAllFlashcards(): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcard(card: FlashcardEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNewFlashcardsIgnoreExisting(cards: List<FlashcardEntity>)

    @Query("SELECT * FROM bookmark_folders ORDER BY createdAtMillis ASC")
    fun observeBookmarkFolders(): Flow<List<BookmarkFolderEntity>>

    @Query("SELECT COUNT(*) FROM bookmark_folders")
    suspend fun countBookmarkFolders(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmarkFolder(folder: BookmarkFolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmarkFolders(folders: List<BookmarkFolderEntity>)

    @Query("SELECT * FROM bookmark_entries ORDER BY createdAtMillis DESC")
    fun observeBookmarkEntries(): Flow<List<BookmarkEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarkEntry(entry: BookmarkEntryEntity)

    @Query("DELETE FROM bookmark_entries WHERE questionId = :questionId")
    suspend fun removeBookmarkForQuestion(questionId: String)

    @Query("DELETE FROM bookmark_entries WHERE questionId = :questionId AND folderId = :folderId")
    suspend fun removeBookmarkEntry(questionId: String, folderId: String)

    @Query("SELECT * FROM paper_progress ORDER BY updatedAtMillis DESC")
    fun observePaperProgress(): Flow<List<PaperProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPaperProgress(progress: PaperProgressEntity)

    @Query("DELETE FROM paper_progress")
    suspend fun clearPaperProgress()

    @Query("SELECT * FROM custom_presets ORDER BY createdAtMillis DESC")
    fun observeCustomPresets(): Flow<List<CustomPresetEntity>>

    @Query("SELECT COUNT(*) FROM custom_presets")
    suspend fun countPresets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreset(preset: CustomPresetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPresets(presets: List<CustomPresetEntity>)

    @Query("DELETE FROM custom_presets WHERE presetId = :presetId")
    suspend fun deletePreset(presetId: String)

    @Query("SELECT * FROM test_history ORDER BY completedAtMillis DESC")
    fun observeTestHistory(): Flow<List<TestHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTestHistory(history: TestHistoryEntity)

    @Query("DELETE FROM test_history")
    suspend fun clearTestHistory()
}
