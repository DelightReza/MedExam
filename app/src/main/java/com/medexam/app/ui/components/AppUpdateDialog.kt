package com.medexam.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.medexam.app.BuildConfig
import com.medexam.app.data.remote.AppReleaseInfo
import com.medexam.app.data.remote.AppUpdateStatus
import java.util.Locale

@Composable
fun AppUpdateDialog(
    updateStatus: AppUpdateStatus,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    onTriggerInstall: () -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onShareRelease: (AppReleaseInfo?) -> Unit,
    onDismiss: () -> Unit
) {
    val release: AppReleaseInfo = when (updateStatus) {
        is AppUpdateStatus.UpdateAvailable -> updateStatus.release
        is AppUpdateStatus.Downloading -> updateStatus.release
        is AppUpdateStatus.PermissionRequired -> updateStatus.release
        is AppUpdateStatus.ReadyToInstall -> updateStatus.release
        is AppUpdateStatus.Error -> updateStatus.release ?: return
        else -> return
    }
    val matchReason: String? = when (updateStatus) {
        is AppUpdateStatus.UpdateAvailable -> updateStatus.matchReason
        is AppUpdateStatus.Downloading -> updateStatus.matchReason
        is AppUpdateStatus.PermissionRequired -> updateStatus.matchReason
        is AppUpdateStatus.ReadyToInstall -> updateStatus.matchReason
        is AppUpdateStatus.Error -> updateStatus.matchReason
        else -> null
    }

    val isDownloading = updateStatus is AppUpdateStatus.Downloading
    val isSameVersion = release.versionName.equals(BuildConfig.VERSION_NAME, ignoreCase = true)

    Dialog(
        onDismissRequest = {
            if (!isDownloading) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = !isDownloading,
            dismissOnBackPress = !isDownloading
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .testTag("app_update_dialog"),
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
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (release.isPrerelease) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (release.isPrerelease) {
                                    Icons.Rounded.Science
                                } else {
                                    Icons.Rounded.SystemUpdate
                                },
                                contentDescription = if (release.isPrerelease) {
                                    "Pre-release build available"
                                } else {
                                    "App update available"
                                },
                                tint = if (release.isPrerelease) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (release.isPrerelease) "Pre-Release Available" else "Update Available",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = release.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = { onShareRelease(release) },
                        modifier = Modifier.testTag("update_dialog_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share release link",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Version Transition, Pre-Release Badge & Build Metadata
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = if (isSameVersion && release.isPrerelease) {
                                    "${release.tagName} · Test Build"
                                } else {
                                    "v${BuildConfig.VERSION_NAME} → ${release.tagName}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        if (release.isPrerelease) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "Pre-Release",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                        if (release.apkSizeBytes > 0L) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                            ) {
                                Text(
                                    text = formatBytes(release.apkSizeBytes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    val dateLabel = if (release.isPrerelease) {
                        release.publishedAtDateTimeLabel.ifBlank { release.publishedAtLabel }
                    } else {
                        release.publishedAtLabel
                    }
                    val metaParts = buildList {
                        if (dateLabel.isNotBlank()) add(dateLabel)
                        release.shortSha256?.let { add("SHA-256: $it…") }
                    }
                    if (metaParts.isNotEmpty() || !matchReason.isNullOrBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (metaParts.isNotEmpty()) {
                                Text(
                                    text = metaParts.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = if (release.shortSha256 != null) FontFamily.Monospace else FontFamily.Default,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!matchReason.isNullOrBlank() && release.isPrerelease) {
                                Text(
                                    text = matchReason,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                // Scrollable Markdown Release Notes Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp, max = 280.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "What's New",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        MarkdownChangelogView(
                            markdown = release.changelogMarkdown,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Dynamic Status Area (Download Progress / Install Permission / Error)
                when (updateStatus) {
                    is AppUpdateStatus.Downloading -> {
                        val progress = updateStatus.progress
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Downloading update...",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val detailText = if (progress != null) {
                                    "${(progress * 100).toInt()}% · ${formatBytes(updateStatus.downloadedBytes)} / ${formatBytes(updateStatus.totalBytes)}"
                                } else {
                                    formatBytes(updateStatus.downloadedBytes)
                                }
                                Text(
                                    text = detailText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (progress != null) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }

                    is AppUpdateStatus.PermissionRequired -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "APK downloaded! Allow MedExam to install updates in Android Settings, then return here to install automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    is AppUpdateStatus.ReadyToInstall -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Update downloaded and ready. Tap Install Update to launch the Android package installer.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    is AppUpdateStatus.Error -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = updateStatus.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    else -> Unit
                }

                // Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (updateStatus) {
                        is AppUpdateStatus.Downloading -> {
                            OutlinedButton(
                                onClick = onCancelDownload,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("update_cancel_button")
                            ) {
                                Text("Cancel Download")
                            }
                        }

                        is AppUpdateStatus.PermissionRequired -> {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Later")
                            }
                            Button(
                                onClick = onRequestInstallPermission,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("update_grant_permission_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Allow Install")
                            }
                        }

                        is AppUpdateStatus.ReadyToInstall -> {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Close")
                            }
                            Button(
                                onClick = onTriggerInstall,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("update_install_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.InstallMobile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Install Update")
                            }
                        }

                        is AppUpdateStatus.Error -> {
                            TextButton(
                                onClick = { onOpenInBrowser(release.htmlUrl) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Browser")
                            }
                            Button(
                                onClick = onStartDownload,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("update_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Retry")
                            }
                        }

                        else -> {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("update_later_button")
                            ) {
                                Text("Later")
                            }
                            if (!release.apkDownloadUrl.isNullOrBlank()) {
                                Button(
                                    onClick = onStartDownload,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("update_download_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Download & Install")
                                }
                            } else {
                                Button(
                                    onClick = { onOpenInBrowser(release.htmlUrl) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("update_open_release_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Open Release")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class BulletItem(val text: String, val indentLevel: Int) : MarkdownBlock
    data class NumberedItem(val number: String, val text: String) : MarkdownBlock
    data class Quote(val text: String) : MarkdownBlock
    data class CodeBlock(val code: String) : MarkdownBlock
    data object Divider : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
}

@Composable
fun MarkdownChangelogView(
    markdown: String,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val codeBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val linkColor = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        2 -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        else -> MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = renderInlineMarkdown(block.text, linkColor, codeBg),
                        style = style,
                        color = onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                is MarkdownBlock.BulletItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 12).dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = if (block.indentLevel > 0) "◦" else "•",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = renderInlineMarkdown(block.text, linkColor, codeBg),
                            style = MaterialTheme.typography.bodySmall,
                            color = onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.NumberedItem -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${block.number}.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = renderInlineMarkdown(block.text, linkColor, codeBg),
                            style = MaterialTheme.typography.bodySmall,
                            color = onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .heightIn(min = 18.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        )
                        Text(
                            text = renderInlineMarkdown(block.text, linkColor, codeBg),
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = codeBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = block.code,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                MarkdownBlock.Divider -> {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = renderInlineMarkdown(block.text, linkColor, codeBg),
                        style = MaterialTheme.typography.bodySmall,
                        color = onSurface
                    )
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(markdown: String): List<MarkdownBlock> {
    val lines = markdown.replace("\r\n", "\n").split("\n")
    val blocks = mutableListOf<MarkdownBlock>()
    var i = 0
    while (i < lines.size) {
        val rawLine = lines[i]
        val trimmed = rawLine.trim()
        when {
            trimmed.isEmpty() -> {
                i++
            }
            trimmed.startsWith("```") -> {
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    codeLines.add(lines[i])
                    i++
                }
                if (i < lines.size) i++
                blocks.add(MarkdownBlock.CodeBlock(codeLines.joinToString("\n")))
            }
            trimmed.matches(Regex("^([-*_])\\1{2,}$")) -> {
                blocks.add(MarkdownBlock.Divider)
                i++
            }
            trimmed.startsWith("#") -> {
                val level = trimmed.takeWhile { it == '#' }.length.coerceIn(1, 4)
                val title = trimmed.drop(level).trim()
                if (title.isNotEmpty()) blocks.add(MarkdownBlock.Heading(level, title))
                i++
            }
            trimmed.startsWith(">") -> {
                val quoteLines = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith(">")) {
                    quoteLines.add(lines[i].trim().removePrefix(">").trim())
                    i++
                }
                blocks.add(MarkdownBlock.Quote(quoteLines.joinToString(" ")))
            }
            Regex("^\\s*[-*+]\\s+(.+)$").matches(rawLine) -> {
                val leadingSpaces = rawLine.takeWhile { it == ' ' || it == '\t' }.length
                val indent = if (leadingSpaces >= 2) 1 else 0
                val content = trimmed.drop(2).trim()
                blocks.add(MarkdownBlock.BulletItem(content, indent))
                i++
            }
            Regex("^\\d+\\.\\s+(.+)$").matches(trimmed) -> {
                val num = trimmed.substringBefore('.')
                val content = trimmed.substringAfter('.').trim()
                blocks.add(MarkdownBlock.NumberedItem(num, content))
                i++
            }
            else -> {
                val paraLines = mutableListOf(trimmed)
                i++
                while (i < lines.size) {
                    val next = lines[i].trim()
                    if (next.isEmpty() ||
                        next.startsWith("#") ||
                        next.startsWith(">") ||
                        next.startsWith("```") ||
                        Regex("^[-*+]\\s+").containsMatchIn(next) ||
                        Regex("^\\d+\\.\\s+").containsMatchIn(next) ||
                        next.matches(Regex("^([-*_])\\1{2,}$"))
                    ) break
                    paraLines.add(next)
                    i++
                }
                blocks.add(MarkdownBlock.Paragraph(paraLines.joinToString(" ")))
            }
        }
    }
    return blocks
}

private val INLINE_TOKEN_REGEX = Regex(
    """\[([^\]]+)]\((https?://[^)\s]+)\)|\*\*([^*]+)\*\*|__([^_]+)__|`([^`]+)`|~~([^~]+)~~|\*([^*]+)\*|_([^_]+)_"""
)

private fun renderInlineMarkdown(
    text: String,
    linkColor: Color,
    codeBgColor: Color
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in INLINE_TOKEN_REGEX.findAll(text)) {
        if (match.range.first > cursor) {
            append(text.substring(cursor, match.range.first))
        }
        val linkLabel = match.groups[1]?.value
        val linkUrl = match.groups[2]?.value
        val boldA = match.groups[3]?.value
        val boldB = match.groups[4]?.value
        val inlineCode = match.groups[5]?.value
        val strike = match.groups[6]?.value
        val italicA = match.groups[7]?.value
        val italicB = match.groups[8]?.value

        when {
            linkLabel != null && linkUrl != null -> {
                withLink(
                    LinkAnnotation.Url(
                        url = linkUrl,
                        styles = TextLinkStyles(
                            style = SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    )
                ) {
                    append(linkLabel)
                }
            }
            boldA != null || boldB != null -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(boldA ?: boldB.orEmpty())
                }
            }
            inlineCode != null -> {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBgColor,
                        fontWeight = FontWeight.Medium
                    )
                ) {
                    append(" $inlineCode ")
                }
            }
            strike != null -> {
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                    append(strike)
                }
            }
            italicA != null || italicB != null -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(italicA ?: italicB.orEmpty())
                }
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) {
        append(text.substring(cursor))
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.1f MB", mb)
    } else {
        String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    }
}
