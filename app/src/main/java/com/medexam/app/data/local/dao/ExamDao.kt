package com.medexam.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.medexam.app.data.local.entity.ExamEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(exams: List<ExamEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(exam: ExamEntity)

    @Update
    suspend fun update(exam: ExamEntity)

    @Query("SELECT * FROM exams WHERE id = :id")
    suspend fun getById(id: String): ExamEntity?

    @Query("SELECT * FROM exams WHERE type = :type")
    suspend fun getByType(type: String): List<ExamEntity>

    @Query("SELECT * FROM exams WHERE isActive = 1")
    suspend fun getActive(): List<ExamEntity>

    @Query("SELECT * FROM exams")
    suspend fun getAll(): List<ExamEntity>

    @Query("DELETE FROM exams")
    suspend fun deleteAll()

    @Query("SELECT * FROM exams")
    fun observeAll(): Flow<List<ExamEntity>>
}