package com.example.ui.components

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.IptvChannel
import com.example.data.model.PlayerResizeMode
import com.example.data.model.PlayerUiState
import com.example.data.model.PlayerUserAgentMode
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LocalIsTvTheme
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerPanel(
    channel: IptvChannel,
    exoPlayer: ExoPlayer?,
    playerState: PlayerUiState,
    resizeMode: PlayerResizeMode,
    userAgentMode: PlayerUserAgentMode,
    activeQualityLabel: String,
    isFullscreen: Boolean,
    isLandscapeForced: Boolean,
    isInPipMode: Boolean,
    isFavorite: Boolean,
    onTogglePlayPause: () -> Unit,
    onToggleMute: () -> Unit,
    onPreviousChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onCycleResizeMode: () -> Unit,
    onCycleUserAgentMode: () -> Unit,
    onOpenQualityDialog: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleRotate: () -> Unit,
    onEnterPip: () -> Unit,
    onRetry: () -> Unit,
    onToggleFavorite: () -> Unit,
    onClose: () -> Unit,
    tvOsdVolumePercent: Int? = null,
    tvOsdVolumeTick: Int = 0,
    tvOsdChannelTick: Int = 0,
    isTvDevice: Boolean = false,
    overscanLeftPercent: Int = 0,
    overscanRightPercent: Int = 0,
    overscanTopPercent: Int = 0,
    overscanBottomPercent: Int = 0,
    onOpenChannelList: (() -> Unit)? = null,
    controlsRevealTick: Int = 0,
    onControlsVisibleChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val lowPower = LocalLowPowerMode.current
    val isTv = LocalIsTvTheme.current || isTvDevice
    val colors = MaterialTheme.colorScheme

    var controlsVisible by remember { mutableStateOf(!(isTv && isFullscreen)) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var showVolumeOsd by remember { mutableStateOf(false) }
    var showChannelOsd by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    val playPauseFocusRequester = remember { FocusRequester() }

    // On TV fullscreen, don't trap D-pad (volume ←→ / channel ↑↓) behind controls while buffering.
    val effectiveControlsVisible = if (isTv && isFullscreen) {
        controlsVisible || playerState.errorMessage != null
    } else {
        controlsVisible || !playerState.isPlaying || playerState.errorMessage != null
    }

    LaunchedEffect(effectiveControlsVisible) {
        onControlsVisibleChanged(effectiveControlsVisible)
    }

    // Remote OK press in fullscreen when controls were hidden brings buttons back & focuses Play/Pause
    LaunchedEffect(controlsRevealTick) {
        if (controlsRevealTick > 0) {
            controlsVisible = true
            interactionTick++
            delay(40)
            runCatching { playPauseFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(tvOsdVolumeTick) {
        if (tvOsdVolumeTick > 0) {
            showVolumeOsd = true
            delay(1800)
            showVolumeOsd = false
        }
    }

    LaunchedEffect(tvOsdChannelTick) {
        if (tvOsdChannelTick > 0) {
            showChannelOsd = true
            delay(2400)
            showChannelOsd = false
        }
    }

    LaunchedEffect(channel.id, resizeMode, isFullscreen, isTv) {
        zoomScale = 1f
        panOffset = Offset.Zero
        controlsVisible = !(isTv && isFullscreen)
        interactionTick++
    }

    // Auto-hide controls after 3.5s on TV (4s on mobile) while actively playing to reduce overlay GPU load
    LaunchedEffect(controlsVisible, interactionTick, playerState.isPlaying, playerState.errorMessage, isTv) {
        if (controlsVisible && playerState.isPlaying && playerState.errorMessage == null && !isInPipMode) {
            delay(if (isTv) 3500 else 4000)
            controlsVisible = false
        }
    }

    val media3ResizeMode = when (resizeMode) {
        PlayerResizeMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        PlayerResizeMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        PlayerResizeMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    }

    val favIcon = if (isTv) {
        if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline
    } else {
        if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
    }
    val favTint = when {
        isFavorite && isTv -> colors.secondary
        isFavorite -> LiveCrimson
        else -> colors.onBackground
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(isInPipMode) {
                if (isInPipMode) return@pointerInput
                detectTapGestures(
                    onTap = {
                        controlsVisible = !controlsVisible
                        interactionTick++
                    },
                    onDoubleTap = {
                        if (zoomScale > 1.05f) {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        } else {
                            onToggleFullscreen()
                        }
                        interactionTick++
                    },
                )
            }
            .pointerInput(isInPipMode, isFullscreen, isTv) {
                if (isInPipMode || !isFullscreen || isTv) return@pointerInput
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (zoomScale * zoom).coerceIn(1f, 2.5f)
                    zoomScale = newScale
                    panOffset = if (newScale > 1.02f) {
                        Offset(
                            x = (panOffset.x + pan.x).coerceIn(-380f, 380f),
                            y = (panOffset.y + pan.y).coerceIn(-240f, 240f),
                        )
                    } else {
                        Offset.Zero
                    }
                    interactionTick++
                }
            },
    ) {
        // Hardware SurfaceView overlays ignore Compose inset padding on many CRT/SRT TV boxes.
        // Switch automatically to TextureView whenever per-TV overscan is active on either axis
        // so video shrinks cleanly and permanently inside the black safe frame.
        val hasOverscan = overscanLeftPercent > 0 || overscanRightPercent > 0 ||
            overscanTopPercent > 0 || overscanBottomPercent > 0
        val useSurfaceView = (isTv || isFullscreen) && !hasOverscan
        val safePar = if (playerState.pixelWidthHeightRatio.isFinite() && playerState.pixelWidthHeightRatio > 0f) {
            playerState.pixelWidthHeightRatio
        } else {
            1f
        }
        val trueAspectRatio = if (playerState.videoWidth > 0 && playerState.videoHeight > 0) {
            (playerState.videoWidth.toFloat() * safePar) / playerState.videoHeight.toFloat()
        } else {
            0f
        }
        val layoutSignature = "${channel.id}|${playerState.videoWidth}|${playerState.videoHeight}|$safePar|$media3ResizeMode|$isFullscreen|$useSurfaceView|$overscanLeftPercent|$overscanRightPercent|$overscanTopPercent|$overscanBottomPercent"
        val videoModifier = if (zoomScale > 1.01f) {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                }
        } else {
            Modifier.fillMaxSize()
        }
        key(useSurfaceView) {
            AndroidView(
                factory = { ctx ->
                    val layoutRes = if (useSurfaceView) R.layout.iptv_player_view_tv else R.layout.iptv_player_view
                    (LayoutInflater.from(ctx).inflate(layoutRes, null, false) as PlayerView).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        player = exoPlayer
                        this.resizeMode = media3ResizeMode
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                    if (view.resizeMode != media3ResizeMode) {
                        view.resizeMode = media3ResizeMode
                    }
                    if (view.tag != layoutSignature) {
                        view.tag = layoutSignature
                        val contentFrame = view.findViewById<View>(androidx.media3.ui.R.id.exo_content_frame)
                        if (contentFrame is AspectRatioFrameLayout) {
                            contentFrame.setResizeMode(media3ResizeMode)
                            when (media3ResizeMode) {
                                AspectRatioFrameLayout.RESIZE_MODE_FILL,
                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> {
                                    if (media3ResizeMode == AspectRatioFrameLayout.RESIZE_MODE_FILL) {
                                        contentFrame.setAspectRatio(0f)
                                    } else if (trueAspectRatio.isFinite() && trueAspectRatio in 0.5f..3.0f) {
                                        contentFrame.setAspectRatio(trueAspectRatio)
                                    }
                                }
                                else -> {
                                    if (trueAspectRatio.isFinite() && trueAspectRatio in 0.5f..3.0f) {
                                        contentFrame.setAspectRatio(trueAspectRatio)
                                    } else {
                                        contentFrame.setAspectRatio(0f)
                                    }
                                }
                            }
                            contentFrame.requestLayout()
                        }
                        view.videoSurfaceView?.let { surface ->
                            val lp = surface.layoutParams
                            if (lp != null && (lp.width != ViewGroup.LayoutParams.MATCH_PARENT || lp.height != ViewGroup.LayoutParams.MATCH_PARENT)) {
                                lp.width = ViewGroup.LayoutParams.MATCH_PARENT
                                lp.height = ViewGroup.LayoutParams.MATCH_PARENT
                                surface.layoutParams = lp
                            }
                            surface.requestLayout()
                        }
                        view.requestLayout()
                        view.post { view.requestLayout() }
                    }
                },
                modifier = videoModifier,
            )
        }

        // Clean transition curtain: hide previous channel's frozen frame immediately while the
        // new channel connects so users never see a 1–2s stale picture freeze during zap.
        val isWaitingFirstFrame = playerState.videoWidth == 0 &&
            playerState.isBuffering &&
            playerState.errorMessage == null
        if (isWaitingFirstFrame) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            )
        }

        // Buffering / Connecting Indicator — spinner is locked to the EXACT Alignment.Center
        // position of the 62.dp Play/Pause button so there is zero jump or overlap.
        val isShowingLoader = playerState.isBuffering && playerState.errorMessage == null
        if (isShowingLoader && (!effectiveControlsVisible || isInPipMode)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isWaitingFirstFrame) Color.Transparent else Color.Black.copy(alpha = 0.25f)
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = colors.primary,
                        trackColor = Color.White.copy(alpha = 0.22f),
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
        }

        // Error Overlay with exact diagnostic detail & D-pad focusable retry / agent buttons
        if (playerState.errorMessage != null && !isInPipMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.86f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = playerState.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    playerState.errorDetail?.let { detail ->
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        var retryFocused by remember { mutableStateOf(false) }
                        Button(
                            onClick = {
                                interactionTick++
                                onRetry()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primaryContainer),
                            border = if (retryFocused) BorderStroke(2.5.dp, colors.primary) else null,
                            modifier = Modifier
                                .height(48.dp)
                                .onFocusChanged { retryFocused = it.isFocused }
                                .testTag("player_retry_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.action_retry))
                        }

                        var agentFocused by remember { mutableStateOf(false) }
                        Surface(
                            onClick = {
                                interactionTick++
                                onCycleUserAgentMode()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (agentFocused) colors.surfaceContainerHighest else Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(
                                width = if (agentFocused) 2.5.dp else 1.dp,
                                color = if (agentFocused) colors.primary else Color.White.copy(alpha = 0.2f),
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .onFocusChanged { agentFocused = it.isFocused }
                                .testTag("player_agent_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(userAgentMode.labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom Broadcast Controls Overlay (hidden completely in PiP mode!)
        if (!isInPipMode) {
            AnimatedVisibility(
                visible = effectiveControlsVisible,
                enter = if (lowPower) EnterTransition.None else fadeIn(),
                exit = if (lowPower) ExitTransition.None else fadeOut(),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (lowPower) {
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.72f),
                                        Color.Black.copy(alpha = 0.12f),
                                        Color.Black.copy(alpha = 0.80f),
                                    )
                                )
                            } else {
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.78f),
                                        Color.Black.copy(alpha = 0.16f),
                                        Color.Black.copy(alpha = 0.85f),
                                    )
                                )
                            }
                        )
                        .then(
                            if (isFullscreen) Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                            else Modifier
                        ),
                ) {
                    // Top Control Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ChannelLogo(
                            name = channel.name,
                            logoUrl = channel.logoUrl,
                            cornerRadius = 8.dp,
                            padding = 3.dp,
                            monogramOnly = lowPower,
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(34.dp),
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LiveBadge(compact = true)
                                playerState.resolutionBadge?.let { badge ->
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.primary,
                                    )
                                }
                            }
                        }

                        PlayerFocusableIconButton(
                            icon = favIcon,
                            contentDescription = stringResource(
                                if (isFavorite) R.string.action_favorite_remove else R.string.action_favorite_add
                            ),
                            tint = favTint,
                            onClick = {
                                interactionTick++
                                onToggleFavorite()
                            },
                            tag = "player_favorite_button",
                        )

                        // Hide PiP on TV Box (unstable on 1 GB RAM TV boxes)
                        if (!isTv) {
                            PlayerFocusableIconButton(
                                icon = Icons.Filled.PictureInPictureAlt,
                                contentDescription = stringResource(R.string.action_pip),
                                tint = colors.onBackground,
                                onClick = {
                                    interactionTick++
                                    onEnterPip()
                                },
                                tag = "player_pip_button",
                            )
                        }

                        PlayerFocusableIconButton(
                            icon = if (isFullscreen) {
                                if (isTv) Icons.Filled.CloseFullscreen else Icons.Filled.FullscreenExit
                            } else {
                                Icons.Filled.Close
                            },
                            contentDescription = stringResource(
                                if (isFullscreen) R.string.action_exit_fullscreen else R.string.action_close
                            ),
                            tint = colors.onBackground,
                            onClick = {
                                if (isFullscreen) onToggleFullscreen() else onClose()
                            },
                            tag = "player_close_button",
                        )
                    }

                    // Center Playback Controls (with glowing D-pad focus rings!)
                    if (playerState.errorMessage == null) {
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            var prevFocused by remember { mutableStateOf(false) }
                            Surface(
                                onClick = {
                                    interactionTick++
                                    onPreviousChannel()
                                },
                                shape = CircleShape,
                                color = if (prevFocused) colors.surfaceContainerHighest else Color.Black.copy(alpha = 0.56f),
                                border = BorderStroke(
                                    width = if (prevFocused) 3.dp else 1.dp,
                                    color = if (prevFocused) colors.primary else Color.White.copy(alpha = 0.25f),
                                ),
                                modifier = Modifier
                                    .size(50.dp)
                                    .onFocusChanged { prevFocused = it.isFocused }
                                    .testTag("player_prev_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipPrevious,
                                        contentDescription = stringResource(R.string.action_previous_channel),
                                        tint = colors.onBackground,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }

                            var playFocused by remember { mutableStateOf(false) }
                            Surface(
                                onClick = {
                                    interactionTick++
                                    onTogglePlayPause()
                                },
                                shape = CircleShape,
                                color = if (playFocused) colors.primary else colors.primaryContainer.copy(alpha = 0.92f),
                                border = BorderStroke(
                                    width = if (playFocused) 3.5.dp else 1.5.dp,
                                    color = if (playFocused) Color.White else colors.primary.copy(alpha = 0.65f),
                                ),
                                modifier = Modifier
                                    .size(62.dp)
                                    .focusRequester(playPauseFocusRequester)
                                    .onFocusChanged { playFocused = it.isFocused }
                                    .testTag("player_play_pause_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isShowingLoader) {
                                        CircularProgressIndicator(
                                            color = if (playFocused) colors.onPrimary else Color.White,
                                            trackColor = Color.White.copy(alpha = 0.25f),
                                            strokeWidth = 3.dp,
                                            modifier = Modifier.size(34.dp),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = stringResource(
                                                if (playerState.isPlaying) R.string.action_pause else R.string.action_play
                                            ),
                                            tint = if (playFocused) colors.onPrimary else Color.White,
                                            modifier = Modifier.size(34.dp),
                                        )
                                    }
                                }
                            }

                            var nextFocused by remember { mutableStateOf(false) }
                            Surface(
                                onClick = {
                                    interactionTick++
                                    onNextChannel()
                                },
                                shape = CircleShape,
                                color = if (nextFocused) colors.surfaceContainerHighest else Color.Black.copy(alpha = 0.56f),
                                border = BorderStroke(
                                    width = if (nextFocused) 3.dp else 1.dp,
                                    color = if (nextFocused) colors.primary else Color.White.copy(alpha = 0.25f),
                                ),
                                modifier = Modifier
                                    .size(50.dp)
                                    .onFocusChanged { nextFocused = it.isFocused }
                                    .testTag("player_next_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipNext,
                                        contentDescription = stringResource(R.string.action_next_channel),
                                        tint = colors.onBackground,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Control Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        PlayerFocusableIconButton(
                            icon = if (playerState.isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = stringResource(
                                if (playerState.isMuted) R.string.action_unmute else R.string.action_mute
                            ),
                            tint = colors.onBackground,
                            onClick = {
                                interactionTick++
                                onToggleMute()
                            },
                            tag = "player_mute_button",
                        )

                        PlayerFocusableIconButton(
                            icon = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            tint = colors.onBackground,
                            onClick = {
                                interactionTick++
                                onRetry()
                            },
                            tag = "player_refresh_button",
                        )

                        if (zoomScale > 1.05f) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.primaryContainer.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                                    .clickable {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                        interactionTick++
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ZoomOutMap,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "${String.format("%.1f", zoomScale)}×",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (isFullscreen && onOpenChannelList != null) {
                            PlayerFocusableChip(
                                icon = if (isTv) Icons.AutoMirrored.Filled.FormatListBulleted else Icons.Filled.Menu,
                                label = stringResource(R.string.action_channel_list),
                                onClick = {
                                    interactionTick++
                                    onOpenChannelList()
                                },
                                tag = "player_channel_list_button",
                            )
                        }

                        PlayerFocusableChip(
                            icon = if (isTv) Icons.Filled.Hd else Icons.Filled.HighQuality,
                            label = activeQualityLabel,
                            onClick = {
                                interactionTick++
                                onOpenQualityDialog()
                            },
                            tag = "player_quality_button",
                        )

                        PlayerFocusableChip(
                            icon = Icons.Filled.AspectRatio,
                            label = stringResource(resizeMode.labelRes),
                            onClick = {
                                interactionTick++
                                onCycleResizeMode()
                            },
                            tag = "player_resize_button",
                        )

                        // Hide Rotate button on TV Box (TV is permanently landscape)
                        if (!isTv) {
                            PlayerFocusableIconButton(
                                icon = Icons.Filled.ScreenRotation,
                                contentDescription = stringResource(R.string.action_rotate),
                                tint = if (isLandscapeForced) colors.primary else colors.onBackground,
                                onClick = {
                                    interactionTick++
                                    onToggleRotate()
                                },
                                tag = "player_rotate_button",
                            )
                        }

                        PlayerFocusableIconButton(
                            icon = if (isFullscreen) {
                                if (isTv) Icons.Filled.CloseFullscreen else Icons.Filled.FullscreenExit
                            } else {
                                if (isTv) Icons.Filled.OpenInFull else Icons.Filled.Fullscreen
                            },
                            contentDescription = stringResource(
                                if (isFullscreen) R.string.action_exit_fullscreen else R.string.action_fullscreen
                            ),
                            tint = colors.onBackground,
                            onClick = {
                                interactionTick++
                                onToggleFullscreen()
                            },
                            tag = "player_fullscreen_button",
                        )
                    }
                }
            }

            // Crisp buffering status pill anchored cleanly below the centered Play/Pause / spinner slot
            if (isShowingLoader) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isFullscreen && effectiveControlsVisible) {
                                Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                            } else {
                                Modifier
                            }
                        ),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.68f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(y = 52.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    if (playerState.isRetryingFallback) {
                                        R.string.status_retrying_fallback
                                    } else {
                                        R.string.status_buffering
                                    }
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onBackground,
                            )
                            playerState.activeUserAgentLabel?.takeIf { playerState.isRetryingFallback }?.let { uaLabel ->
                                Text(
                                    text = uaLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.primary,
                                )
                            }
                        }
                    }
                }
            }

            // TV Remote Volume OSD (right-center pill)
            AnimatedVisibility(
                visible = showVolumeOsd && tvOsdVolumePercent != null,
                enter = if (lowPower) EnterTransition.None else fadeIn(),
                exit = if (lowPower) ExitTransition.None else fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp),
            ) {
                val pct = tvOsdVolumePercent ?: 0
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceContainerLow.copy(alpha = 0.94f),
                    border = BorderStroke(1.5.dp, colors.primary.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("tv_volume_osd"),
                ) {
                    Column(
                        modifier = Modifier
                            .width(146.dp)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (pct == 0 || playerState.isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        LinearProgressIndicator(
                            progress = { (pct / 100f).coerceIn(0f, 1f) },
                            color = colors.primary,
                            trackColor = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                        Text(
                            text = if (pct == 0 || playerState.isMuted) {
                                stringResource(R.string.osd_muted)
                            } else {
                                stringResource(R.string.osd_volume, pct)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onBackground,
                        )
                    }
                }
            }

            // TV Remote Channel Switch OSD (top-start banner)
            AnimatedVisibility(
                visible = showChannelOsd && !effectiveControlsVisible,
                enter = if (lowPower) EnterTransition.None else fadeIn(),
                exit = if (lowPower) ExitTransition.None else fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .then(
                        if (isFullscreen) Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        else Modifier
                    )
                    .padding(14.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceContainerLow.copy(alpha = 0.94f),
                    border = BorderStroke(1.5.dp, colors.primary.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("tv_channel_osd"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ChannelLogo(
                            name = channel.name,
                            logoUrl = channel.logoUrl,
                            cornerRadius = 8.dp,
                            padding = 3.dp,
                            monogramOnly = lowPower,
                            modifier = Modifier.size(38.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "#${channel.number.toString().padStart(2, '0')} • ${channel.name}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LiveBadge(compact = true)
                                if (isTv) {
                                    Text(
                                        text = stringResource(R.string.tv_fullscreen_hint),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerFocusableIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    tag: String,
) {
    val colors = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (focused) colors.surfaceContainerHighest else Color.Transparent,
        border = if (focused) BorderStroke(2.5.dp, colors.primary) else null,
        modifier = Modifier
            .size(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (focused) colors.primary else tint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun PlayerFocusableChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String,
) {
    val colors = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (focused) colors.primaryContainer else Color.Black.copy(alpha = 0.56f),
        border = BorderStroke(
            width = if (focused) 2.5.dp else 1.dp,
            color = if (focused) colors.primary else Color.White.copy(alpha = 0.22f),
        ),
        modifier = Modifier
            .height(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (focused) Color.White else colors.primary,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (focused) Color.White else colors.onBackground,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun QuickScreenControlBar(
    resizeMode: PlayerResizeMode,
    isLandscapeForced: Boolean,
    onFullscreen: () -> Unit,
    onRotate: () -> Unit,
    onPip: () -> Unit,
    onCycleResize: () -> Unit,
    isTvMode: Boolean = false,
    onOpenQualityDialog: (() -> Unit)? = null,
    onOpenChannelList: (() -> Unit)? = null,
    activeQualityLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val isTv = LocalIsTvTheme.current || isTvMode
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isTv) {
            // TV Box control dock: only working, high-visibility remote-friendly buttons
            QuickControlButton(
                icon = Icons.Filled.OpenInFull,
                label = stringResource(R.string.action_fullscreen),
                highlighted = true,
                onClick = onFullscreen,
                tag = "quick_fullscreen_button",
                modifier = Modifier.weight(1f),
            )
            if (onOpenChannelList != null) {
                QuickControlButton(
                    icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                    label = stringResource(R.string.action_channel_list),
                    highlighted = false,
                    onClick = onOpenChannelList,
                    tag = "quick_channel_list_button",
                    modifier = Modifier.weight(1f),
                )
            }
            if (onOpenQualityDialog != null) {
                QuickControlButton(
                    icon = Icons.Filled.Hd,
                    label = activeQualityLabel ?: stringResource(R.string.action_quality),
                    highlighted = false,
                    onClick = onOpenQualityDialog,
                    tag = "quick_quality_button",
                    modifier = Modifier.weight(1f),
                )
            }
            QuickControlButton(
                icon = Icons.Filled.AspectRatio,
                label = stringResource(resizeMode.labelRes),
                highlighted = resizeMode != PlayerResizeMode.FIT,
                onClick = onCycleResize,
                tag = "quick_resize_button",
                modifier = Modifier.weight(1f),
            )
        } else {
            QuickControlButton(
                icon = Icons.Filled.Fullscreen,
                label = stringResource(R.string.action_fullscreen),
                highlighted = false,
                onClick = onFullscreen,
                tag = "quick_fullscreen_button",
                modifier = Modifier.weight(1f),
            )
            QuickControlButton(
                icon = Icons.Filled.ScreenRotation,
                label = stringResource(R.string.action_rotate),
                highlighted = isLandscapeForced,
                onClick = onRotate,
                tag = "quick_rotate_button",
                modifier = Modifier.weight(1f),
            )
            QuickControlButton(
                icon = Icons.Filled.PictureInPictureAlt,
                label = stringResource(R.string.action_pip),
                highlighted = false,
                onClick = onPip,
                tag = "quick_pip_button",
                modifier = Modifier.weight(1f),
            )
            QuickControlButton(
                icon = Icons.Filled.AspectRatio,
                label = stringResource(resizeMode.labelRes),
                highlighted = resizeMode != PlayerResizeMode.FIT,
                onClick = onCycleResize,
                tag = "quick_resize_button",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickControlButton(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var isFocused by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = when {
            isFocused -> colors.primaryContainer
            highlighted -> colors.primaryContainer.copy(alpha = 0.28f)
            else -> colors.surfaceContainerHigh
        },
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = when {
                isFocused -> colors.primary
                highlighted -> colors.primary.copy(alpha = 0.65f)
                else -> colors.outline
            },
        ),
        modifier = modifier
            .height(48.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    isFocused -> Color.White
                    highlighted -> colors.primary
                    else -> colors.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isFocused || highlighted) FontWeight.Bold else FontWeight.Medium,
                ),
                color = when {
                    isFocused -> Color.White
                    highlighted -> colors.primary
                    else -> colors.onBackground
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
