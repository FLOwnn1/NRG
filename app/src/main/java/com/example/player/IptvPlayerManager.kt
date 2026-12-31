package com.example.player

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.hls.DefaultHlsExtractorFactory
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.hls.playlist.DefaultHlsPlaylistParserFactory
import androidx.media3.exoplayer.hls.playlist.HlsMediaPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsPlaylistParserFactory
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.BehindLiveWindowException
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultAllocator
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.ParsingLoadable
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import java.io.ByteArrayInputStream
import java.io.InputStream
import com.example.R
import com.example.data.model.IptvChannel
import com.example.data.model.PlayerUiState
import com.example.data.model.PlayerUserAgentMode
import com.example.data.model.QualityPreset
import com.example.data.model.VideoQualityOption
import com.example.util.DevicePerformance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Protocol
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

private data class UserAgentAttempt(
    val label: String,
    val userAgent: String,
)

@OptIn(UnstableApi::class)
class IptvPlayerManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val perf = DevicePerformance.profile(context)

    // Lazily initialize OkHttpClient so cold startup never blocks on SSL/thread-pool setup
    private val okHttpClient: OkHttpClient by lazy {
        val leanNet = perf.isUltraLowRam || perf.isTvMode
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectionPool(
                if (leanNet) ConnectionPool(6, 45, TimeUnit.SECONDS)
                else ConnectionPool(8, 45, TimeUnit.SECONDS)
            )
            .connectTimeout(if (leanNet) 8 else 10, TimeUnit.SECONDS)
            .readTimeout(if (leanNet) 14 else 18, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val baseHlsPlaylistParserFactory = DefaultHlsPlaylistParserFactory()

    // Converts ultra-tight LL-HLS manifests (EXT-X-PART / PRELOAD-HINT) into smooth standard
    // segment HLS centered inside the live window so streams never freeze on frame 1.
    private val sanitizingHlsPlaylistParserFactory = object : HlsPlaylistParserFactory {
        private fun makeSanitizingParser(
            delegate: ParsingLoadable.Parser<HlsPlaylist>,
        ): ParsingLoadable.Parser<HlsPlaylist> = ParsingLoadable.Parser { uri, inputStream ->
            val raw = inputStream.bufferedReader(Charsets.UTF_8).readText()
            val isLlHls = raw.contains("#EXT-X-PART:") || raw.contains("#EXT-X-PRELOAD-HINT:")
            if (!isLlHls) {
                return@Parser delegate.parse(uri, ByteArrayInputStream(raw.toByteArray(Charsets.UTF_8)))
            }
            val cleaned = run {
                val hasStart = raw.contains("#EXT-X-START:")
                var injectedStart = hasStart
                buildString(raw.length) {
                    raw.lineSequence().forEach { line ->
                        val trimmed = line.trim()
                        val skip = trimmed.startsWith("#EXT-X-PART:") ||
                            trimmed.startsWith("#EXT-X-PART-INF:") ||
                            trimmed.startsWith("#EXT-X-PRELOAD-HINT:") ||
                            trimmed.startsWith("#EXT-X-SERVER-CONTROL:") ||
                            trimmed.startsWith("#EXT-X-SKIP:") ||
                            trimmed.startsWith("#EXT-X-RENDITION-REPORT:")
                        if (!skip) {
                            if (trimmed.startsWith("#EXT-X-VERSION:")) {
                                append("#EXT-X-VERSION:7\n")
                            } else {
                                append(line).append('\n')
                                if (!injectedStart && trimmed.startsWith("#EXT-X-TARGETDURATION:")) {
                                    append("#EXT-X-START:TIME-OFFSET=-3.5\n")
                                    injectedStart = true
                                }
                            }
                        }
                    }
                }
            }
            val stream: InputStream = ByteArrayInputStream(cleaned.toByteArray(Charsets.UTF_8))
            delegate.parse(uri, stream)
        }

        override fun createPlaylistParser(): ParsingLoadable.Parser<HlsPlaylist> =
            makeSanitizingParser(baseHlsPlaylistParserFactory.createPlaylistParser())

        override fun createPlaylistParser(
            multivariantPlaylist: HlsMultivariantPlaylist,
            previousMediaPlaylist: HlsMediaPlaylist?,
        ): ParsingLoadable.Parser<HlsPlaylist> =
            makeSanitizingParser(
                baseHlsPlaylistParserFactory.createPlaylistParser(
                    multivariantPlaylist,
                    previousMediaPlaylist,
                )
            )
    }

    // Reuse extractor factory across channel switches to avoid per-zap allocations
    private val sharedHlsExtractorFactory = DefaultHlsExtractorFactory(
        DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES or
            DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS or
            DefaultTsPayloadReaderFactory.FLAG_ENABLE_HDMV_DTS_AUDIO_STREAMS,
        false,
    )

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    // Observed safely by Compose so PlayerView always detaches before ExoPlayer is released
    private val _playerFlow = MutableStateFlow<ExoPlayer?>(null)
    val playerFlow: StateFlow<ExoPlayer?> = _playerFlow.asStateFlow()

    private var _exoPlayer: ExoPlayer? = null
    private var currentChannel: IptvChannel? = null
    private var currentMode: PlayerUserAgentMode = PlayerUserAgentMode.AUTO
    private var currentPreset: QualityPreset = QualityPreset.AUTO
    private var isLowPowerMode: Boolean = false
    private var isInitializedLowPower: Boolean = false
    private var attemptQueue: List<UserAgentAttempt> = emptyList()
    private var currentAttemptIndex: Int = 0
    private var behindLiveRecoveries: Int = 0
    private var lastTracks: Tracks? = null
    private var lastAutoHdChannelId: String? = null
    private var lastForcedAudioChannelId: String? = null
    private var useSystemAudioFirst: Boolean = false
    private var didFallbackAudioForChannel: Boolean = false
    private var activeAudioDecoderName: String? = null
    private var activeAudioFormatLabel: String? = null
    private var pausedByBackground: Boolean = false
    private var softwareVolume: Float = 1f

    private fun refreshAudioInfo() {
        val label = when {
            activeAudioFormatLabel != null && activeAudioDecoderName != null ->
                "Səs: $activeAudioFormatLabel • $activeAudioDecoderName"
            activeAudioFormatLabel != null -> "Səs: $activeAudioFormatLabel"
            activeAudioDecoderName != null -> "Səs dekoderi: $activeAudioDecoderName"
            else -> null
        }
        if (label != null) {
            _uiState.update { it.copy(audioTrackInfo = label) }
        }
    }

    private fun formatAudioLabel(format: Format): String {
        val codec = when (val mime = format.sampleMimeType) {
            MimeTypes.AUDIO_AAC -> "AAC"
            MimeTypes.AUDIO_MPEG -> "MP3"
            MimeTypes.AUDIO_MPEG_L1, "audio/mpeg-l1" -> "MP1"
            MimeTypes.AUDIO_MPEG_L2, "audio/mpeg-l2" -> "MP2"
            MimeTypes.AUDIO_AC3 -> "AC-3"
            MimeTypes.AUDIO_E_AC3, MimeTypes.AUDIO_E_AC3_JOC -> "E-AC-3"
            MimeTypes.AUDIO_DTS, MimeTypes.AUDIO_DTS_HD, MimeTypes.AUDIO_DTS_EXPRESS -> "DTS"
            MimeTypes.AUDIO_TRUEHD -> "TrueHD"
            MimeTypes.AUDIO_OPUS -> "Opus"
            MimeTypes.AUDIO_FLAC -> "FLAC"
            MimeTypes.AUDIO_RAW -> "PCM"
            null -> "Naməlum"
            else -> mime.substringAfter('/').uppercase()
        }
        val rate = if (format.sampleRate > 0) "${format.sampleRate / 1000.0} kHz".replace(".0 kHz", " kHz") else null
        val ch = if (format.channelCount > 0) "${format.channelCount} kan" else null
        return listOfNotNull(codec, rate, ch).joinToString(" • ")
    }

    private fun fallbackToSystemAudioDecoder() {
        if (didFallbackAudioForChannel || useSystemAudioFirst) return
        val active = currentChannel ?: return
        didFallbackAudioForChannel = true
        useSystemAudioFirst = true
        runOnMain {
            val old = _exoPlayer
            _playerFlow.value = null
            _exoPlayer = null
            old?.let {
                runCatching {
                    it.removeAnalyticsListener(audioAnalyticsListener)
                    it.removeListener(playerListener)
                    it.stop()
                    it.release()
                }
            }
            val attempt = attemptQueue.getOrNull(currentAttemptIndex) ?: return@runOnMain
            startStream(active, attempt)
        }
    }

    private val audioAnalyticsListener = object : AnalyticsListener {
        override fun onAudioDecoderInitialized(
            eventTime: AnalyticsListener.EventTime,
            decoderName: String,
            initializedTimestampMs: Long,
            initializationDurationMs: Long,
        ) {
            activeAudioDecoderName = when {
                decoderName.contains("ffmpeg", ignoreCase = true) -> "FFmpeg"
                decoderName.isNotBlank() -> decoderName
                else -> "Sistem"
            }
            refreshAudioInfo()
        }

        override fun onAudioInputFormatChanged(
            eventTime: AnalyticsListener.EventTime,
            format: Format,
            decoderReuseEvaluation: DecoderReuseEvaluation?,
        ) {
            activeAudioFormatLabel = formatAudioLabel(format)
            refreshAudioInfo()
        }

        override fun onAudioCodecError(
            eventTime: AnalyticsListener.EventTime,
            audioCodecError: Exception,
        ) {
            _uiState.update { it.copy(audioTrackInfo = "Səs xətası: ${audioCodecError.javaClass.simpleName}") }
            fallbackToSystemAudioDecoder()
        }

        override fun onAudioSinkError(
            eventTime: AnalyticsListener.EventTime,
            audioSinkError: Exception,
        ) {
            _uiState.update { it.copy(audioTrackInfo = "Səs çıxışı xətası: ${audioSinkError.javaClass.simpleName}") }
            fallbackToSystemAudioDecoder()
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun ensurePlayer(): ExoPlayer {
        return _exoPlayer ?: buildPlayer().also {
            _exoPlayer = it
            _playerFlow.value = it
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            _uiState.update { state ->
                when (playbackState) {
                    Player.STATE_BUFFERING -> state.copy(
                        isBuffering = true,
                        isEnded = false,
                        errorMessage = null,
                        errorDetail = null,
                    )
                    Player.STATE_READY -> {
                        behindLiveRecoveries = 0
                        _exoPlayer?.let { player ->
                            runCatching {
                                player.volume = if (state.isMuted) 0f else softwareVolume
                            }
                        }
                        state.copy(
                            isBuffering = false,
                            isEnded = false,
                            isRetryingFallback = false,
                            errorMessage = null,
                            errorDetail = null,
                            isLive = _exoPlayer?.isCurrentMediaItemLive ?: true,
                        )
                    }
                    Player.STATE_ENDED -> state.copy(
                        isBuffering = false,
                        isEnded = true,
                        isRetryingFallback = false,
                    )
                    Player.STATE_IDLE -> state.copy(
                        isBuffering = false,
                    )
                    else -> state
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            val par = if (videoSize.pixelWidthHeightRatio.isFinite() && videoSize.pixelWidthHeightRatio > 0f) {
                videoSize.pixelWidthHeightRatio
            } else {
                1f
            }
            _uiState.update {
                it.copy(
                    videoWidth = videoSize.width,
                    videoHeight = videoSize.height,
                    pixelWidthHeightRatio = par,
                )
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            lastTracks = tracks
            val extracted = extractVideoQualities(tracks)
            _uiState.update { it.copy(availableQualities = extracted) }

            // Safety net for IPTV streams whose audio PID is untagged/non-standard (e.g. Muz TV, İdman TV):
            // if audio groups exist but none is selected, explicitly select the first available audio track.
            val audioGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO && it.length > 0 }
            val currentId = currentChannel?.id
            if (audioGroups.isNotEmpty()) {
                val hasSelectedAudio = audioGroups.any { group ->
                    (0 until group.length).any { group.isTrackSelected(it) }
                }
                if (!hasSelectedAudio && !_uiState.value.isMuted && lastForcedAudioChannelId != currentId) {
                    lastForcedAudioChannelId = currentId
                    val chosen = audioGroups.firstNotNullOfOrNull { group ->
                        val supportedIdx = (0 until group.length).firstOrNull { group.isTrackSupported(it) }
                        if (supportedIdx != null) group to supportedIdx else null
                    } ?: (audioGroups.first() to 0)
                    _exoPlayer?.let { player ->
                        runCatching {
                            player.trackSelectionParameters = player.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                                .addOverride(
                                    TrackSelectionOverride(chosen.first.mediaTrackGroup, listOf(chosen.second))
                                )
                                .build()
                        }
                    }
                } else if (activeAudioFormatLabel == null) {
                    val selectedFmt = audioGroups.firstNotNullOfOrNull { g ->
                        (0 until g.length).firstOrNull { g.isTrackSelected(it) }?.let { g.getTrackFormat(it) }
                    } ?: audioGroups.first().getTrackFormat(0)
                    activeAudioFormatLabel = formatAudioLabel(selectedFmt)
                    refreshAudioInfo()
                }
            } else if (_exoPlayer?.playbackState == Player.STATE_READY) {
                _uiState.update { it.copy(audioTrackInfo = "Səs: yayım daxilində səs izi tapılmadı") }
            }

            // Keep ABR fluid on high-bitrate 50fps streams (e.g. TRT 1's 8.1 Mbps 1080p50 / 11.5 Mbps 1440p50).
            // Only auto-pick a smooth <= 5.5 Mbps 720p/1080p ceiling without locking out ABR downgrade.
            val chId = currentChannel?.id
            val maxAutoBitrate = when {
                perf.isTvMode && (perf.isUltraLowRam || isLowPowerMode) -> 2_800_000
                perf.isTvMode -> 5_500_000
                perf.isUltraLowRam || isLowPowerMode -> 2_500_000
                else -> 5_800_000
            }
            val wantAutoUpgrade = !perf.isUltraLowRam &&
                !isLowPowerMode &&
                (currentPreset == QualityPreset.AUTO || currentPreset == QualityPreset.HD_1080)
            if (chId != null &&
                lastAutoHdChannelId != chId &&
                _uiState.value.selectedTrackQualityId == null &&
                wantAutoUpgrade
            ) {
                val smoothCandidates = extracted.filter {
                    it.height in 720..1080 && (it.bitrateBps <= 0 || it.bitrateBps <= maxAutoBitrate)
                }
                if (smoothCandidates.isNotEmpty()) {
                    val selectedHeight = tracks.groups
                        .asSequence()
                        .filter { it.type == C.TRACK_TYPE_VIDEO }
                        .flatMap { group ->
                            (0 until group.length)
                                .asSequence()
                                .filter { group.isTrackSelected(it) }
                                .map { group.getTrackFormat(it).height }
                        }
                        .firstOrNull { it > 0 } ?: 0

                    val bestTarget = smoothCandidates.maxByOrNull { it.height }
                    if (bestTarget != null && selectedHeight in 1 until bestTarget.height) {
                        lastAutoHdChannelId = chId
                        applyPresetToPlayer(
                            _exoPlayer ?: return,
                            if (bestTarget.height >= 1080) QualityPreset.HD_1080 else QualityPreset.HD_720,
                        )
                    }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            // 1. Recover seamlessly if live HLS window rolled past current segment
            if (isBehindLiveWindow(error) && behindLiveRecoveries < 3) {
                behindLiveRecoveries++
                runCatching {
                    _exoPlayer?.let { player ->
                        player.seekToDefaultPosition()
                        player.prepare()
                        player.playWhenReady = true
                    }
                }
                return
            }

            // 2. Automatically try next User-Agent profile in AUTO mode for IPTV servers
            // (skip retrying on HTTP 401/404/410 where changing User-Agent won't help)
            val channel = currentChannel
            val httpCause = error.cause as? HttpDataSource.InvalidResponseCodeException
            val isNonRetryableHttp = httpCause != null &&
                httpCause.responseCode in setOf(401, 404, 410)
            val canTryNextAgent = channel != null &&
                !isNonRetryableHttp &&
                currentAttemptIndex < attemptQueue.lastIndex &&
                error.errorCode != PlaybackException.ERROR_CODE_DECODER_INIT_FAILED &&
                error.errorCode != PlaybackException.ERROR_CODE_DECODING_FAILED

            if (canTryNextAgent && channel != null) {
                currentAttemptIndex++
                val nextAttempt = attemptQueue[currentAttemptIndex]
                _uiState.update {
                    it.copy(
                        isBuffering = true,
                        isRetryingFallback = true,
                        errorMessage = null,
                        errorDetail = null,
                        activeUserAgentLabel = nextAttempt.label,
                    )
                }
                startStream(channel, nextAttempt)
                return
            }

            // 3. Report precise Azerbaijani diagnostic error message
            val (headline, detail) = buildDiagnosticMessage(error)
            _uiState.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    isRetryingFallback = false,
                    errorMessage = headline,
                    errorDetail = detail,
                )
            }
        }
    }

    private fun buildPlayer(): ExoPlayer {
        // Prefer bundled Jellyfin FFmpeg audio decoder (libffmpegJNI.so) for ALL broadcast audio
        // codecs (AAC/HE-AAC/LATM/MP1/MP2/MP3/AC-3/E-AC-3/DTS/TrueHD) so buggy vendor MediaCodec
        // audio decoders on TV boxes & phones (e.g. Muz TV / İdman TV) never output silence.
        // Automatically falls back to system-first mode if FFmpeg throws an audio codec/sink error.
        // Hardware MediaCodec remains active for all video decoding (H.264/HEVC/VP9).
        val extMode = if (useSystemAudioFirst) {
            DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
        } else {
            DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
        }
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink {
                // Force universally compatible 16-bit PCM output and disable playback-param resampling
                // so HDMI TV boxes and older Android devices never output silent audio.
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(false)
                    .setEnableAudioTrackPlaybackParams(false)
                    .build()
            }
        }
            .setEnableDecoderFallback(true)
            .setMediaCodecSelector(MediaCodecSelector.DEFAULT)
            .setExtensionRendererMode(extMode)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .setAllowedCapturePolicy(C.ALLOW_CAPTURE_BY_ALL)
            .build()

        val isTvDevice = perf.isTvMode
        val allocator = DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE)

        val loadControl = when {
            perf.isTvMode && (perf.isUltraLowRam || isLowPowerMode) -> DefaultLoadControl.Builder()
                .setAllocator(allocator)
                .setBufferDurationsMs(
                    /* minBufferMs = */ 4_000,
                    /* maxBufferMs = */ 14_000,
                    /* bufferForPlaybackMs = */ 400,
                    /* bufferForPlaybackAfterRebufferMs = */ 1_500,
                )
                .setBackBuffer(0, false)
                .setTargetBufferBytes(10 * 1024 * 1024)
                .setPrioritizeTimeOverSizeThresholds(false)
                .build()
            perf.isUltraLowRam || isLowPowerMode -> DefaultLoadControl.Builder()
                .setAllocator(allocator)
                .setBufferDurationsMs(
                    /* minBufferMs = */ 4_000,
                    /* maxBufferMs = */ 14_000,
                    /* bufferForPlaybackMs = */ 500,
                    /* bufferForPlaybackAfterRebufferMs = */ 1_800,
                )
                .setBackBuffer(0, false)
                .setTargetBufferBytes(8 * 1024 * 1024)
                .setPrioritizeTimeOverSizeThresholds(false)
                .build()
            isTvDevice -> DefaultLoadControl.Builder()
                .setAllocator(allocator)
                .setBufferDurationsMs(
                    /* minBufferMs = */ 6_000,
                    /* maxBufferMs = */ 26_000,
                    /* bufferForPlaybackMs = */ 500,
                    /* bufferForPlaybackAfterRebufferMs = */ 1_800,
                )
                .setBackBuffer(0, false)
                .setTargetBufferBytes(20 * 1024 * 1024)
                .setPrioritizeTimeOverSizeThresholds(false)
                .build()
            else -> DefaultLoadControl.Builder()
                .setAllocator(allocator)
                .setBufferDurationsMs(
                    /* minBufferMs = */ 6_000,
                    /* maxBufferMs = */ 28_000,
                    /* bufferForPlaybackMs = */ 600,
                    /* bufferForPlaybackAfterRebufferMs = */ 2_000,
                )
                .setBackBuffer(0, false)
                .setTargetBufferBytes(28 * 1024 * 1024)
                .setPrioritizeTimeOverSizeThresholds(false)
                .build()
        }

        val trackSelector = DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                .setAllowAudioMixedMimeTypeAdaptiveness(true)
                .setAllowAudioMixedSampleRateAdaptiveness(true)
                .setAllowAudioMixedChannelCountAdaptiveness(true)
                .setExceedAudioConstraintsIfNecessary(true)
                .setAudioOffloadPreferences(
                    TrackSelectionParameters.AudioOffloadPreferences.Builder()
                        .setAudioOffloadMode(
                            TrackSelectionParameters.AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
                        )
                        .build()
                )
                .build()
        }

        return ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setVideoChangeFrameRateStrategy(C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF)
            .setLoadControl(loadControl)
            .build()
            .apply {
                addListener(playerListener)
                addAnalyticsListener(audioAnalyticsListener)
                applyPresetToPlayer(this, currentPreset)
                playWhenReady = true
            }
    }

    fun configureLowPowerMode(enabled: Boolean) {
        if (isInitializedLowPower && isLowPowerMode == enabled) return
        val firstInit = !isInitializedLowPower
        isInitializedLowPower = true
        isLowPowerMode = enabled
        if (firstInit) return

        // Safely detach PlayerView via playerFlow BEFORE releasing old player
        runOnMain {
            val active = currentChannel
            val wasPlaying = _exoPlayer?.isPlaying == true
            val oldPlayer = _exoPlayer
            _playerFlow.value = null
            _exoPlayer = null
            oldPlayer?.let {
                runCatching {
                    it.removeAnalyticsListener(audioAnalyticsListener)
                    it.removeListener(playerListener)
                    it.stop()
                    it.release()
                }
            }
            if (active != null && wasPlaying) {
                playChannel(active, currentMode)
            }
        }
    }

    fun applyQualityPreset(preset: QualityPreset) {
        currentPreset = preset
        lastAutoHdChannelId = null
        _uiState.update { it.copy(selectedTrackQualityId = null) }
        runOnMain {
            _exoPlayer?.let { runCatching { applyPresetToPlayer(it, preset) } }
        }
    }

    fun applyTrackQuality(option: VideoQualityOption, keepAutoLabel: Boolean = false) {
        runOnMain {
            val player = _exoPlayer ?: return@runOnMain
            val tracks = lastTracks ?: return@runOnMain
            val group = tracks.groups.getOrNull(option.groupIndex) ?: return@runOnMain
            if (option.trackIndex !in 0 until group.length) return@runOnMain

            runCatching {
                val override = TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex))
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                    .setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
                    .setMaxVideoBitrate(Int.MAX_VALUE)
                    .setMaxVideoFrameRate(Int.MAX_VALUE)
                    .addOverride(override)
                    .build()
                if (!keepAutoLabel) {
                    _uiState.update { it.copy(selectedTrackQualityId = option.id) }
                }
            }
        }
    }

    private fun applyPresetToPlayer(player: ExoPlayer, preset: QualityPreset) {
        val effectiveMaxW = when {
            preset != QualityPreset.AUTO -> preset.maxWidth
            perf.isTvMode && (perf.isUltraLowRam || isLowPowerMode) -> 1280
            perf.isTvMode -> 1920
            perf.isUltraLowRam || isLowPowerMode -> 1280
            else -> 1920
        }
        val effectiveMaxH = when {
            preset != QualityPreset.AUTO -> preset.maxHeight
            perf.isTvMode && (perf.isUltraLowRam || isLowPowerMode) -> 720
            perf.isTvMode -> 1080
            perf.isUltraLowRam || isLowPowerMode -> 720
            else -> 1080
        }
        val effectiveMaxBitrate = when {
            preset == QualityPreset.HD_1080 && perf.isTvMode -> 5_500_000
            preset != QualityPreset.AUTO -> preset.maxBitrateBps
            perf.isTvMode && (perf.isUltraLowRam || isLowPowerMode) -> 2_800_000
            perf.isTvMode -> 5_500_000
            perf.isUltraLowRam || isLowPowerMode -> 2_500_000
            else -> 5_800_000
        }
        val effectiveMaxFps = if (
            preset == QualityPreset.AUTO &&
            perf.isTvMode &&
            (perf.isUltraLowRam || isLowPowerMode)
        ) {
            30
        } else {
            Int.MAX_VALUE
        }
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
            .setMaxVideoSize(effectiveMaxW, effectiveMaxH)
            .setMaxVideoBitrate(effectiveMaxBitrate)
            .setMaxVideoFrameRate(effectiveMaxFps)
            .build()
    }

    private fun extractVideoQualities(tracks: Tracks): List<VideoQualityOption> {
        val seen = mutableSetOf<String>()
        val results = mutableListOf<VideoQualityOption>()
        tracks.groups.forEachIndexed { groupIdx, trackGroup ->
            if (trackGroup.type != C.TRACK_TYPE_VIDEO) return@forEachIndexed
            for (trackIdx in 0 until trackGroup.length) {
                if (!trackGroup.isTrackSupported(trackIdx)) continue
                val format = trackGroup.getTrackFormat(trackIdx)
                val height = format.height.takeIf { it > 0 } ?: continue
                val bitrate = format.bitrate.takeIf { it > 0 } ?: 0
                val key = "${height}_${bitrate / 100_000}"
                if (!seen.add(key)) continue
                val label = when {
                    height >= 1080 -> "${height}p Full HD"
                    height >= 720 -> "${height}p HD"
                    else -> "${height}p SD"
                }
                val sub = if (bitrate > 0) {
                    if (bitrate >= 1_000_000) {
                        String.format("%.1f Mbps", bitrate / 1_000_000f)
                    } else {
                        "${bitrate / 1000} kbps"
                    }
                } else null
                results.add(
                    VideoQualityOption(
                        id = "${groupIdx}_$trackIdx",
                        label = label,
                        subLabel = sub,
                        height = height,
                        bitrateBps = bitrate,
                        groupIndex = groupIdx,
                        trackIndex = trackIdx,
                    )
                )
            }
        }
        return results.sortedWith(
            compareByDescending<VideoQualityOption> { it.height }
                .thenByDescending { it.bitrateBps }
        )
    }

    fun playChannel(
        channel: IptvChannel,
        userAgentMode: PlayerUserAgentMode = currentMode,
    ) {
        currentChannel = channel
        currentMode = userAgentMode
        behindLiveRecoveries = 0
        attemptQueue = buildAttemptQueue(channel, userAgentMode)
        currentAttemptIndex = 0
        lastTracks = null
        lastAutoHdChannelId = null
        lastForcedAudioChannelId = null
        didFallbackAudioForChannel = false
        useSystemAudioFirst = false
        activeAudioDecoderName = null
        activeAudioFormatLabel = null

        val firstAttempt = attemptQueue.first()
        _uiState.update {
            it.copy(
                isBuffering = true,
                isEnded = false,
                isRetryingFallback = false,
                errorMessage = null,
                errorDetail = null,
                activeUserAgentLabel = firstAttempt.label,
                videoWidth = 0,
                videoHeight = 0,
                availableQualities = emptyList(),
                selectedTrackQualityId = null,
                audioTrackInfo = null,
            )
        }
        startStream(channel, firstAttempt)
    }

    private fun startStream(channel: IptvChannel, attempt: UserAgentAttempt) {
        runOnMain {
            runCatching {
                val player = ensurePlayer()
                val url = channel.streamUrl.trim()
                val isTrtOfficial = url.contains("medya.trt.com.tr", ignoreCase = true)
                val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient).apply {
                    setUserAgent(attempt.userAgent)
                    val headers = buildMap {
                        put("Accept", "*/*")
                        put("Connection", "keep-alive")
                        val customRef = channel.referrer?.takeIf { it.isNotBlank() }
                        if (customRef != null) {
                            put("Referer", customRef)
                        } else if (isTrtOfficial) {
                            put("Referer", "https://www.tabii.com/")
                            put("Origin", "https://www.tabii.com")
                        }
                    }
                    setDefaultRequestProperties(headers)
                }
                val isHls = url.contains(".m3u8", ignoreCase = true) ||
                    url.contains("m3u8", ignoreCase = true)

                val mediaItemBuilder = MediaItem.Builder()
                    .setUri(Uri.parse(url))
                // Skip live playback speed warping on low-RAM/TV boxes to avoid audio resampling CPU spikes
                if (!perf.isUltraLowRam && !perf.isTvMode && !isLowPowerMode) {
                    mediaItemBuilder.setLiveConfiguration(
                        MediaItem.LiveConfiguration.Builder()
                            .setMaxPlaybackSpeed(1.02f)
                            .setMinPlaybackSpeed(0.98f)
                            .build()
                    )
                }
                if (isHls) {
                    mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
                }
                val mediaItem = mediaItemBuilder.build()
                val errorPolicy = object : DefaultLoadErrorHandlingPolicy(3) {
                    override fun getRetryDelayMsFor(
                        loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo,
                    ): Long {
                        val http = loadErrorInfo.exception as? HttpDataSource.InvalidResponseCodeException
                        if (http != null && http.responseCode in setOf(401, 403, 404, 410)) {
                            return C.TIME_UNSET
                        }
                        return super.getRetryDelayMsFor(loadErrorInfo)
                    }
                }

                val mediaSource = if (isHls) {
                    // Disable chunkless preparation so Flussonic MPEG-TS HLS manifests that omit or
                    // mislabel CODECS (e.g. Muz TV, İdman TV) always inspect the first .ts PMT and
                    // discover the real audio track instead of playing silent video.
                    HlsMediaSource.Factory(dataSourceFactory)
                        .setExtractorFactory(sharedHlsExtractorFactory)
                        .setPlaylistParserFactory(sanitizingHlsPlaylistParserFactory)
                        .setAllowChunklessPreparation(false)
                        .setLoadErrorHandlingPolicy(errorPolicy)
                        .createMediaSource(mediaItem)
                } else {
                    DefaultMediaSourceFactory(dataSourceFactory)
                        .setLoadErrorHandlingPolicy(errorPolicy)
                        .createMediaSource(mediaItem)
                }

                // Avoid synchronous player.stop() on zap so hardware MediaCodec decoder can transition
                // without a 1–1.5s teardown/re-init stall on TV boxes.
                player.setMediaSource(mediaSource, true)
                player.prepare()
                player.playWhenReady = true
                player.volume = if (_uiState.value.isMuted) 0f else softwareVolume
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        isRetryingFallback = false,
                        errorMessage = context.getString(R.string.error_playback),
                        errorDetail = err.javaClass.simpleName,
                    )
                }
            }
        }
    }

    private fun buildAttemptQueue(
        channel: IptvChannel,
        mode: PlayerUserAgentMode,
    ): List<UserAgentAttempt> {
        if (mode != PlayerUserAgentMode.AUTO && mode.headerValue != null) {
            return listOf(
                UserAgentAttempt(
                    label = context.getString(mode.labelRes),
                    userAgent = mode.headerValue,
                )
            )
        }

        val ordered = mutableListOf<UserAgentAttempt>()
        val seen = mutableSetOf<String>()
        fun addIfNew(label: String, ua: String) {
            val clean = ua.trim()
            if (clean.isNotEmpty() && seen.add(clean)) {
                ordered.add(UserAgentAttempt(label, clean))
            }
        }

        channel.userAgent?.takeIf { it.isNotBlank() }?.let { addIfNew("M3U", it) }
        if (channel.streamUrl.contains("medya.trt.com.tr", ignoreCase = true)) {
            addIfNew("Brauzer", PlayerUserAgentMode.BROWSER.headerValue!!)
            addIfNew("ExoPlayer", PlayerUserAgentMode.EXOPLAYER.headerValue!!)
            addIfNew("VLC", PlayerUserAgentMode.VLC.headerValue!!)
        } else {
            addIfNew("VLC", PlayerUserAgentMode.VLC.headerValue!!)
            addIfNew("ExoPlayer", PlayerUserAgentMode.EXOPLAYER.headerValue!!)
            addIfNew("Brauzer", PlayerUserAgentMode.BROWSER.headerValue!!)
        }
        return ordered
    }

    private fun isBehindLiveWindow(error: PlaybackException): Boolean {
        var cause: Throwable? = error
        while (cause != null) {
            if (cause is BehindLiveWindowException) return true
            cause = cause.cause
        }
        return false
    }

    private fun buildDiagnosticMessage(error: PlaybackException): Pair<String, String> {
        val cause = error.cause
        return when {
            cause is HttpDataSource.InvalidResponseCodeException -> {
                val code = cause.responseCode
                val host = currentChannel?.streamUrl?.substringAfter("://")?.substringBefore('/').orEmpty()
                val msg = when {
                    code == 403 && host.contains("medya.trt.com.tr", ignoreCase = true) ->
                        context.getString(R.string.error_trt_geo_blocked)
                    code == 401 -> context.getString(R.string.error_http_401)
                    code == 403 -> context.getString(R.string.error_http_403)
                    code == 404 -> context.getString(R.string.error_http_404)
                    else -> context.getString(R.string.error_http_server, code)
                }
                msg to "HTTP $code • $host"
            }
            cause is SocketTimeoutException || error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> {
                context.getString(R.string.error_timeout) to "TIMEOUT"
            }
            cause is UnknownHostException || error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED -> {
                context.getString(R.string.error_network) to "NETWORK"
            }
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ||
                error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED -> {
                context.getString(R.string.error_hls_parse) to error.errorCodeName
            }
            error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED -> {
                context.getString(R.string.error_codec) to error.errorCodeName
            }
            else -> {
                context.getString(R.string.error_playback) to error.errorCodeName
            }
        }
    }

    fun retry() {
        val ch = currentChannel ?: return
        playChannel(ch, currentMode)
    }

    fun togglePlayPause() {
        runOnMain {
            val player = _exoPlayer ?: return@runOnMain
            runCatching {
                if (player.isPlaying) {
                    player.pause()
                } else {
                    if (player.playbackState == Player.STATE_IDLE || _uiState.value.errorMessage != null) {
                        retry()
                    } else {
                        player.play()
                    }
                }
            }
        }
    }

    fun pause() {
        runOnMain { runCatching { _exoPlayer?.pause() } }
    }

    fun resume() {
        runOnMain {
            runCatching {
                _exoPlayer?.let { player ->
                    if (currentChannel != null && _uiState.value.errorMessage == null) {
                        player.play()
                    }
                }
            }
        }
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMuted
        val targetVol = if (nextMuted) {
            0f
        } else {
            if (softwareVolume <= 0f) softwareVolume = 0.5f
            softwareVolume
        }
        runOnMain {
            runCatching { _exoPlayer?.volume = targetVol }
        }
        _uiState.update { it.copy(isMuted = nextMuted) }
    }

    fun ensureUnmuted() {
        if (!_uiState.value.isMuted) return
        if (softwareVolume <= 0f) softwareVolume = 0.1f
        val targetVol = softwareVolume
        runOnMain {
            runCatching { _exoPlayer?.volume = targetVol }
        }
        _uiState.update { it.copy(isMuted = false) }
    }

    /**
     * Software volume fallback (0..100%) used on Android TV boxes with fixed/HDMI audio volume.
     */
    fun adjustSoftwareVolume(stepPercent: Int): Int {
        val next = (softwareVolume + stepPercent / 100f).coerceIn(0f, 1f)
        softwareVolume = Math.round(next * 20f) / 20f
        val isNowMuted = softwareVolume <= 0f
        runOnMain {
            runCatching { _exoPlayer?.volume = softwareVolume }
        }
        _uiState.update { it.copy(isMuted = isNowMuted) }
        return (softwareVolume * 100f).toInt().coerceIn(0, 100)
    }

    fun stopAndClear() {
        currentChannel = null
        attemptQueue = emptyList()
        currentAttemptIndex = 0
        lastTracks = null
        runOnMain {
            runCatching {
                _exoPlayer?.stop()
                _exoPlayer?.clearMediaItems()
            }
        }
        _uiState.value = PlayerUiState(isMuted = _uiState.value.isMuted)
    }

    fun suspendPlaybackForBackground() {
        val active = currentChannel ?: return
        if (_exoPlayer == null) return
        pausedByBackground = true
        if (perf.isUltraLowRam || perf.isTvMode || isLowPowerMode) {
            // Fully release hardware codec & stream buffers on 1 GB RAM boxes while backgrounded
            runOnMain {
                val old = _exoPlayer
                _playerFlow.value = null
                _exoPlayer = null
                old?.let {
                    runCatching {
                        it.removeAnalyticsListener(audioAnalyticsListener)
                        it.removeListener(playerListener)
                        it.stop()
                        it.release()
                    }
                }
            }
        } else {
            pause()
        }
        currentChannel = active
    }

    fun resumeFromBackground() {
        if (!pausedByBackground) return
        pausedByBackground = false
        val active = currentChannel ?: return
        if (_exoPlayer == null) {
            playChannel(active, currentMode)
        } else {
            resume()
        }
    }

    fun trimBuffersOnMemoryPressure() {
        runOnMain {
            if (_exoPlayer != null && currentChannel != null && _exoPlayer?.isPlaying == false) {
                runCatching { _exoPlayer?.stop() }
            }
        }
    }

    fun release() {
        val oldPlayer = _exoPlayer
        _playerFlow.value = null
        _exoPlayer = null
        oldPlayer?.let {
            runCatching {
                it.removeAnalyticsListener(audioAnalyticsListener)
                it.removeListener(playerListener)
                it.stop()
                it.release()
            }
        }
    }
}
