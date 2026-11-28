package com.medexam.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.medexam.app.data.local.entity.ProgressEntity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {
    // UserProgress
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProgress(progress: UserProgressEntity)

    @Query("SELECT * FROM user_progress WHERE userId = :userId")
    suspend fun getUserProgress(userId: String): UserProgressEntity?

    @Query("DELETE FROM user_progress WHERE userId = :userId")
    suspend fun deleteUserProgress(userId: String)

    @Query("SELECT * FROM user_progress WHERE userId = :userId")
    fun observeUserProgress(userId: String): Flow<UserProgressEntity?>

    // SubjectProgress
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjectProgress(progress: SubjectProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSubjectProgress(progressList: List<SubjectProgressEntity>)

    @Query("SELECT * FROM subject_progress WHERE subjectId = :subjectId")
    suspend fun getSubjectProgress(subjectId: String): SubjectProgressEntity?

    @Query("SELECT * FROM subject_progress")
    suspend fun getAllSubjectProgress(): List<SubjectProgressEntity>

    @Query("SELECT * FROM subject_progress WHERE subjectId = :subjectId")
    fun observeSubjectProgress(subjectId: String): Flow<SubjectProgressEntity?>

    @Query("SELECT * FROM subject_progress")
    fun observeAllSubjectProgress(): Flow<List<SubjectProgressEntity>>

    @Query("DELETE FROM subject_progress")
    suspend fun deleteAllSubjectProgress()

    // ExamProgress
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamProgress(progress: ExamProgressEntity)

    @Query("SELECT * FROM exam_progress WHERE examId = :examId")
    suspend fun getExamProgress(examId: String): ExamProgressEntity?

    @Query("SELECT * FROM exam_progress")
    suspend fun getAllExamProgress(): List<ExamProgressEntity>

    @Query("DELETE FROM exam_progress")
    suspend fun deleteAllExamProgress()

    // DailyStat
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyStat(stat: DailyStatEntity)

    @Query("SELECT * FROM daily_stats WHERE date = :date")
    suspend fun getDailyStat(date: Long): DailyStatEntity?

    @Query("SELECT * FROM daily_stats ORDER BY date DESC LIMIT :days")
    suspend fun getRecentDailyStats(days: Int): List<DailyStatEntity>

    @Query("SELECT * FROM daily_stats WHERE date >= :startDate AND date <= :endDate")
    suspend fun getDailyStatsRange(startDate: Long, endDate: Long): List<DailyStatEntity>

    @Query("DELETE FROM daily_stats WHERE date < :cutoffDate")
    suspend fun deleteOldDailyStats(cutoffDate: Long)

    // Achievements
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAchievement(achievement: AchievementEntity)

    @Query("SELECT * FROM achievements")
    suspend fun getAllAchievements(): List<AchievementEntity>

    @Query("SELECT * FROM achievements WHERE id = :id")
    suspend fun getAchievement(id: String): AchievementEntity?

    @Query("DELETE FROM achievements")
    suspend fun deleteAllAchievements()

    // WeakAreas
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeakArea(weakArea: WeakAreaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllWeakAreas(weakAreas: List<WeakAreaEntity>)

    @Query("SELECT * FROM weak_areas ORDER BY accuracy ASC, attempted ASC LIMIT :limit")
    suspend fun getWeakAreas(limit: Int): List<WeakAreaEntity>

    @Query("DELETE FROM weak_areas")
    suspend fun deleteAllWeakAreas()

    // StudyPlan
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyPlan(plan: StudyPlanEntity)

    @Query("SELECT * FROM study_plans WHERE isActive = 1")
    suspend fun getActiveStudyPlan(): StudyPlanEntity?

    @Query("SELECT * FROM study_plans")
    suspend fun getAllStudyPlans(): List<StudyPlanEntity>

    @Query("DELETE FROM study_plans WHERE id = :id")
    suspend fun deleteStudyPlan(id: String)
}