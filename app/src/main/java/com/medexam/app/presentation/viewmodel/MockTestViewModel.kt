package com.medexam.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medexam.app.domain.model.*
import com.medexam.app.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MockTestViewModel @Inject constructor(
    private val getMockTestsUseCase: GetMockTestsUseCase,
    private val getMockTestUseCase: GetMockTestUseCase,
    private val createMockTestAttemptUseCase: CreateMockTestAttemptUseCase,
    private val getMockTestAttemptUseCase: GetMockTestAttemptUseCase,
    private val submitMockTestAnswerUseCase: SubmitMockTestAnswerUseCase,
    private val completeMockTestAttemptUseCase: CompleteMockTestAttemptUseCase,
    private val getMockTestResultUseCase: GetMockTestResultUseCase,
    private val getMockTestAttemptsUseCase: GetMockTestAttemptsUseCase,
    private val generateCustomMockUseCase: GenerateCustomMockUseCase,
    private val getQuestionUseCase: GetQuestionUseCase
) : ViewModel() {

    // Mock test list
    private val _mockTests = MutableStateFlow<List<MockTest>>(emptyList())
    val mockTests = _mockTests.distinctUntilChanged()

    private val _mockTestsByType = MutableStateFlow<Map<MockTestType, List<MockTest>>>(emptyMap())
    val mockTestsByType = _mockTestsByType

    // Current mock test
    private val _selectedMockTest = MutableStateFlow<MockTest?>(null)
    val selectedMockTest = _selectedMockTest

    // Attempt state
    private val _currentAttempt = MutableStateFlow<MockTestAttempt?>(null)
    val currentAttempt = _currentAttempt

    private val _currentQuestion = MutableStateFlow<Question?>(null)
    val currentQuestion = _currentQuestion

    private val _timeRemainingMs = MutableStateFlow<Long>(0)
    val timeRemainingMs = _timeRemainingMs

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error = _error

    private val _showResult = MutableStateFlow(false)
    val showResult = _showResult

    // Timer
    private var timerJob: kotlinx.coroutines.Job? = null

    init {
        loadMockTests()
    }

    private fun loadMockTests() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val tests = getMockTestsUseCase.execute()
                _mockTests.value = tests

                // Group by type
                val byType = tests.groupBy { it.type }
                _mockTestsByType.value = byType
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to load mock tests"
            }
            _isLoading.value = false
        }
    }

    fun onMockTestSelected(mockTest: MockTest) {
        _selectedMockTest.value = mockTest
    }

    /** Start a mock test attempt */
    fun startAttempt() {
        val mockTest = _selectedMockTest.value ?: return

        viewModelScope.launch {
            _isLoading.value = true
            try {
                val attempt = createMockTestAttemptUseCase.invoke(mockTest.id)
                _currentAttempt.value = attempt
                _timeRemainingMs.value = mockTest.timeLimitMs
                startTimer(mockTest.timeLimitMs)
                loadCurrentQuestion(attempt, 0)
                _isLoading.value = false
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to start mock test"
                _isLoading.value = false
            }
        }
    }

    /** Resume an existing attempt */
    fun resumeAttempt(attemptId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val attempt = getMockTestAttemptUseCase.execute(attemptId)
                if (attempt != null) {
                    _currentAttempt.value = attempt
                    val mockTest = _selectedMockTest.value
                    if (mockTest != null) {
                        _timeRemainingMs.value = mockTest.timeLimitMs - attempt.timeSpentMs
                        startTimer(_timeRemainingMs.value)
                    }
                    loadCurrentQuestion(attempt, attempt.currentQuestionIndex)
                }
                _isLoading.value = false
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to resume attempt"
                _isLoading.value = false
            }
        }
    }

    private fun loadCurrentQuestion(attempt: MockTestAttempt, index: Int) {
        if (index >= attempt.questionIds.size) return
        val qid = attempt.questionIds[index]

        viewModelScope.launch {
            try {
                val question = getQuestionUseCase.invoke(qid)
                _currentQuestion.value = question
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /** Submit answer for current question */
    fun submitAnswer(
        selectedOptionIds: List<String>,
        timeSpentMs: Long,
        confidence: UserAnswer.ConfidenceLevel = UserAnswer.ConfidenceLevel.MEDIUM
    ) {
        val attempt = _currentAttempt.value ?: return
        val question = _currentQuestion.value ?: return

        viewModelScope.launch {
            try {
                submitMockTestAnswerUseCase(
                    attemptId = attempt.id,
                    questionId = question.id,
                    selectedOptionIds = selectedOptionIds,
                    timeSpentMs = timeSpentMs,
                    confidence = confidence
                )

                // Update attempt locally
                val updatedAttempt = attempt.copy(
                    answers = attempt.answers + (question.id to UserAnswer(
                        questionId = question.id,
                        selectedOptionIds = selectedOptionIds,
                        isCorrect = false, // Will be calculated in use case
                        timeSpentMs = timeSpentMs,
                        confidence = confidence
                    )),
                    currentQuestionIndex = attempt.currentQuestionIndex + 1
                )
                _currentAttempt.value = updatedAttempt

                // Load next question or complete
                if (updatedAttempt.currentQuestionIndex < attempt.questionIds.size) {
                    loadCurrentQuestion(updatedAttempt, updatedAttempt.currentQuestionIndex)
                } else {
                    completeAttempt()
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to submit answer"
            }
        }
    }

    /** Pause the mock test */
    fun pauseTest() {
        timerJob?.cancel()
        val attempt = _currentAttempt.value ?: return
        val pausedAttempt = attempt.copy(
            isPaused = true,
            pauseStartTime = System.currentTimeMillis()
        )
        viewModelScope.launch {
            // Update in repository
        }
        _currentAttempt.value = pausedAttempt
    }

    /** Resume the mock test */
    fun resumeTest() {
        val attempt = _currentAttempt.value ?: return
        val pauseStart = attempt.pauseStartTime ?: return
        val pausedDuration = System.currentTimeMillis() - pauseStart

        val resumedAttempt = attempt.copy(
            isPaused = false,
            totalPausedTimeMs = attempt.totalPausedTimeMs + pausedDuration,
            pauseStartTime = null
        )
        _currentAttempt.value = resumedAttempt

        val mockTest = _selectedMockTest.value
        if (mockTest != null) {
            val remaining = mockTest.timeLimitMs - (attempt.timeSpentMs + pausedDuration)
            _timeRemainingMs.value = remaining
            startTimer(remaining)
        }
    }

    private fun startTimer(totalMs: Long) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var remaining = totalMs
            while (remaining > 0 && !kotlinx.coroutines.Job().isCancelled) {
                _timeRemainingMs.value = remaining
                kotlinx.coroutines.delay(1000)
                remaining -= 1000
            }
            if (remaining <= 0) {
                autoSubmit()
            }
        }
    }

    private fun autoSubmit() {
        completeAttempt()
    }

    /** Complete the mock test attempt */
    fun completeAttempt() {
        timerJob?.cancel()
        val attempt = _currentAttempt.value ?: return

        viewModelScope.launch {
            try {
                val result = completeMockTestAttemptUseCase.invoke(attempt.id)
                _showResult.value = true
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to complete mock test"
            }
        }
    }

    /** Get the result */
    fun getResult(): MockTestResult? {
        val attempt = _currentAttempt.value ?: return null
        return getMockTestResultUseCase.execute(attempt.id)
    }

    /** Get recent attempts */
    fun getRecentAttempts(limit: Int = 10): List<MockTestAttempt> {
        return getMockTestAttemptsUseCase.recent(limit)
    }

    /** Generate custom mock test */
    fun generateCustomMock(config: MockTestConfig) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val mockTest = generateCustomMockUseCase.invoke(config)
                _selectedMockTest.value = mockTest
                _isLoading.value = false
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to generate custom mock"
                _isLoading.value = false
            }
        }
    }

    // Progress
    val progress: Float
        get() = _currentAttempt.value?.progress ?: 0f

    val answeredCount: Int
        get() = _currentAttempt.value?.answeredCount ?: 0

    val correctCount: Int
        get() = _currentAttempt.value?.correctCount ?: 0

    val totalQuestions: Int
        get() = _selectedMockTest.value?.totalQuestions ?: 0

    val remainingTimeFormatted: String
        get() {
            val ms = _timeRemainingMs.value
            val minutes = ms / 60000
            val seconds = (ms % 60000) / 1000
            return String.format("%02d:%02d", minutes, seconds)
        }

    val isTimeWarning: Boolean
        get() = _timeRemainingMs.value < 5 * 60 * 1000 // 5 minutes

    val isTimeCritical: Boolean
        get() = _timeRemainingMs.value < 1 * 60 * 1000 // 1 minute

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}