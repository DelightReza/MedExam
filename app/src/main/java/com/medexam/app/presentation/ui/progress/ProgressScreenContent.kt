package com.medexam.app.presentation.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medexam.app.domain.model.SubjectCategory
import com.medexam.app.ui.theme.MedExamTheme

@Composable
fun ProgressScreenContent(
    viewModel: ProgressViewModel,
    onNavigate: (String) -> Unit
) {
    val scaffoldPadding = androidx.compose.material3.WindowInsets.scaffoldPadding()
    val selectedTab by androidx.compose.runtime.mutableStateOf(ProgressViewModel.ProgressTab.OVERVIEW)

    androidx.compose.material3.Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Progress", fontWeight = FontWeight.Bold) },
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
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Tab Row
                    TabRow(
                        selectedTab = selectedTab,
                        onTabSelected = { viewModel.onTabSelected(it) }
                    )

                    // Tab Content
                    androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(16.dp))

                    when (selectedTab) {
                        ProgressViewModel.ProgressTab.OVERVIEW -> OverviewTab()
                        ProgressViewModel.ProgressTab.SUBJECTS -> SubjectsTab()
                        ProgressViewModel.ProgressTab.EXAMS -> ExamsTab()
                        ProgressViewModel.ProgressTab.CALENDAR -> CalendarTab()
                        ProgressViewModel.ProgressTab.ACHIEVEMENTS -> AchievementsTab()
                    }
                }
            }
        }
    )
}

@Composable
fun TabRow(
    selectedTab: ProgressViewModel.ProgressTab,
    onTabSelected: (ProgressViewModel.ProgressTab) -> Unit
) {
    val tabs = listOf(
        ProgressViewModel.ProgressTab.OVERVIEW to "Overview",
        ProgressViewModel.ProgressTab.SUBJECTS to "Subjects",
        ProgressViewModel.ProgressTab.EXAMS to "Exams",
        ProgressViewModel.ProgressTab.CALENDAR to "Calendar",
        ProgressViewModel.ProgressTab.ACHIEVEMENTS to "Achievements"
    )

    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
    ) {
        items(tabs) { (tab, label) ->
            item {
                val isSelected = tab == selectedTab
                Card(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = 8.dp),
                    onClick = { onTabSelected(tab) },
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (isSelected) 4.dp else 1.dp
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MedExamTheme.colorScheme.primaryContainer else MedExamTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(
                        text = label,
                        style = MedExamTheme.typography.labelLarge,
                        color = if (isSelected) MedExamTheme.colorScheme.onPrimaryContainer else MedExamTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun OverviewTab() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            StatsGridCard()
        }
        item {
            WeeklyProgressCard()
        }
        item {
            WeakAreasCard()
        }
    }
}

@Composable
fun StatsGridCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        androidx.compose.foundation.layout.GridCells.Fixed(2).let { cells ->
            androidx.compose.foundation.layout.GridLayout(
                cells = cells,
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                androidx.compose.foundation.layout.GridItem {
                    StatCard("Total Questions", "0", "ic_question", MedExamTheme.colorScheme.primary)
                }
                androidx.compose.foundation.layout.GridItem {
                    StatCard("Accuracy", "0%", "ic_accuracy", MedExamTheme.colorScheme.secondary)
                }
                androidx.compose.foundation.layout.GridItem {
                    StatCard("Study Time", "0h", "ic_time", MedExamTheme.colorScheme.tertiary)
                }
                androidx.compose.foundation.layout.GridItem {
                    StatCard("Streak", "0 days", "ic_streak", MedExamTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, icon: String, color: Color) {
    Card(
        modifier = Modifier.fillMaxSize(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            androidx.compose.material3.Icon(
                painterResource(id = androidx.compose.ui.res.drawableResourceId(icon)),
                contentDescription = null,
                tint = color
            )
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(8.dp))
            Text(value, style = MedExamTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = color)
            Text(title, style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun WeeklyProgressCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Weekly Progress", style = MedExamTheme.typography.titleMedium)
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(16.dp))

            // Placeholder chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(MedExamTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text("Weekly Progress Chart", style = MedExamTheme.typography.bodyMedium, color = MedExamTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun WeakAreasCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Weak Areas", style = MedExamTheme.typography.titleMedium)
                Text("View all", style = MedExamTheme.typography.bodyMedium, color = MedExamTheme.colorScheme.primary)
            }
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(8.dp))

            Text("No weak areas identified yet. Keep practicing!", style = MedExamTheme.typography.bodyMedium, color = MedExamTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
        }
    }
}

@Composable
fun SubjectsTab() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(SubjectCategory.allCategories) { subject ->
            item {
                SubjectProgressCard(subject = subject)
            }
        }
    }
}

@Composable
fun SubjectProgressCard(subject: SubjectCategory) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                    painterResource(id = androidx.compose.ui.res.drawableResourceId(subject.iconName)),
                    contentDescription = null,
                    tint = Color(subject.color)
                )
            )
            Column {
                Text(subject.displayName, style = MedExamTheme.typography.titleMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("0/0 questions", style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
                    Text("0% accuracy", style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun ExamsTab() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Exam Progress", style = MedExamTheme.typography.titleMedium)
                    androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(16.dp))
                    Text("Exam-wise progress tracking coming soon", style = MedExamTheme.typography.bodyMedium, color = MedExamTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), textAlign = androidx.compose.ui.text.TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun CalendarTab() {
    Card(
        modifier = Modifier.fillMaxWidth().fillMaxSize(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Study Calendar", style = MedExamTheme.typography.titleMedium)
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .background(MedExamTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text("Calendar View", style = MedExamTheme.typography.bodyMedium, color = MedExamTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AchievementsTab() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(listOf(
            AchievementItem("First Steps", "Answer your first question", "ic_first_steps", true),
            AchievementItem("Week Warrior", "Maintain a 7-day streak", "ic_streak_7", false),
            AchievementItem("Monthly Master", "Maintain a 30-day streak", "ic_streak_30", false),
            AchievementItem("Sharp Shooter", "Achieve 80% accuracy over 100 questions", "ic_accuracy_80", false),
            AchievementItem("Question Crusher", "Attempt 1000 questions", "ic_volume_1000", false)
        )) { achievement ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (achievement.unlocked) 2.dp else 1.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (achievement.unlocked) MedExamTheme.colorScheme.primaryContainer else MedExamTheme.colorScheme.surfaceVariant
                    )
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
                                painterResource(id = androidx.compose.ui.res.drawableResourceId(achievement.icon)),
                                contentDescription = null,
                                tint = if (achievement.unlocked) MedExamTheme.colorScheme.onPrimaryContainer else MedExamTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column {
                            Text(achievement.title, style = MedExamTheme.typography.titleMedium, color = if (achievement.unlocked) MedExamTheme.colorScheme.onPrimaryContainer else MedExamTheme.colorScheme.onSurface)
                            Text(achievement.description, style = MedExamTheme.typography.bodySmall, color = if (achievement.unlocked) MedExamTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MedExamTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

data class AchievementItem(
    val title: String,
    val description: String,
    val icon: String,
    val unlocked: Boolean
)