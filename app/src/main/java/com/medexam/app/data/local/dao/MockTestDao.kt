package com.medexam.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.medexam.app.data.local.entity.MockTestEntity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MockTestDao {
    // MockTest
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMockTest(mockTest: MockTestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllMockTests(mockTests: List<MockTestEntity>)

    @Query("SELECT * FROM mock_tests WHERE id = :id")
    suspend fun getMockTest(id: String): MockTestEntity?

    @Query("SELECT * FROM mock_tests WHERE type = :type")
    suspend fun getMockTestsByType(type: String): List<MockTestEntity>

    @Query("SELECT * FROM mock_tests WHERE examType = :examType")
    suspend fun getMockTestsForExam(examType: String): List<MockTestEntity>

    @Query("SELECT * FROM mock_tests")
    suspend fun getAllMockTests(): List<MockTestEntity>

    @Query("DELETE FROM mock_tests WHERE id = :id")
    suspend fun deleteMockTest(id: String)

    @Query("DELETE FROM mock_tests")
    suspend fun deleteAllMockTests()

    @Query("SELECT * FROM mock_tests WHERE id = :id")
    fun observeMockTest(id: String): Flow<MockTestEntity?>

    // MockTestAttempt
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: MockTestAttemptEntity)

    @Update
    suspend fun updateAttempt(attempt: MockTestAttemptEntity)

    @Query("SELECT * FROM mock_test_attempts WHERE id = :id")
    suspend fun getAttempt(id: String): MockTestAttemptEntity?

    @Query("SELECT * FROM mock_test_attempts WHERE mockTestId = :mockTestId ORDER BY startTime DESC")
    suspend fun getAttemptsForMockTest(mockTestId: String): List<MockTestAttemptEntity>

    @Query("SELECT * FROM mock_test_attempts ORDER BY startTime DESC LIMIT :limit")
    suspend fun getRecentAttempts(limit: Int): List<MockTestAttemptEntity>

    @Query("SELECT * FROM mock_test_attempts WHERE state IN ('IN_PROGRESS', 'PAUSED')")
    suspend fun getActiveAttempts(): List<MockTestAttemptEntity>

    @Query("SELECT * FROM mock_test_attempts WHERE id = :id")
    fun observeAttempt(id: String): Flow<MockTestAttemptEntity?>

    @Query("SELECT * FROM mock_test_attempts ORDER BY startTime DESC LIMIT :limit")
    fun observeRecentAttempts(limit: Int): Flow<List<MockTestAttemptEntity>>

    // MockTestResult
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: MockTestResultEntity)

    @Query("SELECT * FROM mock_test_results WHERE attemptId = :attemptId")
    suspend fun getResult(attemptId: String): MockTestResultEntity?

    @Query("SELECT * FROM mock_test_results WHERE mockTestId = :mockTestId ORDER BY completedAt DESC")
    suspend fun getResultsForMockTest(mockTestId: String): List<MockTestResultEntity>

    @Query("DELETE FROM mock_test_results WHERE attemptId = :attemptId")
    suspend fun deleteResult(attemptId: String)

    // MockTestConfig
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfig(config: MockTestConfigEntity)

    @Query("SELECT * FROM mock_test_configs WHERE id = :id")
    suspend fun getConfig(id: String): MockTestConfigEntity?

    @Query("SELECT * FROM mock_test_configs")
    suspend fun getAllConfigs(): List<MockTestConfigEntity>

    @Query("DELETE FROM mock_test_configs WHERE id = :id")
    suspend fun deleteConfig(id: String)
}