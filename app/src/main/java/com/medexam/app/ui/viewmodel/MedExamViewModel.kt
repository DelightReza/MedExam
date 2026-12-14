package com.medexam.app.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.medexam.app.BuildConfig
import com.medexam.app.data.MedExamRepository
import com.medexam.app.data.local.*
import com.medexam.app.data.remote.AppReleaseInfo
import com.medexam.app.data.remote.AppUpdateStatus
import com.medexam.app.data.remote.AppUpdaterService
import com.medexam.app.data.remote.RemoteQBankCatalog
import com.medexam.app.data.seed.MedicalSubjectsData
import com.medexam.app.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class SubjectProgressStat(
    val subject: MedicalSubject,
    val totalQuestions: Int,
    val solvedCount: Int,
    val correctCount: Int,
    val accuracyPercent: Int
)

data class ContinueLearningInfo(
    val title: String,
    val subtitle: String,
    val currentQ: Int,
    val totalQ: Int,
    val exam: ExamType,
    val questionIds: List<String>,
    val mode: SessionMode
)

data class MedExamUiState(
    val preferences: UserPreferences = UserPreferences(),
    val syncStatus: SyncStatus = SyncStatus.Idle,
    val questions: List<Question> = emptyList(),
    val papers: List<PreviousYearPaper> = emptyList(),
    val imageBankItems: List<ImageBankItem> = emptyList(),
    val attemptsByQuestionId: Map<String, QuestionAttemptEntity> = emptyMap(),
    val flashcards: List<FlashcardEntity> = emptyList(),
    val dueFlashcards: List<FlashcardEntity> = emptyList(),
    val bookmarkFolders: List<BookmarkFolderEntity> = emptyList(),
    val bookmarkEntries: List<BookmarkEntryEntity> = emptyList(),
    val paperProgressById: Map<String, PaperProgressEntity> = emptyMap(),
    val customPresets: List<CustomPresetEntity> = emptyList(),
    val testHistory: List<TestHistoryEntity> = emptyList(),
    val subjectStats: List<SubjectProgressStat> = emptyList(),
    val weakestSubjects: List<SubjectProgressStat> = emptyList(),
    val activeMistakeCount: Int = 0,
    val clearedMistakeCount: Int = 0,
    val totalBookmarkedCount: Int = 0,
    val continueLearning: ContinueLearningInfo? = null,
    val globalFilter: QuestionFilterState = QuestionFilterState(),
    val customConfig: CustomModuleConfig = CustomModuleConfig(),
    val activeSession: ActiveSessionState? = null,
    val lastCompletedSession: ActiveSessionState? = null,
    val snackbarMessage: String? = null,
    val appUpdateStatus: AppUpdateStatus = AppUpdateStatus.Idle,
    val showUpdateDialog: Boolean = false,
    val showQBankUpdateDialog: Boolean = false,
    val remoteCatalogVersion: String = "",
    val remoteCatalogTotal: Int = 0,
    val examRemotePyqTotals: Map<ExamType, Int> = emptyMap(),
    val subjectDownloadProgress: Map<String, SubjectDownloadProgress> = emptyMap(),
    val questionById: Map<String, Question> = emptyMap(),
    val activeMistakeQuestions: List<Question> = emptyList(),
    val searchResults: List<Question> = emptyList()
) {
    val bookmarkedQuestionIds: Set<String>
        get() = bookmarkEntries.map { it.questionId }.toSet()

    val downloadedForCatalogCount: Int
        get() = if (subjectDownloadProgress.isNotEmpty()) {
            subjectDownloadProgress.values.sumOf { it.downloadedCount }
        } else {
            questions.size
        }

    val isQBankUpdateAvailable: Boolean
        get() = syncStatus is SyncStatus.UpdateAvailable ||
            syncStatus is SyncStatus.Paused ||
            (remoteCatalogTotal > 0 && downloadedForCatalogCount < remoteCatalogTotal)

    val availableRelease: AppReleaseInfo?
        get() = when (val s = appUpdateStatus) {
            is AppUpdateStatus.UpdateAvailable -> s.release
            is AppUpdateStatus.Downloading -> s.release
            is AppUpdateStatus.PermissionRequired -> s.release
            is AppUpdateStatus.ReadyToInstall -> s.release
            is AppUpdateStatus.Error -> s.release
            is AppUpdateStatus.UpToDate -> s.latestRelease
            else -> null
        }

    val isUpdateAvailable: Boolean
        get() = appUpdateStatus is AppUpdateStatus.UpdateAvailable ||
            appUpdateStatus is AppUpdateStatus.Downloading ||
            appUpdateStatus is AppUpdateStatus.PermissionRequired ||
            appUpdateStatus is AppUpdateStatus.ReadyToInstall
}

class MedExamViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MedExamDatabase.getInstance(application)
    private val prefsRepo = PreferencesRepository(application)
    private val repository = MedExamRepository(database.medExamDao(), prefsRepo)
    private val appUpdaterService = AppUpdaterService()

    private data class RemoteCatalogMeta(
        val version: String = "",
        val total: Int = 0,
        val examPyqTotals: Map<ExamType, Int> = emptyMap()
    )

    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    private val _showQBankUpdateDialog = MutableStateFlow(false)
    private val _remoteCatalogMeta = MutableStateFlow(RemoteCatalogMeta())
    private val _subjectDownloadProgress = MutableStateFlow<Map<String, SubjectDownloadProgress>>(emptyMap())
    private val _globalFilter = MutableStateFlow(QuestionFilterState())
    private val _customConfig = MutableStateFlow(CustomModuleConfig())
    private val _activeSession = MutableStateFlow<ActiveSessionState?>(null)
    private val _lastCompletedSession = MutableStateFlow<ActiveSessionState?>(null)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    private val _appUpdateStatus = MutableStateFlow<AppUpdateStatus>(AppUpdateStatus.Idle)
    private val _showUpdateDialog = MutableStateFlow(false)
    private val _searchResults = MutableStateFlow<List<Question>>(emptyList())

    private var timerJob: Job? = null
    private var sessionLoadJob: Job? = null
    private var searchJob: Job? = null
    private var updateDownloadJob: Job? = null
    private var contentSyncJob: Job? = null
    private var catalogCheckJob: Job? = null
    private var cachedCatalog: RemoteQBankCatalog? = null
    private var lastDownloadSubjectId: String? = null

    init {
        viewModelScope.launch {
            repository.ensureDefaultFoldersAndPresets()
            // Fast metadata check on app start — pops up QBank Update / Resume dialog if needed
            // without restarting downloads from 0!
            checkForQBankUpdates(userInitiated = false, openPopupIfUpdate = true)
            // Silently check GitHub Releases for a newer app version and pop up if available
            checkForAppUpdate(userInitiated = false)
        }
    }

    private data class UiOverlaySnapshot(
        val activeSession: ActiveSessionState?,
        val lastCompleted: ActiveSessionState?,
        val snackbarMessage: String?,
        val appUpdateStatus: AppUpdateStatus,
        val showUpdateDialog: Boolean,
        val showQBankUpdateDialog: Boolean,
        val searchResults: List<Question>
    )

    private data class RemoteCacheSnapshot(
        val questions: List<Question>,
        val activeMistakeQuestions: List<Question>,
        val papers: List<PreviousYearPaper>,
        val images: List<ImageBankItem>,
        val syncStatus: SyncStatus,
        val remoteCatalogMeta: RemoteCatalogMeta,
        val subjectDownloadProgress: Map<String, SubjectDownloadProgress>
    )

    private data class UserDbSnapshot(
        val preferences: UserPreferences,
        val attempts: List<QuestionAttemptEntity>,
        val flashcards: List<FlashcardEntity>,
        val folders: List<BookmarkFolderEntity>,
        val bookmarks: List<BookmarkEntryEntity>,
        val paperProgress: List<PaperProgressEntity>,
        val presets: List<CustomPresetEntity>,
        val history: List<TestHistoryEntity>
    )

    private val remoteCacheFlow: Flow<RemoteCacheSnapshot> = combine(
        combine(repository.cachedQuestionsFlow, repository.activeMistakeQuestionsFlow) { qs, mistakes -> qs to mistakes },
        repository.cachedPapersFlow,
        repository.cachedImageBankFlow,
        _syncStatus,
        combine(_remoteCatalogMeta, _subjectDownloadProgress) { meta, subjProg -> meta to subjProg }
    ) { qPair, papers, imgs, status, catalogPair ->
        RemoteCacheSnapshot(qPair.first, qPair.second, papers, imgs, status, catalogPair.first, catalogPair.second)
    }

    private val userDbFlow: Flow<UserDbSnapshot> = combine(
        combine(
            repository.preferencesFlow,
            repository.attemptsFlow,
            repository.flashcardsFlow,
            repository.bookmarkFoldersFlow
        ) { prefs, attempts, cards, folders -> Quad(prefs, attempts, cards, folders) },
        combine(
            repository.bookmarkEntriesFlow,
            repository.paperProgressFlow,
            repository.customPresetsFlow,
            repository.testHistoryFlow
        ) { bookmarks, papers, presets, history -> Quad(bookmarks, papers, presets, history) }
    ) { a, b ->
        UserDbSnapshot(
            preferences = a.a,
            attempts = a.b,
            flashcards = a.c,
            folders = a.d,
            bookmarks = b.a,
            paperProgress = b.b,
            presets = b.c,
            history = b.d
        )
    }

    val uiState: StateFlow<MedExamUiState> = combine(
        remoteCacheFlow,
        userDbFlow,
        _globalFilter,
        _customConfig,
        combine(
            _activeSession,
            _lastCompletedSession,
            _snackbarMessage,
            _appUpdateStatus,
            combine(_showUpdateDialog, _showQBankUpdateDialog, _searchResults) { showAppUpd, showQBankUpd, searchRes ->
                Triple(showAppUpd, showQBankUpd, searchRes)
            }
        ) { act, last, msg, updStatus, dialogTriple ->
            UiOverlaySnapshot(act, last, msg, updStatus, dialogTriple.first, dialogTriple.second, dialogTriple.third)
        }
    ) { cache, db, filter, customCfg, overlay ->
        val activeSession = overlay.activeSession
        val lastCompleted = overlay.lastCompleted
        val snackMsg = overlay.snackbarMessage
        val questions = cache.questions
        val attemptsMap = db.attempts.associateBy { it.questionId }
        val now = System.currentTimeMillis()
        val dueCards = db.flashcards.filter { it.dueAtMillis <= now }

        val questionsById = questions.associateBy { it.id }
        val questionsBySubject = questions.groupBy { it.subjectId }
        val stats = MedicalSubjectsData.allSubjects.map { subject ->
            val subjectQs = questionsBySubject[subject.id].orEmpty()
            val solved = subjectQs.count { attemptsMap.containsKey(it.id) }
            val correct = subjectQs.count { attemptsMap[it.id]?.isCorrect == true }
            val accuracy = if (solved > 0) ((correct * 100.0) / solved).roundToInt() else 0
            SubjectProgressStat(
                subject = subject,
                totalQuestions = subjectQs.size,
                solvedCount = solved,
                correctCount = correct,
                accuracyPercent = accuracy
            )
        }

        val weakest = stats
            .filter { it.solvedCount > 0 }
            .sortedWith(compareBy<SubjectProgressStat> { it.accuracyPercent }.thenByDescending { it.solvedCount })
            .take(3)
            .ifEmpty { stats.filter { it.totalQuestions > 0 }.take(3) }

        val activeMistakes = db.attempts.count { it.isMistakeActive }
        val clearedMistakes = db.attempts.count { it.isMistakeCleared }
        val uniqueBookmarks = db.bookmarks.map { it.questionId }.distinct().size

        val dynamicPapers = buildAllDynamicPreviousYearPapers(questions)
        val pausedPaper = db.paperProgress.firstOrNull { it.status == "PAUSED" }
        val continueInfo: ContinueLearningInfo? = when {
            activeSession != null && !activeSession.isSubmitted -> ContinueLearningInfo(
                title = activeSession.title,
                subtitle = "${activeSession.exam.displayName} · ${activeSession.mode.label}",
                currentQ = activeSession.currentIndex + 1,
                totalQ = activeSession.questions.size,
                exam = activeSession.exam,
                questionIds = activeSession.questions.map { it.question.id },
                mode = activeSession.mode
            )
            pausedPaper != null -> {
                val paper = dynamicPapers.firstOrNull { it.id == pausedPaper.paperId }
                    ?: cache.papers.firstOrNull { it.id == pausedPaper.paperId }
                if (paper != null) {
                    ContinueLearningInfo(
                        title = paper.title,
                        subtitle = "${pausedPaper.scoreDisplay} · Resume right where you paused",
                        currentQ = (pausedPaper.currentQuestionIndex + 1).coerceAtLeast(1),
                        totalQ = paper.questionIds.size.coerceAtLeast(1),
                        exam = paper.exam,
                        questionIds = paper.questionIds,
                        mode = SessionMode.CBT_TIMED
                    )
                } else null
            }
            questions.isNotEmpty() -> {
                val defaultQs = questions.take(20)
                val solvedCount = defaultQs.count { attemptsMap.containsKey(it.id) }.coerceIn(0, defaultQs.size)
                ContinueLearningInfo(
                    title = "${db.preferences.targetExam.displayName} PYQ & QBank Block",
                    subtitle = "${questions.size} PYQs & QBank questions ready",
                    currentQ = solvedCount.coerceAtLeast(1),
                    totalQ = defaultQs.size,
                    exam = db.preferences.targetExam,
                    questionIds = defaultQs.map { it.id },
                    mode = SessionMode.PRACTICE
                )
            }
            else -> null
        }

        MedExamUiState(
            preferences = db.preferences,
            syncStatus = cache.syncStatus,
            questions = questions,
            papers = dynamicPapers,
            imageBankItems = cache.images,
            attemptsByQuestionId = attemptsMap,
            flashcards = db.flashcards,
            dueFlashcards = dueCards,
            bookmarkFolders = db.folders,
            bookmarkEntries = db.bookmarks,
            paperProgressById = db.paperProgress.associateBy { it.paperId },
            customPresets = db.presets,
            testHistory = db.history,
            subjectStats = stats,
            weakestSubjects = weakest,
            activeMistakeCount = activeMistakes,
            clearedMistakeCount = clearedMistakes,
            totalBookmarkedCount = uniqueBookmarks,
            continueLearning = continueInfo,
            globalFilter = filter,
            customConfig = customCfg,
            activeSession = activeSession,
            lastCompletedSession = lastCompleted,
            snackbarMessage = snackMsg,
            appUpdateStatus = overlay.appUpdateStatus,
            showUpdateDialog = overlay.showUpdateDialog,
            showQBankUpdateDialog = overlay.showQBankUpdateDialog,
            remoteCatalogVersion = cache.remoteCatalogMeta.version,
            remoteCatalogTotal = cache.remoteCatalogMeta.total,
            examRemotePyqTotals = cache.remoteCatalogMeta.examPyqTotals,
            subjectDownloadProgress = cache.subjectDownloadProgress,
            questionById = questionsById,
            activeMistakeQuestions = cache.activeMistakeQuestions,
            searchResults = overlay.searchResults
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MedExamUiState()
    )

    fun updateSearchQuery(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (query.isNotBlank()) delay(140)
            _searchResults.value = repository.searchQuestions(query, limit = 60)
        }
    }

    fun buildErrorReportIssueUrl(questionId: String): String {
        val state = uiState.value
        val q = state.activeSession?.questions?.firstOrNull { it.question.id == questionId }?.question
            ?: state.questionById[questionId]
        val prefs = state.preferences
        val owner = prefs.githubOwner.trim().ifBlank { "DelightReza" }
        val repo = prefs.githubRepo.trim().ifBlank { "MedExam" }
        val title = "[Question Error] ${q?.id ?: questionId}"
        val body = buildString {
            appendLine("### Question Details")
            appendLine("- **Question ID:** `${q?.id ?: questionId}`")
            if (q != null) {
                appendLine("- **Subject:** ${q.subjectId}")
                appendLine("- **Topic:** ${q.topicName}")
                appendLine("- **Exam / Year:** ${q.exam.displayName}${if (q.year > 0) " ${q.year}" else ""}")
            }
            appendLine("- **App Version:** v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine()
            appendLine("### What seems incorrect?")
            appendLine("<!-- Describe the error in the question stem, answer key, or explanation -->")
        }
        val encTitle = URLEncoder.encode(title, "UTF-8")
        val encBody = URLEncoder.encode(body, "UTF-8")
        return "https://github.com/$owner/$repo/issues/new?title=$encTitle&body=$encBody&labels=question-error"
    }

    // --- Resumable GitHub QBank Catalog, Pause/Continue & Per-Subject Downloads ---

    fun syncFromGitHub(silentOnError: Boolean = false) {
        checkForQBankUpdates(userInitiated = !silentOnError, openPopupIfUpdate = true)
    }

    fun openQBankUpdateDialog() {
        _showQBankUpdateDialog.value = true
        if (cachedCatalog == null && contentSyncJob?.isActive != true) {
            checkForQBankUpdates(userInitiated = true, openPopupIfUpdate = true)
        }
    }

    fun dismissQBankUpdateDialog() {
        _showQBankUpdateDialog.value = false
    }

    fun checkForQBankUpdates(
        userInitiated: Boolean = false,
        openPopupIfUpdate: Boolean = true
    ) {
        if (contentSyncJob?.isActive == true) {
            if (userInitiated) {
                _showQBankUpdateDialog.value = true
            }
            return
        }
        if (catalogCheckJob?.isActive == true) {
            if (userInitiated) {
                _showQBankUpdateDialog.value = true
            }
            return
        }
        catalogCheckJob = viewModelScope.launch {
            val previousStatus = _syncStatus.value
            val hasCachedQuestions = repository.cachedQuestionCount() > 0
            if (userInitiated || !hasCachedQuestions) {
                _syncStatus.value = SyncStatus.Checking("Checking for question bank updates...")
            }

            val checkResult = repository.inspectRemoteCatalog()
            checkResult.onSuccess { check ->
                cachedCatalog = check.catalog
                applyCatalogSnapshot(check, activeDownloadingSubjectId = null)

                if (check.isFullyUpToDate) {
                    _syncStatus.value = SyncStatus.Synced(
                        version = check.catalog.version,
                        questionCount = check.downloadedTotalForVersion,
                        label = "Up to date · v${check.catalog.version}"
                    )
                    if (userInitiated) {
                        emitSnackbar("Question bank is up to date (${check.downloadedTotalForVersion} questions)")
                    }
                } else {
                    val localVer = uiState.value.preferences.displayLibraryVersion
                    if (check.isPartialResume) {
                        _syncStatus.value = SyncStatus.Paused(
                            version = check.catalog.version,
                            downloadedCount = check.downloadedTotalForVersion,
                            totalCount = check.catalog.totalQuestions,
                            activeSubjectId = null,
                            message = "Resume download · ${check.downloadedTotalForVersion} / ${check.catalog.totalQuestions} ready"
                        )
                    } else {
                        _syncStatus.value = SyncStatus.UpdateAvailable(
                            remoteVersion = check.catalog.version,
                            localVersion = localVer,
                            downloadedCount = check.downloadedTotalForVersion,
                            totalCount = check.catalog.totalQuestions
                        )
                    }
                    if (openPopupIfUpdate || userInitiated) {
                        _showQBankUpdateDialog.value = true
                    }
                }
            }.onFailure {
                val message = "Unable to check question bank updates. Check your internet connection."
                if (!userInitiated && (previousStatus is SyncStatus.Synced || hasCachedQuestions)) {
                    _syncStatus.value = previousStatus
                } else {
                    _syncStatus.value = SyncStatus.Error(message)
                }
                if (userInitiated) {
                    emitSnackbar(message)
                }
            }
        }
    }

    fun startOrResumeQBankDownload(
        subjectId: String? = null,
        forceRefresh: Boolean = false
    ) {
        if (contentSyncJob?.isActive == true) {
            if (lastDownloadSubjectId == subjectId && !forceRefresh) {
                return
            }
            contentSyncJob?.cancel()
        }
        lastDownloadSubjectId = subjectId
        contentSyncJob = viewModelScope.launch {
            try {
                val catalog = if (forceRefresh || cachedCatalog == null) {
                    _syncStatus.value = SyncStatus.Checking(
                        if (forceRefresh) "Fetching latest question index..." else "Loading question catalog..."
                    )
                    val fetched = repository.inspectRemoteCatalog().getOrElse {
                        val msg = "Unable to fetch question catalog. Check your internet connection."
                        _syncStatus.value = SyncStatus.Error(msg)
                        emitSnackbar(msg)
                        return@launch
                    }
                    cachedCatalog = fetched.catalog
                    applyCatalogSnapshot(fetched, activeDownloadingSubjectId = subjectId)
                    fetched.catalog
                } else {
                    cachedCatalog!!
                }

                val preCheck = repository.computeCatalogCheck(catalog)
                applyCatalogSnapshot(preCheck, activeDownloadingSubjectId = subjectId)

                val subjectLabel = subjectId?.let { MedicalSubjectsData.subjectById[it]?.name }
                val initialDone = if (forceRefresh) {
                    0
                } else if (subjectId != null) {
                    preCheck.downloadedBySubjectForVersion[subjectId] ?: 0
                } else {
                    preCheck.downloadedTotalForVersion
                }
                val initialTotal = if (subjectId != null) {
                    catalog.subjectTotals[subjectId] ?: 0
                } else {
                    catalog.totalQuestions
                }
                val verb = if (forceRefresh) "Refreshing" else "Downloading"

                _syncStatus.value = SyncStatus.Syncing(
                    message = if (subjectLabel != null) {
                        "$verb $subjectLabel ($initialDone / $initialTotal)..."
                    } else {
                        "$verb QBank ($initialDone / $initialTotal)..."
                    },
                    downloadedCount = initialDone,
                    totalCount = initialTotal,
                    activeSubjectId = subjectId
                )

                var lastSubjectRefreshCount = initialDone
                val result = repository.downloadCatalogIncremental(
                    catalog = catalog,
                    subjectIdFilter = subjectId,
                    forceRefresh = forceRefresh,
                    onProgress = { done, total, currentSubj ->
                        val activeName = (subjectId ?: currentSubj)?.let { MedicalSubjectsData.subjectById[it]?.shortName }
                        val msg = when {
                            subjectLabel != null -> "$verb $subjectLabel ($done / $total)..."
                            activeName != null -> "$verb $activeName · $done / $total"
                            else -> "$verb questions ($done / $total)..."
                        }
                        _syncStatus.value = SyncStatus.Syncing(
                            message = msg,
                            downloadedCount = done,
                            totalCount = total,
                            activeSubjectId = subjectId ?: currentSubj
                        )
                        // Refresh per-subject bars smoothly as batches flush into Room
                        if (done - lastSubjectRefreshCount >= 30 || done >= total) {
                            lastSubjectRefreshCount = done
                            viewModelScope.launch {
                                val liveCheck = repository.computeCatalogCheck(catalog)
                                applyCatalogSnapshot(liveCheck, activeDownloadingSubjectId = subjectId ?: currentSubj)
                            }
                        }
                    }
                )

                result.onSuccess { syncRes ->
                    val postCheck = repository.computeCatalogCheck(catalog)
                    applyCatalogSnapshot(postCheck, activeDownloadingSubjectId = null)

                    if (syncRes.isFullyComplete) {
                        lastDownloadSubjectId = null
                        _syncStatus.value = SyncStatus.Synced(
                            version = syncRes.version,
                            questionCount = syncRes.downloadedTotalForVersion,
                            label = syncRes.label
                        )
                        emitSnackbar(
                            if (subjectLabel != null && forceRefresh) {
                                "$subjectLabel refreshed with latest questions"
                            } else {
                                "Question bank updated (${syncRes.downloadedTotalForVersion} questions ready)"
                            }
                        )
                    } else {
                        lastDownloadSubjectId = null
                        _syncStatus.value = SyncStatus.Paused(
                            version = syncRes.version,
                            downloadedCount = syncRes.downloadedTotalForVersion,
                            totalCount = syncRes.totalCatalogCount,
                            activeSubjectId = null,
                            message = "${syncRes.downloadedTotalForVersion} / ${syncRes.totalCatalogCount} questions ready"
                        )
                        if (subjectLabel != null) {
                            emitSnackbar(
                                if (forceRefresh) "$subjectLabel refreshed & ready to practice"
                                else "$subjectLabel downloaded & ready to practice"
                            )
                        } else {
                            emitSnackbar("${syncRes.downloadedTotalForVersion} / ${syncRes.totalCatalogCount} questions downloaded")
                        }
                    }
                }.onFailure {
                    val postCheck = repository.computeCatalogCheck(catalog)
                    applyCatalogSnapshot(postCheck, activeDownloadingSubjectId = null)
                    val msg = "Download interrupted. Tap Continue to resume from ${postCheck.downloadedTotalForVersion} / ${catalog.totalQuestions}."
                    if (postCheck.downloadedTotalForVersion > 0) {
                        _syncStatus.value = SyncStatus.Paused(
                            version = catalog.version,
                            downloadedCount = postCheck.downloadedTotalForVersion,
                            totalCount = catalog.totalQuestions,
                            activeSubjectId = subjectId,
                            message = "Paused · ${postCheck.downloadedTotalForVersion} / ${catalog.totalQuestions} ready"
                        )
                    } else {
                        _syncStatus.value = SyncStatus.Error(msg)
                    }
                    emitSnackbar(msg)
                }
            } catch (ce: CancellationException) {
                throw ce
            }
        }
    }

    fun pauseQBankDownload() {
        val activeJob = contentSyncJob
        contentSyncJob = null

        viewModelScope.launch {
            activeJob?.cancel()
            activeJob?.join()
            val catalog = cachedCatalog
            if (catalog != null) {
                val check = repository.computeCatalogCheck(catalog)
                applyCatalogSnapshot(check, activeDownloadingSubjectId = null)
                _syncStatus.value = SyncStatus.Paused(
                    version = catalog.version,
                    downloadedCount = check.downloadedTotalForVersion,
                    totalCount = catalog.totalQuestions,
                    activeSubjectId = lastDownloadSubjectId,
                    message = "Paused · ${check.downloadedTotalForVersion} / ${catalog.totalQuestions} saved"
                )
                emitSnackbar("Download paused · ${check.downloadedTotalForVersion} questions ready to study")
            } else {
                val cached = repository.cachedQuestionCount()
                _syncStatus.value = SyncStatus.Paused(
                    version = uiState.value.remoteCatalogVersion.ifBlank {
                        uiState.value.preferences.pendingSyncVersion.substringBefore('#')
                    },
                    downloadedCount = cached,
                    totalCount = uiState.value.remoteCatalogTotal.coerceAtLeast(cached),
                    activeSubjectId = lastDownloadSubjectId,
                    message = "Download paused"
                )
                emitSnackbar("Download paused")
            }
        }
    }

    fun resumeQBankDownload() {
        startOrResumeQBankDownload(subjectId = lastDownloadSubjectId)
    }

    /**
     * Streams ONLY the selected exam's PYQ index (`content/indexes/exams/{neetpg,inicet,fmge}.json`)
     * and downloads all curated + MedMCQ PYQs for that exam without downloading all 100k QBank Qs.
     */
    fun downloadExamPyqs(exam: ExamType, forceRefresh: Boolean = false) {
        if (contentSyncJob?.isActive == true) {
            contentSyncJob?.cancel()
        }
        val slug = when (exam) {
            ExamType.NEET_PG -> "neetpg"
            ExamType.INI_CET -> "inicet"
            ExamType.FMGE -> "fmge"
        }
        lastDownloadSubjectId = null
        contentSyncJob = viewModelScope.launch {
            try {
                val catalog = if (forceRefresh || cachedCatalog == null) {
                    _syncStatus.value = SyncStatus.Checking("Loading ${exam.displayName} PYQ catalog...")
                    val fetched = repository.inspectRemoteCatalog().getOrElse {
                        val msg = "Unable to check ${exam.displayName} PYQs. Check your internet connection."
                        _syncStatus.value = SyncStatus.Error(msg)
                        emitSnackbar(msg)
                        return@launch
                    }
                    cachedCatalog = fetched.catalog
                    applyCatalogSnapshot(fetched, activeDownloadingSubjectId = null)
                    fetched.catalog
                } else {
                    cachedCatalog!!
                }

                val targetTotal = catalog.examSpecs[slug]?.totalQuestions ?: 0
                _syncStatus.value = SyncStatus.Syncing(
                    message = "Downloading ${exam.displayName} PYQs (0 / $targetTotal)...",
                    downloadedCount = 0,
                    totalCount = targetTotal,
                    activeSubjectId = null
                )

                val result = repository.downloadExamPyqsIncremental(
                    catalog = catalog,
                    examSlug = slug,
                    forceRefresh = forceRefresh,
                    onProgress = { done, total, _ ->
                        _syncStatus.value = SyncStatus.Syncing(
                            message = "Downloading ${exam.displayName} PYQs ($done / $total)...",
                            downloadedCount = done,
                            totalCount = total,
                            activeSubjectId = null
                        )
                    }
                )

                result.onSuccess { syncRes ->
                    val postCheck = repository.computeCatalogCheck(catalog)
                    applyCatalogSnapshot(postCheck, activeDownloadingSubjectId = null)
                    if (postCheck.isFullyUpToDate) {
                        _syncStatus.value = SyncStatus.Synced(
                            version = catalog.version,
                            questionCount = postCheck.downloadedTotalForVersion,
                            label = "Synced · v${catalog.version}"
                        )
                    } else {
                        _syncStatus.value = SyncStatus.Paused(
                            version = catalog.version,
                            downloadedCount = postCheck.downloadedTotalForVersion,
                            totalCount = catalog.totalQuestions,
                            activeSubjectId = null,
                            message = "${postCheck.downloadedTotalForVersion} / ${catalog.totalQuestions} questions ready"
                        )
                    }
                    emitSnackbar("${exam.displayName} PYQs ready (${syncRes.downloadedTotalForVersion} questions)")
                }.onFailure {
                    val postCheck = repository.computeCatalogCheck(catalog)
                    applyCatalogSnapshot(postCheck, activeDownloadingSubjectId = null)
                    _syncStatus.value = SyncStatus.Error("Unable to download ${exam.displayName} PYQs.")
                    emitSnackbar("Unable to download ${exam.displayName} PYQs.")
                }
            } catch (ce: CancellationException) {
                throw ce
            }
        }
    }

    private fun applyCatalogSnapshot(
        check: MedExamRepository.CatalogSyncCheck,
        activeDownloadingSubjectId: String?
    ) {
        val examTotals = buildMap {
            check.catalog.examSpecs["neetpg"]?.let { put(ExamType.NEET_PG, it.totalQuestions) }
            check.catalog.examSpecs["inicet"]?.let { put(ExamType.INI_CET, it.totalQuestions) }
            check.catalog.examSpecs["fmge"]?.let { put(ExamType.FMGE, it.totalQuestions) }
        }
        _remoteCatalogMeta.value = RemoteCatalogMeta(
            version = check.catalog.version,
            total = check.catalog.totalQuestions,
            examPyqTotals = examTotals
        )
        val map = LinkedHashMap<String, SubjectDownloadProgress>(MedicalSubjectsData.allSubjects.size)
        for (subject in MedicalSubjectsData.allSubjects) {
            val totalRemote = check.catalog.subjectTotals[subject.id] ?: 0
            val done = (check.downloadedBySubjectForVersion[subject.id] ?: 0).coerceAtMost(totalRemote)
            map[subject.id] = SubjectDownloadProgress(
                subjectId = subject.id,
                downloadedCount = done,
                totalRemoteCount = totalRemote,
                isDownloading = activeDownloadingSubjectId != null && activeDownloadingSubjectId == subject.id
            )
        }
        _subjectDownloadProgress.value = map
    }

    // --- Filtering & Live Pool Computation ---

    fun filterQuestions(
        filter: QuestionFilterState,
        state: MedExamUiState = uiState.value
    ): List<Question> {
        val bookmarkedIds = state.bookmarkedQuestionIds
        val filtered = state.questions.filter { q ->
            val attempt = state.attemptsByQuestionId[q.id]
            val matchesExam = filter.exams.isEmpty() || q.exam in filter.exams
            val matchesYear = q.year <= 0 || q.year in filter.minYear..filter.maxYear
            val matchesSubject = filter.subjectIds.isEmpty() || q.subjectId in filter.subjectIds
            val matchesTopic = filter.topicIds.isEmpty() || q.topicId in filter.topicIds
            val matchesFormat = filter.formats.isEmpty() || q.format in filter.formats
            val matchesDiff = filter.difficulties.isEmpty() || q.difficulty in filter.difficulties
            val matchesTags = filter.highYieldTags.isEmpty() || q.highYieldTags.any { it in filter.highYieldTags }
            val matchesStatus = filter.statuses.isEmpty() || filter.statuses.any { status ->
                when (status) {
                    AttemptStatusFilter.UNATTEMPTED -> attempt == null
                    AttemptStatusFilter.INCORRECT -> attempt != null && !attempt.isCorrect
                    AttemptStatusFilter.CORRECT -> attempt != null && attempt.isCorrect
                    AttemptStatusFilter.BOOKMARKED -> q.id in bookmarkedIds
                    AttemptStatusFilter.GUESSED -> attempt?.isGuessed == true
                }
            }
            matchesExam && matchesYear && matchesSubject && matchesTopic &&
                matchesFormat && matchesDiff && matchesTags && matchesStatus
        }

        return when (filter.sortBy) {
            QuestionSortOption.NEWEST -> filtered.sortedByDescending { it.year }
            QuestionSortOption.MOST_REPEATED -> filtered.sortedByDescending { it.repeatTags.size }
            QuestionSortOption.DIFFICULTY -> filtered.sortedByDescending { it.difficulty.ordinal }
            QuestionSortOption.SHUFFLE -> filtered.shuffled()
        }
    }

    fun matchingCustomPool(
        config: CustomModuleConfig = uiState.value.customConfig,
        state: MedExamUiState = uiState.value
    ): List<Question> {
        val filter = QuestionFilterState(
            exams = config.exams,
            minYear = config.minYear,
            maxYear = config.maxYear,
            subjectIds = config.subjectIds,
            topicIds = config.topicIds,
            statuses = config.statuses,
            formats = config.formats,
            highYieldTags = config.highYieldTags,
            difficulties = config.difficulties,
            sortBy = QuestionSortOption.MOST_REPEATED
        )
        return filterQuestions(filter, state)
    }

    fun updateGlobalFilter(newFilter: QuestionFilterState) {
        _globalFilter.value = newFilter
    }

    fun updateCustomConfig(transform: (CustomModuleConfig) -> CustomModuleConfig) {
        _customConfig.update(transform)
    }

    fun saveCurrentCustomPreset(name: String) {
        val cfg = _customConfig.value
        val presetName = name.trim().ifBlank { "Custom ${cfg.questionCount}-Q Module" }
        viewModelScope.launch {
            repository.saveCustomPreset(
                CustomPresetEntity(
                    presetId = "preset_${System.currentTimeMillis()}",
                    name = presetName,
                    questionCount = cfg.questionCount,
                    isTimedMode = cfg.mode == SessionMode.CBT_TIMED,
                    examsCsv = cfg.exams.joinToString(",") { it.name },
                    minYear = cfg.minYear,
                    maxYear = cfg.maxYear,
                    difficultiesCsv = cfg.difficulties.joinToString(",") { it.name },
                    tagsCsv = cfg.highYieldTags.joinToString(",")
                )
            )
            emitSnackbar("Preset \"$presetName\" saved")
        }
    }

    fun applyPreset(preset: CustomPresetEntity) {
        val exams = preset.examsCsv.split(",").mapNotNull { name ->
            ExamType.entries.firstOrNull { it.name == name }
        }.toSet().ifEmpty { ExamType.entries.toSet() }
        val diffs = preset.difficultiesCsv.split(",").mapNotNull { name ->
            Difficulty.entries.firstOrNull { it.name == name }
        }.toSet().ifEmpty { Difficulty.entries.toSet() }
        val tags = preset.tagsCsv.split(",").filter { it.isNotBlank() }.toSet()

        _customConfig.value = CustomModuleConfig(
            name = preset.name,
            questionCount = preset.questionCount,
            mode = if (preset.isTimedMode) SessionMode.CBT_TIMED else SessionMode.PRACTICE,
            exams = exams,
            minYear = preset.minYear,
            maxYear = preset.maxYear,
            difficulties = diffs,
            highYieldTags = tags
        )
        emitSnackbar("Loaded preset: ${preset.name}")
    }

    fun deletePreset(presetId: String) {
        viewModelScope.launch { repository.deleteCustomPreset(presetId) }
    }

    // --- Session Launchers ---

    private fun randomizeSbaOptions(question: Question): Question {
        if (question.format == QuestionFormat.MULTIPLE_TRUE_FALSE || question.options.size < 2) {
            return question
        }
        val optionCount = question.options.size
        val anchoredIndices = mutableListOf<Int>()
        val shufflableIndices = mutableListOf<Int>()
        question.options.forEachIndexed { idx, opt ->
            val normalized = opt.trim().lowercase()
            val isPositional = normalized.startsWith("all of the above") ||
                normalized.startsWith("none of the above") ||
                normalized.startsWith("both a") ||
                normalized.startsWith("both b") ||
                normalized.startsWith("both 1") ||
                normalized.startsWith("all are") ||
                normalized.startsWith("none are")
            if (isPositional) anchoredIndices.add(idx) else shufflableIndices.add(idx)
        }
        if (shufflableIndices.size < 2) return question

        val permutedOrder = shufflableIndices.shuffled() + anchoredIndices
        val newOptions = permutedOrder.map { question.options[it] }
        val newCorrectIndex = permutedOrder.indexOf(question.correctOptionIndex)
            .takeIf { it >= 0 } ?: question.correctOptionIndex
        val newPeerDistribution = if (question.peerDistribution.size == optionCount) {
            permutedOrder.map { question.peerDistribution[it] }
        } else {
            question.peerDistribution
        }
        return question.copy(
            options = newOptions,
            correctOptionIndex = newCorrectIndex,
            peerDistribution = newPeerDistribution
        )
    }

    fun startQuestionSession(
        title: String,
        questions: List<Question>,
        exam: ExamType = uiState.value.preferences.targetExam,
        mode: SessionMode = SessionMode.PRACTICE,
        paperId: String? = null,
        sectionCount: Int = if (mode == SessionMode.CBT_TIMED) 2 else 1,
        minutesPerSection: Int = if (mode == SessionMode.CBT_TIMED) 15 else 0
    ): Boolean {
        if (questions.isEmpty()) {
            emitSnackbar("No questions available for this selection yet.")
            return false
        }

        // Keep solver snappy even when tapping a 6,000+ question subject: prioritize unsolved questions up to 200 per session
        val maxPerSession = 200
        val cappedQuestions = if (questions.size > maxPerSession) {
            val attempts = uiState.value.attemptsByQuestionId
            val prioritized = questions.sortedBy { if (attempts.containsKey(it.id)) 1 else 0 }
            emitSnackbar("Loaded $maxPerSession priority questions (out of ${questions.size}) for smooth practice.")
            prioritized.take(maxPerSession)
        } else {
            questions
        }

        fun publishSession(hydrated: List<Question>) {
            if (hydrated.isEmpty()) {
                emitSnackbar("Could not load selected questions.")
                return
            }
            val effectiveSections = if (mode == SessionMode.CBT_TIMED) {
                sectionCount.coerceIn(1, max(1, hydrated.size / 3))
            } else 1
            val perSection = max(1, (hydrated.size + effectiveSections - 1) / effectiveSections)

            val sessionQuestions = hydrated.mapIndexed { idx, q ->
                SessionQuestionState(
                    question = randomizeSbaOptions(q),
                    sectionIndex = (idx / perSection).coerceAtMost(effectiveSections - 1),
                    visited = idx == 0
                )
            }

            val locked = if (mode == SessionMode.CBT_TIMED && effectiveSections > 1) {
                (1 until effectiveSections).toSet()
            } else emptySet()

            _activeSession.value = ActiveSessionState(
                sessionId = "sess_${System.currentTimeMillis()}",
                title = title,
                exam = exam,
                mode = mode,
                paperId = paperId,
                questions = sessionQuestions,
                currentIndex = 0,
                sectionCount = effectiveSections,
                currentSectionIndex = 0,
                lockedSections = locked,
                sectionSecondsRemaining = if (mode == SessionMode.CBT_TIMED) minutesPerSection * 60 else 0,
                isSubmitted = false,
                isReviewMode = false
            )
            startSessionTimer()
        }

        sessionLoadJob?.cancel()
        val needsHydration = cappedQuestions.any { it.stem.isBlank() }
        if (!needsHydration) {
            publishSession(cappedQuestions)
            return true
        }

        // Hydrate full stems/options/explanations from SQLite off the main thread (~10ms for up to 200 primary-key rows)
        _activeSession.value = null
        val targetIds = cappedQuestions.map { it.id }
        sessionLoadJob = viewModelScope.launch {
            val fullQuestions = repository.getQuestionsByIds(targetIds)
            publishSession(fullQuestions)
        }
        return true
    }

    fun startQuickPractice(): Boolean {
        val state = uiState.value
        val target = state.preferences.targetExam
        val prioritized = state.questions
            .sortedByDescending { if (it.exam == target) 1 else 0 }
            .take(20)
        return startQuestionSession(
            title = "Quick Practice · Mixed PYQs",
            questions = prioritized,
            exam = target,
            mode = SessionMode.PRACTICE
        )
    }

    fun startDailySprint(sprint: DailySprint): Boolean {
        val all = uiState.value.questions
        val pool = if (sprint.tagFilter != null) {
            val tagged = all.filter { sprint.tagFilter in it.highYieldTags }
            (tagged + all).distinctBy { it.id }.take(sprint.questionCount)
        } else {
            all.take(sprint.questionCount)
        }
        return startQuestionSession(
            title = sprint.title,
            questions = pool,
            exam = uiState.value.preferences.targetExam,
            mode = SessionMode.PRACTICE
        )
    }

    fun startPaper(paper: PreviousYearPaper, mode: SessionMode): Boolean {
        val byId = uiState.value.questionById
        val qs = paper.questionIds.mapNotNull { byId[it] }
        return startQuestionSession(
            title = paper.title,
            questions = qs,
            exam = paper.exam,
            mode = mode,
            paperId = paper.id,
            sectionCount = if (mode == SessionMode.CBT_TIMED) 2 else 1,
            minutesPerSection = if (mode == SessionMode.CBT_TIMED) 20 else 0
        )
    }

    fun startSubjectSession(
        subject: MedicalSubject,
        topicId: String? = null,
        topicName: String? = null,
        examFilter: ExamType? = null,
        sourceTagFilter: String? = null
    ): Boolean {
        val basePool = uiState.value.questions.filter { q ->
            val subjectMatch = q.subjectId == subject.id
            val examMatch = examFilter == null || q.exam == examFilter
            val sourceMatch = sourceTagFilter == null ||
                (sourceTagFilter.equals("#MedMCQA", ignoreCase = true) && q.isMedMcqQuestion()) ||
                (sourceTagFilter.equals("#CURATED", ignoreCase = true) && !q.isMedMcqQuestion()) ||
                q.highYieldTags.any { it.equals(sourceTagFilter, ignoreCase = true) }
            subjectMatch && examMatch && sourceMatch
        }
        val exact = if (topicId != null) {
            basePool.filter { it.topicId.equals(topicId, ignoreCase = true) }
        } else basePool
        val pool = exact.ifEmpty { basePool }
            .ifEmpty { uiState.value.questions.filter { it.subjectId == subject.id } }
        val topicLabel = topicName?.takeIf { it.isNotBlank() }
            ?: if (topicId != null) {
                exact.firstOrNull()?.let { formatTopicDisplayName(it.topicName, it.topicId) }
            } else null
        val filterSuffix = when {
            examFilter != null -> " · ${examFilter.displayName}"
            sourceTagFilter.equals("#MedMCQA", ignoreCase = true) -> " · MedMCQ"
            sourceTagFilter.equals("#CURATED", ignoreCase = true) -> " · Curated"
            sourceTagFilter != null -> " · ${sourceTagFilter.removePrefix("#")}"
            else -> ""
        }
        return startQuestionSession(
            title = (topicLabel ?: "${subject.name} QBank") + filterSuffix,
            questions = pool,
            exam = examFilter ?: uiState.value.preferences.targetExam,
            mode = SessionMode.PRACTICE
        )
    }

    fun startPytTopicDrill(topicId: String, topicName: String): Boolean {
        val all = uiState.value.questions
        val related = all.filter { it.topicId == topicId || it.topicName.equals(topicName, ignoreCase = true) }
        return startQuestionSession(
            title = "PYT Repeats · $topicName",
            questions = related,
            exam = uiState.value.preferences.targetExam,
            mode = SessionMode.PRACTICE
        )
    }

    fun startMistakeClearSession(): Boolean {
        val state = uiState.value
        val activeIds = state.attemptsByQuestionId.values
            .filter { it.isMistakeActive }
            .map { it.questionId }
            .toSet()
        val qs = state.questions.filter { it.id in activeIds }
        return startQuestionSession(
            title = "Mistake Notebook Clearance",
            questions = qs,
            exam = state.preferences.targetExam,
            mode = SessionMode.PRACTICE
        )
    }

    fun startBookmarkFolderSession(folder: BookmarkFolderEntity): Boolean {
        val state = uiState.value
        val qIds = state.bookmarkEntries
            .filter { it.folderId == folder.folderId }
            .map { it.questionId }
            .toSet()
        val qs = state.questions.filter { it.id in qIds }
        return startQuestionSession(
            title = "Bookmarks · ${folder.name}",
            questions = qs,
            exam = state.preferences.targetExam,
            mode = SessionMode.PRACTICE
        )
    }

    fun startFilteredImageQuiz(modality: ImageModality?): Boolean {
        val state = uiState.value
        val byId = state.questionById
        val qs = state.imageBankItems
            .filter { modality == null || it.modality == modality }
            .mapNotNull { byId[it.linkedQuestionId] }
            .distinctBy { it.id }
        return startQuestionSession(
            title = "Image Bank Quiz${modality?.let { " · ${it.label}" } ?: ""}",
            questions = qs,
            exam = state.preferences.targetExam,
            mode = SessionMode.PRACTICE
        )
    }

    fun startCustomModuleSession(): Boolean {
        val cfg = _customConfig.value
        val pool = matchingCustomPool(cfg).take(cfg.questionCount)
        val title = cfg.name.trim().ifBlank { "Custom ${pool.size}-Q Module" }
        return startQuestionSession(
            title = title,
            questions = pool,
            exam = cfg.exams.firstOrNull() ?: uiState.value.preferences.targetExam,
            mode = cfg.mode,
            sectionCount = if (cfg.mode == SessionMode.CBT_TIMED) 2 else 1,
            minutesPerSection = if (cfg.mode == SessionMode.CBT_TIMED) max(10, pool.size) else 0
        )
    }

    fun reviewLastSession(onlyWrong: Boolean = false, onlyTimeTraps: Boolean = false): Boolean {
        val last = _lastCompletedSession.value ?: return false
        val filtered = when {
            onlyWrong -> last.questions.filter { it.isAnswered && !it.isCorrectAnswer() }
            onlyTimeTraps -> last.questions.filter { !it.isCorrectAnswer() && it.timeSpentSec >= 50 }
            else -> last.questions
        }.ifEmpty { last.questions }

        _activeSession.value = last.copy(
            questions = filtered.map { it.copy(isRevealed = true, visited = true) },
            currentIndex = 0,
            isSubmitted = true,
            isReviewMode = true,
            lockedSections = emptySet()
        )
        stopSessionTimer()
        return true
    }

    // --- Active Session Controls ---

    private fun startSessionTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val current = _activeSession.value ?: break
                if (current.isSubmitted || current.isReviewMode) break

                val idx = current.currentIndex
                val updatedQuestions = current.questions.mapIndexed { i, qState ->
                    if (i == idx) qState.copy(timeSpentSec = qState.timeSpentSec + 1) else qState
                }

                if (current.mode == SessionMode.CBT_TIMED) {
                    val remaining = (current.sectionSecondsRemaining - 1).coerceAtLeast(0)
                    _activeSession.value = current.copy(
                        questions = updatedQuestions,
                        sectionSecondsRemaining = remaining
                    )
                    if (remaining == 0) advanceOrSubmitCbtSection()
                } else {
                    _activeSession.value = current.copy(questions = updatedQuestions)
                }
            }
        }
    }

    fun stopSessionTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun pauseActiveSession() {
        val session = _activeSession.value ?: return
        stopSessionTimer()
        if (session.paperId != null && !session.isSubmitted) {
            viewModelScope.launch {
                repository.savePaperProgress(
                    PaperProgressEntity(
                        paperId = session.paperId,
                        status = "PAUSED",
                        currentSectionIndex = session.currentSectionIndex,
                        currentQuestionIndex = session.currentIndex,
                        scoreDisplay = "Paused: Section ${session.currentSectionIndex + 1}",
                        accuracyPercent = 0
                    )
                )
            }
        }
    }

    fun selectSbaOption(optionIndex: Int) {
        val session = _activeSession.value ?: return
        val qState = session.questions[session.currentIndex]
        if (session.isReviewMode || (session.mode == SessionMode.PRACTICE && qState.isRevealed)) return

        val shouldReveal = session.mode == SessionMode.PRACTICE
        val updated = qState.copy(
            selectedOptionIndex = optionIndex,
            struckOutOptions = qState.struckOutOptions - optionIndex,
            isRevealed = shouldReveal
        )
        updateCurrentQuestion(updated)
        if (shouldReveal) persistQuestionAttempt(updated)
    }

    fun toggleMtfStatement(statementIndex: Int, value: Boolean) {
        val session = _activeSession.value ?: return
        val qState = session.questions[session.currentIndex]
        if (session.isReviewMode || (session.mode == SessionMode.PRACTICE && qState.isRevealed)) return

        val nextMap = qState.mtfSelections + (statementIndex to value)
        val allAnswered = nextMap.size == qState.question.mtfStatements.size
        val shouldReveal = session.mode == SessionMode.PRACTICE && allAnswered

        val updated = qState.copy(mtfSelections = nextMap, isRevealed = shouldReveal)
        updateCurrentQuestion(updated)
        if (shouldReveal) persistQuestionAttempt(updated)
    }

    fun toggleStrikeOut(optionIndex: Int) {
        val session = _activeSession.value ?: return
        val qState = session.questions[session.currentIndex]
        if (qState.isRevealed) return
        val next = if (optionIndex in qState.struckOutOptions) qState.struckOutOptions - optionIndex else qState.struckOutOptions + optionIndex
        updateCurrentQuestion(qState.copy(struckOutOptions = next))
    }

    fun toggleGuessed() {
        val session = _activeSession.value ?: return
        val qState = session.questions[session.currentIndex]
        updateCurrentQuestion(qState.copy(isGuessed = !qState.isGuessed))
    }

    fun toggleMarkForReview() {
        val session = _activeSession.value ?: return
        val qState = session.questions[session.currentIndex]
        updateCurrentQuestion(qState.copy(isMarkedForReview = !qState.isMarkedForReview))
    }

    fun clearCurrentResponse() {
        val session = _activeSession.value ?: return
        val qState = session.questions[session.currentIndex]
        if (session.isReviewMode || (session.mode == SessionMode.PRACTICE && qState.isRevealed)) return
        updateCurrentQuestion(qState.copy(selectedOptionIndex = null, mtfSelections = emptyMap(), isGuessed = false))
    }

    fun applySentenceHighlight(sentenceIndex: Int, color: HighlightColor?) {
        val session = _activeSession.value ?: return
        val qState = session.questions[session.currentIndex]
        val next = if (color == null) qState.sentenceHighlights - sentenceIndex else qState.sentenceHighlights + (sentenceIndex to color)
        updateCurrentQuestion(qState.copy(sentenceHighlights = next))
    }

    fun navigateToQuestion(index: Int) {
        val session = _activeSession.value ?: return
        if (index !in session.questions.indices) return
        val target = session.questions[index]
        if (session.mode == SessionMode.CBT_TIMED && !session.isReviewMode && target.sectionIndex in session.lockedSections) {
            emitSnackbar("Section ${('A' + target.sectionIndex)} is locked until current section is submitted")
            return
        }
        if (session.mode == SessionMode.CBT_TIMED && !session.isReviewMode && target.sectionIndex != session.currentSectionIndex) {
            emitSnackbar("Previous CBT section is locked")
            return
        }
        val updatedList = session.questions.mapIndexed { i, q -> if (i == index) q.copy(visited = true) else q }
        _activeSession.value = session.copy(questions = updatedList, currentIndex = index)
    }

    fun nextQuestion() {
        val session = _activeSession.value ?: return
        val nextIdx = session.currentIndex + 1
        if (nextIdx < session.questions.size) {
            val nextQ = session.questions[nextIdx]
            if (session.mode == SessionMode.CBT_TIMED && !session.isReviewMode && nextQ.sectionIndex != session.currentSectionIndex) {
                advanceOrSubmitCbtSection()
            } else {
                navigateToQuestion(nextIdx)
            }
        }
    }

    fun previousQuestion() {
        val session = _activeSession.value ?: return
        val prevIdx = session.currentIndex - 1
        if (prevIdx >= 0) {
            val prevQ = session.questions[prevIdx]
            if (session.mode == SessionMode.CBT_TIMED && !session.isReviewMode && prevQ.sectionIndex != session.currentSectionIndex) {
                emitSnackbar("Previous CBT section is locked")
            } else {
                navigateToQuestion(prevIdx)
            }
        }
    }

    fun advanceOrSubmitCbtSection(): Boolean {
        val session = _activeSession.value ?: return false
        val nextSection = session.currentSectionIndex + 1
        if (nextSection < session.sectionCount) {
            val firstIdxInNext = session.questions.indexOfFirst { it.sectionIndex == nextSection }
            if (firstIdxInNext >= 0) {
                val newLocked = (0 until session.sectionCount).filter { it != nextSection }.toSet()
                val updatedList = session.questions.mapIndexed { i, q -> if (i == firstIdxInNext) q.copy(visited = true) else q }
                _activeSession.value = session.copy(
                    questions = updatedList,
                    currentSectionIndex = nextSection,
                    currentIndex = firstIdxInNext,
                    lockedSections = newLocked,
                    sectionSecondsRemaining = 15 * 60
                )
                emitSnackbar("Section ${('A' + nextSection)} unlocked")
                return false
            }
        }
        submitActiveSession()
        return true
    }

    fun submitActiveSession() {
        val session = _activeSession.value ?: return
        stopSessionTimer()

        val revealedQuestions = session.questions.map { it.copy(isRevealed = true) }
        val completed = session.copy(
            questions = revealedQuestions,
            isSubmitted = true,
            isReviewMode = true,
            lockedSections = emptySet()
        )
        _activeSession.value = completed
        _lastCompletedSession.value = completed

        val exam = session.exam
        var correctCount = 0
        var wrongCount = 0
        var unattemptedCount = 0
        var positiveMarks = 0.0
        var negativeMarks = 0.0

        revealedQuestions.forEach { qState ->
            if (!qState.isAnswered) {
                unattemptedCount++
            } else if (qState.isCorrectAnswer()) {
                correctCount++
                positiveMarks += exam.positiveMark
            } else {
                wrongCount++
                negativeMarks += if (qState.question.format == QuestionFormat.MULTIPLE_TRUE_FALSE) {
                    exam.negativeMtfPenalty
                } else {
                    exam.negativeSbaPenalty
                }
            }
        }

        val netScore = positiveMarks - negativeMarks
        val maxScore = revealedQuestions.size * exam.positiveMark
        val avgTime = if (revealedQuestions.isNotEmpty()) revealedQuestions.sumOf { it.timeSpentSec } / revealedQuestions.size else 0

        viewModelScope.launch {
            var clearedCount = 0
            revealedQuestions.filter { it.isAnswered }.forEach { qState ->
                val cleared = repository.recordAnswer(
                    questionId = qState.question.id,
                    isCorrect = qState.isCorrectAnswer(),
                    selectedOptionIndex = qState.selectedOptionIndex,
                    isGuessed = qState.isGuessed,
                    isMarked = qState.isMarkedForReview,
                    timeSpentSec = qState.timeSpentSec,
                    mistakeReason = qState.mistakeReason
                )
                if (cleared) clearedCount++
            }

            repository.recordTestHistory(
                TestHistoryEntity(
                    sessionId = completed.sessionId,
                    title = completed.title,
                    examName = exam.name,
                    modeName = completed.mode.name,
                    totalQuestions = revealedQuestions.size,
                    correctCount = correctCount,
                    wrongCount = wrongCount,
                    unattemptedCount = unattemptedCount,
                    positiveMarks = positiveMarks,
                    negativeMarks = negativeMarks,
                    netScore = netScore,
                    maxScore = maxScore,
                    avgTimeSec = avgTime
                )
            )

            if (completed.paperId != null) {
                val acc = if (correctCount + wrongCount > 0) (correctCount * 100) / (correctCount + wrongCount) else 0
                val formattedNet = if (netScore % 1.0 == 0.0) netScore.toInt().toString() else String.format(Locale.US, "%.1f", netScore)
                repository.savePaperProgress(
                    PaperProgressEntity(
                        paperId = completed.paperId,
                        status = "COMPLETED",
                        currentSectionIndex = completed.sectionCount - 1,
                        currentQuestionIndex = completed.questions.lastIndex,
                        scoreDisplay = "Score: $formattedNet/${maxScore.toInt()}",
                        accuracyPercent = acc
                    )
                )
            }

            if (clearedCount > 0) emitSnackbar("Cleared from Mistake Notebook!")
        }
    }

    private fun updateCurrentQuestion(updated: SessionQuestionState) {
        val session = _activeSession.value ?: return
        val list = session.questions.toMutableList()
        list[session.currentIndex] = updated
        _activeSession.value = session.copy(questions = list)
    }

    private fun persistQuestionAttempt(qState: SessionQuestionState) {
        viewModelScope.launch {
            val cleared = repository.recordAnswer(
                questionId = qState.question.id,
                isCorrect = qState.isCorrectAnswer(),
                selectedOptionIndex = qState.selectedOptionIndex,
                isGuessed = qState.isGuessed,
                isMarked = qState.isMarkedForReview,
                timeSpentSec = qState.timeSpentSec,
                mistakeReason = qState.mistakeReason
            )
            if (cleared) emitSnackbar("Cleared from Mistake Notebook!")
        }
    }

    // --- Revision Hub & Preferences Actions ---

    fun tagMistakeReason(questionId: String, reason: MistakeReason) {
        viewModelScope.launch {
            repository.tagMistakeReason(questionId, reason)
            val session = _activeSession.value
            if (session != null) {
                val updated = session.questions.map { if (it.question.id == questionId) it.copy(mistakeReason = reason) else it }
                _activeSession.value = session.copy(questions = updated)
            }
            emitSnackbar("Tagged as ${reason.label}")
        }
    }

    fun addQuestionToFlashcards(question: Question) {
        viewModelScope.launch {
            repository.addFlashcardFromQuestion(question)
            emitSnackbar("Added to Spaced Repetition Flashcards")
        }
    }

    fun createCustomFlashcard(subjectId: String, topic: String, front: String, back: String, pearl: String) {
        if (front.isBlank() || back.isBlank()) return
        viewModelScope.launch {
            repository.createCustomFlashcard(subjectId, topic, front, back, pearl)
            emitSnackbar("New spaced repetition card added")
        }
    }

    fun rateFlashcard(card: FlashcardEntity, rating: SrsRating) {
        viewModelScope.launch { repository.reviewFlashcard(card, rating) }
    }

    fun quickToggleBookmark(questionId: String) {
        val state = uiState.value
        val isBookmarked = questionId in state.bookmarkedQuestionIds
        val defaultFolder = state.bookmarkFolders.firstOrNull()?.folderId ?: "folder_volatile"
        viewModelScope.launch {
            if (isBookmarked) {
                repository.removeBookmarkAllFolders(questionId)
                emitSnackbar("Removed from Bookmarks")
            } else {
                repository.toggleBookmark(questionId, defaultFolder, false)
                emitSnackbar("Saved to ${state.bookmarkFolders.firstOrNull()?.name ?: "Bookmarks"}")
            }
        }
    }

    fun toggleBookmarkInFolder(questionId: String, folderId: String) {
        val exists = uiState.value.bookmarkEntries.any { it.questionId == questionId && it.folderId == folderId }
        viewModelScope.launch { repository.toggleBookmark(questionId, folderId, exists) }
    }

    fun createBookmarkFolder(name: String, subtitle: String) {
        if (name.isBlank()) return
        val nextColor = uiState.value.bookmarkFolders.size % 4
        viewModelScope.launch {
            repository.createBookmarkFolder(name, subtitle, nextColor)
            emitSnackbar("Created folder \"$name\"")
        }
    }

    fun setTargetExam(exam: ExamType) { viewModelScope.launch { repository.setTargetExam(exam) } }
    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { repository.setThemeMode(mode) } }

    fun cycleDarkAmoled() {
        val next = when (uiState.value.preferences.themeMode) {
            ThemeMode.AMOLED -> ThemeMode.LIGHT
            ThemeMode.DARK -> ThemeMode.AMOLED
            else -> ThemeMode.DARK
        }
        setThemeMode(next)
        emitSnackbar("Theme switched to ${next.label}")
    }

    fun setDynamicColor(enabled: Boolean) { viewModelScope.launch { repository.setDynamicColor(enabled) } }
    fun setFontSizeScale(scale: FontSizeScale) { viewModelScope.launch { repository.setFontSizeScale(scale) } }
    fun setDailyGoal(goal: Int) { viewModelScope.launch { repository.setDailyGoal(goal) } }
    fun setHapticsEnabled(enabled: Boolean) { viewModelScope.launch { repository.setHapticsEnabled(enabled) } }
    fun setSoundEnabled(enabled: Boolean) { viewModelScope.launch { repository.setSoundEnabled(enabled) } }

    fun setEnablePrereleaseUpdates(enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnablePrereleaseUpdates(enabled)
            if (enabled) {
                emitSnackbar("Pre-release test builds enabled — checking GitHub Releases...")
                checkForAppUpdate(userInitiated = true, includePrereleasesOverride = true)
            } else {
                emitSnackbar("Switched back to stable releases only")
                checkForAppUpdate(userInitiated = false, includePrereleasesOverride = false)
            }
        }
    }

    fun resetAllStatistics() {
        viewModelScope.launch {
            repository.resetAllStatistics()
            _activeSession.value = null
            _lastCompletedSession.value = null
            emitSnackbar("All study statistics have been reset")
        }
    }

    // --- In-App GitHub Releases Updater ---

    fun checkForAppUpdate(
        userInitiated: Boolean,
        includePrereleasesOverride: Boolean? = null
    ) {
        if (_appUpdateStatus.value is AppUpdateStatus.Downloading) {
            if (userInitiated) _showUpdateDialog.value = true
            return
        }
        viewModelScope.launch {
            val previous = _appUpdateStatus.value
            if (userInitiated) {
                _appUpdateStatus.value = AppUpdateStatus.Checking
            }
            val prefs = repository.preferencesFlow.first()
            val includePrereleases = includePrereleasesOverride ?: prefs.enablePrereleaseUpdates
            val result = appUpdaterService.fetchLatestRelease(
                owner = prefs.githubOwner,
                repo = prefs.githubRepo,
                includePrereleases = includePrereleases
            )
            result.onSuccess { fetchResult ->
                val release = fetchResult.selectedRelease
                if (release != null) {
                    val evaluation = appUpdaterService.evaluateUpdate(
                        context = getApplication(),
                        release = release,
                        includePrereleases = includePrereleases
                    )
                    if (evaluation.isUpdateAvailable) {
                        _appUpdateStatus.value = AppUpdateStatus.UpdateAvailable(
                            release = release,
                            matchReason = evaluation.matchReason
                        )
                        _showUpdateDialog.value = true
                        return@onSuccess
                    }
                }
                _appUpdateStatus.value = AppUpdateStatus.UpToDate(
                    latestRelease = release,
                    hasPrereleaseAvailable = fetchResult.hasPrereleaseAvailable
                )
                if (userInitiated) {
                    val msg = when {
                        !includePrereleases && fetchResult.hasPrereleaseAvailable ->
                            "Stable v${BuildConfig.VERSION_NAME} is up to date (enable Pre-Releases for test builds)"
                        includePrereleases ->
                            "Your pre-release build is already up to date"
                        else ->
                            "MedExam v${BuildConfig.VERSION_NAME} is up to date"
                    }
                    emitSnackbar(msg)
                }
            }.onFailure { err ->
                if (userInitiated) {
                    _appUpdateStatus.value = previous
                    emitSnackbar(err.message ?: "Unable to check for app updates")
                }
            }
        }
    }

    fun openUpdateDialog() {
        when (_appUpdateStatus.value) {
            is AppUpdateStatus.UpdateAvailable,
            is AppUpdateStatus.Downloading,
            is AppUpdateStatus.PermissionRequired,
            is AppUpdateStatus.ReadyToInstall -> _showUpdateDialog.value = true
            is AppUpdateStatus.Error -> {
                if ((_appUpdateStatus.value as AppUpdateStatus.Error).release != null) {
                    _showUpdateDialog.value = true
                } else {
                    checkForAppUpdate(userInitiated = true)
                }
            }
            else -> checkForAppUpdate(userInitiated = true)
        }
    }

    fun dismissUpdateDialog() {
        if (_appUpdateStatus.value !is AppUpdateStatus.Downloading) {
            _showUpdateDialog.value = false
        }
    }

    fun startApkDownload() {
        val currentStatus = _appUpdateStatus.value
        val release = uiState.value.availableRelease ?: return
        val matchReason = when (currentStatus) {
            is AppUpdateStatus.UpdateAvailable -> currentStatus.matchReason
            is AppUpdateStatus.Error -> currentStatus.matchReason
            is AppUpdateStatus.PermissionRequired -> currentStatus.matchReason
            is AppUpdateStatus.ReadyToInstall -> currentStatus.matchReason
            else -> null
        }
        if (updateDownloadJob?.isActive == true) return
        updateDownloadJob = viewModelScope.launch {
            _appUpdateStatus.value = AppUpdateStatus.Downloading(
                release = release,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes,
                matchReason = matchReason
            )
            try {
                val downloadResult = appUpdaterService.downloadApk(
                    context = getApplication(),
                    release = release,
                    onProgress = { downloaded, total ->
                        _appUpdateStatus.value = AppUpdateStatus.Downloading(
                            release = release,
                            downloadedBytes = downloaded,
                            totalBytes = total,
                            matchReason = matchReason
                        )
                    }
                )
                downloadResult.onSuccess { apkFile ->
                    proceedToInstall(release, apkFile, matchReason)
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    _appUpdateStatus.value = AppUpdateStatus.Error(
                        message = err.message ?: "Download failed. Please try again.",
                        release = release,
                        matchReason = matchReason
                    )
                }
            } catch (_: CancellationException) {
                _appUpdateStatus.value = AppUpdateStatus.UpdateAvailable(release, matchReason)
            }
        }
    }

    fun cancelApkDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        val current = _appUpdateStatus.value
        val matchReason = (current as? AppUpdateStatus.Downloading)?.matchReason
        val release = uiState.value.availableRelease
        if (release != null) {
            _appUpdateStatus.value = AppUpdateStatus.UpdateAvailable(release, matchReason)
        }
    }

    fun createInstallPermissionIntent(): Intent {
        return appUpdaterService.createInstallPermissionIntent(getApplication())
    }

    fun onInstallPermissionReturned() {
        val status = _appUpdateStatus.value
        val (release, filePath, matchReason) = when (status) {
            is AppUpdateStatus.PermissionRequired -> Triple(status.release, status.apkFilePath, status.matchReason)
            is AppUpdateStatus.ReadyToInstall -> Triple(status.release, status.apkFilePath, status.matchReason)
            else -> return
        }
        val apkFile = File(filePath)
        if (!apkFile.exists()) {
            _appUpdateStatus.value = AppUpdateStatus.UpdateAvailable(release, matchReason)
            return
        }
        if (appUpdaterService.canRequestPackageInstalls(getApplication())) {
            proceedToInstall(release, apkFile, matchReason)
        } else {
            emitSnackbar("Install permission is required to install updates")
        }
    }

    fun triggerInstallDownloadedApk() {
        val status = _appUpdateStatus.value
        val (release, filePath, matchReason) = when (status) {
            is AppUpdateStatus.ReadyToInstall -> Triple(status.release, status.apkFilePath, status.matchReason)
            is AppUpdateStatus.PermissionRequired -> Triple(status.release, status.apkFilePath, status.matchReason)
            else -> return
        }
        val apkFile = File(filePath)
        if (!apkFile.exists()) {
            _appUpdateStatus.value = AppUpdateStatus.UpdateAvailable(release, matchReason)
            emitSnackbar("Update file expired. Please download again.")
            return
        }
        proceedToInstall(release, apkFile, matchReason)
    }

    private fun proceedToInstall(release: AppReleaseInfo, apkFile: File, matchReason: String?) {
        val ctx = getApplication<Application>()
        if (!appUpdaterService.canRequestPackageInstalls(ctx)) {
            _appUpdateStatus.value = AppUpdateStatus.PermissionRequired(
                release = release,
                apkFilePath = apkFile.absolutePath,
                matchReason = matchReason
            )
            return
        }
        _appUpdateStatus.value = AppUpdateStatus.ReadyToInstall(
            release = release,
            apkFilePath = apkFile.absolutePath,
            matchReason = matchReason
        )
        appUpdaterService.launchApkInstaller(ctx, apkFile).onFailure { err ->
            _appUpdateStatus.value = AppUpdateStatus.Error(
                message = err.message ?: "Unable to launch package installer.",
                release = release,
                matchReason = matchReason
            )
        }
    }

    fun createShareReleaseIntent(releaseOverride: AppReleaseInfo? = null): Intent {
        val release = releaseOverride ?: uiState.value.availableRelease
        val prefs = uiState.value.preferences
        val fallbackUrl = "https://github.com/${prefs.githubOwner}/${prefs.githubRepo}/releases"
        return appUpdaterService.createShareReleaseIntent(release, fallbackUrl)
    }

    fun emitSnackbar(message: String) { _snackbarMessage.value = message }
    fun clearSnackbar() { _snackbarMessage.value = null }

    override fun onCleared() {
        super.onCleared()
        stopSessionTimer()
        updateDownloadJob?.cancel()
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
