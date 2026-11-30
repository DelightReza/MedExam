package com.medexam.app.presentation.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.GridItem
import androidx.compose.foundation.layout.LazyColumn
import androidx.compose.foundation.layout.Modifier
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medexam.app.ui.theme.MedExamTheme

@Composable
fun ProgressScreenContent() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            StatsGrid()
        }
        item {
            WeeklyProgressCard()
        }
        item {
            WeakAreasCard()
        }
        item {
            SubjectProgressCard()
        }
        item {
            ExamsCard()
        }
        item {
            CalendarCard()
        }
        item {
            AchievementsCard()
        }
    }
}

@Composable
fun StatsGrid() {
    androidx.compose.foundation.layout.GridRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GridItem {
            StatCard("Questions", "0", MedExamTheme.colorScheme.primary)
        }
        GridItem {
            StatCard("Accuracy", "0%", MedExamTheme.colorScheme.tertiary)
        }
        GridItem {
            StatCard("Study Time", "0h", MedExamTheme.colorScheme.secondary)
        }
        GridItem {
            StatCard("Streak", "0 days", MedExamTheme.colorScheme.error)
        }
    }
}

@Composable
fun StatCard(title: String, value: String, color: Color) {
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
            Box(
                modifier = androidx.compose.foundation.layout.size(48.dp)
                    .background(color, CircleShape),
                contentAlignment = Alignment.Center
            ) {
            }
            Spacer(modifier = padding(8.dp))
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
            Spacer(modifier = padding(16.dp))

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
            Text("Weak Areas", style = MedExamTheme.typography.titleMedium)
            Spacer(modifier = padding(16.dp))

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WeakAreaRow("Anatomy", 45)
                WeakAreaRow("Physiology", 52)
                WeakAreaRow("Biochemistry", 38)
                WeakAreaRow("Pathology", 41)
                WeakAreaRow("Pharmacology", 47)
            }
        }
    }
}

@Composable
fun WeakAreaRow(subject: String, accuracy: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(subject, style = MedExamTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$accuracy%", style = MedExamTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .width(100.dp)
                    .height(8.dp)
                    .background(MedExamTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width((accuracy / 100f) * 100.dp)
                        .background(
                            if (accuracy < 50) MedExamTheme.colorScheme.error
                            else if (accuracy < 70) MedExamTheme.colorScheme.tertiary
                            else MedExamTheme.colorScheme.primary
                        )
                )
            }
        }
    }
}

@Composable
fun SubjectProgressCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Subject Progress", style = MedExamTheme.typography.titleMedium)
            Spacer(modifier = padding(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(listOf(
                    SubjectProgressItem("Anatomy", 120, 500, 0xFFE57373),
                    SubjectProgressItem("Physiology", 85, 400, 0xFF81C784),
                    SubjectProgressItem("Biochemistry", 210, 450, 0xFF64B5F6),
                    SubjectProgressItem("Pathology", 60, 600, 0xFFBA68C8),
                    SubjectProgressItem("Pharmacology", 180, 550, 0xFFFFB74D),
                    SubjectProgressItem("Microbiology", 95, 350, 0xFF4DB6AC),
                    SubjectProgressItem("Forensic Medicine", 30, 200, 0xFFA1887F),
                    SubjectProgressItem("Community Medicine", 150, 500, 0xFF90A4AE),
                    SubjectProgressItem("General Medicine", 200, 800, 0xFFE57373),
                    SubjectProgressItem("Pediatrics", 110, 400, 0xFF81C784),
                    SubjectProgressItem("Dermatology", 40, 150, 0xFF64B5F6),
                    SubjectProgressItem("Psychiatry", 55, 250, 0xFFBA68C8),
                    SubjectProgressItem("Radiology", 25, 100, 0xFFFFB74D),
                    SubjectProgressItem("Radiotherapy", 15, 80, 0xFF4DB6AC),
                    SubjectProgressItem("General Surgery", 140, 500, 0xFFE57373),
                    SubjectProgressItem("Orthopedics", 75, 300, 0xFF81C784),
                    SubjectProgressItem("Ophthalmology", 45, 200, 0xFF64B5F6),
                    SubjectProgressItem("ENT", 35, 180, 0xFFBA68C8),
                    SubjectProgressItem("Anesthesiology", 20, 120, 0xFFFFB74D),
                    SubjectProgressItem("Obstetrics & Gynecology", 160, 600, 0xFFEC407A)
                )) { item ->
                    item()
                }
            }
        }
    }
}

@Composable
fun SubjectProgressItem(name: String, completed: Int, total: Int, color: Int) {
    val progress = if (total > 0) completed.toFloat() / total else 0f
    val progressPercent = (progress * 100).toInt()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(name, style = MedExamTheme.typography.bodyMedium)
            Text("$completed/$total ($progressPercent%)", style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(MedExamTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(progress * 100.dp)
                    .background(Color(color))
            )
        }
    }
}

@Composable
fun ExamsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Exam Progress", style = MedExamTheme.typography.titleMedium)
            Spacer(modifier = padding(16.dp))
            Text("Exam-wise progress tracking coming soon", style = MedExamTheme.typography.bodyMedium, color = MedExamTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun CalendarCard() {
    Card(
        modifier = Modifier.fillMaxWidth().height(300.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Study Calendar", style = MedExamTheme.typography.titleMedium)
            Spacer(modifier = padding(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxSize()
                    .background(MedExamTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text("Calendar View", style = MedExamTheme.typography.bodyMedium, color = MedExamTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AchievementsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Achievements", style = MedExamTheme.typography.titleMedium)
            Spacer(modifier = padding(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(0.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(listOf(
                    AchievementItem("First Steps", "Answer your first question", true),
                    AchievementItem("Week Warrior", "Maintain a 7-day streak", false),
                    AchievementItem("Monthly Master", "Maintain a 30-day streak", false),
                    AchievementItem("Sharp Shooter", "Achieve 80% accuracy over 100 questions", false),
                    AchievementItem("Question Crusher", "Attempt 1000 questions", false)
                )) { achievement ->
                    item {
                        AchievementRow(achievement)
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementRow(achievement: AchievementItem) {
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
                modifier = androidx.compose.foundation.layout.size(48.dp)
                    .background(if (achievement.unlocked) MedExamTheme.colorScheme.primary else MedExamTheme.colorScheme.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Placeholder for icon
            }
            Column {
                Text(achievement.title, style = MedExamTheme.typography.titleMedium, color = if (achievement.unlocked) MedExamTheme.colorScheme.onPrimaryContainer else MedExamTheme.colorScheme.onSurface)
                Text(achievement.description, style = MedExamTheme.typography.bodySmall, color = if (achievement.unlocked) MedExamTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MedExamTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

data class AchievementItem(
    val title: String,
    val description: String,
    val unlocked: Boolean
)