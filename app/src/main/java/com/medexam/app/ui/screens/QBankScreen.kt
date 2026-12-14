package com.medexam.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.medexam.app.data.local.QuestionAttemptEntity
import com.medexam.app.data.seed.MedicalSubjectsData
import com.medexam.app.domain.ExamType
import com.medexam.app.domain.MedicalSubject
import com.medexam.app.domain.Question
import com.medexam.app.domain.SubjectCategory
import com.medexam.app.domain.SubjectDownloadProgress
import com.medexam.app.domain.SubjectTopicStat
import com.medexam.app.domain.buildSubjectTopicStats
import com.medexam.app.domain.formatTopicDisplayName
import com.medexam.app.domain.isMedMcqQuestion
import com.medexam.app.ui.components.subjectIconFor
import com.medexam.app.ui.theme.LocalMedExamColors
import com.medexam.app.ui.viewmodel.MedExamUiState
import com.medexam.app.ui.viewmodel.SubjectProgressStat
import java.util.Locale
import kotlin.math.roundToInt

private enum class QBankQuickFilter(
    val label: String,
    val examFilter: ExamType? = null,
    val sourceTag: String? = null
) {
    ALL("All"),
    MEDMCQ("MedMCQ", sourceTag = "#MedMCQA"),
    FMGE("FMGE", examFilter = ExamType.FMGE),
    INI_CET("INI-CET", examFilter = ExamType.INI_CET),
    NEET_PG("NEET PG", examFilter = ExamType.NEET_PG),
    PYQS("PYQs", sourceTag = "#PYQ"),
    QBANK("QBank", sourceTag = "#QBank")
}

private enum class TopicSourceFilter(val label: String) {
    ALL("All Topics"),
    MEDMCQ("MedMCQ"),
    CURATED("Curated PYQs")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QBankScreen(
    uiState: MedExamUiState,
    isExpandedScreen: Boolean,
    selectedSubjectId: String?,
    onSelectSubject: (String) -> Unit,
    onClearSelectedSubject: () -> Unit,
    onOpenGlobalFilter: () -> Unit,
    onOpenQBankManager: () -> Unit,
    onDownloadSubject: (String) -> Unit,
    onRefreshSubject: (String) -> Unit,
    onPauseDownload: () -> Unit,
    onSolveSubject: (MedicalSubject, String?, String?, ExamType?, String?) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(SubjectCategory.ALL) }
    var selectedQuickFilter by remember { mutableStateOf(QBankQuickFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val quickFilteredQuestions = remember(uiState.questions, selectedQuickFilter) {
        if (selectedQuickFilter == QBankQuickFilter.ALL) {
            uiState.questions
        } else {
            uiState.questions.filter { q ->
                val examOk = selectedQuickFilter.examFilter == null || q.exam == selectedQuickFilter.examFilter
                val tagOk = selectedQuickFilter.sourceTag == null ||
                    (selectedQuickFilter == QBankQuickFilter.MEDMCQ && q.isMedMcqQuestion()) ||
                    q.highYieldTags.any { it.equals(selectedQuickFilter.sourceTag, ignoreCase = true) }
                examOk && tagOk
            }
        }
    }

    val questionsBySubjectId = remember(quickFilteredQuestions) {
        quickFilteredQuestions.groupBy { it.subjectId }
    }

    val topicCountBySubjectId = remember(questionsBySubjectId) {
        questionsBySubjectId.mapValues { (_, qs) ->
            qs.map { it.topicId.trim().lowercase(Locale.US).ifBlank { "general" } }.distinct().size
        }
    }

    val topicSearchIndexBySubjectId = remember(questionsBySubjectId) {
        questionsBySubjectId.mapValues { (_, qs) ->
            qs.map { formatTopicDisplayName(it.topicName, it.topicId) }.distinct()
        }
    }

    val quickFilteredStats = remember(quickFilteredQuestions, questionsBySubjectId, uiState.attemptsByQuestionId, uiState.subjectStats, selectedQuickFilter) {
        if (selectedQuickFilter == QBankQuickFilter.ALL) {
            uiState.subjectStats
        } else {
            MedicalSubjectsData.allSubjects.map { subject ->
                val subjectQs = questionsBySubjectId[subject.id].orEmpty()
                val solved = subjectQs.count { uiState.attemptsByQuestionId.containsKey(it.id) }
                val correct = subjectQs.count { uiState.attemptsByQuestionId[it.id]?.isCorrect == true }
                val accuracy = if (solved > 0) ((correct * 100.0) / solved).roundToInt() else 0
                SubjectProgressStat(
                    subject = subject,
                    totalQuestions = subjectQs.size,
                    solvedCount = solved,
                    correctCount = correct,
                    accuracyPercent = accuracy
                )
            }.filter { it.totalQuestions > 0 }
        }
    }

    val filteredStats = remember(quickFilteredStats, topicSearchIndexBySubjectId, selectedCategory, searchQuery) {
        val trimmedQuery = searchQuery.trim()
        quickFilteredStats.filter { stat ->
            val catMatch = selectedCategory == SubjectCategory.ALL || stat.subject.category == selectedCategory
            val queryMatch = trimmedQuery.isBlank() ||
                stat.subject.name.contains(trimmedQuery, ignoreCase = true) ||
                topicSearchIndexBySubjectId[stat.subject.id].orEmpty().any {
                    it.contains(trimmedQuery, ignoreCase = true)
                }
            catMatch && queryMatch
        }
    }

    val activeSubjectStat = remember(selectedSubjectId, quickFilteredStats) {
        quickFilteredStats.firstOrNull { it.subject.id == selectedSubjectId }
            ?: if (isExpandedScreen) quickFilteredStats.firstOrNull() else null
    }

    if (isExpandedScreen) {
        // Canonical List-Detail Layout for Medium/Expanded tablets
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(0.46f)) {
                QBankSubjectListPane(
                    stats = filteredStats,
                    topicCountBySubjectId = topicCountBySubjectId,
                    subjectDownloadProgress = uiState.subjectDownloadProgress,
                    hasPendingDownloads = uiState.isQBankUpdateAvailable,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it },
                    selectedQuickFilter = selectedQuickFilter,
                    onSelectQuickFilter = { selectedQuickFilter = it },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    activeFilterCount = uiState.globalFilter.activeFilterCount,
                    onOpenGlobalFilter = onOpenGlobalFilter,
                    onOpenQBankManager = onOpenQBankManager,
                    onDownloadSubject = onDownloadSubject,
                    onPauseDownload = onPauseDownload,
                    selectedSubjectId = activeSubjectStat?.subject?.id,
                    onSubjectClick = { onSelectSubject(it.id) }
                )
            }
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(modifier = Modifier.weight(0.54f)) {
                if (activeSubjectStat != null) {
                    SubjectDetailDrillDownScreen(
                        stat = activeSubjectStat,
                        subjectQuestions = questionsBySubjectId[activeSubjectStat.subject.id].orEmpty(),
                        downloadProgress = uiState.subjectDownloadProgress[activeSubjectStat.subject.id],
                        attemptsByQuestionId = uiState.attemptsByQuestionId,
                        showBackButton = false,
                        onBack = onClearSelectedSubject,
                        onDownloadSubject = { onDownloadSubject(activeSubjectStat.subject.id) },
                        onRefreshSubject = { onRefreshSubject(activeSubjectStat.subject.id) },
                        onPauseDownload = onPauseDownload,
                        onSolveAll = { sourceOverride ->
                            onSolveSubject(
                                activeSubjectStat.subject,
                                null,
                                null,
                                selectedQuickFilter.examFilter,
                                sourceOverride ?: selectedQuickFilter.sourceTag
                            )
                        },
                        onSolveTopic = { topicId, topicName, sourceOverride ->
                            onSolveSubject(
                                activeSubjectStat.subject,
                                topicId,
                                topicName,
                                selectedQuickFilter.examFilter,
                                sourceOverride ?: selectedQuickFilter.sourceTag
                            )
                        }
                    )
                }
            }
        }
    } else {
        if (selectedSubjectId != null && activeSubjectStat != null) {
            SubjectDetailDrillDownScreen(
                stat = activeSubjectStat,
                subjectQuestions = questionsBySubjectId[activeSubjectStat.subject.id].orEmpty(),
                downloadProgress = uiState.subjectDownloadProgress[activeSubjectStat.subject.id],
                attemptsByQuestionId = uiState.attemptsByQuestionId,
                showBackButton = true,
                onBack = onClearSelectedSubject,
                onDownloadSubject = { onDownloadSubject(activeSubjectStat.subject.id) },
                onRefreshSubject = { onRefreshSubject(activeSubjectStat.subject.id) },
                onPauseDownload = onPauseDownload,
                onSolveAll = { sourceOverride ->
                    onSolveSubject(
                        activeSubjectStat.subject,
                        null,
                        null,
                        selectedQuickFilter.examFilter,
                        sourceOverride ?: selectedQuickFilter.sourceTag
                    )
                },
                onSolveTopic = { topicId, topicName, sourceOverride ->
                    onSolveSubject(
                        activeSubjectStat.subject,
                        topicId,
                        topicName,
                        selectedQuickFilter.examFilter,
                        sourceOverride ?: selectedQuickFilter.sourceTag
                    )
                }
            )
        } else {
            QBankSubjectListPane(
                stats = filteredStats,
                topicCountBySubjectId = topicCountBySubjectId,
                subjectDownloadProgress = uiState.subjectDownloadProgress,
                hasPendingDownloads = uiState.isQBankUpdateAvailable,
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategory = it },
                selectedQuickFilter = selectedQuickFilter,
                onSelectQuickFilter = { selectedQuickFilter = it },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                activeFilterCount = uiState.globalFilter.activeFilterCount,
                onOpenGlobalFilter = onOpenGlobalFilter,
                onOpenQBankManager = onOpenQBankManager,
                onDownloadSubject = onDownloadSubject,
                onPauseDownload = onPauseDownload,
                selectedSubjectId = null,
                onSubjectClick = { onSelectSubject(it.id) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QBankSubjectListPane(
    stats: List<SubjectProgressStat>,
    topicCountBySubjectId: Map<String, Int>,
    subjectDownloadProgress: Map<String, SubjectDownloadProgress>,
    hasPendingDownloads: Boolean,
    selectedCategory: SubjectCategory,
    onSelectCategory: (SubjectCategory) -> Unit,
    selectedQuickFilter: QBankQuickFilter,
    onSelectQuickFilter: (QBankQuickFilter) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    activeFilterCount: Int,
    onOpenGlobalFilter: () -> Unit,
    onOpenQBankManager: () -> Unit,
    onDownloadSubject: (String) -> Unit,
    onPauseDownload: () -> Unit,
    selectedSubjectId: String?,
    onSubjectClick: (MedicalSubject) -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            MediumTopAppBar(
                title = { Text("QBank") },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                actions = {
                    IconButton(
                        onClick = onOpenQBankManager,
                        modifier = Modifier.testTag("qbank_download_manager_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (hasPendingDownloads) {
                                    Badge()
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = "Manage QBank downloads")
                        }
                    }
                    IconButton(
                        onClick = onOpenGlobalFilter,
                        modifier = Modifier.testTag("qbank_filter_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (activeFilterCount > 0) {
                                    Badge { Text("$activeFilterCount") }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.FilterList, contentDescription = "Open global question filters")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pill Search Bar directly beneath top bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search 19 subjects or topics...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qbank_search_input")
                )
            }

            // Single-Select Segmented Button: All (19) | Pre | Para | Clinical
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SubjectCategory.entries.forEachIndexed { index, category ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index, SubjectCategory.entries.size),
                            selected = selectedCategory == category,
                            onClick = { onSelectCategory(category) },
                            modifier = Modifier.testTag("qbank_category_${category.name.lowercase()}")
                        ) {
                            Text(
                                text = category.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // Quick Exam & Source Filter Chips: All | MedMCQ | FMGE | INI-CET | NEET PG | PYQs | QBank
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(QBankQuickFilter.entries, key = { it.name }) { filter ->
                        FilterChip(
                            selected = selectedQuickFilter == filter,
                            onClick = { onSelectQuickFilter(filter) },
                            label = { Text(filter.label) },
                            leadingIcon = if (selectedQuickFilter == filter) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("qbank_quick_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            // 19 Subject Cards
            items(stats, key = { it.subject.id }) { stat ->
                val liveTopicCount = topicCountBySubjectId[stat.subject.id] ?: 0
                val dlProgress = subjectDownloadProgress[stat.subject.id]
                SubjectListCard(
                    stat = stat,
                    topicCount = liveTopicCount,
                    downloadProgress = dlProgress,
                    isSelected = stat.subject.id == selectedSubjectId,
                    onDownloadClick = { onDownloadSubject(stat.subject.id) },
                    onPauseClick = onPauseDownload,
                    onClick = { onSubjectClick(stat.subject) }
                )
            }
        }
    }
}

@Composable
private fun SubjectListCard(
    stat: SubjectProgressStat,
    topicCount: Int,
    downloadProgress: SubjectDownloadProgress?,
    isSelected: Boolean,
    onDownloadClick: () -> Unit,
    onPauseClick: () -> Unit,
    onClick: () -> Unit
) {
    val semantic = LocalMedExamColors.current
    val hasPendingRemote = downloadProgress != null && downloadProgress.totalRemoteCount > 0 && !downloadProgress.isComplete
    val progress = if (stat.totalQuestions > 0) {
        (stat.solvedCount.toFloat() / stat.totalQuestions.coerceAtLeast(1)).coerceIn(0f, 1f)
    } else if (downloadProgress != null && downloadProgress.totalRemoteCount > 0) {
        (downloadProgress.downloadedCount.toFloat() / downloadProgress.totalRemoteCount.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val chipBg = when {
        stat.solvedCount == 0 -> MaterialTheme.colorScheme.surfaceVariant
        stat.accuracyPercent >= 70 -> semantic.heatmapHigh
        stat.accuracyPercent >= 40 -> semantic.heatmapMid
        else -> semantic.heatmapLow
    }
    val chipText = when {
        stat.solvedCount == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
        stat.accuracyPercent >= 70 -> semantic.onHeatmapHigh
        stat.accuracyPercent >= 40 -> semantic.onHeatmapMid
        else -> semantic.onHeatmapLow
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subject_card_${stat.subject.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = subjectIconFor(stat.subject.iconKey),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stat.subject.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (stat.subject.isHighYield) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "High-yield subject",
                            tint = semantic.guessed,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                val topicLabel = if (topicCount == 1) "1 topic" else "$topicCount topics"
                val subtitleText = when {
                    downloadProgress?.isDownloading == true ->
                        "Downloading ${downloadProgress.downloadedCount}/${downloadProgress.totalRemoteCount} Qs..."
                    stat.totalQuestions == 0 && hasPendingRemote ->
                        "0 / ${downloadProgress.totalRemoteCount} downloaded · Tap icon to download"
                    hasPendingRemote ->
                        "${stat.solvedCount}/${stat.totalQuestions} solved · $topicLabel · ${downloadProgress.remainingCount} more online"
                    else ->
                        "${stat.solvedCount} / ${stat.totalQuestions} solved · $topicLabel"
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (downloadProgress?.isDownloading == true) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }

            if (downloadProgress?.isDownloading == true) {
                FilledTonalIconButton(
                    onClick = onPauseClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("qbank_pause_subject_${stat.subject.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(30.dp), strokeWidth = 2.dp)
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Pause downloading ${stat.subject.name}",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else if (hasPendingRemote) {
                FilledTonalIconButton(
                    onClick = onDownloadClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("qbank_download_subject_${stat.subject.id}")
                ) {
                    Icon(
                        imageVector = if (downloadProgress.downloadedCount > 0) Icons.Rounded.PlayArrow else Icons.Rounded.Download,
                        contentDescription = if (downloadProgress.downloadedCount > 0) {
                            "Continue downloading ${stat.subject.name}"
                        } else {
                            "Download ${stat.subject.name}"
                        }
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = chipBg
                ) {
                    Text(
                        text = if (stat.solvedCount == 0) "New" else "${stat.accuracyPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = chipText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailDrillDownScreen(
    stat: SubjectProgressStat,
    subjectQuestions: List<Question>,
    downloadProgress: SubjectDownloadProgress?,
    attemptsByQuestionId: Map<String, QuestionAttemptEntity>,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onDownloadSubject: () -> Unit,
    onRefreshSubject: () -> Unit,
    onPauseDownload: () -> Unit,
    onSolveAll: (sourceOverride: String?) -> Unit,
    onSolveTopic: (topicId: String, topicName: String, sourceOverride: String?) -> Unit
) {
    BackHandler(enabled = showBackButton) {
        onBack()
    }

    var topicSearchQuery by remember(stat.subject.id) { mutableStateOf("") }
    var selectedSourceFilter by remember(stat.subject.id) { mutableStateOf(TopicSourceFilter.ALL) }

    val allTopicStats = remember(subjectQuestions, attemptsByQuestionId) {
        buildSubjectTopicStats(
            subjectQuestions = subjectQuestions,
            attemptsByQuestionId = attemptsByQuestionId
        )
    }

    val medMcqQuestionCount = remember(subjectQuestions) {
        subjectQuestions.count { it.isMedMcqQuestion() }
    }
    val hasCuratedTopics = remember(allTopicStats) { allTopicStats.any { it.isCurated } }
    val hasMedMcqTopics = remember(allTopicStats) { allTopicStats.any { it.medMcqCount > 0 } }

    val visibleTopics = remember(allTopicStats, selectedSourceFilter, topicSearchQuery) {
        val q = topicSearchQuery.trim()
        allTopicStats.filter { topic ->
            val sourceOk = when (selectedSourceFilter) {
                TopicSourceFilter.ALL -> true
                TopicSourceFilter.MEDMCQ -> topic.medMcqCount > 0
                TopicSourceFilter.CURATED -> topic.isCurated
            }
            val queryOk = q.isBlank() || topic.name.contains(q, ignoreCase = true)
            sourceOk && queryOk
        }
    }

    val activeSourceOverride = when (selectedSourceFilter) {
        TopicSourceFilter.MEDMCQ -> "#MedMCQA"
        TopicSourceFilter.CURATED -> "#CURATED"
        TopicSourceFilter.ALL -> null
    }

    val completion = (stat.solvedCount.toFloat() / stat.totalQuestions.coerceAtLeast(1)).coerceIn(0f, 1f)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = stat.subject.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("subject_detail_back")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to QBank")
                        }
                    }
                },
                actions = {
                    if (downloadProgress?.isDownloading == true) {
                        IconButton(
                            onClick = onPauseDownload,
                            modifier = Modifier.testTag("subject_detail_pause_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                                Icon(
                                    imageVector = Icons.Rounded.Pause,
                                    contentDescription = "Pause downloading ${stat.subject.name}",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else if (downloadProgress != null && downloadProgress.remainingCount > 0) {
                        IconButton(
                            onClick = onDownloadSubject,
                            modifier = Modifier.testTag("subject_detail_download_button")
                        ) {
                            Icon(
                                imageVector = if (downloadProgress.downloadedCount > 0) Icons.Rounded.PlayArrow else Icons.Rounded.Download,
                                contentDescription = "Download remaining ${stat.subject.name} questions"
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onRefreshSubject,
                            modifier = Modifier.testTag("subject_detail_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh ${stat.subject.name} questions"
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = { onSolveAll(activeSourceOverride) },
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("subject_solve_all_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Solve All")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Overall completion ring summary card
            item(key = "subject_summary") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                            CircularProgressIndicator(
                                progress = { completion },
                                modifier = Modifier.fillMaxSize(),
                                strokeWidth = 6.dp,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text(
                                text = "${(completion * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${stat.subject.category.label} Subject · ${allTopicStats.size} Topics",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${stat.solvedCount} of ${stat.totalQuestions} questions solved",
                                style = MaterialTheme.typography.titleMedium
                            )
                            val medMcqMeta = if (medMcqQuestionCount > 0) " · $medMcqQuestionCount MedMCQ" else ""
                            Text(
                                text = "Accuracy: ${stat.accuracyPercent}%$medMcqMeta",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Topic source filter chips when both MedMCQ and Curated topics are present
            if (hasMedMcqTopics && hasCuratedTopics) {
                item(key = "topic_source_filters") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(TopicSourceFilter.entries, key = { it.name }) { filter ->
                            val count = when (filter) {
                                TopicSourceFilter.ALL -> allTopicStats.size
                                TopicSourceFilter.MEDMCQ -> allTopicStats.count { it.medMcqCount > 0 }
                                TopicSourceFilter.CURATED -> allTopicStats.count { it.isCurated }
                            }
                            FilterChip(
                                selected = selectedSourceFilter == filter,
                                onClick = { selectedSourceFilter = filter },
                                label = { Text("${filter.label} ($count)") },
                                leadingIcon = if (selectedSourceFilter == filter) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier.testTag("topic_source_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Topic search bar for subjects with many topics
            if (allTopicStats.size > 6) {
                item(key = "topic_search") {
                    OutlinedTextField(
                        value = topicSearchQuery,
                        onValueChange = { topicSearchQuery = it },
                        placeholder = { Text("Search ${allTopicStats.size} topics in ${stat.subject.shortName}...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (topicSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { topicSearchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear topic search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subject_topic_search_input")
                    )
                }
            }

            if (visibleTopics.isEmpty()) {
                item(key = "topics_empty") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isEmptyBank = allTopicStats.isEmpty()
                            Icon(
                                imageVector = if (isEmptyBank) Icons.Rounded.CloudDownload else Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = if (isEmptyBank) "${stat.subject.name} not downloaded yet" else "No matching topics",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (isEmptyBank) {
                                    "Download ${stat.subject.shortName} on its own to unlock all its topics immediately."
                                } else {
                                    "Try another keyword or switch the topic filter."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isEmptyBank) {
                                if (downloadProgress?.isDownloading == true) {
                                    FilledTonalButton(
                                        onClick = onPauseDownload,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Pause (${downloadProgress.downloadedCount}/${downloadProgress.totalRemoteCount})")
                                    }
                                } else {
                                    Button(
                                        onClick = onDownloadSubject,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("download_empty_subject_${stat.subject.id}")
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Download ${stat.subject.shortName}")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Dynamic Topic Cards derived directly from fetched question JSONs
                items(visibleTopics, key = { it.topicId }) { topic ->
                    TopicCard(
                        topic = topic,
                        onPlayTopic = { onSolveTopic(topic.topicId, topic.name, activeSourceOverride) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopicCard(
    topic: SubjectTopicStat,
    onPlayTopic: () -> Unit
) {
    val semantic = LocalMedExamColors.current
    val progress = (topic.solvedCount.toFloat() / topic.totalQuestions.coerceAtLeast(1)).coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("topic_card_${topic.topicId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPlayTopic)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = topic.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${topic.totalQuestions} Qs",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (topic.medMcqCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "MedMCQ",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else if (topic.repeatCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "Asked ${topic.repeatCount}×",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (topic.solvedCount > 0) {
                        val accBg = when {
                            topic.accuracyPercent >= 70 -> semantic.heatmapHigh
                            topic.accuracyPercent >= 40 -> semantic.heatmapMid
                            else -> semantic.heatmapLow
                        }
                        val accFg = when {
                            topic.accuracyPercent >= 70 -> semantic.onHeatmapHigh
                            topic.accuracyPercent >= 40 -> semantic.onHeatmapMid
                            else -> semantic.onHeatmapLow
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = accBg) {
                            Text(
                                text = "${topic.accuracyPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accFg,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape),
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    Text(
                        text = "${topic.solvedCount}/${topic.totalQuestions}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FilledTonalIconButton(
                onClick = onPlayTopic,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("play_topic_${topic.topicId}")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Start solving ${topic.name}")
            }
        }
    }
}
