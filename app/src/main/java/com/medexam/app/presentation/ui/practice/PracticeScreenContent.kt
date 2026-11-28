package com.medexam.app.presentation.ui.practice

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medexam.app.domain.model.PracticeMode
import com.medexam.app.domain.model.SubjectCategory
import com.medexam.app.ui.theme.MedExamTheme

@Composable
fun PracticeScreenContent(
    viewModel: PracticeViewModel,
    onNavigate: (String) -> Unit
) {
    val scaffoldPadding = androidx.compose.material3.WindowInsets.scaffoldPadding()

    androidx.compose.material3.Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Practice", fontWeight = FontWeight.Bold) },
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
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Practice Modes
                    item {
                        SectionHeader(title = "Practice Modes")
                    }
                    items(PracticeMode.values()) { mode ->
                        item {
                            PracticeModeCard(
                                mode = mode,
                                onClick = {
                                    onNavigate("practice/configure?mode=${mode.id}")
                                }
                            )
                        }
                    }

                    // Subject Quick Access
                    item {
                        SectionHeader(title = "By Subject")
                    }
                    items(SubjectCategory.allCategories.take(6)) { subject ->
                        item {
                            SubjectCard(
                                subject = subject,
                                onClick = {
                                    onNavigate("practice/configure?subject=${subject.id}")
                                }
                            )
                        }
                    }

                    // Recent Sessions
                    item {
                        SectionHeader(title = "Recent Sessions")
                    }
                    item {
                        RecentSessionsCard(onNavigate = onNavigate)
                    }
                }
            }
        }
    )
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
            .height(88.dp),
        onClick = onClick,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = androidx.compose.foundation.layout.size(56.dp),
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
fun RecentSessionsCard(onNavigate: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Recent Sessions", style = MedExamTheme.typography.titleMedium)
                Text("View all", style = MedExamTheme.typography.bodyMedium, color = MedExamTheme.colorScheme.primary)
            }
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(8.dp))

            // Placeholder for recent sessions
            androidx.compose.material3.Text(
                "No recent sessions. Start practicing!",
                style = MedExamTheme.typography.bodyMedium,
                color = MedExamTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                textAlign = androidx.compose.ui.text.TextAlign.Center
            )
        }
    }
}