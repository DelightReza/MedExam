package com.medexam.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.medexam.app.domain.model.Subject
import com.medexam.app.domain.model.SubjectCategory

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val category: String,
    val name: String,
    val shortName: String,
    val description: String,
    val topicCount: Int,
    val questionCount: Int
) {
    fun toDomain(): Subject {
        return Subject(
            id = id,
            category = SubjectCategory.fromId(category) ?: SubjectCategory.ANATOMY,
            name = name,
            shortName = shortName,
            description = description,
            topicCount = topicCount,
            questionCount = questionCount
        )
    }

    companion object {
        fun fromDomain(subject: Subject): SubjectEntity {
            return SubjectEntity(
                id = subject.id,
                category = subject.category.id,
                name = subject.name,
                shortName = subject.shortName,
                description = subject.description,
                topicCount = subject.topicCount,
                questionCount = subject.questionCount
            )
        }
    }
}