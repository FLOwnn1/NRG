package com.example.data.firebase

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

object DeviceIdentity {
    private const val PREFS_NAME = "nrgstream_device_prefs"
    private const val KEY_FALLBACK_ID = "fallback_device_id"
    private const val KNOWN_BAD_ANDROID_ID = "9774d56d682e549c"

    fun getStableDeviceId(context: Context): String {
        val appContext = context.applicationContext
        val androidId = runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.trim().orEmpty()

        val rawId = if (androidId.length >= 8 && androidId != KNOWN_BAD_ANDROID_ID) {
            "aid:$androidId"
        } else {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val saved = prefs.getString(KEY_FALLBACK_ID, null)?.trim().orEmpty()
            if (saved.length >= 8) {
                saved
            } else {
                val created = "uuid:${UUID.randomUUID()}"
                prefs.edit().putString(KEY_FALLBACK_ID, created).apply()
                created
            }
        }
        return sha256Hex(rawId).take(32)
    }

    fun getDeviceDisplayLabel(context: Context): String {
        val appContext = context.applicationContext
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()

        val base = when {
            manufacturer.isBlank() && model.isBlank() -> "Android cihaz"
            model.isBlank() -> capitalizeWord(manufacturer)
            manufacturer.isBlank() -> model
            model.lowercase(Locale.ROOT).startsWith(manufacturer.lowercase(Locale.ROOT)) -> model
            else -> "${capitalizeWord(manufacturer)} $model"
        }

        val isTv = runCatching {
            val uiMode = appContext.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
            uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
        }.getOrDefault(false)

        val label = if (isTv && !base.contains("TV", ignoreCase = true)) {
            "$base (TV)"
        } else {
            base
        }
        return label.take(64).ifBlank { "Android cihaz" }
    }

    private fun capitalizeWord(value: String): String {
        return value.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
        }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            sb.append(String.format(Locale.ROOT, "%02x", b))
        }
        return sb.toString()
    }
}
