package com.medexam.app.domain

import androidx.annotation.DrawableRes

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED")
}

enum class FontSizeScale(val label: String, val multiplier: Float) {
    S("S", 0.90f),
    M("M", 1.00f),
    L("L", 1.14f),
    XL("XL", 1.28f)
}

enum class ExamType(
    val displayName: String,
    val totalQuestions: Int,
    val totalMinutes: Int,
    val sectionsCount: Int,
    val patternSummary: String,
    val positiveMark: Double,
    val negativeSbaPenalty: Double,
    val negativeMtfPenalty: Double,
    val maxMarks: Int,
    val passMarks: Int?
) {
    NEET_PG(
        displayName = "NEET PG",
        totalQuestions = 180,
        totalMinutes = 210,
        sectionsCount = 5,
        patternSummary = "180 Qs · 210 mins · 5 Locked Sections · +4 / -1",
        positiveMark = 4.0,
        negativeSbaPenalty = 1.0,
        negativeMtfPenalty = 1.0,
        maxMarks = 720,
        passMarks = null
    ),
    INI_CET(
        displayName = "INI-CET",
        totalQuestions = 200,
        totalMinutes = 180,
        sectionsCount = 4,
        patternSummary = "200 Qs · 180 mins · 4 Locked Sections · +1 / -⅓ (SBA) & -⅕ (MTF)",
        positiveMark = 1.0,
        negativeSbaPenalty = 1.0 / 3.0,
        negativeMtfPenalty = 0.2,
        maxMarks = 200,
        passMarks = null
    ),
    FMGE(
        displayName = "FMGE",
        totalQuestions = 300,
        totalMinutes = 300,
        sectionsCount = 6,
        patternSummary = "300 Qs · 2 Parts × 150 mins · 3 Locked Sections/Part · +1 / 0 (Pass 150)",
        positiveMark = 1.0,
        negativeSbaPenalty = 0.0,
        negativeMtfPenalty = 0.0,
        maxMarks = 300,
        passMarks = 150
    )
}

enum class SubjectCategory(val label: String) {
    ALL("All (19)"),
    PRE("Pre"),
    PARA("Para"),
    CLINICAL("Clinical")
}

enum class QuestionFormat(val label: String) {
    CLINICAL_VIGNETTE("Clinical Vignette"),
    ONE_LINER("One-Liner"),
    IMAGE_BASED("Image-Based"),
    MULTIPLE_TRUE_FALSE("Multiple True-False")
}

enum class Difficulty(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

enum class AttemptStatusFilter(val label: String) {
    UNATTEMPTED("Unattempted"),
    INCORRECT("Incorrect"),
    CORRECT("Correct"),
    BOOKMARKED("Bookmarked"),
    GUESSED("Guessed")
}

enum class QuestionSortOption(val label: String) {
    NEWEST("Newest"),
    MOST_REPEATED("Most Repeated"),
    DIFFICULTY("Difficulty"),
    SHUFFLE("Shuffle")
}

enum class MistakeReason(val label: String) {
    CONCEPT_GAP("Concept Gap"),
    MISREAD("Misread"),
    SILLY_MISTAKE("Silly Mistake"),
    WILD_GUESS("Wild Guess")
}

enum class ImageModality(val label: String) {
    RADIOLOGY("Radiology"),
    PATHOLOGY("Pathology"),
    DERMATOLOGY("Dermatology"),
    INSTRUMENTS("Instruments"),
    ECG("ECG"),
    OPHTHAL_ENT("Ophthal/ENT")
}

enum class ClinicalIllustrationType {
    NONE,
    LARYNGOSCOPE_MACINTOSH,
    CHERRY_RED_SPOT_FUNDUS,
    KOCHERS_FORCEPS,
    TYMPANIC_MEMBRANE_AOM
}

enum class HighlightColor(val key: String) {
    YELLOW("yellow"),
    GREEN("green"),
    PINK("pink")
}

enum class SessionMode(val label: String) {
    PRACTICE("Practice Mode"),
    CBT_TIMED("Real CBT Exam Mode")
}

enum class SrsRating(val label: String) {
    AGAIN("Again"),
    HARD("Hard"),
    GOOD("Good"),
    EASY("Easy")
}

data class MedicalSubject(
    val id: String,
    val name: String,
    val shortName: String,
    val category: SubjectCategory,
    val iconKey: String,
    val isHighYield: Boolean
)

data class MtfStatement(
    val statement: String,
    val isTrue: Boolean
)

enum class MediaContentType {
    IMAGE,
    VIDEO,
    AUDIO
}

data class ClinicalMediaAsset(
    @DrawableRes val drawableRes: Int? = null,
    val imageUrl: String? = null,
    val illustrationType: ClinicalIllustrationType = ClinicalIllustrationType.NONE,
    val modality: ImageModality,
    val caption: String,
    val contentType: MediaContentType = MediaContentType.IMAGE
)

data class HighYieldPearl(
    val title: String,
    val mnemonic: String? = null,
    val keyPoints: List<String>,
    val comparisonRows: List<Pair<String, String>> = emptyList()
)

data class Question(
    val id: String,
    val subjectId: String,
    val topicId: String,
    val topicName: String,
    val exam: ExamType,
    val year: Int,
    val repeatTags: List<String> = emptyList(),
    val format: QuestionFormat,
    val difficulty: Difficulty,
    val highYieldTags: List<String> = emptyList(),
    val stem: String,
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0,
    val mtfStatements: List<MtfStatement> = emptyList(),
    val peerDistribution: List<Int> = emptyList(),
    val media: ClinicalMediaAsset? = null,
    val explanationSummary: String,
    val distractorExclusions: List<String>,
    val pearl: HighYieldPearl,
    val referenceCitation: String,
    val avgTimeSec: Int = 48
)

data class PreviousYearPaper(
    val id: String,
    val exam: ExamType,
    val title: String,
    val year: Int,
    val sessionLabel: String,
    val questionIds: List<String> = emptyList(),
    val sectionMinutes: Int,
    val totalQuestionCount: Int = questionIds.size,
    val sourceFilterName: String = "ALL",
    val isAllYearsCombined: Boolean = false
)

data class DailySprint(
    val id: String,
    val title: String,
    val subtitle: String,
    val questionCount: Int,
    val estimatedMinutes: Int,
    val badge: String,
    val tagFilter: String? = null
)

data class ImageBankItem(
    val id: String,
    val title: String,
    val modality: ImageModality,
    val subjectId: String,
    val diagnosis: String,
    val pearl: String,
    val examTag: String,
    val media: ClinicalMediaAsset,
    val linkedQuestionId: String
)

data class QuestionFilterState(
    val exams: Set<ExamType> = emptySet(),
    val minYear: Int = 2018,
    val maxYear: Int = 2026,
    val subjectIds: Set<String> = emptySet(),
    val topicIds: Set<String> = emptySet(),
    val statuses: Set<AttemptStatusFilter> = emptySet(),
    val formats: Set<QuestionFormat> = emptySet(),
    val highYieldTags: Set<String> = emptySet(),
    val difficulties: Set<Difficulty> = emptySet(),
    val sortBy: QuestionSortOption = QuestionSortOption.NEWEST
) {
    val activeFilterCount: Int
        get() {
            var count = 0
            if (exams.isNotEmpty()) count++
            if (minYear != 2018 || maxYear != 2026) count++
            if (subjectIds.isNotEmpty() || topicIds.isNotEmpty()) count++
            if (statuses.isNotEmpty()) count++
            if (formats.isNotEmpty()) count++
            if (highYieldTags.isNotEmpty()) count++
            if (difficulties.isNotEmpty()) count++
            if (sortBy != QuestionSortOption.NEWEST) count++
            return count
        }
}

data class CustomModuleConfig(
    val name: String = "",
    val questionCount: Int = 25,
    val mode: SessionMode = SessionMode.PRACTICE,
    val exams: Set<ExamType> = setOf(ExamType.NEET_PG, ExamType.INI_CET, ExamType.FMGE),
    val minYear: Int = 2018,
    val maxYear: Int = 2026,
    val statuses: Set<AttemptStatusFilter> = emptySet(),
    val subjectIds: Set<String> = emptySet(),
    val topicIds: Set<String> = emptySet(),
    val formats: Set<QuestionFormat> = emptySet(),
    val highYieldTags: Set<String> = emptySet(),
    val difficulties: Set<Difficulty> = setOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD)
)

data class SessionQuestionState(
    val question: Question,
    val sectionIndex: Int = 0,
    val visited: Boolean = false,
    val selectedOptionIndex: Int? = null,
    val mtfSelections: Map<Int, Boolean> = emptyMap(),
    val struckOutOptions: Set<Int> = emptySet(),
    val isGuessed: Boolean = false,
    val isMarkedForReview: Boolean = false,
    val timeSpentSec: Int = 0,
    val isRevealed: Boolean = false,
    val mistakeReason: MistakeReason? = null,
    val sentenceHighlights: Map<Int, HighlightColor> = emptyMap()
) {
    val isAnswered: Boolean
        get() = if (question.format == QuestionFormat.MULTIPLE_TRUE_FALSE) {
            mtfSelections.isNotEmpty()
        } else {
            selectedOptionIndex != null
        }

    fun isCorrectAnswer(): Boolean {
        return if (question.format == QuestionFormat.MULTIPLE_TRUE_FALSE) {
            if (mtfSelections.size < question.mtfStatements.size) false
            else question.mtfStatements.indices.all { idx ->
                mtfSelections[idx] == question.mtfStatements[idx].isTrue
            }
        } else {
            selectedOptionIndex == question.correctOptionIndex
        }
    }
}

data class ActiveSessionState(
    val sessionId: String,
    val title: String,
    val exam: ExamType,
    val mode: SessionMode,
    val paperId: String? = null,
    val questions: List<SessionQuestionState>,
    val currentIndex: Int = 0,
    val sectionCount: Int = 1,
    val currentSectionIndex: Int = 0,
    val lockedSections: Set<Int> = emptySet(),
    val sectionSecondsRemaining: Int = 0,
    val isSubmitted: Boolean = false,
    val isReviewMode: Boolean = false
)

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data class Checking(val message: String = "Checking for question bank updates...") : SyncStatus
    data class Syncing(
        val message: String,
        val downloadedCount: Int = 0,
        val totalCount: Int = 0,
        val activeSubjectId: String? = null
    ) : SyncStatus
    data class Paused(
        val version: String,
        val downloadedCount: Int,
        val totalCount: Int,
        val activeSubjectId: String? = null,
        val message: String = "Download paused"
    ) : SyncStatus
    data class UpdateAvailable(
        val remoteVersion: String,
        val localVersion: String,
        val downloadedCount: Int,
        val totalCount: Int
    ) : SyncStatus {
        val remainingCount: Int get() = (totalCount - downloadedCount).coerceAtLeast(0)
    }
    data class Synced(val version: String, val questionCount: Int, val label: String) : SyncStatus
    data class Error(val message: String) : SyncStatus
}

data class SubjectDownloadProgress(
    val subjectId: String,
    val downloadedCount: Int,
    val totalRemoteCount: Int,
    val isDownloading: Boolean = false
) {
    val remainingCount: Int get() = (totalRemoteCount - downloadedCount).coerceAtLeast(0)
    val isComplete: Boolean get() = totalRemoteCount > 0 && downloadedCount >= totalRemoteCount
}

data class UserPreferences(
    val targetExam: ExamType = ExamType.NEET_PG,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val fontSizeScale: FontSizeScale = FontSizeScale.M,
    val dailyGoalQuestions: Int = 75,
    val streakDays: Int = 14,
    val examCountdownDays: Int = 84,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val githubOwner: String = "DelightReza",
    val githubRepo: String = "MedExam",
    val githubBranch: String = "main",
    val libraryVersion: String = "Not synced",
    val lastSyncedLabel: String = "Not synced yet",
    val pendingSyncVersion: String = "",
    val auxSyncedVersion: String = "",
    val subjectSyncShas: Map<String, String> = emptyMap(),
    val enablePrereleaseUpdates: Boolean = false
) {
    val rawBaseUrl: String
        get() = "https://raw.githubusercontent.com/$githubOwner/$githubRepo/$githubBranch"

    val displayLibraryVersion: String
        get() = libraryVersion.substringBefore('#').ifBlank { "Not synced" }
}
