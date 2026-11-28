package com.medexam.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class UserProgress(
    val userId: String = "default_user",
    val totalQuestions: Int = 0,
    val totalAttempted: Int = 0,
    val totalCorrect: Int = 0,
    val totalTimeSpentMs: Long = 0,
    val streakDays: Int = 0,
    val lastActiveDate: Long = 0,
    val subjectProgress: Map<String, SubjectProgress> = emptyMap(),
    val examProgress: Map<String, ExamProgress> = emptyMap(),
    val dailyStats: List<DailyStat> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val overallAccuracy: Float
        get() = if (totalAttempted > 0) totalCorrect.toFloat() / totalAttempted else 0f

    val questionsPerDay: Float
        get() = if (streakDays > 0) totalAttempted.toFloat() / streakDays else 0f
}

@Serializable
data class SubjectProgress(
    val subjectId: String,
    val subjectName: String,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val bookmarked: Int,
    val totalTimeSpentMs: Long,
    val topicProgress: Map<String, TopicProgress> = emptyMap(),
    val lastAttemptedAt: Long = 0,
    val masteryLevel: MasteryLevel = MasteryLevel.NOT_STARTED
) {
    val accuracy: Float
        get() = if (attempted > 0) correct.toFloat() / attempted else 0f

    val coverage: Float
        get() = if (totalQuestions > 0) attempted.toFloat() / totalQuestions else 0f
}

@Serializable
data class TopicProgress(
    val topic: String,
    val subjectId: String,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val totalTimeSpentMs: Long,
    val lastAttemptedAt: Long = 0,
    val masteryLevel: MasteryLevel = MasteryLevel.NOT_STARTED
) {
    val accuracy: Float
        get() = if (attempted > 0) correct.toFloat() / attempted else 0f
}

@Serializable
enum class MasteryLevel(val id: String, val displayName: String, val threshold: Float, val color: Int) {
    NOT_STARTED("not_started", "Not Started", 0f, 0xFF9E9E9E),
    BEGINNER("beginner", "Beginner", 0.3f, 0xFFFF9800),
    INTERMEDIATE("intermediate", "Intermediate", 0.5f, 0xFF2196F3),
    ADVANCED("advanced", "Advanced", 0.7f, 0xFF4CAF50),
    EXPERT("expert", "Expert", 0.85f, 0xFF9C27B0),
    MASTERED("mastered", "Mastered", 0.95f, 0xFFE91E63);

    companion object {
        fun fromAccuracy(accuracy: Float, coverage: Float): MasteryLevel {
            val effectiveScore = (accuracy + coverage) / 2
            return values().reversed().find { effectiveScore >= it.threshold } ?: NOT_STARTED
        }
    }
}

@Serializable
data class ExamProgress(
    val examId: String,
    val examName: String,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val subjectBreakdown: Map<String, SubjectProgress> = emptyMap(),
    val lastMockScore: Float = 0f,
    val mockTestsTaken: Int = 0
) {
    val accuracy: Float
        get() = if (attempted > 0) correct.toFloat() / attempted else 0f
}

@Serializable
data class DailyStat(
    val date: Long,
    val questionsAttempted: Int,
    val questionsCorrect: Int,
    val timeSpentMs: Long,
    val subjectsStudied: List<String> = emptyList(),
    val sessionsCompleted: Int = 0
) {
    val accuracy: Float
        get() = if (questionsAttempted > 0) questionsCorrect.toFloat() / questionsAttempted else 0f
}

@Serializable
data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val iconName: String,
    val unlockedAt: Long,
    val category: AchievementCategory
) {
    @Serializable
    enum class AchievementCategory {
        STREAK, ACCURACY, VOLUME, SPEED, MASTERY, EXPLORER
    }
}

@Serializable
data class WeakArea(
    val subjectId: String,
    val subjectName: String,
    val topic: String,
    val accuracy: Float,
    val attempted: Int,
    val priority: Priority
) {
    enum class Priority { HIGH, MEDIUM, LOW }
}

@Serializable
data class StudyPlan(
    val id: String,
    val name: String,
    val targetExam: ExamType,
    val targetDate: Long,
    val dailyGoalMinutes: Int,
    val subjectsPerWeek: Map<String, Int>, // subjectId -> sessions per week
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)