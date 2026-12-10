package com.medexam.app.data.remote

import android.content.Context
import com.medexam.app.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class GitHubSyncBundle(
    val version: String,
    val updatedAt: String,
    val questions: List<CachedQuestionEntity>,
    val papers: List<CachedPaperEntity>,
    val flashcards: List<FlashcardEntity>,
    val images: List<CachedImageBankEntity>
)

private data class QuestionIndexPointer(
    val jsonPath: String,
    val sourceType: String,
    val packId: String
)

class GitHubContentService {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    /**
     * Loads the pre-packaged JSON content from APK assets (packaged directly from /content/)
     * supporting:
     *   - content/{subject}/{fmge,inicet,neetpg}/{year}/QID_*.json (via content/pyqs_index.json)
     *   - content/{subject}/qbank/QID_*.json (via content/qbank_index.json)
     *   - content/{subject}/flashcards/fc_*.json (via content/flashcards_index.json)
     *   - content/papers/{fmge,inicet,neetpg}.json (via papersPaths in manifest.json)
     * and legacy bulk packs if present.
     */
    suspend fun loadBundledContent(context: Context): Result<GitHubSyncBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val manifestText = readAssetString(context, "manifest.json")
            val manifest = JSONObject(manifestText)
            val version = manifest.optString("version", "1.0.0")
            val updatedAt = manifest.optString("updatedAt", "")

            val rawQuestions = mutableListOf<CachedQuestionEntity>()

            // 1. Load per-QID PYQ and QBank index files
            val indexSpecs = listOf(
                manifest.optString("pyqsIndexPath").ifBlank { "content/pyqs_index.json" } to "PYQ",
                manifest.optString("qbankIndexPath").ifBlank { "content/qbank_index.json" } to "QBANK"
            )
            for ((rawIndexPath, defaultSource) in indexSpecs) {
                val assetIndexPath = stripContentPrefix(rawIndexPath)
                val indexText = runCatching { readAssetString(context, assetIndexPath) }.getOrNull() ?: continue
                val pointers = parseQuestionIndexPointers(indexText, defaultSource)
                for (pointer in pointers) {
                    val assetQuestionPath = stripContentPrefix(pointer.jsonPath)
                    if (assetQuestionPath.isBlank()) continue
                    val qJson = runCatching { readAssetString(context, assetQuestionPath) }.getOrNull() ?: continue
                    rawQuestions += parseQuestionsJson(
                        rawJson = qJson,
                        rawBase = null,
                        defaultPackId = pointer.packId,
                        defaultSourceType = pointer.sourceType
                    )
                }
            }

            // 2. Also load any legacy bulk questionPacks if listed in manifest.json
            val packs = manifest.optJSONArray("questionPacks") ?: JSONArray()
            for (i in 0 until packs.length()) {
                val pack = packs.optJSONObject(i) ?: continue
                val packId = pack.optString("id", "pack_$i")
                val packPath = stripContentPrefix(pack.optString("path"))
                val packSourceType = pack.optString("sourceType")
                if (packPath.isNotBlank()) {
                    val packText = runCatching { readAssetString(context, packPath) }.getOrNull() ?: continue
                    rawQuestions += parseQuestionsJson(
                        rawJson = packText,
                        rawBase = null,
                        defaultPackId = packId,
                        defaultSourceType = packSourceType
                    )
                }
            }

            val dedupedQuestions = deduplicateQuestions(rawQuestions)

            // 3. Load split exam papers via papersIndexPath (content/papers/index.json), papersPaths, or legacy papersPath
            val paperFilePaths = LinkedHashSet<String>()
            val papersIndexPath = stripContentPrefix(manifest.optString("papersIndexPath"))
            if (papersIndexPath.isNotBlank()) {
                runCatching { readAssetString(context, papersIndexPath) }
                    .getOrNull()
                    ?.let { paperFilePaths += parsePapersIndexPaths(it) }
            }
            paperFilePaths += extractManifestPaths(manifest, "papersPaths", "papersPath")

            val papers = mutableListOf<CachedPaperEntity>()
            for (rawPaperPath in paperFilePaths) {
                val assetPaperPath = stripContentPrefix(rawPaperPath)
                if (assetPaperPath.isBlank()) continue
                val paperText = runCatching { readAssetString(context, assetPaperPath) }.getOrNull() ?: continue
                papers += parsePapersJson(paperText)
            }

            // 4. Load per-file flashcards via flashcardsIndexPath or legacy monolithic flashcardsPath
            val flashcards = mutableListOf<FlashcardEntity>()
            val fcIndexPath = stripContentPrefix(manifest.optString("flashcardsIndexPath"))
            if (fcIndexPath.isNotBlank()) {
                val fcIndexText = runCatching { readAssetString(context, fcIndexPath) }.getOrNull()
                if (fcIndexText != null) {
                    for (fcPath in parseFlashcardIndexPaths(fcIndexText)) {
                        val assetFcPath = stripContentPrefix(fcPath)
                        if (assetFcPath.isBlank()) continue
                        val fcJson = runCatching { readAssetString(context, assetFcPath) }.getOrNull() ?: continue
                        flashcards += parseFlashcardsJson(fcJson)
                    }
                }
            }
            val legacyFlashcardsPath = stripContentPrefix(manifest.optString("flashcardsPath"))
            if (legacyFlashcardsPath.isNotBlank()) {
                runCatching { readAssetString(context, legacyFlashcardsPath) }
                    .getOrNull()
                    ?.let { flashcards += parseFlashcardsJson(it) }
            }

            val imageBankPath = stripContentPrefix(manifest.optString("imageBankPath"))
            val explicitImages = if (imageBankPath.isNotBlank()) {
                runCatching { parseImageBankJson(readAssetString(context, imageBankPath), rawBase = null) }
                    .getOrDefault(emptyList())
            } else emptyList()

            val mergedImages = mergeExplicitAndDerivedImages(explicitImages, dedupedQuestions)

            GitHubSyncBundle(
                version = version,
                updatedAt = updatedAt,
                questions = dedupedQuestions,
                papers = papers.distinctBy { it.id },
                flashcards = flashcards.distinctBy { it.cardId },
                images = mergedImages
            )
        }
    }

    suspend fun fetchRepositoryContent(
        owner: String,
        repo: String,
        branch: String
    ): Result<GitHubSyncBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOwner = owner.trim().ifBlank { "DelightReza" }
            val cleanRepo = repo.trim().ifBlank { "MedExam" }
            val cleanBranch = branch.trim().ifBlank { "main" }
            val rawBase = "https://raw.githubusercontent.com/$cleanOwner/$cleanRepo/$cleanBranch"

            val manifestText = fetchRawString("$rawBase/content/manifest.json")
            val manifest = JSONObject(manifestText)
            val version = manifest.optString("version", "1.0.0")
            val updatedAt = manifest.optString("updatedAt", "")

            val rawQuestions = mutableListOf<CachedQuestionEntity>()

            // 1. Fetch per-QID PYQ and QBank index files concurrently if present in manifest
            val pointers = mutableListOf<QuestionIndexPointer>()
            val indexSpecs = listOf(
                manifest.optString("pyqsIndexPath").trimStart('/') to "PYQ",
                manifest.optString("qbankIndexPath").trimStart('/') to "QBANK"
            )
            for ((indexPath, defaultSource) in indexSpecs) {
                if (indexPath.isBlank()) continue
                val indexText = runCatching { fetchRawString("$rawBase/$indexPath") }.getOrNull() ?: continue
                pointers += parseQuestionIndexPointers(indexText, defaultSource)
            }

            if (pointers.isNotEmpty()) {
                val semaphore = Semaphore(permits = 8)
                val fetchedFromIndexes = coroutineScope {
                    pointers.map { pointer ->
                        async {
                            semaphore.withPermit {
                                val cleanPath = pointer.jsonPath.trimStart('/')
                                if (cleanPath.isBlank()) emptyList()
                                else runCatching {
                                    val qJson = fetchRawString("$rawBase/$cleanPath")
                                    parseQuestionsJson(
                                        rawJson = qJson,
                                        rawBase = rawBase,
                                        defaultPackId = pointer.packId,
                                        defaultSourceType = pointer.sourceType
                                    )
                                }.getOrDefault(emptyList())
                            }
                        }
                    }.awaitAll().flatten()
                }
                rawQuestions += fetchedFromIndexes
            }

            // 2. Fetch bulk subject questionPacks concurrently (e.g., MedMCQA Apache-2.0 subject packs)
            val packs = manifest.optJSONArray("questionPacks") ?: JSONArray()
            val packSpecs = buildList {
                for (i in 0 until packs.length()) {
                    val pack = packs.optJSONObject(i) ?: continue
                    val packId = pack.optString("id", "pack_$i")
                    val packPath = pack.optString("path").trimStart('/')
                    val packSourceType = pack.optString("sourceType")
                    if (packPath.isNotBlank()) {
                        add(Triple(packId, packPath, packSourceType))
                    }
                }
            }
            if (packSpecs.isNotEmpty()) {
                val semaphore = Semaphore(permits = 8)
                val fetchedPacks = coroutineScope {
                    packSpecs.map { (packId, packPath, packSourceType) ->
                        async {
                            semaphore.withPermit {
                                runCatching {
                                    val packText = fetchRawString("$rawBase/$packPath")
                                    parseQuestionsJson(
                                        rawJson = packText,
                                        rawBase = rawBase,
                                        defaultPackId = packId,
                                        defaultSourceType = packSourceType
                                    )
                                }.getOrDefault(emptyList())
                            }
                        }
                    }.awaitAll().flatten()
                }
                rawQuestions += fetchedPacks
            }

            val dedupedQuestions = deduplicateQuestions(rawQuestions)

            val paperFilePaths = LinkedHashSet<String>()
            val papersIndexPath = manifest.optString("papersIndexPath").trimStart('/')
            if (papersIndexPath.isNotBlank()) {
                runCatching { fetchRawString("$rawBase/$papersIndexPath") }
                    .getOrNull()
                    ?.let { paperFilePaths += parsePapersIndexPaths(it) }
            }
            paperFilePaths += extractManifestPaths(manifest, "papersPaths", "papersPath")

            val papers = mutableListOf<CachedPaperEntity>()
            for (rawPaperPath in paperFilePaths) {
                val cleanPaperPath = rawPaperPath.trimStart('/')
                if (cleanPaperPath.isBlank()) continue
                val paperText = runCatching { fetchRawString("$rawBase/$cleanPaperPath") }.getOrNull() ?: continue
                papers += parsePapersJson(paperText)
            }

            val flashcards = mutableListOf<FlashcardEntity>()
            val fcIndexPath = manifest.optString("flashcardsIndexPath").trimStart('/')
            if (fcIndexPath.isNotBlank()) {
                val fcIndexText = runCatching { fetchRawString("$rawBase/$fcIndexPath") }.getOrNull()
                if (fcIndexText != null) {
                    val fcPaths = parseFlashcardIndexPaths(fcIndexText)
                    if (fcPaths.isNotEmpty()) {
                        val semaphore = Semaphore(permits = 8)
                        val fetchedCards = coroutineScope {
                            fcPaths.map { path ->
                                async {
                                    semaphore.withPermit {
                                        val cleanFcPath = path.trimStart('/')
                                        if (cleanFcPath.isBlank()) emptyList()
                                        else runCatching {
                                            parseFlashcardsJson(fetchRawString("$rawBase/$cleanFcPath"))
                                        }.getOrDefault(emptyList())
                                    }
                                }
                            }.awaitAll().flatten()
                        }
                        flashcards += fetchedCards
                    }
                }
            }
            val legacyFlashcardsPath = manifest.optString("flashcardsPath").trimStart('/')
            if (legacyFlashcardsPath.isNotBlank()) {
                runCatching { fetchRawString("$rawBase/$legacyFlashcardsPath") }
                    .getOrNull()
                    ?.let { flashcards += parseFlashcardsJson(it) }
            }

            val imageBankPath = manifest.optString("imageBankPath").trimStart('/')
            val explicitImages = if (imageBankPath.isNotBlank()) {
                runCatching { parseImageBankJson(fetchRawString("$rawBase/$imageBankPath"), rawBase) }.getOrDefault(emptyList())
            } else emptyList()

            val mergedImages = mergeExplicitAndDerivedImages(explicitImages, dedupedQuestions)

            GitHubSyncBundle(
                version = version,
                updatedAt = updatedAt,
                questions = dedupedQuestions,
                papers = papers.distinctBy { it.id },
                flashcards = flashcards.distinctBy { it.cardId },
                images = mergedImages
            )
        }
    }

    private fun extractManifestPaths(
        manifest: JSONObject,
        arrayKey: String,
        singleKey: String
    ): List<String> {
        val result = mutableListOf<String>()
        val arr = manifest.optJSONArray(arrayKey)
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val p = arr.optString(i).trim()
                if (p.isNotBlank()) result.add(p)
            }
        }
        val single = manifest.optString(singleKey).trim()
        if (single.isNotBlank() && single !in result) {
            result.add(single)
        }
        return result
    }

    private fun parsePapersIndexPaths(rawIndexJson: String): List<String> {
        val root = JSONObject(rawIndexJson.trim())
        val arr = root.optJSONArray("exams") ?: root.optJSONArray("papers") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val path = obj.optString("jsonPath").ifBlank { obj.optString("path") }.trim()
                if (path.isNotBlank()) add(path)
            }
        }
    }

    private fun parseFlashcardIndexPaths(rawIndexJson: String): List<String> {
        val root = JSONObject(rawIndexJson.trim())
        val arr = root.optJSONArray("flashcards") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val path = obj.optString("jsonPath").ifBlank { obj.optString("path") }.trim()
                if (path.isNotBlank()) add(path)
            }
        }
    }

    private fun parseQuestionIndexPointers(
        rawIndexJson: String,
        defaultSourceType: String
    ): List<QuestionIndexPointer> {
        val root = JSONObject(rawIndexJson.trim())
        val indexSource = root.optString("sourceType").ifBlank { defaultSourceType }.uppercase()
        val arr = root.optJSONArray("questions") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val path = obj.optString("jsonPath").ifBlank { obj.optString("path") }.trim()
                if (path.isBlank()) continue
                val src = obj.optString("sourceType").ifBlank { indexSource }.uppercase()
                val subject = obj.optString("subjectId").ifBlank { obj.optString("subject") }.lowercase()
                add(
                    QuestionIndexPointer(
                        jsonPath = path,
                        sourceType = src,
                        packId = "${src.lowercase()}_${subject.ifBlank { "general" }}"
                    )
                )
            }
        }
    }

    private fun readAssetString(context: Context, assetPath: String): String {
        return context.assets.open(assetPath).bufferedReader().use { it.readText() }
    }

    private fun stripContentPrefix(path: String): String {
        return path.trim().trimStart('/').removePrefix("content/")
    }

    private fun normalizeSubjectId(raw: String): String {
        return when (raw.trim().lowercase().replace(" ", "_").replace("-", "_")) {
            "general_medicine", "med" -> "medicine"
            "general_surgery", "surg" -> "surgery"
            "community_medicine", "preventive_social_medicine" -> "psm"
            "forensic_medicine", "fmt" -> "forensic"
            "anesthesiology", "anaesthesia", "anaesthesiology" -> "anesthesia"
            "obstetrics_gynecology", "obg", "obs_gynae" -> "obgyn"
            "paediatrics" -> "pediatrics"
            "orthopaedics" -> "orthopedics"
            "otorhinolaryngology" -> "ent"
            "" -> "medicine"
            else -> raw.trim().lowercase()
        }
    }

    private fun resolveImageUri(rawImage: String, rawBase: String?): String? {
        val trimmed = rawImage.trim()
        return when {
            trimmed.isBlank() -> null
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("file://", ignoreCase = true) ||
                trimmed.startsWith("drawable://", ignoreCase = true) ||
                trimmed.startsWith("illustration://", ignoreCase = true) -> trimmed
            !rawBase.isNullOrBlank() -> "$rawBase/${trimmed.trimStart('/')}"
            else -> "file:///android_asset/${stripContentPrefix(trimmed)}"
        }
    }

    private fun mergeExplicitAndDerivedImages(
        explicitImages: List<CachedImageBankEntity>,
        questions: List<CachedQuestionEntity>
    ): List<CachedImageBankEntity> {
        val derivedImages = questions
            .filter { !it.imageUrl.isNullOrBlank() }
            .map { q ->
                CachedImageBankEntity(
                    id = "ibq_${q.id}",
                    title = q.topicName.ifBlank { q.subjectId.replaceFirstChar { c -> c.uppercase() } },
                    modalityName = q.imageModalityName ?: "RADIOLOGY",
                    subjectId = q.subjectId,
                    diagnosis = q.pearlTitle.ifBlank { q.topicName },
                    pearl = q.explanationSummary.take(260),
                    examTag = "${q.examName.replace('_', ' ')} ${q.year}",
                    imageUrl = q.imageUrl.orEmpty(),
                    caption = q.imageCaption ?: q.topicName,
                    linkedQuestionId = q.id
                )
            }
        return (explicitImages + derivedImages).distinctBy { it.linkedQuestionId.ifBlank { it.id } }
    }

    /**
     * Guarantees zero duplicate questions by enforcing uniqueness on both Question ID (qid/id)
     * and normalized clinical stem text.
     */
    fun deduplicateQuestions(questions: List<CachedQuestionEntity>): List<CachedQuestionEntity> {
        val seenIds = HashSet<String>(questions.size)
        val seenStems = HashSet<String>(questions.size)
        val result = ArrayList<CachedQuestionEntity>(questions.size)
        for (q in questions) {
            val normId = q.id.trim().uppercase()
            val normStem = q.stem.lowercase().replace(Regex("\\s+"), " ").trim()
            if (normId.isBlank() || normStem.isBlank()) continue
            if (seenIds.add(normId) && seenStems.add(normStem)) {
                result.add(q)
            }
        }
        return result
    }

    private fun fetchRawString(url: String): String {
        val cacheBustedUrl = "$url?ts=${System.currentTimeMillis() / 60_000L}"
        val request = Request.Builder()
            .url(cacheBustedUrl)
            .header("Accept", "application/json")
            .header("User-Agent", "MedExam-Android/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("GitHub HTTP ${response.code} for $url")
            }
            return response.body?.string()
                ?: throw IOException("Empty response body from $url")
        }
    }

    /**
     * Parses:
     * 1. A single per-QID JSON object (`{ "qid": "...", "stem": "..." }`)
     * 2. A wrapped pack JSON (`{ "questions": [ ... ] }`)
     * 3. A raw JSON array (`[ ... ]`)
     * Supports both MedExam flat option strings and PyqQuestion object options/media schemas.
     */
    fun parseQuestionsJson(
        rawJson: String,
        rawBase: String? = "https://raw.githubusercontent.com/DelightReza/MedExam/main",
        defaultPackId: String = "local_import",
        defaultSourceType: String = ""
    ): List<CachedQuestionEntity> {
        val trimmed = rawJson.trim()
        val arr: JSONArray = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val embedded = root.optJSONArray("questions")
            when {
                embedded != null -> embedded
                root.has("stem") || root.has("qid") || root.has("id") -> JSONArray().put(root)
                else -> JSONArray()
            }
        }

        val now = System.currentTimeMillis()
        val parsed = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("qid").ifBlank { obj.optString("id") }.ifBlank { "${defaultPackId}_q_${i + 1}" }
                val stem = obj.optString("stem").trim()
                if (stem.isBlank()) continue

                // Media: support top-level imageUrl/imagePath/mediaUrl OR media[] array from PyqQuestion schema
                val firstMediaObj = obj.optJSONArray("media")?.optJSONObject(0)
                val rawImage = obj.optString("imageUrl")
                    .ifBlank { obj.optString("mediaUrl") }
                    .ifBlank { obj.optString("imagePath") }
                    .ifBlank { firstMediaObj?.optString("url").orEmpty() }
                val resolvedImageUrl = resolveImageUri(rawImage, rawBase)
                val imageModality = obj.optString("imageModality")
                    .ifBlank { firstMediaObj?.optString("modality").orEmpty() }
                    .takeIf { it.isNotBlank() }
                val imageCaption = obj.optString("imageCaption")
                    .ifBlank { firstMediaObj?.optString("caption").orEmpty() }
                    .takeIf { it.isNotBlank() }

                // Options: support both List<String> and List<{id, text, explanation, isCorrect}>
                val rawOptionsArr = obj.optJSONArray("options") ?: JSONArray()
                val optionTexts = mutableListOf<String>()
                var inferredCorrectIndex = obj.optInt("correctOptionIndex", -1)
                val inferredDistractors = mutableListOf<String>()
                for (optIdx in 0 until rawOptionsArr.length()) {
                    val optObj = rawOptionsArr.optJSONObject(optIdx)
                    if (optObj != null) {
                        optionTexts.add(optObj.optString("text"))
                        val isCorrect = optObj.optBoolean("isCorrect", false)
                        if (isCorrect && inferredCorrectIndex < 0) {
                            inferredCorrectIndex = optIdx
                        } else if (!isCorrect) {
                            val optExp = optObj.optString("explanation").trim()
                            if (optExp.isNotBlank()) inferredDistractors.add(optExp)
                        }
                    } else {
                        optionTexts.add(rawOptionsArr.optString(optIdx))
                    }
                }
                val finalCorrectIndex = if (inferredCorrectIndex >= 0) inferredCorrectIndex else 0

                val distractorsArr = obj.optJSONArray("distractorExclusions")
                val distractorsJson = if (distractorsArr != null && distractorsArr.length() > 0) {
                    distractorsArr.toString()
                } else {
                    CachedContentMapper.encodeStringList(inferredDistractors)
                }

                val pearlObj = obj.optJSONObject("pearl")
                val pearlTitle = pearlObj?.optString("title").orEmpty().ifBlank { obj.optString("pearlTitle") }
                val pearlMnemonic = pearlObj?.optString("mnemonic")?.takeIf { it.isNotBlank() }
                val pearlPoints = pearlObj?.optJSONArray("keyPoints")?.toString() ?: "[]"
                val pearlRows = pearlObj?.optJSONArray("comparisonRows")?.toString() ?: "[]"

                val tagsArr = obj.optJSONArray("highYieldTags")
                val tags = mutableListOf<String>()
                if (tagsArr != null) {
                    for (t in 0 until tagsArr.length()) {
                        val tag = tagsArr.optString(t).trim()
                        if (tag.isNotBlank() && tags.none { it.equals(tag, ignoreCase = true) }) {
                            tags.add(tag)
                        }
                    }
                }
                val sourceType = obj.optString("sourceType").ifBlank { defaultSourceType }.trim().uppercase()
                if (sourceType == "PYQ" && tags.none { it.equals("#PYQ", ignoreCase = true) }) {
                    tags.add(0, "#PYQ")
                } else if (sourceType == "QBANK" && tags.none { it.equals("#QBank", ignoreCase = true) }) {
                    tags.add(0, "#QBank")
                }

                val rawFormat = obj.optString("format").uppercase()
                val normalizedFormat = when (rawFormat) {
                    "SINGLE_BEST_ANSWER", "" -> if (resolvedImageUrl != null) "IMAGE_BASED" else "CLINICAL_VIGNETTE"
                    else -> rawFormat
                }

                val subjectRaw = obj.optString("subjectId").ifBlank { obj.optString("subject") }
                val topicName = obj.optString("topicName").ifBlank { obj.optString("topic") }.ifBlank { "High-Yield Topic" }
                val explanationSummary = obj.optString("explanationSummary").ifBlank { obj.optString("explanation") }

                add(
                    CachedQuestionEntity(
                        id = id,
                        subjectId = normalizeSubjectId(subjectRaw),
                        topicId = obj.optString("topicId").ifBlank {
                            topicName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "general" }
                        },
                        topicName = topicName,
                        examName = obj.optString("exam", "NEET_PG").uppercase().replace("-", "_").replace(" ", "_"),
                        year = obj.optInt("year", 2025),
                        repeatTagsJson = obj.optJSONArray("repeatTags")?.toString() ?: "[]",
                        formatName = normalizedFormat,
                        difficultyName = obj.optString("difficulty", "MEDIUM").uppercase(),
                        highYieldTagsJson = CachedContentMapper.encodeStringList(tags),
                        stem = stem,
                        optionsJson = CachedContentMapper.encodeStringList(optionTexts),
                        correctOptionIndex = finalCorrectIndex,
                        mtfStatementsJson = obj.optJSONArray("mtfStatements")?.toString() ?: "[]",
                        peerDistributionJson = obj.optJSONArray("peerDistribution")?.toString() ?: "[]",
                        imageUrl = resolvedImageUrl,
                        imageModalityName = imageModality,
                        imageCaption = imageCaption,
                        explanationSummary = explanationSummary,
                        distractorExclusionsJson = distractorsJson,
                        pearlTitle = pearlTitle,
                        pearlMnemonic = pearlMnemonic,
                        pearlKeyPointsJson = pearlPoints,
                        pearlComparisonRowsJson = pearlRows,
                        referenceCitation = obj.optString("referenceCitation", ""),
                        avgTimeSec = obj.optInt("avgTimeSec", 48),
                        packId = defaultPackId,
                        cachedAtMillis = now
                    )
                )
            }
        }
        return deduplicateQuestions(parsed)
    }

    private fun parsePapersJson(rawJson: String): List<CachedPaperEntity> {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("papers") ?: JSONArray()
        val now = System.currentTimeMillis()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { "paper_$i" }
                add(
                    CachedPaperEntity(
                        id = id,
                        examName = obj.optString("exam", "NEET_PG").uppercase().replace("-", "_").replace(" ", "_"),
                        title = obj.optString("title", "Previous Year Paper"),
                        year = obj.optInt("year", 2025),
                        sessionLabel = obj.optString("sessionLabel", "Practice Recall"),
                        questionIdsJson = obj.optJSONArray("questionIds")?.toString() ?: "[]",
                        sectionMinutes = obj.optInt("sectionMinutes", 42),
                        cachedAtMillis = now
                    )
                )
            }
        }
    }

    private fun parseFlashcardsJson(rawJson: String): List<FlashcardEntity> {
        val trimmed = rawJson.trim()
        val arr: JSONArray = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            val embedded = root.optJSONArray("flashcards")
            when {
                embedded != null -> embedded
                root.has("front") && root.has("back") -> JSONArray().put(root)
                else -> JSONArray()
            }
        }
        val now = System.currentTimeMillis()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { "fc_remote_$i" }
                val front = obj.optString("front").trim()
                val back = obj.optString("back").trim()
                if (front.isBlank() || back.isBlank()) continue
                add(
                    FlashcardEntity(
                        cardId = id,
                        subjectId = normalizeSubjectId(obj.optString("subjectId", "medicine")),
                        topic = obj.optString("topic", "High-Yield Revision"),
                        examTag = obj.optString("examTag", "PYQ Card"),
                        front = front,
                        back = back,
                        pearl = obj.optString("pearl", ""),
                        dueAtMillis = now
                    )
                )
            }
        }
    }

    private fun parseImageBankJson(rawJson: String, rawBase: String?): List<CachedImageBankEntity> {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("images") ?: JSONArray()
        val now = System.currentTimeMillis()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val rawImg = obj.optString("imageUrl")
                    .ifBlank { obj.optString("mediaUrl") }
                    .ifBlank { obj.optString("imagePath") }
                val resolved = resolveImageUri(rawImg, rawBase) ?: continue
                add(
                    CachedImageBankEntity(
                        id = obj.optString("id").ifBlank { "img_$i" },
                        title = obj.optString("title", "Clinical Image"),
                        modalityName = obj.optString("modality", "RADIOLOGY").uppercase(),
                        subjectId = obj.optString("subjectId", "radiology"),
                        diagnosis = obj.optString("diagnosis", ""),
                        pearl = obj.optString("pearl", ""),
                        examTag = obj.optString("examTag", "PYQ"),
                        imageUrl = resolved,
                        caption = obj.optString("caption", ""),
                        linkedQuestionId = obj.optString("linkedQuestionId", ""),
                        cachedAtMillis = now
                    )
                )
            }
        }
    }
}
