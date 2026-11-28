package com.medexam.app.data.local.repository

import android.content.Context
import com.medexam.app.data.local.dao.*
import com.medexam.app.data.local.entity.*
import com.medexam.app.domain.model.*
import com.medexam.app.domain.repository.QuestionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuestionRepositoryImpl @Inject constructor(
    private val context: Context,
    private val questionDao: QuestionDao,
    private val subjectDao: SubjectDao,
    private val examDao: ExamDao,
    private val practiceSessionDao: PracticeSessionDao,
    private val sessionResultDao: SessionResultDao
) : QuestionRepository {

    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    private val assetQuestionsCache = mutableMapOf<String, Question>()
    private val assetIndexCache: PyqIndex? = null

    override suspend fun getQuestion(id: String): Question? {
        // First check Room database
        val entity = questionDao.getById(id)
        if (entity != null) return entity.toDomain()

        // Then check asset cache
        return loadQuestionFromAssets(id)
    }

    override suspend fun getQuestions(ids: List<String>): List<Question> {
        val entities = questionDao.getByIds(ids)
        val result = mutableListOf<Question>()
        result.addAll(entities.map { it.toDomain() })

        // Load any missing from assets
        val missingIds = ids.filter { id -> !entities.any { it.id == id } }
        for (id in missingIds) {
            loadQuestionFromAssets(id)?.let { result.add(it) }
        }
        return result
    }

    override suspend fun getQuestions(filter: QuestionFilter, limit: Int, offset: Int): List<Question> {
        // Build query based on filter
        val entities = when {
            filter.exams.isNotEmpty() && filter.subjects.isEmpty() && filter.topics.isEmpty() ->
                questionDao.getPagedByExams(filter.exams.map { it.id }, limit, offset)
            filter.subjects.isNotEmpty() && filter.exams.isEmpty() && filter.topics.isEmpty() ->
                questionDao.getPagedBySubjects(filter.subjects.map { it.id }, limit, offset)
            filter.topics.isNotEmpty() ->
                questionDao.getRandomByTopics(filter.topics, limit) // Simplified
            else ->
                questionDao.getPaged(limit, offset)
        }
        return entities.map { it.toDomain() }
    }

    override suspend fun getQuestionsCount(filter: QuestionFilter): Int {
        return when {
            filter.exams.isNotEmpty() && filter.subjects.isEmpty() ->
                // Would need a count query for exams
                0
            filter.subjects.isNotEmpty() && filter.exams.isEmpty() ->
                filter.subjects.sumOf { questionDao.getCountBySubject(it.id) }
            else ->
                questionDao.getTotalCount()
        }
    }

    override suspend fun getRandomQuestions(filter: QuestionFilter, count: Int): List<Question> {
        val entities = when {
            filter.exams.isNotEmpty() && filter.subjects.isEmpty() ->
                questionDao.getRandomByExams(filter.exams.map { it.id }, count)
            filter.subjects.isNotEmpty() && filter.exams.isEmpty() ->
                questionDao.getRandomBySubjects(filter.subjects.map { it.id }, count)
            filter.topics.isNotEmpty() ->
                questionDao.getRandomByTopics(filter.topics, count)
            else ->
                questionDao.getRandom(count)
        }
        return entities.map { it.toDomain() }
    }

    override suspend fun searchQuestions(query: String, limit: Int): List<Question> {
        val entities = questionDao.search(query, limit)
        return entities.map { it.toDomain() }
    }

    override suspend fun getBookmarkedQuestions(): List<Question> {
        val entities = questionDao.getBookmarked()
        return entities.map { it.toDomain() }
    }

    override suspend fun toggleBookmark(questionId: String): Boolean {
        val question = getQuestion(questionId) ?: return false
        val newBookmarked = !question.isBookmarked
        questionDao.setBookmarked(questionId, newBookmarked)
        return newBookmarked
    }

    override suspend fun isBookmarked(questionId: String): Boolean {
        val question = getQuestion(questionId)
        return question?.isBookmarked == true
    }

    override suspend fun recordAttempt(questionId: String, isCorrect: Boolean, timeSpentMs: Long) {
        questionDao.recordAttempt(questionId, if (isCorrect) 1 else 0)
    }

    override suspend fun getAttemptStats(questionId: String): AttemptStats? {
        val entity = questionDao.getById(questionId)
        return entity?.let {
            AttemptStats(
                questionId = it.id,
                timesAttempted = it.timesAttempted,
                timesCorrect = it.timesCorrect,
                averageTimeMs = 0, // Would need separate tracking
                lastAttemptedAt = it.updatedAt
            )
        }
    }

    override suspend fun getAllExams(): List<Exam> {
        val entities = examDao.getAll()
        return entities.map { it.toDomain() }
    }

    override suspend fun getExamsByType(type: ExamType): List<Exam> {
        val entities = examDao.getByType(type.id)
        return entities.map { it.toDomain() }
    }

    override suspend fun getActiveExams(): List<Exam> {
        val entities = examDao.getActive()
        return entities.map { it.toDomain() }
    }

    override suspend fun getAllSubjects(): List<Subject> {
        val entities = subjectDao.getAll()
        return entities.map { it.toDomain() }
    }

    override suspend fun getSubjectsByCategory(category: SubjectCategory): List<Subject> {
        val entities = subjectDao.getByCategory(category.id)
        return entities.map { it.toDomain() }
    }

    override suspend fun getSubject(id: String): Subject? {
        val entity = subjectDao.getById(id)
        return entity?.toDomain()
    }

    override suspend fun getTopicsForSubject(subjectId: String): List<String> {
        return questionDao.getTopicsForSubject(subjectId)
    }

    override suspend fun getAllTopics(): List<String> {
        return questionDao.getAllTopics()
    }

    override fun observeQuestions(filter: QuestionFilter): Flow<List<Question>> {
        // Simplified - would need more complex query building
        return questionDao.observeBySubject(filter.subjects.firstOrNull()?.id ?: "")
            .map { it.map { it.toDomain() } }
    }

    override fun observeBookmarkedQuestions(): Flow<List<Question>> {
        return questionDao.observeBookmarked()
            .map { it.map { it.toDomain() } }
    }

    override fun observeSubjectProgress(subjectId: String): Flow<SubjectProgress?> {
        // Would need ProgressDao
        return flow { emit(null) }
    }

    /** Load questions from assets (new JSON structure) */
    private suspend fun loadQuestionFromAssets(qid: String): Question? = withContext(Dispatchers.IO) {
        // Check cache first
        assetQuestionsCache[qid]?.let { return@withContext it }

        // Load index first to find the file path
        val index = loadPyqIndex() ?: return@withContext null
        val entry = index.getByQid(qid) ?: return@withContext null

        val file = context.assets.open(entry.jsonPath)
        val jsonStr = file.bufferedReader().readText()
        file.close()

        val pyqQuestion = json.decodeFromString<PyqQuestion>(jsonStr)
        val question = pyqQuestionToDomain(pyqQuestion)

        assetQuestionsCache[qid] = question
        question
    }

    /** Load the PYQ index from assets */
    private suspend fun loadPyqIndex(): PyqIndex? = withContext(Dispatchers.IO) {
        assetIndexCache?.let { return@withContext it }
        try {
            val file = context.assets.open("content/pyqs/index.json")
            val jsonStr = file.bufferedReader().readText()
            file.close()
            json.decodeFromString<PyqIndex>(jsonStr)
        } catch (e: Exception) {
            null
        }
    }

    /** Convert PyqQuestion to domain Question */
    private fun pyqQuestionToDomain(pyq: PyqQuestion): Question {
        val options = pyq.options.map { opt ->
            Option(
                id = opt.id,
                text = opt.text,
                isCorrect = opt.isCorrect,
                explanation = opt.explanation
            )
        }

        return Question(
            id = pyq.qid,
            exam = Exam(
                type = pyq.exam,
                year = pyq.year,
                session = pyq.session
            ),
            subject = Subject(
                id = pyq.subject.id,
                category = pyq.subject,
                name = pyq.subjectName,
                shortName = pyq.subject.id.uppercase()
            ),
            topic = pyq.topic,
            subtopic = pyq.subtopic ?: "",
            type = pyq.format,
            difficulty = pyq.difficulty,
            stem = pyq.stem,
            options = options,
            explanation = pyq.explanation,
            references = emptyList(),
            tags = pyq.highYieldTags + pyq.repeatTags,
            year = pyq.year,
            questionNumber = pyq.questionNumberInTest,
            isBookmarked = false,
            timesAttempted = 0,
            timesCorrect = 0
        )
    }
}