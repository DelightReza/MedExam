package com.medexam.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.medexam.app.data.local.converter.Converters
import com.medexam.app.domain.model.Achievement
import com.medexam.app.domain.model.DailyStat
import com.medexam.app.domain.model.ExamProgress
import com.medexam.app.domain.model.MasteryLevel
import com.medexam.app.domain.model.SubjectProgress
import com.medexam.app.domain.model.TopicProgress
import com.medexam.app.domain.model.UserProgress
import com.medexam.app.domain.model.WeakArea
import com.medexam.app.domain.model.StudyPlan

@Entity(tableName = "user_progress")
data class UserProgressEntity(
    @PrimaryKey val userId: String,
    val totalQuestions: Int,
    val totalAttempted: Int,
    val totalCorrect: Int,
    val totalTimeSpentMs: Long,
    val streakDays: Int,
    val lastActiveDate: Long,
    @TypeConverters(Converters::class) val subjectProgress: Map<String, SubjectProgressEntity>,
    @TypeConverters(Converters::class) val examProgress: Map<String, ExamProgressEntity>,
    @TypeConverters(Converters::class) val dailyStats: List<DailyStatEntity>,
    @TypeConverters(Converters::class) val achievements: List<AchievementEntity>,
    val updatedAt: Long
) {
    fun toDomain(): UserProgress {
        return UserProgress(
            userId = userId,
            totalQuestions = totalQuestions,
            totalAttempted = totalAttempted,
            totalCorrect = totalCorrect,
            totalTimeSpentMs = totalTimeSpentMs,
            streakDays = streakDays,
            lastActiveDate = lastActiveDate,
            subjectProgress = subjectProgress.mapValues { it.value.toDomain() },
            examProgress = examProgress.mapValues { it.value.toDomain() },
            dailyStats = dailyStats.map { it.toDomain() },
            achievements = achievements.map { it.toDomain() },
            updatedAt = updatedAt
        )
    }

    companion object {
        fun fromDomain(progress: UserProgress): UserProgressEntity {
            return UserProgressEntity(
                userId = progress.userId,
                totalQuestions = progress.totalQuestions,
                totalAttempted = progress.totalAttempted,
                totalCorrect = progress.totalCorrect,
                totalTimeSpentMs = progress.totalTimeSpentMs,
                streakDays = progress.streakDays,
                lastActiveDate = progress.lastActiveDate,
                subjectProgress = progress.subjectProgress.mapValues { it.key to SubjectProgressEntity.fromDomain(it.value) },
                examProgress = progress.examProgress.mapValues { it.key to ExamProgressEntity.fromDomain(it.value) },
                dailyStats = progress.dailyStats.map { DailyStatEntity.fromDomain(it) },
                achievements = progress.achievements.map { AchievementEntity.fromDomain(it) },
                updatedAt = progress.updatedAt
            )
        }
    }
}

@Entity(tableName = "subject_progress")
data class SubjectProgressEntity(
    @PrimaryKey val subjectId: String,
    val subjectName: String,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val bookmarked: Int,
    val totalTimeSpentMs: Long,
    @TypeConverters(Converters::class) val topicProgress: Map<String, TopicProgressEntity>,
    val lastAttemptedAt: Long,
    val masteryLevel: String
) {
    fun toDomain(): SubjectProgress {
        return SubjectProgress(
            subjectId = subjectId,
            subjectName = subjectName,
            totalQuestions = totalQuestions,
            attempted = attempted,
            correct = correct,
            bookmarked = bookmarked,
            totalTimeSpentMs = totalTimeSpentMs,
            topicProgress = topicProgress.mapValues { it.value.toDomain() },
            lastAttemptedAt = lastAttemptedAt,
            masteryLevel = MasteryLevel.values().find { it.id == masteryLevel } ?: MasteryLevel.NOT_STARTED
        )
    }

    companion object {
        fun fromDomain(progress: SubjectProgress): SubjectProgressEntity {
            return SubjectProgressEntity(
                subjectId = progress.subjectId,
                subjectName = progress.subjectName,
                totalQuestions = progress.totalQuestions,
                attempted = progress.attempted,
                correct = progress.correct,
                bookmarked = progress.bookmarked,
                totalTimeSpentMs = progress.totalTimeSpentMs,
                topicProgress = progress.topicProgress.mapValues { it.key to TopicProgressEntity.fromDomain(it.value) },
                lastAttemptedAt = progress.lastAttemptedAt,
                masteryLevel = progress.masteryLevel.id
            )
        }
    }
}

@Entity(tableName = "topic_progress")
data class TopicProgressEntity(
    @PrimaryKey val topic: String,
    val subjectId: String,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val totalTimeSpentMs: Long,
    val lastAttemptedAt: Long,
    val masteryLevel: String
) {
    fun toDomain(): TopicProgress {
        return TopicProgress(
            topic = topic,
            subjectId = subjectId,
            totalQuestions = totalQuestions,
            attempted = attempted,
            correct = correct,
            totalTimeSpentMs = totalTimeSpentMs,
            lastAttemptedAt = lastAttemptedAt,
            masteryLevel = MasteryLevel.values().find { it.id == masteryLevel } ?: MasteryLevel.NOT_STARTED
        )
    }

    companion object {
        fun fromDomain(progress: TopicProgress): TopicProgressEntity {
            return TopicProgressEntity(
                topic = progress.topic,
                subjectId = progress.subjectId,
                totalQuestions = progress.totalQuestions,
                attempted = progress.attempted,
                correct = progress.correct,
                totalTimeSpentMs = progress.totalTimeSpentMs,
                lastAttemptedAt = progress.lastAttemptedAt,
                masteryLevel = progress.masteryLevel.id
            )
        }
    }
}

@Entity(tableName = "exam_progress")
data class ExamProgressEntity(
    @PrimaryKey val examId: String,
    val examName: String,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    @TypeConverters(Converters::class) val subjectBreakdown: Map<String, SubjectProgressEntity>,
    val lastMockScore: Float,
    val mockTestsTaken: Int
) {
    fun toDomain(): ExamProgress {
        return ExamProgress(
            examId = examId,
            examName = examName,
            totalQuestions = totalQuestions,
            attempted = attempted,
            correct = correct,
            subjectBreakdown = subjectBreakdown.mapValues { it.value.toDomain() },
            lastMockScore = lastMockScore,
            mockTestsTaken = mockTestsTaken
        )
    }

    companion object {
        fun fromDomain(progress: ExamProgress): ExamProgressEntity {
            return ExamProgressEntity(
                examId = progress.examId,
                examName = progress.examName,
                totalQuestions = progress.totalQuestions,
                attempted = progress.attempted,
                correct = progress.correct,
                subjectBreakdown = progress.subjectBreakdown.mapValues { it.key to SubjectProgressEntity.fromDomain(it.value) },
                lastMockScore = progress.lastMockScore,
                mockTestsTaken = progress.mockTestsTaken
            )
        }
    }
}

@Entity(tableName = "daily_stats")
data class DailyStatEntity(
    @PrimaryKey val date: Long,
    val questionsAttempted: Int,
    val questionsCorrect: Int,
    val timeSpentMs: Long,
    @TypeConverters(Converters::class) val subjectsStudied: List<String>,
    val sessionsCompleted: Int
) {
    fun toDomain(): DailyStat {
        return DailyStat(
            date = date,
            questionsAttempted = questionsAttempted,
            questionsCorrect = questionsCorrect,
            timeSpentMs = timeSpentMs,
            subjectsStudied = subjectsStudied,
            sessionsCompleted = sessionsCompleted
        )
    }

    companion object {
        fun fromDomain(stat: DailyStat): DailyStatEntity {
            return DailyStatEntity(
                date = stat.date,
                questionsAttempted = stat.questionsAttempted,
                questionsCorrect = stat.questionsCorrect,
                timeSpentMs = stat.timeSpentMs,
                subjectsStudied = stat.subjectsStudied,
                sessionsCompleted = stat.sessionsCompleted
            )
        }
    }
}

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val iconName: String,
    val unlockedAt: Long,
    val category: String
) {
    fun toDomain(): Achievement {
        return Achievement(
            id = id,
            title = title,
            description = description,
            iconName = iconName,
            unlockedAt = unlockedAt,
            category = Achievement.AchievementCategory.valueOf(category)
        )
    }

    companion object {
        fun fromDomain(achievement: Achievement): AchievementEntity {
            return AchievementEntity(
                id = achievement.id,
                title = achievement.title,
                description = achievement.description,
                iconName = achievement.iconName,
                unlockedAt = achievement.unlockedAt,
                category = achievement.category.name
            )
        }
    }
}

@Entity(tableName = "weak_areas")
data class WeakAreaEntity(
    @PrimaryKey val id: String, // subjectId_topic
    val subjectId: String,
    val subjectName: String,
    val topic: String,
    val accuracy: Float,
    val attempted: Int,
    val priority: String
) {
    fun toDomain(): WeakArea {
        return WeakArea(
            subjectId = subjectId,
            subjectName = subjectName,
            topic = topic,
            accuracy = accuracy,
            attempted = attempted,
            priority = WeakArea.Priority.valueOf(priority)
        )
    }

    companion object {
        fun fromDomain(weakArea: WeakArea): WeakAreaEntity {
            val id = "${weakArea.subjectId}_${weakArea.topic}"
            return WeakAreaEntity(
                id = id,
                subjectId = weakArea.subjectId,
                subjectName = weakArea.subjectName,
                topic = weakArea.topic,
                accuracy = weakArea.accuracy,
                attempted = weakArea.attempted,
                priority = weakArea.priority.name
            )
        }
    }
}

@Entity(tableName = "study_plans")
data class StudyPlanEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetExam: String,
    val targetDate: Long,
    val dailyGoalMinutes: Int,
    @TypeConverters(Converters::class) val subjectsPerWeek: Map<String, Int>,
    val isActive: Boolean,
    val createdAt: Long
) {
    fun toDomain(): StudyPlan {
        return StudyPlan(
            id = id,
            name = name,
            targetExam = com.medexam.app.domain.model.ExamType.fromId(targetExam) ?: com.medexam.app.domain.model.ExamType.NEET_PG,
            targetDate = targetDate,
            dailyGoalMinutes = dailyGoalMinutes,
            subjectsPerWeek = subjectsPerWeek,
            isActive = isActive,
            createdAt = createdAt
        )
    }

    companion object {
        fun fromDomain(plan: StudyPlan): StudyPlanEntity {
            return StudyPlanEntity(
                id = plan.id,
                name = plan.name,
                targetExam = plan.targetExam.id,
                targetDate = plan.targetDate,
                dailyGoalMinutes = plan.dailyGoalMinutes,
                subjectsPerWeek = plan.subjectsPerWeek,
                isActive = plan.isActive,
                createdAt = plan.createdAt
            )
        }
    }
}