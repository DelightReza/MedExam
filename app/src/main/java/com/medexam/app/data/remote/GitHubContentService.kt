package com.medexam.app.data.remote

import com.medexam.app.data.local.*
import kotlinx.coroutines.Dispatchers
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

class GitHubContentService {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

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

            val allQuestions = mutableListOf<CachedQuestionEntity>()
            val packs = manifest.optJSONArray("questionPacks") ?: JSONArray()
            for (i in 0 until packs.length()) {
                val pack = packs.optJSONObject(i) ?: continue
                val packId = pack.optString("id", "pack_$i")
                val packPath = pack.optString("path").trimStart('/')
                if (packPath.isNotBlank()) {
                    val packText = fetchRawString("$rawBase/$packPath")
                    allQuestions += parseQuestionsJson(packText, rawBase, packId)
                }
            }

            val papersPath = manifest.optString("papersPath").trimStart('/')
            val papers = if (papersPath.isNotBlank()) {
                runCatching { parsePapersJson(fetchRawString("$rawBase/$papersPath")) }.getOrDefault(emptyList())
            } else emptyList()

            val flashcardsPath = manifest.optString("flashcardsPath").trimStart('/')
            val flashcards = if (flashcardsPath.isNotBlank()) {
                runCatching { parseFlashcardsJson(fetchRawString("$rawBase/$flashcardsPath")) }.getOrDefault(emptyList())
            } else emptyList()

            val imageBankPath = manifest.optString("imageBankPath").trimStart('/')
            val explicitImages = if (imageBankPath.isNotBlank()) {
                runCatching { parseImageBankJson(fetchRawString("$rawBase/$imageBankPath"), rawBase) }.getOrDefault(emptyList())
            } else emptyList()

            // Also auto-derive Image Bank entries from any IBQ question that carries an imageUrl
            val derivedImages = allQuestions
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

            val mergedImages = (explicitImages + derivedImages).distinctBy { it.linkedQuestionId.ifBlank { it.id } }

            GitHubSyncBundle(
                version = version,
                updatedAt = updatedAt,
                questions = allQuestions.distinctBy { it.id },
                papers = papers.distinctBy { it.id },
                flashcards = flashcards.distinctBy { it.cardId },
                images = mergedImages
            )
        }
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

    fun parseQuestionsJson(
        rawJson: String,
        rawBase: String = "https://raw.githubusercontent.com/DelightReza/MedExam/main",
        defaultPackId: String = "local_import"
    ): List<CachedQuestionEntity> {
        val trimmed = rawJson.trim()
        val arr: JSONArray = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            val root = JSONObject(trimmed)
            root.optJSONArray("questions") ?: JSONArray()
        }

        val now = System.currentTimeMillis()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { "${defaultPackId}_q_${i + 1}" }
                val stem = obj.optString("stem").trim()
                if (stem.isBlank()) continue

                val rawImage = obj.optString("imageUrl").ifBlank { obj.optString("imagePath") }
                val resolvedImageUrl = when {
                    rawImage.isBlank() -> null
                    rawImage.startsWith("http://") || rawImage.startsWith("https://") -> rawImage
                    else -> "$rawBase/${rawImage.trimStart('/')}"
                }

                val pearlObj = obj.optJSONObject("pearl")
                val pearlTitle = pearlObj?.optString("title").orEmpty().ifBlank { obj.optString("pearlTitle") }
                val pearlMnemonic = pearlObj?.optString("mnemonic")?.takeIf { it.isNotBlank() }
                val pearlPoints = pearlObj?.optJSONArray("keyPoints")?.toString() ?: "[]"
                val pearlRows = pearlObj?.optJSONArray("comparisonRows")?.toString() ?: "[]"

                add(
                    CachedQuestionEntity(
                        id = id,
                        subjectId = obj.optString("subjectId", "medicine").lowercase(),
                        topicId = obj.optString("topicId", "general"),
                        topicName = obj.optString("topicName", "High-Yield Topic"),
                        examName = obj.optString("exam", "NEET_PG").uppercase().replace("-", "_").replace(" ", "_"),
                        year = obj.optInt("year", 2025),
                        repeatTagsJson = obj.optJSONArray("repeatTags")?.toString() ?: "[]",
                        formatName = obj.optString("format", if (resolvedImageUrl != null) "IMAGE_BASED" else "CLINICAL_VIGNETTE"),
                        difficultyName = obj.optString("difficulty", "MEDIUM").uppercase(),
                        highYieldTagsJson = obj.optJSONArray("highYieldTags")?.toString() ?: "[]",
                        stem = stem,
                        optionsJson = obj.optJSONArray("options")?.toString() ?: "[]",
                        correctOptionIndex = obj.optInt("correctOptionIndex", 0),
                        mtfStatementsJson = obj.optJSONArray("mtfStatements")?.toString() ?: "[]",
                        peerDistributionJson = obj.optJSONArray("peerDistribution")?.toString() ?: "[25,25,25,25]",
                        imageUrl = resolvedImageUrl,
                        imageModalityName = obj.optString("imageModality").takeIf { it.isNotBlank() },
                        imageCaption = obj.optString("imageCaption").takeIf { it.isNotBlank() },
                        explanationSummary = obj.optString("explanationSummary", ""),
                        distractorExclusionsJson = obj.optJSONArray("distractorExclusions")?.toString() ?: "[]",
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
                        sessionLabel = obj.optString("sessionLabel", "Official Recall"),
                        questionIdsJson = obj.optJSONArray("questionIds")?.toString() ?: "[]",
                        sectionMinutes = obj.optInt("sectionMinutes", 42),
                        cachedAtMillis = now
                    )
                )
            }
        }
    }

    private fun parseFlashcardsJson(rawJson: String): List<FlashcardEntity> {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("flashcards") ?: JSONArray()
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
                        subjectId = obj.optString("subjectId", "medicine"),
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

    private fun parseImageBankJson(rawJson: String, rawBase: String): List<CachedImageBankEntity> {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("images") ?: JSONArray()
        val now = System.currentTimeMillis()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val rawImg = obj.optString("imageUrl").ifBlank { obj.optString("imagePath") }
                if (rawImg.isBlank()) continue
                val resolved = if (rawImg.startsWith("http://") || rawImg.startsWith("https://")) rawImg
                else "$rawBase/${rawImg.trimStart('/')}"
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
