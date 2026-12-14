package com.medexam.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.medexam.app.data.seed.MedicalSubjectsData
import com.medexam.app.domain.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GlobalFilterModalBottomSheet(
    currentFilter: QuestionFilterState,
    matchingCount: Int,
    onDraftFilterChange: (QuestionFilterState) -> Unit,
    onApply: (QuestionFilterState) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(currentFilter) { mutableStateOf(currentFilter) }
    LaunchedEffect(draft) {
        onDraftFilterChange(draft)
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Filter Questions",
                    style = MaterialTheme.typography.titleLarge
                )
                TextButton(
                    onClick = { draft = QuestionFilterState() },
                    modifier = Modifier.testTag("filter_reset_all_button")
                ) {
                    Text("Reset All")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // Scrollable 5 dimensions + Sort By
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // 1. Exam & Year
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Exam & Year (${draft.minYear} – ${draft.maxYear})", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExamType.entries.forEach { exam ->
                            val selected = exam in draft.exams
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    draft = draft.copy(
                                        exams = if (selected) draft.exams - exam else draft.exams + exam
                                    )
                                },
                                label = { Text(exam.displayName) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                    RangeSlider(
                        value = draft.minYear.toFloat()..draft.maxYear.toFloat(),
                        onValueChange = { range ->
                            draft = draft.copy(
                                minYear = range.start.toInt(),
                                maxYear = range.endInclusive.toInt()
                            )
                        },
                        valueRange = 2018f..2026f,
                        steps = 7
                    )
                }

                // 2. Subject & Topic
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Subjects", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MedicalSubjectsData.allSubjects.forEach { subj ->
                            val selected = subj.id in draft.subjectIds
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    draft = draft.copy(
                                        subjectIds = if (selected) draft.subjectIds - subj.id else draft.subjectIds + subj.id
                                    )
                                },
                                label = { Text(subj.shortName) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                }

                // 3. Status
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Attempt Status", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AttemptStatusFilter.entries.forEach { status ->
                            val selected = status in draft.statuses
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    draft = draft.copy(
                                        statuses = if (selected) draft.statuses - status else draft.statuses + status
                                    )
                                },
                                label = { Text(status.label) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                }

                // 4. Question Format
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Question Format", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuestionFormat.entries.forEach { fmt ->
                            val selected = fmt in draft.formats
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    draft = draft.copy(
                                        formats = if (selected) draft.formats - fmt else draft.formats + fmt
                                    )
                                },
                                label = { Text(fmt.label) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                }

                // 5. High-Yield Tags
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("High-Yield Tags", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MedicalSubjectsData.allHighYieldTags.forEach { tag ->
                            val selected = tag in draft.highYieldTags
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    draft = draft.copy(
                                        highYieldTags = if (selected) draft.highYieldTags - tag else draft.highYieldTags + tag
                                    )
                                },
                                label = { Text(tag) }
                            )
                        }
                    }
                }

                // Sort By
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sort By", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuestionSortOption.entries.forEach { sort ->
                            FilterChip(
                                selected = draft.sortBy == sort,
                                onClick = { draft = draft.copy(sortBy = sort) },
                                label = { Text(sort.label) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Sticky Footer
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 2.dp
            ) {
                Button(
                    onClick = { onApply(draft) },
                    enabled = matchingCount > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .heightIn(min = 52.dp)
                        .testTag("filter_apply_button")
                ) {
                    Text("Apply · Show $matchingCount Questions")
                }
            }
        }
    }
}
