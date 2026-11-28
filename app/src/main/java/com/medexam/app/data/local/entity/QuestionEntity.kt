package com.medexam.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.medexam.app.data.local.converter.Converters
import com.medexam.app.domain.model.Difficulty
import com.medexam.app.domain.model.Exam
import com.medexam.app.domain.model.ExamType
import com.medexam.app.domain.model.Option
import com.medexam.app.domain.model.Question
import com.medexam.app.domain.model.QuestionType
import com.medexam.app.domain.model.Subject
import com.medexam.app.domain.model.SubjectCategory
import kotlinx.serialization.Serializable

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: String,
    val examType: String,
    val examYear: Int,
    val examSession: String,
    val subjectId: String,
    val subjectCategory: String,
    val topic: String,
    val subtopic: String,
    val type: String,
    val difficulty: String,
    val stem: String,
    @TypeConverters(Converters::class) val options: List<Option>,
    val explanation: String,
    @TypeConverters(Converters::class) val references: List<String>,
    @TypeConverters(Converters::class) val tags: List<String>,
    val year: Int,
    val questionNumber: Int,
    val isBookmarked: Boolean = false,
    val timesAttempted: Int = 0,
    val timesCorrect: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): Question {
        return Question(
            id = id,
            exam = Exam(
                type = ExamType.fromId(examType) ?: ExamType.NEET_PG,
                year = examYear,
                session = Exam.Session.valueOf(examSession)
            ),
            subject = Subject(
                id = subjectId,
                category = SubjectCategory.fromId(subjectCategory) ?: SubjectCategory.ANATOMY,
                name = "",
                shortName = ""
            ),
            topic = topic,
            subtopic = subtopic,
            type = QuestionType.values().find { it.id == type } ?: QuestionType.SINGLE_BEST_ANSWER,
            difficulty = Difficulty.values().find { it.id == difficulty } ?: Difficulty.MEDIUM,
            stem = stem,
            options = options,
            explanation = explanation,
            references = references,
            tags = tags,
            year = year,
            questionNumber = questionNumber,
            isBookmarked = isBookmarked,
            timesAttempted = timesAttempted,
            timesCorrect = timesCorrect,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    companion object {
        fun fromDomain(question: Question): QuestionEntity {
            return QuestionEntity(
                id = question.id,
                examType = question.exam.type.id,
                examYear = question.exam.year,
                examSession = question.exam.session.name,
                subjectId = question.subject.id,
                subjectCategory = question.subject.category.id,
                topic = question.topic,
                subtopic = question.subtopic,
                type = question.type.id,
                difficulty = question.difficulty.id,
                stem = question.stem,
                options = question.options,
                explanation = question.explanation,
                references = question.references,
                tags = question.tags,
                year = question.year,
                questionNumber = question.questionNumber,
                isBookmarked = question.isBookmarked,
                timesAttempted = question.timesAttempted,
                timesCorrect = question.timesCorrect,
                createdAt = question.createdAt,
                updatedAt = question.updatedAt
            )
        }
    }
}