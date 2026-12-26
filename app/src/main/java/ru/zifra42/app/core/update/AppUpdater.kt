package ru.zifra42.app.core.update

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import ru.zifra42.app.MainActivity
import ru.zifra42.app.R
import ru.zifra42.app.core.notifications.ZifraNotificationChannels
import ru.zifra42.app.feature.widget.ZifraScheduleWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import ru.zifra42.app.BuildConfig
import ru.zifra42.app.core.model.BuildIdentity
import ru.zifra42.app.core.model.UpdateChannel
import ru.zifra42.app.core.model.UpdateEligibility
import ru.zifra42.app.core.model.evaluateUpdateEligibility
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest

private const val CHECKSUMS_FILE_NAME = "SHA256SUMS.txt"
internal const val MAX_APK_DOWNLOAD_BYTES: Long = 120L * 1024L * 1024L

private val allowedDownloadHosts = setOf(
    "github.com",
    "objects.githubusercontent.com",
    "release-assets.githubusercontent.com",
)

internal fun isAllowedUpdateUrl(rawUrl: String): Boolean {
    val parsed = rawUrl.toHttpUrlOrNull() ?: return false
    return parsed.isHttps && parsed.host.lowercase() in allowedDownloadHosts
}

internal fun sanitizeUpdateFileName(raw: String): String {
    val cleaned = raw.substringAfterLast('/').substringAfterLast('\\')
        .replace(Regex("[^a-zA-Z0-9._-]"), "_")
        .trimStart('.')
    if (cleaned.isEmpty() || cleaned == "." || cleaned == "..") return "zifra42-update.apk"
    return if (cleaned.endsWith(".apk", ignoreCase = true)) cleaned else "$cleaned.apk"
}

@Serializable
data class ReleaseAsset(
    val name: String,
    @SerialName("browser_download_url") val browserDownloadUrl: String,
    val size: Long = 0L,
    @SerialName("content_type") val contentType: String = "",
)

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String,
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val assets: List<ReleaseAsset> = emptyList(),
)

data class ReleaseInfo(
    val tagName: String,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val isPrerelease: Boolean,
    val apkAsset: ReleaseAsset,
    val expectedSha256: String?,
    val isImportant: Boolean = false,
)

/**
 * Recognizes releases explicitly marked as important/critical by the maintainer
 * in the GitHub release title or notes.
 */
fun isImportantRelease(name: String, body: String): Boolean {
    val text = "$name\n$body".lowercase()
    val markers = listOf(
        "[important]",
        "[urgent]",
        "[critical]",
        "[required]",
        "important: true",
        "priority: high",
        "priority: critical",
        "важное обновление",
        "критическое обновление",
        "обязательное обновление",
        "важная версия",
    )
    return markers.any { text.contains(it) }
}

sealed interface UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data object NoReleases : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(val progress: Float) : UpdateDownloadState
    data object Verifying : UpdateDownloadState
    data class ReadyToInstall(val file: File, val sha256: String) : UpdateDownloadState
    data class ChecksumMismatch(val expected: String, val actual: String) : UpdateDownloadState
    data class Error(val message: String) : UpdateDownloadState
}

internal data class ReleaseCandidate(
    val tagName: String,
    val prerelease: Boolean,
    val draft: Boolean,
)

/** Selects the highest SemVer non-draft release matching the requested channel. */
internal fun selectReleaseCandidate(
    candidates: List<ReleaseCandidate>,
    channel: UpdateChannel,
): ReleaseCandidate? {
    val eligible = candidates.filter { candidate ->
        !candidate.draft && (channel == UpdateChannel.BETA || !candidate.prerelease)
    }
    if (eligible.isEmpty()) return null
    return eligible.maxWithOrNull { a, b ->
        val va = parseSemVer(a.tagName)
        val vb = parseSemVer(b.tagName)
        when {
            va != null && vb != null -> compareSemVer(va, vb)
            va != null -> 1
            vb != null -> -1
            else -> 0
        }
    }
}

private fun selectReleaseDto(
    releases: List<GitHubReleaseDto>,
    channel: UpdateChannel,
): GitHubReleaseDto? {
    val picked = selectReleaseCandidate(
        releases.map { ReleaseCandidate(it.tagName, it.prerelease, it.draft) },
        channel,
    ) ?: return null
    return releases.firstOrNull { !it.draft && it.tagName == picked.tagName }
}

/** Pure JVM-testable version comparator supporting SemVer + alpha/beta/rc prerelease suffixes. */
fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
    val remote = parseSemVer(remoteTag) ?: return false
    val current = parseSemVer(currentVersion) ?: return false
    return compareSemVer(remote, current) > 0
}

private data class ParsedSemVer(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val preRelease: List<String>,
)

private fun parseSemVer(raw: String): ParsedSemVer? {
    val cleaned = raw.trim().removePrefix("v").removePrefix("V")
    if (cleaned.isEmpty()) return null
    val mainAndPre = cleaned.substringBefore('+').split('-', limit = 2)
    val nums = mainAndPre[0].split('.')
    if (nums.isEmpty()) return null
    val major = nums.getOrNull(0)?.toIntOrNull() ?: return null
    val minor = nums.getOrNull(1)?.toIntOrNull() ?: 0
    val patch = nums.getOrNull(2)?.toIntOrNull() ?: 0
    val pre = if (mainAndPre.size > 1 && mainAndPre[1].isNotBlank()) {
        mainAndPre[1].split('.')
    } else {
        emptyList()
    }
    return ParsedSemVer(major, minor, patch, pre)
}

private fun compareSemVer(a: ParsedSemVer, b: ParsedSemVer): Int {
    if (a.major != b.major) return a.major.compareTo(b.major)
    if (a.minor != b.minor) return a.minor.compareTo(b.minor)
    if (a.patch != b.patch) return a.patch.compareTo(b.patch)
    if (a.preRelease.isEmpty() && b.preRelease.isEmpty()) return 0
    if (a.preRelease.isEmpty()) return 1
    if (b.preRelease.isEmpty()) return -1
    val len = maxOf(a.preRelease.size, b.preRelease.size)
    for (i in 0 until len) {
        val partA = a.preRelease.getOrNull(i) ?: return -1
        val partB = b.preRelease.getOrNull(i) ?: return 1
        val numA = partA.toIntOrNull()
        val numB = partB.toIntOrNull()
        val cmp = when {
            numA != null && numB != null -> numA.compareTo(numB)
            numA != null -> -1
            numB != null -> 1
            else -> partA.compareTo(partB)
        }
        if (cmp != 0) return cmp
    }
    return 0
}

/** Parses standard sha256sum output lines (`<64-hex>  <file>` or `<64-hex> *<file>`). */
fun parseSha256Sums(content: String): Map<String, String> {
    val result = linkedMapOf<String, String>()
    val regex = Regex("^\\s*([0-9a-fA-F]{64})\\s+\\*?([^\\s]+)\\s*$")
    for (line in content.lineSequence()) {
        val match = regex.matchEntire(line) ?: continue
        val hash = match.groupValues[1].lowercase()
        val name = match.groupValues[2].substringAfterLast('/')
        result[name] = hash
    }
    return result
}

/** Fallback parser extracting a SHA-256 hex digest next to `fileName` inside release notes. */
fun extractInlineSha256(releaseBody: String, fileName: String): String? {
    val escaped = Regex.escape(fileName)
    val rowRegex = Regex("$escaped[^\\n]*?([0-9a-fA-F]{64})")
    val match = rowRegex.find(releaseBody)
    if (match != null) return match.groupValues[1].lowercase()
    val reversedRegex = Regex("([0-9a-fA-F]{64})[^\\n]*?$escaped")
    return reversedRegex.find(releaseBody)?.groupValues?.get(1)?.lowercase()
}

/** Selects the best APK asset for the device's ABI list, falling back to universal APK. */
fun selectBestApkAsset(assets: List<ReleaseAsset>, supportedAbis: List<String>): ReleaseAsset? {
    val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
    if (apks.isEmpty()) return null
    for (abi in supportedAbis) {
        apks.firstOrNull { it.name.contains(abi, ignoreCase = true) }?.let { return it }
    }
    apks.firstOrNull { it.name.contains("universal", ignoreCase = true) }?.let { return it }
    return apks.first()
}

/** Streams a file in 64KB chunks to compute lowercase SHA-256 hex without loading it into RAM. */
fun computeFileSha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(64 * 1024)
    FileInputStream(file).use { input ->
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

fun verifyFileSha256(file: File, expectedHex: String): Boolean {
    val normalized = expectedHex.trim().lowercase()
    if (!normalized.matches(Regex("^[0-9a-f]{64}$"))) return false
    if (!file.exists() || !file.isFile) return false
    return computeFileSha256(file) == normalized
}

/**
 * User-triggered GitHub Releases updater with mandatory SHA-256 verification.
 * Performs zero background polling and cleans up stale/tampered APKs immediately.
 */
class AppUpdater(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val json: Json,
    private val buildIdentity: BuildIdentity = BuildIdentity.current(),
) {
    private val downloadMutex = Mutex()

    fun canRequestPackageInstalls(): Boolean = context.packageManager.canRequestPackageInstalls()

    private suspend fun emitState(onState: (UpdateDownloadState) -> Unit, state: UpdateDownloadState) {
        withContext(Dispatchers.Main.immediate) { onState(state) }
    }
    suspend fun checkLatestRelease(
        channel: UpdateChannel = UpdateChannel.BETA,
        currentVersion: String = BuildConfig.VERSION_NAME,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val repo = when (val eligibility = evaluateUpdateEligibility(buildIdentity)) {
            is UpdateEligibility.Blocked -> return@withContext UpdateCheckResult.Error(eligibility.reason)
            is UpdateEligibility.Allowed -> eligibility.repo
        }
        try {
            val dto = fetchReleaseForChannel(channel, repo) ?: return@withContext UpdateCheckResult.NoReleases
            if (dto.draft) return@withContext UpdateCheckResult.NoReleases
            if (!isNewerVersion(dto.tagName, currentVersion)) {
                return@withContext UpdateCheckResult.UpToDate(currentVersion)
            }
            val apk = selectBestApkAsset(dto.assets, Build.SUPPORTED_ABIS.toList())
                ?: return@withContext UpdateCheckResult.Error("В релизе ${dto.tagName} не найден APK-файл.")
            val expectedSha = fetchExpectedSha256(dto, apk.name)
            UpdateCheckResult.UpdateAvailable(
                ReleaseInfo(
                    tagName = dto.tagName,
                    name = dto.name.ifBlank { dto.tagName },
                    body = dto.body,
                    htmlUrl = dto.htmlUrl,
                    isPrerelease = dto.prerelease,
                    apkAsset = apk,
                    expectedSha256 = expectedSha,
                    isImportant = isImportantRelease(dto.name.ifBlank { dto.tagName }, dto.body),
                ),
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            UpdateCheckResult.Error(error.message ?: "Не удалось проверить обновления.")
        }
    }

    private fun fetchReleaseForChannel(channel: UpdateChannel, repo: String): GitHubReleaseDto? {
        val latestUrl = "https://api.github.com/repos/$repo/releases/latest"
        val listUrl = "https://api.github.com/repos/$repo/releases?per_page=15"
        if (channel == UpdateChannel.STABLE) {
            val latestReq = Request.Builder()
                .url(latestUrl)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "Zifra42-Android/${BuildConfig.VERSION_NAME}")
                .build()
            httpClient.newCall(latestReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val dto = json.decodeFromString<GitHubReleaseDto>(resp.body.string())
                    if (!dto.draft && !dto.prerelease) return dto
                } else if (resp.code != 404) {
                    throw IOException("GitHub API вернул HTTP ${resp.code}")
                }
            }
        }
        val listReq = Request.Builder()
            .url(listUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Zifra42-Android/${BuildConfig.VERSION_NAME}")
            .build()
        httpClient.newCall(listReq).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("GitHub API вернул HTTP ${resp.code}")
            val list = json.decodeFromString<List<GitHubReleaseDto>>(resp.body.string())
            return selectReleaseDto(list, channel)
        }
    }

    private fun fetchExpectedSha256(release: GitHubReleaseDto, apkName: String): String? {
        val sumsAsset = release.assets.firstOrNull {
            it.name.equals(CHECKSUMS_FILE_NAME, ignoreCase = true)
        }
        if (sumsAsset != null && isAllowedUpdateUrl(sumsAsset.browserDownloadUrl)) {
            val req = Request.Builder()
                .url(sumsAsset.browserDownloadUrl)
                .header("User-Agent", "Zifra42-Android/${BuildConfig.VERSION_NAME}")
                .build()
            runCatching {
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val map = parseSha256Sums(resp.body.string())
                        map[apkName]?.let { return it }
                    }
                }
            }
        }
        return extractInlineSha256(release.body, apkName)
    }

    suspend fun downloadAndVerify(
        release: ReleaseInfo,
        onState: (UpdateDownloadState) -> Unit,
    ): UpdateDownloadState = downloadMutex.withLock {
        withContext(Dispatchers.IO) {
            val expected = release.expectedSha256?.trim()?.lowercase()
            if (expected.isNullOrBlank() || !expected.matches(Regex("^[0-9a-f]{64}$"))) {
                val err = UpdateDownloadState.Error(
                    "В релизе отсутствует SHA-256 контрольная сумма. Скачайте APK вручную со страницы GitHub.",
                )
                emitState(onState, err)
                return@withContext err
            }
            if (!isAllowedUpdateUrl(release.apkAsset.browserDownloadUrl)) {
                val err = UpdateDownloadState.Error(
                    "Недопустимый источник загрузки APK. Используйте официальный GitHub Releases.",
                )
                emitState(onState, err)
                return@withContext err
            }

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Remove stale APK files before downloading a fresh release.
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

            val safeName = sanitizeUpdateFileName(release.apkAsset.name)
            val targetFile = File(updatesDir, safeName)
            if (targetFile.canonicalFile.parentFile != updatesDir.canonicalFile) {
                val err = UpdateDownloadState.Error("Небезопасный путь сохранения обновления.")
                emitState(onState, err)
                return@withContext err
            }
            try {
                emitState(onState, UpdateDownloadState.Downloading(0f))
                val req = Request.Builder()
                    .url(release.apkAsset.browserDownloadUrl)
                    .header("User-Agent", "Zifra42-Android/${BuildConfig.VERSION_NAME}")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("Ошибка загрузки: HTTP ${resp.code}")
                    }
                    val body = resp.body
                    val total = if (body.contentLength() > 0L) body.contentLength() else release.apkAsset.size
                    if (total > MAX_APK_DOWNLOAD_BYTES) {
                        throw IOException("Размер обновления превышает допустимый лимит 120 МБ.")
                    }
                    var downloaded = 0L
                    val buf = ByteArray(32 * 1024)
                    var lastPct = -1
                    body.byteStream().use { input ->
                        FileOutputStream(targetFile).use { output ->
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                downloaded += read
                                if (downloaded > MAX_APK_DOWNLOAD_BYTES) {
                                    throw IOException("Размер обновления превышает допустимый лимит 120 МБ.")
                                }
                                output.write(buf, 0, read)
                                if (total > 0L) {
                                    val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                                    if (pct != lastPct) {
                                        lastPct = pct
                                        emitState(onState, UpdateDownloadState.Downloading(pct / 100f))
                                    }
                                }
                            }
                        }
                    }
                }
                emitState(onState, UpdateDownloadState.Verifying)
                val actual = computeFileSha256(targetFile)
                if (actual != expected) {
                    runCatching { targetFile.delete() }
                    val mismatch = UpdateDownloadState.ChecksumMismatch(expected, actual)
                    emitState(onState, mismatch)
                    return@withContext mismatch
                }
                val ready = UpdateDownloadState.ReadyToInstall(targetFile, actual)
                emitState(onState, ready)
                ready
            } catch (error: CancellationException) {
                runCatching { targetFile.delete() }
                throw error
            } catch (error: Exception) {
                runCatching { targetFile.delete() }
                val err = UpdateDownloadState.Error(error.message ?: "Не удалось загрузить обновление.")
                emitState(onState, err)
                err
            }
        }
    }

    fun buildInstallPermissionIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun buildInstallIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    companion object {
        private const val UPDATE_NOTIFICATION_ID = 4299

        fun postImportantUpdateNotification(context: Context, release: ReleaseInfo) {
            if (!release.isImportant) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            ZifraNotificationChannels.ensureCreated(context)
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(ZifraScheduleWidgetProvider.EXTRA_TARGET, "update")
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                UPDATE_NOTIFICATION_ID,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, ZifraNotificationChannels.CHANNEL_NEWS)
                .setSmallIcon(R.drawable.ic_stat_zifra)
                .setColor(ZifraNotificationChannels.BRAND_ACCENT_COLOR)
                .setContentTitle("Важное обновление Zifra 42 (${release.tagName})")
                .setContentText("Вышла важная версия приложения. Нажмите, чтобы обновиться.")
                .setStyle(
                    NotificationCompat.BigTextStyle().bigText(
                        "Доступно важное обновление ${release.tagName}. Откройте приложение, чтобы установить новую версию.",
                    ),
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()
            NotificationManagerCompat.from(context).notify(UPDATE_NOTIFICATION_ID, notification)
        }
    }
}
