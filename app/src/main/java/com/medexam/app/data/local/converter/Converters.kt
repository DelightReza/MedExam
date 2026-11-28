package com.medexam.app.data.local.converter

import androidx.room.TypeConverter
import com.medexam.app.domain.model.Difficulty
import com.medexam.app.domain.model.Option
import com.medexam.app.domain.model.QuestionFilter
import com.medexam.app.domain.model.SubjectCategory
import com.medexam.app.domain.model.UserAnswer
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromOptionList(value: String?): List<Option> {
        return value?.let { json.decodeFromString<List<Option>>(it) } ?: emptyList()
    }

    @TypeConverter
    fun toOptionList(list: List<Option>): String {
        return json.encodeToString(list)
    }

    @TypeConverter
    fun fromStringList(value: String?): List<String> {
        return value?.let { json.decodeFromString<List<String>>(it) } ?: emptyList()
    }

    @TypeConverter
    fun toStringList(list: List<String>): String {
        return json.encodeToString(list)
    }

    @TypeConverter
    fun fromQuestionFilter(value: String?): QuestionFilter {
        return value?.let { json.decodeFromString<QuestionFilter>(it) }
            ?: QuestionFilter()
    }

    @TypeConverter
    fun toQuestionFilter(filter: QuestionFilter): String {
        return json.encodeToString(filter)
    }

    @TypeConverter
    fun fromSubjectCategoryMap(value: String?): Map<String, SubjectCategory> {
        return value?.let { json.decodeFromString<Map<String, SubjectCategory>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toSubjectCategoryMap(map: Map<String, SubjectCategory>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromDifficultyMap(value: String?): Map<Difficulty, Float> {
        return value?.let { json.decodeFromString<Map<Difficulty, Float>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toDifficultyMap(map: Map<Difficulty, Float>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromUserAnswerMap(value: String?): Map<String, UserAnswer> {
        return value?.let { json.decodeFromString<Map<String, UserAnswer>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toUserAnswerMap(map: Map<String, UserAnswer>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromSubjectProgressMap(value: String?): Map<String, com.medexam.app.data.local.entity.ProgressEntity.SubjectProgressEntity> {
        return value?.let { json.decodeFromString<Map<String, com.medexam.app.data.local.entity.ProgressEntity.SubjectProgressEntity>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toSubjectProgressMap(map: Map<String, com.medexam.app.data.local.entity.ProgressEntity.SubjectProgressEntity>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromTopicProgressMap(value: String?): Map<String, com.medexam.app.data.local.entity.ProgressEntity.TopicProgressEntity> {
        return value?.let { json.decodeFromString<Map<String, com.medexam.app.data.local.entity.ProgressEntity.TopicProgressEntity>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toTopicProgressMap(map: Map<String, com.medexam.app.data.local.entity.ProgressEntity.TopicProgressEntity>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromExamProgressMap(value: String?): Map<String, com.medexam.app.data.local.entity.ProgressEntity.ExamProgressEntity> {
        return value?.let { json.decodeFromString<Map<String, com.medexam.app.data.local.entity.ProgressEntity.ExamProgressEntity>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toExamProgressMap(map: Map<String, com.medexam.app.data.local.entity.ProgressEntity.ExamProgressEntity>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromDailyStatList(value: String?): List<com.medexam.app.data.local.entity.ProgressEntity.DailyStatEntity> {
        return value?.let { json.decodeFromString<List<com.medexam.app.data.local.entity.ProgressEntity.DailyStatEntity>>(it) } ?: emptyList()
    }

    @TypeConverter
    fun toDailyStatList(list: List<com.medexam.app.data.local.entity.ProgressEntity.DailyStatEntity>): String {
        return json.encodeToString(list)
    }

    @TypeConverter
    fun fromAchievementList(value: String?): List<com.medexam.app.data.local.entity.ProgressEntity.AchievementEntity> {
        return value?.let { json.decodeFromString<List<com.medexam.app.data.local.entity.ProgressEntity.AchievementEntity>>(it) } ?: emptyList()
    }

    @TypeConverter
    fun toAchievementList(list: List<com.medexam.app.data.local.entity.ProgressEntity.AchievementEntity>): String {
        return json.encodeToString(list)
    }

    @TypeConverter
    fun fromSubjectStatsMap(value: String?): Map<String, com.medexam.app.data.local.entity.SessionResultEntity.SubjectStats> {
        return value?.let { json.decodeFromString<Map<String, com.medexam.app.data.local.entity.SessionResultEntity.SubjectStats>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toSubjectStatsMap(map: Map<String, com.medexam.app.data.local.entity.SessionResultEntity.SubjectStats>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromTopicStatsMap(value: String?): Map<String, com.medexam.app.data.local.entity.SessionResultEntity.TopicStats> {
        return value?.let { json.decodeFromString<Map<String, com.medexam.app.data.local.entity.SessionResultEntity.TopicStats>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toTopicStatsMap(map: Map<String, com.medexam.app.data.local.entity.SessionResultEntity.TopicStats>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromDifficultyStatsMap(value: String?): Map<Difficulty, com.medexam.app.data.local.entity.SessionResultEntity.DifficultyStats> {
        return value?.let { json.decodeFromString<Map<Difficulty, com.medexam.app.data.local.entity.SessionResultEntity.DifficultyStats>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toDifficultyStatsMap(map: Map<Difficulty, com.medexam.app.data.local.entity.SessionResultEntity.DifficultyStats>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromTimeAnalysis(value: String?): com.medexam.app.data.local.entity.MockTestEntity.TimeAnalysisEntity {
        return value?.let { json.decodeFromString<com.medexam.app.data.local.entity.MockTestEntity.TimeAnalysisEntity>(it) }
            ?: com.medexam.app.data.local.entity.MockTestEntity.TimeAnalysisEntity(
                attemptId = "",
                averageTimePerQuestionMs = 0,
                fastestQuestionMs = 0,
                slowestQuestionMs = 0,
                questionsUnder30Sec = 0,
                questions30To60Sec = 0,
                questions60To120Sec = 0,
                questionsOver120Sec = 0,
                timeDistribution = emptyMap()
            )
    }

    @TypeConverter
    fun toTimeAnalysis(analysis: com.medexam.app.data.local.entity.MockTestEntity.TimeAnalysisEntity): String {
        return json.encodeToString(analysis)
    }
}