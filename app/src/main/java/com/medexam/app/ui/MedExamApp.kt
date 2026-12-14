package com.medexam.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.medexam.app.ui.components.AppUpdateDialog
import com.medexam.app.ui.components.GlobalFilterModalBottomSheet
import com.medexam.app.ui.components.QBankUpdateDialog
import com.medexam.app.ui.screens.*
import com.medexam.app.ui.theme.MedExamTheme
import com.medexam.app.ui.viewmodel.MedExamViewModel

object MedExamRoutes {
    const val HOME = "home"
    const val QBANK = "qbank"
    const val PYPS = "pyps"
    const val CUSTOM = "custom"
    const val STATS = "stats"
    const val SOLVER = "solver"
    const val MISTAKES = "mistakes"
    const val IMAGE_BANK = "image_bank"
    const val FLASHCARDS = "flashcards"
    const val BOOKMARKS = "bookmarks"
    const val PROFILE = "profile"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelDestinations = listOf(
    TopLevelDestination(MedExamRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    TopLevelDestination(MedExamRoutes.QBANK, "QBank", Icons.AutoMirrored.Rounded.LibraryBooks, Icons.AutoMirrored.Outlined.LibraryBooks),
    TopLevelDestination(MedExamRoutes.PYPS, "PYPs", Icons.AutoMirrored.Rounded.Assignment, Icons.AutoMirrored.Outlined.Assignment),
    TopLevelDestination(MedExamRoutes.CUSTOM, "Custom", Icons.Rounded.Tune, Icons.Outlined.Tune),
    TopLevelDestination(MedExamRoutes.STATS, "Stats", Icons.Rounded.BarChart, Icons.Outlined.BarChart)
)

@Composable
fun MedExamApp(
    viewModel: MedExamViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onInstallPermissionReturned()
    }

    var showGlobalFilterSheet by remember { mutableStateOf(false) }
    var selectedQBankSubjectId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    MedExamTheme(
        themeMode = uiState.preferences.themeMode,
        dynamicColor = uiState.preferences.dynamicColor
    ) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: MedExamRoutes.HOME
        val showPrimaryNav = currentRoute in topLevelDestinations.map { it.route }

        fun navigateTopLevel(route: String) {
            if (route != MedExamRoutes.QBANK) {
                selectedQBankSubjectId = null
            }
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        fun openSolverIfStarted(started: Boolean) {
            if (started) {
                navController.navigate(MedExamRoutes.SOLVER) {
                    launchSingleTop = true
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpandedScreen = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.surface,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showPrimaryNav && !isExpandedScreen) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            topLevelDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelMedium) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { outerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(outerPadding)
                        .consumeWindowInsets(outerPadding)
                ) {
                    // Medium & Expanded Adaptive Navigation Rail with Quick Custom Module FAB
                    if (showPrimaryNav && isExpandedScreen) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            header = {
                                FloatingActionButton(
                                    onClick = { navigateTopLevel(MedExamRoutes.CUSTOM) },
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Quick Custom Module")
                                }
                            }
                        ) {
                            topLevelDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        NavHost(
                            navController = navController,
                            startDestination = MedExamRoutes.HOME
                        ) {
                            // Screen A: Home Dashboard
                            composable(MedExamRoutes.HOME) {
                                HomeScreen(
                                    uiState = uiState,
                                    onSelectExam = viewModel::setTargetExam,
                                    onResumeLearning = {
                                        val info = uiState.continueLearning ?: return@HomeScreen
                                        val byId = uiState.questionById
                                        val qs = info.questionIds.mapNotNull { byId[it] }
                                        openSolverIfStarted(
                                            viewModel.startQuestionSession(
                                                title = info.title,
                                                questions = qs,
                                                exam = info.exam,
                                                mode = info.mode
                                            )
                                        )
                                    },
                                    onSyncFromGitHub = {
                                        viewModel.checkForQBankUpdates(userInitiated = true, openPopupIfUpdate = true)
                                    },
                                    onOpenQBankManager = viewModel::openQBankUpdateDialog,
                                    onPauseQBankDownload = viewModel::pauseQBankDownload,
                                    onResumeQBankDownload = viewModel::resumeQBankDownload,
                                    onStartSprint = { sprint ->
                                        openSolverIfStarted(viewModel.startDailySprint(sprint))
                                    },
                                    onOpenMistakeNotebook = { navController.navigate(MedExamRoutes.MISTAKES) },
                                    onOpenImageBank = { navController.navigate(MedExamRoutes.IMAGE_BANK) },
                                    onOpenFlashcards = { navController.navigate(MedExamRoutes.FLASHCARDS) },
                                    onOpenBookmarks = { navController.navigate(MedExamRoutes.BOOKMARKS) },
                                    onPracticeSubject = { subj ->
                                        openSolverIfStarted(viewModel.startSubjectSession(subj))
                                    },
                                    onQuickPractice = {
                                        openSolverIfStarted(viewModel.startQuickPractice())
                                    },
                                    onOpenProfileSync = { navController.navigate(MedExamRoutes.PROFILE) },
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onOpenSearchQuestion = { q ->
                                        openSolverIfStarted(
                                            viewModel.startQuestionSession(
                                                title = "Search · ${q.topicName}",
                                                questions = listOf(q)
                                            )
                                        )
                                    }
                                )
                            }

                            // Screen B: QBank Explorer + Subject Drill-Down
                            composable(MedExamRoutes.QBANK) {
                                QBankScreen(
                                    uiState = uiState,
                                    isExpandedScreen = isExpandedScreen,
                                    selectedSubjectId = selectedQBankSubjectId,
                                    onSelectSubject = { selectedQBankSubjectId = it },
                                    onClearSelectedSubject = { selectedQBankSubjectId = null },
                                    onOpenGlobalFilter = { showGlobalFilterSheet = true },
                                    onOpenQBankManager = viewModel::openQBankUpdateDialog,
                                    onDownloadSubject = { subjectId ->
                                        viewModel.startOrResumeQBankDownload(subjectId = subjectId)
                                    },
                                    onRefreshSubject = { subjectId ->
                                        viewModel.startOrResumeQBankDownload(subjectId = subjectId, forceRefresh = true)
                                    },
                                    onPauseDownload = viewModel::pauseQBankDownload,
                                    onSolveSubject = { subject, topicId, topicName, examFilter, sourceTag ->
                                        openSolverIfStarted(
                                            viewModel.startSubjectSession(
                                                subject = subject,
                                                topicId = topicId,
                                                topicName = topicName,
                                                examFilter = examFilter,
                                                sourceTagFilter = sourceTag
                                            )
                                        )
                                    }
                                )
                            }

                            // Screen C: Previous Year Papers Hub
                            composable(MedExamRoutes.PYPS) {
                                PypHubScreen(
                                    uiState = uiState,
                                    onStartPaper = { paper, mode ->
                                        openSolverIfStarted(viewModel.startPaper(paper, mode))
                                    },
                                    onDownloadExamPyqs = { exam ->
                                        viewModel.downloadExamPyqs(exam)
                                    },
                                    onPauseDownload = viewModel::pauseQBankDownload,
                                    onSyncFromGitHub = {
                                        viewModel.syncFromGitHub(silentOnError = false)
                                    }
                                )
                            }

                            // Screen D: Custom Module Builder
                            composable(MedExamRoutes.CUSTOM) {
                                val matchingCount = remember(
                                    uiState.customConfig,
                                    uiState.questions,
                                    uiState.attemptsByQuestionId,
                                    uiState.bookmarkEntries
                                ) {
                                    viewModel.matchingCustomPool(uiState.customConfig, uiState).size
                                }
                                CustomModuleScreen(
                                    uiState = uiState,
                                    matchingPoolCount = matchingCount,
                                    onUpdateConfig = viewModel::updateCustomConfig,
                                    onSavePreset = viewModel::saveCurrentCustomPreset,
                                    onApplyPreset = viewModel::applyPreset,
                                    onDeletePreset = viewModel::deletePreset,
                                    onStartModule = {
                                        openSolverIfStarted(viewModel.startCustomModuleSession())
                                    }
                                )
                            }

                            // Screen I: Results & Analytics Dashboard
                            composable(MedExamRoutes.STATS) {
                                AnalyticsScreen(
                                    uiState = uiState,
                                    onReviewSolutions = {
                                        if (!viewModel.reviewLastSession(onlyWrong = false)) {
                                            openSolverIfStarted(viewModel.startQuickPractice())
                                        } else {
                                            navController.navigate(MedExamRoutes.SOLVER)
                                        }
                                    },
                                    onReAttemptWrong = {
                                        openSolverIfStarted(viewModel.startMistakeClearSession())
                                    },
                                    onOpenMistakeNotebook = { navController.navigate(MedExamRoutes.MISTAKES) },
                                    onReviewTimeTraps = {
                                        if (viewModel.reviewLastSession(onlyTimeTraps = true)) {
                                            navController.navigate(MedExamRoutes.SOLVER)
                                        } else {
                                            openSolverIfStarted(viewModel.startMistakeClearSession())
                                        }
                                    },
                                    onOpenProfileSync = { navController.navigate(MedExamRoutes.PROFILE) }
                                )
                            }

                            // Screen F & G: Core Question Solving Interface + Explanation/Pearls
                            composable(MedExamRoutes.SOLVER) {
                                val activeSession = uiState.activeSession
                                if (activeSession != null) {
                                    val currentQ = activeSession.questions.getOrNull(activeSession.currentIndex)?.question
                                    val isBookmarked = currentQ != null && currentQ.id in uiState.bookmarkedQuestionIds
                                    val folderIds = remember(currentQ?.id, uiState.bookmarkEntries) {
                                        if (currentQ == null) emptySet()
                                        else uiState.bookmarkEntries
                                            .filter { it.questionId == currentQ.id }
                                            .map { it.folderId }
                                            .toSet()
                                    }
                                    val relatedPytCount = remember(currentQ?.id, uiState.questions) {
                                        if (currentQ == null) 0
                                        else (uiState.questions.count { it.topicId == currentQ.topicId } - 1).coerceAtLeast(0)
                                    }
                                    QuestionSolverScreen(
                                        session = activeSession,
                                        fontSizeScale = uiState.preferences.fontSizeScale,
                                        isExpandedScreen = isExpandedScreen,
                                        isBookmarked = isBookmarked,
                                        bookmarkFolders = uiState.bookmarkFolders,
                                        questionFolderIds = folderIds,
                                        relatedPytCount = relatedPytCount,
                                        onCloseOrPause = {
                                            viewModel.pauseActiveSession()
                                            navController.popBackStack()
                                        },
                                        onSelectFontSize = viewModel::setFontSizeScale,
                                        onQuickToggleBookmark = viewModel::quickToggleBookmark,
                                        onToggleBookmarkInFolder = viewModel::toggleBookmarkInFolder,
                                        onCycleDarkAmoled = viewModel::cycleDarkAmoled,
                                        onSelectSbaOption = viewModel::selectSbaOption,
                                        onToggleMtfStatement = viewModel::toggleMtfStatement,
                                        onToggleStrikeOut = viewModel::toggleStrikeOut,
                                        onToggleGuessed = viewModel::toggleGuessed,
                                        onToggleMarkForReview = viewModel::toggleMarkForReview,
                                        onClearResponse = viewModel::clearCurrentResponse,
                                        onApplyHighlight = viewModel::applySentenceHighlight,
                                        onPrevious = viewModel::previousQuestion,
                                        onNext = viewModel::nextQuestion,
                                        onNavigateToIndex = viewModel::navigateToQuestion,
                                        onSubmitSectionOrPaper = {
                                            val finishedPaper = viewModel.advanceOrSubmitCbtSection()
                                            if (finishedPaper) {
                                                navController.popBackStack()
                                                navigateTopLevel(MedExamRoutes.STATS)
                                            }
                                        },
                                        onJumpToPytTopic = { topicId, topicName ->
                                            viewModel.startPytTopicDrill(topicId, topicName)
                                        },
                                        onAddToFlashcards = viewModel::addQuestionToFlashcards,
                                        onTagMistakeReason = viewModel::tagMistakeReason,
                                        onReportError = { qId ->
                                            val issueUrl = viewModel.buildErrorReportIssueUrl(qId)
                                            val opened = runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(issueUrl))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }.isSuccess
                                            if (!opened) {
                                                viewModel.emitSnackbar("Unable to open browser to report $qId")
                                            }
                                        }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = androidx.compose.ui.Alignment.Center
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }

                            // Screen H1: Mistake Notebook
                            composable(MedExamRoutes.MISTAKES) {
                                MistakeNotebookScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onClearMistakesNow = {
                                        openSolverIfStarted(viewModel.startMistakeClearSession())
                                    },
                                    onSolveSingleMistake = { q ->
                                        openSolverIfStarted(
                                            viewModel.startQuestionSession(
                                                title = "Clear Mistake · ${q.topicName}",
                                                questions = listOf(q)
                                            )
                                        )
                                    }
                                )
                            }

                            // Screen H2: Image Bank
                            composable(MedExamRoutes.IMAGE_BANK) {
                                ImageBankScreen(
                                    imageBankItems = uiState.imageBankItems,
                                    onBack = { navController.popBackStack() },
                                    onQuizFilteredImages = { mod ->
                                        openSolverIfStarted(viewModel.startFilteredImageQuiz(mod))
                                    },
                                    onSyncFromGitHub = {
                                        viewModel.syncFromGitHub(silentOnError = false)
                                    }
                                )
                            }

                            // Screen H3: Spaced Repetition Flashcards
                            composable(MedExamRoutes.FLASHCARDS) {
                                SpacedFlashcardsScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onRateCard = viewModel::rateFlashcard,
                                    onCreateCard = viewModel::createCustomFlashcard
                                )
                            }

                            // Screen H4: Bookmarks Manager
                            composable(MedExamRoutes.BOOKMARKS) {
                                BookmarksManagerScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onQuizFolder = { folder ->
                                        openSolverIfStarted(viewModel.startBookmarkFolderSession(folder))
                                    },
                                    onCreateFolder = viewModel::createBookmarkFolder
                                )
                            }

                            // Screen J: Profile & Settings
                            composable(MedExamRoutes.PROFILE) {
                                ProfileSettingsScreen(
                                    uiState = uiState,
                                    onBack = { navController.popBackStack() },
                                    onSelectExam = viewModel::setTargetExam,
                                    onDailyGoalChange = viewModel::setDailyGoal,
                                    onSelectThemeMode = viewModel::setThemeMode,
                                    onToggleDynamicColor = viewModel::setDynamicColor,
                                    onSelectFontSize = viewModel::setFontSizeScale,
                                    onToggleHaptics = viewModel::setHapticsEnabled,
                                    onToggleSound = viewModel::setSoundEnabled,
                                    onCheckUpdates = {
                                        viewModel.checkForQBankUpdates(userInitiated = true, openPopupIfUpdate = true)
                                    },
                                    onOpenQBankManager = viewModel::openQBankUpdateDialog,
                                    onPauseQBankDownload = viewModel::pauseQBankDownload,
                                    onResumeQBankDownload = viewModel::resumeQBankDownload,
                                    onCheckOrOpenAppUpdate = {
                                        viewModel.openUpdateDialog()
                                    },
                                    onTogglePrereleaseUpdates = viewModel::setEnablePrereleaseUpdates,
                                    onShareAppLink = {
                                        runCatching {
                                            context.startActivity(viewModel.createShareReleaseIntent())
                                        }.onFailure {
                                            viewModel.emitSnackbar("Unable to open share sheet")
                                        }
                                    },
                                    onResetStatistics = viewModel::resetAllStatistics
                                )
                            }
                        }
                    }
                }
            }

            // Screen E: Global Filter Modal Bottom Sheet
            if (showGlobalFilterSheet) {
                GlobalFilterModalBottomSheet(
                    currentFilter = uiState.globalFilter,
                    matchingCountProvider = { f -> viewModel.filterQuestions(f, uiState).size },
                    onApply = { applied ->
                        viewModel.updateGlobalFilter(applied)
                        showGlobalFilterSheet = false
                        val qs = viewModel.filterQuestions(applied, uiState)
                        openSolverIfStarted(
                            viewModel.startQuestionSession(
                                title = "Filtered QBank (${qs.size} Qs)",
                                questions = qs
                            )
                        )
                    },
                    onDismiss = { showGlobalFilterSheet = false }
                )
            }

            // Automatic / Manual GitHub Release In-App Update Popup
            if (uiState.showUpdateDialog) {
                AppUpdateDialog(
                    updateStatus = uiState.appUpdateStatus,
                    onStartDownload = viewModel::startApkDownload,
                    onCancelDownload = viewModel::cancelApkDownload,
                    onRequestInstallPermission = {
                        runCatching {
                            installPermissionLauncher.launch(viewModel.createInstallPermissionIntent())
                        }.onFailure {
                            viewModel.emitSnackbar("Open Android Settings to allow installing unknown apps")
                        }
                    },
                    onTriggerInstall = viewModel::triggerInstallDownloadedApk,
                    onOpenInBrowser = { url ->
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }.onFailure {
                            viewModel.emitSnackbar("Unable to open release link")
                        }
                    },
                    onShareRelease = { rel ->
                        runCatching {
                            context.startActivity(viewModel.createShareReleaseIntent(rel))
                        }.onFailure {
                            viewModel.emitSnackbar("Unable to open share sheet")
                        }
                    },
                    onDismiss = viewModel::dismissUpdateDialog
                )
            }

            // Automatic / Manual QBank Update & Per-Subject Resumable Download Popup
            if (uiState.showQBankUpdateDialog && !uiState.showUpdateDialog) {
                QBankUpdateDialog(
                    uiState = uiState,
                    onDownloadAll = { viewModel.startOrResumeQBankDownload(subjectId = null) },
                    onPause = viewModel::pauseQBankDownload,
                    onContinue = viewModel::resumeQBankDownload,
                    onDownloadSubject = { subjectId ->
                        viewModel.startOrResumeQBankDownload(subjectId = subjectId)
                    },
                    onRefreshSubject = { subjectId ->
                        viewModel.startOrResumeQBankDownload(subjectId = subjectId, forceRefresh = true)
                    },
                    onCheckAgain = {
                        viewModel.checkForQBankUpdates(userInitiated = true, openPopupIfUpdate = true)
                    },
                    onOpenSubject = { subjectId ->
                        selectedQBankSubjectId = subjectId
                        navigateTopLevel(MedExamRoutes.QBANK)
                    },
                    onDismiss = viewModel::dismissQBankUpdateDialog
                )
            }
        }
    }
}
