package com.pocketwatch.app.data.repository

import android.content.Context
import com.pocketwatch.app.core.datastore.UserPreferencesManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ArtworkCacheManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val preferencesManager: UserPreferencesManager
) {
    private val cacheDir: File
        get() = File(context.filesDir, "artwork_cache").apply {
            if (!exists()) mkdirs()
        }

    suspend fun cacheArtwork(url: String?, cacheKey: String): String? {
        if (url.isNullOrBlank()) return null
        val prefs = preferencesManager.preferences.first()
        if (!prefs.artworkCachingEnabled) return null

        return withContext(Dispatchers.IO) {
            runCatching {
                val safeKey = cacheKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val targetFile = File(cacheDir, "$safeKey.jpg")
                if (targetFile.exists() && targetFile.length() > 0L) {
                    return@runCatching targetFile.absolutePath
                }

                val request = Request.Builder().url(url).build()
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@runCatching null
                    val bytes = response.body?.bytes() ?: return@runCatching null
                    targetFile.writeBytes(bytes)
                    targetFile.absolutePath
                }
            }.getOrNull()
        }
    }

    suspend fun getCacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        val permanent = cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val coilCache = File(context.cacheDir, "image_cache").walkTopDown()
            .filter { it.isFile }.sumOf { it.length() }
        permanent + coilCache
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        cacheDir.deleteRecursively()
        File(context.cacheDir, "image_cache").deleteRecursively()
    }
}
