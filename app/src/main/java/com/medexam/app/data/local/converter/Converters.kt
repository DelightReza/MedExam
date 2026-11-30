package com.medexam.app.data.local.converter

import androidx.room.TypeConverter
import com.medexam.app.data.local.entity.AchievementEntity
import com.medexam.app.data.local.entity.DailyStatEntity
import com.medexam.app.data.local.entity.ExamProgressEntity
import com.medexam.app.data.local.entity.SubjectProgressEntity
import com.medexam.app.data.local.entity.TimeAnalysisEntity
import com.medexam.app.data.local.entity.TopicProgressEntity
import com.medexam.app.domain.model.Difficulty
import com.medexam.app.domain.model.DifficultyStats
import com.medexam.app.domain.model.Option
import com.medexam.app.domain.model.QuestionFilter
import com.medexam.app.domain.model.SubjectCategory
import com.medexam.app.domain.model.SubjectStats
import com.medexam.app.domain.model.TopicStats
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
    fun fromSubjectProgressMap(value: String?): Map<String, SubjectProgressEntity> {
        return value?.let { json.decodeFromString<Map<String, SubjectProgressEntity>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toSubjectProgressMap(map: Map<String, SubjectProgressEntity>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromTopicProgressMap(value: String?): Map<String, TopicProgressEntity> {
        return value?.let { json.decodeFromString<Map<String, TopicProgressEntity>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toTopicProgressMap(map: Map<String, TopicProgressEntity>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromExamProgressMap(value: String?): Map<String, ExamProgressEntity> {
        return value?.let { json.decodeFromString<Map<String, ExamProgressEntity>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toExamProgressMap(map: Map<String, ExamProgressEntity>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromDailyStatList(value: String?): List<DailyStatEntity> {
        return value?.let { json.decodeFromString<List<DailyStatEntity>>(it) } ?: emptyList()
    }

    @TypeConverter
    fun toDailyStatList(list: List<DailyStatEntity>): String {
        return json.encodeToString(list)
    }

    @TypeConverter
    fun fromAchievementList(value: String?): List<AchievementEntity> {
        return value?.let { json.decodeFromString<List<AchievementEntity>>(it) } ?: emptyList()
    }

    @TypeConverter
    fun toAchievementList(list: List<AchievementEntity>): String {
        return json.encodeToString(list)
    }

    @TypeConverter
    fun fromSubjectStatsMap(value: String?): Map<String, SubjectStats> {
        return value?.let { json.decodeFromString<Map<String, SubjectStats>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toSubjectStatsMap(map: Map<String, SubjectStats>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromTopicStatsMap(value: String?): Map<String, TopicStats> {
        return value?.let { json.decodeFromString<Map<String, TopicStats>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toTopicStatsMap(map: Map<String, TopicStats>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromDifficultyStatsMap(value: String?): Map<Difficulty, DifficultyStats> {
        return value?.let { json.decodeFromString<Map<Difficulty, DifficultyStats>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toDifficultyStatsMap(map: Map<Difficulty, DifficultyStats>): String {
        return json.encodeToString(map)
    }

    @TypeConverter
    fun fromTimeAnalysis(value: String?): TimeAnalysisEntity {
        return value?.let { json.decodeFromString<TimeAnalysisEntity>(it) }
            ?: TimeAnalysisEntity(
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
    fun toTimeAnalysis(analysis: TimeAnalysisEntity): String {
        return json.encodeToString(analysis)
    }

    @TypeConverter
    fun fromStringIntMap(value: String?): Map<String, Int> {
        return value?.let { json.decodeFromString<Map<String, Int>>(it) } ?: emptyMap()
    }

    @TypeConverter
    fun toStringIntMap(map: Map<String, Int>): String {
        return json.encodeToString(map)
    }
}