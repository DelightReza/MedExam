package com.medexam.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.medexam.app.data.local.entity.PracticeSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PracticeSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: PracticeSessionEntity)

    @Update
    suspend fun update(session: PracticeSessionEntity)

    @Query("SELECT * FROM practice_sessions WHERE id = :id")
    suspend fun getById(id: String): PracticeSessionEntity?

    @Query("SELECT * FROM practice_sessions WHERE mode = :mode ORDER BY startTime DESC")
    suspend fun getByMode(mode: String): List<PracticeSessionEntity>

    @Query("SELECT * FROM practice_sessions ORDER BY startTime DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<PracticeSessionEntity>

    @Query("SELECT * FROM practice_sessions WHERE state IN ('IN_PROGRESS', 'PAUSED')")
    suspend fun getActiveSessions(): List<PracticeSessionEntity>

    @Query("DELETE FROM practice_sessions WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM practice_sessions")
    suspend fun deleteAll()

    @Query("SELECT * FROM practice_sessions WHERE id = :id")
    fun observeById(id: String): Flow<PracticeSessionEntity?>
}