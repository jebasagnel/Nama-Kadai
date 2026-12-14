package com.example.util

import com.example.BuildConfig
import com.example.data.preferences.AppUpdateTrackingState
import com.example.security.InputSanitizer
import java.net.URI
import java.util.Locale

/**
 * Configuration for the isolated APK release repository.
 * Values are injected at build time from AI Studio Secrets / `.env` via Secrets Gradle Plugin,
 * with clean fallback defaults (`jebasagnel/kadaiorder-releases`) and empty-token omission so
 * remote cloud APK builds still reach public release endpoints cleanly.
 */
data class ReleaseSourceConfig(
    val owner: String,
    val repo: String,
    val readToken: String = ""
) {
    val isConfigured: Boolean
        get() = VALID_SLUG_REGEX.matches(owner) && VALID_SLUG_REGEX.matches(repo)

    val latestReleaseApiUrl: String
        get() = "https://api.github.com/repos/$owner/$repo/releases/latest"

    companion object {
        const val DEFAULT_REPO_OWNER = "jebasagnel"
        const val DEFAULT_REPO_NAME = "kadaiorder-releases"

        private val VALID_SLUG_REGEX = Regex("^[A-Za-z0-9._-]{1,100}$")
        private val PLACEHOLDER_PREFIXES = listOf("your_", "<", "replace_", "placeholder", "todo", "unconfigured")

        fun sanitizeField(raw: String?): String {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return ""
            val lower = trimmed.lowercase(Locale.US)
            if (PLACEHOLDER_PREFIXES.any { lower.startsWith(it) }) return ""
            return trimmed
        }

        fun fromBuildConfig(
            fallbackOwner: String = DEFAULT_REPO_OWNER,
            fallbackRepo: String = DEFAULT_REPO_NAME,
            fallbackToken: String = ""
        ): ReleaseSourceConfig = ReleaseSourceConfig(
            owner = sanitizeField(BuildConfig.RELEASE_REPO_OWNER).ifBlank { sanitizeField(fallbackOwner) },
            repo = sanitizeField(BuildConfig.RELEASE_REPO_NAME).ifBlank { sanitizeField(fallbackRepo) },
            readToken = sanitizeField(BuildConfig.RELEASE_READ_TOKEN).ifBlank { sanitizeField(fallbackToken) }
        )
    }
}

enum class UpdateUrgencyStage {
    NONE,
    GRACE_PERIOD,
    MANDATORY_INSTALL
}

data class UpdateEscalationEvaluation(
    val stage: UpdateUrgencyStage,
    val updatedTracking: AppUpdateTrackingState,
    val elapsedMillis: Long,
    val daysRemainingInGrace: Int,
    val shouldShowGracePrompt: Boolean,
    val shouldSendDailyReminder: Boolean
)

/**
 * Pure-Kotlin 6-day update escalation policy:
 * - Days 0..5 (`elapsed < 6 days`): grace period with in-app prompt + daily reminder notification.
 * - Day 6+ (`elapsed >= 6 days`): mandatory auto-download + package installer launch.
 */
object AppUpdateEscalationPolicy {
    const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    const val GRACE_WINDOW_DAYS = 6
    const val MANDATORY_AFTER_MILLIS = GRACE_WINDOW_DAYS * DAY_MILLIS
    const val REMINDER_INTERVAL_MILLIS = DAY_MILLIS
    const val SNOOZE_INTERVAL_MILLIS = DAY_MILLIS

    fun evaluate(
        installedVersionCode: Int,
        remoteVersionCode: Int,
        remoteVersionName: String,
        priorTracking: AppUpdateTrackingState,
        nowMillis: Long
    ): UpdateEscalationEvaluation {
        if (remoteVersionCode <= installedVersionCode || remoteVersionCode <= 0) {
            return UpdateEscalationEvaluation(
                stage = UpdateUrgencyStage.NONE,
                updatedTracking = AppUpdateTrackingState(),
                elapsedMillis = 0L,
                daysRemainingInGrace = 0,
                shouldShowGracePrompt = false,
                shouldSendDailyReminder = false
            )
        }

        val firstSeenAt = if (priorTracking.firstSeenUpdateAtMs > 0L &&
            priorTracking.targetVersionCode > installedVersionCode
        ) {
            priorTracking.firstSeenUpdateAtMs
        } else {
            nowMillis
        }

        val updatedTracking = priorTracking.copy(
            targetVersionCode = remoteVersionCode,
            targetVersionName = remoteVersionName,
            firstSeenUpdateAtMs = firstSeenAt
        )

        val elapsed = (nowMillis - firstSeenAt).coerceAtLeast(0L)
        if (elapsed >= MANDATORY_AFTER_MILLIS) {
            return UpdateEscalationEvaluation(
                stage = UpdateUrgencyStage.MANDATORY_INSTALL,
                updatedTracking = updatedTracking,
                elapsedMillis = elapsed,
                daysRemainingInGrace = 0,
                shouldShowGracePrompt = false,
                shouldSendDailyReminder = false
            )
        }

        val remainingMs = (MANDATORY_AFTER_MILLIS - elapsed).coerceAtLeast(0L)
        val daysRemaining = ((remainingMs + DAY_MILLIS - 1L) / DAY_MILLIS)
            .toInt()
            .coerceIn(1, GRACE_WINDOW_DAYS)

        val snoozedRecently = priorTracking.lastSnoozedAtMs > 0L &&
            priorTracking.targetVersionCode == remoteVersionCode &&
            (nowMillis - priorTracking.lastSnoozedAtMs) in 0L until SNOOZE_INTERVAL_MILLIS

        val shouldNotify = priorTracking.lastReminderNotifiedAtMs <= 0L ||
            (nowMillis - priorTracking.lastReminderNotifiedAtMs) >= REMINDER_INTERVAL_MILLIS

        return UpdateEscalationEvaluation(
            stage = UpdateUrgencyStage.GRACE_PERIOD,
            updatedTracking = updatedTracking,
            elapsedMillis = elapsed,
            daysRemainingInGrace = daysRemaining,
            shouldShowGracePrompt = !snoozedRecently,
            shouldSendDailyReminder = shouldNotify
        )
    }

    fun shouldSendDailyReminder(
        installedVersionCode: Int,
        tracking: AppUpdateTrackingState,
        nowMillis: Long
    ): Boolean {
        if (tracking.targetVersionCode <= installedVersionCode || tracking.firstSeenUpdateAtMs <= 0L) {
            return false
        }
        val elapsed = (nowMillis - tracking.firstSeenUpdateAtMs).coerceAtLeast(0L)
        if (elapsed >= MANDATORY_AFTER_MILLIS) return false
        return tracking.lastReminderNotifiedAtMs <= 0L ||
            (nowMillis - tracking.lastReminderNotifiedAtMs) >= REMINDER_INTERVAL_MILLIS
    }
}

/**
 * Snapshot of active billing/order workflows that must never be interrupted by an in-app update
 * modal or system PackageInstaller launch.
 */
data class ActiveOrderWorkflowState(
    val isEditingCart: Boolean = false,
    val isViewingPaymentOrUpi: Boolean = false,
    val isSettlingBill: Boolean = false,
    val isEditingOrderDialog: Boolean = false
) {
    val isBusy: Boolean
        get() = isEditingCart || isViewingPaymentOrUpi || isSettlingBill || isEditingOrderDialog
}

sealed interface PackageInstallLaunchOutcome {
    data object Launched : PackageInstallLaunchOutcome
    data object DeferredBusy : PackageInstallLaunchOutcome
    data class Failed(val error: Throwable) : PackageInstallLaunchOutcome
}

object UpdateInterruptionPolicy {
    fun shouldDeferInstallPrompt(workflow: ActiveOrderWorkflowState): Boolean = workflow.isBusy

    fun canPresentGraceDialog(
        workflow: ActiveOrderWorkflowState,
        hasGraceRelease: Boolean,
        shouldShowGracePrompt: Boolean
    ): Boolean = hasGraceRelease && shouldShowGracePrompt && !workflow.isBusy

    fun canPresentMandatoryPrompt(
        workflow: ActiveOrderWorkflowState,
        isMandatory: Boolean
    ): Boolean = isMandatory && !workflow.isBusy

    fun canLaunchInstallerAutomatically(
        workflow: ActiveOrderWorkflowState,
        canRequestPackageInstalls: Boolean
    ): Boolean = canRequestPackageInstalls && !workflow.isBusy
}

data class ReleaseManifest(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val sha256: String = "",
    val usesApiAssetStream: Boolean = true,
    val browserDownloadUrl: String = ""
)

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data object Unconfigured : AppUpdateUiState
    data class UpToDate(val installedVersionName: String, val installedVersionCode: Int) : AppUpdateUiState
    data class UpdateAvailable(
        val release: ReleaseManifest,
        val downloadedApkPath: String? = null,
        val isMandatory: Boolean = false,
        val daysRemainingInGrace: Int = AppUpdateEscalationPolicy.GRACE_WINDOW_DAYS
    ) : AppUpdateUiState

    data class Downloading(
        val release: ReleaseManifest,
        val progressPercent: Int?,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val isMandatory: Boolean = false
    ) : AppUpdateUiState

    data class ReadyToInstall(
        val release: ReleaseManifest,
        val apkFilePath: String,
        val needsInstallPermission: Boolean,
        val isMandatory: Boolean = false
    ) : AppUpdateUiState

    data class Error(
        val message: String,
        val release: ReleaseManifest? = null,
        val isMandatory: Boolean = false
    ) : AppUpdateUiState
}

internal object GitHubHostValidator {
    private val ALLOWED_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    fun isAllowedHttpsUrl(rawUrl: String): Boolean {
        if (rawUrl.isBlank()) return false
        return runCatching {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase(Locale.US)
            val host = uri.host?.lowercase(Locale.US) ?: return@runCatching false
            scheme == "https" && (
                host in ALLOWED_HOSTS || host.endsWith(".githubusercontent.com")
                )
        }.getOrDefault(false)
    }

    fun isGitHubApiUrl(rawUrl: String): Boolean {
        return runCatching {
            URI(rawUrl.trim()).host?.lowercase(Locale.US) == "api.github.com"
        }.getOrDefault(false)
    }
}

internal data class GitHubAssetCandidate(
    val name: String,
    val apiUrl: String,
    val browserDownloadUrl: String,
    val sizeBytes: Long
)

internal data class ParsedGitHubRelease(
    val tagName: String,
    val releaseName: String,
    val body: String,
    val isDraft: Boolean,
    val isPrerelease: Boolean,
    val apkAsset: GitHubAssetCandidate?,
    val manifestAsset: GitHubAssetCandidate?
)

/**
 * Pure-Kotlin JSON parser for GitHub Releases API responses and optional `release-manifest.json` assets.
 * Uses [SimpleJsonParser] so all parsing logic runs directly in fast JVM unit tests.
 */
object GitHubReleaseParser {
    const val MAX_APK_BYTES = 150L * 1024L * 1024L
    private const val MAX_MANIFEST_BYTES = 64L * 1024L
    private val MANIFEST_ASSET_NAMES = setOf("release-manifest.json", "manifest.json", "version.json")
    private val BODY_VERSION_CODE_REGEX = Regex(
        "(?im)^\\s*(?:latestVersionCode|versionCode|version_code)\\s*[:=]\\s*([0-9]{1,9})\\b"
    )
    private val BODY_SHA256_REGEX = Regex(
        "(?im)^\\s*sha256\\s*[:=]\\s*([A-Fa-f0-9]{64})\\b"
    )
    private val TAG_VERSION_CODE_REGEX = Regex("(?:\\+|[-_]?vc|\\()([0-9]{1,9})\\)?$")

    internal fun parseReleaseJson(rawJson: String): Result<ParsedGitHubRelease> = runCatching {
        val trimmed = rawJson.trim().removePrefix("\uFEFF")
        require(trimmed.isNotEmpty()) { "Empty release response." }
        val root = SimpleJsonParser(trimmed).parse() as? Map<*, *>
            ?: throw IllegalArgumentException("Expected release JSON object.")

        val tagName = InputSanitizer.sanitizeText(root.optString("tag_name"), 64)
        val releaseName = InputSanitizer.sanitizeText(root.optString("name"), 80)
        val body = (root["body"] as? String).orEmpty().take(4000)
        val isDraft = root.optBoolean("draft", false)
        val isPrerelease = root.optBoolean("prerelease", false)

        val assets = (root["assets"] as? List<*>)
            .orEmpty()
            .take(50)
            .mapNotNull { entry ->
                val obj = entry as? Map<*, *> ?: return@mapNotNull null
                val name = InputSanitizer.sanitizeText(obj.optString("name"), 120)
                val apiUrl = obj.optString("url").trim()
                val browserUrl = obj.optString("browser_download_url").trim()
                val size = obj.optLong("size", 0L).coerceAtLeast(0L)
                if (name.isEmpty()) return@mapNotNull null
                GitHubAssetCandidate(
                    name = name,
                    apiUrl = apiUrl,
                    browserDownloadUrl = browserUrl,
                    sizeBytes = size
                )
            }

        val apkCandidates = assets.filter {
            it.name.endsWith(".apk", ignoreCase = true) &&
                it.sizeBytes in 1L..MAX_APK_BYTES &&
                (GitHubHostValidator.isAllowedHttpsUrl(it.apiUrl) ||
                    GitHubHostValidator.isAllowedHttpsUrl(it.browserDownloadUrl))
        }
        val apkAsset = apkCandidates.firstOrNull { !it.name.contains("debug", ignoreCase = true) }
            ?: apkCandidates.firstOrNull()

        val manifestAsset = assets.firstOrNull {
            it.name.lowercase(Locale.US) in MANIFEST_ASSET_NAMES &&
                it.sizeBytes in 1L..MAX_MANIFEST_BYTES &&
                (GitHubHostValidator.isAllowedHttpsUrl(it.apiUrl) ||
                    GitHubHostValidator.isAllowedHttpsUrl(it.browserDownloadUrl))
        }

        ParsedGitHubRelease(
            tagName = tagName,
            releaseName = releaseName,
            body = body,
            isDraft = isDraft,
            isPrerelease = isPrerelease,
            apkAsset = apkAsset,
            manifestAsset = manifestAsset
        )
    }

    internal fun buildManifestFromParsed(
        parsed: ParsedGitHubRelease,
        manifestAssetJson: String? = null
    ): ReleaseManifest? {
        if (parsed.isDraft || parsed.isPrerelease) return null
        val apk = parsed.apkAsset ?: return null

        val manifestMap = manifestAssetJson?.let { raw ->
            runCatching {
                SimpleJsonParser(raw.trim().removePrefix("\uFEFF")).parse() as? Map<*, *>
            }.getOrNull()
        }

        val manifestVersionCode = manifestMap?.let { m ->
            val v1 = m.optLong("latestVersionCode", 0L)
            val v2 = m.optLong("versionCode", 0L)
            maxOf(v1, v2).toInt()
        } ?: 0

        val bodyVersionCode = BODY_VERSION_CODE_REGEX.find(parsed.body)
            ?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val tagVersionCode = TAG_VERSION_CODE_REGEX.find(parsed.tagName)
            ?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: TAG_VERSION_CODE_REGEX.find(parsed.releaseName)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: 0

        val effectiveVersionCode = when {
            manifestVersionCode > 0 -> manifestVersionCode
            bodyVersionCode > 0 -> bodyVersionCode
            tagVersionCode > 0 -> tagVersionCode
            else -> 0
        }
        if (effectiveVersionCode <= 0) return null

        val manifestVersionName = InputSanitizer.sanitizeText(
            manifestMap?.optString("latestVersionName").orEmpty()
                .ifBlank { manifestMap?.optString("versionName").orEmpty() },
            40
        )
        val normalizedTagVersion = cleanVersionName(parsed.tagName)
            .ifBlank { cleanVersionName(parsed.releaseName) }
        val effectiveVersionName = manifestVersionName
            .ifBlank { normalizedTagVersion }
            .ifBlank { "v$effectiveVersionCode" }

        val manifestNotes = manifestMap?.optString("releaseNotes")?.trim().orEmpty()
        val effectiveNotes = cleanReleaseNotes(manifestNotes.ifBlank { parsed.body })

        val manifestSha = manifestMap?.optString("sha256")?.trim().orEmpty()
        val bodySha = BODY_SHA256_REGEX.find(parsed.body)?.groupValues?.getOrNull(1).orEmpty()
        val effectiveSha = listOf(manifestSha, bodySha)
            .firstOrNull { it.length == 64 && it.all { ch -> ch in '0'..'9' || ch in 'a'..'f' || ch in 'A'..'F' } }
            ?.lowercase(Locale.US)
            .orEmpty()

        val useApiStream = GitHubHostValidator.isAllowedHttpsUrl(apk.apiUrl)
        val downloadUrl = if (useApiStream) apk.apiUrl else apk.browserDownloadUrl
        if (!GitHubHostValidator.isAllowedHttpsUrl(downloadUrl)) return null

        val safeApkName = apk.name
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(80)
            .ifBlank { "kadaiorder-update.apk" }

        return ReleaseManifest(
            latestVersionCode = effectiveVersionCode,
            latestVersionName = effectiveVersionName,
            releaseNotes = effectiveNotes,
            apkDownloadUrl = downloadUrl,
            apkFileName = safeApkName,
            apkSizeBytes = apk.sizeBytes,
            sha256 = effectiveSha,
            usesApiAssetStream = useApiStream,
            browserDownloadUrl = apk.browserDownloadUrl.takeIf { GitHubHostValidator.isAllowedHttpsUrl(it) }.orEmpty()
        )
    }

    internal fun cleanVersionName(raw: String): String {
        val noPrefix = raw.trim().removePrefix("v").removePrefix("V").trim()
        return TAG_VERSION_CODE_REGEX.replace(noPrefix, "").trim()
    }

    internal fun cleanReleaseNotes(raw: String): String {
        if (raw.isBlank()) return ""
        val filteredLines = raw
            .replace("\r\n", "\n")
            .lines()
            .filterNot { line ->
                BODY_VERSION_CODE_REGEX.containsMatchIn(line) || BODY_SHA256_REGEX.containsMatchIn(line)
            }
        return filteredLines.joinToString("\n").trim().take(1500)
    }

    private fun Map<*, *>.optString(key: String): String =
        (this[key] as? String).orEmpty()

    private fun Map<*, *>.optLong(key: String, default: Long): Long = when (val v = this[key]) {
        is Long -> v
        is Int -> v.toLong()
        is Double -> v.toLong()
        is Float -> v.toLong()
        is Number -> v.toLong()
        is String -> v.trim().toLongOrNull() ?: default
        else -> default
    }

    private fun Map<*, *>.optBoolean(key: String, default: Boolean): Boolean = when (val v = this[key]) {
        is Boolean -> v
        is String -> when (v.trim().lowercase(Locale.US)) {
            "true", "1" -> true
            "false", "0" -> false
            else -> default
        }
        else -> default
    }
}
