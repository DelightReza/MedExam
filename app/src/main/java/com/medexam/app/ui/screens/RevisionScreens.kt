package com.medexam.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.medexam.app.data.local.BookmarkFolderEntity
import com.medexam.app.data.local.FlashcardEntity
import com.medexam.app.data.seed.MedicalSubjectsData
import com.medexam.app.domain.*
import com.medexam.app.ui.components.ClinicalMediaContent
import com.medexam.app.ui.theme.LocalMedExamColors
import com.medexam.app.ui.viewmodel.MedExamUiState

// =========================================================================
// 1. MISTAKE NOTEBOOK (2-Step Mastery Zero-State Screen)
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MistakeNotebookScreen(
    uiState: MedExamUiState,
    onBack: () -> Unit,
    onClearMistakesNow: () -> Unit,
    onSolveSingleMistake: (Question) -> Unit
) {
    val semantic = LocalMedExamColors.current
    val activeMistakes = remember(uiState.attemptsByQuestionId, uiState.questions) {
        val byId = uiState.questionById
        uiState.attemptsByQuestionId.values
            .filter { it.isMistakeActive }
            .mapNotNull { attempt ->
                byId[attempt.questionId]?.let { q -> q to attempt }
            }
    }
    val totalMistakes = (uiState.activeMistakeCount + uiState.clearedMistakeCount).coerceAtLeast(1)
    val clearedProgress = uiState.clearedMistakeCount.toFloat() / totalMistakes

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("Mistake Notebook") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (activeMistakes.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onClearMistakesNow,
                    icon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null) },
                    text = { Text("Clear Mistakes Now") },
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.testTag("clear_mistakes_fab")
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Cleared vs Active Progress Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("2-Step Mastery Clearance", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${uiState.clearedMistakeCount} cleared · ${uiState.activeMistakeCount} active",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { clearedProgress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = semantic.correct,
                            trackColor = MaterialTheme.colorScheme.errorContainer
                        )
                        Text(
                            text = "Answer any mistake correctly 2 times consecutively (● ●) to permanently clear it from your notebook.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (activeMistakes.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = semantic.correctContainer)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = semantic.onCorrectContainer, modifier = Modifier.size(48.dp))
                            Text("Zero Active Mistakes!", style = MaterialTheme.typography.headlineSmall, color = semantic.onCorrectContainer)
                            Text(
                                "Every tracked error has been mastered twice consecutively. Keep solving new PYQs to stay sharp.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantic.onCorrectContainer,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(activeMistakes, key = { it.first.id }) { (question, attempt) ->
                    val subj = MedicalSubjectsData.subjectById[question.subjectId]?.shortName ?: question.subjectId
                    Card(
                        onClick = { onSolveSingleMistake(question) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            if (question.year > 0) "$subj · ${question.exam.displayName} ${question.year}" else "$subj · ${question.exam.displayName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    attempt.mistakeReasonName?.let { reasonName ->
                                        val label = MistakeReason.entries.firstOrNull { it.name == reasonName }?.label ?: reasonName
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.errorContainer
                                        ) {
                                            Text(
                                                label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                // 2-Step Mastery Dots (● ○)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MasteryDot(filled = attempt.consecutiveCorrectAfterError >= 1, color = semantic.correct)
                                    MasteryDot(filled = attempt.consecutiveCorrectAfterError >= 2, color = semantic.correct)
                                }
                            }

                            Text(
                                text = question.stem,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MasteryDot(filled: Boolean, color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(if (filled) color else MaterialTheme.colorScheme.outlineVariant)
    )
}

// =========================================================================
// 2. IMAGE BANK SCREEN (Modality Filters + 2-Column Grid + Flip-to-Reveal)
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageBankScreen(
    imageBankItems: List<ImageBankItem>,
    onBack: () -> Unit,
    onQuizFilteredImages: (ImageModality?) -> Unit,
    onSyncFromGitHub: () -> Unit
) {
    var selectedModality by remember { mutableStateOf<ImageModality?>(null) }
    var activeFlipItem by remember { mutableStateOf<ImageBankItem?>(null) }

    val items = remember(selectedModality, imageBankItems) {
        imageBankItems.filter {
            selectedModality == null || it.modality == selectedModality
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("Image Bank") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = { onQuizFilteredImages(selectedModality) },
                        enabled = items.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("quiz_filtered_images_button")
                    ) {
                        Text("Quiz Filtered", style = MaterialTheme.typography.labelMedium)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedModality == null,
                        onClick = { selectedModality = null },
                        label = { Text("All (${imageBankItems.size})") }
                    )
                }
                items(ImageModality.entries) { mod ->
                    FilterChip(
                        selected = selectedModality == mod,
                        onClick = { selectedModality = if (selectedModality == mod) null else mod },
                        label = { Text(mod.label) }
                    )
                }
            }

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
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
                                imageVector = Icons.Rounded.Collections,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (imageBankItems.isEmpty()) "No Clinical Images Available Yet" else "No Images for this Modality",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Image-based clinical questions with tap-to-flip high-yield pearls will appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (imageBankItems.isEmpty()) {
                                Button(
                                    onClick = onSyncFromGitHub,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("ibq_refresh_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Check for Updates")
                                }
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items, key = { it.id }) { item ->
                        Card(
                            onClick = { activeFlipItem = item },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.testTag("image_bank_card_${item.id}")
                        ) {
                            Column {
                                ClinicalMediaContent(
                                    media = item.media,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(132.dp)
                                )
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = "${item.modality.label} · ${item.examTag}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "Tap to reveal diagnosis",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeFlipItem?.let { item ->
        ImageFlipRevealDialog(
            item = item,
            onDismiss = { activeFlipItem = null }
        )
    }
}

@Composable
private fun ImageFlipRevealDialog(
    item: ImageBankItem,
    onDismiss: () -> Unit
) {
    var isFlipped by remember(item.id) { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(400),
        label = "ibq_flip"
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 12f * density
                }
                .clickable { isFlipped = !isFlipped }
        ) {
            if (rotation <= 90f) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ClinicalMediaContent(
                        media = item.media,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${item.modality.label} · ${item.examTag}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tap card to flip & reveal diagnosis", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        TextButton(onClick = onDismiss) { Text("Close") }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .graphicsLayer { rotationY = 180f }
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "DIAGNOSIS & CLINICAL PEARL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(item.diagnosis, style = MaterialTheme.typography.headlineSmall)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = item.pearl,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { isFlipped = false }) { Text("View Image") }
                        Button(onClick = onDismiss) { Text("Got It") }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. SPACED REPETITION FLASHCARDS (SM-2 Algorithm + 3D Flip Card)
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpacedFlashcardsScreen(
    uiState: MedExamUiState,
    onBack: () -> Unit,
    onRateCard: (FlashcardEntity, SrsRating) -> Unit,
    onCreateCard: (String, String, String, String, String) -> Unit
) {
    val dueCards = uiState.dueFlashcards
    val totalDueAtStart = remember { dueCards.size.coerceAtLeast(1) }
    var reviewedCount by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val currentCard = dueCards.firstOrNull()
    var isFlipped by remember(currentCard?.cardId) { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(380),
        label = "flashcard_flip"
    )
    val semantic = LocalMedExamColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("Spaced Flashcards") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("add_flashcard_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Card")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$reviewedCount / ${reviewedCount + dueCards.size} Due Today",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "SM-2 Active · ${uiState.flashcards.size} total",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val progress = if (reviewedCount + dueCards.size == 0) 1f
                else reviewedCount.toFloat() / (reviewedCount + dueCards.size)
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                )
            }

            if (currentCard == null) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ElevatedCard(
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = semantic.correct, modifier = Modifier.size(56.dp))
                            Text("All Due Cards Reviewed!", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "Your SM-2 spaced repetition intervals are scheduled. Add custom cards or review from any QBank explanation.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // Centered 28dp Elevated Flashcard with tap-to-flip
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    ElevatedCard(
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 320.dp, max = 440.dp)
                            .graphicsLayer {
                                rotationY = rotation
                                cameraDistance = 14f * density
                            }
                            .clickable { isFlipped = !isFlipped }
                            .testTag("flashcard_flip_card")
                    ) {
                        if (rotation <= 90f) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            currentCard.topic,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        currentCard.examTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Text(
                                    text = currentCard.front,
                                    style = MaterialTheme.typography.headlineSmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Tap anywhere to flip & reveal pearl",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { rotationY = 180f }
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "ANSWER & HIGH-YIELD PEARL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = currentCard.back,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = currentCard.pearl,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                                Text(
                                    text = "Rate recall below to schedule next SM-2 interval",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Bottom 4-Action SM-2 Rating Dock
                val labels = remember(currentCard.cardId, currentCard.easeFactor, currentCard.intervalDays, currentCard.repetitions) {
                    SpacedRepetitionEngine.previewIntervalLabels(
                        currentCard.easeFactor,
                        currentCard.intervalDays,
                        currentCard.repetitions
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SrsActionButton(
                        title = "Again",
                        interval = labels[SrsRating.AGAIN] ?: "<1d",
                        bg = MaterialTheme.colorScheme.errorContainer,
                        fg = MaterialTheme.colorScheme.onErrorContainer,
                        onClick = {
                            reviewedCount++
                            isFlipped = false
                            onRateCard(currentCard, SrsRating.AGAIN)
                        },
                        modifier = Modifier.weight(1f).testTag("srs_again")
                    )
                    SrsActionButton(
                        title = "Hard",
                        interval = labels[SrsRating.HARD] ?: "2d",
                        bg = semantic.guessedContainer,
                        fg = semantic.onGuessedContainer,
                        onClick = {
                            reviewedCount++
                            isFlipped = false
                            onRateCard(currentCard, SrsRating.HARD)
                        },
                        modifier = Modifier.weight(1f).testTag("srs_hard")
                    )
                    SrsActionButton(
                        title = "Good",
                        interval = labels[SrsRating.GOOD] ?: "5d",
                        bg = MaterialTheme.colorScheme.primaryContainer,
                        fg = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = {
                            reviewedCount++
                            isFlipped = false
                            onRateCard(currentCard, SrsRating.GOOD)
                        },
                        modifier = Modifier.weight(1f).testTag("srs_good")
                    )
                    SrsActionButton(
                        title = "Easy",
                        interval = labels[SrsRating.EASY] ?: "12d",
                        bg = semantic.correctContainer,
                        fg = semantic.onCorrectContainer,
                        onClick = {
                            reviewedCount++
                            isFlipped = false
                            onRateCard(currentCard, SrsRating.EASY)
                        },
                        modifier = Modifier.weight(1f).testTag("srs_easy")
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        var front by remember { mutableStateOf("") }
        var back by remember { mutableStateOf("") }
        var topic by remember { mutableStateOf("") }
        var pearl by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create SM-2 Flashcard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true)
                    OutlinedTextField(value = front, onValueChange = { front = it }, label = { Text("Front Question / Cue") }, minLines = 2)
                    OutlinedTextField(value = back, onValueChange = { back = it }, label = { Text("Back Answer") }, minLines = 2)
                    OutlinedTextField(value = pearl, onValueChange = { pearl = it }, label = { Text("High-Yield Pearl (Optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = front.isNotBlank() && back.isNotBlank(),
                    onClick = {
                        onCreateCard("medicine", topic, front, back, pearl)
                        showCreateDialog = false
                    }
                ) { Text("Save Card") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SrsActionButton(
    title: String,
    interval: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        contentColor = fg,
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(interval, style = MaterialTheme.typography.labelSmall)
        }
    }
}

// =========================================================================
// 4. BOOKMARKS MANAGER SCREEN (Custom Folder Grid + Quiz Folder)
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksManagerScreen(
    uiState: MedExamUiState,
    onBack: () -> Unit,
    onQuizFolder: (BookmarkFolderEntity) -> Unit,
    onCreateFolder: (String, String) -> Unit
) {
    var showCreateFolderDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("Bookmarks") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateFolderDialog = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.testTag("create_bookmark_folder_fab")
            ) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Create bookmark folder")
            }
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 165.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            items(uiState.bookmarkFolders, key = { it.folderId }) { folder ->
                val count = uiState.bookmarkEntries.count { it.folderId == folder.folderId }
                val tintBg = when (folder.colorIndex % 3) {
                    0 -> MaterialTheme.colorScheme.primaryContainer
                    1 -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.secondaryContainer
                }
                val tintFg = when (folder.colorIndex % 3) {
                    0 -> MaterialTheme.colorScheme.onPrimaryContainer
                    1 -> MaterialTheme.colorScheme.onTertiaryContainer
                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    modifier = Modifier.fillMaxWidth()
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
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(tintBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.FolderSpecial, contentDescription = null, tint = tintFg, modifier = Modifier.size(22.dp))
                            }
                            Badge(containerColor = tintBg, contentColor = tintFg) {
                                Text("$count", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(folder.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                folder.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FilledTonalButton(
                            onClick = { onQuizFolder(folder) },
                            enabled = count > 0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_folder_${folder.folderId}")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Quiz Folder", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        var name by remember { mutableStateOf("") }
        var subtitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("New Bookmark Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Folder Name") }, placeholder = { Text("e.g., Cranial Nerve Pearls") }, singleLine = true)
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Description") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onCreateFolder(name, subtitle)
                        showCreateFolderDialog = false
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") }
            }
        )
    }
}
