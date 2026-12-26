package com.pretair.launcher.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.pretair.launcher.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long
)

enum class InstallLaunchResult {
    LAUNCHED,
    NEEDS_PERMISSION,
    FAILED
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("name") val name: String = "",
    @SerialName("body") val body: String = "",
    @SerialName("draft") val draft: Boolean = false,
    @SerialName("assets") val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
private data class GitHubAssetDto(
    @SerialName("name") val name: String = "",
    @SerialName("size") val size: Long = 0L,
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

class UpdateManager(context: Context) {

    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Checks latest GitHub release without hitting api.github.com rate limits (HTTP 403 on shared VPNs).
     * Uses github.com/<repo>/releases/latest redirect + expanded_assets HTML fragment,
     * with api.github.com as optional secondary fallback.
     */
    suspend fun checkForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): Result<UpdateInfo?> = withContext(Dispatchers.IO) {
        val webResult = runCatching { checkViaWebRedirect(currentVersion) }
        if (webResult.isSuccess) {
            return@withContext webResult
        }
        runCatching { checkViaGitHubApi(currentVersion) }
    }

    private fun checkViaWebRedirect(currentVersion: String): UpdateInfo? {
        val latestUrl = "https://github.com/${BuildConfig.GITHUB_REPO}/releases/latest"
        val conn = (URL(latestUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) PretairLauncher/$currentVersion")
        }

        val location = try {
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) return null
            if (code !in 300..399) {
                error("Неожиданный ответ GitHub ($code)")
            }
            conn.getHeaderField("Location") ?: error("Нет заголовка Location")
        } finally {
            conn.disconnect()
        }

        // Location example: https://github.com/PlasmaXY11533/Pretair-Launcher/releases/tag/v1.1.0
        val tagName = location.substringAfter("/releases/tag/", missingDelimiterValue = "")
            .substringBefore('?')
            .substringBefore('#')
            .trim()
        if (tagName.isBlank()) return null

        val remoteVersion = normalizeVersion(tagName)
        if (!isNewerVersion(remoteVersion, currentVersion)) {
            return null
        }

        val apkDownloadUrl = findApkDownloadUrlFromExpandedAssets(tagName, currentVersion)
            ?: "https://github.com/${BuildConfig.GITHUB_REPO}/releases/download/$tagName/Pretair-Launcher-$tagName.apk"

        return UpdateInfo(
            versionName = remoteVersion,
            tagName = tagName,
            releaseNotes = "Новая версия Pretair Launcher v$remoteVersion",
            apkDownloadUrl = apkDownloadUrl,
            apkSizeBytes = 0L
        )
    }

    private fun findApkDownloadUrlFromExpandedAssets(tagName: String, currentVersion: String): String? {
        val assetsUrl = "https://github.com/${BuildConfig.GITHUB_REPO}/releases/expanded_assets/$tagName"
        val conn = (URL(assetsUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) PretairLauncher/$currentVersion")
        }

        return try {
            if (conn.responseCode !in 200..299) return null
            val html = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val regex = Regex("""/${Regex.escape(BuildConfig.GITHUB_REPO)}/releases/download/[^"'\s<>]+\.apk""", RegexOption.IGNORE_CASE)
            val match = regex.find(html)?.value ?: return null
            "https://github.com$match"
        } finally {
            conn.disconnect()
        }
    }

    private fun checkViaGitHubApi(currentVersion: String): UpdateInfo? {
        val apiUrl = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest"
        val connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "PretairLauncher/$currentVersion")
        }

        return try {
            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) return null
            if (code !in 200..299) error("GitHub API вернул код $code")

            val bodyText = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val release = json.decodeFromString<GitHubReleaseDto>(bodyText)
            if (release.draft || release.tagName.isBlank()) return null

            val remoteVersion = normalizeVersion(release.tagName)
            if (!isNewerVersion(remoteVersion, currentVersion)) return null

            val apkAsset = release.assets.firstOrNull { asset ->
                asset.name.endsWith(".apk", ignoreCase = true) && asset.browserDownloadUrl.isNotBlank()
            } ?: return null

            UpdateInfo(
                versionName = remoteVersion,
                tagName = release.tagName,
                releaseNotes = release.body.trim(),
                apkDownloadUrl = apkAsset.browserDownloadUrl,
                apkSizeBytes = apkAsset.size
            )
        } finally {
            connection.disconnect()
        }
    }

    suspend fun downloadApk(
        updateInfo: UpdateInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
            val tempFile = File(updatesDir, "pretair-update.apk.part")
            val finalFile = File(updatesDir, "pretair-update.apk")

            if (tempFile.exists()) tempFile.delete()
            if (finalFile.exists()) finalFile.delete()

            val connection = openFollowingRedirects(updateInfo.apkDownloadUrl)
            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    error("Ошибка загрузки APK (HTTP $code)")
                }

                val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: updateInfo.apkSizeBytes
                var downloaded = 0L
                var lastReportTime = 0L

                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastReportTime >= 100L || (totalBytes > 0L && downloaded >= totalBytes)) {
                                lastReportTime = now
                                onProgress(downloaded, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }

                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }
                finalFile
            } catch (t: Throwable) {
                tempFile.delete()
                throw t
            } finally {
                connection.disconnect()
            }
        }
    }

    fun canRequestPackageInstalls(): Boolean =
        appContext.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(): Boolean {
        return runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun triggerSystemInstall(apkFile: File): InstallLaunchResult {
        if (!apkFile.exists()) return InstallLaunchResult.FAILED
        if (!canRequestPackageInstalls()) {
            return InstallLaunchResult.NEEDS_PERMISSION
        }

        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, APK_MIME_TYPE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            appContext.startActivity(intent)
            InstallLaunchResult.LAUNCHED
        }.getOrDefault(InstallLaunchResult.FAILED)
    }

    private fun openFollowingRedirects(startUrl: String, maxRedirects: Int = 5): HttpURLConnection {
        var currentUrl = startUrl
        repeat(maxRedirects) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) PretairLauncher/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) error("Пустой редирект при загрузке APK")
                currentUrl = location
            } else {
                return conn
            }
        }
        error("Слишком много редиректов при загрузке APK")
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 12_000
        private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000
        private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

        fun normalizeVersion(raw: String): String =
            raw.trim().removePrefix("v").removePrefix("V")

        fun isNewerVersion(remote: String, current: String): Boolean {
            val remoteParts = parseVersionParts(remote)
            val currentParts = parseVersionParts(current)
            val maxLen = maxOf(remoteParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            return false
        }

        private fun parseVersionParts(version: String): List<Int> =
            normalizeVersion(version)
                .substringBefore('-')
                .split('.')
                .map { it.toIntOrNull() ?: 0 }
    }
}
