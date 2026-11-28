package com.medexam.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.medexam.app.data.local.converter.Converters
import com.medexam.app.domain.model.PracticeMode
import com.medexam.app.domain.model.PracticeSession
import com.medexam.app.domain.model.QuestionFilter
import com.medexam.app.domain.model.SessionState
import com.medexam.app.domain.model.UserAnswer

@Entity(tableName = "practice_sessions")
data class PracticeSessionEntity(
    @PrimaryKey val id: String,
    val mode: String,
    @TypeConverters(Converters::class) val filter: QuestionFilter,
    @TypeConverters(Converters::class) val questionIds: List<String>,
    val state: String,
    val currentQuestionIndex: Int,
    @TypeConverters(Converters::class) val answers: Map<String, UserAnswer>,
    val startTime: Long,
    val endTime: Long?,
    val timeSpentMs: Long,
    val isTimed: Boolean,
    val timeLimitMs: Long
) {
    fun toDomain(): PracticeSession {
        return PracticeSession(
            id = id,
            mode = PracticeMode.values().find { it.id == mode } ?: PracticeMode.MIXED,
            filter = filter,
            questionIds = questionIds,
            state = SessionState.valueOf(state),
            currentQuestionIndex = currentQuestionIndex,
            answers = answers,
            startTime = startTime,
            endTime = endTime,
            timeSpentMs = timeSpentMs,
            isTimed = isTimed,
            timeLimitMs = timeLimitMs
        )
    }

    companion object {
        fun fromDomain(session: PracticeSession): PracticeSessionEntity {
            return PracticeSessionEntity(
                id = session.id,
                mode = session.mode.id,
                filter = session.filter,
                questionIds = session.questionIds,
                state = session.state.name,
                currentQuestionIndex = session.currentQuestionIndex,
                answers = session.answers,
                startTime = session.startTime,
                endTime = session.endTime,
                timeSpentMs = session.timeSpentMs,
                isTimed = session.isTimed,
                timeLimitMs = session.timeLimitMs
            )
        }
    }
}