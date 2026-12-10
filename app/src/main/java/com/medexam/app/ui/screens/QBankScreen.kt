package com.medexam.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.medexam.app.data.seed.MedicalSubjectsData
import com.medexam.app.domain.ExamType
import com.medexam.app.domain.MedicalSubject
import com.medexam.app.domain.SubjectCategory
import com.medexam.app.domain.TopicInfo
import com.medexam.app.ui.components.subjectIconFor
import com.medexam.app.ui.theme.LocalMedExamColors
import com.medexam.app.ui.viewmodel.MedExamUiState
import com.medexam.app.ui.viewmodel.SubjectProgressStat
import kotlin.math.roundToInt

private enum class QBankQuickFilter(
    val label: String,
    val examFilter: ExamType? = null,
    val sourceTag: String? = null
) {
    ALL("All"),
    FMGE("FMGE", examFilter = ExamType.FMGE),
    INI_CET("INI-CET", examFilter = ExamType.INI_CET),
    NEET_PG("NEET PG", examFilter = ExamType.NEET_PG),
    PYQS("PYQs", sourceTag = "#PYQ"),
    QBANK("QBank", sourceTag = "#QBank")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QBankScreen(
    uiState: MedExamUiState,
    isExpandedScreen: Boolean,
    selectedSubjectId: String?,
    onSelectSubject: (String) -> Unit,
    onClearSelectedSubject: () -> Unit,
    onOpenGlobalFilter: () -> Unit,
    onSolveSubject: (MedicalSubject, String?, ExamType?, String?) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(SubjectCategory.ALL) }
    var selectedQuickFilter by remember { mutableStateOf(QBankQuickFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val quickFilteredStats = remember(uiState.questions, uiState.attemptsByQuestionId, uiState.subjectStats, selectedQuickFilter) {
        if (selectedQuickFilter == QBankQuickFilter.ALL) {
            uiState.subjectStats
        } else {
            val matchingQs = uiState.questions.filter { q ->
                val examOk = selectedQuickFilter.examFilter == null || q.exam == selectedQuickFilter.examFilter
                val tagOk = selectedQuickFilter.sourceTag == null ||
                    q.highYieldTags.any { it.equals(selectedQuickFilter.sourceTag, ignoreCase = true) }
                examOk && tagOk
            }
            MedicalSubjectsData.allSubjects.map { subject ->
                val subjectQs = matchingQs.filter { it.subjectId == subject.id }
                val solved = subjectQs.count { uiState.attemptsByQuestionId.containsKey(it.id) }
                val correct = subjectQs.count { uiState.attemptsByQuestionId[it.id]?.isCorrect == true }
                val accuracy = if (solved > 0) ((correct * 100.0) / solved).roundToInt() else 0
                SubjectProgressStat(
                    subject = subject,
                    totalQuestions = subjectQs.size,
                    solvedCount = solved,
                    correctCount = correct,
                    accuracyPercent = accuracy
                )
            }.filter { it.totalQuestions > 0 }
        }
    }

    val filteredStats = remember(quickFilteredStats, selectedCategory, searchQuery) {
        quickFilteredStats.filter { stat ->
            val catMatch = selectedCategory == SubjectCategory.ALL || stat.subject.category == selectedCategory
            val queryMatch = searchQuery.isBlank() ||
                stat.subject.name.contains(searchQuery.trim(), ignoreCase = true) ||
                stat.subject.topics.any { it.name.contains(searchQuery.trim(), ignoreCase = true) }
            catMatch && queryMatch
        }
    }

    val activeSubjectStat = remember(selectedSubjectId, quickFilteredStats) {
        quickFilteredStats.firstOrNull { it.subject.id == selectedSubjectId }
            ?: if (isExpandedScreen) quickFilteredStats.firstOrNull() else null
    }

    if (isExpandedScreen) {
        // Canonical List-Detail Layout for Medium/Expanded tablets
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(0.46f)) {
                QBankSubjectListPane(
                    stats = filteredStats,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it },
                    selectedQuickFilter = selectedQuickFilter,
                    onSelectQuickFilter = { selectedQuickFilter = it },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    activeFilterCount = uiState.globalFilter.activeFilterCount,
                    onOpenGlobalFilter = onOpenGlobalFilter,
                    selectedSubjectId = activeSubjectStat?.subject?.id,
                    onSubjectClick = { onSelectSubject(it.id) }
                )
            }
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(modifier = Modifier.weight(0.54f)) {
                if (activeSubjectStat != null) {
                    SubjectDetailDrillDownScreen(
                        stat = activeSubjectStat,
                        showBackButton = false,
                        onBack = onClearSelectedSubject,
                        onSolveAll = {
                            onSolveSubject(
                                activeSubjectStat.subject,
                                null,
                                selectedQuickFilter.examFilter,
                                selectedQuickFilter.sourceTag
                            )
                        },
                        onSolveTopic = { topicId ->
                            onSolveSubject(
                                activeSubjectStat.subject,
                                topicId,
                                selectedQuickFilter.examFilter,
                                selectedQuickFilter.sourceTag
                            )
                        }
                    )
                }
            }
        }
    } else {
        if (selectedSubjectId != null && activeSubjectStat != null) {
            SubjectDetailDrillDownScreen(
                stat = activeSubjectStat,
                showBackButton = true,
                onBack = onClearSelectedSubject,
                onSolveAll = {
                    onSolveSubject(
                        activeSubjectStat.subject,
                        null,
                        selectedQuickFilter.examFilter,
                        selectedQuickFilter.sourceTag
                    )
                },
                onSolveTopic = { topicId ->
                    onSolveSubject(
                        activeSubjectStat.subject,
                        topicId,
                        selectedQuickFilter.examFilter,
                        selectedQuickFilter.sourceTag
                    )
                }
            )
        } else {
            QBankSubjectListPane(
                stats = filteredStats,
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategory = it },
                selectedQuickFilter = selectedQuickFilter,
                onSelectQuickFilter = { selectedQuickFilter = it },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                activeFilterCount = uiState.globalFilter.activeFilterCount,
                onOpenGlobalFilter = onOpenGlobalFilter,
                selectedSubjectId = null,
                onSubjectClick = { onSelectSubject(it.id) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QBankSubjectListPane(
    stats: List<SubjectProgressStat>,
    selectedCategory: SubjectCategory,
    onSelectCategory: (SubjectCategory) -> Unit,
    selectedQuickFilter: QBankQuickFilter,
    onSelectQuickFilter: (QBankQuickFilter) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    activeFilterCount: Int,
    onOpenGlobalFilter: () -> Unit,
    selectedSubjectId: String?,
    onSubjectClick: (MedicalSubject) -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            MediumTopAppBar(
                title = { Text("QBank") },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                actions = {
                    IconButton(
                        onClick = onOpenGlobalFilter,
                        modifier = Modifier.testTag("qbank_filter_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (activeFilterCount > 0) {
                                    Badge { Text("$activeFilterCount") }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.FilterList, contentDescription = "Open global question filters")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pill Search Bar directly beneath top bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search 19 subjects or topics...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qbank_search_input")
                )
            }

            // Single-Select Segmented Button: All (19) | Pre | Para | Clinical
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SubjectCategory.entries.forEachIndexed { index, category ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index, SubjectCategory.entries.size),
                            selected = selectedCategory == category,
                            onClick = { onSelectCategory(category) },
                            modifier = Modifier.testTag("qbank_category_${category.name.lowercase()}")
                        ) {
                            Text(
                                text = category.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // Quick Exam & Source Filter Chips: All | FMGE | INI-CET | NEET PG | PYQs | QBank
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(QBankQuickFilter.entries, key = { it.name }) { filter ->
                        FilterChip(
                            selected = selectedQuickFilter == filter,
                            onClick = { onSelectQuickFilter(filter) },
                            label = { Text(filter.label) },
                            leadingIcon = if (selectedQuickFilter == filter) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("qbank_quick_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            // 19 Subject Cards
            items(stats, key = { it.subject.id }) { stat ->
                SubjectListCard(
                    stat = stat,
                    isSelected = stat.subject.id == selectedSubjectId,
                    onClick = { onSubjectClick(stat.subject) }
                )
            }
        }
    }
}

@Composable
private fun SubjectListCard(
    stat: SubjectProgressStat,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val semantic = LocalMedExamColors.current
    val progress = (stat.solvedCount.toFloat() / stat.totalQuestions.coerceAtLeast(1)).coerceIn(0f, 1f)
    val chipBg = when {
        stat.solvedCount == 0 -> MaterialTheme.colorScheme.surfaceVariant
        stat.accuracyPercent >= 70 -> semantic.heatmapHigh
        stat.accuracyPercent >= 40 -> semantic.heatmapMid
        else -> semantic.heatmapLow
    }
    val chipText = when {
        stat.solvedCount == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
        stat.accuracyPercent >= 70 -> semantic.onHeatmapHigh
        stat.accuracyPercent >= 40 -> semantic.onHeatmapMid
        else -> semantic.onHeatmapLow
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subject_card_${stat.subject.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = subjectIconFor(stat.subject.iconKey),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stat.subject.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (stat.subject.isHighYield) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "High-yield subject",
                            tint = semantic.guessed,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = "${stat.solvedCount} / ${stat.totalQuestions} solved · ${stat.subject.topics.size} topics",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = chipBg
            ) {
                Text(
                    text = if (stat.solvedCount == 0) "New" else "${stat.accuracyPercent}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = chipText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailDrillDownScreen(
    stat: SubjectProgressStat,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onSolveAll: () -> Unit,
    onSolveTopic: (String) -> Unit
) {
    val completion = (stat.solvedCount.toFloat() / stat.totalQuestions.coerceAtLeast(1)).coerceIn(0f, 1f)
    var expandedTopicIds by remember(stat.subject.id) {
        mutableStateOf(setOf(stat.subject.topics.firstOrNull()?.id.orEmpty()))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = stat.subject.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("subject_detail_back")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to QBank")
                        }
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = onSolveAll,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("subject_solve_all_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Solve All")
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Overall completion ring summary card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                            CircularProgressIndicator(
                                progress = { completion },
                                modifier = Modifier.fillMaxSize(),
                                strokeWidth = 6.dp,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text(
                                text = "${(completion * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${stat.subject.category.label} Subject",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${stat.solvedCount} of ${stat.totalQuestions} PYQs solved",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Current accuracy: ${stat.accuracyPercent}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Expandable Topic Accordion Cards
            items(stat.subject.topics, key = { it.id }) { topic ->
                val isExpanded = topic.id in expandedTopicIds
                TopicAccordionCard(
                    topic = topic,
                    expanded = isExpanded,
                    onToggleExpand = {
                        expandedTopicIds = if (isExpanded) expandedTopicIds - topic.id else expandedTopicIds + topic.id
                    },
                    onPlayTopic = { onSolveTopic(topic.id) }
                )
            }
        }
    }
}

@Composable
private fun TopicAccordionCard(
    topic: TopicInfo,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onPlayTopic: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = topic.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "Asked ${topic.repeatCount}×",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "${topic.subtopics.size} subtopics",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onPlayTopic,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("play_topic_${topic.id}")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Start solving ${topic.name}")
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse subtopics" else "Expand subtopics"
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    topic.subtopics.forEachIndexed { idx, sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onPlayTopic)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SubdirectoryArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(sub, style = MaterialTheme.typography.bodyMedium)
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayCircleOutline,
                                contentDescription = "Solve $sub",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        if (idx < topic.subtopics.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}
