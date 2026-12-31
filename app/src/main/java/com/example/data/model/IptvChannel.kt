package com.example.data.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R

@Immutable
data class IptvChannel(
    val id: String,
    val number: Int,
    val name: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val rawGroup: String = "Ümumi",
    val category: String = "Ümumi",
    val country: String = "Beynəlxalq",
    val userAgent: String? = null,
    val referrer: String? = null,
    val isHttps: Boolean = streamUrl.startsWith("https://", ignoreCase = true),
    val countryFlag: String = countryToFlag(country),
    val searchIndex: String = "$name $category $country".lowercase(),
)

fun countryToFlag(country: String): String = when (country) {
    "Azərbaycan" -> "🇦🇿"
    "Türkiyə" -> "🇹🇷"
    "Rusiya" -> "🇷🇺"
    "İngiltərə" -> "🇬🇧"
    "ABŞ" -> "🇺🇸"
    "Almaniya" -> "🇩🇪"
    "Fransa" -> "🇫🇷"
    "İtaliya" -> "🇮🇹"
    "İspaniya" -> "🇪🇸"
    else -> "🌍"
}

enum class PlayerResizeMode(@param:StringRes val labelRes: Int) {
    FIT(R.string.action_resize_fit),
    ZOOM(R.string.action_resize_zoom),
    FILL(R.string.action_resize_fill);

    fun next(): PlayerResizeMode = when (this) {
        FIT -> ZOOM
        ZOOM -> FILL
        FILL -> FIT
    }
}

enum class AppTab(@param:StringRes val labelRes: Int) {
    CHANNELS(R.string.tab_channels),
    FAVORITES(R.string.tab_favorites),
    PLAYLIST(R.string.tab_playlist),
    ACCOUNT(R.string.tab_account),
}

enum class ChannelViewLayout {
    GRID,
    LIST,
}

enum class ChannelSortMode {
    NUMBER,
    NAME,
}

enum class PlaylistImportMode {
    REPLACE,
    APPEND,
}

enum class PlayerUserAgentMode(
    @param:StringRes val labelRes: Int,
    val headerValue: String?,
) {
    AUTO(R.string.agent_auto, null),
    EXOPLAYER(R.string.agent_exoplayer, "ExoPlayer2/2.37"),
    VLC(R.string.agent_vlc, "VLC/3.0.20 LibVLC/3.0.20"),
    BROWSER(
        R.string.agent_browser,
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    );

    fun next(): PlayerUserAgentMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class QualityPreset(
    @param:StringRes val labelRes: Int,
    @param:StringRes val descRes: Int,
    val maxWidth: Int,
    val maxHeight: Int,
    val maxBitrateBps: Int,
) {
    AUTO(
        R.string.quality_auto,
        R.string.quality_auto_desc,
        Int.MAX_VALUE,
        Int.MAX_VALUE,
        Int.MAX_VALUE,
    ),
    HD_1080(
        R.string.quality_1080,
        R.string.quality_preset_1080_desc,
        1920,
        1080,
        6_000_000,
    ),
    HD_720(
        R.string.quality_720,
        R.string.quality_preset_720_desc,
        1280,
        720,
        3_200_000,
    ),
    SD_480(
        R.string.quality_480,
        R.string.quality_preset_480_desc,
        854,
        480,
        1_500_000,
    ),
    LOW_360(
        R.string.quality_360,
        R.string.quality_preset_360_desc,
        640,
        360,
        800_000,
    ),
}

@Immutable
data class VideoQualityOption(
    val id: String,
    val label: String,
    val subLabel: String? = null,
    val height: Int = 0,
    val bitrateBps: Int = 0,
    val groupIndex: Int = -1,
    val trackIndex: Int = -1,
)

@Immutable
data class PlayerUiState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isEnded: Boolean = false,
    val isMuted: Boolean = false,
    val errorMessage: String? = null,
    val errorDetail: String? = null,
    val isRetryingFallback: Boolean = false,
    val activeUserAgentLabel: String? = null,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val pixelWidthHeightRatio: Float = 1f,
    val isLive: Boolean = true,
    val availableQualities: List<VideoQualityOption> = emptyList(),
    val selectedTrackQualityId: String? = null,
    val audioTrackInfo: String? = null,
) {
    val resolutionBadge: String?
        get() = when {
            videoHeight >= 1080 -> "1080p HD"
            videoHeight >= 720 -> "720p HD"
            videoHeight >= 480 -> "480p SD"
            videoHeight > 0 -> "${videoHeight}p"
            else -> null
        }
}
