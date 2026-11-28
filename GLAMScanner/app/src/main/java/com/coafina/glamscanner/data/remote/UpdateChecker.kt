package com.coafina.glamscanner.data.remote

import android.content.Context
import com.coafina.glamscanner.BuildConfig
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val hasUpdate: Boolean,
    val currentVersion: String,
    val latestVersion: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releaseUrl: String
)

object UpdateChecker {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private const val GITHUB_LATEST_RELEASE_URL =
        "https://api.github.com/repos/danny797/GLAMScanner/releases/latest"

    suspend fun check(): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(GITHUB_LATEST_RELEASE_URL)
                .header("User-Agent", "GLAMScanner-Android")
                .header("Accept", "application/vnd.github.v3+json")
                .get()
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("HTTP ${response.code}: ${response.message}"))
            }

            val body = response.body?.string()
                ?: return@withContext Result.failure(Exception("Respuesta vacía del servidor"))

            val json = gson.fromJson(body, JsonObject::class.java)

            val rawTag = json.get("tag_name")?.asString ?: "1.0.0"
            val latestVersion = rawTag.removePrefix("v").trim()
            val currentVersion = BuildConfig.VERSION_NAME.removePrefix("v").trim()
            val releaseTitle = json.get("name")?.asString?.takeIf { it.isNotBlank() } ?: "Versión $rawTag"
            val releaseNotes = json.get("body")?.asString ?: ""
            val releaseUrl = json.get("html_url")?.asString
                ?: "https://github.com/danny797/GLAMScanner/releases/latest"

            var downloadUrl = releaseUrl
            val assets = json.getAsJsonArray("assets")
            if (assets != null && assets.size() > 0) {
                for (asset in assets) {
                    val assetObj = asset.asJsonObject
                    val name = assetObj.get("name")?.asString ?: ""
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        downloadUrl = assetObj.get("browser_download_url")?.asString ?: downloadUrl
                        break
                    }
                }
            }

            val hasUpdate = isNewer(latestVersion, currentVersion)

            Result.success(
                AppUpdateInfo(
                    hasUpdate = hasUpdate,
                    currentVersion = currentVersion,
                    latestVersion = latestVersion,
                    releaseTitle = releaseTitle,
                    releaseNotes = releaseNotes,
                    downloadUrl = downloadUrl,
                    releaseUrl = releaseUrl
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun isNewer(latest: String, current: String): Boolean {
        val lParts = latest.split(".").mapNotNull { it.toIntOrNull() }
        val cParts = current.split(".").mapNotNull { it.toIntOrNull() }

        val maxLen = maxOf(lParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val l = lParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }
}
