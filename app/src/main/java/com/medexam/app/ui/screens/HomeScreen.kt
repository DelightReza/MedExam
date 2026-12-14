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
import com.medexam.app.R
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
    onOpenQBankManager: () -> Unit,
    onPauseQBankDownload: () -> Unit,
    onResumeQBankDownload: () -> Unit,
    onStartSprint: (DailySprint) -> Unit,
    onOpenMistakeNotebook: () -> Unit,
    onOpenImageBank: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onPracticeSubject: (MedicalSubject) -> Unit,
    onQuickPractice: () -> Unit,
    onOpenProfileSync: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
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

                    // Settings Icon Button
                    IconButton(
                        onClick = onOpenProfileSync,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Profile and settings"
                        )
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
            // 1. Continue Learning Hero Card OR Study Library Ready Card
            item {
                val continueInfo = uiState.continueLearning
                if (continueInfo != null) {
                    ContinueLearningHeroCard(
                        title = continueInfo.title,
                        subtitle = continueInfo.subtitle,
                        currentQ = continueInfo.currentQ,
                        totalQ = continueInfo.totalQ,
                        examLabel = uiState.preferences.targetExam.displayName,
                        onResume = onResumeLearning
                    )
                } else {
                    StudyLibraryHeroCard(
                        syncStatus = uiState.syncStatus,
                        examLabel = uiState.preferences.targetExam.displayName,
                        onOpenManager = onOpenQBankManager,
                        onPause = onPauseQBankDownload,
                        onContinue = onResumeQBankDownload,
                        onRefresh = onSyncFromGitHub
                    )
                }
            }

            // 1b. Non-intrusive Live Download / Paused / Update Banner when user already has playable questions
            if (uiState.continueLearning != null && (
                    uiState.syncStatus is SyncStatus.Syncing ||
                    uiState.syncStatus is SyncStatus.Paused ||
                    uiState.syncStatus is SyncStatus.UpdateAvailable
                )
            ) {
                item(key = "home_qbank_download_banner") {
                    QBankDownloadBannerCard(
                        syncStatus = uiState.syncStatus,
                        downloadedUsableCount = uiState.totalDownloadedQuestions,
                        onPause = onPauseQBankDownload,
                        onContinue = onResumeQBankDownload,
                        onOpenManager = onOpenQBankManager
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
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
                                .fillMaxHeight()
                                .testTag("revision_mistake_card")
                        )
                        ImageBankHubCard(
                            countText = "${uiState.imageBankItems.size} IBQs",
                            onClick = onOpenImageBank,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("revision_image_bank_card")
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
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
                                .fillMaxHeight()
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
                                .fillMaxHeight()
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
                                        imageVector = Icons.Rounded.Insights,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "No weak-subject insights yet",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Start practicing questions to automatically identify topics that need extra review.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilledTonalButton(onClick = onQuickPractice) {
                                        Text("Start", style = MaterialTheme.typography.labelMedium)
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
            hasDownloadedQuestions = uiState.totalDownloadedQuestions > 0,
            searchResults = uiState.searchResults,
            onSearchQueryChange = onSearchQueryChange,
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
                    text = examLabel,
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
private fun QBankDownloadBannerCard(
    syncStatus: SyncStatus,
    downloadedUsableCount: Int,
    onPause: () -> Unit,
    onContinue: () -> Unit,
    onOpenManager: () -> Unit
) {
    val isSyncing = syncStatus is SyncStatus.Syncing
    val isPaused = syncStatus is SyncStatus.Paused
    val (done, total) = when (syncStatus) {
        is SyncStatus.Syncing -> syncStatus.downloadedCount to syncStatus.totalCount
        is SyncStatus.Paused -> syncStatus.downloadedCount to syncStatus.totalCount
        is SyncStatus.UpdateAvailable -> syncStatus.downloadedCount to syncStatus.totalCount
        else -> 0 to 0
    }
    val progress = if (total > 0) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_qbank_download_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = when {
                        isSyncing -> Icons.Rounded.Downloading
                        isPaused -> Icons.Rounded.PauseCircle
                        else -> Icons.Rounded.CloudDownload
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when (syncStatus) {
                            is SyncStatus.Syncing -> syncStatus.message
                            is SyncStatus.Paused -> "QBank Download Paused ($done / $total)"
                            is SyncStatus.UpdateAvailable -> "QBank Update v${syncStatus.remoteVersion} Available"
                            else -> "Question Bank Updates"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$downloadedUsableCount questions ready to practice now",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (total > 0) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when {
                    isSyncing -> {
                        FilledTonalButton(
                            onClick = onPause,
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("home_pause_download_button")
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pause")
                        }
                    }
                    isPaused -> {
                        Button(
                            onClick = onContinue,
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("home_continue_download_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Continue")
                        }
                    }
                    else -> {
                        Button(
                            onClick = onOpenManager,
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("home_update_qbank_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Update")
                        }
                    }
                }
                OutlinedButton(
                    onClick = onOpenManager,
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("home_manage_subjects_button")
                ) {
                    Text("Subjects")
                }
            }
        }
    }
}

@Composable
private fun StudyLibraryHeroCard(
    syncStatus: SyncStatus,
    examLabel: String,
    onOpenManager: () -> Unit,
    onPause: () -> Unit,
    onContinue: () -> Unit,
    onRefresh: () -> Unit
) {
    val isChecking = syncStatus is SyncStatus.Checking
    val isSyncing = syncStatus is SyncStatus.Syncing
    val isPaused = syncStatus is SyncStatus.Paused
    val progress = when (syncStatus) {
        is SyncStatus.Syncing -> if (syncStatus.totalCount > 0) (syncStatus.downloadedCount.toFloat() / syncStatus.totalCount).coerceIn(0f, 1f) else null
        is SyncStatus.Paused -> if (syncStatus.totalCount > 0) (syncStatus.downloadedCount.toFloat() / syncStatus.totalCount).coerceIn(0f, 1f) else null
        else -> null
    }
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
                        text = "STUDY LIBRARY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = examLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Prepare for $examLabel",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                val statusDescription = when (syncStatus) {
                    is SyncStatus.Checking -> syncStatus.message
                    is SyncStatus.Syncing -> syncStatus.message
                    is SyncStatus.Paused -> "Download paused (${syncStatus.downloadedCount}/${syncStatus.totalCount}). Tap Continue or pick individual subjects."
                    is SyncStatus.UpdateAvailable -> "${syncStatus.totalCount} PYQs & MedMCQ questions ready to download all at once or per subject."
                    is SyncStatus.Error -> syncStatus.message
                    else -> "Download the full QBank or pick individual subjects to start practicing right away."
                }
                Text(
                    text = statusDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                )
            }

            if (isChecking || (isSyncing && progress == null)) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
                )
            } else if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenManager,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_choose_subjects_button")
                ) {
                    Text("Subjects")
                }

                when {
                    isSyncing -> {
                        Button(
                            onClick = onPause,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_hero_pause_button")
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pause")
                        }
                    }
                    isPaused -> {
                        Button(
                            onClick = onContinue,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_hero_continue_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Continue")
                        }
                    }
                    else -> {
                        Button(
                            onClick = if (syncStatus is SyncStatus.UpdateAvailable) onOpenManager else onRefresh,
                            enabled = !isChecking,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_load_questions_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when {
                                    isChecking -> "Checking..."
                                    syncStatus is SyncStatus.Error -> "Retry"
                                    else -> "Download QBank"
                                }
                            )
                        }
                    }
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
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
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
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mini IBQ preview strip vertically centered in matching 40dp header row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_ibq_xray),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Image(
                        painter = painterResource(R.drawable.img_ibq_ecg),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Image(
                        painter = painterResource(R.drawable.img_ibq_pathology),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(26.dp)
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
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
    hasDownloadedQuestions: Boolean,
    searchResults: List<Question>,
    onSearchQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSelectQuestion: (Question) -> Unit,
    onSyncNow: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        onSearchQueryChange("")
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
                        onValueChange = {
                            query = it
                            onSearchQueryChange(it)
                        },
                        placeholder = { Text("Search questions, topics, or subjects...") },
                        singleLine = true,
                        shape = CircleShape,
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        query = ""
                                        onSearchQueryChange("")
                                    }
                                ) {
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
                if (searchResults.isEmpty()) {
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
                                text = if (!hasDownloadedQuestions) "No questions available yet" else "No matching questions found",
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (!hasDownloadedQuestions) {
                                FilledTonalButton(onClick = onSyncNow) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Check for Updates")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(searchResults, key = { it.id }) { q ->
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
                                                text = if (q.year > 0) "${q.exam.displayName} ${q.year}" else q.exam.displayName,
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
