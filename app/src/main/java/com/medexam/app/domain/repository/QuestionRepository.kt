package com.medexam.app.domain.repository

import com.medexam.app.domain.model.Exam
import com.medexam.app.domain.model.Question
import com.medexam.app.domain.model.QuestionFilter
import com.medexam.app.domain.model.Subject
import kotlinx.coroutines.flow.Flow

interface QuestionRepository {
    // Questions
    suspend fun getQuestion(id: String): Question?
    suspend fun getQuestions(ids: List<String>): List<Question>
    suspend fun getQuestions(filter: QuestionFilter, limit: Int, offset: Int): List<Question>
    suspend fun getQuestionsCount(filter: QuestionFilter): Int
    suspend fun getRandomQuestions(filter: QuestionFilter, count: Int): List<Question>

    // Search
    suspend fun searchQuestions(query: String, limit: Int): List<Question>

    // Bookmarks
    suspend fun getBookmarkedQuestions(): List<Question>
    suspend fun toggleBookmark(questionId: String): Boolean
    suspend fun isBookmarked(questionId: String): Boolean

    // Attempts
    suspend fun recordAttempt(questionId: String, isCorrect: Boolean, timeSpentMs: Long)
    suspend fun getAttemptStats(questionId: String): AttemptStats?

    // Exams
    suspend fun getAllExams(): List<Exam>
    suspend fun getExamsByType(type: com.medexam.app.domain.model.ExamType): List<Exam>
    suspend fun getActiveExams(): List<Exam>

    // Subjects
    suspend fun getAllSubjects(): List<Subject>
    suspend fun getSubjectsByCategory(category: com.medexam.app.domain.model.SubjectCategory): List<Subject>
    suspend fun getSubject(id: String): Subject?

    // Topics
    suspend fun getTopicsForSubject(subjectId: String): List<String>
    suspend fun getAllTopics(): List<String>

    // Observables
    fun observeQuestions(filter: QuestionFilter): Flow<List<Question>>
    fun observeBookmarkedQuestions(): Flow<List<Question>>
    fun observeSubjectProgress(subjectId: String): Flow<com.medexam.app.domain.model.SubjectProgress?>
}

data class AttemptStats(
    val questionId: String,
    val timesAttempted: Int,
    val timesCorrect: Int,
    val averageTimeMs: Long,
    val lastAttemptedAt: Long
)