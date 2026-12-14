package com.medexam.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "questions_cache",
    indices = [
        Index(value = ["subjectId"]),
        Index(value = ["examName", "year"]),
        Index(value = ["topicId"])
    ]
)
data class CachedQuestionEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val topicId: String,
    val topicName: String,
    val examName: String,
    val year: Int,
    val repeatTagsJson: String = "[]",
    val formatName: String,
    val difficultyName: String,
    val highYieldTagsJson: String = "[]",
    val stem: String,
    val optionsJson: String = "[]",
    val correctOptionIndex: Int = 0,
    val mtfStatementsJson: String = "[]",
    val peerDistributionJson: String = "[]",
    val imageUrl: String? = null,
    val imageModalityName: String? = null,
    val imageCaption: String? = null,
    val explanationSummary: String = "",
    val distractorExclusionsJson: String = "[]",
    val pearlTitle: String = "",
    val pearlMnemonic: String? = null,
    val pearlKeyPointsJson: String = "[]",
    val pearlComparisonRowsJson: String = "[]",
    val referenceCitation: String = "",
    val avgTimeSec: Int = 48,
    val packId: String = "github",
    val cachedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "papers_cache")
data class CachedPaperEntity(
    @PrimaryKey val id: String,
    val examName: String,
    val title: String,
    val year: Int,
    val sessionLabel: String,
    val questionIdsJson: String = "[]",
    val sectionMinutes: Int = 42,
    val cachedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "image_bank_cache")
data class CachedImageBankEntity(
    @PrimaryKey val id: String,
    val title: String,
    val modalityName: String,
    val subjectId: String,
    val diagnosis: String,
    val pearl: String,
    val examTag: String,
    val imageUrl: String,
    val caption: String,
    val linkedQuestionId: String,
    val cachedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "question_attempts")
data class QuestionAttemptEntity(
    @PrimaryKey val questionId: String,
    val isCorrect: Boolean,
    val selectedOptionIndex: Int?,
    val isGuessed: Boolean = false,
    val isMarked: Boolean = false,
    val timeSpentSec: Int = 0,
    val mistakeReasonName: String? = null,
    val consecutiveCorrectAfterError: Int = 0,
    val isMistakeActive: Boolean = false,
    val isMistakeCleared: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "flashcards")
data class FlashcardEntity(
    @PrimaryKey val cardId: String,
    val subjectId: String,
    val topic: String,
    val examTag: String,
    val front: String,
    val back: String,
    val pearl: String,
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val dueAtMillis: Long = System.currentTimeMillis(),
    val lastReviewedAtMillis: Long = 0L
)

@Entity(tableName = "bookmark_folders")
data class BookmarkFolderEntity(
    @PrimaryKey val folderId: String,
    val name: String,
    val subtitle: String,
    val colorIndex: Int,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmark_entries", primaryKeys = ["questionId", "folderId"])
data class BookmarkEntryEntity(
    val questionId: String,
    val folderId: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "paper_progress")
data class PaperProgressEntity(
    @PrimaryKey val paperId: String,
    val status: String,
    val currentSectionIndex: Int = 0,
    val currentQuestionIndex: Int = 0,
    val scoreDisplay: String = "",
    val accuracyPercent: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_presets")
data class CustomPresetEntity(
    @PrimaryKey val presetId: String,
    val name: String,
    val questionCount: Int,
    val isTimedMode: Boolean,
    val examsCsv: String,
    val minYear: Int,
    val maxYear: Int,
    val difficultiesCsv: String,
    val tagsCsv: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "test_history")
data class TestHistoryEntity(
    @PrimaryKey val sessionId: String,
    val title: String,
    val examName: String,
    val modeName: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val unattemptedCount: Int,
    val positiveMarks: Double,
    val negativeMarks: Double,
    val netScore: Double,
    val maxScore: Double,
    val avgTimeSec: Int,
    val completedAtMillis: Long = System.currentTimeMillis()
)
