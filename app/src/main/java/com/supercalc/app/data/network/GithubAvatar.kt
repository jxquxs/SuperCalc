package com.supercalc.app.data.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Loads a GitHub profile picture. The last downloaded image is kept in the app cache,
 * so it still shows when offline and is replaced whenever a newer one is fetched.
 */
object GithubAvatar {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun cacheFile(context: Context) = File(context.cacheDir, "github_avatar.img")

    suspend fun cached(context: Context): Bitmap? = withContext(Dispatchers.IO) {
        val file = cacheFile(context)
        if (!file.exists()) return@withContext null
        try {
            BitmapFactory.decodeFile(file.path)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetch(context: Context, user: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://github.com/$user.png?size=256")
                .header("User-Agent", "SuperCalc")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val bytes = response.body?.bytes() ?: return@use null
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
                cacheFile(context).writeBytes(bytes)
                bitmap
            }
        } catch (_: Exception) {
            null
        }
    }
}
