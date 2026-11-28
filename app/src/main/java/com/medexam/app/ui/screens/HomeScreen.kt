package com.medexam.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.medexam.app.data.seed.FlashcardsAndPapersData
import com.medexam.app.data.seed.MedicalSubjectsData
import com.medexam.app.domain.DailySprint
import com.medexam.app.domain.ExamType
import com.medexam.app.domain.MedicalSubject
import com.medexam.app.domain.Question
import com.medexam.app.domain.SyncStatus
import com.medexam.app.ui.components.subjectIconFor
import com.medexam.app.ui.theme.LocalMedExamColors
import com.medexam.app.ui.viewmodel.MedExamUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: MedExamUiState,
    onSelectExam: (ExamType) -> Unit,
    onResumeLearning: () -> Unit,
    onSyncFromGitHub: () -> Unit,
    onStartSprint: (DailySprint) -> Unit,
    onOpenMistakeNotebook: () -> Unit,
    onOpenImageBank: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onPracticeSubject: (MedicalSubject) -> Unit,
    onQuickPractice: () -> Unit,
    onOpenProfileSync: () -> Unit,
    onOpenSearchQuestion: (Question) -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    var showExamMenu by remember { mutableStateOf(false) }
    var showFullScreenSearch by remember { mutableStateOf(false) }
    val semanticColors = LocalMedExamColors.current

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                title = {
                    Box {
                        AssistChip(
                            onClick = { showExamMenu = true },
                            label = {
                                Text(
                                    text = uiState.preferences.targetExam.displayName,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = "Switch target exam",
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier.testTag("exam_switcher_chip")
                        )
                        DropdownMenu(
                            expanded = showExamMenu,
                            onDismissRequest = { showExamMenu = false }
                        ) {
                            ExamType.entries.forEach { exam ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(exam.displayName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                exam.patternSummary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        if (exam == uiState.preferences.targetExam) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    },
                                    onClick = {
                                        showExamMenu = false
                                        onSelectExam(exam)
                                    }
                                )
                            }
                        }
                    }
                },
                actions = {
                    // Streak Assist Chip
                    AssistChip(
                        onClick = onOpenProfileSync,
                        label = {
                            Text(
                                text = "${uiState.preferences.streakDays}d",
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Study streak",
                                tint = semanticColors.streakFlame,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .testTag("streak_chip")
                    )

                    // Sync Status Icon Button with dynamic status badge
                    val syncBadgeColor = when (uiState.syncStatus) {
                        is SyncStatus.Error -> MaterialTheme.colorScheme.error
                        is SyncStatus.Syncing -> MaterialTheme.colorScheme.primary
                        is SyncStatus.Synced -> if (uiState.questions.isNotEmpty()) semanticColors.syncGreen else semanticColors.guessed
                        SyncStatus.Idle -> if (uiState.questions.isNotEmpty()) semanticColors.syncGreen else MaterialTheme.colorScheme.outline
                    }
                    val syncIcon = when (uiState.syncStatus) {
                        is SyncStatus.Error -> Icons.Rounded.CloudOff
                        is SyncStatus.Syncing -> Icons.Rounded.CloudSync
                        else -> Icons.Rounded.CloudDone
                    }
                    IconButton(
                        onClick = onOpenProfileSync,
                        modifier = Modifier.testTag("sync_status_button")
                    ) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = syncBadgeColor)
                            }
                        ) {
                            Icon(
                                imageVector = syncIcon,
                                contentDescription = "GitHub library sync status and settings"
                            )
                        }
                    }

                    // Search Icon Button
                    IconButton(
                        onClick = { showFullScreenSearch = true },
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search questions and topics"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onQuickPractice,
                icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                text = { Text("Quick Practice") },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.testTag("quick_practice_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Continue Learning Hero Card OR GitHub Library Sync Hero Card
            item {
                val continueInfo = uiState.continueLearning
                if (continueInfo != null) {
                    ContinueLearningHeroCard(
                        title = continueInfo.title,
                        subtitle = continueInfo.subtitle,
                        currentQ = continueInfo.currentQ,
                        totalQ = continueInfo.totalQ,
                        countdownDays = uiState.preferences.examCountdownDays,
                        examLabel = uiState.preferences.targetExam.displayName,
                        onResume = onResumeLearning
                    )
                } else {
                    GitHubSyncHeroCard(
                        repoPath = "${uiState.preferences.githubOwner}/${uiState.preferences.githubRepo}",
                        branch = uiState.preferences.githubBranch,
                        syncStatus = uiState.syncStatus,
                        examLabel = uiState.preferences.targetExam.displayName,
                        countdownDays = uiState.preferences.examCountdownDays,
                        onSyncNow = onSyncFromGitHub,
                        onOpenSyncCenter = onOpenProfileSync
                    )
                }
            }

            // 2. Daily Curated Sprints (Uncontained Carousel)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Curated Sprints",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Swipe to explore",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 24.dp)
                    ) {
                        items(FlashcardsAndPapersData.dailySprints, key = { it.id }) { sprint ->
                            DailySprintCarouselCard(
                                sprint = sprint,
                                onClick = { onStartSprint(sprint) }
                            )
                        }
                    }
                }
            }

            // 3. Revision Hub (2x2 Tonal Card Grid in Surface Container High)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Revision Hub",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RevisionHubCard(
                            title = "Mistake Notebook",
                            subtitle = "2-Step Mastery",
                            badgeText = "${uiState.activeMistakeCount}",
                            icon = Icons.Rounded.ErrorOutline,
                            iconTint = MaterialTheme.colorScheme.error,
                            iconBg = MaterialTheme.colorScheme.errorContainer,
                            badgeContainerColor = MaterialTheme.colorScheme.error,
                            badgeContentColor = MaterialTheme.colorScheme.onError,
                            onClick = onOpenMistakeNotebook,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("revision_mistake_card")
                        )
                        ImageBankHubCard(
                            countText = "${uiState.imageBankItems.size} IBQs",
                            onClick = onOpenImageBank,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("revision_image_bank_card")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RevisionHubCard(
                            title = "Flashcards",
                            subtitle = "SM-2 Due Today",
                            badgeText = "${uiState.dueFlashcards.size}",
                            icon = Icons.Rounded.Style,
                            iconTint = MaterialTheme.colorScheme.tertiary,
                            iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                            badgeContainerColor = MaterialTheme.colorScheme.tertiary,
                            badgeContentColor = MaterialTheme.colorScheme.onTertiary,
                            onClick = onOpenFlashcards,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("revision_flashcards_card")
                        )
                        RevisionHubCard(
                            title = "Bookmarks",
                            subtitle = "${uiState.bookmarkFolders.size} Folders",
                            badgeText = "${uiState.totalBookmarkedCount}",
                            icon = Icons.Rounded.Bookmark,
                            iconTint = MaterialTheme.colorScheme.primary,
                            iconBg = MaterialTheme.colorScheme.primaryContainer,
                            badgeContainerColor = MaterialTheme.colorScheme.primary,
                            badgeContentColor = MaterialTheme.colorScheme.onPrimary,
                            onClick = onOpenBookmarks,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("revision_bookmarks_card")
                        )
                    }
                }
            }

            // 4. Weakest Subjects Section (3 compact List Items inside Outlined Card)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Weakest Subjects · Focus Priority",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedCard(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column {
                            if (uiState.weakestSubjects.isEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDownload,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "No cached subject PYQs yet",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Sync from ${uiState.preferences.githubOwner}/${uiState.preferences.githubRepo} or import a PYQ pack to track weak subjects.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilledTonalButton(onClick = onSyncFromGitHub) {
                                        Text("Sync", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            } else {
                                uiState.weakestSubjects.forEachIndexed { idx, stat ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onPracticeSubject(stat.subject) }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = subjectIconFor(stat.subject.iconKey),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stat.subject.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${stat.accuracyPercent}% accuracy · ${stat.solvedCount}/${stat.totalQuestions} solved",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (stat.accuracyPercent < 50) MaterialTheme.colorScheme.error
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = { onPracticeSubject(stat.subject) },
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("practice_weak_${stat.subject.id}")
                                        ) {
                                            Text("Practice", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                    if (idx < uiState.weakestSubjects.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFullScreenSearch) {
        HomeFullScreenSearchDialog(
            questions = uiState.questions,
            onDismiss = { showFullScreenSearch = false },
            onSelectQuestion = { q ->
                showFullScreenSearch = false
                onOpenSearchQuestion(q)
            },
            onSyncNow = {
                showFullScreenSearch = false
                onSyncFromGitHub()
            }
        )
    }
}

@Composable
private fun ContinueLearningHeroCard(
    title: String,
    subtitle: String,
    currentQ: Int,
    totalQ: Int,
    countdownDays: Int,
    examLabel: String,
    onResume: () -> Unit
) {
    val progress = (currentQ.toFloat() / totalQ.coerceAtLeast(1)).coerceIn(0f, 1f)
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                        )
                    )
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "CONTINUE LEARNING",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "$examLabel · ${countdownDays}d left",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Q $currentQ / $totalQ",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${(progress * 100).toInt()}% completed",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("continue_learning_resume_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Resume")
                }
            }
        }
    }
}

@Composable
private fun GitHubSyncHeroCard(
    repoPath: String,
    branch: String,
    syncStatus: SyncStatus,
    examLabel: String,
    countdownDays: Int,
    onSyncNow: () -> Unit,
    onOpenSyncCenter: () -> Unit
) {
    val isSyncing = syncStatus is SyncStatus.Syncing
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "GITHUB PYQ SYNC",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "$examLabel · ${countdownDays}d left",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Dynamic PYQ Library Ready",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Source: $repoPath ($branch) · Cached locally in Room for offline study with zero hardcoded questions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                )
            }

            when (syncStatus) {
                is SyncStatus.Syncing -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = syncStatus.message,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
                        )
                    }
                }
                is SyncStatus.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = "Sync note: ${syncStatus.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                is SyncStatus.Synced -> {
                    Text(
                        text = "Connected (${syncStatus.version}) · Push extracted PYQ JSON packs to GitHub and tap Sync.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
                SyncStatus.Idle -> Unit
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenSyncCenter,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_configure_sync_button")
                ) {
                    Text("Configure / Import")
                }
                Button(
                    onClick = onSyncNow,
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_sync_github_button")
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSyncing) "Syncing..." else "Sync GitHub")
                }
            }
        }
    }
}

@Composable
private fun DailySprintCarouselCard(
    sprint: DailySprint,
    onClick: () -> Unit
) {
    val isRapid = sprint.id.contains("rapid")
    val isMarathon = sprint.id.contains("latenight")
    val containerColor = when {
        isRapid -> MaterialTheme.colorScheme.tertiaryContainer
        isMarathon -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = when {
        isRapid -> MaterialTheme.colorScheme.onTertiaryContainer
        isMarathon -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = Modifier
            .width(248.dp)
            .testTag("sprint_card_${sprint.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = contentColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = sprint.badge,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Icon(
                    imageVector = when {
                        isRapid -> Icons.Rounded.Bolt
                        isMarathon -> Icons.Rounded.NightsStay
                        else -> Icons.Rounded.WbSunny
                    },
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = sprint.title,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = sprint.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.82f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${sprint.questionCount} Qs · ${sprint.estimatedMinutes} min",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Start sprint",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun RevisionHubCard(
    title: String,
    subtitle: String,
    badgeText: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Badge(
                    containerColor = badgeContainerColor,
                    contentColor = badgeContentColor
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ImageBankHubCard(
    countText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = modifier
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
                // Mini 2x2 IBQ preview strip
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Image(
                        painter = painterResource(R.drawable.img_ibq_xray),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Image(
                        painter = painterResource(R.drawable.img_ibq_ecg),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Image(
                        painter = painterResource(R.drawable.img_ibq_pathology),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
                Badge(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ) {
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Image Bank",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "X-ray · ECG · Slides",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeFullScreenSearchDialog(
    questions: List<Question>,
    onDismiss: () -> Unit,
    onSelectQuestion: (Question) -> Unit,
    onSyncNow: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val results = remember(query, questions) {
        if (query.isBlank()) questions.take(12)
        else {
            val lower = query.trim().lowercase()
            questions.filter { q ->
                q.stem.lowercase().contains(lower) ||
                    q.topicName.lowercase().contains(lower) ||
                    (MedicalSubjectsData.subjectById[q.subjectId]?.name?.lowercase()?.contains(lower) == true) ||
                    q.highYieldTags.any { it.lowercase().contains(lower) }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close search")
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search cached PYQs, topics, #tags...") },
                        singleLine = true,
                        shape = CircleShape,
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("global_search_input")
                    )
                }
                HorizontalDivider()
                if (results.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (questions.isEmpty()) "No PYQs in local cache yet" else "No matching PYQs found",
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (questions.isEmpty()) {
                                FilledTonalButton(onClick = onSyncNow) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sync from GitHub")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(results, key = { it.id }) { q ->
                            val subj = MedicalSubjectsData.subjectById[q.subjectId]?.shortName ?: q.subjectId
                            Card(
                                onClick = { onSelectQuestion(q) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "${q.exam.displayName} ${q.year}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = "$subj · ${q.topicName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = q.stem,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
