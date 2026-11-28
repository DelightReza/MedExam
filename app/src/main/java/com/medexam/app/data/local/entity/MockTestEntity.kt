package com.medexam.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.medexam.app.data.local.converter.Converters
import com.medexam.app.domain.model.Difficulty
import com.medexam.app.domain.model.MockTest
import com.medexam.app.domain.model.MockTestAttempt
import com.medexam.app.domain.model.MockTestConfig
import com.medexam.app.domain.model.MockTestResult
import com.medexam.app.domain.model.MockTestState
import com.medexam.app.domain.model.MockTestType
import com.medexam.app.domain.model.TimeAnalysis
import com.medexam.app.domain.model.UserAnswer

@Entity(tableName = "mock_tests")
data class MockTestEntity(
    @PrimaryKey val id: String,
    val title: String,
    val type: String,
    val examType: String,
    val year: Int?,
    val subjectId: String?,
    val durationMinutes: Int,
    val totalQuestions: Int,
    @TypeConverters(Converters::class) val questionIds: List<String>,
    val passingScore: Float,
    val instructions: String,
    val isOfficial: Boolean,
    val createdAt: Long
) {
    fun toDomain(): MockTest {
        return MockTest(
            id = id,
            title = title,
            type = MockTestType.values().find { it.id == type } ?: MockTestType.FULL_LENGTH,
            examType = com.medexam.app.domain.model.ExamType.fromId(examType) ?: com.medexam.app.domain.model.ExamType.NEET_PG,
            year = year,
            subjectId = subjectId,
            durationMinutes = durationMinutes,
            totalQuestions = totalQuestions,
            questionIds = questionIds,
            passingScore = passingScore,
            instructions = instructions,
            isOfficial = isOfficial,
            createdAt = createdAt
        )
    }

    companion object {
        fun fromDomain(mockTest: MockTest): MockTestEntity {
            return MockTestEntity(
                id = mockTest.id,
                title = mockTest.title,
                type = mockTest.type.id,
                examType = mockTest.examType.id,
                year = mockTest.year,
                subjectId = mockTest.subjectId,
                durationMinutes = mockTest.durationMinutes,
                totalQuestions = mockTest.totalQuestions,
                questionIds = mockTest.questionIds,
                passingScore = mockTest.passingScore,
                instructions = mockTest.instructions,
                isOfficial = mockTest.isOfficial,
                createdAt = mockTest.createdAt
            )
        }
    }
}

@Entity(tableName = "mock_test_attempts")
data class MockTestAttemptEntity(
    @PrimaryKey val id: String,
    val mockTestId: String,
    val state: String,
    @TypeConverters(Converters::class) val answers: Map<String, UserAnswer>,
    val currentQuestionIndex: Int,
    val startTime: Long,
    val endTime: Long?,
    val timeSpentMs: Long,
    val isPaused: Boolean,
    val pauseStartTime: Long?,
    val totalPausedTimeMs: Long
) {
    fun toDomain(): MockTestAttempt {
        return MockTestAttempt(
            id = id,
            mockTestId = mockTestId,
            state = MockTestState.valueOf(state),
            answers = answers,
            currentQuestionIndex = currentQuestionIndex,
            startTime = startTime,
            endTime = endTime,
            timeSpentMs = timeSpentMs,
            isPaused = isPaused,
            pauseStartTime = pauseStartTime,
            totalPausedTimeMs = totalPausedTimeMs
        )
    }

    companion object {
        fun fromDomain(attempt: MockTestAttempt): MockTestAttemptEntity {
            return MockTestAttemptEntity(
                id = attempt.id,
                mockTestId = attempt.mockTestId,
                state = attempt.state.name,
                answers = attempt.answers,
                currentQuestionIndex = attempt.currentQuestionIndex,
                startTime = attempt.startTime,
                endTime = attempt.endTime,
                timeSpentMs = attempt.timeSpentMs,
                isPaused = attempt.isPaused,
                pauseStartTime = attempt.pauseStartTime,
                totalPausedTimeMs = attempt.totalPausedTimeMs
            )
        }
    }
}

@Entity(tableName = "mock_test_results")
data class MockTestResultEntity(
    @PrimaryKey val attemptId: String,
    val mockTestId: String,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val incorrect: Int,
    val unanswered: Int,
    val score: Float,
    val percentage: Float,
    val percentile: Float?,
    val timeSpentMs: Long,
    @TypeConverters(Converters::class) val subjectBreakdown: Map<String, com.medexam.app.data.local.entity.SessionResultEntity.SubjectStats>,
    @TypeConverters(Converters::class) val topicBreakdown: Map<String, com.medexam.app.data.local.entity.SessionResultEntity.TopicStats>,
    @TypeConverters(Converters::class) val difficultyBreakdown: Map<Difficulty, com.medexam.app.data.local.entity.SessionResultEntity.DifficultyStats>,
    @TypeConverters(Converters::class) val timeAnalysis: TimeAnalysisEntity,
    val completedAt: Long
) {
    fun toDomain(): MockTestResult {
        return MockTestResult(
            attemptId = attemptId,
            mockTestId = mockTestId,
            totalQuestions = totalQuestions,
            attempted = attempted,
            correct = correct,
            incorrect = incorrect,
            unanswered = unanswered,
            score = score,
            percentage = percentage,
            percentile = percentile,
            timeSpentMs = timeSpentMs,
            subjectBreakdown = subjectBreakdown.mapValues { it.value.toDomain() },
            topicBreakdown = topicBreakdown.mapValues { it.value.toDomain() },
            difficultyBreakdown = difficultyBreakdown.mapValues { it.value.toDomain() },
            timeAnalysis = timeAnalysis.toDomain(),
            completedAt = completedAt
        )
    }

    companion object {
        fun fromDomain(result: MockTestResult): MockTestResultEntity {
            return MockTestResultEntity(
                attemptId = result.attemptId,
                mockTestId = result.mockTestId,
                totalQuestions = result.totalQuestions,
                attempted = result.attempted,
                correct = result.correct,
                incorrect = result.incorrect,
                unanswered = result.unanswered,
                score = result.score,
                percentage = result.percentage,
                percentile = result.percentile,
                timeSpentMs = result.timeSpentMs,
                subjectBreakdown = result.subjectBreakdown.mapValues { it.key to com.medexam.app.data.local.entity.SessionResultEntity.SubjectStats.fromDomain(it.value) },
                topicBreakdown = result.topicBreakdown.mapValues { it.key to com.medexam.app.data.local.entity.SessionResultEntity.TopicStats.fromDomain(it.value) },
                difficultyBreakdown = result.difficultyBreakdown.mapValues { it.key to com.medexam.app.data.local.entity.SessionResultEntity.DifficultyStats.fromDomain(it.value) },
                timeAnalysis = TimeAnalysisEntity.fromDomain(result.timeAnalysis),
                completedAt = result.completedAt
            )
        }
    }
}

@Entity(tableName = "time_analysis")
data class TimeAnalysisEntity(
    @PrimaryKey val attemptId: String,
    val averageTimePerQuestionMs: Long,
    val fastestQuestionMs: Long,
    val slowestQuestionMs: Long,
    val questionsUnder30Sec: Int,
    val questions30To60Sec: Int,
    val questions60To120Sec: Int,
    val questionsOver120Sec: Int,
    @TypeConverters(Converters::class) val timeDistribution: Map<String, Int>
) {
    fun toDomain(): TimeAnalysis {
        return TimeAnalysis(
            averageTimePerQuestionMs = averageTimePerQuestionMs,
            fastestQuestionMs = fastestQuestionMs,
            slowestQuestionMs = slowestQuestionMs,
            questionsUnder30Sec = questionsUnder30Sec,
            questions30To60Sec = questions30To60Sec,
            questions60To120Sec = questions60To120Sec,
            questionsOver120Sec = questionsOver120Sec,
            timeDistribution = timeDistribution
        )
    }

    companion object {
        fun fromDomain(analysis: TimeAnalysis): TimeAnalysisEntity {
            return TimeAnalysisEntity(
                attemptId = "", // Will be set when saving
                averageTimePerQuestionMs = analysis.averageTimePerQuestionMs,
                fastestQuestionMs = analysis.fastestQuestionMs,
                slowestQuestionMs = analysis.slowestQuestionMs,
                questionsUnder30Sec = analysis.questionsUnder30Sec,
                questions30To60Sec = analysis.questions30To60Sec,
                questions60To120Sec = analysis.questions60To120Sec,
                questionsOver120Sec = analysis.questionsOver120Sec,
                timeDistribution = analysis.timeDistribution
            )
        }
    }
}

@Entity(tableName = "mock_test_configs")
data class MockTestConfigEntity(
    @PrimaryKey val id: String,
    val examType: String,
    val year: Int?,
    @TypeConverters(Converters::class) val subjects: List<String>,
    val questionCount: Int,
    val durationMinutes: Int,
    @TypeConverters(Converters::class) val difficultyDistribution: Map<Difficulty, Float>,
    val includeImageBased: Boolean,
    val includeClinicalVignettes: Boolean
) {
    fun toDomain(): MockTestConfig {
        return MockTestConfig(
            examType = com.medexam.app.domain.model.ExamType.fromId(examType) ?: com.medexam.app.domain.model.ExamType.NEET_PG,
            year = year,
            subjects = subjects,
            questionCount = questionCount,
            durationMinutes = durationMinutes,
            difficultyDistribution = difficultyDistribution,
            includeImageBased = includeImageBased,
            includeClinicalVignettes = includeClinicalVignettes
        )
    }

    companion object {
        fun fromDomain(config: MockTestConfig): MockTestConfigEntity {
            return MockTestConfigEntity(
                id = java.util.UUID.randomUUID().toString(),
                examType = config.examType.id,
                year = config.year,
                subjects = config.subjects,
                questionCount = config.questionCount,
                durationMinutes = config.durationMinutes,
                difficultyDistribution = config.difficultyDistribution,
                includeImageBased = config.includeImageBased,
                includeClinicalVignettes = config.includeClinicalVignettes
            )
        }
    }
}