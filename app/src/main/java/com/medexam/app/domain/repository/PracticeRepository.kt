package com.medexam.app.domain.repository

import com.medexam.app.domain.model.PracticeSession
import com.medexam.app.domain.model.PracticeMode
import com.medexam.app.domain.model.QuestionFilter
import com.medexam.app.domain.model.SessionResult
import kotlinx.coroutines.flow.Flow

interface PracticeRepository {
    // Session management
    suspend fun createSession(mode: PracticeMode, filter: QuestionFilter, questionIds: List<String>): PracticeSession
    suspend fun getSession(id: String): PracticeSession?
    suspend fun updateSession(session: PracticeSession): PracticeSession
    suspend fun deleteSession(id: String)

    // Answers
    suspend fun submitAnswer(sessionId: String, questionId: String, answer: com.medexam.app.domain.model.UserAnswer)
    suspend fun getAnswer(sessionId: String, questionId: String): com.medexam.app.domain.model.UserAnswer?

    // Results
    suspend fun completeSession(sessionId: String): SessionResult
    suspend fun getSessionResult(sessionId: String): SessionResult?
    suspend fun getRecentResults(limit: Int): List<SessionResult>
    suspend fun getResultsByMode(mode: PracticeMode, limit: Int): List<SessionResult>

    // Observables
    fun observeSession(sessionId: String): Flow<PracticeSession?>
    fun observeRecentResults(limit: Int): Flow<List<SessionResult>>
}