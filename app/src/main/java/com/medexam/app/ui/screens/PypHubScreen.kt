package com.medexam.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.medexam.app.domain.SessionMode
import com.medexam.app.ui.theme.LocalMedExamColors
import com.medexam.app.ui.viewmodel.MedExamUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PypHubScreen(
    uiState: MedExamUiState,
    onStartPaper: (PreviousYearPaper, SessionMode) -> Unit,
    onSyncFromGitHub: () -> Unit
) {
    var selectedExam by remember(uiState.preferences.targetExam) {
        mutableStateOf(uiState.preferences.targetExam)
    }
    var sortDescending by remember { mutableStateOf(true) }
    var paperForSheet by remember { mutableStateOf<PreviousYearPaper?>(null) }

    val papers = remember(selectedExam, sortDescending, uiState.papers) {
        val list = uiState.papers.filter { it.exam == selectedExam }
        if (sortDescending) list.sortedByDescending { it.year } else list.sortedBy { it.year }
    }

    val taggedMedMcqQuestions = remember(selectedExam, uiState.questions) {
        val yearRegex = Regex("(19|20)\\d{2}")
        uiState.questions.filter { q ->
            val isMedMcq = q.id.startsWith("MedMCQID_", ignoreCase = true) ||
                q.highYieldTags.any { it.equals("#MedMCQA", ignoreCase = true) }
            val hasExplicitTagAndYear = q.year in 2000..2030 && (
                q.highYieldTags.any { it.equals("#PYQ", ignoreCase = true) } ||
                    q.repeatTags.any { tag -> yearRegex.containsMatchIn(tag) }
                )
            isMedMcq && hasExplicitTagAndYear && q.exam == selectedExam
        }
    }

    val taggedMedMcqPapers = remember(selectedExam, sortDescending, taggedMedMcqQuestions) {
        val grouped = taggedMedMcqQuestions.groupBy { it.year }
        val sortedYears = if (sortDescending) {
            grouped.keys.sortedDescending()
        } else {
            grouped.keys.sorted()
        }
        sortedYears.map { year ->
            val qs = grouped[year].orEmpty()
            val sampleTag = qs.firstNotNullOfOrNull { q -> q.repeatTags.firstOrNull() }
            val titlePrefix = if (selectedExam == ExamType.INI_CET && sampleTag?.startsWith("AIIMS", ignoreCase = true) == true) {
                "INI-CET / AIIMS"
            } else {
                selectedExam.displayName
            }
            PreviousYearPaper(
                id = "medmcq_pyq_${selectedExam.name.lowercase()}_$year",
                exam = selectedExam,
                title = "$titlePrefix $year · MedMCQ",
                year = year,
                sessionLabel = "Exam-tagged MedMCQA recall · ${qs.size} Qs",
                questionIds = qs.map { it.id },
                sectionMinutes = (qs.size.coerceAtLeast(5) * 1).coerceIn(10, 45)
            )
        }
    }

    val combinedTaggedMedMcqPaper = remember(selectedExam, taggedMedMcqQuestions, taggedMedMcqPapers) {
        if (taggedMedMcqPapers.size > 1) {
            PreviousYearPaper(
                id = "medmcq_pyq_${selectedExam.name.lowercase()}_all",
                exam = selectedExam,
                title = "All ${selectedExam.displayName} Tagged MedMCQs",
                year = taggedMedMcqQuestions.maxOfOrNull { it.year } ?: 0,
                sessionLabel = "${taggedMedMcqQuestions.size} exam-tagged questions across ${taggedMedMcqPapers.size} years",
                questionIds = taggedMedMcqQuestions
                    .sortedByDescending { it.year }
                    .map { it.id },
                sectionMinutes = (taggedMedMcqQuestions.size.coerceAtLeast(10)).coerceIn(15, 60)
            )
        } else null
    }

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
            item {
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

            // Dynamic Exam Pattern Callout Card (Secondary Container)
            item {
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

            // Paper Cards or Empty State
            if (papers.isEmpty() && taggedMedMcqPapers.isEmpty()) {
                item {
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
                            Text(
                                text = "No ${selectedExam.displayName} Papers Available Yet",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Previous year papers for ${selectedExam.displayName} will appear here as soon as they are available.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onSyncFromGitHub,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pyp_refresh_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Check for Updates")
                            }
                        }
                    }
                }
            } else {
                items(papers, key = { it.id }) { paper ->
                    val progress = uiState.paperProgressById[paper.id]
                    PypPaperCard(
                        paper = paper,
                        statusLabel = when (progress?.status) {
                            "COMPLETED" -> progress.scoreDisplay.ifBlank { "Completed" }
                            "PAUSED" -> progress.scoreDisplay.ifBlank { "Paused" }
                            else -> "Not Started"
                        },
                        statusType = progress?.status ?: "NOT_STARTED",
                        onClick = { paperForSheet = paper }
                    )
                }

                if (taggedMedMcqPapers.isNotEmpty()) {
                    item(key = "medmcq_pyq_section_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (papers.isNotEmpty()) 6.dp else 0.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Exam-Tagged MedMCQ PYQs",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${taggedMedMcqQuestions.size} questions with verified ${selectedExam.displayName} & year tags",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "MedMCQA",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    combinedTaggedMedMcqPaper?.let { allPaper ->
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
                                sourceBadgeLabel = "MedMCQ PYQ",
                                onClick = { paperForSheet = allPaper }
                            )
                        }
                    }

                    items(taggedMedMcqPapers, key = { it.id }) { paper ->
                        val progress = uiState.paperProgressById[paper.id]
                        PypPaperCard(
                            paper = paper,
                            statusLabel = when (progress?.status) {
                                "COMPLETED" -> progress.scoreDisplay.ifBlank { "Completed" }
                                "PAUSED" -> progress.scoreDisplay.ifBlank { "Paused" }
                                else -> "Not Started"
                            },
                            statusType = progress?.status ?: "NOT_STARTED",
                            sourceBadgeLabel = "MedMCQ PYQ",
                            onClick = { paperForSheet = paper }
                        )
                    }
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
private fun PypPaperCard(
    paper: PreviousYearPaper,
    statusLabel: String,
    statusType: String,
    sourceBadgeLabel: String? = null,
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
                    if (sourceBadgeLabel != null) "${paper.questionIds.size} Tagged Qs" else "${paper.questionIds.size} Curated PYQs"
                )
                LabelIconPair(Icons.Rounded.Timer, "${paper.sectionMinutes}m / Sec")
                LabelIconPair(
                    if (sourceBadgeLabel != null) Icons.Rounded.Verified else Icons.Rounded.LockClock,
                    sourceBadgeLabel ?: "CBT Ready"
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
