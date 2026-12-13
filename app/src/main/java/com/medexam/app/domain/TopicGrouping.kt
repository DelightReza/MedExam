package com.medexam.app.domain

import com.medexam.app.data.local.QuestionAttemptEntity
import java.util.Locale
import kotlin.math.roundToInt

data class SubjectTopicStat(
    val topicId: String,
    val name: String,
    val totalQuestions: Int,
    val solvedCount: Int,
    val correctCount: Int,
    val accuracyPercent: Int,
    val medMcqCount: Int,
    val pyqCount: Int,
    val repeatCount: Int = 0,
    val isCurated: Boolean = false
)

fun Question.isMedMcqQuestion(): Boolean {
    return id.startsWith("MedMCQID_", ignoreCase = true) ||
        highYieldTags.any { it.equals("#MedMCQA", ignoreCase = true) }
}

private val ACRONYM_FIXES: Map<String, String> = mapOf(
    "ent" to "ENT",
    "psm" to "PSM",
    "obgyn" to "OBG",
    "obg" to "OBG",
    "fmt" to "FMT",
    "aiims" to "AIIMS",
    "neet" to "NEET",
    "fmge" to "FMGE",
    "inicet" to "INI-CET",
    "git" to "GIT",
    "g.i.t." to "GIT",
    "g.i.t" to "GIT",
    "cns" to "CNS",
    "cvs" to "CVS",
    "pns" to "PNS",
    "ecg" to "ECG",
    "hiv" to "HIV",
    "tb" to "TB",
    "dna" to "DNA",
    "rna" to "RNA",
    "atls" to "ATLS",
    "icu" to "ICU",
    "opd" to "OPD",
    "std" to "STD",
    "sti" to "STI",
    "utis" to "UTIs",
    "uti" to "UTI",
    "csom" to "CSOM",
    "asom" to "ASOM",
    "copd" to "COPD",
    "dka" to "DKA",
    "pph" to "PPH",
    "pcos" to "PCOS",
    "sam" to "SAM"
)

private val SMALL_WORDS: Set<String> = setOf("and", "of", "in", "the", "to", "for", "with", "on", "at", "by", "or")

fun formatTopicDisplayName(rawName: String, fallbackTopicId: String = ""): String {
    val base = rawName.trim()
        .ifBlank { fallbackTopicId.replace('_', ' ').trim() }
        .ifBlank { "General High-Yield" }
        .replace(Regex(",(\\S)"), ", $1")
        .replace(Regex("\\s+"), " ")

    val words = base.split(' ')
    return words.mapIndexed { index, token ->
        val lower = token.lowercase(Locale.US)
        val acronym = ACRONYM_FIXES[lower]
        when {
            acronym != null -> acronym
            token.contains('-') -> token.split('-').joinToString("-") { part ->
                val partLower = part.lowercase(Locale.US)
                ACRONYM_FIXES[partLower]
                    ?: if (part.any { it.isUpperCase() }) part
                    else part.replaceFirstChar { it.titlecase(Locale.US) }
            }
            index > 0 && lower in SMALL_WORDS -> lower
            token.any { it.isUpperCase() } -> token
            else -> token.replaceFirstChar { it.titlecase(Locale.US) }
        }
    }.joinToString(" ")
}

fun buildSubjectTopicStats(
    subjectQuestions: List<Question>,
    attemptsByQuestionId: Map<String, QuestionAttemptEntity>
): List<SubjectTopicStat> {
    val groupedByTopicId = subjectQuestions.groupBy { q ->
        q.topicId.trim().lowercase(Locale.US).ifBlank { "general" }
    }

    val dynamicStats = groupedByTopicId.map { (normalizedId, qs) ->
        val canonicalTopicId = qs.first().topicId.ifBlank { normalizedId }
        val displayName = formatTopicDisplayName(
            rawName = qs.firstNotNullOfOrNull { it.topicName.takeIf(String::isNotBlank) }.orEmpty(),
            fallbackTopicId = canonicalTopicId
        )
        val solved = qs.count { attemptsByQuestionId.containsKey(it.id) }
        val correct = qs.count { attemptsByQuestionId[it.id]?.isCorrect == true }
        val accuracy = if (solved > 0) ((correct * 100.0) / solved).roundToInt() else 0
        val medMcqCount = qs.count { it.isMedMcqQuestion() }
        val pyqCount = qs.count { q -> q.highYieldTags.any { it.equals("#PYQ", ignoreCase = true) } }
        val repeatCount = qs.sumOf { it.repeatTags.size }

        SubjectTopicStat(
            topicId = canonicalTopicId,
            name = displayName,
            totalQuestions = qs.size,
            solvedCount = solved,
            correctCount = correct,
            accuracyPercent = accuracy,
            medMcqCount = medMcqCount,
            pyqCount = pyqCount,
            repeatCount = repeatCount,
            isCurated = medMcqCount < qs.size
        )
    }

    return dynamicStats.sortedWith(
        compareByDescending<SubjectTopicStat> { it.totalQuestions }
            .thenByDescending { it.isCurated }
            .thenBy { it.name.lowercase(Locale.US) }
    )
}
