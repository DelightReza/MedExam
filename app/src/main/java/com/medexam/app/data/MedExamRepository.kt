package com.medexam.app.data

import android.content.Context
import com.medexam.app.data.local.*
import com.medexam.app.data.local.CachedContentMapper.toDomain
import com.medexam.app.data.remote.GitHubContentService
import com.medexam.app.domain.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MedExamRepository(
    private val dao: MedExamDao,
    private val prefsRepo: PreferencesRepository,
    private val gitHubService: GitHubContentService = GitHubContentService()
) {
    // Live Room-cached content flows (ZERO hardcoded questions!)
    val cachedQuestionsFlow: Flow<List<Question>> = dao.observeCachedQuestions().map { list ->
        list.map { it.toDomain() }
    }
    val cachedPapersFlow: Flow<List<PreviousYearPaper>> = dao.observeCachedPapers().map { list ->
        list.map { it.toDomain() }
    }
    val cachedImageBankFlow: Flow<List<ImageBankItem>> = dao.observeCachedImages().map { list ->
        list.map { it.toDomain() }
    }

    val attemptsFlow: Flow<List<QuestionAttemptEntity>> = dao.observeAllAttempts()
    val flashcardsFlow: Flow<List<FlashcardEntity>> = dao.observeAllFlashcards()
    val bookmarkFoldersFlow: Flow<List<BookmarkFolderEntity>> = dao.observeBookmarkFolders()
    val bookmarkEntriesFlow: Flow<List<BookmarkEntryEntity>> = dao.observeBookmarkEntries()
    val paperProgressFlow: Flow<List<PaperProgressEntity>> = dao.observePaperProgress()
    val customPresetsFlow: Flow<List<CustomPresetEntity>> = dao.observeCustomPresets()
    val testHistoryFlow: Flow<List<TestHistoryEntity>> = dao.observeTestHistory()
    val preferencesFlow: Flow<UserPreferences> = prefsRepo.preferencesFlow

    /**
     * Initializes default empty folders & preset templates only — never hardcodes questions.
     */
    suspend fun ensureDefaultFoldersAndPresets() {
        val now = System.currentTimeMillis()
        if (dao.countBookmarkFolders() == 0) {
            dao.upsertBookmarkFolders(
                listOf(
                    BookmarkFolderEntity("folder_volatile", "Volatile Facts", "High-yield tables & numbers", 0, now - 3000),
                    BookmarkFolderEntity("folder_silly", "Silly Mistakes", "Read-twice exam traps", 1, now - 2000),
                    BookmarkFolderEntity("folder_final", "Final Week Revision", "Must-review 7 days pre-exam", 2, now - 1000)
                )
            )
        }
        if (dao.countPresets() == 0) {
            dao.upsertPresets(
                listOf(
                    CustomPresetEntity(
                        presetId = "preset_ibq_blitz",
                        name = "High-Yield Image & Slides Blitz",
                        questionCount = 25,
                        isTimedMode = false,
                        examsCsv = "NEET_PG,INI_CET,FMGE",
                        minYear = 2020,
                        maxYear = 2026,
                        difficultiesCsv = "EASY,MEDIUM,HARD",
                        tagsCsv = "#Slides,#Instruments,#RepeatTopic"
                    ),
                    CustomPresetEntity(
                        presetId = "preset_inicet_hard",
                        name = "INI-CET 50-Q Tough Clinicals",
                        questionCount = 50,
                        isTimedMode = true,
                        examsCsv = "INI_CET",
                        minYear = 2020,
                        maxYear = 2026,
                        difficultiesCsv = "MEDIUM,HARD",
                        tagsCsv = "#DrugOfChoice,#InvestigationOfChoice"
                    ),
                    CustomPresetEntity(
                        presetId = "preset_fmge_pass",
                        name = "FMGE Rapid Revision Booster",
                        questionCount = 30,
                        isTimedMode = false,
                        examsCsv = "FMGE,NEET_PG",
                        minYear = 2019,
                        maxYear = 2026,
                        difficultiesCsv = "EASY,MEDIUM",
                        tagsCsv = "#MostCommon,#RepeatTopic"
                    )
                )
            )
        }
    }

    /**
     * Seeds Room SQLite from the bundled /content JSON packs (packaged via Gradle assets)
     * when the local cache is empty or running an older offline pack version, enabling instant
     * offline study for FMGE, INI-CET & NEET PG without touching user study progress.
     */
    suspend fun seedBundledContentIfEmpty(context: Context): SyncStatus.Synced? {
        val existingCount = dao.countCachedQuestions()
        val prefs = prefsRepo.preferencesFlow.first()
        val bundle = gitHubService.loadBundledContent(context).getOrNull() ?: return null
        if (bundle.questions.isEmpty()) return null

        val isOlderOfflinePack = existingCount > 0 &&
            prefs.lastSyncedLabel.startsWith("Offline Pack") &&
            prefs.libraryVersion != bundle.version
        val bundledHasMoreQuestions = bundle.questions.size > existingCount

        if (existingCount > 0 && !isOlderOfflinePack && !bundledHasMoreQuestions) return null

        dao.replaceCachedQuestions(bundle.questions)
        if (bundle.papers.isNotEmpty()) {
            dao.replaceCachedPapers(bundle.papers)
        } else {
            val autoPapers = synthesizePapersFromQuestions(bundle.questions)
            if (autoPapers.isNotEmpty()) {
                dao.replaceCachedPapers(autoPapers)
            }
        }
        if (bundle.images.isNotEmpty()) {
            dao.replaceCachedImages(bundle.images)
        }
        if (bundle.flashcards.isNotEmpty()) {
            dao.insertNewFlashcardsIgnoreExisting(bundle.flashcards)
        }

        val label = "Offline Pack · v${bundle.version}"
        prefsRepo.updateSyncMetadata(bundle.version, label)
        return SyncStatus.Synced(
            version = bundle.version,
            questionCount = bundle.questions.size,
            label = label
        )
    }

    /**
     * Fetches manifest.json + question packs + papers + flashcards + IBQs from GitHub
     * and caches them locally in Room SQLite for offline study.
     */
    suspend fun syncFromGitHub(): Result<SyncStatus.Synced> {
        val prefs = prefsRepo.preferencesFlow.first()
        val result = gitHubService.fetchRepositoryContent(
            owner = prefs.githubOwner,
            repo = prefs.githubRepo,
            branch = prefs.githubBranch
        )
        return result.map { bundle ->
            val existingCount = dao.countCachedQuestions()
            val hasRemoteQuestions = bundle.questions.isNotEmpty()

            // Replace cached question/paper/image libraries only when remote has content or cache is empty
            if (hasRemoteQuestions || existingCount == 0) {
                dao.replaceCachedQuestions(bundle.questions)
            }
            if (bundle.papers.isNotEmpty()) {
                dao.replaceCachedPapers(bundle.papers)
            } else if (hasRemoteQuestions) {
                // Auto-synthesize PYP papers grouped by Exam + Year if papers.json is empty
                val autoPapers = synthesizePapersFromQuestions(bundle.questions)
                if (autoPapers.isNotEmpty()) {
                    dao.replaceCachedPapers(autoPapers)
                }
            }
            if (bundle.images.isNotEmpty()) {
                dao.replaceCachedImages(bundle.images)
            }
            if (bundle.flashcards.isNotEmpty()) {
                // IGNORE keeps existing SM-2 intervals/easeFactor intact while adding new GitHub cards!
                dao.insertNewFlashcardsIgnoreExisting(bundle.flashcards)
            }

            val effectiveCount = if (hasRemoteQuestions) bundle.questions.size else existingCount
            val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
            val label = if (hasRemoteQuestions) {
                "Synced · ${sdf.format(Date())}"
            } else if (existingCount > 0) {
                "Offline Pack · $existingCount Qs"
            } else {
                "Synced · ${sdf.format(Date())}"
            }
            if (hasRemoteQuestions || existingCount == 0) {
                prefsRepo.updateSyncMetadata(bundle.version, label)
            }

            SyncStatus.Synced(
                version = if (hasRemoteQuestions) bundle.version else prefs.libraryVersion,
                questionCount = effectiveCount,
                label = label
            )
        }
    }

    /**
     * Allows importing an extracted JSON pack directly into Room cache for instant local testing.
     */
    suspend fun importLocalQuestionsJson(rawJson: String): Result<Int> = runCatching {
        val prefs = prefsRepo.preferencesFlow.first()
        val parsed = gitHubService.parseQuestionsJson(rawJson, prefs.rawBaseUrl, "local_import")
        require(parsed.isNotEmpty()) { "No valid questions found in JSON." }
        dao.upsertCachedQuestions(parsed)

        val autoPapers = synthesizePapersFromQuestions(parsed)
        if (autoPapers.isNotEmpty()) {
            dao.upsertCachedPapers(autoPapers)
        }
        val derivedImages = parsed.filter { !it.imageUrl.isNullOrBlank() }.map { q ->
            CachedImageBankEntity(
                id = "ibq_${q.id}",
                title = q.topicName,
                modalityName = q.imageModalityName ?: "RADIOLOGY",
                subjectId = q.subjectId,
                diagnosis = q.pearlTitle.ifBlank { q.topicName },
                pearl = q.explanationSummary.take(240),
                examTag = "${q.examName.replace('_', ' ')} ${q.year}",
                imageUrl = q.imageUrl.orEmpty(),
                caption = q.imageCaption ?: q.topicName,
                linkedQuestionId = q.id
            )
        }
        if (derivedImages.isNotEmpty()) {
            dao.upsertCachedImages(derivedImages)
        }
        prefsRepo.updateSyncMetadata("Local Import", "Imported ${parsed.size} Qs")
        parsed.size
    }

    private fun synthesizePapersFromQuestions(questions: List<CachedQuestionEntity>): List<CachedPaperEntity> {
        return questions
            .groupBy { it.examName to it.year }
            .map { (key, qs) ->
                val (examName, year) = key
                val examDisplay = ExamType.entries.firstOrNull { it.name == examName }?.displayName ?: examName
                CachedPaperEntity(
                    id = "pyp_${examName.lowercase()}_$year",
                    examName = examName,
                    title = "$examDisplay $year",
                    year = year,
                    sessionLabel = "${qs.size} Extracted PYQs · GitHub Synced",
                    questionIdsJson = CachedContentMapper.encodeStringList(qs.map { it.id }),
                    sectionMinutes = when (examName) {
                        "INI_CET" -> 45
                        "FMGE" -> 50
                        else -> 42
                    }
                )
            }
            .sortedByDescending { it.year }
    }

    suspend fun clearLocalContentCache() {
        dao.clearCachedQuestions()
        dao.clearCachedPapers()
        dao.clearCachedImages()
        prefsRepo.updateSyncMetadata("Not synced", "Cache cleared")
    }

    suspend fun recordAnswer(
        questionId: String,
        isCorrect: Boolean,
        selectedOptionIndex: Int?,
        isGuessed: Boolean,
        isMarked: Boolean,
        timeSpentSec: Int,
        mistakeReason: MistakeReason?
    ): Boolean {
        val existing = dao.getAttempt(questionId)
        var justClearedMistake = false

        val nextStreak: Int
        val nextActiveMistake: Boolean
        val nextClearedMistake: Boolean

        if (isCorrect) {
            if (existing != null && existing.isMistakeActive) {
                nextStreak = existing.consecutiveCorrectAfterError + 1
                if (nextStreak >= 2) {
                    nextActiveMistake = false
                    nextClearedMistake = true
                    justClearedMistake = true
                } else {
                    nextActiveMistake = true
                    nextClearedMistake = false
                }
            } else {
                nextStreak = existing?.consecutiveCorrectAfterError ?: 0
                nextActiveMistake = false
                nextClearedMistake = existing?.isMistakeCleared ?: false
            }
        } else {
            nextStreak = 0
            nextActiveMistake = true
            nextClearedMistake = false
        }

        dao.upsertAttempt(
            QuestionAttemptEntity(
                questionId = questionId,
                isCorrect = isCorrect,
                selectedOptionIndex = selectedOptionIndex,
                isGuessed = isGuessed,
                isMarked = isMarked,
                timeSpentSec = timeSpentSec.coerceAtLeast(1),
                mistakeReasonName = mistakeReason?.name ?: existing?.mistakeReasonName,
                consecutiveCorrectAfterError = nextStreak,
                isMistakeActive = nextActiveMistake,
                isMistakeCleared = nextClearedMistake,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        return justClearedMistake
    }

    suspend fun tagMistakeReason(questionId: String, reason: MistakeReason) {
        val existing = dao.getAttempt(questionId)
        if (existing != null) {
            dao.upsertAttempt(existing.copy(mistakeReasonName = reason.name, updatedAtMillis = System.currentTimeMillis()))
        } else {
            dao.upsertAttempt(
                QuestionAttemptEntity(
                    questionId = questionId,
                    isCorrect = false,
                    selectedOptionIndex = null,
                    mistakeReasonName = reason.name,
                    isMistakeActive = true
                )
            )
        }
    }

    suspend fun reviewFlashcard(card: FlashcardEntity, rating: SrsRating) {
        val next = SpacedRepetitionEngine.computeNext(
            easeFactor = card.easeFactor,
            intervalDays = card.intervalDays,
            repetitions = card.repetitions,
            rating = rating
        )
        dao.upsertFlashcard(
            card.copy(
                easeFactor = next.nextEaseFactor,
                intervalDays = next.nextIntervalDays,
                repetitions = next.nextRepetitions,
                dueAtMillis = next.nextDueAtMillis,
                lastReviewedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun addFlashcardFromQuestion(question: Question) {
        val card = FlashcardEntity(
            cardId = "fc_q_${question.id}",
            subjectId = question.subjectId,
            topic = question.topicName,
            examTag = "${question.exam.displayName} ${question.year}",
            front = question.stem.take(220) + if (question.stem.length > 220) "…" else "",
            back = if (question.format == QuestionFormat.MULTIPLE_TRUE_FALSE) {
                question.mtfStatements.joinToString("\n") { (if (it.isTrue) "TRUE: " else "FALSE: ") + it.statement }
            } else {
                question.options.getOrElse(question.correctOptionIndex) { "" }
            },
            pearl = question.pearl.keyPoints.firstOrNull() ?: question.pearl.title,
            dueAtMillis = System.currentTimeMillis()
        )
        dao.upsertFlashcard(card)
    }

    suspend fun createCustomFlashcard(subjectId: String, topic: String, front: String, back: String, pearl: String) {
        val id = "fc_custom_${System.currentTimeMillis()}"
        dao.upsertFlashcard(
            FlashcardEntity(
                cardId = id,
                subjectId = subjectId,
                topic = topic.ifBlank { "High-Yield Concept" },
                examTag = "Custom Card",
                front = front.trim(),
                back = back.trim(),
                pearl = pearl.trim().ifBlank { "Spaced repetition active (SM-2)" },
                dueAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleBookmark(questionId: String, folderId: String, currentlyBookmarkedInFolder: Boolean) {
        if (currentlyBookmarkedInFolder) {
            dao.removeBookmarkEntry(questionId, folderId)
        } else {
            dao.insertBookmarkEntry(BookmarkEntryEntity(questionId, folderId))
        }
    }

    suspend fun removeBookmarkAllFolders(questionId: String) = dao.removeBookmarkForQuestion(questionId)

    suspend fun createBookmarkFolder(name: String, subtitle: String, colorIndex: Int) {
        dao.upsertBookmarkFolder(
            BookmarkFolderEntity(
                folderId = "folder_${System.currentTimeMillis()}",
                name = name.trim(),
                subtitle = subtitle.trim().ifBlank { "Custom revision collection" },
                colorIndex = colorIndex
            )
        )
    }

    suspend fun savePaperProgress(progress: PaperProgressEntity) = dao.upsertPaperProgress(progress)
    suspend fun saveCustomPreset(preset: CustomPresetEntity) = dao.upsertPreset(preset)
    suspend fun deleteCustomPreset(presetId: String) = dao.deletePreset(presetId)
    suspend fun recordTestHistory(history: TestHistoryEntity) = dao.insertTestHistory(history)

    suspend fun resetAllStatistics() {
        dao.clearAllAttempts()
        dao.clearPaperProgress()
        dao.clearTestHistory()
    }

    suspend fun setTargetExam(exam: ExamType) = prefsRepo.setTargetExam(exam)
    suspend fun setThemeMode(mode: ThemeMode) = prefsRepo.setThemeMode(mode)
    suspend fun setDynamicColor(enabled: Boolean) = prefsRepo.setDynamicColor(enabled)
    suspend fun setFontSizeScale(scale: FontSizeScale) = prefsRepo.setFontSizeScale(scale)
    suspend fun setDailyGoal(goal: Int) = prefsRepo.setDailyGoal(goal)
    suspend fun setHapticsEnabled(enabled: Boolean) = prefsRepo.setHapticsEnabled(enabled)
    suspend fun setSoundEnabled(enabled: Boolean) = prefsRepo.setSoundEnabled(enabled)
    suspend fun setEnablePrereleaseUpdates(enabled: Boolean) = prefsRepo.setEnablePrereleaseUpdates(enabled)
    suspend fun setGitHubRepoConfig(owner: String, repo: String, branch: String) =
        prefsRepo.setGitHubRepoConfig(owner, repo, branch)

    fun exportProgressSummary(
        cachedQuestionCount: Int,
        attempts: List<QuestionAttemptEntity>,
        flashcards: List<FlashcardEntity>,
        history: List<TestHistoryEntity>
    ): String {
        val correct = attempts.count { it.isCorrect }
        val activeMistakes = attempts.count { it.isMistakeActive }
        return buildString {
            appendLine("{")
            appendLine("  \"app\": \"MedExam\",")
            appendLine("  \"sourceRepo\": \"https://github.com/DelightReza/MedExam\",")
            appendLine("  \"exportedAt\": ${System.currentTimeMillis()},")
            appendLine("  \"cachedQuestions\": $cachedQuestionCount,")
            appendLine("  \"totalQuestionsSolved\": ${attempts.size},")
            appendLine("  \"totalCorrect\": $correct,")
            appendLine("  \"activeMistakes\": $activeMistakes,")
            appendLine("  \"flashcardsCount\": ${flashcards.size},")
            appendLine("  \"completedTests\": ${history.size}")
            appendLine("}")
        }
    }
}
