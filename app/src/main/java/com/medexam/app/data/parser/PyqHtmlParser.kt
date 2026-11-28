package com.medexam.app.data.parser

import com.medexam.app.domain.model.*
import kotlinx.serialization.json.Json
import java.io.File
import java.util.regex.Pattern

/**
 * Parser to extract PYQ questions from MARROW HTML exports
 * and convert them to individual JSON files in the new structure
 */
class PyqHtmlParser {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    /** Parse the FOLDER_TREE from HTML and extract all test metadata */
    fun parseFolderTree(htmlContent: String): FolderTree {
        val pattern = Pattern.compile("FOLDER_TREE\\s*=\\s*(\\{.*?\\});", Pattern.DOTALL)
        val matcher = pattern.matcher(htmlContent)
        if (!matcher.find()) {
            throw IllegalArgumentException("FOLDER_TREE not found in HTML")
        }
        val jsonStr = matcher.group(1)
        return json.decodeFromString<FolderTree>(jsonStr)
    }

    /** Parse questions array from HTML */
    fun parseQuestions(htmlContent: String, testId: String): List<RawQuestion> {
        // Find the questions array - it's usually loaded dynamically
        // Look for patterns like: questions = [...] or "questions": [...]
        val patterns = listOf(
            Pattern.compile("""questions\s*[:=]\s*(\[.*?\])\s*[;,]""", Pattern.DOTALL),
            Pattern.compile(""""questions"\s*:\s*(\[.*?\])\s*[},]""", Pattern.DOTALL)
        )

        for (pattern in patterns) {
            val matcher = pattern.matcher(htmlContent)
            if (matcher.find()) {
                val jsonStr = matcher.group(1)
                try {
                    return json.decodeFromString<List<RawQuestion>>(jsonStr)
                } catch (e: Exception) {
                    // Try to fix common JSON issues
                    val fixed = fixJson(jsonStr)
                    try {
                        return json.decodeFromString<List<RawQuestion>>(fixed)
                    } catch (e2: Exception) {
                        continue
                    }
                }
            }
        }

        // Try to find in script tags with specific IDs
        val scriptPattern = Pattern.compile("""<script[^>]*id=["']questions-data["'][^>]*>(.*?)</script>""", Pattern.DOTALL)
        val scriptMatcher = scriptPattern.matcher(htmlContent)
        if (scriptMatcher.find()) {
            val jsonStr = scriptMatcher.group(1)
            return json.decodeFromString<List<RawQuestion>>(jsonStr)
        }

        throw IllegalArgumentException("Questions array not found for test: $testId")
    }

    private fun fixJson(jsonStr: String): String {
        return jsonStr
            .replace(Pattern.compile("(\\w+):"), "\"$1\":")  // Unquoted keys
            .replace("'", "\"")  // Single quotes to double
            .replace(Pattern.compile(",(\\s*[}\\])")), "$1")  // Trailing commas
    }

    /** Convert raw question to PyqQuestion */
    fun convertToPyqQuestion(
        raw: RawQuestion,
        testInfo: TestInfo,
        subjectCategory: SubjectCategory,
        questionNumber: Int
    ): PyqQuestion {
        val examType = parseExamType(testInfo.id)
        val (year, session) = parseYearAndSession(testInfo.id, testInfo.title)

        // Generate QID: {exam}_{year}_{session}_{subject}_{number}
        val subjectSlug = subjectCategory.id.lowercase()
        val qid = "${examType.id}_${year}_${session.name.lowercase()}_${subjectSlug}_${String.format("%03d", questionNumber)}"

        val options = raw.options?.mapIndexed { index, opt ->
            PyqOption(
                id = opt.label ?: ("${('A' + index)}"),
                text = opt.text ?: "",
                explanation = opt.explanation ?: "",
                isCorrect = opt.correct == true
            )
        } ?: emptyList()

        // Find correct option IDs
        val correctOptionIds = options.filter { it.isCorrect }.map { it.id }
        if (correctOptionIds.isEmpty() && raw.correctOptionIndex != null) {
            options.getOrNull(raw.correctOptionIndex!!)?.let { correctOptionIds.add(it.id) }
        }

        // Parse media
        val media = mutableListOf<PyqMedia>()
        raw.questionImages?.forEachIndexed { index, imgUrl ->
            media.add(PyqMedia(
                id = "${qid}_img_${index + 1}",
                type = PyqMediaType.IMAGE,
                url = imgUrl,
                caption = "Question image ${index + 1}",
                modality = inferModalityFromSubject(subjectCategory)
            ))
        }
        raw.explanationImages?.forEachIndexed { index, imgUrl ->
            media.add(PyqMedia(
                id = "${qid}_exp_img_${index + 1}",
                type = PyqMediaType.IMAGE,
                url = imgUrl,
                caption = "Explanation image ${index + 1}",
                modality = inferModalityFromSubject(subjectCategory)
            ))
        }

        // Determine format
        val format = when {
            raw.format != null -> QuestionFormat.values().find { it.id == raw.format?.lowercase() } ?: QuestionFormat.SINGLE_BEST_ANSWER
            raw.mtfStatements != null && raw.mtfStatements.isNotEmpty() -> QuestionFormat.MULTIPLE_TRUE_FALSE
            media.any { it.type == PyqMediaType.IMAGE } -> QuestionFormat.IMAGE_BASED
            raw.stem?.contains("clinical", true) == true || raw.stem?.contains("patient", true) == true -> QuestionFormat.CLINICAL_VIGNETTE
            else -> QuestionFormat.SINGLE_BEST_ANSWER
        }

        // Determine difficulty
        val difficulty = raw.difficulty?.let { Difficulty.values().find { it.id == it.lowercase() } } ?: Difficulty.MEDIUM

        // Extract high yield tags
        val highYieldTags = mutableListOf<String>()
        raw.highYieldTags?.forEach { highYieldTags.add(it) }
        raw.tags?.forEach { highYieldTags.add(it) }
        if (raw.isRepeat == true) highYieldTags.add("#Repeat")

        // Build repeat tags
        val repeatTags = raw.repeatTags?.toMutableList() ?: mutableListOf()

        return PyqQuestion(
            qid = qid,
            exam = examType,
            year = year,
            session = session,
            subject = subjectCategory,
            subjectName = subjectCategory.displayName,
            topic = raw.topicName ?: raw.topic ?: "General",
            subtopic = raw.subtopic,
            format = format,
            difficulty = difficulty,
            stem = raw.stem ?: raw.textHtml ?: raw.text ?: raw.rawText ?: "",
            options = options,
            correctOptionIds = correctOptionIds,
            explanation = raw.explanationSummary ?: raw.explanation ?: "",
            media = media,
            highYieldTags = highYieldTags.distinct(),
            repeatTags = repeatTags.distinct(),
            peerDistribution = raw.peerDistribution ?: emptyList(),
            avgTimeSec = raw.avgTimeSec ?: 60,
            source = "MARROW",
            sourceTestId = testInfo.id,
            questionNumberInTest = questionNumber
        )
    }

    private fun parseExamType(testId: String): ExamType {
        return when {
            testId.contains("fmge", true) -> ExamType.FMGE
            testId.contains("ini_cet", true) || testId.contains("inicet", true) -> ExamType.INI_CET
            testId.contains("neet_pg", true) || testId.contains("neetpg", true) -> ExamType.NEET_PG
            testId.contains("aiims", true) -> ExamType.AIIMS_PG
            testId.contains("pgi", true) -> ExamType.PGI_CHANDIGARH
            testId.contains("jipmer", true) -> ExamType.JIPMER_PG
            else -> ExamType.NEET_PG
        }
    }

    private fun parseYearAndSession(testId: String, title: String): Pair<Int, Exam.Session> {
        // Try to extract from testId: subject_exam_year_session
        val patterns = listOf(
            Pattern.compile(".*_(\\d{4})_(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)"),
            Pattern.compile(".*_(\\d{4})_(january|february|march|april|may|june|july|august|september|october|november|december)"),
            Pattern.compile(".*_(\\d{2})(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)")
        )

        for (pattern in patterns) {
            val matcher = pattern.matcher(testId.lowercase())
            if (matcher.find()) {
                val yearStr = matcher.group(1)
                val sessionStr = matcher.group(2).lowercase()
                val year = if (yearStr.length == 2) "20$yearStr".toInt() else yearStr.toInt()
                val session = parseSession(sessionStr)
                return Pair(year, session)
            }
        }

        // Try title
        for (pattern in patterns) {
            val matcher = pattern.matcher(title.lowercase())
            if (matcher.find()) {
                val yearStr = matcher.group(1)
                val sessionStr = matcher.group(2).lowercase()
                val year = if (yearStr.length == 2) "20$yearStr".toInt() else yearStr.toInt()
                val session = parseSession(sessionStr)
                return Pair(year, session)
            }
        }

        // Default
        return Pair(2024, Exam.Session.MAY)
    }

    private fun parseSession(sessionStr: String): Exam.Session {
        return when (sessionStr.lowercase()) {
            "jan", "january" -> Exam.Session.JANUARY
            "feb", "february" -> Exam.Session.JANUARY  // Map to closest
            "mar", "march" -> Exam.Session.JANUARY
            "apr", "april" -> Exam.Session.MAY
            "may" -> Exam.Session.MAY
            "jun", "june" -> Exam.Session.MAY
            "jul", "july" -> Exam.Session.MAY
            "aug", "august" -> Exam.Session.MAY
            "sep", "september" -> Exam.Session.NOVEMBER
            "oct", "october" -> Exam.Session.NOVEMBER
            "nov", "november" -> Exam.Session.NOVEMBER
            "dec", "december" -> Exam.Session.DECEMBER
            else -> Exam.Session.MAY
        }
    }

    private fun inferModalityFromSubject(subject: SubjectCategory): ImageModality {
        return when (subject) {
            SubjectCategory.RADIOLOGY, SubjectCategory.RADIOTHERAPY -> ImageModality.RADIOLOGY
            SubjectCategory.PATHOLOGY -> ImageModality.PATHOLOGY
            SubjectCategory.DERMATOLOGY -> ImageModality.DERMATOLOGY
            SubjectCategory.ANATOMY -> ImageModality.GROSS_ANATOMY
            SubjectCategory.PHYSIOLOGY -> ImageModality.ECG
            SubjectCategory.OPHTHALMOLOGY, SubjectCategory.ENT -> ImageModality.OPHTHAL_ENT
            SubjectCategory.MICROBIOLOGY -> ImageModality.HISTOLOGY
            SubjectCategory.FORENSIC_MEDICINE -> ImageModality.CLINICAL_PHOTO
            else -> ImageModality.DIAGRAM
        }
    }
}

// Raw data classes matching the HTML JSON structure
@kotlinx.serialization.Serializable
data class FolderTree(
    val name: String,
    val path: List<String>,
    val tests: List<TestInfo>,
    val folders: List<FolderTree>
)

@kotlinx.serialization.Serializable
data class TestInfo(
    val id: String,
    val title: String,
    val num_questions: Int,
    val total_marks: Int,
    val duration: Int,
    val time_per_question: Double,
    val path: List<String>
)

@kotlinx.serialization.Serializable
data class RawQuestion(
    val id: String? = null,
    val qid: String? = null,
    val text: String? = null,
    val text_html: String? = null,
    val textHtml: String? = null,
    val raw_text: String? = null,
    val rawText: String? = null,
    val stem: String? = null,
    val question: String? = null,
    val question_text: String? = null,
    val questionText: String? = null,
    val options: List<RawOption>? = null,
    val correctOptionIndex: Int? = null,
    val correct_answer: String? = null,
    val correctAnswer: String? = null,
    val explanation: String? = null,
    val explanationSummary: String? = null,
    val explanation_summary: String? = null,
    val topic: String? = null,
    val topicName: String? = null,
    val topic_name: String? = null,
    val subtopic: String? = null,
    val format: String? = null,
    val difficulty: String? = null,
    val tags: List<String>? = null,
    val highYieldTags: List<String>? = null,
    val high_yield_tags: List<String>? = null,
    val repeatTags: List<String>? = null,
    val repeat_tags: List<String>? = null,
    val isRepeat: Boolean? = null,
    val peerDistribution: List<Int>? = null,
    val peer_distribution: List<Int>? = null,
    val avgTimeSec: Int? = null,
    val avg_time_sec: Int? = null,
    val question_images: List<String>? = null,
    val questionImages: List<String>? = null,
    val images: List<String>? = null,
    val explanation_images: List<String>? = null,
    val explanationImages: List<String>? = null,
    val mtfStatements: List<MtfStatement>? = null,
    val mtf_statements: List<MtfStatement>? = null
)

@kotlinx.serialization.Serializable
data class RawOption(
    val label: String? = null,
    val text: String? = null,
    val option_text: String? = null,
    val optionText: String? = null,
    val correct: Boolean? = null,
    val is_correct: Boolean? = null,
    val isCorrect: Boolean? = null,
    val explanation: String? = null
)

@kotlinx.serialization.Serializable
data class MtfStatement(
    val statement: String,
    val is_true: Boolean? = null,
    val isTrue: Boolean? = null,
    val correct: Boolean? = null
)