package com.medexam.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class PracticeMode(val id: String, val displayName: String, val description: String) {
    SUBJECT_WISE("subject_wise", "Subject-wise Practice", "Practice questions from a specific subject"),
    TOPIC_WISE("topic_wise", "Topic-wise Practice", "Focus on a specific topic within a subject"),
    EXAM_WISE("exam_wise", "Exam-wise Practice", "Questions from a specific exam/year"),
    MIXED("mixed", "Mixed Practice", "Random questions across all subjects"),
    BOOKMARKS("bookmarks", "Bookmarked Questions", "Review your bookmarked questions"),
    INCORRECT("incorrect", "Incorrect Questions", "Re-attempt questions you got wrong"),
    UNATTENPTED("unattempted", "Unattempted Questions", "Questions you haven't tried yet"),
    WEAK_AREAS("weak_areas", "Weak Areas", "AI-suggested topics based on performance");
}

@Serializable
enum class SessionState {
    NOT_STARTED,
    IN_PROGRESS,
    PAUSED,
    COMPLETED,
    ABANDONED
}

@Serializable
data class PracticeSession(
    val id: String = java.util.UUID.randomUUID().toString(),
    val mode: PracticeMode,
    val filter: QuestionFilter,
    val questionIds: List<String>,
    val state: SessionState = SessionState.NOT_STARTED,
    val currentQuestionIndex: Int = 0,
    val answers: Map<String, UserAnswer> = emptyMap(),
    val startTime: Long = System.currentTimeMillis(),
    val endTime: Long? = null,
    val timeSpentMs: Long = 0,
    val isTimed: Boolean = false,
    val timeLimitMs: Long = 0
) {
    val currentQuestionId: String?
        get() = if (currentQuestionIndex < questionIds.size) questionIds[currentQuestionIndex] else null

    val progress: Float
        get() = if (questionIds.isNotEmpty()) currentQuestionIndex.toFloat() / questionIds.size else 0f

    val answeredCount: Int
        get() = answers.size

    val correctCount: Int
        get() = answers.values.count { it.isCorrect }

    val score: Float
        get() = if (answeredCount > 0) correctCount.toFloat() / answeredCount else 0f

    val isCompleted: Boolean
        get() = state == SessionState.COMPLETED

    val canGoNext: Boolean
        get() = currentQuestionIndex < questionIds.size - 1

    val canGoPrevious: Boolean
        get() = currentQuestionIndex > 0
}

@Serializable
data class UserAnswer(
    val questionId: String,
    val selectedOptionIds: List<String>,
    val isCorrect: Boolean,
    val timeSpentMs: Long,
    val answeredAt: Long = System.currentTimeMillis(),
    val confidence: ConfidenceLevel = ConfidenceLevel.MEDIUM
) {
    @Serializable
    enum class ConfidenceLevel(val id: String, val displayName: String) {
        LOW("low", "Low"),
        MEDIUM("medium", "Medium"),
        HIGH("high", "High");
    }
}

@Serializable
data class SessionResult(
    val sessionId: String,
    val mode: PracticeMode,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val incorrect: Int,
    val skipped: Int,
    val timeSpentMs: Long,
    val subjectBreakdown: Map<String, SubjectStats>,
    val topicBreakdown: Map<String, TopicStats>,
    val difficultyBreakdown: Map<Difficulty, DifficultyStats>,
    val completedAt: Long = System.currentTimeMillis()
) {
    val accuracy: Float
        get() = if (attempted > 0) correct.toFloat() / attempted else 0f

    val questionsPerMinute: Float
        get() = if (timeSpentMs > 0) (attempted.toFloat() / (timeSpentMs / 60000f)) else 0f
}

@Serializable
data class SubjectStats(
    val subjectId: String,
    val subjectName: String,
    val total: Int,
    val attempted: Int,
    val correct: Int,
    val timeSpentMs: Long
) {
    val accuracy: Float
        get() = if (attempted > 0) correct.toFloat() / attempted else 0f
}

@Serializable
data class TopicStats(
    val topic: String,
    val subjectId: String,
    val total: Int,
    val attempted: Int,
    val correct: Int,
    val timeSpentMs: Long
) {
    val accuracy: Float
        get() = if (attempted > 0) correct.toFloat() / attempted else 0f
}

@Serializable
data class DifficultyStats(
    val difficulty: Difficulty,
    val total: Int,
    val attempted: Int,
    val correct: Int,
    val timeSpentMs: Long
) {
    val accuracy: Float
        get() = if (attempted > 0) correct.toFloat() / attempted else 0f
}