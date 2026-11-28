package com.medexam.app.presentation.ui.mocktest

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
import com.medexam.app.domain.model.MockTest
import com.medexam.app.domain.model.MockTestType
import com.medexam.app.ui.theme.MedExamTheme

@Composable
fun MockTestScreenContent(
    viewModel: MockTestViewModel,
    onNavigate: (String) -> Unit
) {
    val scaffoldPadding = androidx.compose.material3.WindowInsets.scaffoldPadding()
    val mockTests by viewModel.mockTests.collectAsStateWithLifecycle()

    androidx.compose.material3.Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Mock Tests", fontWeight = FontWeight.Bold) },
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
                    // Custom Mock Test Builder
                    item {
                        CustomMockCard(viewModel = viewModel)
                    }

                    // Official Mock Tests by Type
                    val types = listOf(
                        MockTestType.FULL_LENGTH,
                        MockTestType.PREVIOUS_YEAR,
                        MockTestType.SUBJECT_MOCK,
                        MockTestType.GRAND_TEST
                    )

                    items(types) { type ->
                        val tests = mockTests.filter { it.type == type }
                        if (tests.isNotEmpty()) {
                            item {
                                MockTestSection(
                                    title = type.displayName,
                                    tests = tests,
                                    onTestClick = { test ->
                                        viewModel.onMockTestSelected(test)
                                        onNavigate("mocktest/attempt/${test.id}")
                                    }
                                )
                            }
                        }
                    }

                    // Recent Attempts
                    item {
                        SectionHeader(title = "Recent Attempts")
                    }
                    item {
                        RecentAttemptsCard()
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
fun CustomMockCard(viewModel: MockTestViewModel) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MedExamTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = androidx.compose.foundation.layout.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    painterResource(id = androidx.compose.ui.res.drawableResourceId("ic_custom_mock")),
                    contentDescription = null,
                    tint = MedExamTheme.colorScheme.onPrimaryContainer
                )
            }
            Column {
                Text("Build Custom Mock", style = MedExamTheme.typography.titleMedium, color = MedExamTheme.colorScheme.onPrimaryContainer)
                Text("Create your own mock test with custom settings", style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
fun MockTestSection(
    title: String,
    tests: List<MockTest>,
    onTestClick: (MockTest) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MedExamTheme.typography.titleMedium)
        }
        androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(8.dp))

        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp)
        ) {
            items(tests) { test ->
                item {
                    MockTestCard(test = test, onClick = { onTestClick(test) })
                }
            }
        }
    }
}

@Composable
fun MockTestCard(
    test: MockTest,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp),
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
                    painterResource(id = androidx.compose.ui.res.drawableResourceId("ic_${test.type.id}")),
                    contentDescription = null,
                    tint = MedExamTheme.colorScheme.primary
                )
            }
            Column {
                Text(test.title, style = MedExamTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("${test.totalQuestions} Questions", style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
                    Text("${test.durationMinutes} min", style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
                    if (test.isOfficial) {
                        androidx.compose.material3.Chip(
                            onClick = { },
                            label = { Text("Official", style = MedExamTheme.typography.labelSmall) },
                            colors = androidx.material3.ChipDefaults.chipColors(
                                containerColor = MedExamTheme.colorScheme.tertiaryContainer
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecentAttemptsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Recent Attempts", style = MedExamTheme.typography.titleMedium)
                Text("View all", style = MedExamTheme.typography.bodyMedium, color = MedExamTheme.colorScheme.primary)
            }
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(8.dp))

            Text("No attempts yet. Take a mock test!", style = MedExamTheme.typography.bodyMedium, color = MedExamTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), textAlign = androidx.compose.ui.text.TextAlign.Center)
        }
    }
}