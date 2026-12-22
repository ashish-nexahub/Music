package com.aurawave.music.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.aurawave.music.model.AppUpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks https://api.github.com/repos/ashish-nexahub/Music/releases/latest ONLY when explicitly
 * triggered by the user from Settings -> About, downloads the signed APK asset into cacheDir,
 * and prepares Android's package installer via FileProvider.
 */
object GitHubUpdateChecker {

    const val RELEASES_API_URL = "https://api.github.com/repos/ashish-nexahub/Music/releases/latest"
    const val RELEASES_PAGE_URL = "https://github.com/ashish-nexahub/Music/releases"

    suspend fun checkLatestRelease(currentVersion: String): AppUpdateState = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(RELEASES_API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Music-Android-Updater/$currentVersion")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext AppUpdateState.Error("GitHub check failed (HTTP $code)")
            }
            val bodyText = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(bodyText)
            val rawTag = json.optString("tag_name", "").ifBlank { json.optString("name", "") }
            val cleanLatest = normalizeVersion(rawTag)
            if (cleanLatest.isBlank()) {
                return@withContext AppUpdateState.Error("No release tag found on GitHub.")
            }

            if (!isNewerVersion(cleanLatest, currentVersion)) {
                return@withContext AppUpdateState.UpToDate(normalizeVersion(currentVersion))
            }

            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            var apkName = "Music-$cleanLatest.apk"
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "")
                        apkName = name
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }
            if (apkUrl.isBlank()) {
                return@withContext AppUpdateState.Error("Release v$cleanLatest is live, but no APK asset is attached.")
            }
            val notes = json.optString("body", "").trim()
            AppUpdateState.Available(
                latestVersion = cleanLatest,
                releaseNotes = notes.ifBlank { "Bug fixes, sound engine upgrades, and visual polish." },
                downloadUrl = apkUrl,
                fileName = apkName,
                fileSizeBytes = apkSize
            )
        } catch (t: Throwable) {
            AppUpdateState.Error(t.message ?: "Unable to reach GitHub releases")
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        fileName: String,
        expectedSizeBytes: Long,
        onProgress: (fraction: Float, downloaded: Long, total: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

            val safeFileName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "Music-update.apk" }
            val destFile = File(updatesDir, safeFileName)

            var currentUrl = downloadUrl
            var redirects = 0
            while (redirects < 5) {
                conn?.disconnect()
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "Music-Android-Updater")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: break
                    currentUrl = loc
                    redirects++
                } else {
                    break
                }
            }

            val activeConn = conn ?: error("Connection unavailable")
            if (activeConn.responseCode !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Download HTTP ${activeConn.responseCode}"))
            }

            val headerLen = activeConn.contentLengthLong
            val totalBytes = if (headerLen > 0L) headerLen else expectedSizeBytes.coerceAtLeast(0L)
            var downloaded = 0L
            val buf = ByteArray(16 * 1024)
            var lastReportMs = 0L

            activeConn.inputStream.use { input ->
                FileOutputStream(destFile).use { output ->
                    while (true) {
                        val read = input.read(buf)
                        if (read == -1) break
                        output.write(buf, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastReportMs >= 80L || (totalBytes > 0L && downloaded >= totalBytes)) {
                            lastReportMs = now
                            val fraction = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            onProgress(fraction, downloaded, totalBytes)
                        }
                    }
                    output.flush()
                }
            }
            Result.success(destFile)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            conn?.disconnect()
        }
    }

    fun needsUnknownSourcesPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
    }

    fun buildManageUnknownSourcesIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildInstallApkIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun normalizeVersion(raw: String): String {
        return raw.trim().removePrefix("v").removePrefix("V")
    }

    fun parseSemVerParts(version: String): List<Int> {
        val core = normalizeVersion(version)
            .substringBefore('-')
            .substringBefore('+')
        if (core.isBlank()) return emptyList()
        return core.split('.').map { token ->
            token.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    fun isNewerVersion(candidate: String, current: String): Boolean {
        val a = parseSemVerParts(candidate)
        val b = parseSemVerParts(current)
        if (a.isEmpty()) return false
        val len = maxOf(a.size, b.size)
        for (i in 0 until len) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av > bv
        }
        return false
    }
}
