package com.medexam.app.domain.repository

import com.medexam.app.domain.model.Achievement
import com.medexam.app.domain.model.DailyStat
import com.medexam.app.domain.model.ExamProgress
import com.medexam.app.domain.model.SubjectProgress
import com.medexam.app.domain.model.UserProgress
import com.medexam.app.domain.model.WeakArea
import kotlinx.coroutines.flow.Flow

interface ProgressRepository {
    // User Progress
    suspend fun getUserProgress(): UserProgress
    suspend fun updateUserProgress(progress: UserProgress)
    suspend fun resetUserProgress()

    // Subject Progress
    suspend fun getSubjectProgress(subjectId: String): SubjectProgress?
    suspend fun getAllSubjectProgress(): List<SubjectProgress>
    suspend fun updateSubjectProgress(progress: SubjectProgress)

    // Exam Progress
    suspend fun getExamProgress(examId: String): ExamProgress?
    suspend fun getAllExamProgress(): List<ExamProgress>
    suspend fun updateExamProgress(progress: ExamProgress)

    // Daily Stats
    suspend fun getDailyStats(days: Int): List<DailyStat>
    suspend fun getTodayStats(): DailyStat?
    suspend fun recordDailyActivity(questionsAttempted: Int, questionsCorrect: Int, timeSpentMs: Long, subjects: List<String>)

    // Weak Areas
    suspend fun getWeakAreas(limit: Int): List<WeakArea>
    suspend fun refreshWeakAreas()

    // Achievements
    suspend fun getAchievements(): List<Achievement>
    suspend fun unlockAchievement(achievement: Achievement)
    suspend fun checkAndUnlockAchievements()

    // Study Plan
    suspend fun getActiveStudyPlan(): com.medexam.app.domain.model.StudyPlan?
    suspend fun saveStudyPlan(plan: com.medexam.app.domain.model.StudyPlan)
    suspend fun deleteStudyPlan(id: String)

    // Observables
    fun observeUserProgress(): Flow<UserProgress>
    fun observeSubjectProgress(subjectId: String): Flow<SubjectProgress?>
    fun observeDailyStats(days: Int): Flow<List<DailyStat>>
    fun observeWeakAreas(): Flow<List<WeakArea>>
}