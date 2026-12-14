package com.medexam.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.medexam.app.domain.ExamType
import com.medexam.app.domain.PreviousYearPaper
import com.medexam.app.domain.PyqSourceFilter
import com.medexam.app.domain.SessionMode
import com.medexam.app.domain.SyncStatus
import com.medexam.app.domain.buildCombinedExamPyqPaperFromAggregates
import com.medexam.app.domain.buildDynamicPreviousYearPapersFromAggregates
import com.medexam.app.ui.theme.LocalMedExamColors
import com.medexam.app.ui.viewmodel.MedExamUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PypHubScreen(
    uiState: MedExamUiState,
    onStartPaper: (PreviousYearPaper, SessionMode) -> Unit,
    onDownloadExamPyqs: (ExamType) -> Unit,
    onPauseDownload: () -> Unit,
    onSyncFromGitHub: () -> Unit
) {
    var selectedExam by remember(uiState.preferences.targetExam) {
        mutableStateOf(uiState.preferences.targetExam)
    }
    var sourceFilter by remember { mutableStateOf(PyqSourceFilter.ALL) }
    var sortDescending by remember { mutableStateOf(true) }
    var paperForSheet by remember { mutableStateOf<PreviousYearPaper?>(null) }

    val examAggregates = remember(selectedExam, uiState.examYearAggregates) {
        uiState.examYearAggregates.filter { it.examName == selectedExam.name && it.year in 2000..2030 }
    }
    val downloadedExamPyqCount = remember(examAggregates) {
        examAggregates.sumOf { it.totalCount }
    }
    val medMcqExamPyqCount = remember(examAggregates) {
        examAggregates.sumOf { it.medMcqCount }
    }
    val curatedExamPyqCount = remember(downloadedExamPyqCount, medMcqExamPyqCount) {
        (downloadedExamPyqCount - medMcqExamPyqCount).coerceAtLeast(0)
    }

    val yearPapers = remember(selectedExam, sourceFilter, sortDescending, uiState.examYearAggregates) {
        buildDynamicPreviousYearPapersFromAggregates(
            aggregates = uiState.examYearAggregates,
            exam = selectedExam,
            sourceFilter = sourceFilter,
            sortDescending = sortDescending
        )
    }
    val combinedPaper = remember(selectedExam, sourceFilter, yearPapers) {
        buildCombinedExamPyqPaperFromAggregates(
            exam = selectedExam,
            yearPapers = yearPapers,
            sourceFilter = sourceFilter
        )
    }

    val remoteExamTotal = uiState.examRemotePyqTotals[selectedExam] ?: 0
    val remainingExamPyqs = (remoteExamTotal - downloadedExamPyqCount).coerceAtLeast(0)
    val isSyncing = uiState.syncStatus is SyncStatus.Syncing
    val syncingStatus = uiState.syncStatus as? SyncStatus.Syncing

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("Previous Year Papers") },
                actions = {
                    IconButton(
                        onClick = { sortDescending = !sortDescending },
                        modifier = Modifier.testTag("pyp_sort_year_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = "Toggle year sort order"
                        )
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Full-width Segmented Button: NEET PG | INI-CET | FMGE
            item(key = "exam_selector") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ExamType.entries.forEachIndexed { index, exam ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index, ExamType.entries.size),
                            selected = selectedExam == exam,
                            onClick = { selectedExam = exam },
                            modifier = Modifier.testTag("pyp_exam_tab_${exam.name.lowercase()}")
                        ) {
                            Text(exam.displayName, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Dynamic Exam Pattern Callout Card
            item(key = "exam_pattern_card") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${selectedExam.displayName} Exam Pattern",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = selectedExam.patternSummary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Per-Exam PYQ Download / Live Progress Card
            if (isSyncing || remainingExamPyqs > 0) {
                item(key = "exam_pyq_download_banner") {
                    ExamPyqDownloadBanner(
                        exam = selectedExam,
                        downloadedCount = downloadedExamPyqCount,
                        remoteTotal = remoteExamTotal,
                        remainingCount = remainingExamPyqs,
                        syncingStatus = syncingStatus,
                        onDownloadExamPyqs = { onDownloadExamPyqs(selectedExam) },
                        onPauseDownload = onPauseDownload
                    )
                }
            }

            // Source Filter Chips: All PYQs | Curated Recall | MedMCQ PYQs
            if (downloadedExamPyqCount > 0) {
                item(key = "pyq_source_filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PyqSourceFilter.entries.forEach { filter ->
                            val count = when (filter) {
                                PyqSourceFilter.ALL -> downloadedExamPyqCount
                                PyqSourceFilter.CURATED -> curatedExamPyqCount
                                PyqSourceFilter.MEDMCQ -> medMcqExamPyqCount
                            }
                            FilterChip(
                                selected = sourceFilter == filter,
                                onClick = { sourceFilter = filter },
                                label = {
                                    Text("${filter.label} ($count)")
                                },
                                leadingIcon = if (sourceFilter == filter) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pyp_source_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Paper Cards or Empty State
            if (yearPapers.isEmpty()) {
                item(key = "pyp_empty_state") {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Assignment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            val titleText = if (downloadedExamPyqCount > 0 && sourceFilter != PyqSourceFilter.ALL) {
                                "No ${sourceFilter.label} for ${selectedExam.displayName}"
                            } else {
                                "No ${selectedExam.displayName} PYQs Downloaded Yet"
                            }
                            val bodyText = when {
                                downloadedExamPyqCount > 0 && sourceFilter != PyqSourceFilter.ALL ->
                                    "Switch to All PYQs or download more ${selectedExam.displayName} questions."
                                remoteExamTotal > 0 ->
                                    "$remoteExamTotal ${selectedExam.displayName} previous year questions (curated + MedMCQ) are ready to download."
                                else ->
                                    "Papers are built automatically by exam and year from downloaded PYQs."
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = bodyText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (downloadedExamPyqCount > 0 && sourceFilter != PyqSourceFilter.ALL) {
                                OutlinedButton(
                                    onClick = { sourceFilter = PyqSourceFilter.ALL },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pyp_reset_source_filter_button")
                                ) {
                                    Text("Show All PYQs")
                                }
                            } else if (remoteExamTotal > 0 && !isSyncing) {
                                Button(
                                    onClick = { onDownloadExamPyqs(selectedExam) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pyp_download_exam_empty_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Download ${selectedExam.displayName} PYQs ($remoteExamTotal)")
                                }
                            } else {
                                Button(
                                    onClick = onSyncFromGitHub,
                                    enabled = !isSyncing,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pyp_refresh_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (isSyncing) "Syncing..." else "Check for Updates")
                                }
                            }
                        }
                    }
                }
            } else {
                combinedPaper?.let { allPaper ->
                    item(key = allPaper.id) {
                        val progress = uiState.paperProgressById[allPaper.id]
                        PypPaperCard(
                            paper = allPaper,
                            statusLabel = when (progress?.status) {
                                "COMPLETED" -> progress.scoreDisplay.ifBlank { "Completed" }
                                "PAUSED" -> progress.scoreDisplay.ifBlank { "Paused" }
                                else -> "All Years"
                            },
                            statusType = progress?.status ?: "NOT_STARTED",
                            badgeLabel = when (sourceFilter) {
                                PyqSourceFilter.ALL -> "Combined PYQs"
                                PyqSourceFilter.CURATED -> "Curated Recall"
                                PyqSourceFilter.MEDMCQ -> "MedMCQ PYQ"
                            },
                            onClick = { paperForSheet = allPaper }
                        )
                    }
                }

                items(yearPapers, key = { it.id }) { paper ->
                    val progress = uiState.paperProgressById[paper.id]
                    PypPaperCard(
                        paper = paper,
                        statusLabel = when (progress?.status) {
                            "COMPLETED" -> progress.scoreDisplay.ifBlank { "Completed" }
                            "PAUSED" -> progress.scoreDisplay.ifBlank { "Paused" }
                            else -> "Not Started"
                        },
                        statusType = progress?.status ?: "NOT_STARTED",
                        badgeLabel = when (sourceFilter) {
                            PyqSourceFilter.ALL -> "CBT Ready"
                            PyqSourceFilter.CURATED -> "Curated Recall"
                            PyqSourceFilter.MEDMCQ -> "MedMCQ PYQ"
                        },
                        onClick = { paperForSheet = paper }
                    )
                }
            }
        }
    }

    paperForSheet?.let { paper ->
        PypModeSelectionBottomSheet(
            paper = paper,
            onStart = { mode ->
                paperForSheet = null
                onStartPaper(paper, mode)
            },
            onDismiss = { paperForSheet = null }
        )
    }
}

@Composable
private fun ExamPyqDownloadBanner(
    exam: ExamType,
    downloadedCount: Int,
    remoteTotal: Int,
    remainingCount: Int,
    syncingStatus: SyncStatus.Syncing?,
    onDownloadExamPyqs: () -> Unit,
    onPauseDownload: () -> Unit
) {
    val isSyncing = syncingStatus != null
    OutlinedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isSyncing) {
                            syncingStatus.message
                        } else {
                            "${exam.displayName} PYQ Pack Ready"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isSyncing && syncingStatus.totalCount > 0) {
                            "${syncingStatus.downloadedCount} / ${syncingStatus.totalCount} questions downloaded"
                        } else if (downloadedCount > 0) {
                            "$downloadedCount of $remoteTotal downloaded · $remainingCount more available"
                        } else {
                            "$remoteTotal verified PYQs (Curated + MedMCQ) available"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(10.dp))
                if (isSyncing) {
                    FilledTonalButton(
                        onClick = onPauseDownload,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pyp_pause_download_button")
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pause")
                    }
                } else {
                    Button(
                        onClick = onDownloadExamPyqs,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pyp_download_exam_button_${exam.name.lowercase()}")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (downloadedCount > 0) "Get $remainingCount" else "Download")
                    }
                }
            }

            if (isSyncing) {
                if (syncingStatus.totalCount > 0) {
                    LinearProgressIndicator(
                        progress = {
                            (syncingStatus.downloadedCount.toFloat() / syncingStatus.totalCount.toFloat())
                                .coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun PypPaperCard(
    paper: PreviousYearPaper,
    statusLabel: String,
    statusType: String,
    badgeLabel: String,
    onClick: () -> Unit
) {
    val semantic = LocalMedExamColors.current
    val (pillBg, pillFg) = when (statusType) {
        "COMPLETED" -> semantic.correctContainer to semantic.onCorrectContainer
        "PAUSED" -> semantic.guessedContainer to semantic.onGuessedContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }

    OutlinedCard(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pyp_paper_card_${paper.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = paper.title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = paper.sessionLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = pillBg
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = pillFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LabelIconPair(
                    Icons.Rounded.Quiz,
                    "${paper.totalQuestionCount} PYQs"
                )
                LabelIconPair(Icons.Rounded.Timer, "${paper.sectionMinutes}m / Sec")
                LabelIconPair(
                    if (badgeLabel == "CBT Ready") Icons.Rounded.LockClock else Icons.Rounded.Verified,
                    badgeLabel
                )
            }
        }
    }
}

@Composable
private fun LabelIconPair(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PypModeSelectionBottomSheet(
    paper: PreviousYearPaper,
    onStart: (SessionMode) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMode by remember { mutableStateOf(SessionMode.CBT_TIMED) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(paper.title, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = paper.exam.patternSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Radio Card 1: Real CBT Exam Mode
            ModeRadioCard(
                title = "Real CBT Exam Mode",
                description = "Time-locked sections, hidden solutions until submit, strict ${paper.exam.displayName} negative marking.",
                icon = Icons.Rounded.Timer,
                selected = selectedMode == SessionMode.CBT_TIMED,
                onClick = { selectedMode = SessionMode.CBT_TIMED },
                testTag = "mode_radio_cbt"
            )

            // Radio Card 2: Practice Mode
            ModeRadioCard(
                title = "Practice Mode",
                description = "Instant explanations, high-yield pearls & PYT links, untimed, free navigation across all questions.",
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                selected = selectedMode == SessionMode.PRACTICE,
                onClick = { selectedMode = SessionMode.PRACTICE },
                testTag = "mode_radio_practice"
            )

            Button(
                onClick = { onStart(selectedMode) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 12.dp)
                    .heightIn(min = 52.dp)
                    .testTag("start_paper_button")
            ) {
                Text("Start Paper")
            }
        }
    }
}

@Composable
private fun ModeRadioCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
