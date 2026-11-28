package com.medexam.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class QuestionType(val id: String, val displayName: String) {
    SINGLE_BEST_ANSWER("sba", "Single Best Answer"),
    MULTIPLE_TRUE_FALSE("mtf", "Multiple True/False"),
    MATCHING("matching", "Matching"),
    ASSERTION_REASON("assertion_reason", "Assertion-Reason"),
    IMAGE_BASED("image_based", "Image Based"),
    CLINICAL_VIGNETTE("clinical_vignette", "Clinical Vignette"),
    EXTENDED_MATCHING("extended_matching", "Extended Matching Items");
}

@Serializable
enum class Difficulty(val id: String, val displayName: String, val weight: Int) {
    EASY("easy", "Easy", 1),
    MEDIUM("medium", "Medium", 2),
    HARD("hard", "Hard", 3),
    VERY_HARD("very_hard", "Very Hard", 4);
}

@Serializable
data class Option(
    val id: String,
    val text: String,
    val isCorrect: Boolean = false,
    val explanation: String = ""
)

@Serializable
data class Question(
    val id: String,
    val exam: Exam,
    val subject: Subject,
    val topic: String,
    val subtopic: String = "",
    val type: QuestionType = QuestionType.SINGLE_BEST_ANSWER,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val stem: String,
    val options: List<Option>,
    val explanation: String,
    val references: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val year: Int,
    val questionNumber: Int = 0,
    val isBookmarked: Boolean = false,
    val timesAttempted: Int = 0,
    val timesCorrect: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val correctOptions: List<Option>
        get() = options.filter { it.isCorrect }

    val isAnswered: Boolean
        get() = timesAttempted > 0

    val accuracy: Float
        get() = if (timesAttempted > 0) timesCorrect.toFloat() / timesAttempted else 0f

    val formattedStem: String
        get() = stem.trim()

    fun getOptionById(id: String): Option? = options.find { it.id == id }
}

@Serializable
data class QuestionFilter(
    val exams: List<ExamType> = emptyList(),
    val subjects: List<SubjectCategory> = emptyList(),
    val topics: List<String> = emptyList(),
    val difficulties: List<Difficulty> = emptyList(),
    val questionTypes: List<QuestionType> = emptyList(),
    val yearRange: IntRange? = null,
    val onlyBookmarked: Boolean = false,
    val onlyUnattempted: Boolean = false,
    val onlyIncorrect: Boolean = false,
    val searchQuery: String = ""
) {
    val isEmpty: Boolean
        get() = exams.isEmpty() && subjects.isEmpty() && topics.isEmpty() &&
                difficulties.isEmpty() && questionTypes.isEmpty() && yearRange == null &&
                !onlyBookmarked && !onlyUnattempted && !onlyIncorrect && searchQuery.isBlank()
}