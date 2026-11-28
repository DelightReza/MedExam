package com.medexam.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.medexam.app.data.local.entity.SessionResultEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionResultDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(result: SessionResultEntity)

    @Query("SELECT * FROM session_results WHERE sessionId = :sessionId")
    suspend fun getBySessionId(sessionId: String): SessionResultEntity?

    @Query("SELECT * FROM session_results ORDER BY completedAt DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<SessionResultEntity>

    @Query("SELECT * FROM session_results WHERE mode = :mode ORDER BY completedAt DESC LIMIT :limit")
    suspend fun getByMode(mode: String, limit: Int): List<SessionResultEntity>

    @Query("DELETE FROM session_results WHERE sessionId = :sessionId")
    suspend fun delete(sessionId: String)

    @Query("DELETE FROM session_results")
    suspend fun deleteAll()

    @Query("SELECT * FROM session_results ORDER BY completedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SessionResultEntity>>
}