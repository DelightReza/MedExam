package com.medexam.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medexam.app.domain.model.ExamType
import com.medexam.app.domain.model.SubjectCategory
import com.medexam.app.domain.usecase.GetExamsUseCase
import com.medexam.app.domain.usecase.GetSubjectsUseCase
import com.medexam.app.domain.usecase.GetUserProgressUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getExamsUseCase: GetExamsUseCase,
    private val getSubjectsUseCase: GetSubjectsUseCase,
    private val getUserProgressUseCase: GetUserProgressUseCase
) : ViewModel() {

    // UI State
    private val _selectedExam = MutableStateFlow<ExamType>(ExamType.NEET_PG)
    val selectedExam = _selectedExam

    private val _subjects = MutableStateFlow<List<SubjectCategory>>(emptyList())
    val subjects = _subjects

    private val _userProgress = MutableStateFlow<com.medexam.app.domain.model.UserProgress?>(null)
    val userProgress = _userProgress

    // Combined UI state for home screen
    val homeUiState = combine(
        selectedExam,
        subjects,
        userProgress
    ) { exam, subjectList, progress ->
        HomeUiState(
            selectedExam = exam,
            subjects = subjectList,
            userProgress = progress
        )
    }

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            try {
                val exams = getExamsUseCase.getActive()
                // For now, just set the subjects from the enum
                _subjects.value = SubjectCategory.allCategories

                val progress = getUserProgressUseCase.execute()
                _userProgress.value = progress
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun onExamSelected(exam: ExamType) {
        _selectedExam.value = exam
    }

    fun onSubjectSelected(subject: SubjectCategory) {
        // Navigation handled by UI
    }

    fun onPracticeModeSelected(mode: com.medexam.app.domain.model.PracticeMode) {
        // Navigation handled by UI
    }
}

data class HomeUiState(
    val selectedExam: ExamType,
    val subjects: List<SubjectCategory>,
    val userProgress: com.medexam.app.domain.model.UserProgress?
)