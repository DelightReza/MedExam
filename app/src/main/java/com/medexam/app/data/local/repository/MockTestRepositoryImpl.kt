package com.medexam.app.data.local.repository

import android.content.Context
import com.medexam.app.data.local.dao.MockTestDao
import com.medexam.app.domain.model.*
import com.medexam.app.domain.repository.MockTestRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MockTestRepositoryImpl @Inject constructor(
    private val context: Context,
    private val mockTestDao: MockTestDao,
    private val questionRepository: com.medexam.app.domain.repository.QuestionRepository
) : MockTestRepository {

    override suspend fun getAllMockTests(): List<MockTest> {
        val entities = mockTestDao.getAllMockTests()
        return entities.map { it.toDomain() }
    }

    override suspend fun getMockTestsByType(type: MockTestType): List<MockTest> {
        val entities = mockTestDao.getMockTestsByType(type.id)
        return entities.map { it.toDomain() }
    }

    override suspend fun getMockTest(id: String): MockTest? {
        val entity = mockTestDao.getMockTest(id)
        return entity?.toDomain()
    }

    override suspend fun getMockTestsForExam(examType: ExamType): List<MockTest> {
        val entities = mockTestDao.getMockTestsForExam(examType.id)
        return entities.map { it.toDomain() }
    }

    override suspend fun saveMockTest(mockTest: MockTest): MockTest {
        val entity = MockTestEntity.fromDomain(mockTest)
        mockTestDao.insertMockTest(entity)
        return mockTest
    }

    override suspend fun deleteMockTest(id: String) {
        mockTestDao.deleteMockTest(id)
    }

    override suspend fun createAttempt(mockTestId: String): MockTestAttempt {
        val mockTest = getMockTest(mockTestId) ?: throw IllegalArgumentException("Mock test not found: $mockTestId")
        val attempt = MockTestAttempt(
            mockTestId = mockTestId,
            questionIds = mockTest.questionIds // This would need to be added to MockTestAttempt
        )
        val entity = MockTestAttemptEntity.fromDomain(attempt)
        mockTestDao.insertAttempt(entity)
        return attempt
    }

    override suspend fun getAttempt(id: String): MockTestAttempt? {
        val entity = mockTestDao.getAttempt(id)
        return entity?.toDomain()
    }

    override suspend fun updateAttempt(attempt: MockTestAttempt): MockTestAttempt {
        val entity = MockTestAttemptEntity.fromDomain(attempt)
        mockTestDao.updateAttempt(entity)
        return attempt
    }

    override suspend fun submitAnswer(
        attemptId: String,
        questionId: String,
        answer: com.medexam.app.domain.model.UserAnswer
    ) {
        val attempt = getAttempt(attemptId) ?: return
        val updatedAnswers = attempt.answers + (questionId to answer)
        val updatedAttempt = attempt.copy(answers = updatedAnswers)
        updateAttempt(updatedAttempt)
    }

    override suspend fun completeAttempt(attemptId: String): MockTestResult {
        val attempt = getAttempt(attemptId) ?: throw IllegalArgumentException("Attempt not found: $attemptId")
        val mockTest = getMockTest(attempt.mockTestId) ?: throw IllegalArgumentException("Mock test not found")

        // Load questions to calculate results
        val questions = questionRepository.getQuestions(attempt.answers.keys.toList())

        var correct = 0
        var incorrect = 0
        val subjectBreakdown = mutableMapOf<String, SubjectStats>()
        val topicBreakdown = mutableMapOf<String, TopicStats>()
        val difficultyBreakdown = mutableMapOf<Difficulty, DifficultyStats>()
        val timeDistribution = mutableMapOf<String, Int>()
        var totalTimeMs = 0L
        var fastestMs = Long.MAX_VALUE
        var slowestMs = 0L

        for (question in questions) {
            val answer = attempt.answers[question.id]
            if (answer != null) {
                if (answer.isCorrect) correct++ else incorrect++
                totalTimeMs += answer.timeSpentMs
                fastestMs = minOf(fastestMs, answer.timeSpentMs)
                slowestMs = maxOf(slowestMs, answer.timeSpentMs)

                // Time bucket
                val bucket = when {
                    answer.timeSpentMs < 30000 -> "under_30s"
                    answer.timeSpentMs < 60000 -> "30_60s"
                    answer.timeSpentMs < 120000 -> "60_120s"
                    else -> "over_120s"
                }
                timeDistribution[bucket] = timeDistribution.getOrDefault(bucket, 0) + 1

                // Subject breakdown
                val subjectKey = question.subject.id
                val subjectStat = subjectBreakdown.getOrPut(subjectKey) {
                    SubjectStats(subjectId = subjectKey, subjectName = question.subject.name, total = 0, attempted = 0, correct = 0, timeSpentMs = 0)
                }
                subjectBreakdown[subjectKey] = subjectStat.copy(
                    total = subjectStat.total + 1,
                    attempted = subjectStat.attempted + 1,
                    correct = subjectStat.correct + if (answer.isCorrect) 1 else 0,
                    timeSpentMs = subjectStat.timeSpentMs + answer.timeSpentMs
                )

                // Topic breakdown
                val topicKey = question.topic
                val topicStat = topicBreakdown.getOrPut(topicKey) {
                    TopicStats(topic = topicKey, subjectId = subjectKey, total = 0, attempted = 0, correct = 0, timeSpentMs = 0)
                }
                topicBreakdown[topicKey] = topicStat.copy(
                    total = topicStat.total + 1,
                    attempted = topicStat.attempted + 1,
                    correct = topicStat.correct + if (answer.isCorrect) 1 else 0,
                    timeSpentMs = topicStat.timeSpentMs + answer.timeSpentMs
                )

                // Difficulty breakdown
                val diffStat = difficultyBreakdown.getOrPut(question.difficulty) {
                    DifficultyStats(difficulty = question.difficulty, total = 0, attempted = 0, correct = 0, timeSpentMs = 0)
                }
                difficultyBreakdown[question.difficulty] = diffStat.copy(
                    total = diffStat.total + 1,
                    attempted = diffStat.attempted + 1,
                    correct = diffStat.correct + if (answer.isCorrect) 1 else 0,
                    timeSpentMs = diffStat.timeSpentMs + answer.timeSpentMs
                )
            }
        }

        val unanswered = mockTest.totalQuestions - attempt.answers.size
        val percentage = if (attempt.answers.size > 0) (correct.toFloat() / attempt.answers.size) * 100 else 0f

        val timeAnalysis = TimeAnalysis(
            averageTimePerQuestionMs = if (attempt.answers.size > 0) totalTimeMs / attempt.answers.size else 0,
            fastestQuestionMs = if (fastestMs != Long.MAX_VALUE) fastestMs else 0,
            slowestQuestionMs = slowestMs,
            questionsUnder30Sec = timeDistribution["under_30s"] ?: 0,
            questions30To60Sec = timeDistribution["30_60s"] ?: 0,
            questions60To120Sec = timeDistribution["60_120s"] ?: 0,
            questionsOver120Sec = timeDistribution["over_120s"] ?: 0,
            timeDistribution = timeDistribution
        )

        val result = MockTestResult(
            attemptId = attemptId,
            mockTestId = mockTestId,
            totalQuestions = mockTest.totalQuestions,
            attempted = attempt.answers.size,
            correct = correct,
            incorrect = incorrect,
            unanswered = unanswered,
            score = correct.toFloat(),
            percentage = percentage,
            percentile = null, // Would need population data
            timeSpentMs = totalTimeMs,
            subjectBreakdown = subjectBreakdown,
            topicBreakdown = topicBreakdown,
            difficultyBreakdown = difficultyBreakdown,
            timeAnalysis = timeAnalysis
        )

        val entity = MockTestResultEntity.fromDomain(result)
        mockTestDao.insertResult(entity)

        // Update attempt state
        val completedAttempt = attempt.copy(
            state = MockTestState.SUBMITTED,
            endTime = System.currentTimeMillis(),
            timeSpentMs = totalTimeMs
        )
        updateAttempt(completedAttempt)

        return result
    }

    override suspend fun getAttemptResult(attemptId: String): MockTestResult? {
        val entity = mockTestDao.getResult(attemptId)
        return entity?.toDomain()
    }

    override suspend fun getAttemptsForMockTest(mockTestId: String): List<MockTestAttempt> {
        val entities = mockTestDao.getAttemptsForMockTest(mockTestId)
        return entities.map { it.toDomain() }
    }

    override suspend fun getRecentAttempts(limit: Int): List<MockTestAttempt> {
        val entities = mockTestDao.getRecentAttempts(limit)
        return entities.map { it.toDomain() }
    }

    override suspend fun generateCustomMock(config: MockTestConfig): MockTest {
        // Get random questions based on config
        val filter = QuestionFilter(
            exams = listOf(config.examType),
            yearRange = config.year?.let { it..it },
            difficulties = config.difficultyDistribution.keys.toList(),
            questionTypes = if (config.includeImageBased) listOf(QuestionType.IMAGE_BASED) else emptyList()
        )

        val questions = questionRepository.getRandomQuestions(filter, config.questionCount)
        val questionIds = questions.map { it.id }

        val mockTest = MockTest(
            id = "custom_${System.currentTimeMillis()}",
            title = "Custom Mock - ${config.examType.displayName}",
            type = MockTestType.CUSTOM,
            examType = config.examType,
            year = config.year,
            subjectId = config.subjects.firstOrNull(),
            durationMinutes = config.durationMinutes,
            totalQuestions = config.questionCount,
            questionIds = questionIds,
            passingScore = 50f,
            instructions = "Custom generated mock test",
            isOfficial = false
        )

        return saveMockTest(mockTest)
    }

    override fun observeMockTest(id: String): Flow<MockTest?> {
        return mockTestDao.observeMockTest(id).map { it?.toDomain() }
    }

    override fun observeAttempt(id: String): Flow<MockTestAttempt?> {
        return mockTestDao.observeAttempt(id).map { it?.toDomain() }
    }

    override fun observeRecentAttempts(limit: Int): Flow<List<MockTestAttempt>> {
        return mockTestDao.observeRecentAttempts(limit).map { it.map { it.toDomain() } }
    }
}