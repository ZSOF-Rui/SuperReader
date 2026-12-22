package com.superreader.app.data

import com.superreader.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class UpdateSource(
    val label: String,
    val manifestUrl: String,
    val baseUrl: String
) {
    SITE(
        label = "官网",
        manifestUrl = "https://superreader.828696.xyz/data/releases.json",
        baseUrl = "https://superreader.828696.xyz/"
    ),
    GITHUB(
        label = "GitHub",
        manifestUrl = "https://raw.githubusercontent.com/ZSOF-Rui/SuperReader/main/site/data/releases.json",
        baseUrl = "https://raw.githubusercontent.com/ZSOF-Rui/SuperReader/main/site/"
    ),
    QSITE(
        label = "镜像",
        manifestUrl = "https://superreader-update-ch09cuq83vg.qoder.website/data/releases.json",
        baseUrl = "https://superreader-update-ch09cuq83vg.qoder.website/"
    )
}

data class UpdateRelease(
    val channel: String,
    val versionName: String,
    val versionCode: Int,
    val file: String,
    val sizeBytes: Long?,
    val sha256: String?,
    val notes: List<String>,
    val source: UpdateSource,
    val buildId: String? = null,
    val builtAt: Long? = null
) {
    val downloadUrl: String
        get() = source.baseUrl.trimEnd('/') + "/" + file.trimStart('/')

    val promptKey: String
        get() = "$versionCode:${buildId.orEmpty()}"
}

data class SourceStatus(
    val source: UpdateSource,
    val ok: Boolean,
    val detail: String
)

sealed interface UpdateCheckResult {
    data class Available(
        val release: UpdateRelease,
        val statuses: List<SourceStatus>
    ) : UpdateCheckResult

    data class UpToDate(
        val currentCode: Int,
        val latest: UpdateRelease?,
        val statuses: List<SourceStatus>
    ) : UpdateCheckResult

    data class Failed(
        val statuses: List<SourceStatus>
    ) : UpdateCheckResult
}

object UpdateChecker {

    fun expectedPackage(): String? = when (BuildConfig.EDITION) {
        "dev", "lab" -> null
        else -> BuildConfig.APPLICATION_ID
    }

    suspend fun check(
        currentCode: Int,
        channel: String,
        expectedPackage: String?,
        currentBuildId: String = "",
        currentBuiltAt: Long = 0L,
        fetcher: suspend (String) -> String = { httpGet(it) }
    ): UpdateCheckResult = coroutineScope {
        val attempts = UpdateSource.entries.map { source ->
            async {
                val response = runCatching { fetcher(source.manifestUrl) }
                val release = response.getOrNull()?.let { body ->
                    runCatching { parseRelease(body, channel, expectedPackage, source) }.getOrNull()
                }
                Attempt(source, response, release)
            }
        }.awaitAll()

        val statuses = attempts.map { attempt ->
            SourceStatus(
                source = attempt.source,
                ok = attempt.release != null,
                detail = when {
                    attempt.release != null -> {
                        "${attempt.release.versionName} (${attempt.release.versionCode})"
                    }
                    attempt.response.isFailure -> {
                        attempt.response.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                            ?: "网络请求失败"
                    }
                    else -> "清单中没有可用的 $channel 通道"
                }
            )
        }

        val latest = attempts.mapNotNull { it.release }.maxWithOrNull(
            compareBy<UpdateRelease> { it.versionCode }
                .thenBy {
                    when (it.source) {
                        UpdateSource.SITE -> 2
                        UpdateSource.QSITE -> 1
                        UpdateSource.GITHUB -> 0
                    }
                }
        )

        when {
            latest == null -> UpdateCheckResult.Failed(statuses)
            isNewer(latest, currentCode, currentBuildId, currentBuiltAt) ->
                UpdateCheckResult.Available(latest, statuses)
            else -> UpdateCheckResult.UpToDate(currentCode, latest, statuses)
        }
    }

    fun isNewer(
        release: UpdateRelease,
        currentCode: Int,
        currentBuildId: String,
        currentBuiltAt: Long
    ): Boolean {
        if (release.versionCode != currentCode) return release.versionCode > currentCode
        val buildId = release.buildId?.takeIf { it.isNotBlank() } ?: return false
        val builtAt = release.builtAt ?: return false
        if (buildId == currentBuildId) return false
        return builtAt > currentBuiltAt
    }

    internal fun parseRelease(
        body: String,
        channel: String,
        expectedPackage: String?,
        source: UpdateSource
    ): UpdateRelease? {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        if (root.optInt("schemaVersion", 1) != 1) return null
        val channelObject = root.optJSONObject("channels")?.optJSONObject(channel) ?: return null
        val packageName = channelObject.optString("packageName").trim()
        if (expectedPackage != null && packageName.isNotEmpty() && packageName != expectedPackage) {
            return null
        }
        val latest = channelObject.optJSONObject("latest") ?: return null
        val versionName = latest.optString("versionName").trim().takeIf { it.isNotEmpty() } ?: return null
        val versionCode = latest.optInt("versionCode", 0)
        if (versionCode <= 0) return null
        val file = latest.optString("file").trim()
        if (!isSafeApkPath(file)) return null
        val sizeBytes = latest.optLong("sizeBytes", 0L).takeIf { it > 0 }
        val sha256 = latest.optString("sha256").trim()
            .takeIf { it.matches(Regex("^[a-f0-9]{64}$")) }
        val notes = latest.optJSONArray("notes")?.let { array ->
            (0 until array.length()).mapNotNull { index ->
                array.optString(index).trim().takeIf { it.isNotEmpty() }
            }
        }.orEmpty()
        val buildId = latest.optString("buildId").trim().takeIf { it.isNotEmpty() }
        val builtAt = latest.optLong("builtAt", 0L).takeIf { it > 0 }
        return UpdateRelease(
            channel = channel,
            versionName = versionName,
            versionCode = versionCode,
            file = file,
            sizeBytes = sizeBytes,
            sha256 = sha256,
            notes = notes,
            source = source,
            buildId = buildId,
            builtAt = builtAt
        )
    }

    private fun isSafeApkPath(file: String): Boolean {
        if (file.isEmpty() || file.startsWith('/') || file.contains("..") || file.contains('\\')) {
            return false
        }
        return file.endsWith(".apk", ignoreCase = true)
    }

    private suspend fun httpGet(url: String): String = withContext(Dispatchers.IO) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 10_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty(
                "User-Agent",
                "SuperReader/${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})"
            )
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("HTTP $code")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private data class Attempt(
        val source: UpdateSource,
        val response: Result<String>,
        val release: UpdateRelease?
    )
}
