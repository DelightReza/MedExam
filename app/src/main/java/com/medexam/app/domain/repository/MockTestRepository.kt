package com.medexam.app.domain.repository

import com.medexam.app.domain.model.MockTest
import com.medexam.app.domain.model.MockTestAttempt
import com.medexam.app.domain.model.MockTestConfig
import com.medexam.app.domain.model.MockTestResult
import com.medexam.app.domain.model.MockTestType
import kotlinx.coroutines.flow.Flow

interface MockTestRepository {
    // Mock Tests
    suspend fun getAllMockTests(): List<MockTest>
    suspend fun getMockTestsByType(type: MockTestType): List<MockTest>
    suspend fun getMockTest(id: String): MockTest?
    suspend fun getMockTestsForExam(examType: com.medexam.app.domain.model.ExamType): List<MockTest>
    suspend fun saveMockTest(mockTest: MockTest): MockTest
    suspend fun deleteMockTest(id: String)

    // Attempts
    suspend fun createAttempt(mockTestId: String): MockTestAttempt
    suspend fun getAttempt(id: String): MockTestAttempt?
    suspend fun updateAttempt(attempt: MockTestAttempt): MockTestAttempt
    suspend fun submitAnswer(attemptId: String, questionId: String, answer: com.medexam.app.domain.model.UserAnswer)
    suspend fun completeAttempt(attemptId: String): MockTestResult
    suspend fun getAttemptResult(attemptId: String): MockTestResult?
    suspend fun getAttemptsForMockTest(mockTestId: String): List<MockTestAttempt>
    suspend fun getRecentAttempts(limit: Int): List<MockTestAttempt>

    // Custom Mock Generation
    suspend fun generateCustomMock(config: MockTestConfig): MockTest

    // Observables
    fun observeMockTest(id: String): Flow<MockTest?>
    fun observeAttempt(id: String): Flow<MockTestAttempt?>
    fun observeRecentAttempts(limit: Int): Flow<List<MockTestAttempt>>
}