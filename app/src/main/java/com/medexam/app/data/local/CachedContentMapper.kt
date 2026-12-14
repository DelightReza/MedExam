package com.medexam.app.data.local

import com.medexam.app.R
import com.medexam.app.domain.*
import org.json.JSONArray
import org.json.JSONObject

object CachedContentMapper {

    private fun inferMediaContentType(uri: String): MediaContentType {
        val clean = uri.substringBefore('?').substringBefore('#').lowercase()
        return when {
            clean.endsWith(".mp4") || clean.endsWith(".webm") || clean.endsWith(".mkv") || clean.endsWith(".3gp") ->
                MediaContentType.VIDEO
            clean.endsWith(".mp3") || clean.endsWith(".wav") || clean.endsWith(".m4a") || clean.endsWith(".ogg") || clean.endsWith(".aac") ->
                MediaContentType.AUDIO
            else -> MediaContentType.IMAGE
        }
    }

    private fun resolveMediaAsset(
        rawImage: String?,
        modality: ImageModality,
        caption: String
    ): ClinicalMediaAsset {
        val trimmed = rawImage?.trim().orEmpty()
        return when {
            trimmed.startsWith("drawable://", ignoreCase = true) -> {
                val key = trimmed.substringAfter("drawable://").lowercase()
                val resId = when (key) {
                    "img_ibq_xray" -> R.drawable.img_ibq_xray
                    "img_ibq_ecg" -> R.drawable.img_ibq_ecg
                    "img_ibq_pathology" -> R.drawable.img_ibq_pathology
                    "img_ibq_derm" -> R.drawable.img_ibq_derm
                    else -> null
                }
                ClinicalMediaAsset(
                    drawableRes = resId,
                    modality = modality,
                    caption = caption,
                    contentType = MediaContentType.IMAGE
                )
            }
            trimmed.startsWith("illustration://", ignoreCase = true) -> {
                val key = trimmed.substringAfter("illustration://").trim()
                val illustration = ClinicalIllustrationType.entries.firstOrNull {
                    it.name.equals(key, ignoreCase = true)
                } ?: ClinicalIllustrationType.NONE
                ClinicalMediaAsset(
                    illustrationType = illustration,
                    modality = modality,
                    caption = caption,
                    contentType = MediaContentType.IMAGE
                )
            }
            else -> {
                val normalizedUrl = when {
                    trimmed.isBlank() -> null
                    trimmed.startsWith("http://", ignoreCase = true) ||
                        trimmed.startsWith("https://", ignoreCase = true) ||
                        trimmed.startsWith("file://", ignoreCase = true) ||
                        trimmed.startsWith("content://", ignoreCase = true) -> trimmed
                    else -> "file:///android_asset/${trimmed.trimStart('/').removePrefix("content/")}"
                }
                ClinicalMediaAsset(
                    imageUrl = normalizedUrl,
                    modality = modality,
                    caption = caption,
                    contentType = normalizedUrl?.let(::inferMediaContentType) ?: MediaContentType.IMAGE
                )
            }
        }
    }

    fun CachedQuestionEntity.toDomain(): Question {
        val exam = ExamType.entries.firstOrNull { it.name.equals(examName, ignoreCase = true) }
            ?: ExamType.NEET_PG
        val format = QuestionFormat.entries.firstOrNull { it.name.equals(formatName, ignoreCase = true) }
            ?: QuestionFormat.CLINICAL_VIGNETTE
        val difficulty = Difficulty.entries.firstOrNull { it.name.equals(difficultyName, ignoreCase = true) }
            ?: Difficulty.MEDIUM

        val mediaAsset = if (!imageUrl.isNullOrBlank()) {
            val modality = ImageModality.entries.firstOrNull { it.name.equals(imageModalityName, ignoreCase = true) }
                ?: ImageModality.RADIOLOGY
            resolveMediaAsset(
                rawImage = imageUrl,
                modality = modality,
                caption = imageCaption ?: "Clinical Image"
            )
        } else null

        return Question(
            id = id,
            subjectId = subjectId,
            topicId = topicId,
            topicName = topicName,
            exam = exam,
            year = year,
            repeatTags = decodeStringList(repeatTagsJson),
            format = format,
            difficulty = difficulty,
            highYieldTags = decodeStringList(highYieldTagsJson),
            stem = stem,
            options = decodeStringList(optionsJson),
            correctOptionIndex = correctOptionIndex,
            mtfStatements = decodeMtfList(mtfStatementsJson),
            peerDistribution = decodeIntList(peerDistributionJson),
            media = mediaAsset,
            explanationSummary = explanationSummary,
            distractorExclusions = decodeStringList(distractorExclusionsJson),
            pearl = HighYieldPearl(
                title = pearlTitle.ifBlank { "High-Yield Clinical Pearl" },
                mnemonic = pearlMnemonic?.takeIf { it.isNotBlank() },
                keyPoints = decodeStringList(pearlKeyPointsJson),
                comparisonRows = decodePairList(pearlComparisonRowsJson)
            ),
            referenceCitation = referenceCitation,
            avgTimeSec = avgTimeSec.coerceAtLeast(15)
        )
    }

    fun CachedQuestionSummaryRow.toSummaryDomain(): Question {
        val exam = ExamType.entries.firstOrNull { it.name.equals(examName, ignoreCase = true) }
            ?: ExamType.NEET_PG
        val format = QuestionFormat.entries.firstOrNull { it.name.equals(formatName, ignoreCase = true) }
            ?: QuestionFormat.CLINICAL_VIGNETTE
        val difficulty = Difficulty.entries.firstOrNull { it.name.equals(difficultyName, ignoreCase = true) }
            ?: Difficulty.MEDIUM

        val mediaAsset = if (!imageUrl.isNullOrBlank()) {
            val modality = ImageModality.entries.firstOrNull { it.name.equals(imageModalityName, ignoreCase = true) }
                ?: ImageModality.RADIOLOGY
            ClinicalMediaAsset(
                imageUrl = imageUrl,
                modality = modality,
                caption = ""
            )
        } else null

        return Question(
            id = id,
            subjectId = subjectId,
            topicId = topicId,
            topicName = topicName,
            exam = exam,
            year = year,
            repeatTags = if (repeatTagsJson == "[]" || repeatTagsJson.isBlank()) emptyList() else decodeStringList(repeatTagsJson),
            format = format,
            difficulty = difficulty,
            highYieldTags = if (highYieldTagsJson == "[]" || highYieldTagsJson.isBlank()) emptyList() else decodeStringList(highYieldTagsJson),
            stem = "",
            options = emptyList(),
            correctOptionIndex = 0,
            mtfStatements = emptyList(),
            peerDistribution = emptyList(),
            media = mediaAsset,
            explanationSummary = "",
            distractorExclusions = emptyList(),
            pearl = HighYieldPearl(title = "", mnemonic = null, keyPoints = emptyList()),
            referenceCitation = "",
            avgTimeSec = avgTimeSec.coerceAtLeast(15)
        )
    }

    fun CachedPaperEntity.toDomain(): PreviousYearPaper {
        val exam = ExamType.entries.firstOrNull { it.name.equals(examName, ignoreCase = true) }
            ?: ExamType.NEET_PG
        return PreviousYearPaper(
            id = id,
            exam = exam,
            title = title,
            year = year,
            sessionLabel = sessionLabel,
            questionIds = decodeStringList(questionIdsJson),
            sectionMinutes = sectionMinutes
        )
    }

    fun CachedImageBankEntity.toDomain(): ImageBankItem {
        val modality = ImageModality.entries.firstOrNull { it.name.equals(modalityName, ignoreCase = true) }
            ?: ImageModality.RADIOLOGY
        return ImageBankItem(
            id = id,
            title = title,
            modality = modality,
            subjectId = subjectId,
            diagnosis = diagnosis,
            pearl = pearl,
            examTag = examTag,
            media = resolveMediaAsset(
                rawImage = imageUrl,
                modality = modality,
                caption = caption
            ),
            linkedQuestionId = linkedQuestionId
        )
    }

    fun encodeStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    fun encodeIntList(list: List<Int>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    fun encodeMtfList(list: List<MtfStatement>): String {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(JSONObject().apply {
                put("statement", item.statement)
                put("isTrue", item.isTrue)
            })
        }
        return arr.toString()
    }

    fun encodePairList(list: List<Pair<String, String>>): String {
        val arr = JSONArray()
        list.forEach { (k, v) ->
            arr.put(JSONArray().apply {
                put(k)
                put(v)
            })
        }
        return arr.toString()
    }

    fun decodeStringList(raw: String): List<String> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())

    fun decodeIntList(raw: String): List<Int> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { arr.optInt(it, 25) }
    }.getOrDefault(emptyList())

    fun decodeMtfList(raw: String): List<MtfStatement> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { idx ->
            val obj = arr.getJSONObject(idx)
            MtfStatement(
                statement = obj.optString("statement"),
                isTrue = obj.optBoolean("isTrue", false)
            )
        }
    }.getOrDefault(emptyList())

    fun decodePairList(raw: String): List<Pair<String, String>> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val pair = arr.optJSONArray(i)
                if (pair != null && pair.length() >= 2) {
                    add(pair.optString(0) to pair.optString(1))
                }
            }
        }
    }.getOrDefault(emptyList())
}
