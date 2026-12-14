package com.medexam.app.data

import com.medexam.app.data.local.*
import com.medexam.app.data.local.CachedContentMapper.toDomain
import com.medexam.app.data.local.CachedContentMapper.toSummaryDomain
import com.medexam.app.data.remote.GitHubContentService
import com.medexam.app.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MedExamRepository(
    private val dao: MedExamDao,
    private val prefsRepo: PreferencesRepository,
    private val gitHubService: GitHubContentService = GitHubContentService()
) {
    /**
     * Lightweight metadata-only question flow (omits large stem/options/explanation/pearl blobs)
     * so 100k+ downloaded questions stay ~10x smaller in memory and never stall the UI thread.
     */
    val cachedQuestionsFlow: Flow<List<Question>> = dao.observeCachedQuestionSummaries()
        .conflate()
        .map { list -> list.map { it.toSummaryDomain() } }
        .flowOn(Dispatchers.Default)

    /** Full hydrated entities ONLY for active mistakes (capped at 250) so Mistake Notebook shows stems instantly. */
    val activeMistakeQuestionsFlow: Flow<List<Question>> = dao.observeActiveMistakeQuestions()
        .conflate()
        .map { list -> list.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val cachedPapersFlow: Flow<List<PreviousYearPaper>> = dao.observeCachedPapers()
        .conflate()
        .map { list -> list.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val cachedImageBankFlow: Flow<List<ImageBankItem>> = dao.observeCachedImages()
        .conflate()
        .map { list -> list.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val attemptsFlow: Flow<List<QuestionAttemptEntity>> = dao.observeAllAttempts()
    val flashcardsFlow: Flow<List<FlashcardEntity>> = dao.observeAllFlashcards()
    val bookmarkFoldersFlow: Flow<List<BookmarkFolderEntity>> = dao.observeBookmarkFolders()
    val bookmarkEntriesFlow: Flow<List<BookmarkEntryEntity>> = dao.observeBookmarkEntries()
    val paperProgressFlow: Flow<List<PaperProgressEntity>> = dao.observePaperProgress()
    val customPresetsFlow: Flow<List<CustomPresetEntity>> = dao.observeCustomPresets()
    val testHistoryFlow: Flow<List<TestHistoryEntity>> = dao.observeTestHistory()
    val preferencesFlow: Flow<UserPreferences> = prefsRepo.preferencesFlow

    /**
     * Hydrates full [Question] records (stem, options, explanations, pearls) on demand from SQLite
     * in chunks of 500 to stay safely below SQLite's bind-parameter limit while preserving input order.
     */
    suspend fun getQuestionsByIds(ids: List<String>): List<Question> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val fetched = HashMap<String, Question>(ids.size)
        ids.distinct().chunked(500).forEach { chunk ->
            dao.getCachedQuestionsByIds(chunk).forEach { entity ->
                fetched[entity.id] = entity.toDomain()
            }
        }
        ids.mapNotNull { fetched[it] }
    }

    /**
     * Fast SQLite-backed search across 100k+ questions (searches full stems, topics, subjects, and tags)
     * returning up to [limit] fully hydrated questions without holding all stems in RAM.
     */
    suspend fun searchQuestions(query: String, limit: Int = 60): List<Question> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        val rows = if (trimmed.isBlank()) {
            dao.getRecentCachedQuestions(limit = 16)
        } else {
            dao.searchCachedQuestions(query = trimmed, limit = limit)
        }
        rows.map { it.toDomain() }
    }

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

    data class CatalogSyncCheck(
        val catalog: com.medexam.app.data.remote.RemoteQBankCatalog,
        val downloadedTotalForVersion: Int,
        val downloadedBySubjectForVersion: Map<String, Int>,
        val totalCachedInRoom: Int,
        val isFullyUpToDate: Boolean,
        val isPartialResume: Boolean
    )

    data class IncrementalSyncResult(
        val version: String,
        val downloadedTotalForVersion: Int,
        val totalCatalogCount: Int,
        val downloadedBySubjectForVersion: Map<String, Int>,
        val isFullyComplete: Boolean,
        val label: String
    )

    suspend fun cachedQuestionCount(): Int = dao.countCachedQuestions()

    /**
     * Fast metadata-only check against GitHub manifest + indexes.
     * Computes exact downloaded vs total counts overall and per subject without downloading questions.
     */
    suspend fun inspectRemoteCatalog(): Result<CatalogSyncCheck> {
        val prefs = prefsRepo.preferencesFlow.first()
        return gitHubService.fetchRemoteCatalog(
            owner = prefs.githubOwner,
            repo = prefs.githubRepo,
            branch = prefs.githubBranch
        ).map { catalog ->
            computeCatalogCheck(catalog, prefs)
        }
    }

    suspend fun computeCatalogCheck(
        catalog: com.medexam.app.data.remote.RemoteQBankCatalog,
        prefsOverride: UserPreferences? = null
    ): CatalogSyncCheck {
        val prefs = prefsOverride ?: prefsRepo.preferencesFlow.first()
        val meta = dao.getCachedQuestionMeta()

        if (catalog.isSplitCatalog) {
            val roomCountsBySubject = meta.groupingBy { it.subjectId.trim().lowercase() }.eachCount()
            val downloadedBySubject = LinkedHashMap<String, Int>(catalog.subjectSpecs.size)
            var downloadedTotal = 0
            var allSubjectsSynced = catalog.subjectSpecs.isNotEmpty()

            for ((subjectId, spec) in catalog.subjectSpecs) {
                val remoteTotal = spec.totalQuestions.coerceAtLeast(0)
                val roomCount = roomCountsBySubject[subjectId] ?: 0
                val savedSha = prefs.subjectSyncShas[subjectId].orEmpty()
                val shaMatches = spec.subjectSha.isNotBlank() && savedSha == spec.subjectSha
                val subjectSynced = remoteTotal == 0 || (shaMatches && roomCount >= remoteTotal)

                val effectiveDone = when {
                    subjectSynced -> remoteTotal
                    roomCount >= remoteTotal && remoteTotal > 0 -> (remoteTotal - 1).coerceAtLeast(0)
                    else -> roomCount.coerceAtMost(remoteTotal)
                }

                downloadedBySubject[subjectId] = effectiveDone
                downloadedTotal += effectiveDone
                if (!subjectSynced) {
                    allSubjectsSynced = false
                }
            }

            val isFullyUpToDate = catalog.totalQuestions > 0 && allSubjectsSynced
            val isPartialResume = !isFullyUpToDate && downloadedTotal > 0

            if (isFullyUpToDate && prefs.libraryVersion != catalog.revisionKey) {
                val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                prefsRepo.updateSyncMetadata(catalog.revisionKey, "Synced · ${sdf.format(Date())}", pendingVersion = "")
            }

            return CatalogSyncCheck(
                catalog = catalog,
                downloadedTotalForVersion = downloadedTotal,
                downloadedBySubjectForVersion = downloadedBySubject,
                totalCachedInRoom = meta.size,
                isFullyUpToDate = isFullyUpToDate,
                isPartialResume = isPartialResume
            )
        }

        // Legacy monolithic catalog path
        val upToDateIds = upToDateIdsForPointers(meta, catalog.pointers, catalog, prefs.libraryVersion)

        val downloadedBySubject = mutableMapOf<String, Int>()
        var downloadedTotal = 0
        for (pointer in catalog.pointers) {
            if (pointer.qid.trim().uppercase() in upToDateIds) {
                downloadedTotal++
                downloadedBySubject[pointer.subjectId] = (downloadedBySubject[pointer.subjectId] ?: 0) + 1
            }
        }

        val revisionMatches = prefs.libraryVersion == catalog.revisionKey ||
            prefs.pendingSyncVersion == catalog.revisionKey ||
            (catalog.hasPerQuestionHashes && downloadedTotal >= catalog.totalQuestions)

        val isFullyUpToDate = catalog.totalQuestions > 0 &&
            downloadedTotal >= catalog.totalQuestions &&
            revisionMatches

        val isPartialResume = !isFullyUpToDate && downloadedTotal > 0

        if (isFullyUpToDate && prefs.libraryVersion != catalog.revisionKey) {
            val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
            prefsRepo.updateSyncMetadata(catalog.revisionKey, "Synced · ${sdf.format(Date())}", pendingVersion = "")
        }

        return CatalogSyncCheck(
            catalog = catalog,
            downloadedTotalForVersion = downloadedTotal,
            downloadedBySubjectForVersion = downloadedBySubject,
            totalCachedInRoom = meta.size,
            isFullyUpToDate = isFullyUpToDate,
            isPartialResume = isPartialResume
        )
    }

    /**
     * Resumable incremental download for the full QBank OR a single [subjectIdFilter].
     * - For split per-subject catalogs (`content/indexes/subjects/{subject}.json`), streams ONLY
     *   one lightweight subject index at a time via JsonReader, keeping RAM constant even for 100k+ Qs.
     * - Compares per-question `sha` hashes so ONLY newly added or modified question JSONs are
     *   downloaded, overwriting outdated rows in place without losing study progress.
     * - Flushes every batch of ~36 questions directly into Room so already-downloaded questions
     *   are immediately usable and survive Pause or app restart.
     */
    suspend fun downloadCatalogIncremental(
        catalog: com.medexam.app.data.remote.RemoteQBankCatalog,
        subjectIdFilter: String? = null,
        forceRefresh: Boolean = false,
        onProgress: (downloadedCount: Int, totalCount: Int, currentSubjectId: String?) -> Unit
    ): Result<IncrementalSyncResult> {
        val prefs = prefsRepo.preferencesFlow.first()

        return try {
            // 1. Sync lightweight papers, flashcards & explicit image bank once per catalog revision (or on forceRefresh)
            if (prefs.auxSyncedVersion != catalog.revisionKey || (forceRefresh && subjectIdFilter == null)) {
                gitHubService.fetchAuxiliaryContent(catalog, forceRefresh = forceRefresh).onSuccess { aux ->
                    if (aux.papers.isNotEmpty()) {
                        dao.replaceCachedPapers(aux.papers)
                    }
                    if (aux.explicitImages.isNotEmpty()) {
                        dao.upsertCachedImages(aux.explicitImages)
                    }
                    if (aux.flashcards.isNotEmpty()) {
                        dao.insertNewFlashcardsIgnoreExisting(aux.flashcards)
                    }
                    prefsRepo.setAuxSyncedVersion(catalog.revisionKey)
                }
            }

            if (catalog.isSplitCatalog) {
                downloadSplitCatalogIncremental(
                    catalog = catalog,
                    initialPrefs = prefs,
                    subjectIdFilter = subjectIdFilter,
                    forceRefresh = forceRefresh,
                    onProgress = onProgress
                )
            } else {
                downloadLegacyCatalogIncremental(
                    catalog = catalog,
                    prefs = prefs,
                    subjectIdFilter = subjectIdFilter,
                    forceRefresh = forceRefresh,
                    onProgress = onProgress
                )
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            // Preserve partial progress label cleanly when paused
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                val check = computeCatalogCheck(catalog)
                prefsRepo.updatePartialSyncState(
                    pendingVersion = catalog.revisionKey,
                    label = "Paused · ${check.downloadedTotalForVersion}/${catalog.totalQuestions} Qs"
                )
            }
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Fast per-exam PYQ downloader backed by `content/indexes/exams/{neetpg,inicet,fmge}.json`.
     * Downloads all curated + MedMCQ PYQs (questions with `exam` + `year > 0`) for one exam
     * without downloading all 100k QBank questions, with full SHA delta skipping & Pause support.
     */
    suspend fun downloadExamPyqsIncremental(
        catalog: com.medexam.app.data.remote.RemoteQBankCatalog,
        examSlug: String,
        forceRefresh: Boolean = false,
        onProgress: (downloadedCount: Int, totalCount: Int, currentSubjectId: String?) -> Unit
    ): Result<IncrementalSyncResult> {
        val prefs = prefsRepo.preferencesFlow.first()
        return try {
            val examPayload = gitHubService.fetchExamIndex(
                catalog = catalog,
                examSlug = examSlug,
                forceRefresh = forceRefresh
            ).getOrElse { return Result.failure(it) }
            val examPointers = examPayload.pointers

            val existingMeta = dao.getCachedQuestionMeta()
            val alreadyUpToDateIds = if (forceRefresh) {
                emptySet()
            } else {
                upToDateIdsForPointers(existingMeta, examPointers, catalog, prefs.libraryVersion)
            }
            val neededIdsUpper = if (forceRefresh) {
                examPointers.map { it.qid.trim().uppercase() }.toSet()
            } else {
                examPointers.mapNotNull { p ->
                    val key = p.qid.trim().uppercase()
                    if (key !in alreadyUpToDateIds) key else null
                }.toSet()
            }
            val alreadyDone = examPointers.size - neededIdsUpper.size

            if (neededIdsUpper.isNotEmpty()) {
                gitHubService.downloadSplitPayloadIncrementally(
                    catalog = catalog,
                    payload = examPayload,
                    neededQidsUpper = neededIdsUpper,
                    alreadyDownloadedCount = alreadyDone,
                    totalTargetCount = examPointers.size,
                    forceRefresh = forceRefresh,
                    onBatchReady = { batchQuestions, derivedImages ->
                        if (batchQuestions.isNotEmpty()) {
                            batchQuestions.chunked(500).forEach { dao.upsertCachedQuestions(it) }
                        }
                        if (derivedImages.isNotEmpty()) {
                            dao.upsertCachedImages(derivedImages)
                        }
                    },
                    onProgress = onProgress
                )
            } else {
                onProgress(examPointers.size, examPointers.size, null)
            }

            val postCheck = computeCatalogCheck(catalog)
            Result.success(
                IncrementalSyncResult(
                    version = catalog.version,
                    downloadedTotalForVersion = examPointers.size,
                    totalCatalogCount = examPointers.size,
                    downloadedBySubjectForVersion = postCheck.downloadedBySubjectForVersion,
                    isFullyComplete = postCheck.isFullyUpToDate,
                    label = "${examPointers.size} PYQs ready"
                )
            )
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private suspend fun downloadSplitCatalogIncremental(
        catalog: com.medexam.app.data.remote.RemoteQBankCatalog,
        initialPrefs: UserPreferences,
        subjectIdFilter: String?,
        forceRefresh: Boolean,
        onProgress: (downloadedCount: Int, totalCount: Int, currentSubjectId: String?) -> Unit
    ): Result<IncrementalSyncResult> {
        val preCheck = computeCatalogCheck(catalog, initialPrefs)
        val subjectsToProcess = if (subjectIdFilter != null) {
            listOfNotNull(catalog.subjectSpecs[subjectIdFilter])
        } else if (forceRefresh) {
            catalog.subjectSpecs.values.toList()
        } else {
            catalog.subjectSpecs.values.filter { spec ->
                val savedSha = initialPrefs.subjectSyncShas[spec.subjectId].orEmpty()
                val done = preCheck.downloadedBySubjectForVersion[spec.subjectId] ?: 0
                !(spec.subjectSha.isNotBlank() && savedSha == spec.subjectSha && done >= spec.totalQuestions)
            }
        }

        val scopeTotal = if (subjectIdFilter != null) {
            catalog.subjectTotals[subjectIdFilter] ?: 0
        } else {
            catalog.totalQuestions
        }

        var completedOutsideCurrent = if (subjectIdFilter != null) {
            0
        } else {
            catalog.subjectSpecs.values
                .filter { spec -> subjectsToProcess.none { it.subjectId == spec.subjectId } }
                .sumOf { it.totalQuestions }
        }

        for (spec in subjectsToProcess) {
            val subjectPayload = gitHubService.fetchSubjectIndex(
                catalog = catalog,
                subjectId = spec.subjectId,
                forceRefresh = forceRefresh
            ).getOrElse { return Result.failure(it) }
            val subjectPointers = subjectPayload.pointers

            val existingSubjectMeta = dao.getCachedQuestionMetaBySubject(spec.subjectId)

            val alreadyUpToDateIds = if (forceRefresh) {
                emptySet()
            } else {
                upToDateIdsForPointers(existingSubjectMeta, subjectPointers, catalog, initialPrefs.libraryVersion)
            }

            val neededIdsUpper = if (forceRefresh) {
                subjectPointers.map { it.qid.trim().uppercase() }.toSet()
            } else {
                subjectPointers.mapNotNull { p ->
                    val key = p.qid.trim().uppercase()
                    if (key !in alreadyUpToDateIds) key else null
                }.toSet()
            }
            val alreadyDoneInSubject = subjectPointers.size - neededIdsUpper.size

            if (neededIdsUpper.isNotEmpty()) {
                val baseDone = completedOutsideCurrent + alreadyDoneInSubject
                prefsRepo.updatePartialSyncState(
                    pendingVersion = catalog.revisionKey,
                    label = "Downloading · $baseDone/$scopeTotal Qs"
                )

                gitHubService.downloadSplitPayloadIncrementally(
                    catalog = catalog,
                    payload = subjectPayload,
                    neededQidsUpper = neededIdsUpper,
                    alreadyDownloadedCount = baseDone,
                    totalTargetCount = scopeTotal.coerceAtLeast(baseDone + neededIdsUpper.size),
                    forceRefresh = forceRefresh,
                    onBatchReady = { batchQuestions, derivedImages ->
                        if (batchQuestions.isNotEmpty()) {
                            batchQuestions.chunked(500).forEach { dao.upsertCachedQuestions(it) }
                        }
                        if (derivedImages.isNotEmpty()) {
                            dao.upsertCachedImages(derivedImages)
                        }
                    },
                    onProgress = onProgress
                )
            } else {
                onProgress(
                    (completedOutsideCurrent + subjectPointers.size).coerceAtMost(scopeTotal),
                    scopeTotal,
                    spec.subjectId
                )
            }

            // Verify this subject reached 100% and prune any orphan QIDs removed from this subject
            val refreshedSubjectMeta = dao.getCachedQuestionMetaBySubject(spec.subjectId)
            val refreshedUpToDate = upToDateIdsForPointers(refreshedSubjectMeta, subjectPointers, catalog, initialPrefs.libraryVersion)
            val subjectDoneCount = subjectPointers.count { it.qid.trim().uppercase() in refreshedUpToDate }

            if (subjectPointers.isEmpty() || subjectDoneCount >= subjectPointers.size) {
                val validIds = subjectPointers.map { it.qid.trim().uppercase() }.toSet()
                val staleIds = refreshedSubjectMeta
                    .filter { it.id.trim().uppercase() !in validIds }
                    .map { it.id }
                if (staleIds.isNotEmpty()) {
                    staleIds.chunked(400).forEach { dao.deleteCachedQuestionsByIds(it) }
                }
                if (spec.subjectSha.isNotBlank()) {
                    prefsRepo.setSubjectSyncedSha(spec.subjectId, spec.subjectSha)
                }
            }

            completedOutsideCurrent += spec.totalQuestions
        }

        val postCheck = computeCatalogCheck(catalog)
        val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        val label = if (postCheck.isFullyUpToDate) {
            val l = "Synced · ${sdf.format(Date())}"
            prefsRepo.updateSyncMetadata(catalog.revisionKey, l, pendingVersion = "")
            l
        } else {
            val l = "${postCheck.downloadedTotalForVersion} / ${catalog.totalQuestions} downloaded"
            prefsRepo.updatePartialSyncState(pendingVersion = catalog.revisionKey, label = l)
            l
        }

        return Result.success(
            IncrementalSyncResult(
                version = catalog.version,
                downloadedTotalForVersion = postCheck.downloadedTotalForVersion,
                totalCatalogCount = catalog.totalQuestions,
                downloadedBySubjectForVersion = postCheck.downloadedBySubjectForVersion,
                isFullyComplete = postCheck.isFullyUpToDate,
                label = label
            )
        )
    }

    private suspend fun downloadLegacyCatalogIncremental(
        catalog: com.medexam.app.data.remote.RemoteQBankCatalog,
        prefs: UserPreferences,
        subjectIdFilter: String?,
        forceRefresh: Boolean,
        onProgress: (downloadedCount: Int, totalCount: Int, currentSubjectId: String?) -> Unit
    ): Result<IncrementalSyncResult> {
        val existingMeta = dao.getCachedQuestionMeta()
        val alreadyUpToDateIds = if (forceRefresh) {
            emptySet()
        } else {
            upToDateIdsForPointers(existingMeta, catalog.pointers, catalog, prefs.libraryVersion)
        }

        val scopedPointers = if (subjectIdFilter != null) {
            catalog.pointers.filter { it.subjectId == subjectIdFilter }
        } else {
            catalog.pointers
        }
        val pointersToFetch = if (forceRefresh) {
            scopedPointers
        } else {
            scopedPointers.filter { it.qid.trim().uppercase() !in alreadyUpToDateIds }
        }
        val alreadyDoneInScope = scopedPointers.size - pointersToFetch.size

        if (pointersToFetch.isNotEmpty()) {
            prefsRepo.updatePartialSyncState(
                pendingVersion = catalog.revisionKey,
                label = "Downloading · $alreadyDoneInScope/${scopedPointers.size} Qs"
            )

            gitHubService.downloadPointersIncrementally(
                catalog = catalog,
                pointersToDownload = pointersToFetch,
                alreadyDownloadedCount = alreadyDoneInScope,
                totalTargetCount = scopedPointers.size,
                forceRefresh = forceRefresh,
                onBatchReady = { batchQuestions, derivedImages ->
                    if (batchQuestions.isNotEmpty()) {
                        dao.upsertCachedQuestions(batchQuestions)
                    }
                    if (derivedImages.isNotEmpty()) {
                        dao.upsertCachedImages(derivedImages)
                    }
                },
                onProgress = onProgress
            )
        }

        val refreshedMeta = dao.getCachedQuestionMeta()
        val refreshedUpToDateIds = upToDateIdsForPointers(refreshedMeta, catalog.pointers, catalog, prefs.libraryVersion)
        val downloadedBySubject = mutableMapOf<String, Int>()
        var totalDownloadedForVersion = 0
        for (pointer in catalog.pointers) {
            if (pointer.qid.trim().uppercase() in refreshedUpToDateIds) {
                totalDownloadedForVersion++
                downloadedBySubject[pointer.subjectId] = (downloadedBySubject[pointer.subjectId] ?: 0) + 1
            }
        }

        val isFullyComplete = catalog.totalQuestions > 0 && totalDownloadedForVersion >= catalog.totalQuestions
        val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        val label: String

        if (isFullyComplete) {
            val validCatalogIds = catalog.pointers.map { it.qid.trim().uppercase() }.toSet()
            val staleIds = refreshedMeta
                .filter { it.id.trim().uppercase() !in validCatalogIds }
                .map { it.id }
            if (staleIds.isNotEmpty()) {
                staleIds.chunked(400).forEach { dao.deleteCachedQuestionsByIds(it) }
            }
            label = "Synced · ${sdf.format(Date())}"
            prefsRepo.updateSyncMetadata(catalog.revisionKey, label, pendingVersion = "")
        } else {
            label = "$totalDownloadedForVersion / ${catalog.totalQuestions} downloaded"
            prefsRepo.updatePartialSyncState(pendingVersion = catalog.revisionKey, label = label)
        }

        return Result.success(
            IncrementalSyncResult(
                version = catalog.version,
                downloadedTotalForVersion = totalDownloadedForVersion,
                totalCatalogCount = catalog.totalQuestions,
                downloadedBySubjectForVersion = downloadedBySubject,
                isFullyComplete = isFullyComplete,
                label = label
            )
        )
    }

    /**
     * Determines which pointers are already up-to-date in Room:
     * - If a pointer has a per-question content hash (`sha`), it is up-to-date ONLY when the
     *   cached row's stamp matches `@h<sha>` — so unchanged questions are skipped across
     *   catalog updates while edited old JSONs are automatically re-downloaded.
     * - Otherwise (legacy index without `sha`), falls back to catalog revisionKey matching
     *   (`version#updatedAt`), detecting both version bumps and same-day `updatedAt` updates.
     */
    private fun upToDateIdsForPointers(
        meta: List<CachedQuestionMeta>,
        pointers: List<com.medexam.app.data.remote.QuestionIndexPointer>,
        catalog: com.medexam.app.data.remote.RemoteQBankCatalog,
        completedLibraryRevision: String
    ): Set<String> {
        val metaById = HashMap<String, CachedQuestionMeta>(meta.size)
        for (row in meta) {
            metaById[row.id.trim().uppercase()] = row
        }
        val revisionSuffix = "@v${catalog.revisionKey}"
        val isLegacyCompleteMatch = completedLibraryRevision == catalog.revisionKey &&
            catalog.revisionKey.isNotBlank()

        return buildSet(pointers.size) {
            for (pointer in pointers) {
                val normId = pointer.qid.trim().uppercase()
                val cached = metaById[normId] ?: continue
                val upToDate = if (pointer.contentHash.isNotBlank()) {
                    cached.packId.endsWith("@h${pointer.contentHash}")
                } else {
                    isLegacyCompleteMatch || cached.packId.endsWith(revisionSuffix)
                }
                if (upToDate) {
                    add(normId)
                }
            }
        }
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
            examTag = if (question.year > 0) "${question.exam.displayName} ${question.year}" else question.exam.displayName,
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
}
