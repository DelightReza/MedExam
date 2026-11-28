package com.medexam.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medexam.app.domain.model.*
import com.medexam.app.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val getUserProgressUseCase: GetUserProgressUseCase,
    private val getSubjectProgressUseCase: GetSubjectProgressUseCase,
    private val getExamProgressUseCase: GetExamProgressUseCase,
    private val getDailyStatsUseCase: GetDailyStatsUseCase,
    private val getWeakAreasUseCase: GetWeakAreasUseCase,
    private val getAchievementsUseCase: GetAchievementsUseCase,
    private val checkAndUnlockAchievementsUseCase: GetAchievementsUseCase
) : ViewModel() {

    // UI State
    private val _selectedTab = MutableStateFlow<ProgressTab>(ProgressTab.OVERVIEW)
    val selectedTab = _selectedTab

    private val _timeRange = MutableStateFlow<Int>(30)
    val timeRange = _timeRange

    // Data flows
    val userProgress = getUserProgressUseCase().distinctUntilChanged()
    val subjectProgress = getSubjectProgressUseCase.getAll().distinctUntilChanged()
    val examProgress = getExamProgressUseCase.getAll().distinctUntilChanged()
    val dailyStats = getDailyStatsUseCase(30).distinctUntilChanged()
    val weakAreas = getWeakAreasUseCase(10).distinctUntilChanged()
    val achievements = getAchievementsUseCase().distinctUntilChanged()

    // Combined state for each tab
    val overviewState = combine(userProgress, dailyStats, weakAreas) { progress, stats, weak ->
        OverviewState(progress = progress, dailyStats = stats, weakAreas = weak)
    }

    val subjectsState = combine(subjectProgress, userProgress) { subjects, user ->
        SubjectsState(subjects = subjects, overallAccuracy = user.overallAccuracy)
    }

    val examsState = examProgress.map { ExamsState(it) }

    val calendarState = dailyStats.map { CalendarState(it) }

    val achievementsState = achievements.map { AchievementsState(it) }

    init {
        checkAchievements()
    }

    fun onTabSelected(tab: ProgressTab) {
        _selectedTab.value = tab
    }

    fun onTimeRangeChanged(days: Int) {
        _timeRange.value = days
    }

    fun refreshWeakAreas() {
        getWeakAreasUseCase.refresh()
    }

    private fun checkAchievements() {
        viewModelScope.launch {
            checkAndUnlockAchievementsUseCase.checkAndUnlock()
        }
    }

    enum class ProgressTab {
        OVERVIEW, SUBJECTS, EXAMS, CALENDAR, ACHIEVEMENTS
    }

    data class OverviewState(
        val progress: UserProgress,
        val dailyStats: List<DailyStat>,
        val weakAreas: List<WeakArea>
    )

    data class SubjectsState(
        val subjects: List<SubjectProgress>,
        val overallAccuracy: Float
    )

    data class ExamsState(
        val exams: List<ExamProgress>
    )

    data class CalendarState(
        val dailyStats: List<DailyStat>
    )

    data class AchievementsState(
        val achievements: List<Achievement>
    )
}