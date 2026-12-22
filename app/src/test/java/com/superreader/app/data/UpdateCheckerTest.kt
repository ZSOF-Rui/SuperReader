package com.superreader.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UpdateCheckerTest {

    private val sha = "a".repeat(64)

    private fun manifest(
        channel: String = "stable",
        packageName: String = "com.superreader.app",
        versionName: String = "1.6.0",
        versionCode: Int = 13,
        file: String = "downloads/SuperReader-1.6.0.apk",
        schemaVersion: Int = 1,
        sha256: String = sha,
        buildId: String? = null,
        builtAt: Long? = null
    ): String = """
        {
          "schemaVersion": $schemaVersion,
          "channels": {
            "$channel": {
              "packageName": "$packageName",
              "latest": {
                "versionName": "$versionName",
                "versionCode": $versionCode,
                ${if (buildId != null) "\"buildId\": \"$buildId\"," else ""}
                ${if (builtAt != null) "\"builtAt\": $builtAt," else ""}
                "file": "$file",
                "sizeBytes": 12345678,
                "sha256": "$sha256",
                "notes": ["第一条", "第二条"]
              }
            }
          }
        }
    """.trimIndent()

    private fun check(
        responses: Map<UpdateSource, Result<String>>,
        currentCode: Int = 12,
        channel: String = "stable",
        expectedPackage: String? = "com.superreader.app",
        currentBuildId: String = "",
        currentBuiltAt: Long = 0L
    ): UpdateCheckResult = runBlocking {
        UpdateChecker.check(
            currentCode,
            channel,
            expectedPackage,
            currentBuildId,
            currentBuiltAt
        ) { url ->
            val source = UpdateSource.entries.first { it.manifestUrl == url }
            responses.getValue(source).getOrThrow()
        }
    }

    @Test
    fun picksHighestVersionAcrossAllSources() = runBlocking {
        val result = check(
            mapOf(
                UpdateSource.SITE to Result.success(manifest(versionCode = 13)),
                UpdateSource.GITHUB to Result.success(
                    manifest(versionCode = 14, versionName = "1.7.0")
                ),
                UpdateSource.QSITE to Result.success(manifest(versionCode = 13))
            )
        )

        assertTrue(result is UpdateCheckResult.Available)
        val available = result as UpdateCheckResult.Available
        assertEquals(UpdateSource.GITHUB, available.release.source)
        assertEquals(14, available.release.versionCode)
        assertEquals(3, available.statuses.count { it.ok })
    }

    @Test
    fun fallsBackWhenOneSourceFails() = runBlocking {
        val result = check(
            mapOf(
                UpdateSource.SITE to Result.failure(IllegalStateException("HTTP 502")),
                UpdateSource.GITHUB to Result.success(manifest(versionCode = 13)),
                UpdateSource.QSITE to Result.failure(IllegalStateException("HTTP 404"))
            )
        )

        assertTrue(result is UpdateCheckResult.Available)
        val available = result as UpdateCheckResult.Available
        assertEquals(UpdateSource.GITHUB, available.release.source)
        val site = available.statuses.first { it.source == UpdateSource.SITE }
        assertFalse(site.ok)
        assertEquals("HTTP 502", site.detail)
        assertTrue(available.statuses.first { it.source == UpdateSource.GITHUB }.ok)
        assertFalse(available.statuses.first { it.source == UpdateSource.QSITE }.ok)
    }

    @Test
    fun reportsFailureWhenAllSourcesAreUnavailable() = runBlocking {
        val result = check(
            mapOf(
                UpdateSource.SITE to Result.failure(IllegalStateException("timeout")),
                UpdateSource.GITHUB to Result.failure(IllegalStateException("HTTP 404")),
                UpdateSource.QSITE to Result.failure(IllegalStateException("HTTP 503"))
            )
        )

        assertTrue(result is UpdateCheckResult.Failed)
        val failed = result as UpdateCheckResult.Failed
        assertEquals(3, failed.statuses.size)
        assertTrue(failed.statuses.none { it.ok })
    }

    @Test
    fun reportsUpToDateWhenPublicVersionIsNotNewer() = runBlocking {
        val result = check(
            mapOf(
                UpdateSource.SITE to Result.success(manifest(versionCode = 12)),
                UpdateSource.GITHUB to Result.success(manifest(versionCode = 11)),
                UpdateSource.QSITE to Result.success(manifest(versionCode = 10))
            ),
            currentCode = 12
        )

        assertTrue(result is UpdateCheckResult.UpToDate)
        val upToDate = result as UpdateCheckResult.UpToDate
        assertEquals(12, upToDate.currentCode)
        assertEquals(12, upToDate.latest?.versionCode)
    }

    @Test
    fun treatsSameVersionNewerBuildAsAvailable() = runBlocking {
        val result = check(
            mapOf(
                UpdateSource.SITE to Result.success(
                    manifest(versionCode = 19, buildId = "20261105224000Z", builtAt = 2_000L)
                ),
                UpdateSource.GITHUB to Result.success(
                    manifest(versionCode = 19, buildId = "20261105224000Z", builtAt = 2_000L)
                ),
                UpdateSource.QSITE to Result.success(
                    manifest(versionCode = 19, buildId = "20261105224000Z", builtAt = 2_000L)
                )
            ),
            currentCode = 19,
            currentBuildId = "20261105120000Z",
            currentBuiltAt = 1_000L
        )

        assertTrue(result is UpdateCheckResult.Available)
        val available = result as UpdateCheckResult.Available
        assertEquals("20261105224000Z", available.release.buildId)
        assertEquals("19:20261105224000Z", available.release.promptKey)
    }

    @Test
    fun ignoresSameVersionOlderOrCurrentBuild() = runBlocking {
        val older = check(
            mapOf(
                UpdateSource.SITE to Result.success(
                    manifest(versionCode = 19, buildId = "20261105100000Z", builtAt = 1_000L)
                )
            ),
            currentCode = 19,
            currentBuildId = "20261105120000Z",
            currentBuiltAt = 2_000L
        )
        assertTrue(older is UpdateCheckResult.UpToDate)

        val current = check(
            mapOf(
                UpdateSource.SITE to Result.success(
                    manifest(versionCode = 19, buildId = "20261105120000Z", builtAt = 2_000L)
                )
            ),
            currentCode = 19,
            currentBuildId = "20261105120000Z",
            currentBuiltAt = 2_000L
        )
        assertTrue(current is UpdateCheckResult.UpToDate)
    }

    @Test
    fun ignoresSameVersionWhenManifestHasNoBuildId() = runBlocking {
        val result = check(
            mapOf(
                UpdateSource.SITE to Result.success(manifest(versionCode = 19))
            ),
            currentCode = 19,
            currentBuildId = "20261105120000Z",
            currentBuiltAt = 2_000L
        )

        assertTrue(result is UpdateCheckResult.UpToDate)
    }

    @Test
    fun prefersSiteWhenAllSourcesAgree() = runBlocking {
        val result = check(
            mapOf(
                UpdateSource.SITE to Result.success(manifest(versionCode = 13)),
                UpdateSource.GITHUB to Result.success(manifest(versionCode = 13)),
                UpdateSource.QSITE to Result.success(manifest(versionCode = 13))
            )
        )

        val available = result as UpdateCheckResult.Available
        assertEquals(UpdateSource.SITE, available.release.source)
        assertEquals(
            "https://superreader.828696.xyz/downloads/SuperReader-1.6.0.apk",
            available.release.downloadUrl
        )
    }

    @Test
    fun githubDownloadUsesRawRepositoryPath() {
        val release = UpdateChecker.parseRelease(
            manifest(versionCode = 13),
            "stable",
            "com.superreader.app",
            UpdateSource.GITHUB
        )

        assertEquals(
            "https://raw.githubusercontent.com/ZSOF-Rui/SuperReader/main/site/downloads/SuperReader-1.6.0.apk",
            release?.downloadUrl
        )
    }

    @Test
    fun mirrorDownloadUsesQoderSitePath() {
        val release = UpdateChecker.parseRelease(
            manifest(versionCode = 13),
            "stable",
            "com.superreader.app",
            UpdateSource.QSITE
        )

        assertEquals(
            "https://superreader-update-ch09cuq83vg.qoder.website/downloads/SuperReader-1.6.0.apk",
            release?.downloadUrl
        )
    }

    @Test
    fun rejectsPackageMismatch() = runBlocking {
        val result = check(
            mapOf(
                UpdateSource.SITE to Result.success(
                    manifest(packageName = "com.superreader.app.preview")
                ),
                UpdateSource.GITHUB to Result.success(
                    manifest(packageName = "com.superreader.app.preview")
                ),
                UpdateSource.QSITE to Result.success(
                    manifest(packageName = "com.superreader.app.preview")
                )
            ),
            expectedPackage = "com.superreader.app"
        )

        assertTrue(result is UpdateCheckResult.Failed)
    }

    @Test
    fun previewChannelIgnoresStableManifest() {
        assertNull(
            UpdateChecker.parseRelease(
                manifest(channel = "stable"),
                "preview",
                "com.superreader.app.preview",
                UpdateSource.SITE
            )
        )
    }

    @Test
    fun rejectsUnsafeOrNonApkPaths() {
        val unsafe = listOf(
            "/downloads/a.apk",
            "downloads/../a.apk",
            "downloads\\\\a.apk",
            "downloads/a.zip"
        )

        unsafe.forEach { file ->
            assertNull(
                "should reject $file",
                UpdateChecker.parseRelease(
                    manifest(file = file),
                    "stable",
                    "com.superreader.app",
                    UpdateSource.SITE
                )
            )
        }
    }

    @Test
    fun rejectsUnknownSchemaAndInvalidVersionCode() {
        assertNull(
            UpdateChecker.parseRelease(
                manifest(schemaVersion = 2),
                "stable",
                "com.superreader.app",
                UpdateSource.SITE
            )
        )
        assertNull(
            UpdateChecker.parseRelease(
                manifest(versionCode = 0),
                "stable",
                "com.superreader.app",
                UpdateSource.SITE
            )
        )
    }

    @Test
    fun keepsReleaseButDropsInvalidSha256() {
        val release = UpdateChecker.parseRelease(
            manifest(sha256 = "not-a-hash"),
            "stable",
            "com.superreader.app",
            UpdateSource.SITE
        )

        assertEquals("1.6.0", release?.versionName)
        assertNull(release?.sha256)
    }

    @Test
    fun parsesSha256AndNotes() {
        val release = UpdateChecker.parseRelease(
            manifest(),
            "stable",
            "com.superreader.app",
            UpdateSource.SITE
        )

        assertEquals(sha, release?.sha256)
        assertEquals(listOf("第一条", "第二条"), release?.notes)
        assertEquals(12345678L, release?.sizeBytes)
        assertNull(release?.buildId)
        assertNull(release?.builtAt)
    }

    @Test
    fun parsesBuildIdentity() {
        val release = UpdateChecker.parseRelease(
            manifest(buildId = "20261105224000Z", builtAt = 1_762_000_000_000L),
            "stable",
            "com.superreader.app",
            UpdateSource.SITE
        )

        assertEquals("20261105224000Z", release?.buildId)
        assertEquals(1_762_000_000_000L, release?.builtAt)
    }

    @Test
    fun devBuildSkipsPackageCheck() {
        val release = UpdateChecker.parseRelease(
            manifest(channel = "preview", packageName = "com.superreader.app"),
            "preview",
            null,
            UpdateSource.GITHUB
        )

        assertEquals("1.6.0", release?.versionName)
    }

    @Test
    fun shippedSiteManifestMatchesPublishedChannels() {
        val file = File("../site/data/releases.json")
        assertTrue("missing ${file.absolutePath}", file.isFile)
        val body = file.readText()

        val stable = UpdateChecker.parseRelease(
            body,
            "stable",
            "com.superreader.app",
            UpdateSource.SITE
        )
        assertTrue(stable?.versionName?.matches(Regex("^\\d+\\.\\d+\\.\\d+$")) == true)
        assertTrue((stable?.versionCode ?: 0) > 0)
        assertEquals("downloads/SuperReader-${stable?.versionName}.apk", stable?.file)
        assertTrue((stable?.sizeBytes ?: 0L) > 0L)
        assertFalse(stable?.buildId.isNullOrBlank())
        assertTrue((stable?.builtAt ?: 0L) > 0L)

        val preview = UpdateChecker.parseRelease(
            body,
            "preview",
            "com.superreader.app.preview",
            UpdateSource.GITHUB
        )
        assertTrue(preview?.versionName?.contains("-preview") == true)
        assertTrue((preview?.versionCode ?: 0) > 0)
        assertEquals("downloads/SuperReader-${preview?.versionName}.apk", preview?.file)
        assertTrue((preview?.sizeBytes ?: 0L) > 0L)
        assertFalse(preview?.buildId.isNullOrBlank())
        assertTrue((preview?.builtAt ?: 0L) > 0L)

        assertNull(
            UpdateChecker.parseRelease(body, "stable", "com.superreader.app.preview", UpdateSource.SITE)
        )
    }

    @Test
    fun shippedMirrorManifestMatchesPublishedChannels() {
        // 公开仓库不提交 dist/；镜像目录不存在时回退到同源的站点清单。
        val siteFile = File("../site/data/releases.json")
        val mirrorFile = File("../dist/qsite/data/releases.json").takeIf { it.isFile }
        val file = (mirrorFile ?: siteFile).canonicalFile
        assertTrue("missing ${file.absolutePath}", file.isFile)
        val siteBody = siteFile.readText()
        val mirrorBody = file.readText()

        for ((channel, pkg) in listOf("stable" to "com.superreader.app", "preview" to "com.superreader.app.preview")) {
            val site = UpdateChecker.parseRelease(siteBody, channel, pkg, UpdateSource.SITE)
            val mirror = UpdateChecker.parseRelease(mirrorBody, channel, pkg, UpdateSource.QSITE)
            assertTrue(site != null && mirror != null)
            assertEquals(site?.versionName, mirror?.versionName)
            assertEquals(site?.versionCode, mirror?.versionCode)
            assertEquals(site?.file, mirror?.file)
            assertEquals(site?.sizeBytes, mirror?.sizeBytes)
            assertEquals(site?.sha256, mirror?.sha256)
            assertEquals(site?.buildId, mirror?.buildId)
            assertEquals(site?.builtAt, mirror?.builtAt)
        }
    }
}
