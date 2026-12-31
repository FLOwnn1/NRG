package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.data.model.IptvChannel
import com.example.data.model.PlayerResizeMode
import com.example.data.model.QualityPreset
import com.example.data.parser.M3uParser
import com.example.util.DevicePerformance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

private val Context.iptvDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "azcanli_iptv_prefs"
)

data class StoredPlaylistState(
    val playlistKey: String,
    val customRawM3u: String?,
    val sourceLabel: String,
    val isCustom: Boolean,
    val isRemoteSynced: Boolean = false,
    val remoteVersion: Long = 0L,
    val remoteUrl: String = "",
    val favoriteIds: Set<String>,
    val lastChannelId: String?,
    val resizeMode: PlayerResizeMode,
    val qualityPreset: QualityPreset,
    val lowPowerMode: Boolean,
)

class PlaylistRepository(private val context: Context) {

    private val perf = DevicePerformance.profile(context)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    @Volatile
    private var cachedRawKey: String? = null

    @Volatile
    private var cachedParsedChannels: List<IptvChannel>? = null

    private object Keys {
        val CUSTOM_M3U = stringPreferencesKey("custom_m3u_content")
        val SOURCE_LABEL = stringPreferencesKey("playlist_source_label")
        val REMOTE_M3U = stringPreferencesKey("remote_m3u_content")
        val REMOTE_URL = stringPreferencesKey("remote_m3u_url")
        val REMOTE_VERSION = longPreferencesKey("remote_m3u_version")
        val REMOTE_LABEL = stringPreferencesKey("remote_m3u_label")
        val FAVORITE_IDS = stringSetPreferencesKey("favorite_channel_ids")
        val LAST_CHANNEL_ID = stringPreferencesKey("last_channel_id")
        val RESIZE_MODE = stringPreferencesKey("player_resize_mode")
        val QUALITY_PRESET = stringPreferencesKey("quality_preset")
        val LOW_POWER_MODE = booleanPreferencesKey("low_power_mode")
    }

    val storedStateFlow: Flow<StoredPlaylistState> = context.iptvDataStore.data.map { prefs ->
        val customM3u = prefs[Keys.CUSTOM_M3U]
        val remoteM3u = prefs[Keys.REMOTE_M3U]
        val remoteUrl = prefs[Keys.REMOTE_URL].orEmpty()
        val remoteVersion = prefs[Keys.REMOTE_VERSION] ?: 0L
        val remoteLabel = prefs[Keys.REMOTE_LABEL].orEmpty()
        val isCustom = !customM3u.isNullOrBlank()
        val isRemote = !isCustom && !remoteM3u.isNullOrBlank()
        val activeM3u = when {
            isCustom -> customM3u
            isRemote -> remoteM3u
            else -> null
        }
        val key = when {
            isCustom -> "custom_${customM3u!!.length}_${customM3u.hashCode()}"
            isRemote -> "remote_${remoteVersion}_${remoteM3u!!.length}_${remoteM3u.hashCode()}"
            else -> DEFAULT_PLAYLIST_KEY
        }
        val label = when {
            isCustom -> prefs[Keys.SOURCE_LABEL] ?: context.getString(R.string.playlist_header_title)
            isRemote -> remoteLabel.ifBlank { context.getString(R.string.remote_playlist_default_label) }
            else -> context.getString(R.string.playlist_source_default)
        }
        val resize = prefs[Keys.RESIZE_MODE]
            ?.let { saved -> runCatching { PlayerResizeMode.valueOf(saved) }.getOrNull() }
            ?: if (perf.isTvMode) PlayerResizeMode.FILL else PlayerResizeMode.FIT
        val lowPower = prefs[Keys.LOW_POWER_MODE] ?: (perf.isLowEndDevice || perf.isTvMode)
        val quality = prefs[Keys.QUALITY_PRESET]
            ?.let { saved -> runCatching { QualityPreset.valueOf(saved) }.getOrNull() }
            ?: when {
                perf.isTvMode -> QualityPreset.HD_1080
                perf.isUltraLowRam -> QualityPreset.SD_480
                perf.isLowEndDevice -> QualityPreset.HD_720
                else -> QualityPreset.AUTO
            }

        StoredPlaylistState(
            playlistKey = key,
            customRawM3u = activeM3u,
            sourceLabel = label,
            isCustom = isCustom,
            isRemoteSynced = isRemote,
            remoteVersion = remoteVersion,
            remoteUrl = remoteUrl,
            favoriteIds = prefs[Keys.FAVORITE_IDS].orEmpty(),
            lastChannelId = prefs[Keys.LAST_CHANNEL_ID],
            resizeMode = resize,
            qualityPreset = quality,
            lowPowerMode = lowPower,
        )
    }.flowOn(Dispatchers.IO)

    suspend fun loadAndParsePlaylist(stored: StoredPlaylistState): List<IptvChannel> =
        withContext(Dispatchers.Default) {
            val existing = cachedParsedChannels
            if (cachedRawKey == stored.playlistKey && existing != null) {
                return@withContext existing
            }
            val parsed = if (stored.customRawM3u != null) {
                M3uParser.parse(stored.customRawM3u)
            } else {
                // Stream directly from raw resource without allocating a full-file String in heap
                context.resources.openRawResource(R.raw.default_playlist)
                    .bufferedReader(Charsets.UTF_8)
                    .use { reader -> M3uParser.parseStream(reader) }
            }
            cachedRawKey = stored.playlistKey
            cachedParsedChannels = parsed
            parsed
        }

    suspend fun parseChannels(rawM3u: String): List<IptvChannel> = withContext(Dispatchers.Default) {
        val key = "custom_${rawM3u.length}_${rawM3u.hashCode()}"
        val existing = cachedParsedChannels
        if (cachedRawKey == key && existing != null) {
            return@withContext existing
        }
        M3uParser.parse(rawM3u).also {
            cachedRawKey = key
            cachedParsedChannels = it
        }
    }

    suspend fun saveCustomPlaylist(rawM3u: String, sourceLabel: String) {
        context.iptvDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_M3U] = rawM3u
            prefs[Keys.SOURCE_LABEL] = sourceLabel
        }
    }

    suspend fun resetToDefaultPlaylist() {
        context.iptvDataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_M3U)
            prefs.remove(Keys.SOURCE_LABEL)
        }
    }

    suspend fun toggleFavorite(channelId: String): Set<String> {
        var updated = emptySet<String>()
        context.iptvDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_IDS].orEmpty().toMutableSet()
            if (current.contains(channelId)) {
                current.remove(channelId)
            } else {
                current.add(channelId)
            }
            prefs[Keys.FAVORITE_IDS] = current
            updated = current
        }
        return updated
    }

    suspend fun saveLastChannelId(channelId: String) {
        context.iptvDataStore.edit { prefs ->
            prefs[Keys.LAST_CHANNEL_ID] = channelId
        }
    }

    suspend fun saveResizeMode(mode: PlayerResizeMode) {
        context.iptvDataStore.edit { prefs ->
            prefs[Keys.RESIZE_MODE] = mode.name
        }
    }

    suspend fun saveQualityPreset(preset: QualityPreset) {
        context.iptvDataStore.edit { prefs ->
            prefs[Keys.QUALITY_PRESET] = preset.name
        }
    }

    suspend fun saveLowPowerMode(enabled: Boolean) {
        context.iptvDataStore.edit { prefs ->
            prefs[Keys.LOW_POWER_MODE] = enabled
        }
    }

    suspend fun readPlaylistFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Fayl açıla bilmədi")
        stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    suspend fun fetchPlaylistFromUrl(url: String): String = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            throw IOException("Yalnız http:// və ya https:// linkləri dəstəklənir")
        }
        val request = Request.Builder()
            .url(cleanUrl)
            .header("User-Agent", "AzCanliTV/1.0 ExoPlayer")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            val body = response.body ?: throw IOException("Boş cavab")
            val source = body.source()
            source.request(MAX_PLAYLIST_BYTES + 1L)
            val bufferSize = source.buffer.size
            if (bufferSize > MAX_PLAYLIST_BYTES) {
                throw IOException("M3U faylı çox böyükdür (maksimum 5 MB)")
            }
            body.string()
        }
    }

    suspend fun syncRemotePlaylist(
        url: String,
        version: Long,
        label: String,
        force: Boolean = false,
    ): Result<Int> = runCatching {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) {
            clearRemotePlaylist()
            return@runCatching 0
        }
        val prefs = context.iptvDataStore.data.first()
        val savedUrl = prefs[Keys.REMOTE_URL].orEmpty()
        val savedVersion = prefs[Keys.REMOTE_VERSION] ?: 0L
        val hasCached = !prefs[Keys.REMOTE_M3U].isNullOrBlank()
        if (!force && hasCached && savedUrl == cleanUrl && savedVersion == version) {
            return@runCatching -1
        }
        val raw = fetchPlaylistFromUrl(cleanUrl)
        val parsed = M3uParser.parse(raw)
        if (parsed.isEmpty()) {
            throw IOException("Remote M3U siyahısında kanal tapılmadı")
        }
        context.iptvDataStore.edit { editPrefs ->
            editPrefs[Keys.REMOTE_M3U] = raw
            editPrefs[Keys.REMOTE_URL] = cleanUrl
            editPrefs[Keys.REMOTE_VERSION] = version
            editPrefs[Keys.REMOTE_LABEL] = label.trim()
        }
        parsed.size
    }

    suspend fun clearRemotePlaylist() {
        context.iptvDataStore.edit { prefs ->
            prefs.remove(Keys.REMOTE_M3U)
            prefs.remove(Keys.REMOTE_URL)
            prefs.remove(Keys.REMOTE_VERSION)
            prefs.remove(Keys.REMOTE_LABEL)
        }
    }

    suspend fun getCurrentRawM3u(): String {
        val prefs = context.iptvDataStore.data.first()
        return prefs[Keys.CUSTOM_M3U]?.takeIf { it.isNotBlank() }
            ?: prefs[Keys.REMOTE_M3U]?.takeIf { it.isNotBlank() }
            ?: context.resources.openRawResource(R.raw.default_playlist)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
    }

    companion object {
        const val DEFAULT_PLAYLIST_KEY = "__DEFAULT_PLAYLIST__"
        private const val MAX_PLAYLIST_BYTES = 5L * 1024L * 1024L
    }
}
