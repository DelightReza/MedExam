package com.medexam.app.presentation.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medexam.app.domain.model.ExamType
import com.medexam.app.domain.model.PracticeMode
import com.medexam.app.domain.model.SubjectCategory
import com.medexam.app.ui.theme.MedExamTheme
import kotlinx.coroutines.flow.collectAsStateWithLifecycle

@Composable
fun HomeScreenContent(
    viewModel: HomeViewModel,
    onNavigate: (String) -> Unit
) {
    val uiState by viewModel.homeUiState.collectAsStateWithLifecycle()
    val scaffoldPadding = androidx.compose.material3.WindowInsets.scaffoldPadding()

    androidx.compose.material3.Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("MedExam", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MedExamTheme.colorScheme.surfaceContainer
                )
            )
        },
        content = { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(scaffoldPadding)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Exam Selector
                    item {
                        ExamSelectorCard(
                            selectedExam = uiState.selectedExam,
                            onExamSelected = { exam ->
                                viewModel.onExamSelected(exam)
                            }
                        )
                    }

                    // Quick Stats
                    uiState.userProgress?.let { progress ->
                        item {
                            QuickStatsCard(progress = progress)
                        }
                    }

                    // Practice Modes
                    item {
                        SectionHeader(title = "Practice Modes")
                    }
                    items(PracticeMode.values()) { mode ->
                        item {
                            PracticeModeCard(
                                mode = mode,
                                onClick = {
                                    onNavigate("practice?mode=${mode.id}")
                                }
                            )
                        }
                    }

                    // Subjects
                    item {
                        SectionHeader(title = "Subjects")
                    }
                    items(uiState.subjects) { subject ->
                        item {
                            SubjectCard(
                                subject = subject,
                                onClick = {
                                    onNavigate("practice?subject=${subject.id}")
                                }
                            )
                        }
                    }

                    // Quick Actions
                    item {
                        SectionHeader(title = "Quick Actions")
                    }
                    item {
                        QuickActionsCard(onNavigate = onNavigate)
                    }
                }
            }
        }
    )
}

@Composable
fun ExamSelectorCard(
    selectedExam: ExamType,
    onExamSelected: (ExamType) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
            ) {
                Text("Select Exam", style = MedExamTheme.typography.titleLarge)
                androidx.compose.material3.Icon(
                    painterResource(id = androidx.compose.ui.res.drawableResourceId("ic_expand_more")),
                    contentDescription = "Expand"
                )
            }
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(16.dp))

            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 0.dp)
            ) {
                items(ExamType.mainExams) { exam ->
                    ExamChip(
                        exam = exam,
                        isSelected = exam == selectedExam,
                        onClick = { onExamSelected(exam) }
                    )
                }
            }
        }
    }
}

@Composable
fun ExamChip(
    exam: ExamType,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = if (isSelected) {
        androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = MedExamTheme.colorScheme.primaryContainer,
            contentColor = MedExamTheme.colorScheme.onPrimaryContainer
        )
    } else {
        androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = MedExamTheme.colorScheme.surfaceVariant,
            contentColor = MedExamTheme.colorScheme.onSurfaceVariant
        )
    }

    androidx.compose.material3.FilterChip(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.Start)
            .height(80.dp),
        onClick = onClick,
        selected = isSelected,
        onSelectedChange = { _ -> },
        label = {
            Column(
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(exam.abbreviation, style = MedExamTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(4.dp))
                Text(exam.displayName, style = MedExamTheme.typography.bodySmall, maxLines = 2, textAlign = androidx.compose.ui.text.TextAlign.Center)
            }
        },
        colors = colors
    )
}

@Composable
fun QuickStatsCard(progress: com.medexam.app.domain.model.UserProgress) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem(
                label = "Questions",
                value = "${progress.totalAttempted}",
                icon = "ic_question"
            )
            StatItem(
                label = "Accuracy",
                value = String.format("%.1f%%", progress.overallAccuracy * 100),
                icon = "ic_accuracy"
            )
            StatItem(
                label = "Streak",
                value = "${progress.streakDays} days",
                icon = "ic_streak"
            )
            StatItem(
                label = "Time",
                value = formatDuration(progress.totalTimeSpentMs),
                icon = "ic_time"
            )
        }
    }
}

@Composable
fun StatItem(
    label: String,
    value: String,
    icon: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        androidx.compose.material3.Icon(
            painterResource(id = androidx.compose.ui.res.drawableResourceId(icon)),
            contentDescription = null,
            tint = MedExamTheme.colorScheme.primary
        )
        androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(4.dp))
        Text(value, style = MedExamTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MedExamTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun PracticeModeCard(
    mode: PracticeMode,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        onClick = onClick,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = androidx.compose.foundation.layout.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    painterResource(id = androidx.compose.ui.res.drawableResourceId("ic_${mode.id}")),
                    contentDescription = null,
                    tint = MedExamTheme.colorScheme.primary
                )
            }
            Column {
                Text(mode.displayName, style = MedExamTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(mode.description, style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
        }
    }
}

@Composable
fun SubjectCard(
    subject: SubjectCategory,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        onClick = onClick,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(
            containerColor = MedExamTheme.colorScheme.surfaceContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = androidx.compose.foundation.layout.size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    painterResource(id = androidx.compose.ui.res.drawableResourceId(subject.iconName)),
                    contentDescription = null,
                    tint = Color(subject.color)
                )
            }
            Column {
                Text(subject.displayName, style = MedExamTheme.typography.titleMedium)
                Text("${subject.id} questions", style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun QuickActionsCard(onNavigate: (String) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(listOf(
            QuickAction("Mock Tests", "Full-length timed exams", "ic_mock_test", "mocktest"),
            QuickAction("Progress", "Detailed analytics & weak areas", "ic_progress", "progress"),
            QuickAction("Bookmarks", "Review saved questions", "ic_bookmark", "practice?mode=bookmarks"),
            QuickAction("Incorrect", "Retry wrong answers", "ic_incorrect", "practice?mode=incorrect")
        )) { action ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigate(action.route) },
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = androidx.compose.foundation.layout.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.Icon(
                                painterResource(id = androidx.compose.ui.res.drawableResourceId(action.icon)),
                                contentDescription = null,
                                tint = MedExamTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text(action.title, style = MedExamTheme.typography.titleMedium)
                            Text(action.subtitle, style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

data class QuickAction(
    val title: String,
    val subtitle: String,
    val icon: String,
    val route: String
)

fun formatDuration(ms: Long): String {
    val hours = ms / (1000 * 60 * 60)
    val minutes = (ms % (1000 * 60 * 60)) / (1000 * 60)
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}