package com.medexam.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medexam.app.domain.ExamType
import com.medexam.app.domain.FontSizeScale
import com.medexam.app.domain.SyncStatus
import com.medexam.app.domain.ThemeMode
import com.medexam.app.ui.theme.LocalMedExamColors
import com.medexam.app.ui.theme.clinicalVignetteTextStyle
import com.medexam.app.ui.viewmodel.MedExamUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    uiState: MedExamUiState,
    onBack: () -> Unit,
    onSelectExam: (ExamType) -> Unit,
    onDailyGoalChange: (Int) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectFontSize: (FontSizeScale) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onSyncFromGitHub: () -> Unit,
    onUpdateGitHubRepo: (owner: String, repo: String, branch: String) -> Unit,
    onImportJson: (String) -> Unit,
    onClearCache: () -> Unit,
    onExportJson: () -> String,
    onResetStatistics: () -> Unit
) {
    val prefs = uiState.preferences
    val semantic = LocalMedExamColors.current
    val context = LocalContext.current
    var showResetDialog by remember { mutableStateOf(false) }
    var showEditRepoDialog by remember { mutableStateOf(false) }
    var showImportJsonDialog by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showOfflineSubjectsExpanded by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("Profile & Offline Sync") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
            // 1. Profile & Target Card (Surface Container High, 24dp radius)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = prefs.targetExam.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = "${prefs.examCountdownDays} Days Left",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Text(
                                text = "🔥 ${prefs.streakDays}d",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ExamType.entries.forEachIndexed { idx, exam ->
                                SegmentedButton(
                                    shape = SegmentedButtonDefaults.itemShape(idx, ExamType.entries.size),
                                    selected = prefs.targetExam == exam,
                                    onClick = { onSelectExam(exam) }
                                ) {
                                    Text(exam.displayName, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Daily Question Goal", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${prefs.dailyGoalQuestions} Qs / day",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = prefs.dailyGoalQuestions.toFloat(),
                                onValueChange = { onDailyGoalChange(((it.toInt() / 5) * 5).coerceIn(25, 300)) },
                                valueRange = 25f..300f,
                                steps = 10,
                                modifier = Modifier.testTag("daily_goal_slider")
                            )
                        }
                    }
                }
            }

            // 2. GitHub Sync & Offline Question Cache Card (Surface Container Low)
            item {
                val isSyncing = uiState.syncStatus is SyncStatus.Syncing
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text("GitHub PYQ Library & Cache", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "github.com/${prefs.githubOwner}/${prefs.githubRepo} · ${prefs.githubBranch}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "${prefs.libraryVersion} · ${prefs.lastSyncedLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { showEditRepoDialog = true },
                                modifier = Modifier.testTag("edit_github_repo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Configure GitHub repository"
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OfflinePin,
                                    contentDescription = null,
                                    tint = if (uiState.questions.isNotEmpty()) semantic.syncGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${uiState.questions.size} PYQs · ${uiState.papers.size} Papers · ${uiState.imageBankItems.size} IBQs cached locally",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        when (val status = uiState.syncStatus) {
                            is SyncStatus.Syncing -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = status.message,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }
                            is SyncStatus.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer
                                ) {
                                    Text(
                                        text = "Sync error: ${status.message}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            else -> Unit
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onSyncFromGitHub,
                                enabled = !isSyncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("sync_github_button")
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSyncing) "Syncing..." else "Sync GitHub")
                            }
                            OutlinedButton(
                                onClick = { showImportJsonDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("import_pyq_json_button")
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import JSON")
                            }
                        }

                        val statsToShow = if (showOfflineSubjectsExpanded) {
                            uiState.subjectStats
                        } else {
                            uiState.subjectStats.take(5)
                        }

                        statsToShow.forEach { stat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(stat.subject.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                                    ) {
                                        Text(
                                            "${stat.totalQuestions} Qs",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = if (stat.totalQuestions > 0) Icons.Rounded.OfflinePin else Icons.Rounded.CloudQueue,
                                        contentDescription = if (stat.totalQuestions > 0) "Cached offline" else "Not yet cached",
                                        tint = if (stat.totalQuestions > 0) semantic.syncGreen else MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { showOfflineSubjectsExpanded = !showOfflineSubjectsExpanded }
                            ) {
                                Text(if (showOfflineSubjectsExpanded) "Show Fewer" else "View All 19 Subjects")
                            }
                            if (uiState.questions.isNotEmpty()) {
                                TextButton(
                                    onClick = { showClearCacheDialog = true },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("clear_cache_button")
                                ) {
                                    Text("Clear Cache")
                                }
                            }
                        }
                    }
                }
            }

            // 3. Appearance & Study Preferences
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Appearance & Study Preferences", style = MaterialTheme.typography.titleMedium)

                        // Theme Segmented Button: System | Light | Dark | AMOLED
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                                    selected = prefs.themeMode == mode,
                                    onClick = { onSelectThemeMode(mode) },
                                    modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(mode.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }

                        // Dynamic Color Toggle with checkmark thumb icon
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Material You Dynamic Color", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Use wallpaper palette instead of Clinical Teal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.dynamicColor,
                                onCheckedChange = onToggleDynamicColor,
                                thumbContent = if (prefs.dynamicColor) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
                                } else null,
                                modifier = Modifier.testTag("dynamic_color_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Live Reading Font Size Preview + Discrete Slider
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Reading Font Size", style = MaterialTheme.typography.titleSmall)
                                Text(prefs.fontSizeScale.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                            ) {
                                Text(
                                    text = "A 19-year-old male presents with wing-beating tremor and golden-brown corneal Kayser-Fleischer rings.",
                                    style = clinicalVignetteTextStyle(prefs.fontSizeScale.multiplier),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Slider(
                                value = prefs.fontSizeScale.ordinal.toFloat(),
                                onValueChange = { idx ->
                                    onSelectFontSize(FontSizeScale.entries[idx.toInt().coerceIn(0, 3)])
                                },
                                valueRange = 0f..3f,
                                steps = 2
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Haptics & Sound
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Haptic Feedback", style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = prefs.hapticsEnabled, onCheckedChange = onToggleHaptics)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Timer & Verdict Sound Cues", style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = prefs.soundEnabled, onCheckedChange = onToggleSound)
                        }
                    }
                }
            }

            // 4. Backup & Data Section
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ListItem(
                            headlineContent = { Text("Storage Mode") },
                            supportingContent = { Text("On-device Room database · 100% offline study ready") },
                            leadingContent = { Icon(Icons.Rounded.Storage, contentDescription = null) },
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ListItem(
                            headlineContent = { Text("Export Study Progress (JSON)") },
                            supportingContent = { Text("Share or back up attempts, flashcards & mock scores") },
                            leadingContent = { Icon(Icons.Rounded.IosShare, contentDescription = null) },
                            trailingContent = {
                                TextButton(
                                    onClick = {
                                        val payload = onExportJson()
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "MedExam Progress Backup")
                                            putExtra(Intent.EXTRA_TEXT, payload)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Export MedExam Progress"))
                                    }
                                ) {
                                    Text("Export")
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ListItem(
                            headlineContent = {
                                Text("Reset Statistics", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                            },
                            supportingContent = { Text("Clear all solved attempts, paper scores & mistake history") },
                            leadingContent = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            trailingContent = {
                                TextButton(
                                    onClick = { showResetDialog = true },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("reset_statistics_button")
                                ) {
                                    Text("Reset")
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        )
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Reset All Study Statistics?") },
            text = { Text("This permanently deletes your solved question history, mistake notebook progress, and paper scores on this device. This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetStatistics()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Reset Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEditRepoDialog) {
        var owner by remember { mutableStateOf(prefs.githubOwner) }
        var repo by remember { mutableStateOf(prefs.githubRepo) }
        var branch by remember { mutableStateOf(prefs.githubBranch) }
        AlertDialog(
            onDismissRequest = { showEditRepoDialog = false },
            icon = { Icon(Icons.Rounded.CloudSync, contentDescription = null) },
            title = { Text("GitHub PYQ Source") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Fetches content/manifest.json from raw.githubusercontent.com and caches all PYQs locally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = owner,
                        onValueChange = { owner = it },
                        label = { Text("GitHub Owner") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = repo,
                        onValueChange = { repo = it },
                        label = { Text("Repository Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = branch,
                        onValueChange = { branch = it },
                        label = { Text("Branch") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = owner.isNotBlank() && repo.isNotBlank() && branch.isNotBlank(),
                    onClick = {
                        showEditRepoDialog = false
                        onUpdateGitHubRepo(owner, repo, branch)
                    }
                ) { Text("Save & Sync") }
            },
            dismissButton = {
                TextButton(onClick = { showEditRepoDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showImportJsonDialog) {
        var rawJson by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportJsonDialog = false },
            icon = { Icon(Icons.Rounded.UploadFile, contentDescription = null) },
            title = { Text("Import PYQ JSON Pack") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Paste a MedExam JSON question pack (either { \"questions\": [...] } or a JSON array [...]) to merge into local offline storage immediately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = rawJson,
                        onValueChange = { rawJson = it },
                        label = { Text("PYQ JSON payload") },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = rawJson.isNotBlank(),
                    onClick = {
                        showImportJsonDialog = false
                        onImportJson(rawJson)
                    }
                ) { Text("Import to Cache") }
            },
            dismissButton = {
                TextButton(onClick = { showImportJsonDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            icon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Clear Cached Questions?") },
            text = { Text("Removes cached PYQs, papers, and IBQ entries from Room storage. Your solved progress and SM-2 flashcards are preserved, and you can re-sync from GitHub anytime.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearCacheDialog = false
                        onClearCache()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Clear Cache") }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) { Text("Cancel") }
            }
        )
    }
}
