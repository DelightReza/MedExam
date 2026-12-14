package com.medexam.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.medexam.app.data.seed.MedicalSubjectsData
import com.medexam.app.domain.MedicalSubject
import com.medexam.app.domain.SubjectDownloadProgress
import com.medexam.app.domain.SyncStatus
import com.medexam.app.ui.theme.LocalMedExamColors
import com.medexam.app.ui.viewmodel.MedExamUiState

@Composable
fun QBankUpdateDialog(
    uiState: MedExamUiState,
    onDownloadAll: () -> Unit,
    onPause: () -> Unit,
    onContinue: () -> Unit,
    onDownloadSubject: (String) -> Unit,
    onRefreshSubject: (String) -> Unit,
    onCheckAgain: () -> Unit,
    onOpenSubject: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val syncStatus = uiState.syncStatus
    val isChecking = syncStatus is SyncStatus.Checking
    val isSyncing = syncStatus is SyncStatus.Syncing
    val isPaused = syncStatus is SyncStatus.Paused
    val isSynced = syncStatus is SyncStatus.Synced && !uiState.isQBankUpdateAvailable

    val totalQuestions = when (syncStatus) {
        is SyncStatus.Syncing -> if (syncStatus.activeSubjectId == null && syncStatus.totalCount > 0) {
            syncStatus.totalCount
        } else {
            uiState.remoteCatalogTotal.coerceAtLeast(syncStatus.totalCount)
        }
        is SyncStatus.Paused -> syncStatus.totalCount.coerceAtLeast(uiState.remoteCatalogTotal)
        is SyncStatus.UpdateAvailable -> syncStatus.totalCount.coerceAtLeast(uiState.remoteCatalogTotal)
        else -> uiState.remoteCatalogTotal.coerceAtLeast(uiState.totalDownloadedQuestions)
    }

    val downloadedQuestions = when (syncStatus) {
        is SyncStatus.Syncing -> if (syncStatus.activeSubjectId == null) {
            syncStatus.downloadedCount.coerceAtLeast(uiState.downloadedForCatalogCount)
        } else {
            uiState.downloadedForCatalogCount
        }
        is SyncStatus.Paused -> syncStatus.downloadedCount.coerceAtLeast(uiState.downloadedForCatalogCount)
        is SyncStatus.UpdateAvailable -> syncStatus.downloadedCount
        else -> uiState.downloadedForCatalogCount
    }.coerceAtMost(totalQuestions.coerceAtLeast(0))

    val overallProgress = if (totalQuestions > 0) {
        (downloadedQuestions.toFloat() / totalQuestions.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val localDisplayVer = uiState.preferences.displayLibraryVersion
    val versionBadge = when {
        uiState.remoteCatalogVersion.isNotBlank() &&
            localDisplayVer.isNotBlank() &&
            localDisplayVer != "Not synced" &&
            localDisplayVer != uiState.remoteCatalogVersion ->
            "v$localDisplayVer → v${uiState.remoteCatalogVersion}"
        uiState.remoteCatalogVersion.isNotBlank() -> "v${uiState.remoteCatalogVersion}"
        localDisplayVer != "Not synced" -> "v$localDisplayVer"
        else -> "Remote QBank"
    }

    val titleText = when {
        isChecking -> "Checking Question Bank..."
        isSyncing -> "Downloading Question Bank"
        isPaused -> "Resume Question Bank"
        syncStatus is SyncStatus.UpdateAvailable -> if (uiState.totalDownloadedQuestions == 0) {
            "Download Question Bank"
        } else {
            "QBank Update Available"
        }
        isSynced -> "Question Bank Ready"
        else -> "Question Bank Downloads"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
            dismissOnBackPress = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .widthIn(max = 540.dp)
                .testTag("qbank_update_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isSynced -> Icons.Rounded.CloudDone
                                isPaused -> Icons.Rounded.PauseCircle
                                else -> Icons.Rounded.CloudDownload
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = versionBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            if (totalQuestions > 0) {
                                Text(
                                    text = "$downloadedQuestions / $totalQuestions Qs",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("qbank_dialog_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                // 2. Overall Progress & Pause / Continue / Download All Controls
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val statusLine = when (syncStatus) {
                            is SyncStatus.Checking -> syncStatus.message
                            is SyncStatus.Syncing -> syncStatus.message
                            is SyncStatus.Paused -> "Paused at $downloadedQuestions / $totalQuestions · Saved on device"
                            is SyncStatus.UpdateAvailable -> {
                                val rem = syncStatus.remainingCount
                                if (downloadedQuestions > 0) {
                                    "$rem questions remaining to finish updating"
                                } else {
                                    "$totalQuestions questions available · Download all or pick subjects below"
                                }
                            }
                            is SyncStatus.Synced -> "All $downloadedQuestions questions are downloaded and ready offline."
                            is SyncStatus.Error -> syncStatus.message
                            SyncStatus.Idle -> "Download questions by subject or download the full bank."
                        }
                        Text(
                            text = statusLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (syncStatus is SyncStatus.Error) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface
                        )

                        if (isChecking) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        } else if (totalQuestions > 0) {
                            LinearProgressIndicator(
                                progress = { overallProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        }

                        if (uiState.totalDownloadedQuestions > 0 && !isSynced) {
                            Text(
                                text = "${uiState.totalDownloadedQuestions} downloaded questions are ready to study right now — even while paused or downloading.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when {
                                isSyncing -> {
                                    FilledTonalButton(
                                        onClick = onPause,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("qbank_dialog_pause_button")
                                    ) {
                                        Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Pause")
                                    }
                                    OutlinedButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("qbank_dialog_study_now_button")
                                    ) {
                                        Text(if (uiState.totalDownloadedQuestions > 0) "Study Now" else "Hide")
                                    }
                                }
                                isPaused -> {
                                    Button(
                                        onClick = onContinue,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("qbank_dialog_continue_button")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Continue")
                                    }
                                    if (uiState.totalDownloadedQuestions > 0) {
                                        OutlinedButton(
                                            onClick = onDismiss,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("qbank_dialog_study_downloaded_button")
                                        ) {
                                            Text("Study Saved")
                                        }
                                    }
                                }
                                isSynced -> {
                                    OutlinedButton(
                                        onClick = onCheckAgain,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("qbank_dialog_recheck_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Check Again")
                                    }
                                    Button(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text("Done")
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = onDownloadAll,
                                        enabled = !isChecking,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("qbank_dialog_download_all_button")
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (downloadedQuestions > 0) "Continue All" else "Download All")
                                    }
                                    OutlinedButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text(if (uiState.totalDownloadedQuestions > 0) "Study Saved" else "Later")
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Per-Subject Download Manager List
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Download by Subject",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val completedSubjects = uiState.subjectDownloadProgress.values.count { it.isComplete }
                    if (uiState.subjectDownloadProgress.isNotEmpty()) {
                        Text(
                            text = "$completedSubjects / ${MedicalSubjectsData.allSubjects.size} ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (uiState.subjectDownloadProgress.isEmpty() && isChecking) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = "Loading 19 subject catalogs...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 310.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(MedicalSubjectsData.allSubjects, key = { it.id }) { subject ->
                            val cachedCountForSubject = uiState.subjectStats
                                .firstOrNull { it.subject.id == subject.id }?.totalQuestions ?: 0
                            val progress = uiState.subjectDownloadProgress[subject.id] ?: SubjectDownloadProgress(
                                subjectId = subject.id,
                                downloadedCount = cachedCountForSubject,
                                totalRemoteCount = cachedCountForSubject,
                                isDownloading = false
                            )
                            SubjectDownloadRow(
                                subject = subject,
                                progress = progress,
                                cachedAvailableCount = cachedCountForSubject,
                                onDownload = { onDownloadSubject(subject.id) },
                                onRefresh = { onRefreshSubject(subject.id) },
                                onPause = onPause,
                                onOpenSubject = {
                                    onDismiss()
                                    onOpenSubject(subject.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectDownloadRow(
    subject: MedicalSubject,
    progress: SubjectDownloadProgress,
    cachedAvailableCount: Int,
    onDownload: () -> Unit,
    onRefresh: () -> Unit,
    onPause: () -> Unit,
    onOpenSubject: () -> Unit
) {
    val semantic = LocalMedExamColors.current
    val ratio = if (progress.totalRemoteCount > 0) {
        (progress.downloadedCount.toFloat() / progress.totalRemoteCount.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = cachedAvailableCount > 0, onClick = onOpenSubject)
            .testTag("subject_download_row_${subject.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = subjectIconFor(subject.iconKey),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = subject.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val countLabel = when {
                    progress.totalRemoteCount <= 0 -> "$cachedAvailableCount cached"
                    progress.isComplete -> "${progress.downloadedCount} / ${progress.totalRemoteCount} · Ready"
                    progress.isDownloading -> "Downloading · ${progress.downloadedCount} / ${progress.totalRemoteCount}"
                    progress.downloadedCount > 0 -> "${progress.downloadedCount} / ${progress.totalRemoteCount} · Tap to study or resume"
                    else -> "0 / ${progress.totalRemoteCount} questions"
                }
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        progress.isComplete -> semantic.correct
                        progress.isDownloading -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (progress.totalRemoteCount > 0 && !progress.isComplete) {
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
            }

            when {
                progress.isDownloading -> {
                    FilledTonalIconButton(
                        onClick = onPause,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pause_subject_${subject.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(32.dp),
                                strokeWidth = 2.dp
                            )
                            Icon(
                                imageVector = Icons.Rounded.Pause,
                                contentDescription = "Pause downloading ${subject.name}",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                progress.isComplete -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "${subject.name} downloaded",
                            tint = semantic.correct,
                            modifier = Modifier.size(20.dp)
                        )
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("refresh_subject_${subject.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh ${subject.name} questions",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                else -> {
                    FilledTonalIconButton(
                        onClick = onDownload,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("download_subject_${subject.id}")
                    ) {
                        Icon(
                            imageVector = if (progress.downloadedCount > 0) Icons.Rounded.PlayArrow else Icons.Rounded.Download,
                            contentDescription = if (progress.downloadedCount > 0) {
                                "Continue downloading ${subject.name}"
                            } else {
                                "Download ${subject.name}"
                            }
                        )
                    }
                }
            }
        }
    }
}
