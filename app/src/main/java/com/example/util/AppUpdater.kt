package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(
        val percent: Int?,
        val downloadedMb: Float,
        val totalMb: Float?,
    ) : UpdateDownloadState
    data class ReadyToInstall(val apkFile: File) : UpdateDownloadState
    data class Error(val message: String) : UpdateDownloadState
}

object AppUpdater {
    private const val UPDATES_DIR = "updates"
    private const val APK_FILE_NAME = "nrg-update.apk"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun normalizeDownloadUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        val blobRegex = Regex("""^https?://github\.com/([^/]+)/([^/]+)/blob/(.+)$""", RegexOption.IGNORE_CASE)
        val match = blobRegex.matchEntire(trimmed)
        return if (match != null) {
            val (owner, repo, path) = match.destructured
            "https://raw.githubusercontent.com/$owner/$repo/$path"
        } else {
            trimmed
        }
    }

    fun downloadApk(context: Context, url: String): Flow<UpdateDownloadState> = flow {
        val cleanUrl = normalizeDownloadUrl(url)
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            emit(UpdateDownloadState.Error("Yükləmə linki düzgün deyil."))
            return@flow
        }

        emit(UpdateDownloadState.Downloading(percent = 0, downloadedMb = 0f, totalMb = null))

        val updatesDir = File(context.applicationContext.cacheDir, UPDATES_DIR)
        if (!updatesDir.exists()) {
            updatesDir.mkdirs()
        }
        val tempFile = File(updatesDir, "$APK_FILE_NAME.part")
        val targetFile = File(updatesDir, APK_FILE_NAME)
        runCatching {
            if (tempFile.exists()) tempFile.delete()
            if (targetFile.exists()) targetFile.delete()
        }

        try {
            val request = Request.Builder()
                .url(cleanUrl)
                .header("Accept", "*/*")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    emit(UpdateDownloadState.Error("Server cavab vermədi (HTTP ${response.code})."))
                    return@flow
                }
                val body = response.body
                    ?: run {
                        emit(UpdateDownloadState.Error("Fayl məzmunu boşdur."))
                        return@flow
                    }
                val totalBytes = body.contentLength().takeIf { it > 0L }
                val totalMb = totalBytes?.let { it / (1024f * 1024f) }

                var downloadedBytes = 0L
                var lastEmitMs = 0L
                var lastPercent = -1
                var checkedMagic = false
                var isValidApkMagic = false

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            if (!checkedMagic && read >= 2) {
                                checkedMagic = true
                                isValidApkMagic = buffer[0] == 'P'.code.toByte() && buffer[1] == 'K'.code.toByte()
                                if (!isValidApkMagic) {
                                    emit(UpdateDownloadState.Error("Bu link birbaşa APK faylı deyil."))
                                    runCatching { tempFile.delete() }
                                    return@flow
                                }
                            }
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            val now = System.currentTimeMillis()
                            val pct = totalBytes?.let { ((downloadedBytes * 100L) / it).toInt().coerceIn(0, 100) }
                            if ((pct != null && pct != lastPercent) || now - lastEmitMs >= 160L) {
                                lastEmitMs = now
                                if (pct != null) lastPercent = pct
                                emit(
                                    UpdateDownloadState.Downloading(
                                        percent = pct,
                                        downloadedMb = downloadedBytes / (1024f * 1024f),
                                        totalMb = totalMb,
                                    )
                                )
                            }
                        }
                        output.flush()
                    }
                }

                if (!isValidApkMagic || downloadedBytes < 100_000L) {
                    runCatching { tempFile.delete() }
                    emit(UpdateDownloadState.Error("Yüklənən fayl APK deyil və ya yarımçıqdır."))
                    return@flow
                }

                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                emit(UpdateDownloadState.ReadyToInstall(targetFile))
            }
        } catch (e: Exception) {
            runCatching { tempFile.delete() }
            emit(UpdateDownloadState.Error("Yükləmə xətası: ${e.localizedMessage ?: "İnternet bağlantısını yoxlayın."}"))
        }
    }.flowOn(Dispatchers.IO)

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchPackageInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
