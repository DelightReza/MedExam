package com.medexam.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.medexam.app.data.local.BookmarkFolderEntity
import com.medexam.app.data.seed.MedicalSubjectsData
import com.medexam.app.domain.*
import com.medexam.app.ui.components.ClinicalMediaCard
import com.medexam.app.ui.components.RadiologyLightboxDialog
import com.medexam.app.ui.components.formatTimerMmSs
import com.medexam.app.ui.theme.LocalMedExamColors
import com.medexam.app.ui.theme.clinicalVignetteTextStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun QuestionSolverScreen(
    session: ActiveSessionState,
    fontSizeScale: FontSizeScale,
    isExpandedScreen: Boolean,
    isBookmarked: Boolean,
    bookmarkFolders: List<BookmarkFolderEntity>,
    questionFolderIds: Set<String>,
    relatedPytCount: Int,
    onCloseOrPause: () -> Unit,
    onSelectFontSize: (FontSizeScale) -> Unit,
    onQuickToggleBookmark: (String) -> Unit,
    onToggleBookmarkInFolder: (String, String) -> Unit,
    onCycleDarkAmoled: () -> Unit,
    onSelectSbaOption: (Int) -> Unit,
    onToggleMtfStatement: (Int, Boolean) -> Unit,
    onToggleStrikeOut: (Int) -> Unit,
    onToggleGuessed: () -> Unit,
    onToggleMarkForReview: () -> Unit,
    onClearResponse: () -> Unit,
    onApplyHighlight: (Int, HighlightColor?) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onNavigateToIndex: (Int) -> Unit,
    onSubmitSectionOrPaper: () -> Unit,
    onJumpToPytTopic: (String, String) -> Unit,
    onAddToFlashcards: (Question) -> Unit,
    onTagMistakeReason: (String, MistakeReason) -> Unit,
    onReportError: (String) -> Unit
) {
    val qState = session.questions.getOrNull(session.currentIndex) ?: return
    val question = qState.question
    val semantic = LocalMedExamColors.current

    var showFontPopover by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showPaletteSheet by remember { mutableStateOf(false) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var showLightbox by remember { mutableStateOf(false) }
    var activeHighlightSentence by remember(question.id) { mutableStateOf<Int?>(null) }

    BackHandler { onCloseOrPause() }

    val sectionProgress = ((session.currentIndex + 1).toFloat() / session.questions.size.coerceAtLeast(1)).coerceIn(0f, 1f)
    val isLastQuestion = session.currentIndex == session.questions.lastIndex
    val isLastInCbtSection = session.mode == SessionMode.CBT_TIMED &&
        !session.isReviewMode &&
        (isLastQuestion || session.questions[session.currentIndex + 1].sectionIndex != session.currentSectionIndex)
    val timerUrgent = session.mode == SessionMode.CBT_TIMED && session.sectionSecondsRemaining in 1..119

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onCloseOrPause,
                            modifier = Modifier.testTag("solver_close_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close or pause session")
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Q ${session.currentIndex + 1} / ${session.questions.size}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (timerUrgent) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = if (timerUrgent) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.onSecondaryContainer
                            ) {
                                val secChar = ('A' + session.currentSectionIndex)
                                val pillText = when {
                                    session.isReviewMode -> "Review"
                                    session.mode == SessionMode.CBT_TIMED -> "Sec $secChar · ${formatTimerMmSs(session.sectionSecondsRemaining)}"
                                    else -> formatTimerMmSs(qState.timeSpentSec)
                                }
                                Text(
                                    text = pillText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    },
                    actions = {
                        // Font Size Popover Trigger
                        Box {
                            IconButton(
                                onClick = { showFontPopover = !showFontPopover },
                                modifier = Modifier.testTag("solver_font_button")
                            ) {
                                Icon(Icons.Rounded.FormatSize, contentDescription = "Adjust vignette reading font size")
                            }
                            DropdownMenu(
                                expanded = showFontPopover,
                                onDismissRequest = { showFontPopover = false }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .width(220.dp)
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Reading Size: ${fontSizeScale.label}", style = MaterialTheme.typography.labelLarge)
                                    Slider(
                                        value = fontSizeScale.ordinal.toFloat(),
                                        onValueChange = { idx ->
                                            val scale = FontSizeScale.entries[idx.toInt().coerceIn(0, 3)]
                                            onSelectFontSize(scale)
                                        },
                                        valueRange = 0f..3f,
                                        steps = 2
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        FontSizeScale.entries.forEach {
                                            Text(it.label, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }

                        // Bookmark Icon Toggle (Tap toggles, Long-press opens folder picker)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = { onQuickToggleBookmark(question.id) },
                                    onLongClick = { showFolderPicker = true }
                                )
                                .testTag("solver_bookmark_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Toggle bookmark (long press for folders)",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Palette Grid Icon Button
                        if (!isExpandedScreen) {
                            IconButton(
                                onClick = { showPaletteSheet = true },
                                modifier = Modifier.testTag("solver_palette_button")
                            ) {
                                Icon(Icons.Rounded.GridView, contentDescription = "Open question palette")
                            }
                        }

                        // Overflow Menu
                        Box {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More session options")
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Choose Bookmark Folder") },
                                    leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showFolderPicker = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Toggle Dark / AMOLED") },
                                    leadingIcon = { Icon(Icons.Rounded.DarkMode, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onCycleDarkAmoled()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Report Error") },
                                    leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onReportError(question.id)
                                    }
                                )
                            }
                        }
                    }
                )
                LinearProgressIndicator(
                    progress = { sectionProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedIconButton(
                            onClick = onPrevious,
                            enabled = session.currentIndex > 0,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("solver_prev_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous question")
                        }

                        FilledIconToggleButton(
                            checked = qState.isMarkedForReview,
                            onCheckedChange = { onToggleMarkForReview() },
                            colors = IconButtonDefaults.filledIconToggleButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                checkedContainerColor = semantic.markedContainer,
                                checkedContentColor = semantic.onMarkedContainer
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("solver_mark_review_button")
                        ) {
                            Icon(
                                imageVector = if (qState.isMarkedForReview) Icons.Rounded.Flag else Icons.Rounded.OutlinedFlag,
                                contentDescription = "Mark for review"
                            )
                        }

                        if (!session.isReviewMode && !(session.mode == SessionMode.PRACTICE && qState.isRevealed)) {
                            TextButton(
                                onClick = onClearResponse,
                                modifier = Modifier.testTag("solver_clear_button")
                            ) {
                                Text("Clear")
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (isLastQuestion || isLastInCbtSection) {
                                if (session.isReviewMode) {
                                    onCloseOrPause()
                                } else {
                                    showSubmitConfirm = true
                                }
                            } else {
                                onNext()
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("solver_primary_next_button")
                    ) {
                        val label = when {
                            session.isReviewMode && isLastQuestion -> "Done Review"
                            isLastQuestion -> "Submit Paper"
                            isLastInCbtSection -> "Submit Section"
                            else -> "Next"
                        }
                        Text(label)
                        if (!isLastQuestion && !isLastInCbtSection) {
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Primary Pane: Question Stem, Media, Options & (on compact) Explanation
            LazyColumn(
                modifier = Modifier
                    .weight(if (isExpandedScreen) 0.62f else 1f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Metadata Chip Row
                item {
                    val subjectName = MedicalSubjectsData.subjectById[question.subjectId]?.shortName ?: question.subjectId
                    val sourceBadge = when {
                        question.highYieldTags.any { it.equals("#PYQ", ignoreCase = true) } -> "PYQ"
                        question.highYieldTags.any { it.equals("#QBank", ignoreCase = true) } -> "QBank"
                        else -> null
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val examPillText = if (question.year > 0) "${question.exam.displayName} ${question.year}" else question.exam.displayName
                        MetadataPill(examPillText, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        if (sourceBadge != null) {
                            MetadataPill(sourceBadge, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        question.repeatTags.take(1).forEach { rep ->
                            MetadataPill(rep, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        MetadataPill(subjectName, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        MetadataPill("● ${question.difficulty.label}", MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Highlightable Clinical Vignette Stem
                item {
                    HighlightableClinicalVignette(
                        stem = question.stem,
                        fontSizeScale = fontSizeScale,
                        highlights = qState.sentenceHighlights,
                        activeSentenceIndex = activeHighlightSentence,
                        onSelectSentence = { idx ->
                            activeHighlightSentence = if (activeHighlightSentence == idx) null else idx
                        },
                        onApplyColor = { idx, color ->
                            onApplyHighlight(idx, color)
                            activeHighlightSentence = null
                        }
                    )
                }

                // Optional IBQ Media Container
                question.media?.let { media ->
                    item {
                        ClinicalMediaCard(
                            media = media,
                            onZoomClick = { showLightbox = true }
                        )
                    }
                }

                // Answer Options (SBA or INI-CET MTF)
                item {
                    if (question.format == QuestionFormat.MULTIPLE_TRUE_FALSE) {
                        MtfOptionsSection(
                            qState = qState,
                            onToggleStatement = onToggleMtfStatement
                        )
                    } else {
                        SbaOptionsSection(
                            qState = qState,
                            onSelectOption = onSelectSbaOption,
                            onToggleStrikeOut = onToggleStrikeOut
                        )
                    }
                }

                // "I Guessed This" Toggle Chip
                item {
                    FilterChip(
                        selected = qState.isGuessed,
                        onClick = onToggleGuessed,
                        label = { Text("I Guessed This") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.PsychologyAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = semantic.guessedContainer,
                            selectedLabelColor = semantic.onGuessedContainer,
                            selectedLeadingIconColor = semantic.onGuessedContainer
                        ),
                        modifier = Modifier.testTag("guessed_toggle_chip")
                    )
                }

                // On Compact screens, show Explanation & Pearls seamlessly below options once revealed
                if (!isExpandedScreen && qState.isRevealed) {
                    item {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        ExplanationPearlView(
                            qState = qState,
                            exam = session.exam,
                            relatedPytCount = relatedPytCount,
                            onJumpToPytTopic = onJumpToPytTopic,
                            onAddToFlashcards = onAddToFlashcards,
                            onTagMistakeReason = onTagMistakeReason,
                            onReportError = onReportError
                        )
                    }
                }
            }

            // Canonical Supporting Pane on Tablets/Expanded screens
            if (isExpandedScreen) {
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LazyColumn(
                    modifier = Modifier
                        .weight(0.38f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (qState.isRevealed) {
                        item {
                            ExplanationPearlView(
                                qState = qState,
                                exam = session.exam,
                                relatedPytCount = relatedPytCount,
                                onJumpToPytTopic = onJumpToPytTopic,
                                onAddToFlashcards = onAddToFlashcards,
                                onTagMistakeReason = onTagMistakeReason,
                                onReportError = onReportError
                            )
                        }
                    } else {
                        item {
                            QuestionPaletteContent(
                                session = session,
                                onTileClick = onNavigateToIndex,
                                onSubmitClick = { showSubmitConfirm = true }
                            )
                        }
                    }
                }
            }
        }
    }

    // Mobile Question Palette Modal Bottom Sheet
    if (showPaletteSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPaletteSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                QuestionPaletteContent(
                    session = session,
                    onTileClick = { idx ->
                        showPaletteSheet = false
                        onNavigateToIndex(idx)
                    },
                    onSubmitClick = {
                        showPaletteSheet = false
                        showSubmitConfirm = true
                    }
                )
            }
        }
    }

    // Bookmark Folder Picker Dialog (triggered on long-press or menu)
    if (showFolderPicker) {
        AlertDialog(
            onDismissRequest = { showFolderPicker = false },
            title = { Text("Save to Bookmark Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    bookmarkFolders.forEach { folder ->
                        val checked = folder.folderId in questionFolderIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleBookmarkInFolder(question.id, folder.folderId) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleBookmarkInFolder(question.id, folder.folderId) }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(folder.name, style = MaterialTheme.typography.titleSmall)
                                Text(folder.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFolderPicker = false }) { Text("Done") }
            }
        )
    }

    // Submit Confirmation Dialog
    if (showSubmitConfirm) {
        val answered = session.questions.count { it.isAnswered }
        val unattempted = session.questions.size - answered
        val marked = session.questions.count { it.isMarkedForReview }
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            icon = { Icon(Icons.Rounded.TaskAlt, contentDescription = null) },
            title = { Text(if (isLastInCbtSection && !isLastQuestion) "Submit Current Section?" else "Submit Test?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Answered: $answered / ${session.questions.size}")
                    Text("Unattempted: $unattempted")
                    Text("Marked for Review: $marked")
                    if (isLastInCbtSection && !isLastQuestion) {
                        Text(
                            "Once submitted, Section ${('A' + session.currentSectionIndex)} will lock and Section ${('A' + session.currentSectionIndex + 1)} will unlock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitConfirm = false
                        onSubmitSectionOrPaper()
                    },
                    modifier = Modifier.testTag("confirm_submit_test_button")
                ) {
                    Text("Confirm Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("Cancel") }
            }
        )
    }

    // Full-screen Radiology Lightbox
    if (showLightbox && question.media != null) {
        RadiologyLightboxDialog(
            media = question.media,
            onDismiss = { showLightbox = false }
        )
    }
}

@Composable
private fun MetadataPill(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun HighlightableClinicalVignette(
    stem: String,
    fontSizeScale: FontSizeScale,
    highlights: Map<Int, HighlightColor>,
    activeSentenceIndex: Int?,
    onSelectSentence: (Int) -> Unit,
    onApplyColor: (Int, HighlightColor?) -> Unit
) {
    val semantic = LocalMedExamColors.current
    val sentences = remember(stem) {
        stem.split(Regex("(?<=[.?])\\s+")).filter { it.isNotBlank() }
    }
    val textStyle = clinicalVignetteTextStyle(fontSizeScale.multiplier)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Floating Pill Highlighter Toolbar when a sentence is tapped
        AnimatedVisibility(visible = activeSentenceIndex != null) {
            activeSentenceIndex?.let { idx ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    tonalElevation = 4.dp,
                    modifier = Modifier.testTag("highlighter_pill_toolbar")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Highlight:", style = MaterialTheme.typography.labelSmall)
                        HighlightDot(semantic.highlightYellow, "Highlight yellow") { onApplyColor(idx, HighlightColor.YELLOW) }
                        HighlightDot(semantic.highlightGreen, "Highlight green") { onApplyColor(idx, HighlightColor.GREEN) }
                        HighlightDot(semantic.highlightPink, "Highlight pink") { onApplyColor(idx, HighlightColor.PINK) }
                        TextButton(
                            onClick = { onApplyColor(idx, null) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            sentences.forEachIndexed { idx, sentence ->
                val hl = highlights[idx]
                val bg = when (hl) {
                    HighlightColor.YELLOW -> semantic.highlightYellow
                    HighlightColor.GREEN -> semantic.highlightGreen
                    HighlightColor.PINK -> semantic.highlightPink
                    null -> if (activeSentenceIndex == idx) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent
                }
                Text(
                    text = sentence,
                    style = textStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(bg)
                        .clickable { onSelectSentence(idx) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
        Text(
            text = "Tip: Tap any sentence to highlight key clinical clues",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
        )
    }
}

@Composable
private fun HighlightDot(color: Color, cd: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun SbaOptionsSection(
    qState: SessionQuestionState,
    onSelectOption: (Int) -> Unit,
    onToggleStrikeOut: (Int) -> Unit
) {
    val question = qState.question
    val semantic = LocalMedExamColors.current
    val letters = listOf("A", "B", "C", "D")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        question.options.forEachIndexed { idx, optionText ->
            val isSelected = qState.selectedOptionIndex == idx
            val isCorrectOption = idx == question.correctOptionIndex
            val isStruck = idx in qState.struckOutOptions && !qState.isRevealed

            val containerColor = when {
                qState.isRevealed && isCorrectOption -> semantic.correctContainer
                qState.isRevealed && isSelected && !isCorrectOption -> MaterialTheme.colorScheme.errorContainer
                isSelected -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            }
            val borderColor = when {
                qState.isRevealed && isCorrectOption -> semantic.correct
                qState.isRevealed && isSelected && !isCorrectOption -> MaterialTheme.colorScheme.error
                isSelected -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            val strokeWidth = if (isSelected || (qState.isRevealed && isCorrectOption)) 2.dp else 1.dp

            Surface(
                onClick = { onSelectOption(idx) },
                shape = RoundedCornerShape(12.dp),
                color = containerColor,
                border = BorderStroke(strokeWidth, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isStruck) 0.38f else 1f)
                    .pointerInput(idx, qState.isRevealed) {
                        var accumulated = 0f
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (accumulated < -70f) onToggleStrikeOut(idx)
                                accumulated = 0f
                            },
                            onHorizontalDrag = { _, dragAmount -> accumulated += dragAmount }
                        )
                    }
                    .testTag("option_card_${letters.getOrElse(idx) { idx.toString() }}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letters.getOrElse(idx) { "${idx + 1}" },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                textDecoration = if (isStruck) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        val hasPeerStats = question.peerDistribution.size == question.options.size &&
                            question.peerDistribution.sum() > 0

                        if (!qState.isRevealed) {
                            IconButton(
                                onClick = { onToggleStrikeOut(idx) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("strike_option_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.StrikethroughS,
                                    contentDescription = "Strike through option",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else if (hasPeerStats) {
                            val pct = question.peerDistribution.getOrElse(idx) { 0 }
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (isCorrectOption) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Correct option",
                                tint = semantic.correct,
                                modifier = Modifier.size(20.dp)
                            )
                        } else if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Cancel,
                                contentDescription = "Incorrect selection",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Embedded Peer Option Distribution Bar when real peer statistics are available
                    val hasPeerStats = question.peerDistribution.size == question.options.size &&
                        question.peerDistribution.sum() > 0
                    if (qState.isRevealed && hasPeerStats) {
                        val pct = question.peerDistribution.getOrElse(idx) { 0 }
                        LinearProgressIndicator(
                            progress = { (pct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = if (isCorrectOption) semantic.correct else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MtfOptionsSection(
    qState: SessionQuestionState,
    onToggleStatement: (Int, Boolean) -> Unit
) {
    val semantic = LocalMedExamColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        qState.question.mtfStatements.forEachIndexed { idx, stmt ->
            val selected = qState.mtfSelections[idx]
            val isCorrect = selected != null && selected == stmt.isTrue
            val cardColor = when {
                qState.isRevealed && isCorrect -> semantic.correctContainer
                qState.isRevealed && selected != null && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cardColor,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${idx + 1}. ${stmt.statement}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SingleChoiceSegmentedButtonRow {
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                selected = selected == true,
                                onClick = { onToggleStatement(idx, true) },
                                modifier = Modifier.testTag("mtf_${idx}_true")
                            ) {
                                Text("True", style = MaterialTheme.typography.labelMedium)
                            }
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                selected = selected == false,
                                onClick = { onToggleStatement(idx, false) },
                                modifier = Modifier.testTag("mtf_${idx}_false")
                            ) {
                                Text("False", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (qState.isRevealed) {
                            Text(
                                text = "Ans: ${if (stmt.isTrue) "TRUE" else "FALSE"}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionPaletteContent(
    session: ActiveSessionState,
    onTileClick: (Int) -> Unit,
    onSubmitClick: () -> Unit
) {
    val semantic = LocalMedExamColors.current
    val answered = session.questions.count { it.isAnswered && !it.isMarkedForReview }
    val notAnswered = session.questions.count { it.visited && !it.isAnswered && !it.isMarkedForReview }
    val marked = session.questions.count { it.isMarkedForReview && !it.isAnswered }
    val ansMarked = session.questions.count { it.isMarkedForReview && it.isAnswered }
    val notVisited = session.questions.count { !it.visited }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Question Palette", style = MaterialTheme.typography.titleLarge)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PaletteLegendChip("Answered ($answered)", semantic.correctContainer, semantic.onCorrectContainer)
            PaletteLegendChip("Unanswered ($notAnswered)", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
            PaletteLegendChip("Marked ($marked)", semantic.markedContainer, semantic.onMarkedContainer)
            PaletteLegendChip("Ans+Marked ($ansMarked)", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
            PaletteLegendChip("Not Visited ($notVisited)", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 300.dp)
        ) {
            itemsIndexed(session.questions) { idx, qState ->
                val isLocked = session.mode == SessionMode.CBT_TIMED &&
                    !session.isReviewMode &&
                    (qState.sectionIndex in session.lockedSections || qState.sectionIndex != session.currentSectionIndex)
                val isCurrent = idx == session.currentIndex

                val (bg, fg) = when {
                    isLocked -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.outline
                    qState.isMarkedForReview && qState.isAnswered -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                    qState.isMarkedForReview -> semantic.markedContainer to semantic.onMarkedContainer
                    qState.isAnswered -> semantic.correctContainer to semantic.onCorrectContainer
                    qState.visited -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerLow to MaterialTheme.colorScheme.onSurfaceVariant
                }

                Surface(
                    onClick = { onTileClick(idx) },
                    shape = RoundedCornerShape(10.dp),
                    color = bg,
                    border = if (isCurrent) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("palette_tile_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isLocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Locked CBT section",
                                tint = fg,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = fg
                            )
                        }
                    }
                }
            }
        }

        if (!session.isReviewMode) {
            FilledTonalButton(
                onClick = onSubmitClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("palette_submit_test_button")
            ) {
                Text("Submit Test")
            }
        }
    }
}

@Composable
private fun PaletteLegendChip(label: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
