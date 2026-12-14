package com.medexam.app.data.remote

import android.util.JsonReader
import android.util.JsonToken
import com.medexam.app.data.local.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.util.Collections
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

data class QuestionIndexPointer(
    val qid: String,
    val subjectId: String,
    val jsonPath: String,
    val sourceType: String,
    val packId: String,
    val contentHash: String = ""
)

data class SubjectIndexSpec(
    val subjectId: String,
    val indexPath: String,
    val totalQuestions: Int,
    val subjectSha: String
)

data class ExamIndexSpec(
    val exam: String,
    val slug: String,
    val indexPath: String,
    val totalQuestions: Int,
    val examSha: String
)

data class QuestionBundleSpec(
    val id: String,
    val path: String,
    val sha: String,
    val count: Int,
    val subjectId: String = "",
    val exam: String = ""
)

data class SplitIndexPayload(
    val pointers: List<QuestionIndexPointer>,
    val bundles: List<QuestionBundleSpec>,
    val bundleChunkSize: Int = 500
)

data class RemoteQBankCatalog(
    val owner: String,
    val repo: String,
    val branch: String,
    val rawBase: String,
    val version: String,
    val updatedAt: String,
    val pointers: List<QuestionIndexPointer>,
    val subjectSpecs: Map<String, SubjectIndexSpec> = emptyMap(),
    val examSpecs: Map<String, ExamIndexSpec> = emptyMap(),
    val subjectTotals: Map<String, Int>,
    val totalQuestions: Int,
    val packSpecs: List<Triple<String, String, String>>,
    val paperFilePaths: List<String>,
    val flashcardsIndexPath: String,
    val legacyFlashcardsPath: String,
    val imageBankPath: String
) {
    /**
     * Combined catalog revision key that detects updates even when manifest.json's
     * date-based `version` stays identical on the same day and only `updatedAt` changes.
     */
    val revisionKey: String
        get() = if (updatedAt.isNotBlank()) "$version#$updatedAt" else version

    /** True when the remote repo provides split per-subject index files under content/indexes/subjects/. */
    val isSplitCatalog: Boolean
        get() = subjectSpecs.isNotEmpty()

    val hasPerQuestionHashes: Boolean
        get() = isSplitCatalog || pointers.any { it.contentHash.isNotBlank() }
}

data class AuxiliaryContentBundle(
    val papers: List<CachedPaperEntity>,
    val flashcards: List<FlashcardEntity>,
    val explicitImages: List<CachedImageBankEntity>
)

class GitHubContentService {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(24, 5, TimeUnit.MINUTES))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    /**
     * Ultra-fast metadata check (~8 KB total for split_v2 catalogs: manifest.json + content/index.json
     * + papers/index.json). Avoids downloading giant monolithic question index files on startup;
     * individual per-subject or per-exam indexes are streamed on demand only when downloading.
     * Falls back seamlessly to streaming legacy pyqs_index.json + qbank_index.json if needed.
     */
    suspend fun fetchRemoteCatalog(
        owner: String,
        repo: String,
        branch: String
    ): Result<RemoteQBankCatalog> = withContext(Dispatchers.IO) {
        try {
            val cleanOwner = owner.trim().ifBlank { "DelightReza" }
            val cleanRepo = repo.trim().ifBlank { "MedExam" }
            val cleanBranch = branch.trim().ifBlank { "main" }
            val rawBase = "https://raw.githubusercontent.com/$cleanOwner/$cleanRepo/$cleanBranch"

            val manifestText = fetchRawString("$rawBase/content/manifest.json")
            val manifest = JSONObject(manifestText)
            val version = manifest.optString("version", "1.0.0").trim().ifBlank { "1.0.0" }
            val updatedAt = manifest.optString("updatedAt", "").trim()
            val revisionKey = if (updatedAt.isNotBlank()) "$version#$updatedAt" else version

            val rootIndexPath = manifest.optString("rootIndexPath", "content/index.json").trimStart('/')
            val papersIndexPath = manifest.optString("papersIndexPath").trimStart('/')

            val (rootIndexObj, indexedPaperPaths) = coroutineScope {
                val rootJob = async {
                    if (rootIndexPath.isBlank()) null
                    else runCatching {
                        JSONObject(fetchRawString("$rawBase/$rootIndexPath", cacheKey = revisionKey))
                    }.getOrNull()
                }
                val papersIdxJob = async {
                    if (papersIndexPath.isBlank()) emptyList()
                    else runCatching {
                        parsePapersIndexPaths(fetchRawString("$rawBase/$papersIndexPath", cacheKey = revisionKey))
                    }.getOrDefault(emptyList())
                }
                rootJob.await() to papersIdxJob.await()
            }

            // Parse split per-subject and per-exam index specs from lightweight content/index.json (~6 KB)
            val subjectSpecs = LinkedHashMap<String, SubjectIndexSpec>()
            val examSpecs = LinkedHashMap<String, ExamIndexSpec>()
            if (rootIndexObj != null) {
                val subjectsArr = rootIndexObj.optJSONArray("subjects")
                if (subjectsArr != null) {
                    for (i in 0 until subjectsArr.length()) {
                        val obj = subjectsArr.optJSONObject(i) ?: continue
                        val subjId = normalizeSubjectId(obj.optString("subjectId"))
                        val idxPath = obj.optString("indexPath").trimStart('/')
                        val totalQs = obj.optInt("totalQuestions", 0)
                        val sha = obj.optString("subjectSha").trim()
                        if (subjId.isNotBlank() && idxPath.isNotBlank()) {
                            subjectSpecs[subjId] = SubjectIndexSpec(
                                subjectId = subjId,
                                indexPath = idxPath,
                                totalQuestions = totalQs,
                                subjectSha = sha
                            )
                        }
                    }
                }
                val examsArr = rootIndexObj.optJSONArray("exams")
                if (examsArr != null) {
                    for (i in 0 until examsArr.length()) {
                        val obj = examsArr.optJSONObject(i) ?: continue
                        val slug = obj.optString("slug").trim().lowercase()
                        val examCode = obj.optString("exam").trim().uppercase()
                        val idxPath = obj.optString("indexPath").trimStart('/')
                        val totalQs = obj.optInt("totalQuestions", 0)
                        val sha = obj.optString("examSha").trim()
                        if (slug.isNotBlank() && idxPath.isNotBlank()) {
                            examSpecs[slug] = ExamIndexSpec(
                                exam = examCode,
                                slug = slug,
                                indexPath = idxPath,
                                totalQuestions = totalQs,
                                examSha = sha
                            )
                        }
                    }
                }
            }

            val pointers: List<QuestionIndexPointer>
            val subjectTotals: Map<String, Int>
            val totalQuestions: Int

            if (subjectSpecs.isNotEmpty()) {
                // Fast split-index path: ZERO monolithic index download!
                pointers = emptyList()
                subjectTotals = subjectSpecs.mapValues { it.value.totalQuestions }
                totalQuestions = subjectSpecs.values.sumOf { it.totalQuestions }
            } else {
                // Legacy fallback: stream pyqs_index.json + qbank_index.json with JsonReader (low RAM)
                val pyqsIndexPath = manifest.optString("pyqsIndexPath").trimStart('/')
                val qbankIndexPath = manifest.optString("qbankIndexPath").trimStart('/')

                val (pyqPointers, qbankPointers) = coroutineScope {
                    val pyqJob = async {
                        if (pyqsIndexPath.isBlank()) emptyList()
                        else runCatching {
                            fetchQuestionPointersStreaming(
                                url = "$rawBase/$pyqsIndexPath",
                                defaultSourceType = "PYQ",
                                defaultSubjectId = "",
                                cacheKey = revisionKey
                            )
                        }.getOrDefault(emptyList())
                    }
                    val qbankJob = async {
                        if (qbankIndexPath.isBlank()) emptyList()
                        else runCatching {
                            fetchQuestionPointersStreaming(
                                url = "$rawBase/$qbankIndexPath",
                                defaultSourceType = "QBANK",
                                defaultSubjectId = "",
                                cacheKey = revisionKey
                            )
                        }.getOrDefault(emptyList())
                    }
                    pyqJob.await() to qbankJob.await()
                }

                val seenQids = HashSet<String>(pyqPointers.size + qbankPointers.size)
                pointers = buildList(pyqPointers.size + qbankPointers.size) {
                    for (p in pyqPointers) {
                        val key = p.qid.trim().uppercase()
                        if (key.isNotBlank() && seenQids.add(key)) add(p)
                    }
                    for (p in qbankPointers) {
                        val key = p.qid.trim().uppercase()
                        if (key.isNotBlank() && seenQids.add(key)) add(p)
                    }
                }
                subjectTotals = pointers.groupingBy { it.subjectId }.eachCount()
                totalQuestions = pointers.size
            }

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

            val paperFilePaths = LinkedHashSet<String>().apply {
                addAll(indexedPaperPaths)
                addAll(extractManifestPaths(manifest, "papersPaths", "papersPath"))
            }.toList()

            Result.success(
                RemoteQBankCatalog(
                    owner = cleanOwner,
                    repo = cleanRepo,
                    branch = cleanBranch,
                    rawBase = rawBase,
                    version = version,
                    updatedAt = updatedAt,
                    pointers = pointers,
                    subjectSpecs = subjectSpecs,
                    examSpecs = examSpecs,
                    subjectTotals = subjectTotals,
                    totalQuestions = totalQuestions,
                    packSpecs = packSpecs,
                    paperFilePaths = paperFilePaths,
                    flashcardsIndexPath = manifest.optString("flashcardsIndexPath").trimStart('/'),
                    legacyFlashcardsPath = manifest.optString("flashcardsPath").trimStart('/'),
                    imageBankPath = manifest.optString("imageBankPath").trimStart('/')
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Streams ONLY the requested subject's compact split index (`content/indexes/subjects/{subject}.json`)
     * including both its fast 500-Q chunked [QuestionBundleSpec] list and per-question SHA pointers.
     */
    suspend fun fetchSubjectIndex(
        catalog: RemoteQBankCatalog,
        subjectId: String,
        forceRefresh: Boolean = false
    ): Result<SplitIndexPayload> = withContext(Dispatchers.IO) {
        try {
            val spec = catalog.subjectSpecs[subjectId]
            if (spec == null) {
                val fallback = catalog.pointers.filter { it.subjectId == subjectId }
                return@withContext Result.success(SplitIndexPayload(pointers = fallback, bundles = emptyList()))
            }
            val cacheKey = if (forceRefresh) {
                System.currentTimeMillis().toString()
            } else {
                spec.subjectSha.ifBlank { catalog.revisionKey }
            }
            val payload = fetchSplitIndexStreaming(
                url = "${catalog.rawBase}/${spec.indexPath}",
                defaultSourceType = "QBANK",
                defaultSubjectId = subjectId,
                cacheKey = cacheKey
            )
            Result.success(payload)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun fetchSubjectPointers(
        catalog: RemoteQBankCatalog,
        subjectId: String,
        forceRefresh: Boolean = false
    ): Result<List<QuestionIndexPointer>> = fetchSubjectIndex(catalog, subjectId, forceRefresh).map { it.pointers }

    /**
     * Streams a single per-exam compact split index (`content/indexes/exams/{slug}.json`)
     * including its chunked PYQ bundles and per-question SHA pointers.
     */
    suspend fun fetchExamIndex(
        catalog: RemoteQBankCatalog,
        examSlug: String,
        forceRefresh: Boolean = false
    ): Result<SplitIndexPayload> = withContext(Dispatchers.IO) {
        try {
            val spec = catalog.examSpecs[examSlug.trim().lowercase()]
                ?: return@withContext Result.success(SplitIndexPayload(emptyList(), emptyList()))
            val cacheKey = if (forceRefresh) {
                System.currentTimeMillis().toString()
            } else {
                spec.examSha.ifBlank { catalog.revisionKey }
            }
            val payload = fetchSplitIndexStreaming(
                url = "${catalog.rawBase}/${spec.indexPath}",
                defaultSourceType = "PYQ",
                defaultSubjectId = "",
                cacheKey = cacheKey
            )
            Result.success(payload)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun fetchExamPointers(
        catalog: RemoteQBankCatalog,
        examSlug: String,
        forceRefresh: Boolean = false
    ): Result<List<QuestionIndexPointer>> = fetchExamIndex(catalog, examSlug, forceRefresh).map { it.pointers }

    /**
     * Fetches lightweight papers, flashcards, and explicit image bank files (~24 small JSONs).
     */
    suspend fun fetchAuxiliaryContent(
        catalog: RemoteQBankCatalog,
        forceRefresh: Boolean = false
    ): Result<AuxiliaryContentBundle> = withContext(Dispatchers.IO) {
        try {
            val rawBase = catalog.rawBase
            val version = if (forceRefresh) System.currentTimeMillis().toString() else catalog.revisionKey

            val (papers, flashcards, explicitImages) = coroutineScope {
                val papersJob = async {
                    val list = mutableListOf<CachedPaperEntity>()
                    for (rawPaperPath in catalog.paperFilePaths) {
                        currentCoroutineContext().ensureActive()
                        val cleanPaperPath = rawPaperPath.trimStart('/')
                        if (cleanPaperPath.isBlank()) continue
                        val paperText = runCatching {
                            fetchRawString("$rawBase/$cleanPaperPath", cacheKey = version)
                        }.getOrNull() ?: continue
                        list += parsePapersJson(paperText)
                    }
                    list.distinctBy { it.id }
                }

                val flashcardsJob = async {
                    val list = mutableListOf<FlashcardEntity>()
                    if (catalog.flashcardsIndexPath.isNotBlank()) {
                        val fcIndexText = runCatching {
                            fetchRawString("$rawBase/${catalog.flashcardsIndexPath}", cacheKey = version)
                        }.getOrNull()
                        if (fcIndexText != null) {
                            val fcPaths = parseFlashcardIndexPaths(fcIndexText)
                            if (fcPaths.isNotEmpty()) {
                                val sem = Semaphore(permits = 12)
                                val fetched = coroutineScope {
                                    fcPaths.map { path ->
                                        async {
                                            sem.withPermit {
                                                currentCoroutineContext().ensureActive()
                                                val cleanFcPath = path.trimStart('/')
                                                if (cleanFcPath.isBlank()) emptyList()
                                                else runCatching {
                                                    parseFlashcardsJson(fetchRawString("$rawBase/$cleanFcPath", cacheKey = version))
                                                }.getOrDefault(emptyList())
                                            }
                                        }
                                    }.awaitAll().flatten()
                                }
                                list += fetched
                            }
                        }
                    }
                    if (catalog.legacyFlashcardsPath.isNotBlank()) {
                        runCatching {
                            fetchRawString("$rawBase/${catalog.legacyFlashcardsPath}", cacheKey = version)
                        }.getOrNull()?.let { list += parseFlashcardsJson(it) }
                    }
                    list.distinctBy { it.cardId }
                }

                val imagesJob = async {
                    if (catalog.imageBankPath.isNotBlank()) {
                        runCatching {
                            parseImageBankJson(
                                fetchRawString("$rawBase/${catalog.imageBankPath}", cacheKey = version),
                                rawBase
                            )
                        }.getOrDefault(emptyList())
                    } else emptyList()
                }

                Triple(papersJob.await(), flashcardsJob.await(), imagesJob.await())
            }

            Result.success(
                AuxiliaryContentBundle(
                    papers = papers,
                    flashcards = flashcards,
                    explicitImages = explicitImages
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Downloads a list of missing question pointers in resumable batches.
     * Each batch of 36 pointers is immediately flushed via [onBatchReady] so questions become
     * usable immediately and survive pause or app restart without restarting from 0.
     */
    suspend fun downloadPointersIncrementally(
        catalog: RemoteQBankCatalog,
        pointersToDownload: List<QuestionIndexPointer>,
        alreadyDownloadedCount: Int,
        totalTargetCount: Int,
        forceRefresh: Boolean = false,
        onBatchReady: suspend (List<CachedQuestionEntity>, List<CachedImageBankEntity>) -> Unit,
        onProgress: (downloadedCount: Int, totalCount: Int, currentSubjectId: String?) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val revisionSuffix = "@v${catalog.revisionKey}"
        val refreshNonce = if (forceRefresh) System.currentTimeMillis().toString() else null
        val completed = AtomicInteger(alreadyDownloadedCount)
        val semaphore = Semaphore(permits = 24)
        var newlySavedCount = 0

        onProgress(completed.get(), totalTargetCount, pointersToDownload.firstOrNull()?.subjectId)

        val chunks = pointersToDownload.chunked(36)
        for (chunk in chunks) {
            currentCoroutineContext().ensureActive()
            val chunkBuffer = Collections.synchronizedList(mutableListOf<CachedQuestionEntity>())
            val chunkSubjectId = chunk.firstOrNull()?.subjectId

            try {
                coroutineScope {
                    chunk.map { pointer ->
                        async {
                            semaphore.withPermit {
                                currentCoroutineContext().ensureActive()
                                val cleanPath = pointer.jsonPath.trimStart('/')
                                val parsed = if (cleanPath.isBlank()) {
                                    emptyList()
                                } else {
                                    try {
                                        val requestCacheKey = refreshNonce
                                            ?: pointer.contentHash.ifBlank { catalog.revisionKey }
                                        val pointerStamp = if (pointer.contentHash.isNotBlank()) {
                                            "@h${pointer.contentHash}"
                                        } else {
                                            revisionSuffix
                                        }
                                        val qJson = fetchRawString(
                                            url = "${catalog.rawBase}/$cleanPath",
                                            cacheKey = requestCacheKey
                                        )
                                        parseQuestionsJson(
                                            rawJson = qJson,
                                            rawBase = catalog.rawBase,
                                            defaultPackId = "${pointer.packId}$pointerStamp",
                                            defaultSourceType = pointer.sourceType
                                        )
                                    } catch (ce: CancellationException) {
                                        throw ce
                                    } catch (_: Throwable) {
                                        emptyList()
                                    }
                                }
                                if (parsed.isNotEmpty()) {
                                    chunkBuffer.addAll(parsed)
                                }
                                val done = completed.incrementAndGet()
                                if (done % 12 == 0 || done == totalTargetCount) {
                                    onProgress(done.coerceAtMost(totalTargetCount), totalTargetCount, pointer.subjectId)
                                }
                            }
                        }
                    }.awaitAll()
                }
            } finally {
                val snapshot = synchronized(chunkBuffer) { chunkBuffer.toList() }
                if (snapshot.isNotEmpty()) {
                    val deduped = deduplicateQuestions(snapshot)
                    val derivedImages = deriveImagesFromQuestions(deduped)
                    withContext(NonCancellable) {
                        onBatchReady(deduped, derivedImages)
                    }
                    newlySavedCount += deduped.size
                }
            }

            onProgress(completed.get().coerceAtMost(totalTargetCount), totalTargetCount, chunkSubjectId)
        }

        // Also fetch any optional bulk questionPacks if declared in manifest.json
        if (catalog.packSpecs.isNotEmpty()) {
            currentCoroutineContext().ensureActive()
            val packBuffer = mutableListOf<CachedQuestionEntity>()
            for ((packId, packPath, packSourceType) in catalog.packSpecs) {
                currentCoroutineContext().ensureActive()
                val parsed = try {
                    val packText = fetchRawString(
                        "${catalog.rawBase}/$packPath",
                        cacheKey = refreshNonce ?: catalog.revisionKey
                    )
                    parseQuestionsJson(
                        rawJson = packText,
                        rawBase = catalog.rawBase,
                        defaultPackId = "$packId$revisionSuffix",
                        defaultSourceType = packSourceType
                    )
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    emptyList()
                }
                packBuffer += parsed
            }
            if (packBuffer.isNotEmpty()) {
                val deduped = deduplicateQuestions(packBuffer)
                val derivedImages = deriveImagesFromQuestions(deduped)
                withContext(NonCancellable) {
                    onBatchReady(deduped, derivedImages)
                }
                newlySavedCount += deduped.size
            }
        }

        newlySavedCount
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

    /**
     * Streams question pointers directly from an OkHttp InputStream via [JsonReader].
     * Prevents loading multi-megabyte JSON index files as Strings/JSONObjects on mobile devices.
     */
    private fun fetchQuestionPointersStreaming(
        url: String,
        defaultSourceType: String,
        defaultSubjectId: String,
        cacheKey: String?
    ): List<QuestionIndexPointer> {
        val cacheBustedUrl = buildCacheBustedUrl(url, cacheKey)
        val request = Request.Builder()
            .url(cacheBustedUrl)
            .header("Accept", "application/json")
            .header("User-Agent", "MedExam-Android/1.3")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("GitHub HTTP ${response.code} for $url")
            }
            val body = response.body ?: throw IOException("Empty response body from $url")
            return parseSplitIndexStream(body.byteStream(), defaultSourceType, defaultSubjectId).pointers
        }
    }

    private fun fetchSplitIndexStreaming(
        url: String,
        defaultSourceType: String,
        defaultSubjectId: String,
        cacheKey: String? = null
    ): SplitIndexPayload {
        val cacheBustedUrl = buildCacheBustedUrl(url, cacheKey)
        val request = Request.Builder()
            .url(cacheBustedUrl)
            .header("Accept", "application/json")
            .header("User-Agent", "MedExam-Android/1.3")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("GitHub HTTP ${response.code} for $url")
            }
            val body = response.body ?: throw IOException("Empty response body from $url")
            return parseSplitIndexStream(body.byteStream(), defaultSourceType, defaultSubjectId)
        }
    }

    private fun parseSplitIndexStream(
        inputStream: java.io.InputStream,
        defaultSourceType: String,
        defaultSubjectId: String
    ): SplitIndexPayload {
        val pointers = ArrayList<QuestionIndexPointer>(512)
        val bundles = ArrayList<QuestionBundleSpec>(16)
        var indexSource = defaultSourceType.uppercase()
        var indexSubject = defaultSubjectId
        var chunkSize = 500

        JsonReader(BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8), 16 * 1024)).use { reader ->
            reader.isLenient = true
            if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                return SplitIndexPayload(emptyList(), emptyList(), chunkSize)
            }
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "sourceType" -> {
                        val s = readNullableString(reader)
                        if (s.isNotBlank()) indexSource = s.uppercase()
                    }
                    "subjectId" -> {
                        val s = readNullableString(reader)
                        if (s.isNotBlank()) indexSubject = normalizeSubjectId(s)
                    }
                    "bundleChunkSize" -> {
                        val parsed = readNullableString(reader).toIntOrNull()
                        if (parsed != null && parsed > 0) chunkSize = parsed
                    }
                    "bundles" -> {
                        if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                                    readBundleSpecObject(reader, indexSubject)?.let { bundles.add(it) }
                                } else {
                                    reader.skipValue()
                                }
                            }
                            reader.endArray()
                        } else {
                            reader.skipValue()
                        }
                    }
                    "questions" -> {
                        if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                if (reader.peek() == JsonToken.BEGIN_OBJECT) {
                                    readQuestionPointerObject(reader, indexSource, indexSubject)?.let { pointers.add(it) }
                                } else {
                                    reader.skipValue()
                                }
                            }
                            reader.endArray()
                        } else {
                            reader.skipValue()
                        }
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
        }
        return SplitIndexPayload(pointers = pointers, bundles = bundles, bundleChunkSize = chunkSize)
    }

    private fun readBundleSpecObject(
        reader: JsonReader,
        fallbackSubject: String
    ): QuestionBundleSpec? {
        var id = ""
        var path = ""
        var sha = ""
        var count = 0
        var subject = fallbackSubject
        var exam = ""

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "id" -> id = readNullableString(reader)
                "path" -> path = readNullableString(reader).trimStart('/')
                "sha", "hash" -> sha = readNullableString(reader)
                "count", "totalQuestions" -> count = readNullableString(reader).toIntOrNull() ?: 0
                "subjectId" -> {
                    val s = readNullableString(reader)
                    if (s.isNotBlank()) subject = normalizeSubjectId(s)
                }
                "exam" -> exam = readNullableString(reader)
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        if (path.isBlank()) return null
        return QuestionBundleSpec(
            id = id.ifBlank { path.substringAfterLast('/').substringBeforeLast('.') },
            path = path,
            sha = sha,
            count = count,
            subjectId = subject,
            exam = exam
        )
    }

    /**
     * High-speed bundle-first downloader: fetches 500-question chunk bundles (1 HTTP request per 500 Qs)
     * whenever many questions need downloading, falling back cleanly to per-pointer fetches for tiny deltas
     * or if a chunk bundle is unavailable.
     */
    suspend fun downloadSplitPayloadIncrementally(
        catalog: RemoteQBankCatalog,
        payload: SplitIndexPayload,
        neededQidsUpper: Set<String>,
        alreadyDownloadedCount: Int,
        totalTargetCount: Int,
        forceRefresh: Boolean = false,
        onBatchReady: suspend (List<CachedQuestionEntity>, List<CachedImageBankEntity>) -> Unit,
        onProgress: (downloadedCount: Int, totalCount: Int, currentSubjectId: String?) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val pointersToFetch = if (forceRefresh) {
            payload.pointers
        } else {
            payload.pointers.filter { it.qid.trim().uppercase() in neededQidsUpper }
        }
        if (pointersToFetch.isEmpty()) {
            onProgress(alreadyDownloadedCount.coerceAtMost(totalTargetCount), totalTargetCount, payload.pointers.firstOrNull()?.subjectId)
            return@withContext 0
        }

        // For small delta updates (< 40 questions) or repos without bundles, fetch individual changed files directly.
        if (payload.bundles.isEmpty() || pointersToFetch.size < 40) {
            return@withContext downloadPointersIncrementally(
                catalog = catalog,
                pointersToDownload = pointersToFetch,
                alreadyDownloadedCount = alreadyDownloadedCount,
                totalTargetCount = totalTargetCount,
                forceRefresh = forceRefresh,
                onBatchReady = onBatchReady,
                onProgress = onProgress
            )
        }

        val chunkSize = payload.bundleChunkSize.coerceAtLeast(1)
        val refreshNonce = if (forceRefresh) System.currentTimeMillis().toString() else null
        var runningDone = alreadyDownloadedCount
        var totalSaved = 0
        val fallbackPointers = mutableListOf<QuestionIndexPointer>()

        onProgress(runningDone.coerceAtMost(totalTargetCount), totalTargetCount, payload.pointers.firstOrNull()?.subjectId)

        for ((bundleIndex, bundle) in payload.bundles.withIndex()) {
            currentCoroutineContext().ensureActive()
            val startIdx = bundleIndex * chunkSize
            val endIdx = minOf(startIdx + chunkSize, payload.pointers.size)
            val chunkPointers = if (startIdx < payload.pointers.size) {
                payload.pointers.subList(startIdx, endIdx)
            } else {
                emptyList()
            }
            val missingInChunk = if (forceRefresh) {
                chunkPointers
            } else {
                chunkPointers.filter { it.qid.trim().uppercase() in neededQidsUpper }
            }
            if (missingInChunk.isEmpty() && chunkPointers.isNotEmpty()) {
                continue
            }

            val parsedEntities = fetchAndParseBundle(
                catalog = catalog,
                bundle = bundle,
                refreshNonce = refreshNonce
            )

            if (parsedEntities.isNotEmpty()) {
                withContext(NonCancellable) {
                    val derivedImages = deriveImagesFromQuestions(parsedEntities)
                    onBatchReady(parsedEntities, derivedImages)
                }
                val increment = if (missingInChunk.isNotEmpty()) missingInChunk.size else parsedEntities.size
                runningDone = (runningDone + increment).coerceAtMost(totalTargetCount)
                totalSaved += parsedEntities.size
                onProgress(
                    runningDone,
                    totalTargetCount,
                    bundle.subjectId.ifBlank { parsedEntities.firstOrNull()?.subjectId }
                )
            } else if (missingInChunk.isNotEmpty()) {
                fallbackPointers.addAll(missingInChunk)
            }
        }

        // Cover any trailing pointers beyond bundle coverage or failed bundles via per-file fallback
        val coveredCount = payload.bundles.size * chunkSize
        if (coveredCount < payload.pointers.size) {
            val tail = payload.pointers.subList(coveredCount, payload.pointers.size)
            val neededTail = if (forceRefresh) tail else tail.filter { it.qid.trim().uppercase() in neededQidsUpper }
            fallbackPointers.addAll(neededTail)
        }

        if (fallbackPointers.isNotEmpty()) {
            totalSaved += downloadPointersIncrementally(
                catalog = catalog,
                pointersToDownload = fallbackPointers,
                alreadyDownloadedCount = runningDone,
                totalTargetCount = totalTargetCount,
                forceRefresh = forceRefresh,
                onBatchReady = onBatchReady,
                onProgress = onProgress
            )
        }

        totalSaved
    }

    /**
     * Fetches and parses a single 500-question chunk bundle in its own stack frame so the raw
     * JSON string and temporary JSONObject/JSONArray trees become eligible for GC immediately
     * once the compact [CachedQuestionEntity] list is returned.
     */
    private fun fetchAndParseBundle(
        catalog: RemoteQBankCatalog,
        bundle: QuestionBundleSpec,
        refreshNonce: String?
    ): List<CachedQuestionEntity> {
        val bundleUrl = "${catalog.rawBase}/${bundle.path.trimStart('/')}"
        val cacheKey = refreshNonce ?: bundle.sha.ifBlank { catalog.revisionKey }
        return try {
            val rawJson = fetchRawString(bundleUrl, cacheKey = cacheKey)
            parseQuestionsJson(
                rawJson = rawJson,
                rawBase = catalog.rawBase,
                defaultPackId = "bundle_${bundle.id}@v${catalog.revisionKey}"
            )
        } catch (_: OutOfMemoryError) {
            System.gc()
            emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun readQuestionPointerObject(
        reader: JsonReader,
        fallbackSource: String,
        fallbackSubject: String
    ): QuestionIndexPointer? {
        var qid = ""
        var path = ""
        var src = ""
        var rawSubject = ""
        var contentHash = ""

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "qid" -> {
                    val v = readNullableString(reader)
                    if (v.isNotBlank()) qid = v
                }
                "id" -> {
                    val v = readNullableString(reader)
                    if (qid.isBlank() && v.isNotBlank()) qid = v
                }
                "jsonPath" -> {
                    val v = readNullableString(reader)
                    if (v.isNotBlank()) path = v
                }
                "path" -> {
                    val v = readNullableString(reader)
                    if (path.isBlank() && v.isNotBlank()) path = v
                }
                "sourceType" -> {
                    val v = readNullableString(reader)
                    if (v.isNotBlank()) src = v.uppercase()
                }
                "subjectId" -> {
                    val v = readNullableString(reader)
                    if (v.isNotBlank()) rawSubject = v
                }
                "subject" -> {
                    val v = readNullableString(reader)
                    if (rawSubject.isBlank() && v.isNotBlank()) rawSubject = v
                }
                "sha", "hash", "contentHash", "rev" -> {
                    val v = readNullableString(reader)
                    if (contentHash.isBlank() && v.isNotBlank()) contentHash = v
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        val cleanPath = path.trim()
        if (cleanPath.isBlank()) return null
        val finalSource = src.ifBlank { fallbackSource }.uppercase()
        val finalSubject = normalizeSubjectId(rawSubject.ifBlank { fallbackSubject })
        val finalQid = qid.ifBlank { cleanPath.substringAfterLast('/').substringBeforeLast('.') }.trim()
        if (finalQid.isBlank()) return null

        return QuestionIndexPointer(
            qid = finalQid,
            subjectId = finalSubject,
            jsonPath = cleanPath,
            sourceType = finalSource,
            packId = "${finalSource.lowercase()}_${finalSubject.ifBlank { "general" }}",
            contentHash = contentHash.trim()
        )
    }

    private fun readNullableString(reader: JsonReader): String {
        return when (reader.peek()) {
            JsonToken.NULL -> {
                reader.nextNull()
                ""
            }
            JsonToken.STRING, JsonToken.NUMBER -> reader.nextString().trim()
            JsonToken.BOOLEAN -> reader.nextBoolean().toString()
            else -> {
                reader.skipValue()
                ""
            }
        }
    }

    private fun buildCacheBustedUrl(url: String, cacheKey: String?): String {
        return if (!cacheKey.isNullOrBlank()) {
            val safeKey = cacheKey.replace(Regex("[^A-Za-z0-9._-]"), "_")
            "$url?v=$safeKey"
        } else {
            "$url?ts=${System.currentTimeMillis() / 15_000L}"
        }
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

    private fun normalizeExamName(raw: String): String {
        return when (raw.trim().uppercase().replace("-", "_").replace(" ", "_")) {
            "INI_CET", "INICET", "AIIMS", "AIIMS_PG", "AIIMSPG" -> "INI_CET"
            "FMGE", "MCI", "FMGE_SCREENING" -> "FMGE"
            "NEET_PG", "NEET", "NEETPG" -> "NEET_PG"
            else -> "NEET_PG"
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
            else -> null
        }
    }

    fun deriveImagesFromQuestions(
        questions: List<CachedQuestionEntity>
    ): List<CachedImageBankEntity> {
        return questions
            .filter { !it.imageUrl.isNullOrBlank() }
            .map { q ->
                CachedImageBankEntity(
                    id = "ibq_${q.id}",
                    title = q.topicName.ifBlank { q.subjectId.replaceFirstChar { c -> c.uppercase() } },
                    modalityName = q.imageModalityName ?: "RADIOLOGY",
                    subjectId = q.subjectId,
                    diagnosis = q.pearlTitle.ifBlank { q.topicName },
                    pearl = q.explanationSummary.take(260),
                    examTag = if (q.year > 0) "${q.examName.replace('_', ' ')} ${q.year}" else q.examName.replace('_', ' '),
                    imageUrl = q.imageUrl.orEmpty(),
                    caption = q.imageCaption ?: q.topicName,
                    linkedQuestionId = q.id
                )
            }
            .distinctBy { it.linkedQuestionId.ifBlank { it.id } }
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

    private fun fetchRawString(url: String, cacheKey: String? = null): String {
        val cacheBustedUrl = buildCacheBustedUrl(url, cacheKey)
        val request = Request.Builder()
            .url(cacheBustedUrl)
            .header("Accept", "application/json")
            .header("User-Agent", "MedExam-Android/1.3")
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
                val embeddedSha = obj.optString("_sha").trim()
                val resolvedPackId = if (embeddedSha.isNotBlank() && !defaultPackId.contains("@h")) {
                    "${defaultPackId.substringBefore("@")}@h$embeddedSha"
                } else {
                    defaultPackId
                }

                add(
                    CachedQuestionEntity(
                        id = id,
                        subjectId = normalizeSubjectId(subjectRaw),
                        topicId = obj.optString("topicId").ifBlank {
                            topicName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "general" }
                        },
                        topicName = topicName,
                        examName = normalizeExamName(obj.optString("exam", "NEET_PG")),
                        year = obj.optInt("year", 0),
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
                        packId = resolvedPackId,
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
