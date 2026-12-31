package com.example

import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.content.ComponentCallbacks2
import android.widget.EditText
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppTab
import com.example.ui.screens.IptvHomeScreen
import com.example.ui.theme.AzCanliTheme
import com.example.ui.viewmodel.IptvViewModel
import com.example.util.DevicePerformance

class MainActivity : ComponentActivity() {

    private val viewModel: IptvViewModel by viewModels()
    private val perf by lazy { DevicePerformance.profile(this) }
    private var useSoftwareVolumeFallback: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (perf.isTvMode) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            // Apply immersive system bar hiding when in fullscreen video mode
            LaunchedEffect(uiState.isFullscreen, uiState.isInPipMode) {
                applySystemBarsVisibility(hide = uiState.isFullscreen && !uiState.isInPipMode)
            }

            // Apply requested screen orientation when user taps Rotate (Döndər) on mobile
            LaunchedEffect(uiState.isLandscapeForced) {
                if (perf.isTvMode) {
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                } else {
                    requestedOrientation = if (uiState.isLandscapeForced) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                }
            }

            AzCanliTheme(isTvEdition = uiState.isTvEdition || uiState.isTvDevice) {
                IptvHomeScreen(
                    viewModel = viewModel,
                    onRequestPip = { enterMiniPipMode() },
                )
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.setInPipMode(isInPictureInPictureMode)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val state = viewModel.uiState.value
            val hasOverlayDialog = state.showQualityDialog ||
                state.showImportSheet ||
                state.showUrlDialog ||
                state.showPasteDialog

            if (!hasOverlayDialog && !state.isInPipMode) {
                val isTv = state.isTvDevice || state.isTvEdition
                val isTextFocused = viewModel.isSearchFocused() || (currentFocus is EditText)
                val allowNumberZap = isTv &&
                    (state.selectedTab == AppTab.CHANNELS || state.isFullscreen) &&
                    !state.showQuickChannelOverlay &&
                    !isTextFocused

                if (allowNumberZap) {
                    val digit = when (event.keyCode) {
                        KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_NUMPAD_0 -> 0
                        KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_NUMPAD_1 -> 1
                        KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_NUMPAD_2 -> 2
                        KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_NUMPAD_3 -> 3
                        KeyEvent.KEYCODE_4, KeyEvent.KEYCODE_NUMPAD_4 -> 4
                        KeyEvent.KEYCODE_5, KeyEvent.KEYCODE_NUMPAD_5 -> 5
                        KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_NUMPAD_6 -> 6
                        KeyEvent.KEYCODE_7, KeyEvent.KEYCODE_NUMPAD_7 -> 7
                        KeyEvent.KEYCODE_8, KeyEvent.KEYCODE_NUMPAD_8 -> 8
                        KeyEvent.KEYCODE_9, KeyEvent.KEYCODE_NUMPAD_9 -> 9
                        else -> null
                    }
                    if (digit != null && event.repeatCount == 0) {
                        viewModel.onNumberDigitPressed(digit)
                        return true
                    }
                    if (viewModel.hasActiveNumberInput()) {
                        when (event.keyCode) {
                            KeyEvent.KEYCODE_DPAD_CENTER,
                            KeyEvent.KEYCODE_ENTER,
                            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                viewModel.commitNumberChannel()
                                return true
                            }
                            KeyEvent.KEYCODE_BACK -> {
                                viewModel.cancelNumberInput()
                                return true
                            }
                            KeyEvent.KEYCODE_DEL -> {
                                viewModel.onNumberBackspace()
                                return true
                            }
                        }
                    }
                }

                // Dedicated Menu (☰) / Guide and Channel +/- buttons work everywhere (even on cold TV launch)
                when (event.keyCode) {
                    KeyEvent.KEYCODE_MENU,
                    KeyEvent.KEYCODE_GUIDE,
                    KeyEvent.KEYCODE_TV_CONTENTS_MENU -> {
                        viewModel.toggleQuickChannelOverlay()
                        return true
                    }
                    KeyEvent.KEYCODE_CHANNEL_UP -> {
                        viewModel.playNextChannel()
                        return true
                    }
                    KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                        viewModel.playPreviousChannel()
                        return true
                    }
                }

                if (state.activeChannel != null) {
                    when (event.keyCode) {
                        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                            viewModel.togglePlayPause()
                            return true
                        }
                        KeyEvent.KEYCODE_MEDIA_PLAY -> {
                            viewModel.playerManager.resume()
                            return true
                        }
                        KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                            viewModel.playerManager.pause()
                            return true
                        }
                    }

                    // In fullscreen mode when controls and channel list are BOTH hidden,
                    // TV remote D-pad switches channels (↑↓), volume (←→), and OK reveals all player buttons.
                    // When controls are visible, Compose handles D-pad natively so every button is reachable!
                    if (state.isFullscreen && !state.showQuickChannelOverlay) {
                        if (!state.fullscreenControlsVisible) {
                            when (event.keyCode) {
                                KeyEvent.KEYCODE_DPAD_UP -> {
                                    viewModel.playNextChannel()
                                    return true
                                }
                                KeyEvent.KEYCODE_DPAD_DOWN -> {
                                    viewModel.playPreviousChannel()
                                    return true
                                }
                                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_VOLUME_UP -> {
                                    adjustMediaVolume(AudioManager.ADJUST_RAISE)
                                    return true
                                }
                                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_VOLUME_DOWN -> {
                                    adjustMediaVolume(AudioManager.ADJUST_LOWER)
                                    return true
                                }
                                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                                    viewModel.revealFullscreenControls()
                                    return true
                                }
                            }
                        } else {
                            // Still allow dedicated volume keys while navigating buttons
                            when (event.keyCode) {
                                KeyEvent.KEYCODE_VOLUME_UP -> {
                                    adjustMediaVolume(AudioManager.ADJUST_RAISE)
                                    return true
                                }
                                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                                    adjustMediaVolume(AudioManager.ADJUST_LOWER)
                                    return true
                                }
                            }
                        }
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun adjustMediaVolume(direction: Int) {
        val stepPercent = if (direction == AudioManager.ADJUST_RAISE) 5 else -5
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager == null || audioManager.isVolumeFixed || useSoftwareVolumeFallback) {
            val pct = viewModel.playerManager.adjustSoftwareVolume(stepPercent)
            viewModel.showVolumeOsd(pct)
            return
        }
        if (direction == AudioManager.ADJUST_RAISE) {
            viewModel.playerManager.ensureUnmuted()
        }
        val before = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        val after = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

        val shouldHaveChanged = (direction == AudioManager.ADJUST_RAISE && before < max) ||
            (direction == AudioManager.ADJUST_LOWER && before > 0)
        if (shouldHaveChanged && after == before) {
            // TV box exposes fake/HDMI-locked STREAM_MUSIC; switch smoothly to ExoPlayer software volume
            useSoftwareVolumeFallback = true
            val pct = viewModel.playerManager.adjustSoftwareVolume(stepPercent)
            viewModel.showVolumeOsd(pct)
            return
        }
        val percent = ((after * 100f) / max).toInt().coerceIn(0, 100)
        viewModel.showVolumeOsd(percent)
    }

    override fun onStart() {
        super.onStart()
        viewModel.playerManager.resumeFromBackground()
    }

    override fun onStop() {
        val state = viewModel.uiState.value
        if (!state.isInPipMode && !isChangingConfigurations) {
            viewModel.playerManager.suspendPlaybackForBackground()
        }
        super.onStop()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            viewModel.playerManager.trimBuffersOnMemoryPressure()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Auto-enter mini PiP window on mobile only; cheap 1 GB TV boxes can freeze on PiP transitions
        if (perf.isTvMode) return
        val state = viewModel.uiState.value
        val playerState = viewModel.playerState.value
        if (state.activeChannel != null && playerState.isPlaying) {
            enterMiniPipMode(silent = true)
        }
    }

    private fun enterMiniPipMode(silent: Boolean = false) {
        if (isFinishing || isDestroyed) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { enterPictureInPictureMode(params) }
                .onFailure {
                    if (!silent) viewModel.notifyPipUnsupported()
                }
        } else if (!silent) {
            viewModel.notifyPipUnsupported()
        }
    }

    private fun applySystemBarsVisibility(hide: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hide) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
