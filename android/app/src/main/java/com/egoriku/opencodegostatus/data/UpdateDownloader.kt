package com.egoriku.opencodegostatus.data

import android.content.Context
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Downloads the release APK into app-private storage and validates its package/version. */
object UpdateDownloader {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 60_000
    private const val BUFFER_SIZE = 64 * 1024
    private const val MAX_REDIRECTS = 6

    suspend fun downloadApk(
        context: Context,
        release: LatestRelease,
        onProgress: (Int) -> Unit,
    ): File? = withContext(Dispatchers.IO) {
        val downloadUrl = release.downloadUrl ?: return@withContext null
        val dir = File(context.filesDir, "updates").apply { mkdirs() }
        if (!dir.isDirectory) return@withContext null
        val target = File(dir, "OpenCodeGo-${release.tag}.apk")
        if (target.isFile && target.length() > 0 && isValidApk(context, target, release)) {
            return@withContext target
        }
        dir.listFiles()?.forEach { file ->
            if (file != target) file.delete()
        }
        val part = File(dir, "${target.name}.part")
        part.delete()
        var connection: HttpURLConnection? = null
        try {
            connection = openFollowingRedirects(downloadUrl)
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext null
            }
            val total = connection.contentLengthLong
            var downloaded = 0L
            var lastPercent = -1
            ensureActive()
            connection.inputStream.use { input ->
                part.outputStream().use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            val percent = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent && (percent == 100 || percent - lastPercent >= 2)) {
                                lastPercent = percent
                                withContext(Dispatchers.Main) { onProgress(percent) }
                            }
                        }
                    }
                }
            }
            if (!part.renameTo(target)) {
                part.delete()
                return@withContext null
            }
            if (!isValidApk(context, target, release)) {
                target.delete()
                return@withContext null
            }
            target
        } catch (e: CancellationException) {
            part.delete()
            throw e
        } catch (_: IOException) {
            part.delete()
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun openFollowingRedirects(url: String): HttpURLConnection {
        var current = URL(url)
        repeat(MAX_REDIRECTS) {
            val connection = (current.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("User-Agent", "OpenCodeGoStatus-Android")
            }
            val code = connection.responseCode
            if (code in 300..399 && code != 304) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) throw IOException("Redirect without Location")
                current = URL(current, location)
            } else {
                return connection
            }
        }
        throw IOException("Too many redirects")
    }

    @Suppress("DEPRECATION")
    private fun isValidApk(context: Context, file: File, release: LatestRelease): Boolean {
        val info = context.packageManager.getPackageArchiveInfo(file.absolutePath, 0) ?: return false
        if (info.packageName != context.packageName) return false
        val expectedVersion = release.tag.removePrefix("v")
        return info.versionName == expectedVersion
    }
}
