package com.example.todofromimage.update

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.Instant
import java.util.concurrent.TimeUnit

data class UpdateInfo(val tag: String, val downloadUrl: String)

@Serializable
private data class GhRelease(
    val tag_name: String = "",
    val published_at: String? = null,
    val assets: List<GhAsset> = emptyList()
)

@Serializable
private data class GhAsset(val name: String = "", val browser_download_url: String = "")

/** Compares the latest GitHub release date with when this APK was installed. */
object UpdateChecker {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun check(context: Context): UpdateInfo? = withContext(Dispatchers.IO) {
        try {
            val installedAt = context.packageManager
                .getPackageInfo(context.packageName, 0)
                .lastUpdateTime
            val request = Request.Builder()
                .url("https://api.github.com/repos/Taptun007/snap-todo/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "SnapTodo")
                .build()
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                response.close()
                return@withContext null
            }
            val body = response.body?.string().orEmpty()
            response.close()

            val release = Json { ignoreUnknownKeys = true }.decodeFromString<GhRelease>(body)
            val publishedAt = release.published_at
                ?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
                ?: return@withContext null
            // 60 s grace for server/device clock skew when installing the latest APK.
            if (publishedAt <= installedAt + 60_000L) return@withContext null

            val url = release.assets
                .firstOrNull { it.name == "snap-todo.apk" }
                ?.browser_download_url
                ?.takeIf { it.isNotBlank() }
                ?: "https://github.com/Taptun007/snap-todo/releases/latest/download/snap-todo.apk"
            UpdateInfo(release.tag_name.ifBlank { "new version" }, url)
        } catch (e: Exception) {
            null
        }
    }
}
