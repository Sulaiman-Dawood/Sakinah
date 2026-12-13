package com.sakinah.app.data.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.sakinah.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** A newer published GitHub release that contains an installable APK asset. */
data class AppUpdateInfo(
    val versionName: String,
    val releaseNotes: String,
    val apkUrl: String,
    val apkSizeBytes: Long
)

sealed class UpdateCheckResult {
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult()
    data object UpToDate : UpdateCheckResult()
    data class Failed(val httpCode: Int? = null) : UpdateCheckResult()
}

/**
 * Self-update channel backed by GitHub Releases.
 *
 * Checks `releases/latest` (with fallback to `releases?per_page=5` for prereleases) of the public
 * repository, compares its tag (e.g. `v1.2.0`) with the installed [BuildConfig.VERSION_NAME],
 * downloads the attached APK into the app cache and hands it to the system package installer.
 */
object AppUpdateManager {

    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/Sulaiman-Dawood/Sakinah/releases/latest"
    private const val ALL_RELEASES_URL =
        "https://api.github.com/repos/Sulaiman-Dawood/Sakinah/releases?per_page=5"
    private const val UPDATE_DIR = "updates"
    private const val APK_NAME = "sakinah-update.apk"

    suspend fun checkForUpdate(currentVersion: String = BuildConfig.VERSION_NAME): AppUpdateInfo? =
        (checkForUpdateDetailed(currentVersion) as? UpdateCheckResult.Available)?.info

    suspend fun checkForUpdateDetailed(currentVersion: String = BuildConfig.VERSION_NAME): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val (latestCode, latestBody) = fetchJson(LATEST_RELEASE_URL, currentVersion)
                if (latestCode == HttpURLConnection.HTTP_OK && latestBody != null) {
                    val json = JSONObject(latestBody)
                    return@runCatching parseReleaseJson(json, currentVersion)
                }

                // Fallback to listing releases (covers repos where latest is a prerelease)
                val (listCode, listBody) = fetchJson(ALL_RELEASES_URL, currentVersion)
                if (listCode == HttpURLConnection.HTTP_OK && listBody != null) {
                    val arr = org.json.JSONArray(listBody)
                    for (i in 0 until arr.length()) {
                        val rel = arr.optJSONObject(i) ?: continue
                        if (rel.optBoolean("draft")) continue
                        val parsed = parseReleaseJson(rel, currentVersion)
                        if (parsed is UpdateCheckResult.Available) return@runCatching parsed
                        return@runCatching UpdateCheckResult.UpToDate
                    }
                    return@runCatching UpdateCheckResult.UpToDate
                }

                UpdateCheckResult.Failed(if (listCode > 0) listCode else latestCode.takeIf { it > 0 })
            }.getOrElse { UpdateCheckResult.Failed() }
        }

    private fun fetchJson(urlString: String, currentVersion: String): Pair<Int, String?> {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Sakinah-Android/$currentVersion")
        }
        return try {
            val code = connection.responseCode
            val body = if (code == HttpURLConnection.HTTP_OK) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else null
            code to body
        } finally {
            connection.disconnect()
        }
    }

    private fun parseReleaseJson(json: JSONObject, currentVersion: String): UpdateCheckResult {
        if (json.optBoolean("draft")) return UpdateCheckResult.UpToDate
        val latest = json.optString("tag_name").trim().removePrefix("v").removePrefix("V")
        if (latest.isEmpty() || !isNewer(latest, currentVersion)) return UpdateCheckResult.UpToDate

        val assets = json.optJSONArray("assets") ?: return UpdateCheckResult.UpToDate
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url")
            if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                return UpdateCheckResult.Available(
                    AppUpdateInfo(
                        versionName = latest,
                        releaseNotes = json.optString("body").trim(),
                        apkUrl = url,
                        apkSizeBytes = asset.optLong("size", -1L)
                    )
                )
            }
        }
        return UpdateCheckResult.UpToDate
    }

    /** Compares dotted numeric versions ("1.10.0" > "1.9.3"); non-numeric suffixes are ignored. */
    fun isNewer(candidate: String, current: String): Boolean {
        fun parts(v: String) = v.substringBefore('-').split('.').map { p ->
            p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** Streams the APK into the cache, reporting progress in 0f..1f (or -1f when size is unknown). */
    suspend fun downloadApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, UPDATE_DIR).apply { mkdirs() }
        val target = File(dir, APK_NAME)
        val partial = File(dir, "$APK_NAME.part")
        partial.delete()

        var url = URL(info.apkUrl)
        var connection: HttpURLConnection
        var redirects = 0
        while (true) {
            connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Sakinah-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = connection.responseCode
            if (code in 300..399 && redirects < 5) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) error("Redirect without location")
                url = URL(url, location)
                redirects++
                continue
            }
            if (code != HttpURLConnection.HTTP_OK) {
                connection.disconnect()
                error("Download failed: HTTP $code")
            }
            break
        }

        try {
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: info.apkSizeBytes
            connection.inputStream.use { input ->
                partial.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read: Int
                    var done = 0L
                    var lastReported = -1
                    while (input.read(buffer).also { read = it } >= 0) {
                        output.write(buffer, 0, read)
                        done += read
                        if (total > 0) {
                            val pct = ((done * 100) / total).toInt()
                            if (pct != lastReported) {
                                lastReported = pct
                                onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                            }
                        } else {
                            onProgress(-1f)
                        }
                    }
                }
            }
        } finally {
            connection.disconnect()
        }

        target.delete()
        if (!partial.renameTo(target)) error("Could not finalize update file")
        target
    }

    /** True when Android will let this app launch the package installer. */
    fun canInstallPackages(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    /** Opens the "Install unknown apps" screen for Sakinah so the user can allow updates. */
    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /** Hands the downloaded APK to the system installer. Returns false if no installer is available. */
    fun launchInstaller(context: Context, apk: File): Boolean {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    /** Removes leftover APKs from previous updates (called once the new version is running). */
    fun cleanup(context: Context) {
        runCatching { File(context.cacheDir, UPDATE_DIR).deleteRecursively() }
    }
}
