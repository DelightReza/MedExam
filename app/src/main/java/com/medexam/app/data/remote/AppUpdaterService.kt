package com.medexam.app.data.remote

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.medexam.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val changelogMarkdown: String,
    val htmlUrl: String,
    val publishedAtLabel: String,
    val publishedAtDateTimeLabel: String,
    val releaseTimestampMillis: Long,
    val isPrerelease: Boolean,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
    val apkSha256: String?
) {
    val shortSha256: String?
        get() = apkSha256?.take(12)
}

data class ReleaseFetchResult(
    val selectedRelease: AppReleaseInfo?,
    val hasPrereleaseAvailable: Boolean
)

data class UpdateEvaluation(
    val isUpdateAvailable: Boolean,
    val matchReason: String? = null,
    val installedApkSha256: String? = null
)

sealed interface AppUpdateStatus {
    data object Idle : AppUpdateStatus
    data object Checking : AppUpdateStatus
    data class UpToDate(
        val latestRelease: AppReleaseInfo? = null,
        val hasPrereleaseAvailable: Boolean = false
    ) : AppUpdateStatus
    data class UpdateAvailable(
        val release: AppReleaseInfo,
        val matchReason: String? = null
    ) : AppUpdateStatus
    data class Downloading(
        val release: AppReleaseInfo,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val matchReason: String? = null
    ) : AppUpdateStatus {
        val progress: Float?
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
    }
    data class PermissionRequired(
        val release: AppReleaseInfo,
        val apkFilePath: String,
        val matchReason: String? = null
    ) : AppUpdateStatus
    data class ReadyToInstall(
        val release: AppReleaseInfo,
        val apkFilePath: String,
        val matchReason: String? = null
    ) : AppUpdateStatus
    data class Error(
        val message: String,
        val release: AppReleaseInfo? = null,
        val matchReason: String? = null
    ) : AppUpdateStatus
}

class AppUpdaterService {

    companion object {
        const val DEFAULT_RELEASES_URL = "https://github.com/DelightReza/MedExam/releases"
        private const val APK_MIME_TYPE = "application/vnd.android.package-archive"
        private val HEX_64_REGEX = Regex("^[a-fA-F0-9]{64}$")
        private val BODY_SHA256_REGEX = Regex(
            """(?i)sha-?256\s*[:=\-]?\s*`?([a-f0-9]{64})`?"""
        )
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun fetchLatestRelease(
        owner: String = "DelightReza",
        repo: String = "MedExam",
        includePrereleases: Boolean = false
    ): Result<ReleaseFetchResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOwner = owner.trim().ifBlank { "DelightReza" }
            val cleanRepo = repo.trim().ifBlank { "MedExam" }
            val apiUrl = "https://api.github.com/repos/$cleanOwner/$cleanRepo/releases?per_page=15"

            val request = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "MedExam-Android/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@runCatching ReleaseFetchResult(null, hasPrereleaseAvailable = false)
                }
                if (!response.isSuccessful) {
                    throw IOException("Unable to check releases (HTTP ${response.code})")
                }
                val body = response.body?.string().orEmpty().trim()
                if (body.isBlank()) {
                    return@runCatching ReleaseFetchResult(null, hasPrereleaseAvailable = false)
                }

                val arr = JSONArray(body)
                val allPublished = mutableListOf<AppReleaseInfo>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optBoolean("draft", false)) continue
                    parseRelease(obj, cleanOwner, cleanRepo)?.let { allPublished.add(it) }
                }

                if (allPublished.isEmpty()) {
                    return@runCatching ReleaseFetchResult(null, hasPrereleaseAvailable = false)
                }

                val hasPrerelease = allPublished.any { it.isPrerelease }

                val selected = if (includePrereleases) {
                    // For pre-releases / test builds, version may stay identical across builds;
                    // pick the most recently updated/published release (preferring releases with an APK).
                    allPublished.sortedWith(
                        compareByDescending<AppReleaseInfo> { !it.apkDownloadUrl.isNullOrBlank() }
                            .thenByDescending { it.releaseTimestampMillis }
                            .thenComparator { a, b -> compareVersions(b.versionName, a.versionName) }
                    ).firstOrNull()
                } else {
                    // Stable channel: ignore prereleases and pick the highest semantic version.
                    allPublished
                        .filter { !it.isPrerelease }
                        .sortedWith { a, b ->
                            val cmp = compareVersions(b.versionName, a.versionName)
                            if (cmp != 0) cmp else b.releaseTimestampMillis.compareTo(a.releaseTimestampMillis)
                        }
                        .firstOrNull()
                }

                ReleaseFetchResult(
                    selectedRelease = selected,
                    hasPrereleaseAvailable = hasPrerelease
                )
            }
        }
    }

    /**
     * Evaluates whether [release] should be offered as an update.
     * - When [includePrereleases] is false: compares semantic versions against [BuildConfig.VERSION_NAME].
     * - When [includePrereleases] is true: skips version comparison and compares APK SHA-256 first,
     *   falling back to APK/release date-time vs installed APK timestamp when SHA-256 is unavailable.
     */
    suspend fun evaluateUpdate(
        context: Context,
        release: AppReleaseInfo,
        includePrereleases: Boolean
    ): UpdateEvaluation = withContext(Dispatchers.IO) {
        if (!includePrereleases) {
            val isNewer = isNewerVersion(release.versionName, BuildConfig.VERSION_NAME)
            return@withContext UpdateEvaluation(
                isUpdateAvailable = isNewer,
                matchReason = if (isNewer) "New version ${release.tagName}" else null
            )
        }

        // Pre-release / test build mode: ignore version equality; check APK SHA-256 first, then date-time.
        val localSha256 = computeInstalledApkSha256(context)
        val remoteSha256 = release.apkSha256

        if (!remoteSha256.isNullOrBlank() && !localSha256.isNullOrBlank()) {
            val isSameBuild = remoteSha256.equals(localSha256, ignoreCase = true)
            return@withContext UpdateEvaluation(
                isUpdateAvailable = !isSameBuild,
                matchReason = if (!isSameBuild) "New build detected (APK SHA-256 changed)" else null,
                installedApkSha256 = localSha256
            )
        }

        // Fallback when GitHub asset SHA-256 digest or local APK hash is unavailable: compare timestamps.
        val installedAtMillis = getInstalledApkTimestampMillis(context)
        if (release.releaseTimestampMillis > 0L && installedAtMillis > 0L) {
            val isNewerByTime = release.releaseTimestampMillis > installedAtMillis
            return@withContext UpdateEvaluation(
                isUpdateAvailable = isNewerByTime,
                matchReason = if (isNewerByTime) "Newer build published (${release.publishedAtDateTimeLabel})" else null,
                installedApkSha256 = localSha256
            )
        }

        // Final safety fallback if neither SHA-256 nor timestamps could be resolved
        val isNewerByVersion = isNewerVersion(release.versionName, BuildConfig.VERSION_NAME)
        UpdateEvaluation(
            isUpdateAvailable = isNewerByVersion,
            matchReason = if (isNewerByVersion) "New version ${release.tagName}" else null,
            installedApkSha256 = localSha256
        )
    }

    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val url = release.apkDownloadUrl?.trim().orEmpty()
            require(url.startsWith("https://", ignoreCase = true)) {
                "No direct APK file found in this release."
            }

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Clean previous cached APKs so cache stays compact
            updatesDir.listFiles()?.forEach { existing ->
                if (existing.isFile && (existing.name.endsWith(".apk", ignoreCase = true) ||
                        existing.name.endsWith(".part", ignoreCase = true))
                ) {
                    existing.delete()
                }
            }

            val rawName = release.apkFileName?.takeIf { it.isNotBlank() }
                ?: "MedExam-v${release.versionName}.apk"
            val safeFileName = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                .let { if (it.endsWith(".apk", ignoreCase = true)) it else "$it.apk" }

            val targetFile = File(updatesDir, safeFileName)
            val tempFile = File(updatesDir, "$safeFileName.part")

            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", "MedExam-Android/${BuildConfig.VERSION_NAME}")
                .build()

            val digest = MessageDigest.getInstance("SHA-256")
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Download failed (HTTP ${response.code})")
                }
                val body = response.body ?: throw IOException("Empty APK download response")
                val totalBytes = body.contentLength().takeIf { it > 0L } ?: release.apkSizeBytes
                var downloaded = 0L
                var lastEmitTime = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= 120L || downloaded == totalBytes) {
                                lastEmitTime = now
                                onProgress(downloaded, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }
                onProgress(downloaded, if (totalBytes > 0L) totalBytes else downloaded)
            }

            // Verify integrity if GitHub release provided a SHA-256 digest
            val expectedSha = release.apkSha256
            if (!expectedSha.isNullOrBlank()) {
                val downloadedSha = digest.digest().toHexString()
                if (!downloadedSha.equals(expectedSha, ignoreCase = true)) {
                    tempFile.delete()
                    throw IOException("Downloaded APK failed SHA-256 verification. Please retry.")
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            targetFile
        }
    }

    fun computeInstalledApkSha256(context: Context): String? {
        return runCatching {
            val apkPath = context.applicationInfo?.sourceDir ?: return null
            val apkFile = File(apkPath)
            if (!apkFile.exists() || !apkFile.canRead()) return null
            val md = MessageDigest.getInstance("SHA-256")
            FileInputStream(apkFile).use { input ->
                val buffer = ByteArray(32 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    md.update(buffer, 0, read)
                }
            }
            md.digest().toHexString()
        }.getOrNull()
    }

    fun getInstalledApkTimestampMillis(context: Context): Long {
        return runCatching {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            pkgInfo.lastUpdateTime.takeIf { it > 0L }
                ?: context.applicationInfo?.sourceDir?.let { File(it).lastModified() }
                ?: 0L
        }.getOrDefault(0L)
    }

    fun isNewerVersion(remoteVersion: String, currentVersion: String = BuildConfig.VERSION_NAME): Boolean {
        return compareVersions(remoteVersion, currentVersion) > 0
    }

    fun compareVersions(v1: String, v2: String): Int {
        val parts1 = extractNumericSegments(v1)
        val parts2 = extractNumericSegments(v2)
        val maxLen = maxOf(parts1.size, parts2.size)
        for (i in 0 until maxLen) {
            val a = parts1.getOrElse(i) { 0 }
            val b = parts2.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        return 0
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createInstallPermissionIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        require(apkFile.exists() && apkFile.length() > 0L) {
            "Downloaded APK file is missing. Please download again."
        }
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    fun createShareReleaseIntent(
        release: AppReleaseInfo?,
        fallbackReleasesUrl: String = DEFAULT_RELEASES_URL
    ): Intent {
        val targetUrl = release?.htmlUrl?.takeIf { it.isNotBlank() } ?: fallbackReleasesUrl
        val versionSuffix = release?.tagName?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
        val shareText = buildString {
            append("Check out MedExam$versionSuffix — Medical PG exam prep app for FMGE, INI-CET & NEET PG:\n")
            append(targetUrl)
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "MedExam App$versionSuffix")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        return Intent.createChooser(sendIntent, "Share MedExam Release Link")
    }

    private fun parseRelease(obj: JSONObject, owner: String, repo: String): AppReleaseInfo? {
        val tagName = obj.optString("tag_name").trim()
        if (tagName.isBlank()) return null
        val cleanVersion = normalizeVersionString(tagName)
        val title = obj.optString("name").trim().ifBlank { "MedExam $tagName" }
        val body = obj.optString("body").trim()
        val htmlUrl = obj.optString("html_url").trim()
            .ifBlank { "https://github.com/$owner/$repo/releases" }
        val publishedRaw = obj.optString("published_at").ifBlank { obj.optString("created_at") }
        val publishedMillis = parseIsoTimestampMillis(publishedRaw)
        val isPrerelease = obj.optBoolean("prerelease", false)

        var apkUrl: String? = null
        var apkName: String? = null
        var apkSize = 0L
        var apkSha256: String? = null
        var apkTimestampMillis = 0L

        val assets = obj.optJSONArray("assets") ?: JSONArray()
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name").trim()
            val contentType = asset.optString("content_type").trim()
            val downloadUrl = asset.optString("browser_download_url").trim()
            if (downloadUrl.isBlank()) continue
            if (name.endsWith(".apk", ignoreCase = true) ||
                contentType.equals(APK_MIME_TYPE, ignoreCase = true)
            ) {
                apkUrl = downloadUrl
                apkName = name
                apkSize = asset.optLong("size", 0L)
                apkSha256 = extractSha256Digest(asset.optString("digest"))
                val assetUpdatedRaw = asset.optString("updated_at").ifBlank { asset.optString("created_at") }
                apkTimestampMillis = parseIsoTimestampMillis(assetUpdatedRaw)
                break
            }
        }

        // Secondary fallback: extract SHA-256 from release body if GitHub asset digest wasn't returned
        if (apkSha256 == null && body.isNotBlank()) {
            apkSha256 = BODY_SHA256_REGEX.find(body)?.groupValues?.getOrNull(1)?.lowercase(Locale.US)
        }

        val effectiveTimestampMillis = maxOf(apkTimestampMillis, publishedMillis)

        return AppReleaseInfo(
            tagName = tagName,
            versionName = cleanVersion,
            title = title,
            changelogMarkdown = body.ifBlank {
                "> **Installation Note:** If Google Play Protect shows a \"Harmful app blocked\" or \"May be harmful\" warning during installation, tap **More details** > **Install anyway** (you can choose either **Send** or **Don't send** when asked to scan)."
            },
            htmlUrl = htmlUrl,
            publishedAtLabel = formatMillisDate(effectiveTimestampMillis),
            publishedAtDateTimeLabel = formatMillisDateTime(effectiveTimestampMillis),
            releaseTimestampMillis = effectiveTimestampMillis,
            isPrerelease = isPrerelease,
            apkDownloadUrl = apkUrl,
            apkFileName = apkName,
            apkSizeBytes = apkSize,
            apkSha256 = apkSha256
        )
    }

    private fun extractSha256Digest(rawDigest: String?): String? {
        if (rawDigest.isNullOrBlank()) return null
        val cleaned = rawDigest.trim()
            .removePrefix("sha256:")
            .removePrefix("SHA256:")
            .trim()
        return if (HEX_64_REGEX.matches(cleaned)) cleaned.lowercase(Locale.US) else null
    }

    private fun ByteArray.toHexString(): String = joinToString("") { byte ->
        "%02x".format(Locale.US, byte)
    }

    private fun normalizeVersionString(tag: String): String {
        return tag.trim().removePrefix("v").removePrefix("V")
    }

    private fun extractNumericSegments(version: String): List<Int> {
        val core = normalizeVersionString(version).substringBefore('-').substringBefore('+')
        return core.split('.').mapNotNull { seg ->
            seg.takeWhile { it.isDigit() }.toIntOrNull()
        }.ifEmpty { listOf(0) }
    }

    private fun parseIsoTimestampMillis(iso: String): Long {
        if (iso.isBlank()) return 0L
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(iso)?.time
            }.getOrNull()
            if (parsed != null && parsed > 0L) return parsed
        }
        return 0L
    }

    private fun formatMillisDate(millis: Long): String {
        if (millis <= 0L) return ""
        return runCatching {
            SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(millis))
        }.getOrDefault("")
    }

    private fun formatMillisDateTime(millis: Long): String {
        if (millis <= 0L) return ""
        return runCatching {
            SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()).format(Date(millis))
        }.getOrDefault("")
    }
}
