package com.medexam.app.domain.usecase

import com.medexam.app.domain.model.MockTest
import com.medexam.app.domain.model.MockTestAttempt
import com.medexam.app.domain.model.MockTestConfig
import com.medexam.app.domain.model.MockTestResult
import com.medexam.app.domain.model.MockTestType
import com.medexam.app.domain.model.UserAnswer
import com.medexam.app.domain.repository.MockTestRepository
import com.medexam.app.domain.repository.QuestionRepository
import kotlinx.coroutines.flow.Flow

class GetMockTestsUseCase @javax.inject.Inject constructor(
    private val repository: MockTestRepository
) {
    suspend fun execute(): List<MockTest> {
        return repository.getAllMockTests()
    }

    suspend fun byType(type: MockTestType): List<MockTest> {
        return repository.getMockTestsByType(type)
    }

    suspend fun forExam(examType: com.medexam.app.domain.model.ExamType): List<MockTest> {
        return repository.getMockTestsForExam(examType)
    }
}

class GetMockTestUseCase @javax.inject.Inject constructor(
    private val repository: MockTestRepository
) {
    operator fun invoke(id: String): Flow<MockTest?> {
        return repository.observeMockTest(id)
    }

    suspend fun execute(id: String): MockTest? {
        return repository.getMockTest(id)
    }
}

class CreateMockTestAttemptUseCase @javax.inject.Inject constructor(
    private val repository: MockTestRepository
) {
    suspend fun invoke(mockTestId: String): MockTestAttempt {
        return repository.createAttempt(mockTestId)
    }
}

class GetMockTestAttemptUseCase @javax.inject.Inject constructor(
    private val repository: MockTestRepository
) {
    operator fun invoke(attemptId: String): Flow<MockTestAttempt?> {
        return repository.observeAttempt(attemptId)
    }

    suspend fun execute(attemptId: String): MockTestAttempt? {
        return repository.getAttempt(attemptId)
    }
}

class SubmitMockTestAnswerUseCase @javax.inject.Inject constructor(
    private val mockTestRepository: MockTestRepository,
    private val questionRepository: QuestionRepository
) {
    suspend fun invoke(
        attemptId: String,
        questionId: String,
        selectedOptionIds: List<String>,
        timeSpentMs: Long,
        confidence: UserAnswer.ConfidenceLevel = UserAnswer.ConfidenceLevel.MEDIUM
    ): UserAnswer {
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

        mockTestRepository.submitAnswer(attemptId, questionId, answer)
        questionRepository.recordAttempt(questionId, isCorrect, timeSpentMs)

        return answer
    }
}

class CompleteMockTestAttemptUseCase @javax.inject.Inject constructor(
    private val repository: MockTestRepository
) {
    suspend fun invoke(attemptId: String): MockTestResult {
        return repository.completeAttempt(attemptId)
    }
}

class GetMockTestResultUseCase @javax.inject.Inject constructor(
    private val repository: MockTestRepository
) {
    suspend fun invoke(attemptId: String): MockTestResult? {
        return repository.getAttemptResult(attemptId)
    }
}

class GetMockTestAttemptsUseCase @javax.inject.Inject constructor(
    private val repository: MockTestRepository
) {
    suspend fun forMockTest(mockTestId: String): List<MockTestAttempt> {
        return repository.getAttemptsForMockTest(mockTestId)
    }

    suspend fun recent(limit: Int = 10): List<MockTestAttempt> {
        return repository.getRecentAttempts(limit)
    }

    operator fun recent(limit: Int = 10): Flow<List<MockTestAttempt>> {
        return repository.observeRecentAttempts(limit)
    }
}

class GenerateCustomMockUseCase @javax.inject.Inject constructor(
    private val repository: MockTestRepository
) {
    suspend fun invoke(config: MockTestConfig): MockTest {
        return repository.generateCustomMock(config)
    }
}

class SaveMockTestUseCase @javax.inject.Inject constructor(
    private val repository: MockTestRepository
) {
    suspend fun invoke(mockTest: MockTest): MockTest {
        return repository.saveMockTest(mockTest)
    }
}

class DeleteMockTestUseCase @javax.inject.Inject constructor(
    private val repository: MockTestRepository
) {
    suspend fun invoke(id: String) {
        repository.deleteMockTest(id)
    }
}