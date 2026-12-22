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
        assertEquals("2.0.4", stable?.versionName)
        assertEquals(24, stable?.versionCode)
        assertEquals("downloads/SuperReader-2.0.4.apk", stable?.file)
        assertEquals(13820470L, stable?.sizeBytes)
        assertEquals("20261222T152707Z", stable?.buildId)
        assertEquals(1797953227924L, stable?.builtAt)

        val preview = UpdateChecker.parseRelease(
            body,
            "preview",
            "com.superreader.app.preview",
            UpdateSource.GITHUB
        )
        assertEquals("2.0.4-preview1", preview?.versionName)
        assertEquals(44, preview?.versionCode)
        assertEquals("downloads/SuperReader-2.0.4-preview1.apk", preview?.file)
        assertEquals(13820486L, preview?.sizeBytes)
        assertEquals("20261222T152707Z", preview?.buildId)
        assertEquals(1797953227924L, preview?.builtAt)

        assertNull(
            UpdateChecker.parseRelease(body, "stable", "com.superreader.app.preview", UpdateSource.SITE)
        )
    }

    @Test
    fun shippedMirrorManifestMatchesPublishedChannels() {
        // 公开仓库不提交 dist/；镜像目录不存在时用同源的站点清单覆盖解析器回归。
        val file = File("../dist/qsite/data/releases.json").takeIf { it.isFile }
            ?: File("../site/data/releases.json")
        assertTrue("missing ${file.absolutePath}", file.isFile)
        val body = file.readText()

        val stable = UpdateChecker.parseRelease(
            body,
            "stable",
            "com.superreader.app",
            UpdateSource.QSITE
        )
        assertEquals("2.0.4", stable?.versionName)
        assertEquals(24, stable?.versionCode)
        assertEquals("downloads/SuperReader-2.0.4.apk", stable?.file)
        assertEquals(13820470L, stable?.sizeBytes)
        assertEquals("20261222T152707Z", stable?.buildId)
        assertEquals(1797953227924L, stable?.builtAt)

        val preview = UpdateChecker.parseRelease(
            body,
            "preview",
            "com.superreader.app.preview",
            UpdateSource.QSITE
        )
        assertEquals("2.0.4-preview1", preview?.versionName)
        assertEquals(44, preview?.versionCode)
        assertEquals("downloads/SuperReader-2.0.4-preview1.apk", preview?.file)
        assertEquals(13820486L, preview?.sizeBytes)
        assertEquals("20261222T152707Z", preview?.buildId)
        assertEquals(1797953227924L, preview?.builtAt)
    }
}
