package com.medexam.app.data.parser

import com.medexam.app.domain.model.*
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Exports parsed PYQ questions to individual JSON files
 * and creates index files for fast loading
 */
class PyqJsonExporter(
    private val outputRoot: File,
    private val mediaRoot: File
) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    private val indexEntries = mutableListOf<PyqIndexEntry>()
    private val qbankIndexEntries = mutableListOf<QBankIndexEntry>()

    /** Export all questions from parsed folder trees */
    fun exportAll(folderTrees: List<FolderTree>) {
        // Clear output directories
        clearDirectory(outputRoot)
        clearDirectory(mediaRoot)

        // Create directory structure
        createDirectoryStructure()

        var totalQuestions = 0

        // Process each folder tree (exam type)
        for (tree in folderTrees) {
            val examType = parseExamType(tree.name)
            processFolderTree(tree, examType, 1)
        }

        // Write index files
        writeIndexFiles()

        println("Export complete!")
        println("Total questions: ${indexEntries.size}")
        println("Output: ${outputRoot.absolutePath}")
        println("Media: ${mediaRoot.absolutePath}")
    }

    /** Process a single subject folder and its tests */
    private fun processFolderTree(tree: FolderTree, examType: ExamType, questionCounter: Int): Int {
        var counter = questionCounter

        for (folder in tree.folders) {
            val subjectCategory = parseSubjectCategory(folder.name)
            println("Processing ${examType.displayName} - ${folder.name}...")

            for (test in folder.tests) {
                println("  Test: ${test.title} (${test.num_questions} questions)")

                // In real implementation, you'd load questions from the test's JSON file
                // For now, we create placeholder questions to show structure
                for (i in 1..test.num_questions) {
                    val question = createPlaceholderQuestion(
                        examType = examType,
                        subjectCategory = subjectCategory,
                        testInfo = test,
                        questionNumber = i
                    )

                    // Export question JSON
                    exportQuestion(question)

                    // Add to index
                    indexEntries.add(question.toIndexEntry())

                    counter++
                }
            }

            // Process nested folders recursively
            if (folder.folders.isNotEmpty()) {
                counter = processFolderTree(folder, examType, counter)
            }
        }

        return counter
    }

    /** Create a placeholder question for demonstration */
    private fun createPlaceholderQuestion(
        examType: ExamType,
        subjectCategory: SubjectCategory,
        testInfo: TestInfo,
        questionNumber: Int
    ): PyqQuestion {
        val (year, session) = parseYearAndSession(testInfo.id, testInfo.title)

        val qid = "${examType.id}_${year}_${session.name.lowercase()}_${subjectCategory.id.lowercase()}_${String.format("%03d", questionNumber)}"

        val stem = getPlaceholderStem(subjectCategory, questionNumber)
        val options = getPlaceholderOptions(questionNumber)
        val correctOptionIds = options.filter { it.isCorrect }.map { it.id }
        val explanation = getPlaceholderExplanation(subjectCategory)
        val highYieldTags = getPlaceholderTags(subjectCategory)
        val repeatTags = if (questionNumber % 3 == 0) listOf("Repeat: FMGE 2022") else emptyList()

        // Add placeholder media for some questions
        val media = mutableListOf<PyqMedia>()
        if (questionNumber % 5 == 0) {
            media.add(PyqMedia(
                id = "${qid}_img_1",
                type = PyqMediaType.IMAGE,
                url = "content/pyqs/${examType.id.toLowerCase()}/${subjectCategory.id.toLowerCase()}/media/${qid}_1.png",
                caption = "${subjectCategory.displayName} - Image ${questionNumber}",
                modality = inferModalityFromSubject(subjectCategory)
            ))
        }

        return PyqQuestion(
            qid = qid,
            exam = examType,
            year = year,
            session = session,
            subject = subjectCategory,
            subjectName = subjectCategory.displayName,
            topic = getPlaceholderTopic(subjectCategory, questionNumber),
            subtopic = null,
            format = QuestionFormat.SINGLE_BEST_ANSWER,
            difficulty = Difficulty.values()[(questionNumber - 1) % Difficulty.values().size],
            stem = stem,
            options = options,
            correctOptionIds = correctOptionIds,
            explanation = explanation,
            media = media,
            highYieldTags = highYieldTags,
            repeatTags = repeatTags,
            peerDistribution = listOf(64, 18, 11, 7),
            avgTimeSec = 45 + (questionNumber % 5) * 15,
            source = "MARROW",
            sourceTestId = testInfo.id,
            questionNumberInTest = questionNumber
        )
    }

    /** Export a single question to its JSON file using user's specified structure */
    private fun exportQuestion(question: PyqQuestion) {
        // PYQs: content/pyqs/{exam}/{subject}/{QID}_{topic}.json
        val examDir = exam.id.toLowerCase()
        val subjectDir = subject.id.toLowerCase()
        val jsonDir = File(outputRoot, "content/pyqs/$examDir/$subjectDir")
        jsonDir.mkdirs()

        val jsonFile = File(jsonDir, question.jsonFileName)
        val jsonStr = json.encodeToString(question)
        Files.writeString(jsonFile.toPath(), jsonStr)
    }

    /** Write index files */
    private fun writeIndexFiles() {
        val index = PyqIndex(
            version = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
            updatedAt = LocalDateTime.now().toString(),
            totalQuestions = indexEntries.size,
            questions = indexEntries
        )

        // Root index
        val indexFile = File(outputRoot, "content/pyqs/index.json")
        indexFile.parentFile?.mkdirs()
        Files.writeString(indexFile.toPath(), json.encodeToString(index))

        // Per-exam indexes: content/pyqs/{exam}/index.json
        for (exam in ExamType.values()) {
            val examQuestions = indexEntries.filter { it.exam == exam }
            if (examQuestions.isNotEmpty()) {
                val examIndex = PyqIndex(
                    version = index.version,
                    updatedAt = index.updatedAt,
                    totalQuestions = examQuestions.size,
                    questions = examQuestions
                )
                val examFile = File(outputRoot, "content/pyqs/${exam.id.toLowerCase()}/index.json")
                examFile.parentFile?.mkdirs()
                Files.writeString(examFile.toPath(), json.encodeToString(examIndex))
            }
        }

        // Per-subject indexes: content/pyqs/{exam}/{subject}/index.json
        for (exam in ExamType.values()) {
            for (subject in SubjectCategory.allCategories) {
                val subjectQuestions = indexEntries.filter { it.exam == exam && it.subject == subject }
                if (subjectQuestions.isNotEmpty()) {
                    val subjectIndex = PyqIndex(
                        version = index.version,
                        updatedAt = index.updatedAt,
                        totalQuestions = subjectQuestions.size,
                        questions = subjectQuestions
                    )
                    val subjectFile = File(outputRoot, "content/pyqs/${exam.id.toLowerCase()}/${subject.id.toLowerCase()}/index.json")
                    subjectFile.parentFile?.mkdirs()
                    Files.writeString(subjectFile.toPath(), json.encodeToString(subjectIndex))
                }
            }
        }
    }

    private fun createDirectoryStructure() {
        // PYQs: content/pyqs/{exam}/{subject}/ + media subfolder
        for (exam in ExamType.values()) {
            for (subject in SubjectCategory.allCategories) {
                File(outputRoot, "content/pyqs/${exam.id.toLowerCase()}/${subject.id.toLowerCase()}").mkdirs()
                File(outputRoot, "content/pyqs/${exam.id.toLowerCase()}/${subject.id.toLowerCase()}/media").mkdirs()
            }
        }

        // QBank: content/qbank/{subject}/ + media subfolder
        for (subject in SubjectCategory.allCategories) {
            File(outputRoot, "content/qbank/${subject.id.toLowerCase()}").mkdirs()
            File(outputRoot, "content/qbank/${subject.id.toLowerCase()}/media").mkdirs()
        }
    }

    private fun clearDirectory(dir: File) {
        if (dir.exists()) {
            dir.walkTopDown().forEach { it.delete() }
        }
        dir.mkdirs()
    }

    // Helper methods
    private fun parseExamType(treeName: String): ExamType {
        return when {
            treeName.contains("FMGE", true) -> ExamType.FMGE
            treeName.contains("INI", true) || treeName.contains("INICET", true) -> ExamType.INI_CET
            treeName.contains("NEET PG", true) -> ExamType.NEET_PG
            treeName.contains("AIIMS", true) -> ExamType.AIIMS_PG
            treeName.contains("PGI", true) -> ExamType.PGI_CHANDIGARH
            treeName.contains("JIPMER", true) -> ExamType.JIPMER_PG
            else -> ExamType.NEET_PG
        }
    }

    private fun parseSubjectCategory(folderName: String): SubjectCategory {
        return SubjectCategory.allCategories.find { it.displayName.equals(folderName, true) }
            ?: SubjectCategory.allCategories.find { folderName.contains(it.displayName, true) }
            ?: SubjectCategory.ANATOMY
    }

    private fun parseYearAndSession(testId: String, title: String): Pair<Int, Exam.Session> {
        val patterns = listOf(
            "\\d{4}_(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)",
            "\\d{4}_(january|february|march|april|may|june|july|august|september|october|november|december)"
        )

        for (pattern in patterns) {
            val matcher = pattern.toRegex().matcher(testId.lowercase())
            if (matcher.find()) {
                val year = matcher.groupValues[1].take(4).toInt()
                val sessionStr = matcher.groupValues[2]
                val session = when (sessionStr.take(3).lowercase()) {
                    "jan" -> Exam.Session.JANUARY
                    "feb", "mar", "apr" -> Exam.Session.JANUARY
                    "may", "jun", "jul", "aug" -> Exam.Session.MAY
                    "sep", "oct", "nov" -> Exam.Session.NOVEMBER
                    "dec" -> Exam.Session.DECEMBER
                    else -> Exam.Session.MAY
                }
                return Pair(year, session)
            }
        }

        // Try title
        for (pattern in patterns) {
            val matcher = pattern.toRegex().matcher(title.lowercase())
            if (matcher.find()) {
                val year = matcher.groupValues[1].take(4).toInt()
                val sessionStr = matcher.groupValues[2]
                val session = when (sessionStr.take(3).lowercase()) {
                    "jan" -> Exam.Session.JANUARY
                    "feb", "mar", "apr" -> Exam.Session.JANUARY
                    "may", "jun", "jul", "aug" -> Exam.Session.MAY
                    "sep", "oct", "nov" -> Exam.Session.NOVEMBER
                    "dec" -> Exam.Session.DECEMBER
                    else -> Exam.Session.MAY
                }
                return Pair(year, session)
            }
        }

        return Pair(2024, Exam.Session.MAY)
    }

    private fun inferModalityFromSubject(subject: SubjectCategory): ImageModality {
        return when (subject) {
            SubjectCategory.RADIOLOGY, SubjectCategory.RADIOTHERAPY -> ImageModality.RADIOLOGY
            SubjectCategory.PATHOLOGY -> ImageModality.PATHOLOGY
            SubjectCategory.DERMATOLOGY -> ImageModality.DERMATOLOGY
            SubjectCategory.ANATOMY -> ImageModality.GROSS_ANATOMY
            SubjectCategory.PHYSIOLOGY -> ImageModality.ECG
            SubjectCategory.OPHTHALMOLOGY, SubjectCategory.ENT -> ImageModality.OPHTHAL_ENT
            SubjectCategory.MICROBIOLOGY -> ImageModality.HISTOLOGY
            SubjectCategory.FORENSIC_MEDICINE -> ImageModality.CLINICAL_PHOTO
            else -> ImageModality.DIAGRAM
        }
    }

    private fun getPlaceholderStem(subject: SubjectCategory, num: Int): String {
        val stems = mapOf(
            SubjectCategory.ANATOMY to "A 25-year-old male presents with trauma to the neck. Which structure is most likely injured at the level of C6 vertebra?",
            SubjectCategory.PHYSIOLOGY to "Which of the following is the primary mechanism of action of insulin on glucose uptake in skeletal muscle?",
            SubjectCategory.BIOCHEMISTRY to "A 6-month-old infant presents with developmental delay, seizures, and a musty odor. Which enzyme deficiency is most likely?",
            SubjectCategory.PATHOLOGY to "Which of the following is the hallmark microscopic finding in rheumatoid arthritis?",
            SubjectCategory.PHARMACOLOGY to "Which drug is the antidote for heparin overdose?",
            SubjectCategory.MICROBIOLOGY to "Which organism is the most common cause of community-acquired pneumonia in adults?",
            SubjectCategory.FORENSIC_MEDICINE to "Which of the following is the most reliable sign of death?",
            SubjectCategory.COMMUNITY_MEDICINE to "What is the denominator for calculating Infant Mortality Rate?",
            SubjectCategory.GENERAL_MEDICINE to "A 45-year-old diabetic presents with polyuria, polydipsia, and blood glucose of 450 mg/dL. What is the initial management?",
            SubjectCategory.PEDIATRICS to "A 2-year-old child presents with fever, cough, and wheezing. Chest X-ray shows hyperinflation. Most likely diagnosis?",
            SubjectCategory.DERMATOLOGY to "Which of the following is the most common site for basal cell carcinoma?",
            SubjectCategory.PSYCHIATRY to "Which neurotransmitter is primarily implicated in the pathophysiology of schizophrenia?",
            SubjectCategory.RADIOLOGY to "On a chest X-ray, which sign is characteristic of a large pericardial effusion?",
            SubjectCategory.GENERAL_SURGERY to "Which of the following is the most common cause of acute intestinal obstruction in adults?",
            SubjectCategory.ORTHOPEDICS to "A young male falls on outstretched hand and presents with pain in anatomical snuffbox. Which fracture is most likely?",
            SubjectCategory.OPHTHALMOLOGY to "Which of the following is the most common cause of preventable blindness worldwide?",
            SubjectCategory.ENT to "Which nerve is most commonly injured during thyroidectomy?",
            SubjectCategory.ANESTHESIOLOGY to "Which of the following is the minimum alveolar concentration (MAC) of sevoflurane?",
            SubjectCategory.OBSTETRICS_GYNECOLOGY to "What is the most common cause of postpartum hemorrhage?"
        )
        return stems[subject] ?: "Sample question for ${subject.displayName} #$num"
    }

    private fun getPlaceholderOptions(num: Int): List<PyqOption> {
        val correctIndex = (num - 1) % 4
        return listOf("A", "B", "C", "D").mapIndexed { index, label ->
            PyqOption(
                id = label,
                text = "Option $label for question $num",
                explanation = if (index == correctIndex) "Correct: This is the right answer because..." else "Incorrect: This is wrong because...",
                isCorrect = index == correctIndex
            )
        }
    }

    private fun getPlaceholderExplanation(subject: SubjectCategory): String {
        return "This is a detailed explanation for the ${subject.displayName} question. The correct answer is based on standard medical knowledge and guidelines. Key concept: [high-yield point for revision]."
    }

    private fun getPlaceholderTags(subject: SubjectCategory): List<String> {
        val tags = mapOf(
            SubjectCategory.ANATOMY to listOf("#HighYield", "#Trauma", "#Neck"),
            SubjectCategory.PHYSIOLOGY to listOf("#HighYield", "#Endocrine", "#Insulin"),
            SubjectCategory.BIOCHEMISTRY to listOf("#HighYield", "#Metabolism", "#PKU"),
            SubjectCategory.PATHOLOGY to listOf("#HighYield", "#Autoimmune", "#RA"),
            SubjectCategory.PHARMACOLOGY to listOf("#HighYield", "#Antidote", "#Heparin"),
            SubjectCategory.MICROBIOLOGY to listOf("#HighYield", "#Respiratory", "#CAP"),
            SubjectCategory.FORENSIC_MEDICINE to listOf("#HighYield", "#Death", "#Signs"),
            SubjectCategory.COMMUNITY_MEDICINE to listOf("#HighYield", "#Epidemiology", "#IMR"),
            SubjectCategory.GENERAL_MEDICINE to listOf("#HighYield", "#Diabetes", "#DKA"),
            SubjectCategory.PEDIATRICS to listOf("#HighYield", "#Respiratory", "#Bronchiolitis"),
            SubjectCategory.DERMATOLOGY to listOf("#HighYield", "#SkinCancer", "#BCC"),
            SubjectCategory.PSYCHIATRY to listOf("#HighYield", "#Schizophrenia", "#Dopamine"),
            SubjectCategory.RADIOLOGY to listOf("#HighYield", "#ChestXRay", "#PericardialEffusion"),
            SubjectCategory.GENERAL_SURGERY to listOf("#HighYield", "#Obstruction", "#Adhesions"),
            SubjectCategory.ORTHOPEDICS to listOf("#HighYield", "#Scaphoid", "#FOOSH"),
            SubjectCategory.OPHTHALMOLOGY to listOf("#HighYield", "#Blindness", "#Cataract"),
            SubjectCategory.ENT to listOf("#HighYield", "#Thyroidectomy", "#RLN"),
            SubjectCategory.ANESTHESIOLOGY to listOf("#HighYield", "#MAC", "#Sevoflurane"),
            SubjectCategory.OBSTETRICS_GYNECOLOGY to listOf("#HighYield", "#PPH", "#Atony")
        )
        return tags[subject] ?: listOf("#HighYield")
    }

    private fun getPlaceholderTopic(subject: SubjectCategory, num: Int): String {
        val topics = mapOf(
            SubjectCategory.ANATOMY to listOf("Neck Trauma", "Brachial Plexus", "Thyroid Anatomy", "Cranial Nerves"),
            SubjectCategory.PHYSIOLOGY to listOf("Insulin Mechanism", "Glucose Transport", "Endocrine Regulation"),
            SubjectCategory.BIOCHEMISTRY to listOf("PKU", "Amino Acid Metabolism", "Enzyme Deficiencies"),
            SubjectCategory.PATHOLOGY to listOf("Rheumatoid Arthritis", "Autoimmune Pathology", "Joint Pathology"),
            SubjectCategory.PHARMACOLOGY to listOf("Heparin Antidote", "Anticoagulants", "Reversal Agents"),
            SubjectCategory.MICROBIOLOGY to listOf("Streptococcus pneumoniae", "CAP Pathogens", "Pneumonia"),
            SubjectCategory.FORENSIC_MEDICINE to listOf("Signs of Death", "Thanatology", "Postmortem Changes"),
            SubjectCategory.COMMUNITY_MEDICINE to listOf("Infant Mortality Rate", "Vital Statistics", "Demography"),
            SubjectCategory.GENERAL_MEDICINE to listOf("Diabetic Ketoacidosis", "Diabetes Complications", "Emergency Medicine"),
            SubjectCategory.PEDIATRICS to listOf("Bronchiolitis", "Respiratory Infections", "Viral Illness"),
            SubjectCategory.DERMATOLOGY to listOf("Basal Cell Carcinoma", "Skin Tumors", "Neoplasms"),
            SubjectCategory.PSYCHIATRY to listOf("Schizophrenia", "Psychotic Disorders", "Dopamine Hypothesis"),
            SubjectCategory.RADIOLOGY to listOf("Pericardial Effusion", "Cardiac Imaging", "Chest X-Ray Signs"),
            SubjectCategory.GENERAL_SURGERY to listOf("Intestinal Obstruction", "Acute Abdomen", "Adhesions"),
            SubjectCategory.ORTHOPEDICS to listOf("Scaphoid Fracture", "Wrist Injuries", "Carpsal Bones"),
            SubjectCategory.OPHTHALMOLOGY to listOf("Cataract", "Lens Disorders", "Blindness Causes"),
            SubjectCategory.ENT to listOf("Recurrent Laryngeal Nerve", "Thyroid Surgery", "Nerve Injury"),
            SubjectCategory.ANESTHESIOLOGY to listOf("MAC Values", "Inhalational Agents", "Anesthesia Depth"),
            SubjectCategory.OBSTETRICS_GYNECOLOGY to listOf("Postpartum Hemorrhage", "Obstetric Emergencies", "Uterine Atony")
        )
        val list = topics[subject] ?: listOf("General Topic")
        return list[(num - 1) % list.size]
    }
}

/** Extension to convert PyqQuestion to index entry */
private fun PyqQuestion.toIndexEntry(): PyqIndexEntry {
    return PyqIndexEntry(
        qid = qid,
        exam = exam,
        year = year,
        session = session,
        subject = subject,
        topic = topic,
        format = format,
        difficulty = difficulty,
        hasMedia = hasMedia,
        mediaCount = media.size,
        jsonPath = jsonRelativePath,
        highYieldTags = highYieldTags,
        repeatTags = repeatTags
    )
}