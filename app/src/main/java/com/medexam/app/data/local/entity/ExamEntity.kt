package com.medexam.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.medexam.app.domain.model.Exam
import com.medexam.app.domain.model.ExamType

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey val id: String, // e.g., "neet_pg_2024_may"
    val type: String,
    val year: Int,
    val session: String,
    val isActive: Boolean
) {
    fun toDomain(): Exam {
        return Exam(
            type = ExamType.fromId(type) ?: ExamType.NEET_PG,
            year = year,
            session = Exam.Session.valueOf(session),
            isActive = isActive
        )
    }

    companion object {
        fun fromDomain(exam: Exam): ExamEntity {
            val id = "${exam.type.id}_${exam.year}_${exam.session.name.toLowerCase()}"
            return ExamEntity(
                id = id,
                type = exam.type.id,
                year = exam.year,
                session = exam.session.name,
                isActive = exam.isActive
            )
        }
    }
}