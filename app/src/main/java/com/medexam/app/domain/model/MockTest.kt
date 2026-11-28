package com.medexam.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class MockTestType(val id: String, val displayName: String, val description: String) {
    FULL_LENGTH("full_length", "Full Length Mock", "Complete exam simulation with all subjects"),
    SUBJECT_MOCK("subject_mock", "Subject Mock", "Focused mock for a single subject"),
    GRAND_TEST("grand_test", "Grand Test", "Comprehensive test covering high-yield topics"),
    PREVIOUS_YEAR("previous_year", "Previous Year Paper", "Actual previous year question paper"),
    CUSTOM("custom", "Custom Mock", "Build your own mock test");
}

@Serializable
enum class MockTestState {
    NOT_STARTED,
    IN_PROGRESS,
    PAUSED,
    SUBMITTED,
    REVIEWING
}

@Serializable
data class MockTest(
    val id: String,
    val title: String,
    val type: MockTestType,
    val examType: ExamType,
    val year: Int? = null,
    val subjectId: String? = null,
    val durationMinutes: Int,
    val totalQuestions: Int,
    val questionIds: List<String>,
    val passingScore: Float = 50f,
    val instructions: String = "",
    val isOfficial: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val timeLimitMs: Long = durationMinutes * 60 * 1000L
}

@Serializable
data class MockTestAttempt(
    val id: String = java.util.UUID.randomUUID().toString(),
    val mockTestId: String,
    val state: MockTestState = MockTestState.NOT_STARTED,
    val answers: Map<String, UserAnswer> = emptyMap(),
    val currentQuestionIndex: Int = 0,
    val startTime: Long = System.currentTimeMillis(),
    val endTime: Long? = null,
    val timeSpentMs: Long = 0,
    val isPaused: Boolean = false,
    val pauseStartTime: Long? = null,
    val totalPausedTimeMs: Long = 0
) {
    val currentQuestionId: String?
        get() = if (mockTestId.isNotEmpty()) null else null // Will be resolved via repository

    val progress: Float
        get() = 0f // Will be calculated with question count

    val answeredCount: Int
        get() = answers.size

    val correctCount: Int
        get() = answers.values.count { it.isCorrect }

    val remainingTimeMs: Long
        get() = maxOf(0, (mockTestId.takeIf { it.isNotEmpty() }?.let { 0 } ?: 0)) // Placeholder

    val canSubmit: Boolean
        get() = answeredCount > 0
}

@Serializable
data class MockTestResult(
    val attemptId: String,
    val mockTestId: String,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val incorrect: Int,
    val unanswered: Int,
    val score: Float,
    val percentage: Float,
    val percentile: Float? = null,
    val timeSpentMs: Long,
    val subjectBreakdown: Map<String, SubjectStats>,
    val topicBreakdown: Map<String, TopicStats>,
    val difficultyBreakdown: Map<Difficulty, DifficultyStats>,
    val timeAnalysis: TimeAnalysis,
    val completedAt: Long = System.currentTimeMillis()
) {
    val isPassed: Boolean
        get() = percentage >= 50f // Default, actual passing score from mock test
}

@Serializable
data class TimeAnalysis(
    val averageTimePerQuestionMs: Long,
    val fastestQuestionMs: Long,
    val slowestQuestionMs: Long,
    val questionsUnder30Sec: Int,
    val questions30To60Sec: Int,
    val questions60To120Sec: Int,
    val questionsOver120Sec: Int,
    val timeDistribution: Map<String, Int> // bucket -> count
)

@Serializable
data class MockTestConfig(
    val examType: ExamType,
    val year: Int?,
    val subjects: List<String>,
    val questionCount: Int,
    val durationMinutes: Int,
    val difficultyDistribution: Map<Difficulty, Float>, // difficulty -> percentage
    val includeImageBased: Boolean = true,
    val includeClinicalVignettes: Boolean = true
)