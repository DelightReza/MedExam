package com.medexam.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.medexam.app.data.local.entity.QuestionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuestionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(questions: List<QuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(question: QuestionEntity)

    @Update
    suspend fun update(question: QuestionEntity)

    @Query("SELECT * FROM questions WHERE id = :id")
    suspend fun getById(id: String): QuestionEntity?

    @Query("SELECT * FROM questions WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE examType = :examType AND examYear = :year AND examSession = :session")
    suspend fun getByExam(examType: String, year: Int, session: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE subjectId = :subjectId")
    suspend fun getBySubject(subjectId: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE subjectCategory = :category")
    suspend fun getBySubjectCategory(category: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE topic = :topic")
    suspend fun getByTopic(topic: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE difficulty = :difficulty")
    suspend fun getByDifficulty(difficulty: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE type = :type")
    suspend fun getByType(type: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE isBookmarked = 1")
    suspend fun getBookmarked(): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE timesAttempted = 0")
    suspend fun getUnattempted(): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE timesAttempted > 0 AND timesCorrect < timesAttempted")
    suspend fun getIncorrect(): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE stem LIKE '%' || :query || '%' OR explanation LIKE '%' || :query || '%' LIMIT :limit")
    suspend fun search(query: String, limit: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE examType IN (:examTypes) ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomByExams(examTypes: List<String>, limit: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE subjectId IN (:subjectIds) ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomBySubjects(subjectIds: List<String>, limit: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE topic IN (:topics) ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomByTopics(topics: List<String>, limit: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandom(limit: Int): List<QuestionEntity>

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun getTotalCount(): Int

    @Query("SELECT COUNT(*) FROM questions WHERE examType = :examType AND examYear = :year AND examSession = :session")
    suspend fun getCountByExam(examType: String, year: Int, session: String): Int

    @Query("SELECT COUNT(*) FROM questions WHERE subjectId = :subjectId")
    suspend fun getCountBySubject(subjectId: String): Int

    @Query("SELECT COUNT(*) FROM questions WHERE topic = :topic")
    suspend fun getCountByTopic(topic: String): Int

    @Query("SELECT DISTINCT topic FROM questions WHERE subjectId = :subjectId")
    suspend fun getTopicsForSubject(subjectId: String): List<String>

    @Query("SELECT DISTINCT topic FROM questions")
    suspend fun getAllTopics(): List<String>

    @Query("UPDATE questions SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun setBookmarked(id: String, bookmarked: Boolean)

    @Query("UPDATE questions SET timesAttempted = timesAttempted + 1, timesCorrect = timesCorrect + :correct WHERE id = :id")
    suspend fun recordAttempt(id: String, correct: Int)

    @Query("SELECT * FROM questions ORDER BY year DESC, questionNumber ASC LIMIT :limit OFFSET :offset")
    suspend fun getPaged(limit: Int, offset: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE examType IN (:examTypes) ORDER BY year DESC, questionNumber ASC LIMIT :limit OFFSET :offset")
    suspend fun getPagedByExams(examTypes: List<String>, limit: Int, offset: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE subjectId IN (:subjectIds) ORDER BY year DESC, questionNumber ASC LIMIT :limit OFFSET :offset")
    suspend fun getPagedBySubjects(subjectIds: List<String>, limit: Int, offset: Int): List<QuestionEntity>

    @Query("DELETE FROM questions")
    suspend fun deleteAll()

    // Observables
    @Query("SELECT * FROM questions WHERE isBookmarked = 1")
    fun observeBookmarked(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE subjectId = :subjectId")
    fun observeBySubject(subjectId: String): Flow<List<QuestionEntity>>
}