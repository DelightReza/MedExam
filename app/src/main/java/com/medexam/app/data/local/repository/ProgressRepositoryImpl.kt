package com.medexam.app.data.local.repository

import android.content.Context
import com.medexam.app.data.local.dao.ProgressDao
import com.medexam.app.domain.model.*
import com.medexam.app.domain.repository.ProgressRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProgressRepositoryImpl @Inject constructor(
    private val context: Context,
    private val progressDao: ProgressDao
) : ProgressRepository {

    private val _userProgress = MutableStateFlow<UserProgress>(
        UserProgress(userId = "default_user")
    )
    override val observeUserProgress: Flow<UserProgress> = _userProgress.asStateFlow()

    private val _subjectProgressCache = mutableMapOf<String, MutableStateFlow<SubjectProgress?>>()
    private val _dailyStats = MutableStateFlow<List<DailyStat>>(emptyList())
    override val observeDailyStats: Flow<List<DailyStat>> = _dailyStats.asStateFlow()

    private val _weakAreas = MutableStateFlow<List<WeakArea>>(emptyList())
    override val observeWeakAreas: Flow<List<WeakArea>> = _weakAreas.asStateFlow()

    override suspend fun getUserProgress(): UserProgress {
        val entity = progressDao.getUserProgress("default_user")
        val progress = entity?.toDomain() ?: UserProgress(userId = "default_user")
        _userProgress.value = progress
        return progress
    }

    override suspend fun updateUserProgress(progress: UserProgress) {
        val entity = UserProgressEntity.fromDomain(progress)
        progressDao.insertUserProgress(entity)
        _userProgress.value = progress
    }

    override suspend fun resetUserProgress() {
        progressDao.deleteUserProgress("default_user")
        progressDao.deleteAllSubjectProgress()
        progressDao.deleteAllExamProgress()
        progressDao.deleteAllWeakAreas()
        progressDao.deleteOldDailyStats(0)
        _userProgress.value = UserProgress(userId = "default_user")
        _subjectProgressCache.clear()
        _dailyStats.value = emptyList()
        _weakAreas.value = emptyList()
    }

    override suspend fun getSubjectProgress(subjectId: String): SubjectProgress? {
        val entity = progressDao.getSubjectProgress(subjectId)
        return entity?.toDomain()
    }

    override suspend fun getAllSubjectProgress(): List<SubjectProgress> {
        val entities = progressDao.getAllSubjectProgress()
        return entities.map { it.toDomain() }
    }

    override suspend fun updateSubjectProgress(progress: SubjectProgress) {
        val entity = SubjectProgressEntity.fromDomain(progress)
        progressDao.insertSubjectProgress(entity)
        _subjectProgressCache[progress.subjectId]?.value = progress
    }

    override suspend fun getExamProgress(examId: String): ExamProgress? {
        val entity = progressDao.getExamProgress(examId)
        return entity?.toDomain()
    }

    override suspend fun getAllExamProgress(): List<ExamProgress> {
        val entities = progressDao.getAllExamProgress()
        return entities.map { it.toDomain() }
    }

    override suspend fun updateExamProgress(progress: ExamProgress) {
        val entity = ExamProgressEntity.fromDomain(progress)
        progressDao.insertExamProgress(entity)
    }

    override suspend fun getDailyStats(days: Int): List<DailyStat> {
        val entities = progressDao.getRecentDailyStats(days)
        return entities.map { it.toDomain() }
    }

    override suspend fun getTodayStats(): DailyStat? {
        val today = System.currentTimeMillis()
        val entity = progressDao.getDailyStat(today)
        return entity?.toDomain()
    }

    override suspend fun recordDailyActivity(
        questionsAttempted: Int,
        questionsCorrect: Int,
        timeSpentMs: Long,
        subjects: List<String>
    ) {
        val today = System.currentTimeMillis()
        val stat = DailyStat(
            date = today,
            questionsAttempted = questionsAttempted,
            questionsCorrect = questionsCorrect,
            timeSpentMs = timeSpentMs,
            subjectsStudied = subjects,
            sessionsCompleted = 1
        )
        val entity = DailyStatEntity.fromDomain(stat)
        progressDao.insertDailyStat(entity)

        // Update cache
        val current = _dailyStats.value
        val updated = (current + stat).distinctBy { it.date }.sortedByDescending { it.date }
        _dailyStats.value = updated

        // Update user progress
        val userProgress = _userProgress.value
        val newProgress = userProgress.copy(
            totalAttempted = userProgress.totalAttempted + questionsAttempted,
            totalCorrect = userProgress.totalCorrect + questionsCorrect,
            totalTimeSpentMs = userProgress.totalTimeSpentMs + timeSpentMs,
            lastActiveDate = today,
            dailyStats = updated,
            updatedAt = System.currentTimeMillis()
        )
        _userProgress.value = newProgress
        updateUserProgress(newProgress)

        // Update subject progress
        for (subject in subjects) {
            updateSubjectProgressFromActivity(subject, questionsAttempted, questionsCorrect, timeSpentMs)
        }
    }

    private suspend fun updateSubjectProgressFromActivity(
        subjectId: String,
        attempted: Int,
        correct: Int,
        timeSpentMs: Long
    ) {
        var progress = getSubjectProgress(subjectId)
            ?: SubjectProgress(
                subjectId = subjectId,
                subjectName = subjectId,
                totalQuestions = 0,
                attempted = 0,
                correct = 0,
                bookmarked = 0,
                totalTimeSpentMs = 0
            )

        progress = progress.copy(
            attempted = progress.attempted + attempted,
            correct = progress.correct + correct,
            totalTimeSpentMs = progress.totalTimeSpentMs + timeSpentMs,
            lastAttemptedAt = System.currentTimeMillis(),
            masteryLevel = MasteryLevel.fromAccuracy(progress.accuracy, progress.coverage)
        )
        updateSubjectProgress(progress)
    }

    override suspend fun getWeakAreas(limit: Int): List<WeakArea> {
        val entities = progressDao.getWeakAreas(limit)
        return entities.map { it.toDomain() }
    }

    override suspend fun refreshWeakAreas() {
        // Recalculate weak areas from subject progress
        val allProgress = getAllSubjectProgress()
        val weakAreas = mutableListOf<WeakArea>()

        for (subject in allProgress) {
            for (topicEntry in subject.topicProgress) {
                val topicProgress = topicEntry.value
                if (topicProgress.attempted >= 5 && topicProgress.accuracy < 0.5f) {
                    val priority = when {
                        topicProgress.accuracy < 0.3f -> WeakArea.Priority.HIGH
                        topicProgress.accuracy < 0.4f -> WeakArea.Priority.MEDIUM
                        else -> WeakArea.Priority.LOW
                    }
                    weakAreas.add(WeakArea(
                        subjectId = subject.subjectId,
                        subjectName = subject.subjectName,
                        topic = topicProgress.topic,
                        accuracy = topicProgress.accuracy,
                        attempted = topicProgress.attempted,
                        priority = priority
                    ))
                }
            }
        }

        weakAreas.sortBy { it.priority.ordinal }.reversed()
        val entities = weakAreas.map { WeakAreaEntity.fromDomain(it) }
        progressDao.deleteAllWeakAreas()
        progressDao.insertAllWeakAreas(entities)
        _weakAreas.value = weakAreas
    }

    override suspend fun getAchievements(): List<Achievement> {
        val entities = progressDao.getAllAchievements()
        return entities.map { it.toDomain() }
    }

    override suspend fun unlockAchievement(achievement: Achievement) {
        val entity = AchievementEntity.fromDomain(achievement)
        progressDao.insertAchievement(entity)
    }

    override suspend fun checkAndUnlockAchievements() {
        val userProgress = _userProgress.value
        val achievements = getAchievements()
        val unlockedIds = achievements.map { it.id }.toSet()

        // Define achievements
        val allAchievements = listOf(
            Achievement(
                id = "first_question",
                title = "First Steps",
                description = "Answer your first question",
                iconName = "ic_first_steps",
                unlockedAt = 0,
                category = Achievement.AchievementCategory.VOLUME
            ),
            Achievement(
                id = "streak_7",
                title = "Week Warrior",
                description = "Maintain a 7-day streak",
                iconName = "ic_streak_7",
                unlockedAt = 0,
                category = Achievement.AchievementCategory.STREAK
            ),
            Achievement(
                id = "streak_30",
                title = "Monthly Master",
                description = "Maintain a 30-day streak",
                iconName = "ic_streak_30",
                unlockedAt = 0,
                category = Achievement.AchievementCategory.STREAK
            ),
            Achievement(
                id = "accuracy_80",
                title = "Sharp Shooter",
                description = "Achieve 80% accuracy over 100 questions",
                iconName = "ic_accuracy_80",
                unlockedAt = 0,
                category = Achievement.AchievementCategory.ACCURACY
            ),
            Achievement(
                id = "volume_1000",
                title = "Question Crusher",
                description = "Attempt 1000 questions",
                iconName = "ic_volume_1000",
                unlockedAt = 0,
                category = Achievement.AchievementCategory.VOLUME
            )
        )

        for (achievement in allAchievements) {
            if (achievement.id !in unlockedIds) {
                var shouldUnlock = false
                when (achievement.id) {
                    "first_question" -> shouldUnlock = userProgress.totalAttempted >= 1
                    "streak_7" -> shouldUnlock = userProgress.streakDays >= 7
                    "streak_30" -> shouldUnlock = userProgress.streakDays >= 30
                    "accuracy_80" -> shouldUnlock = userProgress.totalAttempted >= 100 && userProgress.overallAccuracy >= 0.8f
                    "volume_1000" -> shouldUnlock = userProgress.totalAttempted >= 1000
                }
                if (shouldUnlock) {
                    val unlocked = achievement.copy(unlockedAt = System.currentTimeMillis())
                    unlockAchievement(unlocked)
                }
            }
        }
    }

    override suspend fun getActiveStudyPlan(): StudyPlan? {
        val entity = progressDao.getActiveStudyPlan()
        return entity?.toDomain()
    }

    override suspend fun saveStudyPlan(plan: StudyPlan) {
        val entity = StudyPlanEntity.fromDomain(plan)
        progressDao.insertStudyPlan(entity)
    }

    override suspend fun deleteStudyPlan(id: String) {
        progressDao.deleteStudyPlan(id)
    }

    override fun observeSubjectProgress(subjectId: String): Flow<SubjectProgress?> {
        val flow = _subjectProgressCache.getOrPut(subjectId) {
            MutableStateFlow(getSubjectProgress(subjectId))
        }
        return flow.asStateFlow()
    }
}