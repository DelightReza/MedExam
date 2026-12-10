package com.medexam.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.medexam.app.data.local.CustomPresetEntity
import com.medexam.app.data.seed.MedicalSubjectsData
import com.medexam.app.domain.*
import com.medexam.app.ui.viewmodel.MedExamUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomModuleScreen(
    uiState: MedExamUiState,
    matchingPoolCount: Int,
    onUpdateConfig: ((CustomModuleConfig) -> CustomModuleConfig) -> Unit,
    onSavePreset: (String) -> Unit,
    onApplyPreset: (CustomPresetEntity) -> Unit,
    onDeletePreset: (String) -> Unit,
    onStartModule: () -> Unit
) {
    val cfg = uiState.customConfig
    var showPresetsSheet by remember { mutableStateOf(false) }
    var showSubjectsDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("Custom Module") },
                actions = {
                    TextButton(
                        onClick = { showPresetsSheet = true },
                        modifier = Modifier.testTag("custom_saved_presets_button")
                    ) {
                        Text("Saved Presets")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (matchingPoolCount == 0) {
                        Text(
                            text = "No questions match your current filters. Broaden year range or tags to continue.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedIconButton(
                            onClick = { onSavePreset(cfg.name) },
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("custom_save_preset_icon")
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save module preset")
                        }
                        Button(
                            onClick = onStartModule,
                            enabled = matchingPoolCount > 0,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("create_start_module_button")
                        ) {
                            Text("Create & Start Module")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Sticky Live Pool Indicator (Secondary Container Banner)
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = "$matchingPoolCount matching questions available",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.testTag("live_pool_count_text")
                        )
                    }
                    Text(
                        text = "Session: ${minOf(cfg.questionCount, matchingPoolCount)} Qs",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Card 1: Module Name & Length
                item {
                    ConfigCard(title = "Module Name & Length") {
                        OutlinedTextField(
                            value = cfg.name,
                            onValueChange = { txt -> onUpdateConfig { it.copy(name = txt) } },
                            label = { Text("Module Name (Optional)") },
                            placeholder = { Text("e.g., Sunday High-Yield Rapid Drill") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_module_name_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Question Count", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "${cfg.questionCount} Qs",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = cfg.questionCount.toFloat(),
                            onValueChange = { v -> onUpdateConfig { it.copy(questionCount = (v.toInt() / 5) * 5) } },
                            valueRange = 10f..200f,
                            steps = 37
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 25, 50, 100).forEach { count ->
                                SuggestionChip(
                                    onClick = { onUpdateConfig { it.copy(questionCount = count) } },
                                    label = { Text("$count") }
                                )
                            }
                        }
                    }
                }

                // Card 2: Mode
                item {
                    ConfigCard(title = "Exam Mode") {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                SessionMode.PRACTICE to "Practice Mode",
                                SessionMode.CBT_TIMED to "Timed Test Mode"
                            ).forEachIndexed { idx, (mode, label) ->
                                SegmentedButton(
                                    shape = SegmentedButtonDefaults.itemShape(idx, 2),
                                    selected = cfg.mode == mode,
                                    onClick = { onUpdateConfig { it.copy(mode = mode) } }
                                ) {
                                    Text(label)
                                }
                            }
                        }
                    }
                }

                // Card 3: Exams & Years
                item {
                    ConfigCard(title = "Exams & Years (${cfg.minYear} – ${cfg.maxYear})") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExamType.entries.forEach { exam ->
                                val selected = exam in cfg.exams
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateConfig {
                                            it.copy(exams = if (selected) it.exams - exam else it.exams + exam)
                                        }
                                    },
                                    label = { Text(exam.displayName) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }
                        RangeSlider(
                            value = cfg.minYear.toFloat()..cfg.maxYear.toFloat(),
                            onValueChange = { r ->
                                onUpdateConfig { it.copy(minYear = r.start.toInt(), maxYear = r.endInclusive.toInt()) }
                            },
                            valueRange = 2018f..2026f,
                            steps = 7
                        )
                    }
                }

                // Card 4: Attempt Status
                item {
                    ConfigCard(title = "Attempt Status") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AttemptStatusFilter.entries.forEach { status ->
                                val selected = status in cfg.statuses
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateConfig {
                                            it.copy(statuses = if (selected) it.statuses - status else it.statuses + status)
                                        }
                                    },
                                    label = { Text(status.label) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }
                    }
                }

                // Card 5: Subjects & Topics
                item {
                    val summary = when {
                        cfg.subjectIds.isEmpty() -> "All 19 Subjects"
                        else -> "${cfg.subjectIds.size} Selected"
                    }
                    Card(
                        onClick = { showSubjectsDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_subjects_selector")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Subjects & Topics", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Select subjects and topics")
                        }
                    }
                }

                // Card 6: Question Format
                item {
                    ConfigCard(title = "Question Format") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuestionFormat.entries.forEach { fmt ->
                                val selected = fmt in cfg.formats
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateConfig {
                                            it.copy(formats = if (selected) it.formats - fmt else it.formats + fmt)
                                        }
                                    },
                                    label = { Text(fmt.label) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }
                    }
                }

                // Card 7: High-Yield Tags
                item {
                    ConfigCard(title = "High-Yield Tags") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MedicalSubjectsData.allHighYieldTags.forEach { tag ->
                                val selected = tag in cfg.highYieldTags
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateConfig {
                                            it.copy(highYieldTags = if (selected) it.highYieldTags - tag else it.highYieldTags + tag)
                                        }
                                    },
                                    label = { Text(tag) }
                                )
                            }
                        }
                    }
                }

                // Card 8: Difficulty (Multi-select Segmented Button)
                item {
                    ConfigCard(title = "Difficulty") {
                        MultiChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            Difficulty.entries.forEachIndexed { idx, diff ->
                                val checked = diff in cfg.difficulties
                                SegmentedButton(
                                    shape = SegmentedButtonDefaults.itemShape(idx, Difficulty.entries.size),
                                    checked = checked,
                                    onCheckedChange = {
                                        onUpdateConfig {
                                            val next = if (checked) it.difficulties - diff else it.difficulties + diff
                                            it.copy(difficulties = next.ifEmpty { setOf(diff) })
                                        }
                                    }
                                ) {
                                    Text(diff.label)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPresetsSheet) {
        SavedPresetsBottomSheet(
            presets = uiState.customPresets,
            onApply = {
                showPresetsSheet = false
                onApplyPreset(it)
            },
            onDelete = onDeletePreset,
            onDismiss = { showPresetsSheet = false }
        )
    }

    if (showSubjectsDialog) {
        SubjectsTriStateDialog(
            selectedSubjectIds = cfg.subjectIds,
            onConfirm = { ids ->
                onUpdateConfig { it.copy(subjectIds = ids) }
                showSubjectsDialog = false
            },
            onDismiss = { showSubjectsDialog = false }
        )
    }
}

@Composable
private fun ConfigCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedPresetsBottomSheet(
    presets: List<CustomPresetEntity>,
    onApply: (CustomPresetEntity) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Saved Module Presets", style = MaterialTheme.typography.titleLarge)
            if (presets.isEmpty()) {
                Text(
                    "No saved presets yet. Configure a module and tap the bookmark icon to save it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                presets.forEach { preset ->
                    Card(
                        onClick = { onApply(preset) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${preset.questionCount} Qs · ${if (preset.isTimedMode) "Timed" else "Practice"} · ${preset.minYear}–${preset.maxYear}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDelete(preset.presetId) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete preset")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubjectsTriStateDialog(
    selectedSubjectIds: Set<String>,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val allIds = remember { MedicalSubjectsData.allSubjects.map { it.id }.toSet() }
    var working by remember(selectedSubjectIds) {
        mutableStateOf(if (selectedSubjectIds.isEmpty()) allIds else selectedSubjectIds)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Select Subjects (${working.size}/19)") },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                onConfirm(if (working.size == allIds.size) emptySet() else working)
                            }
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tri-State Master Select All Row
                item {
                    val masterState = when {
                        working.size == allIds.size -> ToggleableState.On
                        working.isEmpty() -> ToggleableState.Off
                        else -> ToggleableState.Indeterminate
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                working = if (working.size == allIds.size) emptySet() else allIds
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TriStateCheckbox(
                            state = masterState,
                            onClick = {
                                working = if (working.size == allIds.size) emptySet() else allIds
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("All 19 MBBS Subjects", style = MaterialTheme.typography.titleMedium)
                    }
                    HorizontalDivider()
                }

                // Group by Category with Tri-State category toggle
                listOf(SubjectCategory.PRE, SubjectCategory.PARA, SubjectCategory.CLINICAL).forEach { cat ->
                    val catSubjects = MedicalSubjectsData.allSubjects.filter { it.category == cat }
                    val catIds = catSubjects.map { it.id }.toSet()
                    val catState = when {
                        catIds.all { it in working } -> ToggleableState.On
                        catIds.none { it in working } -> ToggleableState.Off
                        else -> ToggleableState.Indeterminate
                    }
                    item(key = "cat_${cat.name}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    working = if (catState == ToggleableState.On) working - catIds else working + catIds
                                }
                                .padding(top = 8.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TriStateCheckbox(
                                state = catState,
                                onClick = {
                                    working = if (catState == ToggleableState.On) working - catIds else working + catIds
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${cat.label}-Clinical Subjects",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    items(catSubjects, key = { it.id }) { subject ->
                        val checked = subject.id in working
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    working = if (checked) working - subject.id else working + subject.id
                                }
                                .padding(start = 24.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    working = if (checked) working - subject.id else working + subject.id
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(subject.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}
