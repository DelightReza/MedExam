package com.medexam.app.domain.usecase

import com.medexam.app.domain.model.Achievement
import com.medexam.app.domain.model.DailyStat
import com.medexam.app.domain.model.ExamProgress
import com.medexam.app.domain.model.StudyPlan
import com.medexam.app.domain.model.SubjectProgress
import com.medexam.app.domain.model.UserProgress
import com.medexam.app.domain.model.WeakArea
import com.medexam.app.domain.repository.ProgressRepository
import kotlinx.coroutines.flow.Flow

class GetUserProgressUseCase @javax.inject.Inject constructor(
    private val repository: ProgressRepository
) {
    operator fun invoke(): Flow<UserProgress> {
        return repository.observeUserProgress()
    }

    suspend fun execute(): UserProgress {
        return repository.getUserProgress()
    }
}

class GetSubjectProgressUseCase @javax.inject.Inject constructor(
    private val repository: ProgressRepository
) {
    operator fun invoke(subjectId: String): Flow<SubjectProgress?> {
        return repository.observeSubjectProgress(subjectId)
    }

    suspend fun execute(subjectId: String): SubjectProgress? {
        return repository.getSubjectProgress(subjectId)
    }

    suspend fun getAll(): List<SubjectProgress> {
        return repository.getAllSubjectProgress()
    }
}

class GetExamProgressUseCase @javax.inject.Inject constructor(
    private val repository: ProgressRepository
) {
    suspend fun execute(examId: String): ExamProgress? {
        return repository.getExamProgress(examId)
    }

    suspend fun getAll(): List<ExamProgress> {
        return repository.getAllExamProgress()
    }
}

class GetDailyStatsUseCase @javax.inject.Inject constructor(
    private val repository: ProgressRepository
) {
    operator fun invoke(days: Int = 30): Flow<List<DailyStat>> {
        return repository.observeDailyStats(days)
    }

    suspend fun execute(days: Int = 30): List<DailyStat> {
        return repository.getDailyStats(days)
    }

    suspend fun getToday(): DailyStat? {
        return repository.getTodayStats()
    }
}

class RecordDailyActivityUseCase @javax.inject.Inject constructor(
    private val repository: ProgressRepository
) {
    suspend fun invoke(
        questionsAttempted: Int,
        questionsCorrect: Int,
        timeSpentMs: Long,
        subjects: List<String>
    ) {
        repository.recordDailyActivity(questionsAttempted, questionsCorrect, timeSpentMs, subjects)
    }
}

class GetWeakAreasUseCase @javax.inject.Inject constructor(
    private val repository: ProgressRepository
) {
    operator fun invoke(): Flow<List<WeakArea>> {
        return repository.observeWeakAreas()
    }

    suspend fun execute(limit: Int = 10): List<WeakArea> {
        return repository.getWeakAreas(limit)
    }

    suspend fun refresh() {
        repository.refreshWeakAreas()
    }
}

class GetAchievementsUseCase @javax.inject.Inject constructor(
    private val repository: ProgressRepository
) {
    suspend fun invoke(): List<Achievement> {
        return repository.getAchievements()
    }

    suspend fun checkAndUnlock() {
        repository.checkAndUnlockAchievements()
    }
}

class GetStudyPlanUseCase @javax.inject.Inject constructor(
    private val repository: ProgressRepository
) {
    suspend fun getActive(): StudyPlan? {
        return repository.getActiveStudyPlan()
    }
}

class SaveStudyPlanUseCase @javax.inject.Inject constructor(
    private val repository: ProgressRepository
) {
    suspend fun invoke(plan: StudyPlan) {
        repository.saveStudyPlan(plan)
    }
}

class DeleteStudyPlanUseCase @javax.inject.Inject constructor(
    private val repository: ProgressRepository
) {
    suspend fun invoke(id: String) {
        repository.deleteStudyPlan(id)
    }
}