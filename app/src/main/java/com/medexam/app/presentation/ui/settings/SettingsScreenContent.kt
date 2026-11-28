package com.medexam.app.presentation.ui.settings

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
import androidx.compose.material3.Switch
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
import com.medexam.app.domain.repository.SettingsRepository
import com.medexam.app.ui.theme.MedExamTheme

@Composable
fun SettingsScreenContent(
    viewModel: SettingsViewModel,
    onNavigate: (String) -> Unit
) {
    val scaffoldPadding = androidx.compose.material3.WindowInsets.scaffoldPadding()

    // Load settings on first composition
    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.loadPracticeSettings()
        viewModel.loadMockTestSettings()
        viewModel.loadDisplaySettings()
        viewModel.loadNotificationSettings()
        viewModel.loadPrivacySettings()
    }

    androidx.compose.material3.Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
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
                    // Theme Settings
                    item {
                        SectionHeader(title = "Appearance")
                    }
                    item {
                        ThemeSettingsCard()
                    }

                    // Practice Settings
                    item {
                        SectionHeader(title = "Practice")
                    }
                    item {
                        PracticeSettingsCard(viewModel = viewModel)
                    }

                    // Mock Test Settings
                    item {
                        SectionHeader(title = "Mock Tests")
                    }
                    item {
                        MockTestSettingsCard(viewModel = viewModel)
                    }

                    // Display Settings
                    item {
                        SectionHeader(title = "Display")
                    }
                    item {
                        DisplaySettingsCard(viewModel = viewModel)
                    }

                    // Notifications
                    item {
                        SectionHeader(title = "Notifications")
                    }
                    item {
                        NotificationSettingsCard(viewModel = viewModel)
                    }

                    // Privacy
                    item {
                        SectionHeader(title = "Privacy & Data")
                    }
                    item {
                        PrivacySettingsCard(viewModel = viewModel)
                    }

                    // Data Management
                    item {
                        SectionHeader(title = "Data Management")
                    }
                    item {
                        DataManagementCard(viewModel = viewModel)
                    }

                    // About
                    item {
                        SectionHeader(title = "About")
                    }
                    item {
                        AboutCard()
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
fun ThemeSettingsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Theme", style = MedExamTheme.typography.titleMedium)
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(8.dp))

            androidx.compose.material3.RadioButtonGroup(
                items = listOf("System", "Light", "Dark"),
                selected = "System",
                onItemClick = { _ -> }
            ) { item, selected, onClick ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    onClick = onClick,
                    elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 2.dp else 0.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item, style = MedExamTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun PracticeSettingsCard(viewModel: SettingsViewModel) {
    val settings by viewModel.practiceSettings.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            settings?.let { s ->
                SettingRow(
                    title = "Show Explanation Immediately",
                    subtitle = "Show explanation right after answering",
                    value = s.showExplanationImmediately,
                    onValueChange = { viewModel.updatePracticeSettings(showExplanationImmediately = it) }
                )
                SettingRow(
                    title = "Show Confidence Indicator",
                    subtitle = "Rate your confidence for each answer",
                    value = s.showConfidenceIndicator,
                    onValueChange = { viewModel.updatePracticeSettings(showConfidenceIndicator = it) }
                )
                SettingRow(
                    title = "Haptic Feedback",
                    subtitle = "Vibrate on interactions",
                    value = s.enableHaptics,
                    onValueChange = { viewModel.updatePracticeSettings(enableHaptics = it) }
                )
                SettingRow(
                    title = "Sound Effects",
                    subtitle = "Play sounds for correct/incorrect answers",
                    value = s.enableSound,
                    onValueChange = { viewModel.updatePracticeSettings(enableSound = it) }
                )
                SettingRow(
                    title = "Auto Advance",
                    subtitle = "Automatically move to next question",
                    value = s.autoAdvance,
                    onValueChange = { viewModel.updatePracticeSettings(autoAdvance = it) }
                )
            }
        }
    }
}

@Composable
fun MockTestSettingsCard(viewModel: SettingsViewModel) {
    val settings by viewModel.mockTestSettings.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            settings?.let { s ->
                SettingRow(
                    title = "Show Timer",
                    subtitle = "Display countdown timer during mock tests",
                    value = s.showTimer,
                    onValueChange = { viewModel.updateMockTestSettings(showTimer = it) }
                )
                SettingRow(
                    title = "Warning Time",
                    subtitle = "Warn when ${s.warnAtMinutes} minutes remaining",
                    value = true,
                    onValueChange = { _ -> }
                )
                SettingRow(
                    title = "Auto Submit",
                    subtitle = "Automatically submit when time runs out",
                    value = s.autoSubmit,
                    onValueChange = { viewModel.updateMockTestSettings(autoSubmit = it) }
                )
            }
        }
    }
}

@Composable
fun DisplaySettingsCard(viewModel: SettingsViewModel) {
    val settings by viewModel.displaySettings.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            settings?.let { s ->
                SettingRow(
                    title = "Night Mode",
                    subtitle = "Use dark theme for reading",
                    value = s.enableNightMode,
                    onValueChange = { viewModel.updateDisplaySettings(enableNightMode = it) }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Question Text Size", style = MedExamTheme.typography.bodyLarge)
                        Text("${s.questionTextSize.sp} sp", style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
                    }
                    androidx.compose.material3.Slider(
                        value = s.questionTextSize,
                        onValueChange = { viewModel.updateDisplaySettings(questionTextSize = it) },
                        valueRange = 12f..24f
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Option Text Size", style = MedExamTheme.typography.bodyLarge)
                        Text("${s.optionTextSize.sp} sp", style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
                    }
                    androidx.compose.material3.Slider(
                        value = s.optionTextSize,
                        onValueChange = { viewModel.updateDisplaySettings(optionTextSize = it) },
                        valueRange = 10f..20f
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationSettingsCard(viewModel: SettingsViewModel) {
    val settings by viewModel.notificationSettings.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            settings?.let { s ->
                SettingRow(
                    title = "Daily Reminder",
                    subtitle = "Get reminded to study daily",
                    value = s.dailyReminderEnabled,
                    onValueChange = { viewModel.updateNotificationSettings(dailyReminderEnabled = it) }
                )
                SettingRow(
                    title = "Streak Reminder",
                    subtitle = "Notify when streak is about to break",
                    value = s.streakReminderEnabled,
                    onValueChange = { viewModel.updateNotificationSettings(streakReminderEnabled = it) }
                )
                SettingRow(
                    title = "Weekly Report",
                    subtitle = "Receive weekly progress summary",
                    value = s.weeklyReportEnabled,
                    onValueChange = { viewModel.updateNotificationSettings(weeklyReportEnabled = it) }
                )
            }
        }
    }
}

@Composable
fun PrivacySettingsCard(viewModel: SettingsViewModel) {
    val settings by viewModel.privacySettings.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            settings?.let { s ->
                SettingRow(
                    title = "Analytics",
                    subtitle = "Help improve the app with usage data",
                    value = s.analyticsEnabled,
                    onValueChange = { viewModel.updatePrivacySettings(analyticsEnabled = it) }
                )
                SettingRow(
                    title = "Crash Reporting",
                    subtitle = "Automatically send crash reports",
                    value = s.crashReportingEnabled,
                    onValueChange = { viewModel.updatePrivacySettings(crashReportingEnabled = it) }
                )
            }
        }
    }
}

@Composable
fun DataManagementCard(viewModel: SettingsViewModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Export Data", style = MedExamTheme.typography.bodyLarge)
                    Text("Backup your progress and settings", style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.Button(onClick = {
                    val json = viewModel.exportData()
                    // TODO: Share file
                }) {
                    Text("Export")
                }
            }

            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Import Data", style = MedExamTheme.typography.bodyLarge)
                    Text("Restore from a backup file", style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.Button(onClick = {
                    // TODO: Pick file and import
                }) {
                    Text("Import")
                }
            }

            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Clear All Data", style = MedExamTheme.typography.bodyLarge)
                    Text("Reset app to initial state", style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.Button(
                    onClick = {
                        viewModel.clearAllData()
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MedExamTheme.colorScheme.errorContainer,
                        contentColor = MedExamTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text("Clear")
                }
            }
        }
    }
}

@Composable
fun AboutCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text("MedExam", style = MedExamTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(8.dp))
            Text("Version 1.0.0", style = MedExamTheme.typography.bodyMedium, color = MedExamTheme.colorScheme.onSurfaceVariant)
            Text("Medical PG Exam Preparation", style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
            androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.foundation.layout.padding(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                androidx.compose.material3.TextButton(onClick = {}) { Text("Privacy Policy") }
                androidx.compose.material3.TextButton(onClick = {}) { Text("Terms of Service") }
                androidx.compose.material3.TextButton(onClick = {}) { Text("Open Source Licenses") }
            }
        }
    }
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String,
    value: Boolean,
    onValueChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(title, style = MedExamTheme.typography.bodyLarge)
            Text(subtitle, style = MedExamTheme.typography.bodySmall, color = MedExamTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = value,
            onCheckedChange = onValueChange
        )
    }
}