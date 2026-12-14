package com.medexam.app.domain

import com.medexam.app.data.local.ExamYearAggregateRow
import com.medexam.app.data.local.QuestionAttemptEntity
import com.medexam.app.data.local.TopicAggregateRow
import java.util.Locale
import kotlin.math.roundToInt

fun TopicAggregateRow.toSubjectTopicStat(): SubjectTopicStat {
    val canonicalTopicId = topicId.trim().ifBlank { "general" }
    val displayName = formatTopicDisplayName(
        rawName = topicName,
        fallbackTopicId = canonicalTopicId
    )
    val accuracy = if (solvedCount > 0) ((correctCount * 100.0) / solvedCount).roundToInt() else 0
    return SubjectTopicStat(
        topicId = canonicalTopicId,
        name = displayName,
        totalQuestions = totalCount,
        solvedCount = solvedCount,
        correctCount = correctCount,
        accuracyPercent = accuracy,
        medMcqCount = medMcqCount,
        pyqCount = pyqCount,
        repeatCount = 0,
        isCurated = medMcqCount < totalCount
    )
}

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

enum class PyqSourceFilter(val label: String) {
    ALL("All PYQs"),
    CURATED("Curated Recall"),
    MEDMCQ("MedMCQ PYQs")
}

fun Question.isPreviousYearQuestion(): Boolean = year in 2000..2030

fun buildDynamicPreviousYearPapers(
    questions: List<Question>,
    exam: ExamType,
    sourceFilter: PyqSourceFilter = PyqSourceFilter.ALL,
    sortDescending: Boolean = true
): List<PreviousYearPaper> {
    val matching = questions.filter { q ->
        q.exam == exam && q.isPreviousYearQuestion() && when (sourceFilter) {
            PyqSourceFilter.ALL -> true
            PyqSourceFilter.CURATED -> !q.isMedMcqQuestion()
            PyqSourceFilter.MEDMCQ -> q.isMedMcqQuestion()
        }
    }
    if (matching.isEmpty()) return emptyList()

    val grouped = matching.groupBy { it.year }
    val sortedYears = if (sortDescending) grouped.keys.sortedDescending() else grouped.keys.sorted()
    val suffix = when (sourceFilter) {
        PyqSourceFilter.ALL -> ""
        PyqSourceFilter.CURATED -> "_curated"
        PyqSourceFilter.MEDMCQ -> "_medmcq"
    }

    return sortedYears.map { year ->
        val qs = grouped[year].orEmpty().sortedWith(
            compareBy<Question> { it.isMedMcqQuestion() }
                .thenBy { it.subjectId }
                .thenBy { it.id }
        )
        val curatedCount = qs.count { !it.isMedMcqQuestion() }
        val medMcqCount = qs.size - curatedCount
        val hasAiimsTag = exam == ExamType.INI_CET && qs.any { q ->
            q.repeatTags.any { it.startsWith("AIIMS", ignoreCase = true) }
        }
        val titlePrefix = if (hasAiimsTag) "INI-CET / AIIMS" else exam.displayName
        val sessionLabel = when {
            curatedCount > 0 && medMcqCount > 0 -> "${qs.size} PYQs · $curatedCount Curated + $medMcqCount MedMCQ"
            curatedCount > 0 -> "${qs.size} PYQs · Curated Recall"
            else -> "${qs.size} PYQs · MedMCQ Recall"
        }
        PreviousYearPaper(
            id = "pyq_${exam.name.lowercase(Locale.US)}_${year}$suffix",
            exam = exam,
            title = "$titlePrefix $year",
            year = year,
            sessionLabel = sessionLabel,
            questionIds = qs.map { it.id },
            sectionMinutes = qs.size.coerceIn(10, 45)
        )
    }
}

fun buildCombinedExamPyqPaper(
    exam: ExamType,
    yearPapers: List<PreviousYearPaper>,
    sourceFilter: PyqSourceFilter = PyqSourceFilter.ALL
): PreviousYearPaper? {
    if (yearPapers.size <= 1) return null
    val allIds = yearPapers.flatMap { it.questionIds }.distinct()
    if (allIds.isEmpty()) return null
    val suffix = when (sourceFilter) {
        PyqSourceFilter.ALL -> ""
        PyqSourceFilter.CURATED -> "_curated"
        PyqSourceFilter.MEDMCQ -> "_medmcq"
    }
    val label = if (sourceFilter == PyqSourceFilter.ALL) "PYQs" else sourceFilter.label
    return PreviousYearPaper(
        id = "pyq_${exam.name.lowercase(Locale.US)}_all$suffix",
        exam = exam,
        title = "All ${exam.displayName} $label",
        year = yearPapers.maxOfOrNull { it.year } ?: 0,
        sessionLabel = "${allIds.size} PYQs across ${yearPapers.size} years",
        questionIds = allIds,
        sectionMinutes = allIds.size.coerceIn(15, 60)
    )
}

fun buildAllDynamicPreviousYearPapers(questions: List<Question>): List<PreviousYearPaper> {
    return ExamType.entries.flatMap { exam ->
        buildDynamicPreviousYearPapers(
            questions = questions,
            exam = exam,
            sourceFilter = PyqSourceFilter.ALL,
            sortDescending = true
        )
    }
}

fun buildDynamicPreviousYearPapersFromAggregates(
    aggregates: List<ExamYearAggregateRow>,
    exam: ExamType,
    sourceFilter: PyqSourceFilter = PyqSourceFilter.ALL,
    sortDescending: Boolean = true
): List<PreviousYearPaper> {
    val rows = aggregates.filter { it.examName == exam.name && it.year in 2000..2030 }
    if (rows.isEmpty()) return emptyList()

    val sorted = if (sortDescending) rows.sortedByDescending { it.year } else rows.sortedBy { it.year }
    val suffix = when (sourceFilter) {
        PyqSourceFilter.ALL -> ""
        PyqSourceFilter.CURATED -> "_curated"
        PyqSourceFilter.MEDMCQ -> "_medmcq"
    }

    return sorted.mapNotNull { row ->
        val curatedCount = (row.totalCount - row.medMcqCount).coerceAtLeast(0)
        val medMcqCount = row.medMcqCount.coerceAtLeast(0)
        val count = when (sourceFilter) {
            PyqSourceFilter.ALL -> row.totalCount
            PyqSourceFilter.CURATED -> curatedCount
            PyqSourceFilter.MEDMCQ -> medMcqCount
        }
        if (count <= 0) return@mapNotNull null

        val hasAiimsTag = exam == ExamType.INI_CET && row.aiimsCount > 0
        val titlePrefix = if (hasAiimsTag) "INI-CET / AIIMS" else exam.displayName
        val sessionLabel = when {
            sourceFilter == PyqSourceFilter.CURATED -> "$count PYQs · Curated Recall"
            sourceFilter == PyqSourceFilter.MEDMCQ -> "$count PYQs · MedMCQ Recall"
            curatedCount > 0 && medMcqCount > 0 -> "$count PYQs · $curatedCount Curated + $medMcqCount MedMCQ"
            curatedCount > 0 -> "$count PYQs · Curated Recall"
            else -> "$count PYQs · MedMCQ Recall"
        }
        PreviousYearPaper(
            id = "pyq_${exam.name.lowercase(Locale.US)}_${row.year}$suffix",
            exam = exam,
            title = "$titlePrefix ${row.year}",
            year = row.year,
            sessionLabel = sessionLabel,
            questionIds = emptyList(),
            sectionMinutes = count.coerceIn(10, 45),
            totalQuestionCount = count,
            sourceFilterName = sourceFilter.name,
            isAllYearsCombined = false
        )
    }
}

fun buildCombinedExamPyqPaperFromAggregates(
    exam: ExamType,
    yearPapers: List<PreviousYearPaper>,
    sourceFilter: PyqSourceFilter = PyqSourceFilter.ALL
): PreviousYearPaper? {
    if (yearPapers.size <= 1) return null
    val totalCount = yearPapers.sumOf { it.totalQuestionCount }
    if (totalCount <= 0) return null
    val suffix = when (sourceFilter) {
        PyqSourceFilter.ALL -> ""
        PyqSourceFilter.CURATED -> "_curated"
        PyqSourceFilter.MEDMCQ -> "_medmcq"
    }
    val label = if (sourceFilter == PyqSourceFilter.ALL) "PYQs" else sourceFilter.label
    return PreviousYearPaper(
        id = "pyq_${exam.name.lowercase(Locale.US)}_all$suffix",
        exam = exam,
        title = "All ${exam.displayName} $label",
        year = yearPapers.maxOfOrNull { it.year } ?: 0,
        sessionLabel = "$totalCount PYQs across ${yearPapers.size} years",
        questionIds = emptyList(),
        sectionMinutes = totalCount.coerceIn(15, 60),
        totalQuestionCount = totalCount,
        sourceFilterName = sourceFilter.name,
        isAllYearsCombined = true
    )
}

fun buildAllDynamicPreviousYearPapersFromAggregates(
    aggregates: List<ExamYearAggregateRow>
): List<PreviousYearPaper> {
    return ExamType.entries.flatMap { exam ->
        buildDynamicPreviousYearPapersFromAggregates(
            aggregates = aggregates,
            exam = exam,
            sourceFilter = PyqSourceFilter.ALL,
            sortDescending = true
        )
    }
}


