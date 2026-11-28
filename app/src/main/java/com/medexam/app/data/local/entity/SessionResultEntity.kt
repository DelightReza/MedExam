package com.medexam.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.medexam.app.data.local.converter.Converters
import com.medexam.app.domain.model.Difficulty
import com.medexam.app.domain.model.PracticeMode
import com.medexam.app.domain.model.SessionResult
import com.medexam.app.domain.model.SubjectStats
import com.medexam.app.domain.model.TopicStats
import com.medexam.app.domain.model.DifficultyStats

@Entity(tableName = "session_results")
data class SessionResultEntity(
    @PrimaryKey val sessionId: String,
    val mode: String,
    val totalQuestions: Int,
    val attempted: Int,
    val correct: Int,
    val incorrect: Int,
    val skipped: Int,
    val timeSpentMs: Long,
    @TypeConverters(Converters::class) val subjectBreakdown: Map<String, SubjectStats>,
    @TypeConverters(Converters::class) val topicBreakdown: Map<String, TopicStats>,
    @TypeConverters(Converters::class) val difficultyBreakdown: Map<Difficulty, DifficultyStats>,
    val completedAt: Long
) {
    fun toDomain(): SessionResult {
        return SessionResult(
            sessionId = sessionId,
            mode = PracticeMode.values().find { it.id == mode } ?: PracticeMode.MIXED,
            totalQuestions = totalQuestions,
            attempted = attempted,
            correct = correct,
            incorrect = incorrect,
            skipped = skipped,
            timeSpentMs = timeSpentMs,
            subjectBreakdown = subjectBreakdown,
            topicBreakdown = topicBreakdown,
            difficultyBreakdown = difficultyBreakdown,
            completedAt = completedAt
        )
    }

    companion object {
        fun fromDomain(result: SessionResult): SessionResultEntity {
            return SessionResultEntity(
                sessionId = result.sessionId,
                mode = result.mode.id,
                totalQuestions = result.totalQuestions,
                attempted = result.attempted,
                correct = result.correct,
                incorrect = result.incorrect,
                skipped = result.skipped,
                timeSpentMs = result.timeSpentMs,
                subjectBreakdown = result.subjectBreakdown,
                topicBreakdown = result.topicBreakdown,
                difficultyBreakdown = result.difficultyBreakdown,
                completedAt = result.completedAt
            )
        }
    }
}