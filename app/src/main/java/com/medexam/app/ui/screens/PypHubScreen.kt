package com.medexam.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
                                text = "${selectedExam.displayName} Official Pattern",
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
            if (papers.isEmpty()) {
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
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "No ${selectedExam.displayName} Papers Cached Yet",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Papers are automatically generated from your GitHub PYQ packs (${uiState.preferences.githubOwner}/${uiState.preferences.githubRepo}) or content/papers.json.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onSyncFromGitHub,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pyp_sync_github_button")
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Sync Papers from GitHub")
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
                LabelIconPair(Icons.Rounded.Quiz, "${paper.questionIds.size} Curated PYQs")
                LabelIconPair(Icons.Rounded.Timer, "${paper.sectionMinutes}m / Sec")
                LabelIconPair(Icons.Rounded.LockClock, "CBT Ready")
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
                icon = Icons.Rounded.MenuBook,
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
