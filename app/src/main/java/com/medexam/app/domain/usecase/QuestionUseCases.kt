package com.medexam.app.domain.usecase

import com.medexam.app.domain.model.Exam
import com.medexam.app.domain.model.Question
import com.medexam.app.domain.model.QuestionFilter
import com.medexam.app.domain.model.Subject
import com.medexam.app.domain.repository.QuestionRepository
import kotlinx.coroutines.flow.Flow

class GetQuestionsUseCase @javax.inject.Inject constructor(
    private val repository: QuestionRepository
) {
    operator fun invoke(filter: QuestionFilter, limit: Int = 20, offset: Int = 0): Flow<List<Question>> {
        return repository.observeQuestions(filter)
    }

    suspend fun execute(filter: QuestionFilter, limit: Int = 20, offset: Int = 0): List<Question> {
        return repository.getQuestions(filter, limit, offset)
    }
}

class GetQuestionCountUseCase @javax.inject.Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun invoke(filter: QuestionFilter): Int {
        return repository.getQuestionsCount(filter)
    }
}

class GetRandomQuestionsUseCase @javax.inject.Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun invoke(filter: QuestionFilter, count: Int): List<Question> {
        return repository.getRandomQuestions(filter, count)
    }
}

class SearchQuestionsUseCase @javax.inject.Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun invoke(query: String, limit: Int = 20): List<Question> {
        return repository.searchQuestions(query, limit)
    }
}

class GetQuestionUseCase @javax.inject.Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun invoke(id: String): Question? {
        return repository.getQuestion(id)
    }
}

class GetQuestionsByIdsUseCase @javax.inject.Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun invoke(ids: List<String>): List<Question> {
        return repository.getQuestions(ids)
    }
}

class ToggleBookmarkUseCase @javax.inject.Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun invoke(questionId: String): Boolean {
        return repository.toggleBookmark(questionId)
    }
}

class IsBookmarkedUseCase @javax.inject.Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun invoke(questionId: String): Boolean {
        return repository.isBookmarked(questionId)
    }
}

class GetBookmarkedQuestionsUseCase @javax.inject.Inject constructor(
    private val repository: QuestionRepository
) {
    operator fun invoke(): Flow<List<Question>> {
        return repository.observeBookmarkedQuestions()
    }

    suspend fun execute(): List<Question> {
        return repository.getBookmarkedQuestions()
    }
}

class RecordAttemptUseCase @javax.inject.Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun invoke(questionId: String, isCorrect: Boolean, timeSpentMs: Long) {
        repository.recordAttempt(questionId, isCorrect, timeSpentMs)
    }
}

class GetExamsUseCase @javax.inject.Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun invoke(): List<Exam> {
        return repository.getAllExams()
    }

    suspend fun getByType(type: com.medexam.app.domain.model.ExamType): List<Exam> {
        return repository.getExamsByType(type)
    }

    suspend fun getActive(): List<Exam> {
        return repository.getActiveExams()
    }
}

class GetSubjectsUseCase @javax.inject.Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun invoke(): List<Subject> {
        return repository.getAllSubjects()
    }

    suspend fun getByCategory(category: com.medexam.app.domain.model.SubjectCategory): List<Subject> {
        return repository.getSubjectsByCategory(category)
    }
}

class GetTopicsUseCase @javax.inject.Inject constructor(
    private val repository: QuestionRepository
) {
    suspend fun forSubject(subjectId: String): List<String> {
        return repository.getTopicsForSubject(subjectId)
    }

    suspend fun all(): List<String> {
        return repository.getAllTopics()
    }
}