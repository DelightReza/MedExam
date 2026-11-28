package com.medexam.app.data.local.repository

import com.medexam.app.data.local.dao.PracticeSessionDao
import com.medexam.app.data.local.dao.SessionResultDao
import com.medexam.app.data.local.entity.PracticeSessionEntity
import com.medexam.app.data.local.entity.SessionResultEntity
import com.medexam.app.domain.model.*
import com.medexam.app.domain.repository.PracticeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PracticeRepositoryImpl @Inject constructor(
    private val practiceSessionDao: PracticeSessionDao,
    private val sessionResultDao: SessionResultDao
) : PracticeRepository {

    override suspend fun createSession(
        mode: PracticeMode,
        filter: QuestionFilter,
        questionIds: List<String>
    ): PracticeSession {
        val session = PracticeSession(
            mode = mode,
            filter = filter,
            questionIds = questionIds
        )
        val entity = PracticeSessionEntity.fromDomain(session)
        practiceSessionDao.insert(entity)
        return session
    }

    override suspend fun getSession(id: String): PracticeSession? {
        val entity = practiceSessionDao.getById(id)
        return entity?.toDomain()
    }

    override suspend fun updateSession(session: PracticeSession): PracticeSession {
        val entity = PracticeSessionEntity.fromDomain(session)
        practiceSessionDao.update(entity)
        return session
    }

    override suspend fun deleteSession(id: String) {
        practiceSessionDao.delete(id)
    }

    override suspend fun submitAnswer(
        sessionId: String,
        questionId: String,
        answer: UserAnswer
    ) {
        val session = getSession(sessionId) ?: return
        val updatedAnswers = session.answers + (questionId to answer)
        val updatedSession = session.copy(
            answers = updatedAnswers,
            currentQuestionIndex = session.currentQuestionIndex + 1
        )
        updateSession(updatedSession)
    }

    override suspend fun getAnswer(sessionId: String, questionId: String): UserAnswer? {
        val session = getSession(sessionId)
        return session?.answers?.get(questionId)
    }

    override suspend fun completeSession(sessionId: String): SessionResult {
        val session = getSession(sessionId) ?: throw IllegalArgumentException("Session not found: $sessionId")

        var correct = 0
        var incorrect = 0
        var totalTimeMs = 0L
        val subjectBreakdown = mutableMapOf<String, SubjectStats>()
        val topicBreakdown = mutableMapOf<String, TopicStats>()
        val difficultyBreakdown = mutableMapOf<Difficulty, DifficultyStats>()

        // Note: In a real implementation, we'd load questions to get subject/topic/difficulty
        // For now, we'll use placeholder data

        for (answer in session.answers.values) {
            if (answer.isCorrect) correct++ else incorrect++
            totalTimeMs += answer.timeSpentMs
        }

        val skipped = session.questionIds.size - session.answers.size

        val result = SessionResult(
            sessionId = sessionId,
            mode = session.mode,
            totalQuestions = session.questionIds.size,
            attempted = session.answers.size,
            correct = correct,
            incorrect = incorrect,
            skipped = skipped,
            timeSpentMs = totalTimeMs,
            subjectBreakdown = subjectBreakdown,
            topicBreakdown = topicBreakdown,
            difficultyBreakdown = difficultyBreakdown
        )

        val entity = SessionResultEntity.fromDomain(result)
        sessionResultDao.insert(entity)

        // Update session state
        val completedSession = session.copy(
            state = SessionState.COMPLETED,
            endTime = System.currentTimeMillis(),
            timeSpentMs = totalTimeMs
        )
        updateSession(completedSession)

        return result
    }

    override suspend fun getSessionResult(sessionId: String): SessionResult? {
        val entity = sessionResultDao.getBySessionId(sessionId)
        return entity?.toDomain()
    }

    override suspend fun getRecentResults(limit: Int): List<SessionResult> {
        val entities = sessionResultDao.getRecent(limit)
        return entities.map { it.toDomain() }
    }

    override suspend fun getResultsByMode(mode: PracticeMode, limit: Int): List<SessionResult> {
        val entities = sessionResultDao.getByMode(mode.id, limit)
        return entities.map { it.toDomain() }
    }

    override fun observeSession(sessionId: String): Flow<PracticeSession?> {
        return practiceSessionDao.observeById(sessionId).map { it?.toDomain() }
    }

    override fun observeRecentResults(limit: Int): Flow<List<SessionResult>> {
        return sessionResultDao.observeRecent(limit).map { it.map { it.toDomain() } }
    }
}