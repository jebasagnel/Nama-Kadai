package com.example

import com.example.data.model.AppLanguage
import com.example.data.preferences.AppUpdateTrackingState
import com.example.i18n.AppStrings
import com.example.util.AppUpdateEscalationPolicy
import com.example.util.GitHubHostValidator
import com.example.util.GitHubReleaseParser
import com.example.util.ReleaseSourceConfig
import com.example.util.UpdateUrgencyStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateUnitTest {

    @Test
    fun `release source config sanitizes placeholders and rejects path injection`() {
        assertFalse(ReleaseSourceConfig("", "").isConfigured)
        assertFalse(
            ReleaseSourceConfig(
                owner = ReleaseSourceConfig.sanitizeField("your_org"),
                repo = ReleaseSourceConfig.sanitizeField("unconfigured")
            ).isConfigured
        )
        assertFalse(
            ReleaseSourceConfig(
                owner = ReleaseSourceConfig.sanitizeField("owner/with/slash"),
                repo = ReleaseSourceConfig.sanitizeField("kadai-releases")
            ).isConfigured
        )

        val valid = ReleaseSourceConfig(
            owner = ReleaseSourceConfig.sanitizeField("  acme-pos  "),
            repo = ReleaseSourceConfig.sanitizeField("kadaiorder-apk-releases"),
            readToken = ReleaseSourceConfig.sanitizeField("your_read_only_token_here")
        )
        assertTrue(valid.isConfigured)
        assertEquals("", valid.readToken)
        assertEquals(
            "https://api.github.com/repos/acme-pos/kadaiorder-apk-releases/releases/latest",
            valid.latestReleaseApiUrl
        )
    }

    @Test
    fun `release source config fromBuildConfig always resolves non empty owner and repo`() {
        val resolved = ReleaseSourceConfig.fromBuildConfig()
        assertTrue(resolved.isConfigured)
        assertTrue(resolved.owner.isNotBlank())
        assertTrue(resolved.repo.isNotBlank())
        assertEquals(ReleaseSourceConfig.DEFAULT_REPO_OWNER, ReleaseSourceConfig.DEFAULT_REPO_OWNER)
        assertEquals(ReleaseSourceConfig.DEFAULT_REPO_NAME, ReleaseSourceConfig.DEFAULT_REPO_NAME)
    }

    @Test
    fun `github host validator allows official https endpoints and blocks others`() {
        assertTrue(GitHubHostValidator.isAllowedHttpsUrl("https://api.github.com/repos/a/b/releases/latest"))
        assertTrue(GitHubHostValidator.isAllowedHttpsUrl("https://objects.githubusercontent.com/github-production-release-asset-2e65be/abc"))
        assertTrue(GitHubHostValidator.isGitHubApiUrl("https://api.github.com/repos/a/b/releases/assets/123"))

        assertFalse(GitHubHostValidator.isAllowedHttpsUrl("http://api.github.com/repos/a/b/releases/latest"))
        assertFalse(GitHubHostValidator.isAllowedHttpsUrl("https://evil.example.com/app.apk"))
        assertFalse(GitHubHostValidator.isGitHubApiUrl("https://objects.githubusercontent.com/file.apk"))
    }

    @Test
    fun `release parser prefers manifest asset and non debug apk`() {
        val releaseJson = """
            {
              "tag_name": "v1.3.0+4",
              "name": "KadaiOrder 1.3.0",
              "draft": false,
              "prerelease": false,
              "body": "Fallback notes\nversionCode: 3",
              "assets": [
                {
                  "name": "app-debug.apk",
                  "size": 12000000,
                  "url": "https://api.github.com/repos/a/b/releases/assets/10",
                  "browser_download_url": "https://github.com/a/b/releases/download/v1.3.0/app-debug.apk"
                },
                {
                  "name": "kadaiorder-v1.3.0.apk",
                  "size": 15400000,
                  "url": "https://api.github.com/repos/a/b/releases/assets/11",
                  "browser_download_url": "https://github.com/a/b/releases/download/v1.3.0/kadaiorder-v1.3.0.apk"
                },
                {
                  "name": "release-manifest.json",
                  "size": 256,
                  "url": "https://api.github.com/repos/a/b/releases/assets/12",
                  "browser_download_url": "https://github.com/a/b/releases/download/v1.3.0/release-manifest.json"
                }
              ]
            }
        """.trimIndent()

        val manifestJson = """
            {
              "latestVersionCode": 5,
              "latestVersionName": "1.3.1",
              "releaseNotes": "- Faster bill printing\n- Daily Dine-In token fixes",
              "sha256": "0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF"
            }
        """.trimIndent()

        val parsed = GitHubReleaseParser.parseReleaseJson(releaseJson).getOrThrow()
        assertNotNull(parsed.manifestAsset)
        val manifest = GitHubReleaseParser.buildManifestFromParsed(parsed, manifestJson)
        assertNotNull(manifest)
        manifest!!
        assertEquals(5, manifest.latestVersionCode)
        assertEquals("1.3.1", manifest.latestVersionName)
        assertEquals("kadaiorder-v1.3.0.apk", manifest.apkFileName)
        assertEquals("https://api.github.com/repos/a/b/releases/assets/11", manifest.apkDownloadUrl)
        assertEquals(
            "https://github.com/a/b/releases/download/v1.3.0/kadaiorder-v1.3.0.apk",
            manifest.browserDownloadUrl
        )
        assertEquals(
            "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            manifest.sha256
        )
        assertTrue(manifest.releaseNotes.contains("Faster bill printing"))
    }

    @Test
    fun `release parser extracts versionCode from body and strips metadata lines from notes`() {
        val releaseJson = """
            {
              "tag_name": "v1.3.0+4",
              "name": "v1.3.0",
              "draft": false,
              "prerelease": false,
              "body": "versionCode: 4\nsha256: abcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcd\n• Improved daily sales summary\n• Minor billing polish",
              "assets": [
                {
                  "name": "kadaiorder-release.apk",
                  "size": 14000000,
                  "url": "https://api.github.com/repos/a/b/releases/assets/99",
                  "browser_download_url": "https://github.com/a/b/releases/download/v1.3.0/kadaiorder-release.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = GitHubReleaseParser.parseReleaseJson(releaseJson).getOrThrow()
        val manifest = GitHubReleaseParser.buildManifestFromParsed(parsed, null)
        assertNotNull(manifest)
        manifest!!
        assertEquals(4, manifest.latestVersionCode)
        assertEquals("1.3.0", manifest.latestVersionName)
        assertFalse(manifest.releaseNotes.contains("versionCode"))
        assertFalse(manifest.releaseNotes.contains("sha256"))
        assertTrue(manifest.releaseNotes.contains("Improved daily sales summary"))
    }

    @Test
    fun `release parser rejects draft prerelease missing apk and untrusted hosts`() {
        val draftJson = """
            {
              "tag_name": "v1.4.0+6",
              "draft": true,
              "prerelease": false,
              "body": "versionCode: 6",
              "assets": [
                {
                  "name": "kadaiorder.apk",
                  "size": 1000000,
                  "url": "https://api.github.com/repos/a/b/releases/assets/1",
                  "browser_download_url": "https://github.com/a/b/releases/download/v1.4.0/kadaiorder.apk"
                }
              ]
            }
        """.trimIndent()
        val draftParsed = GitHubReleaseParser.parseReleaseJson(draftJson).getOrThrow()
        assertNull(GitHubReleaseParser.buildManifestFromParsed(draftParsed))

        val untrustedJson = """
            {
              "tag_name": "v1.4.0+6",
              "draft": false,
              "prerelease": false,
              "body": "versionCode: 6",
              "assets": [
                {
                  "name": "kadaiorder.apk",
                  "size": 1000000,
                  "url": "https://untrusted.example.org/kadaiorder.apk",
                  "browser_download_url": "https://untrusted.example.org/kadaiorder.apk"
                }
              ]
            }
        """.trimIndent()
        val untrustedParsed = GitHubReleaseParser.parseReleaseJson(untrustedJson).getOrThrow()
        assertNull(untrustedParsed.apkAsset)
        assertNull(GitHubReleaseParser.buildManifestFromParsed(untrustedParsed))
    }

    @Test
    fun `http 401 403 404 and 429 return diagnostic failures instead of up to date`() {
        val noToken404 = com.example.util.AppUpdateRepository.mapHttpErrorOutcome(404, hasToken = false)
        assertNotNull(noToken404)
        assertTrue(noToken404!!.message.contains("404"))
        assertTrue(noToken404.message.contains("RELEASE_READ_TOKEN"))

        val withToken404 = com.example.util.AppUpdateRepository.mapHttpErrorOutcome(404, hasToken = true)
        assertNotNull(withToken404)
        assertTrue(withToken404!!.message.contains("HTTP 404"))

        val unauth401 = com.example.util.AppUpdateRepository.mapHttpErrorOutcome(401, hasToken = true)
        assertNotNull(unauth401)
        assertTrue(unauth401!!.message.contains("HTTP 401"))

        val rateLimited403 = com.example.util.AppUpdateRepository.mapHttpErrorOutcome(403, hasToken = true)
        assertNotNull(rateLimited403)
        assertTrue(rateLimited403!!.isRateLimited)
        assertTrue(rateLimited403.message.contains("403"))

        assertNull(com.example.util.AppUpdateRepository.mapHttpErrorOutcome(200, hasToken = true))
    }

    @Test
    fun `escalation policy transitions from grace period days 0-5 to mandatory on day 6`() {
        val dayMs = AppUpdateEscalationPolicy.DAY_MILLIS
        val startMs = 1_700_000_000_000L

        val upToDate = AppUpdateEscalationPolicy.evaluate(
            installedVersionCode = 4,
            remoteVersionCode = 4,
            remoteVersionName = "1.2.1",
            priorTracking = AppUpdateTrackingState(
                targetVersionCode = 4,
                firstSeenUpdateAtMs = startMs
            ),
            nowMillis = startMs + 7 * dayMs
        )
        assertEquals(UpdateUrgencyStage.NONE, upToDate.stage)
        assertEquals(0L, upToDate.updatedTracking.firstSeenUpdateAtMs)

        // Day 0: first seen
        val day0 = AppUpdateEscalationPolicy.evaluate(
            installedVersionCode = 4,
            remoteVersionCode = 5,
            remoteVersionName = "1.2.2",
            priorTracking = AppUpdateTrackingState(),
            nowMillis = startMs
        )
        assertEquals(UpdateUrgencyStage.GRACE_PERIOD, day0.stage)
        assertEquals(6, day0.daysRemainingInGrace)
        assertTrue(day0.shouldShowGracePrompt)
        assertTrue(day0.shouldSendDailyReminder)
        assertEquals(startMs, day0.updatedTracking.firstSeenUpdateAtMs)

        // Snoozed 3 hours ago, reminded 3 hours ago
        val snoozedDay2 = AppUpdateEscalationPolicy.evaluate(
            installedVersionCode = 4,
            remoteVersionCode = 5,
            remoteVersionName = "1.2.2",
            priorTracking = day0.updatedTracking.copy(
                lastSnoozedAtMs = startMs + 2 * dayMs - 3 * 3600_000L,
                lastReminderNotifiedAtMs = startMs + 2 * dayMs - 3 * 3600_000L
            ),
            nowMillis = startMs + 2 * dayMs
        )
        assertEquals(UpdateUrgencyStage.GRACE_PERIOD, snoozedDay2.stage)
        assertEquals(4, snoozedDay2.daysRemainingInGrace)
        assertFalse(snoozedDay2.shouldShowGracePrompt)
        assertFalse(snoozedDay2.shouldSendDailyReminder)

        // Day 5 + 23 hours: still in grace period with 1 day left
        val day5Almost6 = AppUpdateEscalationPolicy.evaluate(
            installedVersionCode = 4,
            remoteVersionCode = 5,
            remoteVersionName = "1.2.2",
            priorTracking = day0.updatedTracking.copy(
                lastReminderNotifiedAtMs = startMs + 4 * dayMs
            ),
            nowMillis = startMs + 6 * dayMs - 3600_000L
        )
        assertEquals(UpdateUrgencyStage.GRACE_PERIOD, day5Almost6.stage)
        assertEquals(1, day5Almost6.daysRemainingInGrace)
        assertTrue(day5Almost6.shouldSendDailyReminder)

        // Day 6+ (even if remote version bumped 5 -> 6): must preserve original firstSeenUpdateAtMs and escalate
        val day6 = AppUpdateEscalationPolicy.evaluate(
            installedVersionCode = 4,
            remoteVersionCode = 6,
            remoteVersionName = "1.2.3",
            priorTracking = day0.updatedTracking,
            nowMillis = startMs + 6 * dayMs
        )
        assertEquals(UpdateUrgencyStage.MANDATORY_INSTALL, day6.stage)
        assertEquals(0, day6.daysRemainingInGrace)
        assertEquals(startMs, day6.updatedTracking.firstSeenUpdateAtMs)
        assertEquals(6, day6.updatedTracking.targetVersionCode)
    }

    @Test
    fun `daily reminder helper respects 24h cooldown and stops on day 6`() {
        val dayMs = AppUpdateEscalationPolicy.DAY_MILLIS
        val startMs = 1_700_000_000_000L
        val tracking = AppUpdateTrackingState(
            targetVersionCode = 5,
            targetVersionName = "1.2.2",
            firstSeenUpdateAtMs = startMs,
            lastReminderNotifiedAtMs = startMs + dayMs
        )
        assertFalse(
            AppUpdateEscalationPolicy.shouldSendDailyReminder(
                installedVersionCode = 4,
                tracking = tracking,
                nowMillis = startMs + dayMs + 60_000L
            )
        )
        assertTrue(
            AppUpdateEscalationPolicy.shouldSendDailyReminder(
                installedVersionCode = 4,
                tracking = tracking,
                nowMillis = startMs + 2 * dayMs
            )
        )
        assertFalse(
            AppUpdateEscalationPolicy.shouldSendDailyReminder(
                installedVersionCode = 4,
                tracking = tracking,
                nowMillis = startMs + 6 * dayMs
            )
        )
    }

    @Test
    fun `localized update prompt and reminder strings format cleanly across all languages`() {
        AppLanguage.entries.forEach { lang ->
            val s = AppStrings.get(lang)
            assertTrue(s.updateNowButton.isNotBlank())
            assertTrue(s.remindMeLaterButton.isNotBlank())
            assertTrue(s.updateGraceBannerSub.format(3).isNotBlank())
            assertTrue(s.updateMandatoryTitle.format("1.2.2").contains("1.2.2"))
            assertTrue(s.updateReadyMandatoryBody.format("1.2.2").contains("1.2.2"))
            assertTrue(s.updateDownloadingMandatoryBody.format("1.2.2", "50%").contains("50%"))
            assertTrue(s.updateDataSafeNote.isNotBlank())
            assertTrue(s.retryDownloadButton.isNotBlank())
            assertTrue(s.notifUpdateReminderTitle.format(s.appTitle, "1.2.2").contains("1.2.2"))
            assertTrue(s.notifUpdateReminderBody.format(4).contains("4"))
        }
    }
}
