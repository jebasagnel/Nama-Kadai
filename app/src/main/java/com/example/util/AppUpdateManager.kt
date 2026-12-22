package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.BuildConfig
import com.example.data.preferences.AppUpdatePrefs
import com.example.data.preferences.SharedPrefsAppUpdatePrefs
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

sealed interface UpdateCheckOutcome {
    data object Unconfigured : UpdateCheckOutcome
    data class UpToDate(val installedVersionName: String, val installedVersionCode: Int) : UpdateCheckOutcome
    data class Available(val release: ReleaseManifest) : UpdateCheckOutcome
    data class Failed(val message: String, val isRateLimited: Boolean = false) : UpdateCheckOutcome
}

/**
 * Downloads releases exclusively from the configured isolated GitHub Releases repository
 * over strict HTTPS with safe redirect handling (stripping Authorization off pre-signed CDN hosts
 * and omitting Authorization when token is empty), APK magic-byte + optional SHA-256 verification,
 * and bounded storage under `cacheDir/updates/`.
 */
class AppUpdateRepository(
    private val context: Context,
    private val updatePrefs: AppUpdatePrefs = SharedPrefsAppUpdatePrefs(context),
    private val configProvider: () -> ReleaseSourceConfig = {
        ReleaseSourceConfig.fromBuildConfig(
            fallbackOwner = updatePrefs.getCustomRepoOwner().ifBlank { ReleaseSourceConfig.DEFAULT_REPO_OWNER },
            fallbackRepo = updatePrefs.getCustomRepoName().ifBlank { ReleaseSourceConfig.DEFAULT_REPO_NAME },
            fallbackToken = updatePrefs.getCustomReadToken()
        )
    }
) {
    private val updatesDir: File
        get() = File(context.cacheDir, "updates").apply { if (!exists()) mkdirs() }

    suspend fun checkLatestRelease(
        installedVersionCode: Int = BuildConfig.VERSION_CODE,
        installedVersionName: String = BuildConfig.VERSION_NAME
    ): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        val config = configProvider()
        if (!config.isConfigured) {
            return@withContext UpdateCheckOutcome.Unconfigured
        }
        try {
            val apiUrl = config.latestReleaseApiUrl
            val response = fetchUtf8WithRedirects(
                initialUrl = apiUrl,
                acceptHeader = "application/vnd.github+json",
                token = config.readToken,
                maxBytes = 256 * 1024
            )
            mapHttpErrorOutcome(
                statusCode = response.statusCode,
                hasToken = config.readToken.isNotBlank()
            )?.let { failure ->
                return@withContext failure
            }

            val parsed = GitHubReleaseParser.parseReleaseJson(response.body).getOrElse { err ->
                return@withContext UpdateCheckOutcome.Failed(err.localizedMessage ?: "Invalid release response.")
            }

            val manifestJson = parsed.manifestAsset?.let { asset ->
                val hasToken = config.readToken.isNotBlank()
                val assetUrl = when {
                    !hasToken && GitHubHostValidator.isAllowedHttpsUrl(asset.browserDownloadUrl) ->
                        asset.browserDownloadUrl
                    GitHubHostValidator.isAllowedHttpsUrl(asset.apiUrl) ->
                        asset.apiUrl
                    else ->
                        asset.browserDownloadUrl
                }
                val accept = if (GitHubHostValidator.isGitHubApiUrl(assetUrl)) {
                    "application/octet-stream"
                } else {
                    "application/json"
                }
                runCatching {
                    val res = fetchUtf8WithRedirects(
                        initialUrl = assetUrl,
                        acceptHeader = accept,
                        token = config.readToken,
                        maxBytes = 64 * 1024
                    )
                    if (res.statusCode in 200..299) res.body else null
                }.getOrNull()
            }

            val manifest = GitHubReleaseParser.buildManifestFromParsed(parsed, manifestJson)
                ?: return@withContext UpdateCheckOutcome.Failed(
                    "Latest release (${parsed.tagName.ifBlank { "latest" }}) is missing a valid APK or versionCode."
                )

            if (manifest.latestVersionCode > installedVersionCode) {
                cleanupStaleApks(keepFileName = apkCacheFileName(manifest))
                UpdateCheckOutcome.Available(manifest)
            } else {
                cleanupStaleApks(keepFileName = null)
                UpdateCheckOutcome.UpToDate(installedVersionName, installedVersionCode)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UpdateCheckOutcome.Failed(e.localizedMessage ?: "Unable to check for updates.")
        }
    }

    internal companion object {
        internal fun mapHttpErrorOutcome(statusCode: Int, hasToken: Boolean): UpdateCheckOutcome.Failed? {
            return when {
                statusCode in 200..299 -> null
                statusCode == 404 -> {
                    val hint = if (!hasToken) {
                        "HTTP 404 - make repo public or set RELEASE_READ_TOKEN"
                    } else {
                        "HTTP 404 - check token/repo or published release"
                    }
                    UpdateCheckOutcome.Failed("Update check failed ($hint)")
                }
                statusCode == 401 -> UpdateCheckOutcome.Failed(
                    "Update check failed (HTTP 401 - invalid or expired RELEASE_READ_TOKEN)"
                )
                statusCode == 403 || statusCode == 429 -> UpdateCheckOutcome.Failed(
                    message = "Update check failed (HTTP $statusCode - rate-limited or token lacks release read permission)",
                    isRateLimited = true
                )
                else -> UpdateCheckOutcome.Failed(
                    "Update check failed (HTTP $statusCode)"
                )
            }
        }
    }

    fun findAlreadyDownloadedApk(manifest: ReleaseManifest): File? {
        val candidate = File(updatesDir, apkCacheFileName(manifest))
        if (!candidate.exists() || !candidate.isFile) return null
        if (candidate.length() <= 4L || candidate.length() > GitHubReleaseParser.MAX_APK_BYTES) return null
        if (manifest.apkSizeBytes > 0L && candidate.length() != manifest.apkSizeBytes) return null
        if (!hasZipMagicHeader(candidate)) return null
        if (manifest.sha256.isNotBlank() && !verifySha256(candidate, manifest.sha256)) return null
        return candidate
    }

    suspend fun downloadApk(
        manifest: ReleaseManifest,
        onProgress: (percent: Int?, bytesDownloaded: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val config = configProvider()
        val existing = findAlreadyDownloadedApk(manifest)
        if (existing != null) {
            onProgress(100, existing.length(), existing.length())
            return@withContext Result.success(existing)
        }

        val targetFile = File(updatesDir, apkCacheFileName(manifest))
        val partFile = File(updatesDir, "${targetFile.name}.part")
        try {
            if (partFile.exists()) partFile.delete()
            val downloadUrl = if (
                config.readToken.isBlank() &&
                GitHubHostValidator.isAllowedHttpsUrl(manifest.browserDownloadUrl)
            ) {
                manifest.browserDownloadUrl
            } else {
                manifest.apkDownloadUrl
            }
            if (!GitHubHostValidator.isAllowedHttpsUrl(downloadUrl)) {
                throw SecurityException("Blocked untrusted update download host.")
            }

            val acceptHeader = if (GitHubHostValidator.isGitHubApiUrl(downloadUrl)) {
                "application/octet-stream"
            } else {
                "application/vnd.android.package-archive"
            }

            val conn = openRedirectSafeConnection(
                initialUrl = downloadUrl,
                acceptHeader = acceptHeader,
                token = config.readToken,
                readTimeoutMs = 30_000
            )
            try {
                val status = conn.responseCode
                if (status !in 200..299) {
                    throw IOException("Update download failed (HTTP $status).")
                }
                val contentLength = conn.contentLengthLong.takeIf { it > 0L } ?: manifest.apkSizeBytes
                if (contentLength > GitHubReleaseParser.MAX_APK_BYTES) {
                    throw IOException("APK exceeds maximum allowed size.")
                }

                var totalRead = 0L
                var lastReportedPct = -1
                var lastReportedBytes = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(8 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            totalRead += read
                            if (totalRead > GitHubReleaseParser.MAX_APK_BYTES) {
                                throw IOException("Downloaded APK exceeded safety size limit.")
                            }
                            output.write(buffer, 0, read)
                            val pct = if (contentLength > 0L) {
                                ((totalRead * 100L) / contentLength).toInt().coerceIn(0, 100)
                            } else {
                                null
                            }
                            val shouldReport = (pct != null && pct != lastReportedPct) ||
                                (totalRead - lastReportedBytes >= 128 * 1024)
                            if (shouldReport) {
                                lastReportedPct = pct ?: -1
                                lastReportedBytes = totalRead
                                onProgress(pct, totalRead, contentLength)
                            }
                        }
                        output.fd.sync()
                    }
                }

                if (totalRead <= 4L || !hasZipMagicHeader(partFile)) {
                    throw IOException("Downloaded file is not a valid Android APK package.")
                }
                if (manifest.sha256.isNotBlank() && !verifySha256(partFile, manifest.sha256)) {
                    throw SecurityException("Downloaded APK checksum verification failed.")
                }
                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }
                cleanupStaleApks(keepFileName = targetFile.name)
                onProgress(100, targetFile.length(), targetFile.length())
                Result.success(targetFile)
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            runCatching { partFile.delete() }
            throw e
        } catch (e: Exception) {
            runCatching { partFile.delete() }
            Result.failure(e)
        }
    }

    private fun apkCacheFileName(manifest: ReleaseManifest): String {
        val safeBase = File(manifest.apkFileName).nameWithoutExtension
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(48)
            .ifBlank { "kadaiorder" }
        return "${safeBase}_vc${manifest.latestVersionCode}.apk"
    }

    private fun cleanupStaleApks(keepFileName: String?) {
        runCatching {
            updatesDir.listFiles()?.forEach { file ->
                if (file.isFile && file.name != keepFileName) {
                    file.delete()
                }
            }
        }
    }

    private data class HttpTextResponse(
        val statusCode: Int,
        val body: String
    )

    private fun fetchUtf8WithRedirects(
        initialUrl: String,
        acceptHeader: String,
        token: String,
        maxBytes: Int
    ): HttpTextResponse {
        val conn = openRedirectSafeConnection(
            initialUrl = initialUrl,
            acceptHeader = acceptHeader,
            token = token,
            readTimeoutMs = 12_000
        )
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { input ->
                val buffer = ByteArray(4096)
                val out = java.io.ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) break
                    out.write(buffer, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }.orEmpty()
            HttpTextResponse(statusCode = code, body = body)
        } finally {
            conn.disconnect()
        }
    }

    private fun openRedirectSafeConnection(
        initialUrl: String,
        acceptHeader: String,
        token: String,
        readTimeoutMs: Int
    ): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0
        while (true) {
            if (!GitHubHostValidator.isAllowedHttpsUrl(currentUrl)) {
                throw SecurityException("Blocked non-HTTPS or untrusted host redirect: $currentUrl")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 10_000
                readTimeout = readTimeoutMs
                setRequestProperty("User-Agent", "KadaiOrder-Android/${BuildConfig.VERSION_NAME}")
                if (GitHubHostValidator.isGitHubApiUrl(currentUrl)) {
                    setRequestProperty("Accept", acceptHeader)
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    if (token.isNotBlank()) {
                        setRequestProperty("Authorization", "Bearer $token")
                    }
                }
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location").orEmpty().trim()
                conn.disconnect()
                if (location.isEmpty() || redirects >= 5) {
                    throw IOException("Too many or empty redirects while fetching update.")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
                continue
            }
            return conn
        }
    }

    private fun hasZipMagicHeader(file: File): Boolean = runCatching {
        FileInputStream(file).use { fis ->
            val header = ByteArray(4)
            fis.read(header) == 4 &&
                header[0] == 0x50.toByte() &&
                header[1] == 0x4B.toByte() &&
                header[2] == 0x03.toByte() &&
                header[3] == 0x04.toByte()
        }
    }.getOrDefault(false)

    private fun verifySha256(file: File, expectedHex: String): Boolean = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buf = ByteArray(8192)
            while (true) {
                val read = fis.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        actual.equals(expectedHex.trim(), ignoreCase = true)
    }.getOrDefault(false)
}

object AppUpdateInstaller {
    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun openUnknownAppSourcesSettings(context: Context): Result<Unit> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:${context.packageName}".toUri()
            ).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchPackageInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        require(apkFile.exists() && apkFile.isFile) { "Update APK file is missing." }
        val authority = "${context.packageName}.fileprovider"
        val apkUri = FileProvider.getUriForFile(context, authority, apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }

    fun launchPackageInstallerIfIdle(
        context: Context,
        apkFile: File,
        isBusy: () -> Boolean
    ): PackageInstallLaunchOutcome {
        if (isBusy()) return PackageInstallLaunchOutcome.DeferredBusy
        return launchPackageInstaller(context, apkFile).fold(
            onSuccess = { PackageInstallLaunchOutcome.Launched },
            onFailure = { PackageInstallLaunchOutcome.Failed(it) }
        )
    }
}
