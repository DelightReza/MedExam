package com.medexam.app.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medexam.app.BuildConfig
import com.medexam.app.R
import com.medexam.app.data.remote.AppUpdateStatus
import com.medexam.app.domain.ExamType
import com.medexam.app.domain.FontSizeScale
import com.medexam.app.domain.SyncStatus
import com.medexam.app.domain.ThemeMode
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
    onCheckUpdates: () -> Unit,
    onOpenQBankManager: () -> Unit,
    onPauseQBankDownload: () -> Unit,
    onResumeQBankDownload: () -> Unit,
    onCheckOrOpenAppUpdate: () -> Unit,
    onTogglePrereleaseUpdates: (Boolean) -> Unit,
    onShareAppLink: () -> Unit,
    onResetStatistics: () -> Unit
) {
    val prefs = uiState.preferences
    val syncStatus = uiState.syncStatus
    val isCheckingUpdates = syncStatus is SyncStatus.Checking
    val isSyncingUpdates = syncStatus is SyncStatus.Syncing
    val isPausedUpdates = syncStatus is SyncStatus.Paused
    val appUpdateStatus = uiState.appUpdateStatus
    val isCheckingAppUpdate = appUpdateStatus is AppUpdateStatus.Checking ||
        appUpdateStatus is AppUpdateStatus.Downloading
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("Profile & Settings") },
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

            // 2. Appearance & Study Preferences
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

            // 3. App Updates & Study Data Section
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val updateSubtext = when (appUpdateStatus) {
                            is AppUpdateStatus.Checking -> "Checking GitHub Releases..."
                            is AppUpdateStatus.Downloading -> "Downloading ${appUpdateStatus.release.tagName}..."
                            is AppUpdateStatus.UpdateAvailable -> if (appUpdateStatus.release.isPrerelease) {
                                "New pre-release ${appUpdateStatus.release.tagName} available"
                            } else {
                                "New version ${appUpdateStatus.release.tagName} available"
                            }
                            is AppUpdateStatus.PermissionRequired -> "Permission needed to install ${appUpdateStatus.release.tagName}"
                            is AppUpdateStatus.ReadyToInstall -> "${appUpdateStatus.release.tagName} ready to install"
                            is AppUpdateStatus.UpToDate -> if (prefs.enablePrereleaseUpdates) {
                                "v${BuildConfig.VERSION_NAME} · Up to date (Pre-releases on)"
                            } else {
                                "v${BuildConfig.VERSION_NAME} · Up to date"
                            }
                            else -> "Current version v${BuildConfig.VERSION_NAME}"
                        }
                        ListItem(
                            headlineContent = { Text("App Updates") },
                            supportingContent = {
                                Text(
                                    text = updateSubtext,
                                    color = if (uiState.isUpdateAvailable) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = if (uiState.isUpdateAvailable) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        LocalContentColor.current
                                    }
                                )
                            },
                            trailingContent = {
                                if (isCheckingAppUpdate) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else if (uiState.isUpdateAvailable) {
                                    FilledTonalButton(
                                        onClick = onCheckOrOpenAppUpdate,
                                        modifier = Modifier.testTag("check_app_update_button")
                                    ) {
                                        Text("Update")
                                    }
                                } else {
                                    TextButton(
                                        onClick = onCheckOrOpenAppUpdate,
                                        modifier = Modifier.testTag("check_app_update_button")
                                    ) {
                                        Text("Check")
                                    }
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ListItem(
                            headlineContent = { Text("Install Pre-Releases") },
                            supportingContent = {
                                Text("Check test builds via APK SHA-256 or build date instead of version number")
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Rounded.Science,
                                    contentDescription = null,
                                    tint = if (prefs.enablePrereleaseUpdates) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        LocalContentColor.current
                                    }
                                )
                            },
                            trailingContent = {
                                Switch(
                                    checked = prefs.enablePrereleaseUpdates,
                                    onCheckedChange = onTogglePrereleaseUpdates,
                                    thumbContent = if (prefs.enablePrereleaseUpdates) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(SwitchDefaults.IconSize)
                                            )
                                        }
                                    } else null,
                                    modifier = Modifier.testTag("enable_prerelease_switch")
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ListItem(
                            headlineContent = { Text("Share MedExam") },
                            supportingContent = { Text("Share latest release download link with friends") },
                            leadingContent = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            trailingContent = {
                                TextButton(
                                    onClick = onShareAppLink,
                                    modifier = Modifier.testTag("share_app_link_button")
                                ) {
                                    Text("Share")
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ListItem(
                            headlineContent = { Text("Question Bank Updates") },
                            supportingContent = {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val contentStatusText = when (syncStatus) {
                                        is SyncStatus.Checking -> syncStatus.message
                                        is SyncStatus.Syncing -> syncStatus.message
                                        is SyncStatus.Paused -> "${syncStatus.downloadedCount} / ${syncStatus.totalCount} saved · Paused (tap Continue to resume)"
                                        is SyncStatus.UpdateAvailable -> "Update v${syncStatus.remoteVersion} available (${syncStatus.remainingCount} Qs to download)"
                                        is SyncStatus.Error -> syncStatus.message
                                        else -> "${uiState.totalDownloadedQuestions} questions · ${uiState.papers.size} papers · ${prefs.lastSyncedLabel}"
                                    }
                                    Text(
                                        text = contentStatusText,
                                        color = if (syncStatus is SyncStatus.UpdateAvailable || isSyncingUpdates || isPausedUpdates) {
                                            MaterialTheme.colorScheme.primary
                                        } else if (syncStatus is SyncStatus.Error) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    val barTotal = when (syncStatus) {
                                        is SyncStatus.Syncing -> syncStatus.totalCount
                                        is SyncStatus.Paused -> syncStatus.totalCount
                                        else -> 0
                                    }
                                    val barDone = when (syncStatus) {
                                        is SyncStatus.Syncing -> syncStatus.downloadedCount
                                        is SyncStatus.Paused -> syncStatus.downloadedCount
                                        else -> 0
                                    }
                                    if (barTotal > 0) {
                                        LinearProgressIndicator(
                                            progress = { (barDone.toFloat() / barTotal.toFloat()).coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(CircleShape),
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        when {
                                            isSyncingUpdates -> {
                                                FilledTonalButton(
                                                    onClick = onPauseQBankDownload,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 36.dp)
                                                        .testTag("settings_pause_qbank_button")
                                                ) {
                                                    Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Pause", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            isPausedUpdates -> {
                                                Button(
                                                    onClick = onResumeQBankDownload,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 36.dp)
                                                        .testTag("settings_continue_qbank_button")
                                                ) {
                                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Continue", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            syncStatus is SyncStatus.UpdateAvailable -> {
                                                FilledTonalButton(
                                                    onClick = onOpenQBankManager,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 36.dp)
                                                        .testTag("settings_update_qbank_button")
                                                ) {
                                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Update", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = onOpenQBankManager,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .heightIn(min = 36.dp)
                                                .testTag("settings_manage_subjects_button")
                                        ) {
                                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Subjects", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = when {
                                        isPausedUpdates -> Icons.Rounded.PauseCircle
                                        syncStatus is SyncStatus.UpdateAvailable -> Icons.Rounded.CloudDownload
                                        else -> Icons.Rounded.Refresh
                                    },
                                    contentDescription = null,
                                    tint = if (isSyncingUpdates || isPausedUpdates || syncStatus is SyncStatus.UpdateAvailable) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        LocalContentColor.current
                                    }
                                )
                            },
                            trailingContent = {
                                if (isCheckingUpdates) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else if (!isSyncingUpdates && !isPausedUpdates) {
                                    TextButton(
                                        onClick = onCheckUpdates,
                                        modifier = Modifier.testTag("check_updates_button")
                                    ) {
                                        Text("Check")
                                    }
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

            // 4. Disclaimer & Content Source Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.testTag("settings_disclaimer_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.settings_disclaimer_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = stringResource(R.string.settings_disclaimer_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
}
