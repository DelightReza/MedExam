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
class PracticeViewModel @Inject constructor(
    private val createPracticeSessionUseCase: CreatePracticeSessionUseCase,
    private val getPracticeSessionUseCase: GetPracticeSessionUseCase,
    private val updatePracticeSessionUseCase: UpdatePracticeSessionUseCase,
    private val submitAnswerUseCase: SubmitAnswerUseCase,
    private val completePracticeSessionUseCase: CompletePracticeSessionUseCase,
    private val getSessionResultUseCase: GetSessionResultUseCase,
    private val getQuestionsByIdsUseCase: GetQuestionsByIdsUseCase,
    private val getQuestionUseCase: GetQuestionUseCase,
    private val recordDailyActivityUseCase: RecordDailyActivityUseCase
) : ViewModel() {

    // Session state
    private val _session = MutableStateFlow<PracticeSession?>(null)
    val session = _session.distinctUntilChanged()

    private val _currentQuestion = MutableStateFlow<Question?>(null)
    val currentQuestion = _currentQuestion.distinctUntilChanged()

    private val _showExplanation = MutableStateFlow(false)
    val showExplanation = _showExplanation

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error = _error

    // Session configuration
    private var currentConfig: SessionConfig? = null

    data class SessionConfig(
        val mode: PracticeMode,
        val filter: QuestionFilter,
        val questionCount: Int,
        val isTimed: Boolean,
        val timeLimitMinutes: Int
    )

    /** Start a new practice session */
    fun startSession(config: SessionConfig) {
        _isLoading.value = true
        _error.value = null
        currentConfig = config

        viewModelScope.launch {
            try {
                val session = createPracticeSessionUseCase(
                    mode = config.mode,
                    filter = config.filter,
                    questionCount = config.questionCount,
                    isTimed = config.isTimed,
                    timeLimitMinutes = config.timeLimitMinutes
                )
                _session.value = session
                loadCurrentQuestion(session)
                _isLoading.value = false
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to start session"
                _isLoading.value = false
            }
        }
    }

    /** Resume an existing session */
    fun resumeSession(sessionId: String) {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val session = getPracticeSessionUseCase.execute(sessionId)
                if (session != null) {
                    _session.value = session
                    loadCurrentQuestion(session)
                }
                _isLoading.value = false
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to resume session"
                _isLoading.value = false
            }
        }
    }

    private fun loadCurrentQuestion(session: PracticeSession) {
        session.currentQuestionId?.let { qid ->
            viewModelScope.launch {
                try {
                    val question = getQuestionUseCase.invoke(qid)
                    _currentQuestion.value = question
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    /** Submit answer for current question */
    fun submitAnswer(
        selectedOptionIds: List<String>,
        timeSpentMs: Long,
        confidence: UserAnswer.ConfidenceLevel = UserAnswer.ConfidenceLevel.MEDIUM
    ) {
        val session = _session.value ?: return
        val question = _currentQuestion.value ?: return

        viewModelScope.launch {
            try {
                val answer = submitAnswerUseCase(
                    sessionId = session.id,
                    questionId = question.id,
                    selectedOptionIds = selectedOptionIds,
                    timeSpentMs = timeSpentMs,
                    confidence = confidence
                )

                // Update session locally
                val updatedSession = session.copy(
                    answers = session.answers + (question.id to answer),
                    currentQuestionIndex = session.currentQuestionIndex + 1
                )
                _session.value = updatedSession

                // Show explanation
                _showExplanation.value = true

                // Load next question or complete
                if (updatedSession.canGoNext) {
                    loadNextQuestion(updatedSession)
                } else {
                    completeSession()
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to submit answer"
            }
        }
    }

    private fun loadNextQuestion(session: PracticeSession) {
        session.currentQuestionId?.let { qid ->
            viewModelScope.launch {
                try {
                    val question = getQuestionUseCase.invoke(qid)
                    _currentQuestion.value = question
                    _showExplanation.value = false
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    /** Go to previous question */
    fun goToPrevious() {
        val session = _session.value ?: return
        if (!session.canGoPrevious) return

        val previousIndex = session.currentQuestionIndex - 1
        val previousQid = session.questionIds[previousIndex]

        viewModelScope.launch {
            try {
                val question = getQuestionUseCase.invoke(previousQid)
                val updatedSession = session.copy(currentQuestionIndex = previousIndex)
                _session.value = updatedSession
                _currentQuestion.value = question
                _showExplanation.value = false
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /** Go to next question (without answering) */
    fun goToNext() {
        val session = _session.value ?: return
        if (!session.canGoNext) return

        val nextIndex = session.currentQuestionIndex + 1
        val nextQid = session.questionIds[nextIndex]

        viewModelScope.launch {
            try {
                val question = getQuestionUseCase.invoke(nextQid)
                val updatedSession = session.copy(currentQuestionIndex = nextIndex)
                _session.value = updatedSession
                _currentQuestion.value = question
                _showExplanation.value = false
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /** Jump to specific question index */
    fun jumpToQuestion(index: Int) {
        val session = _session.value ?: return
        if (index < 0 || index >= session.questionIds.size) return

        val qid = session.questionIds[index]

        viewModelScope.launch {
            try {
                val question = getQuestionUseCase.invoke(qid)
                val updatedSession = session.copy(currentQuestionIndex = index)
                _session.value = updatedSession
                _currentQuestion.value = question
                _showExplanation.value = false
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /** Toggle explanation visibility */
    fun toggleExplanation() {
        _showExplanation.value = !_showExplanation.value
    }

    /** Complete the session and show results */
    fun completeSession() {
        val session = _session.value ?: return

        viewModelScope.launch {
            try {
                val result = completePracticeSessionUseCase.invoke(session.id)

                // Record daily activity
                recordDailyActivityUseCase(
                    questionsAttempted = result.attempted,
                    questionsCorrect = result.correct,
                    timeSpentMs = result.timeSpentMs,
                    subjects = result.subjectBreakdown.keys.toList()
                )

                _session.value = session.copy(state = SessionState.COMPLETED)
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to complete session"
            }
        }
    }

    /** Abandon session without completing */
    fun abandonSession() {
        val session = _session.value ?: return
        val updatedSession = session.copy(state = SessionState.ABANDONED)
        viewModelScope.launch {
            updatePracticeSessionUseCase.invoke(updatedSession)
            _session.value = updatedSession
        }
    }

    /** Get session result */
    fun getResult(): SessionResult? {
        val session = _session.value ?: return null
        return getSessionResultUseCase.execute(session.id)
    }

    /** Get progress percentage */
    val progress: Float
        get() = _session.value?.progress ?: 0f

    /** Get answered count */
    val answeredCount: Int
        get() = _session.value?.answeredCount ?: 0

    /** Get correct count */
    val correctCount: Int
        get() = _session.value?.correctCount ?: 0

    /** Check if session is completed */
    val isCompleted: Boolean
        get() = _session.value?.isCompleted == true
}