package com.medexam.app.domain.model

import kotlinx.serialization.Serializable

/**
 * Domain model for a single PYQ question stored as individual JSON file
 * File path: content/pyqs/{exam}/{subject}/{QID}_{topic}.json
 * Media: content/pyqs/{exam}/{subject}/media/{QID}_{media_index}.{ext}
 */
@Serializable
data class PyqQuestion(
    // Unique identifier - format: {exam}_{year}_{session}_{subject}_{number}
    // e.g., fmge_2024_jan_anatomy_001, ini_cet_2023_jul_medicine_042
    val qid: String,

    // Exam metadata
    val exam: ExamType,
    val year: Int,
    val session: Exam.Session,

    // Subject/Topic hierarchy
    val subject: SubjectCategory,
    val subjectName: String,
    val topic: String,
    val subtopic: String?,

    // Question content
    val format: QuestionFormat,
    val difficulty: Difficulty,
    val stem: String,
    val options: List<PyqOption>,
    val correctOptionIds: List<String>,
    val explanation: String,

    // Media (images, videos, audio)
    val media: List<PyqMedia> = emptyList(),

    // High-yield tags for filtering
    val highYieldTags: List<String> = emptyList(),

    // Repeat tags (appeared in other exams)
    val repeatTags: List<String> = emptyList(),

    // Peer statistics
    val peerDistribution: List<Int> = emptyList(),
    val avgTimeSec: Int = 60,

    // Source metadata
    val source: String = "MARROW",
    val sourceTestId: String? = null,  // e.g., "anatomy_fmge_jan_2024"
    val questionNumberInTest: Int = 0,

    // SRS/Spaced repetition
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val nextReviewDate: Long = 0,

    // Timestamps
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /** Generate filename: {qid}_{topic_slug}.json */
    val jsonFileName: String
        get() = "${qid}_${topic.lowercase().replace(" ", "_").replace("/", "_")}.json"

    /** Generate media file names: {qid}_1.png, {qid}_2.jpg, {qid}_3.mp4 */
    fun mediaFileName(index: Int, extension: String): String {
        return "${qid}_${index + 1}.$extension"
    }

    /** Full path for this question's JSON */
    val jsonRelativePath: String
        get() = "content/pyqs/${exam.id.toLowerCase()}/${subject.id.toLowerCase()}/${jsonFileName}"

    /** Full path for media files: content/pyqs/{exam}/{subject}/media/{QID}_{index}.{ext} */
    fun mediaRelativePath(index: Int): String {
        val ext = media.getOrNull(index)?.extension ?: "png"
        return "content/pyqs/${exam.id.toLowerCase()}/${subject.id.toLowerCase()}/media/${mediaFileName(index, ext)}"
    }

    /** Check if question has media */
    val hasMedia: Boolean
        get() = media.isNotEmpty()

    /** Get image media only */
    val images: List<PyqMedia>
        get() = media.filter { it.type == PyqMediaType.IMAGE }

    /** Get video media only */
    val videos: List<PyqMedia>
        get() = media.filter { it.type == PyqMediaType.VIDEO }
}

@Serializable
data class PyqOption(
    val id: String,           // "A", "B", "C", "D" or custom IDs
    val text: String,
    val explanation: String = "",  // Why this option is correct/incorrect
    val isCorrect: Boolean = false
)

@Serializable
enum class QuestionFormat(val id: String, val displayName: String) {
    SINGLE_BEST_ANSWER("sba", "Single Best Answer"),
    MULTIPLE_TRUE_FALSE("mtf", "Multiple True/False"),
    MATCHING("matching", "Matching"),
    ASSERTION_REASON("ar", "Assertion-Reason"),
    IMAGE_BASED("image", "Image Based"),
    CLINICAL_VIGNETTE("vignette", "Clinical Vignette"),
    EXTENDED_MATCHING("emi", "Extended Matching Items"),
    ONE_LINER("one_liner", "One-Liner");
}

@Serializable
data class PyqMedia(
    val id: String,
    val type: PyqMediaType,
    val url: String,           // Relative path from content root
    val caption: String = "",
    val modality: ImageModality = ImageModality.RADIOLOGY,
    val width: Int? = null,
    val height: Int? = null,
    val durationSeconds: Int? = null  // For video/audio
) {
    val extension: String
        get() = url.substringAfterLast(".").lowercase()

    val isImage: Boolean = type == PyqMediaType.IMAGE
    val isVideo: Boolean = type == PyqMediaType.VIDEO
    val isAudio: Boolean = type == PyqMediaType.AUDIO
}

@Serializable
enum class PyqMediaType(val id: String, val displayName: String) {
    IMAGE("image", "Image"),
    VIDEO("video", "Video"),
    AUDIO("audio", "Audio");
}

@Serializable
enum class ImageModality(val id: String, val displayName: String) {
    RADIOLOGY("radiology", "Radiology"),
    PATHOLOGY("pathology", "Pathology"),
    DERMATOLOGY("dermatology", "Dermatology"),
    INSTRUMENTS("instruments", "Instruments"),
    ECG("ecg", "ECG"),
    OPHTHAL_ENT("ophthal_ent", "Ophthal/ENT"),
    HISTOLOGY("histology", "Histology"),
    GROSS_ANATOMY("gross_anatomy", "Gross Anatomy"),
    CLINICAL_PHOTO("clinical_photo", "Clinical Photo"),
    DIAGRAM("diagram", "Diagram"),
    FLOWCHART("flowchart", "Flowchart"),
    TABLE("table", "Table"),
    OTHER("other", "Other");
}

/** Question Bank model (different from PYQs - curated, not exam-specific) */
@Serializable
data class QBankQuestion(
    val qid: String,                    // qbank_{subject}_{topic}_{number}
    val subject: SubjectCategory,
    val subjectName: String,
    val topic: String,
    val subtopic: String?,
    val format: QuestionFormat,
    val difficulty: Difficulty,
    val stem: String,
    val options: List<PyqOption>,
    val correctOptionIds: List<String>,
    val explanation: String,
    val media: List<PyqMedia> = emptyList(),
    val highYieldTags: List<String> = emptyList(),
    val clinicalPearls: List<String> = emptyList(),
    val reference: String = "",
    val avgTimeSec: Int = 60,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val jsonFileName: String
        get() = "${qid}_${topic.lowercase().replace(" ", "_")}.json"

    val jsonRelativePath: String
        get() = "content/qbank/${subject.id.toLowerCase()}/${jsonFileName}"

    fun mediaRelativePath(index: Int): String {
        val ext = media.getOrNull(index)?.extension ?: "png"
        return "content/qbank/${subject.id.toLowerCase()}/media/${qid}_${index + 1}.$ext"
    }
}

/** Index file to track all questions without loading them all */
@Serializable
data class PyqIndex(
    val version: String,
    val updatedAt: String,
    val totalQuestions: Int,
    val questions: List<PyqIndexEntry>
) {
    fun getByExam(exam: ExamType): List<PyqIndexEntry> = questions.filter { it.exam == exam }
    fun getBySubject(subject: SubjectCategory): List<PyqIndexEntry> = questions.filter { it.subject == subject }
    fun getByYear(year: Int): List<PyqIndexEntry> = questions.filter { it.year == year }
    fun getByQid(qid: String): PyqIndexEntry? = questions.find { it.qid == qid }
}

@Serializable
data class PyqIndexEntry(
    val qid: String,
    val exam: ExamType,
    val year: Int,
    val session: Exam.Session,
    val subject: SubjectCategory,
    val topic: String,
    val format: QuestionFormat,
    val difficulty: Difficulty,
    val hasMedia: Boolean,
    val mediaCount: Int,
    val jsonPath: String,
    val highYieldTags: List<String> = emptyList(),
    val repeatTags: List<String> = emptyList()
)

@Serializable
data class QBankIndex(
    val version: String,
    val updatedAt: String,
    val totalQuestions: Int,
    val questions: List<QBankIndexEntry>
)

@Serializable
data class QBankIndexEntry(
    val qid: String,
    val subject: SubjectCategory,
    val topic: String,
    val format: QuestionFormat,
    val difficulty: Difficulty,
    val hasMedia: Boolean,
    val mediaCount: Int,
    val jsonPath: String,
    val highYieldTags: List<String> = emptyList()
)