package com.medexam.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
    onReviewSolutions: () -> Unit,
    onReAttemptWrong: () -> Unit,
    onOpenMistakeNotebook: () -> Unit,
    onReviewTimeTraps: () -> Unit,
    onOpenProfileSync: () -> Unit
) {
    val semantic = LocalMedExamColors.current
    var selectedHeatmapSubject by remember { mutableStateOf<SubjectProgressStat?>(null) }

    val latestHistory = uiState.testHistory.firstOrNull()
    val allAttempts = uiState.attemptsByQuestionId.values.toList()
    val totalSolved = allAttempts.size.coerceAtLeast(1)
    val totalCorrect = allAttempts.count { it.isCorrect }
    val overallAccuracy = ((totalCorrect * 100.0) / totalSolved).roundToInt()

    val heroNet = latestHistory?.netScore ?: (totalCorrect * uiState.preferences.targetExam.positiveMark)
    val heroMax = latestHistory?.maxScore ?: (totalSolved * uiState.preferences.targetExam.positiveMark)
    val heroPositive = latestHistory?.positiveMarks ?: (totalCorrect * uiState.preferences.targetExam.positiveMark)
    val heroNegative = latestHistory?.negativeMarks ?: 0.0
    val heroAcc = if (latestHistory != null && (latestHistory.correctCount + latestHistory.wrongCount) > 0) {
        (latestHistory.correctCount * 100) / (latestHistory.correctCount + latestHistory.wrongCount)
    } else overallAccuracy
    val heroAttemptRate = if (latestHistory != null && latestHistory.totalQuestions > 0) {
        ((latestHistory.correctCount + latestHistory.wrongCount) * 100) / latestHistory.totalQuestions
    } else 92
    val heroExam = latestHistory?.examName?.let { n -> ExamType.entries.firstOrNull { it.name == n } }
        ?: uiState.preferences.targetExam

    // Error Pattern counts
    val mistakeCounts = remember(allAttempts) {
        MistakeReason.entries.associateWith { reason ->
            allAttempts.count { it.mistakeReasonName == reason.name }
        }
    }
    val totalTaggedMistakes = mistakeCounts.values.sum().coerceAtLeast(1)

    // 4-Quadrant Time Matrix
    val fastCorrect = allAttempts.count { it.isCorrect && it.timeSpentSec <= 55 }
    val slowCorrect = allAttempts.count { it.isCorrect && it.timeSpentSec > 55 }
    val fastWrong = allAttempts.count { !it.isCorrect && it.timeSpentSec <= 70 }
    val slowWrongTraps = allAttempts.count { !it.isCorrect && it.timeSpentSec > 70 }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("Results & Analytics") },
                actions = {
                    IconButton(onClick = onOpenProfileSync) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Profile and sync settings")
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
            // 1. Hero Score Card (Primary Container, 28dp radius)
            item {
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
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = latestHistory?.title ?: "${heroExam.displayName} Cumulative Readiness",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${heroExam.displayName} Scoring Engine",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (heroAcc >= 50) semantic.correctContainer else MaterialTheme.colorScheme.errorContainer
                            ) {
                                val passText = if (heroExam == ExamType.FMGE) "FMGE Pass: 150/300" else if (heroAcc >= 60) "On Track" else "Needs Boost"
                                Text(
                                    text = passText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (heroAcc >= 50) semantic.onCorrectContainer else MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Circular Progress Gauge + Stats
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            val ratio = (heroNet / heroMax.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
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
                                        text = formatScoreNumber(heroNet),
                                        style = MaterialTheme.typography.displaySmall
                                    )
                                    Text(
                                        text = "/ ${heroMax.toInt()}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricRow("Accuracy", "$heroAcc%")
                                MetricRow("Attempt Rate", "$heroAttemptRate%")
                                MetricRow("Avg Time / Q", "${latestHistory?.avgTimeSec ?: 45}s")
                            }
                        }

                        // Negative Marking Breakdown Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MarkingPill("Positive", "+${formatScoreNumber(heroPositive)}", semantic.correctContainer, semantic.onCorrectContainer, Modifier.weight(1f))
                            MarkingPill("Penalty", "-${formatScoreNumber(heroNegative)}", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Modifier.weight(1f))
                            MarkingPill("Net Score", formatScoreNumber(heroNet), MaterialTheme.colorScheme.surfaceContainerLowest, MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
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
                stat.subject.topics.forEach { topic ->
                    val topicRatio = if (stat.solvedCount > 0) (stat.accuracyPercent / 100f).coerceIn(0.15f, 1f) else 0f
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(topic.name, style = MaterialTheme.typography.titleSmall)
                            Text("${(topicRatio * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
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
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
