package com.medexam.app.ui.screens

import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.medexam.app.domain.*
import com.medexam.app.ui.components.formatScoreNumber
import com.medexam.app.ui.theme.LocalMedExamColors
import java.util.Locale

private val EXPLANATION_URL_REGEX = Regex("""(?i)\bhttps?://[^\s<>"']+""")
private val TRAILING_URL_PUNCTUATION = setOf('.', ',', ';', ':', '!', '?', ']', '}', ')', '\'', '"')
private val VALID_HOST_REGEX = Regex("""^[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$""")

internal fun stripUrlsForSpeech(text: String): String {
    return EXPLANATION_URL_REGEX.replace(text, "")
        .replace(Regex("""(?i)\bRef\s*[:\-]?\s*(?=\s|$|[.)])"""), "")
        .replace(Regex("""\s{2,}"""), " ")
        .trim()
}

private fun sanitizeCandidateUrl(raw: String): String {
    var url = raw
    while (url.isNotEmpty() && url.last() in TRAILING_URL_PUNCTUATION) {
        if (url.last() == ')' && url.count { it == '(' } >= url.count { it == ')' }) {
            break
        }
        url = url.dropLast(1)
    }
    return url
}

private fun isNavigableWebUrl(url: String): Boolean {
    val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return false
    val scheme = parsed.scheme?.lowercase(Locale.US) ?: return false
    if (scheme != "http" && scheme != "https") return false
    val host = parsed.host?.trim() ?: return false
    return VALID_HOST_REGEX.matches(host)
}

@Composable
internal fun LinkifiedText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    linkColor: Color = MaterialTheme.colorScheme.primary
) {
    val uriHandler = LocalUriHandler.current
    val annotated: AnnotatedString = remember(text, linkColor) {
        buildAnnotatedString {
            var lastIndex = 0
            for (match in EXPLANATION_URL_REGEX.findAll(text)) {
                val start = match.range.first
                val cleanUrl = sanitizeCandidateUrl(match.value)
                val end = start + cleanUrl.length
                if (cleanUrl.isEmpty() || !isNavigableWebUrl(cleanUrl)) {
                    continue
                }
                if (start > lastIndex) {
                    append(text.substring(lastIndex, start))
                }
                val link = LinkAnnotation.Url(
                    url = cleanUrl,
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = linkColor,
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium
                        )
                    ),
                    linkInteractionListener = {
                        runCatching { uriHandler.openUri(cleanUrl) }
                    }
                )
                pushLink(link)
                append(cleanUrl)
                pop()
                lastIndex = end
            }
            if (lastIndex < text.length) {
                append(text.substring(lastIndex))
            }
        }
    }

    Text(
        text = annotated,
        style = style,
        color = color,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExplanationPearlView(
    qState: SessionQuestionState,
    exam: ExamType,
    relatedPytCount: Int,
    onJumpToPytTopic: (String, String) -> Unit,
    onAddToFlashcards: (Question) -> Unit,
    onTagMistakeReason: (String, MistakeReason) -> Unit,
    onReportError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val question = qState.question
    val semantic = LocalMedExamColors.current
    val context = LocalContext.current

    var showAudioBar by remember(question.id) { mutableStateOf(false) }
    var isSpeaking by remember(question.id) { mutableStateOf(false) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var showMistakeDialog by remember { mutableStateOf(false) }

    // Real on-device TextToSpeech for Audio Explanation playback
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.US
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
        }
    }

    LaunchedEffect(question.id) {
        tts?.stop()
        isSpeaking = false
    }

    val isCorrect = qState.isAnswered && qState.isCorrectAnswer()
    val isWrong = qState.isAnswered && !isCorrect

    val (verdictTitle, verdictBg, verdictFg, verdictIcon) = when {
        isCorrect -> {
            val marks = "+${formatScoreNumber(exam.positiveMark)}"
            QuadVerdict("Correct  $marks", semantic.correctContainer, semantic.onCorrectContainer, Icons.Rounded.CheckCircle)
        }
        isWrong -> {
            val pen = if (question.format == QuestionFormat.MULTIPLE_TRUE_FALSE) exam.negativeMtfPenalty else exam.negativeSbaPenalty
            val penStr = if (pen == 0.0) "0" else "-${formatScoreNumber(pen)}"
            QuadVerdict("Incorrect  $penStr", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Icons.Rounded.Cancel)
        }
        else -> {
            QuadVerdict("Unattempted  0", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Rounded.RemoveCircleOutline)
        }
    }

    val relatedCount = relatedPytCount.coerceAtLeast(0)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Verdict Banner (Filled Card)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = verdictBg, contentColor = verdictFg),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explanation_verdict_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(verdictIcon, contentDescription = null, modifier = Modifier.size(22.dp))
                    Text(
                        text = verdictTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = verdictFg.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "${qState.timeSpentSec.coerceAtLeast(1)}s · Avg ${question.avgTimeSec}s",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 2. Explanation Card + Audio Playback Bar
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Explanation", style = MaterialTheme.typography.titleMedium)
                    FilledTonalIconButton(
                        onClick = {
                            showAudioBar = !showAudioBar
                            if (!showAudioBar) {
                                tts?.stop()
                                isSpeaking = false
                            }
                        },
                        modifier = Modifier.testTag("explanation_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Listen to explanation audio"
                        )
                    }
                }

                // Compact Audio Playback Bar with 1x / 1.5x / 2x Speed Chip
                AnimatedVisibility(visible = showAudioBar) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledIconButton(
                                    onClick = {
                                        if (isSpeaking) {
                                            tts?.stop()
                                            isSpeaking = false
                                        } else {
                                            tts?.setSpeechRate(speechRate)
                                            val cleanExplanation = stripUrlsForSpeech(question.explanationSummary)
                                            val cleanPoints = question.pearl.keyPoints
                                                .map { stripUrlsForSpeech(it) }
                                                .filter { it.isNotBlank() }
                                                .joinToString(". ")
                                            val script = buildString {
                                                append(cleanExplanation)
                                                if (question.pearl.title.isNotBlank() || cleanPoints.isNotBlank()) {
                                                    append(". High-yield pearl: ")
                                                    append(question.pearl.title)
                                                    if (cleanPoints.isNotBlank()) {
                                                        append(". ")
                                                        append(cleanPoints)
                                                    }
                                                }
                                            }
                                            tts?.speak(script, TextToSpeech.QUEUE_FLUSH, null, "medexam_${question.id}")
                                            isSpeaking = true
                                        }
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isSpeaking) "Stop audio" else "Play audio explanation"
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isSpeaking) "Playing Audio Explanation..." else "Audio Explanation Ready",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "On-device clinical voice",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            AssistChip(
                                onClick = {
                                    speechRate = when (speechRate) {
                                        1.0f -> 1.5f
                                        1.5f -> 2.0f
                                        else -> 1.0f
                                    }
                                    if (isSpeaking) {
                                        tts?.setSpeechRate(speechRate)
                                    }
                                },
                                label = {
                                    val txt = if (speechRate == 1.5f) "1.5×" else "${speechRate.toInt()}×"
                                    Text(txt, style = MaterialTheme.typography.labelMedium)
                                }
                            )
                        }
                    }
                }

                LinkifiedText(
                    text = question.explanationSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (question.distractorExclusions.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Why other options are ruled out",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    question.distractorExclusions.forEach { excl ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text("•", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            LinkifiedText(
                                text = excl,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 3. High-Yield Pearl ("Treasure") Card (Tertiary Container)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(22.dp))
                    Text(
                        text = "High-Yield Pearl · ${question.pearl.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                question.pearl.mnemonic?.let { mn ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = "Mnemonic: $mn",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (question.pearl.comparisonRows.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.35f))
                    ) {
                        question.pearl.comparisonRows.forEachIndexed { idx, (left, right) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = left,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(0.42f)
                                )
                                Text(
                                    text = right,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(0.58f)
                                )
                            }
                            if (idx < question.pearl.comparisonRows.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.14f))
                            }
                        }
                    }
                }

                question.pearl.keyPoints.forEach { pt ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("★", style = MaterialTheme.typography.labelMedium)
                        LinkifiedText(
                            text = pt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            linkColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        // 4. Previous Year Topic (PYT) Connector (Outlined Card)
        OutlinedCard(
            onClick = { onJumpToPytTopic(question.topicId, question.topicName) },
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pyt_connector_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Hub, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = "$relatedCount More PYQs on this Topic",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = question.topicName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Jump to related PYQs")
            }
        }

        // 5. Reference Citation + Quick Actions Row
        LinkifiedText(
            text = "Ref: ${question.referenceCitation}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = { onAddToFlashcards(question) },
                label = { Text("Add to Flashcards") },
                leadingIcon = { Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("add_to_flashcards_chip")
            )
            AssistChip(
                onClick = { showMistakeDialog = true },
                label = { Text(qState.mistakeReason?.label ?: "Tag Mistake Reason") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Label, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("tag_mistake_reason_chip")
            )
            AssistChip(
                onClick = { onReportError(question.id) },
                label = { Text("Report Error") },
                leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("report_error_chip")
            )
        }
    }

    if (showMistakeDialog) {
        AlertDialog(
            onDismissRequest = { showMistakeDialog = false },
            title = { Text("Tag Mistake Reason") },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MistakeReason.entries.forEach { reason ->
                        FilterChip(
                            selected = qState.mistakeReason == reason,
                            onClick = {
                                onTagMistakeReason(question.id, reason)
                                showMistakeDialog = false
                            },
                            label = { Text(reason.label) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMistakeDialog = false }) { Text("Close") }
            }
        )
    }
}

private data class QuadVerdict(
    val title: String,
    val bg: Color,
    val fg: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
