package com.medexam.app.domain.usecase

import com.medexam.app.domain.model.PracticeMode
import com.medexam.app.domain.model.PracticeSession
import com.medexam.app.domain.model.QuestionFilter
import com.medexam.app.domain.model.SessionResult
import com.medexam.app.domain.model.UserAnswer
import com.medexam.app.domain.repository.PracticeRepository
import com.medexam.app.domain.repository.QuestionRepository
import kotlinx.coroutines.flow.Flow

class CreatePracticeSessionUseCase @javax.inject.Inject constructor(
    private val practiceRepository: PracticeRepository,
    private val questionRepository: QuestionRepository
) {
    suspend fun invoke(
        mode: PracticeMode,
        filter: QuestionFilter,
        questionCount: Int = 20,
        isTimed: Boolean = false,
        timeLimitMinutes: Int = 0
    ): PracticeSession {
        // Get random questions based on filter
        val questions = questionRepository.getRandomQuestions(filter, questionCount)
        val questionIds = questions.map { it.id }

        val session = PracticeSession(
            mode = mode,
            filter = filter,
            questionIds = questionIds,
            isTimed = isTimed,
            timeLimitMs = if (isTimed) timeLimitMinutes * 60 * 1000L else 0
        )

        return practiceRepository.createSession(session.mode, session.filter, session.questionIds)
    }
}

class GetPracticeSessionUseCase @javax.inject.Inject constructor(
    private val repository: PracticeRepository
) {
    operator fun invoke(sessionId: String): Flow<PracticeSession?> {
        return repository.observeSession(sessionId)
    }

    suspend fun execute(sessionId: String): PracticeSession? {
        return repository.getSession(sessionId)
    }
}

class UpdatePracticeSessionUseCase @javax.inject.Inject constructor(
    private val repository: PracticeRepository
) {
    suspend fun invoke(session: PracticeSession): PracticeSession {
        return repository.updateSession(session)
    }
}

class SubmitAnswerUseCase @javax.inject.Inject constructor(
    private val practiceRepository: PracticeRepository,
    private val questionRepository: QuestionRepository
) {
    suspend fun invoke(
        sessionId: String,
        questionId: String,
        selectedOptionIds: List<String>,
        timeSpentMs: Long,
        confidence: UserAnswer.ConfidenceLevel = UserAnswer.ConfidenceLevel.MEDIUM
    ): UserAnswer {
        // Get question to check correctness
        val question = questionRepository.getQuestion(questionId)
        val correctOptionIds = question?.correctOptions?.map { it.id } ?: emptyList()
        val isCorrect = selectedOptionIds.toSet() == correctOptionIds.toSet()

        val answer = UserAnswer(
            questionId = questionId,
            selectedOptionIds = selectedOptionIds,
            isCorrect = isCorrect,
            timeSpentMs = timeSpentMs,
            confidence = confidence
        )

        practiceRepository.submitAnswer(sessionId, questionId, answer)
        questionRepository.recordAttempt(questionId, isCorrect, timeSpentMs)

        return answer
    }
}

class CompletePracticeSessionUseCase @javax.inject.Inject constructor(
    private val repository: PracticeRepository
) {
    suspend fun invoke(sessionId: String): SessionResult {
        return repository.completeSession(sessionId)
    }
}

class GetSessionResultUseCase @javax.inject.Inject constructor(
    private val repository: PracticeRepository
) {
    suspend fun invoke(sessionId: String): SessionResult? {
        return repository.getSessionResult(sessionId)
    }
}

class GetRecentPracticeResultsUseCase @javax.inject.Inject constructor(
    private val repository: PracticeRepository
) {
    suspend fun invoke(limit: Int = 10): List<SessionResult> {
        return repository.getRecentResults(limit)
    }

    operator fun invoke(limit: Int = 10): Flow<List<SessionResult>> {
        return repository.observeRecentResults(limit)
    }
}

class GetPracticeResultsByModeUseCase @javax.inject.Inject constructor(
    private val repository: PracticeRepository
) {
    suspend fun invoke(mode: PracticeMode, limit: Int = 10): List<SessionResult> {
        return repository.getResultsByMode(mode, limit)
    }
}

class DeletePracticeSessionUseCase @javax.inject.Inject constructor(
    private val repository: PracticeRepository
) {
    suspend fun invoke(sessionId: String) {
        repository.deleteSession(sessionId)
    }
}