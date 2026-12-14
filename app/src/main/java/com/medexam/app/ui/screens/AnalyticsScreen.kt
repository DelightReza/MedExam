package com.medexam.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.medexam.app.domain.ExamType
import com.medexam.app.domain.MistakeReason
import com.medexam.app.ui.components.formatScoreNumber
import com.medexam.app.ui.theme.LocalMedExamColors
import com.medexam.app.ui.viewmodel.MedExamUiState
import com.medexam.app.ui.viewmodel.SubjectProgressStat
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    uiState: MedExamUiState,
    onLoadSubjectTopics: (String) -> Unit,
    onReviewSolutions: () -> Unit,
    onReAttemptWrong: () -> Unit,
    onOpenMistakeNotebook: () -> Unit,
    onReviewTimeTraps: () -> Unit,
    onOpenProfileSync: () -> Unit
) {
    val semantic = LocalMedExamColors.current
    var selectedHeatmapSubject by remember { mutableStateOf<SubjectProgressStat?>(null) }

    LaunchedEffect(selectedHeatmapSubject?.subject?.id) {
        selectedHeatmapSubject?.let { onLoadSubjectTopics(it.subject.id) }
    }

    val targetExam = uiState.preferences.targetExam
    val allAttempts = remember(uiState.attemptsByQuestionId) {
        uiState.attemptsByQuestionId.values.toList()
    }
    val totalLibraryQuestions = uiState.totalDownloadedQuestions
    val totalSolved = allAttempts.size
    val totalCorrect = remember(allAttempts) { allAttempts.count { it.isCorrect } }
    val totalWrong = totalSolved - totalCorrect
    val overallAccuracy = if (totalSolved > 0) ((totalCorrect * 100.0) / totalSolved).roundToInt() else 0
    val syllabusCoveragePercent = if (totalLibraryQuestions > 0) {
        ((totalSolved * 100.0) / totalLibraryQuestions).roundToInt().coerceIn(0, 100)
    } else 0
    val avgTimeSec = if (totalSolved > 0) {
        allAttempts.sumOf { it.timeSpentSec } / totalSolved
    } else 0

    // Cumulative scoring across ALL solved questions using the selected Target Exam marking scheme
    val (totalPositive, totalNegative) = remember(allAttempts, uiState.attemptedMtfQuestionIds, targetExam) {
        var pos = 0.0
        var neg = 0.0
        allAttempts.forEach { attempt ->
            val isMtf = attempt.questionId in uiState.attemptedMtfQuestionIds
            if (attempt.isCorrect) {
                pos += targetExam.positiveMark
            } else {
                neg += if (isMtf) targetExam.negativeMtfPenalty else targetExam.negativeSbaPenalty
            }
        }
        pos to neg
    }
    val totalNet = totalPositive - totalNegative
    val totalMax = totalSolved * targetExam.positiveMark

    // Error Pattern counts across ALL attempts
    val mistakeCounts = remember(allAttempts) {
        MistakeReason.entries.associateWith { reason ->
            allAttempts.count { it.mistakeReasonName == reason.name }
        }
    }
    val totalTaggedMistakes = mistakeCounts.values.sum().coerceAtLeast(1)

    // 4-Quadrant Time Matrix across ALL attempts
    val fastCorrect = remember(allAttempts) { allAttempts.count { it.isCorrect && it.timeSpentSec <= 55 } }
    val slowCorrect = remember(allAttempts) { allAttempts.count { it.isCorrect && it.timeSpentSec > 55 } }
    val fastWrong = remember(allAttempts) { allAttempts.count { !it.isCorrect && it.timeSpentSec <= 70 } }
    val slowWrongTraps = remember(allAttempts) { allAttempts.count { !it.isCorrect && it.timeSpentSec > 70 } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("Performance Stats") },
                actions = {
                    IconButton(onClick = onOpenProfileSync) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Profile and settings")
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Total Cumulative Performance Hero Card
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analytics_total_hero_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Overall Performance",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${targetExam.displayName} Total Stats · $totalSolved / $totalLibraryQuestions Qs solved",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                            val badgeBg = when {
                                totalSolved == 0 -> MaterialTheme.colorScheme.surfaceContainerHighest
                                overallAccuracy >= 50 -> semantic.correctContainer
                                else -> MaterialTheme.colorScheme.errorContainer
                            }
                            val badgeFg = when {
                                totalSolved == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                                overallAccuracy >= 50 -> semantic.onCorrectContainer
                                else -> MaterialTheme.colorScheme.onErrorContainer
                            }
                            val passText = when {
                                totalSolved == 0 -> "Not Started"
                                targetExam == ExamType.FMGE -> if (overallAccuracy >= 50) "Pass Zone (≥50%)" else "Below 50%"
                                overallAccuracy >= 60 -> "On Track"
                                else -> "Needs Boost"
                            }
                            Surface(shape = CircleShape, color = badgeBg) {
                                Text(
                                    text = passText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeFg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Circular Progress Gauge + Cumulative Stats
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            val ratio = if (totalSolved > 0 && totalMax > 0.0) {
                                (totalNet / totalMax).toFloat().coerceIn(0f, 1f)
                            } else 0f
                            val primaryColor = MaterialTheme.colorScheme.primary
                            val trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(116.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 140f,
                                        sweepAngle = 260f,
                                        useCenter = false,
                                        style = stroke
                                    )
                                    drawArc(
                                        color = primaryColor,
                                        startAngle = 140f,
                                        sweepAngle = 260f * ratio,
                                        useCenter = false,
                                        style = stroke
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (totalSolved > 0) "$overallAccuracy%" else "0%",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Accuracy",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricRow("Total Solved", "$totalSolved / $totalLibraryQuestions")
                                MetricRow("Correct / Wrong", "$totalCorrect / $totalWrong")
                                MetricRow("Coverage", "$syllabusCoveragePercent%")
                                MetricRow("Avg Time / Q", if (totalSolved > 0) "${avgTimeSec}s" else "—")
                            }
                        }

                        // Cumulative Negative Marking Breakdown Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MarkingPill(
                                label = "Positive",
                                value = "+${formatScoreNumber(totalPositive)}",
                                bg = semantic.correctContainer,
                                fg = semantic.onCorrectContainer,
                                modifier = Modifier.weight(1f)
                            )
                            MarkingPill(
                                label = "Penalty",
                                value = "-${formatScoreNumber(totalNegative)}",
                                bg = MaterialTheme.colorScheme.errorContainer,
                                fg = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            MarkingPill(
                                label = "Total Net",
                                value = "${formatScoreNumber(totalNet)} / ${totalMax.toInt()}",
                                bg = MaterialTheme.colorScheme.surfaceContainerLowest,
                                fg = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Primary Action Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onReviewSolutions,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("analytics_review_solutions")
                    ) {
                        Text("Review", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onReAttemptWrong,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("analytics_reattempt_wrong")
                    ) {
                        Text("Re-Attempt", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onOpenMistakeNotebook,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("analytics_tag_errors")
                    ) {
                        Text("Tag Errors", maxLines = 1)
                    }
                }
            }

            // 3. Error Pattern Card (Horizontal Stacked Bar)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Error Pattern Breakdown", style = MaterialTheme.typography.titleMedium)

                        val barColors = listOf(
                            MaterialTheme.colorScheme.error,
                            semantic.guessed,
                            MaterialTheme.colorScheme.tertiary,
                            MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            MistakeReason.entries.forEachIndexed { idx, reason ->
                                val count = mistakeCounts[reason] ?: 0
                                if (count > 0) {
                                    Box(
                                        modifier = Modifier
                                            .weight(count.toFloat() / totalTaggedMistakes)
                                            .fillMaxHeight()
                                            .background(barColors[idx % barColors.size])
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MistakeReason.entries.forEachIndexed { idx, reason ->
                                val count = mistakeCounts[reason] ?: 0
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(barColors[idx % barColors.size])
                                    )
                                    Text(
                                        text = "${reason.label} ($count)",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. 19-Subject Accuracy Heatmap (Harmonized red <40%, amber 40-70%, green >70%)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("19-Subject Accuracy Heatmap", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Tap tile for topics",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val rows = uiState.subjectStats.chunked(4)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            rows.forEach { rowStats ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowStats.forEach { stat ->
                                        val (bg, fg) = when {
                                            stat.solvedCount == 0 -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
                                            stat.accuracyPercent < 40 -> semantic.heatmapLow to semantic.onHeatmapLow
                                            stat.accuracyPercent <= 70 -> semantic.heatmapMid to semantic.onHeatmapMid
                                            else -> semantic.heatmapHigh to semantic.onHeatmapHigh
                                        }
                                        Surface(
                                            onClick = { selectedHeatmapSubject = stat },
                                            shape = RoundedCornerShape(12.dp),
                                            color = bg,
                                            contentColor = fg,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(62.dp)
                                                .testTag("heatmap_tile_${stat.subject.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = stat.subject.shortName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (stat.solvedCount == 0) "—" else "${stat.accuracyPercent}%",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    repeat(4 - rowStats.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Time-Per-Question 4-Quadrant Matrix Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Time-Per-Question Matrix", style = MaterialTheme.typography.titleMedium)
                            TextButton(
                                onClick = onReviewTimeTraps,
                                modifier = Modifier.testTag("review_time_traps_button")
                            ) {
                                Text("Review Time Traps")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            QuadrantCard("Fast & Correct", "$fastCorrect Qs", "Optimal mastery", semantic.correctContainer, semantic.onCorrectContainer, Modifier.weight(1f))
                            QuadrantCard("Slow & Correct", "$slowCorrect Qs", "Build recall speed", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            QuadrantCard("Fast & Wrong", "$fastWrong Qs", "Silly / misread risk", semantic.guessedContainer, semantic.onGuessedContainer, Modifier.weight(1f))
                            QuadrantCard("Slow & Wrong (>70s)", "$slowWrongTraps Qs", "Exam Time Traps", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Modifier.weight(1f))
                        }
                    }
                }
            }

            // 6. Recent Completed Tests (Secondary breakdown)
            if (uiState.testHistory.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Recent Completed Tests", style = MaterialTheme.typography.titleMedium)
                            uiState.testHistory.take(5).forEachIndexed { idx, test ->
                                val answered = test.correctCount + test.wrongCount
                                val testAcc = if (answered > 0) ((test.correctCount * 100.0) / answered).roundToInt() else 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = test.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${test.correctCount} correct · ${test.wrongCount} wrong · ${test.unattemptedCount} skipped",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${formatScoreNumber(test.netScore)} / ${test.maxScore.toInt()}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "$testAcc% acc",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (idx < minOf(uiState.testHistory.size, 5) - 1) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Topic-level accuracy bottom sheet when tapping any Heatmap tile
    selectedHeatmapSubject?.let { stat ->
        ModalBottomSheet(
            onDismissRequest = { selectedHeatmapSubject = null },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(stat.subject.name, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${stat.solvedCount} / ${stat.totalQuestions} solved · ${stat.accuracyPercent}% overall accuracy",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val isLoadingTopics = stat.totalQuestions > 0 && uiState.selectedSubjectTopicsSubjectId != stat.subject.id
                val dynamicTopics = remember(stat.subject.id, uiState.selectedSubjectTopics, uiState.selectedSubjectTopicsSubjectId) {
                    if (uiState.selectedSubjectTopicsSubjectId == stat.subject.id) {
                        uiState.selectedSubjectTopics
                    } else {
                        emptyList()
                    }
                }
                if (isLoadingTopics) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(dynamicTopics, key = { it.topicId }) { topic ->
                            val topicRatio = if (topic.solvedCount > 0) {
                                (topic.accuracyPercent / 100f).coerceIn(0f, 1f)
                            } else 0f
                            val topicSummary = if (topic.solvedCount == 0) {
                                "0/${topic.totalQuestions} solved"
                            } else {
                                "${topic.accuracyPercent}% (${topic.solvedCount}/${topic.totalQuestions})"
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = topic.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = topicSummary,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { topicRatio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MarkingPill(label: String, value: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = bg, contentColor = fg, modifier = modifier) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun QuadrantCard(
    title: String,
    count: String,
    subtitle: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(shape = RoundedCornerShape(14.dp), color = bg, contentColor = fg, modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Text(count, style = MaterialTheme.typography.titleLarge)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Start)
        }
    }
}
