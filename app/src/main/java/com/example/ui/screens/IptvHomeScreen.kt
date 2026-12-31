package com.example.ui.screens

import android.app.Activity
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConnectedTv
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.BuildConfig
import com.example.R
import com.example.data.firebase.DeviceIdentity
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.data.model.ChannelViewLayout
import com.example.data.model.CloudUiState
import com.example.data.model.IptvChannel
import com.example.data.model.SubscriptionConstants
import com.example.data.model.countryToFlag
import com.example.data.repository.SubscriptionRepository
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.ChannelGridCard
import com.example.ui.components.ChannelListRow
import com.example.ui.components.ChannelLogo
import com.example.ui.components.LiquidGlassBottomNavBar
import com.example.ui.components.LiveBadge
import com.example.ui.components.LocalLowPowerMode
import com.example.ui.components.QualityPickerDialog
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.QuickChannelOverlay
import com.example.ui.components.QuickScreenControlBar
import com.example.ui.components.VideoPlayerPanel
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LocalIsTvTheme
import com.example.ui.viewmodel.AccountViewModel
import com.example.ui.viewmodel.IptvUiState
import com.example.ui.viewmodel.IptvViewModel
import com.example.ui.viewmodel.TvOsdState
import com.example.util.TvOverscanMargins
import com.example.util.TvOverscanPrefs
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val LocalTvOverscan = compositionLocalOf { TvOverscanMargins() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IptvHomeScreen(
    viewModel: IptvViewModel,
    onRequestPip: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val tvOsdState by viewModel.tvOsdState.collectAsStateWithLifecycle()
    val exoPlayer by viewModel.playerFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = MaterialTheme.colorScheme
    val isTvEdition = LocalIsTvTheme.current || uiState.isTvEdition || uiState.isTvDevice

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    // Defer silent Google auto sign-in so first frame & playlist parse finish with zero contention
    LaunchedEffect(Unit) {
        delay(if (uiState.isUltraLowRam || isTvEdition) 1_200 else 650)
        val cm = CredentialManager.create(context)
        attemptAutoSignIn(context = context, credentialManager = cm, scope = scope)
    }

    val sharedDb = remember(context) {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }
    val globalSettingsRepo = remember(sharedDb, auth) { SubscriptionRepository(sharedDb, auth) }
    val globalSettings by remember(globalSettingsRepo) {
        globalSettingsRepo.observeGlobalSettings()
    }.collectAsStateWithLifecycle(initialValue = AppSettings())

    val channelOverrides by remember(globalSettingsRepo) {
        globalSettingsRepo.observeChannelOverrides()
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(
        globalSettings.remotePlaylistUrl,
        globalSettings.remotePlaylistVersion,
        globalSettings.remotePlaylistLabel,
    ) {
        viewModel.applyRemotePlaylistConfig(
            url = globalSettings.remotePlaylistUrl,
            version = globalSettings.remotePlaylistVersion,
            label = globalSettings.remotePlaylistLabel,
        )
    }

    LaunchedEffect(channelOverrides) {
        viewModel.applyChannelOverrides(channelOverrides)
    }

    var snoozedUpdateVersionCode by remember { mutableStateOf(0) }
    val showUpdateDialog = !uiState.isInPipMode &&
        globalSettings.hasNewerUpdate(BuildConfig.VERSION_CODE, BuildConfig.IS_TV_EDITION) &&
        globalSettings.latestVersionCode > snoozedUpdateVersionCode

    val accountViewModel: AccountViewModel? = currentUser?.let { user ->
        key(user.uid) {
            viewModel<AccountViewModel>(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        AccountViewModel(SubscriptionRepository(db, auth), user)
                    }
                }
            )
        }
    }

    val currentDeviceId = remember(context) { DeviceIdentity.getStableDeviceId(context) }
    val currentDeviceLabel = remember(context) { DeviceIdentity.getDeviceDisplayLabel(context) }

    val tvDisplayConfig by remember(globalSettingsRepo, currentDeviceId) {
        globalSettingsRepo.observeTvDisplayConfig(currentDeviceId)
    }.collectAsStateWithLifecycle(initialValue = null)

    val isTvOverscanTarget = uiState.isTvEdition || uiState.isTvDevice
    var savedOverscan by remember(context) { mutableStateOf(TvOverscanPrefs.load(context)) }

    LaunchedEffect(tvDisplayConfig, isTvOverscanTarget) {
        val remote = tvDisplayConfig
        if (isTvOverscanTarget && remote != null) {
            val next = TvOverscanMargins(
                leftPercent = remote.effectiveLeftPercent(),
                rightPercent = remote.effectiveRightPercent(),
                topPercent = remote.effectiveTopPercent(),
                bottomPercent = remote.effectiveBottomPercent(),
            )
            savedOverscan = next
            TvOverscanPrefs.save(context, next)
        }
    }

    val activeOverscan = if (isTvOverscanTarget) {
        savedOverscan
    } else {
        TvOverscanMargins()
    }

    LaunchedEffect(currentUser?.uid, currentUser?.email, currentDeviceId, currentDeviceLabel, isTvOverscanTarget) {
        if (currentUser != null && isTvOverscanTarget) {
            globalSettingsRepo.registerTvDeviceIfNeeded(
                deviceId = currentDeviceId,
                label = currentDeviceLabel,
                ownerEmail = currentUser?.email.orEmpty(),
            )
        }
    }

    var isAccountUnlocked by remember { mutableStateOf(false) }
    if (accountViewModel != null) {
        val profileState by accountViewModel.profileState.collectAsStateWithLifecycle()
        val profile = (profileState as? CloudUiState.Success)?.data
        val hasSub = profile?.hasActiveSubscription() == true
        val isAuthorizedDevice = profile?.isDeviceAuthorized(currentDeviceId) == true

        LaunchedEffect(currentUser?.uid, hasSub, profile?.boundDeviceIds, profile?.maxDevices, currentDeviceId) {
            if (hasSub && profile != null && !profile.isDeviceBound(currentDeviceId) && !profile.isDeviceLimitReached(currentDeviceId)) {
                accountViewModel.bindCurrentDevice(currentDeviceId, currentDeviceLabel)
            }
        }

        val authorized = hasSub && isAuthorizedDevice
        LaunchedEffect(authorized) {
            isAccountUnlocked = authorized
        }
    } else {
        LaunchedEffect(Unit) {
            isAccountUnlocked = false
        }
    }

    val unlockPremium = globalSettings.allChannelsFree || isAccountUnlocked
    LaunchedEffect(unlockPremium) {
        viewModel.setPremiumActive(unlockPremium)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val backExitToastText = stringResource(R.string.press_back_again_to_exit)
    var lastBackPressMs by remember { mutableStateOf(0L) }
    BackHandler(enabled = true) {
        when {
            uiState.showQuickChannelOverlay -> viewModel.setQuickChannelOverlay(false)
            uiState.isFullscreen -> viewModel.setFullscreen(false)
            uiState.selectedTab != AppTab.CHANNELS -> viewModel.selectTab(AppTab.CHANNELS)
            else -> {
                val now = SystemClock.elapsedRealtime()
                if (now - lastBackPressMs < 2_000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressMs = now
                    Toast.makeText(context, backExitToastText, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val activeQualityLabel = playerState.selectedTrackQualityId?.let { id ->
        playerState.availableQualities.firstOrNull { it.id == id }?.let { "${it.height}p" }
    } ?: stringResource(uiState.qualityPreset.labelRes)

    CompositionLocalProvider(
        LocalLowPowerMode provides (uiState.lowPowerMode || isTvEdition),
        LocalTvOverscan provides activeOverscan,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            val padLeft = if (activeOverscan.leftPercent > 0) maxWidth * (activeOverscan.leftPercent / 100f) else 0.dp
            val padRight = if (activeOverscan.rightPercent > 0) maxWidth * (activeOverscan.rightPercent / 100f) else 0.dp
            val padTop = if (activeOverscan.topPercent > 0) maxHeight * (activeOverscan.topPercent / 100f) else 0.dp
            val padBottom = if (activeOverscan.bottomPercent > 0) maxHeight * (activeOverscan.bottomPercent / 100f) else 0.dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = padLeft, end = padRight, top = padTop, bottom = padBottom)
                    .clipToBounds(),
            ) {
        val activeChannel = uiState.activeChannel
        if ((uiState.isInPipMode || uiState.isFullscreen) && activeChannel != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                VideoPlayerPanel(
                    channel = activeChannel,
                    exoPlayer = exoPlayer,
                    playerState = playerState,
                    resizeMode = uiState.resizeMode,
                    userAgentMode = uiState.userAgentMode,
                    activeQualityLabel = activeQualityLabel,
                    isFullscreen = uiState.isFullscreen,
                    isLandscapeForced = uiState.isLandscapeForced,
                    isInPipMode = uiState.isInPipMode,
                    isFavorite = activeChannel.id in uiState.favoriteIds,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onToggleMute = viewModel::toggleMute,
                    onPreviousChannel = viewModel::playPreviousChannel,
                    onNextChannel = viewModel::playNextChannel,
                    onCycleResizeMode = viewModel::cycleResizeMode,
                    onCycleUserAgentMode = viewModel::cycleUserAgentModeAndRetry,
                    onOpenQualityDialog = { viewModel.showQualityDialog(true) },
                    onToggleFullscreen = viewModel::toggleFullscreen,
                    onToggleRotate = viewModel::toggleLandscapeRotation,
                    onEnterPip = onRequestPip,
                    onRetry = viewModel::retryPlayback,
                    onToggleFavorite = { viewModel.toggleFavorite(activeChannel.id) },
                    onClose = { viewModel.setFullscreen(false) },
                    tvOsdVolumePercent = tvOsdState.volumePercent,
                    tvOsdVolumeTick = tvOsdState.volumeTick,
                    tvOsdChannelTick = tvOsdState.channelTick,
                    isTvDevice = isTvEdition,
                    onOpenChannelList = { viewModel.setQuickChannelOverlay(true) },
                    controlsRevealTick = uiState.controlsRevealTick,
                    onControlsVisibleChanged = viewModel::setFullscreenControlsVisible,
                    overscanLeftPercent = activeOverscan.leftPercent,
                    overscanRightPercent = activeOverscan.rightPercent,
                    overscanTopPercent = activeOverscan.topPercent,
                    overscanBottomPercent = activeOverscan.bottomPercent,
                    modifier = Modifier.fillMaxSize(),
                )
                QuickChannelOverlay(
                    visible = uiState.showQuickChannelOverlay && !uiState.isInPipMode,
                    channels = uiState.quickOverlayChannels,
                    countries = uiState.countries,
                    allChannels = uiState.channels,
                    selectedCountry = uiState.selectedCountry,
                    activeChannelId = activeChannel.id,
                    isCustomPlaylist = uiState.isCustomPlaylist,
                    isPremiumActive = uiState.isPremiumActive,
                    onSelectCountry = viewModel::selectCountry,
                    onSelectChannel = { channel ->
                        viewModel.playChannel(channel, openFullscreenOnTv = false)
                        viewModel.setQuickChannelOverlay(false)
                    },
                    onDismiss = { viewModel.setQuickChannelOverlay(false) },
                )
                if (isTvEdition && !uiState.isInPipMode) {
                    TvNumberZapOsd(
                        osdState = tvOsdState,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(18.dp),
                    )
                }
            }
            if (uiState.showQualityDialog) {
                QualityPickerDialog(
                    availableTracks = playerState.availableQualities,
                    selectedTrackId = playerState.selectedTrackQualityId,
                    selectedPreset = uiState.qualityPreset,
                    onSelectTrack = viewModel::selectStreamTrackQuality,
                    onSelectPreset = viewModel::selectQualityPreset,
                    onDismiss = { viewModel.showQualityDialog(false) },
                    audioInfo = playerState.audioTrackInfo,
                )
            }
            return@Box
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 720.dp

            Scaffold(
                containerColor = colors.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (isTvEdition) {
                        // Dedicated horizontal Cinema Command Bar for Android TV (completely distinct from Mobile!)
                        TvTopCommandBar(
                            selectedTab = uiState.selectedTab,
                            viewLayout = uiState.viewLayout,
                            onSelectTab = viewModel::selectTab,
                            onToggleLayout = viewModel::toggleViewLayout,
                        )
                    } else if (!isWideScreen) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = colors.surfaceContainerLow,
                                titleContentColor = colors.onBackground,
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_nrg_logo),
                                        contentDescription = stringResource(R.string.app_name),
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                    )
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    )
                                    LiveBadge(compact = true)
                                }
                            },
                            actions = {
                                if (uiState.selectedTab == AppTab.CHANNELS || uiState.selectedTab == AppTab.FAVORITES) {
                                    IconButton(
                                        onClick = viewModel::toggleViewLayout,
                                        modifier = Modifier.testTag("toggle_layout_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.viewLayout == ChannelViewLayout.GRID) {
                                                Icons.AutoMirrored.Filled.ViewList
                                            } else {
                                                Icons.Filled.GridView
                                            },
                                            contentDescription = stringResource(
                                                if (uiState.viewLayout == ChannelViewLayout.GRID) {
                                                    R.string.action_list_view
                                                } else {
                                                    R.string.action_grid_view
                                                }
                                            ),
                                            tint = colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            },
                        )
                    }
                },
                bottomBar = {
                    if (!isWideScreen && !isTvEdition) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            colors.background.copy(alpha = 0.72f),
                                            colors.background.copy(alpha = 0.94f),
                                        ),
                                    ),
                                )
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (uiState.selectedTab != AppTab.CHANNELS &&
                                uiState.selectedTab != AppTab.ACCOUNT &&
                                activeChannel != null
                            ) {
                                MiniNowPlayingBar(
                                    channel = activeChannel,
                                    isPlaying = playerState.isPlaying,
                                    onExpand = { viewModel.selectTab(AppTab.CHANNELS) },
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onClose = viewModel::closePlayer,
                                )
                            }

                            LiquidGlassBottomNavBar(
                                tabs = AppTab.entries,
                                selectedTab = uiState.selectedTab,
                                onSelectTab = viewModel::selectTab,
                                iconContent = { tab, selected, tint ->
                                    TabIcon(
                                        tab = tab,
                                        selected = selected,
                                        isTv = false,
                                        tint = tint,
                                    )
                                },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (uiState.isImporting || uiState.isLoadingPlaylist) {
                        LinearProgressIndicator(
                            color = colors.primary,
                            trackColor = colors.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (isTvEdition) {
                        // TV Cinema Full-Width Layout (no vertical left rail stealing space!)
                        when (uiState.selectedTab) {
                            AppTab.PLAYLIST -> {
                                PlaylistScreen(
                                    uiState = uiState,
                                    onSelectCountry = viewModel::openCountryInChannels,
                                    onToggleLowPowerMode = viewModel::setLowPowerMode,
                                    onSelectQualityPreset = viewModel::selectQualityPreset,
                                    onRefreshServers = viewModel::refreshServersNow,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            AppTab.ACCOUNT -> {
                                AccountTabScreen(
                                    currentUser = currentUser,
                                    accountViewModel = accountViewModel,
                                    deviceId = currentDeviceId,
                                    allChannelsFree = globalSettings.allChannelsFree,
                                    onAuthSuccess = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Xoş gəldiniz!")
                                        }
                                    },
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            else -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    // Left: Cinema 16:9 Stage + TV-only remote control dock
                                    Column(
                                        modifier = Modifier
                                            .weight(0.54f)
                                            .fillMaxHeight(),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        PlayerStageCard(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            onRequestPip = onRequestPip,
                                        )
                                        if (activeChannel != null) {
                                            QuickScreenControlBar(
                                                resizeMode = uiState.resizeMode,
                                                isLandscapeForced = false,
                                                onFullscreen = viewModel::toggleFullscreen,
                                                onRotate = {},
                                                onPip = {},
                                                onCycleResize = viewModel::cycleResizeMode,
                                                isTvMode = true,
                                                onOpenChannelList = { viewModel.setQuickChannelOverlay(true) },
                                                onOpenQualityDialog = { viewModel.showQualityDialog(true) },
                                                activeQualityLabel = activeQualityLabel,
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = colors.surfaceContainerLow,
                                                border = BorderStroke(1.dp, colors.outline),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text(
                                                        text = "#${activeChannel.number.toString().padStart(2, '0')} • ${activeChannel.name}",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = colors.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.tv_tap_again_fullscreen),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.onSurfaceVariant,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Right: Pinned sticky Channel List Panel (NEVER disappears on scroll up!)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.surfaceContainerLow,
                                        border = BorderStroke(1.dp, colors.outline),
                                        modifier = Modifier
                                            .weight(0.46f)
                                            .fillMaxHeight(),
                                    ) {
                                        ChannelBrowserContent(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            includePlayerHeader = false,
                                            isTvLayout = true,
                                            onRequestPip = onRequestPip,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                            }
                        }
                    } else if (isWideScreen) {
                        // Tablet / foldable Mobile Edition layout (classic Emerald rail + split view)
                        Row(modifier = Modifier.fillMaxSize()) {
                            NavigationRail(
                                containerColor = colors.surfaceContainerLow,
                                header = {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_nrg_logo),
                                        contentDescription = stringResource(R.string.app_name),
                                        modifier = Modifier
                                            .padding(top = 8.dp)
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                },
                            ) {
                                Spacer(modifier = Modifier.height(12.dp))
                                AppTab.entries.forEach { tab ->
                                    val selected = uiState.selectedTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = { TabIcon(tab = tab, selected = selected, isTv = false) },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = colors.primary,
                                            selectedTextColor = colors.primary,
                                            indicatorColor = colors.primaryContainer.copy(alpha = 0.24f),
                                            unselectedIconColor = colors.onSurfaceVariant,
                                            unselectedTextColor = colors.onSurfaceVariant,
                                        ),
                                    )
                                }
                            }

                            when (uiState.selectedTab) {
                                AppTab.PLAYLIST -> {
                                    PlaylistScreen(
                                        uiState = uiState,
                                        onSelectCountry = viewModel::openCountryInChannels,
                                        onToggleLowPowerMode = viewModel::setLowPowerMode,
                                        onSelectQualityPreset = viewModel::selectQualityPreset,
                                        onRefreshServers = viewModel::refreshServersNow,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }

                                AppTab.ACCOUNT -> {
                                    AccountTabScreen(
                                        currentUser = currentUser,
                                        accountViewModel = accountViewModel,
                                        deviceId = currentDeviceId,
                                        allChannelsFree = globalSettings.allChannelsFree,
                                        onAuthSuccess = {
                                            scope.launch { snackbarHostState.showSnackbar("Xoş gəldiniz!") }
                                        },
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }

                                else -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(0.56f)
                                                .fillMaxHeight(),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            PlayerStageCard(
                                                uiState = uiState,
                                                viewModel = viewModel,
                                                onRequestPip = onRequestPip,
                                            )
                                            if (activeChannel != null) {
                                                QuickScreenControlBar(
                                                    resizeMode = uiState.resizeMode,
                                                    isLandscapeForced = uiState.isLandscapeForced,
                                                    onFullscreen = viewModel::toggleFullscreen,
                                                    onRotate = viewModel::toggleLandscapeRotation,
                                                    onPip = onRequestPip,
                                                    onCycleResize = viewModel::cycleResizeMode,
                                                )
                                            }
                                        }

                                        ChannelBrowserContent(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            includePlayerHeader = false,
                                            isTvLayout = false,
                                            onRequestPip = onRequestPip,
                                            modifier = Modifier
                                                .weight(0.44f)
                                                .fillMaxHeight(),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Standard phone portrait Mobile Edition
                        when (uiState.selectedTab) {
                            AppTab.CHANNELS -> {
                                ChannelBrowserContent(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    includePlayerHeader = true,
                                    isTvLayout = false,
                                    onRequestPip = onRequestPip,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            AppTab.FAVORITES -> {
                                ChannelBrowserContent(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    includePlayerHeader = false,
                                    isTvLayout = false,
                                    onRequestPip = onRequestPip,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            AppTab.PLAYLIST -> {
                                PlaylistScreen(
                                    uiState = uiState,
                                    onSelectCountry = viewModel::openCountryInChannels,
                                    onToggleLowPowerMode = viewModel::setLowPowerMode,
                                    onSelectQualityPreset = viewModel::selectQualityPreset,
                                    onRefreshServers = viewModel::refreshServersNow,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            AppTab.ACCOUNT -> {
                                AccountTabScreen(
                                    currentUser = currentUser,
                                    accountViewModel = accountViewModel,
                                    deviceId = currentDeviceId,
                                    allChannelsFree = globalSettings.allChannelsFree,
                                    onAuthSuccess = {
                                        scope.launch { snackbarHostState.showSnackbar("Xoş gəldiniz!") }
                                    },
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }

            QuickChannelOverlay(
                visible = uiState.showQuickChannelOverlay,
                channels = uiState.quickOverlayChannels,
                countries = uiState.countries,
                allChannels = uiState.channels,
                selectedCountry = uiState.selectedCountry,
                activeChannelId = uiState.activeChannel?.id,
                isCustomPlaylist = uiState.isCustomPlaylist,
                isPremiumActive = uiState.isPremiumActive,
                onSelectCountry = viewModel::selectCountry,
                onSelectChannel = { channel ->
                    viewModel.playChannel(channel, openFullscreenOnTv = false)
                    viewModel.setQuickChannelOverlay(false)
                },
                onDismiss = { viewModel.setQuickChannelOverlay(false) },
            )
            if (isTvEdition && uiState.selectedTab == AppTab.CHANNELS && !uiState.showQuickChannelOverlay) {
                TvNumberZapOsd(
                    osdState = tvOsdState,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(top = 74.dp, end = 18.dp),
                )
            }
        }

        if (uiState.showQualityDialog) {
            QualityPickerDialog(
                availableTracks = playerState.availableQualities,
                selectedTrackId = playerState.selectedTrackQualityId,
                selectedPreset = uiState.qualityPreset,
                onSelectTrack = viewModel::selectStreamTrackQuality,
                onSelectPreset = viewModel::selectQualityPreset,
                onDismiss = { viewModel.showQualityDialog(false) },
                audioInfo = playerState.audioTrackInfo,
            )
        }
        if (showUpdateDialog) {
            AppUpdateDialog(
                versionName = globalSettings.latestVersionName.ifBlank { globalSettings.latestVersionCode.toString() },
                changelog = globalSettings.updateChangelog,
                downloadUrl = globalSettings.updateUrlFor(BuildConfig.IS_TV_EDITION),
                onDismissLater = { snoozedUpdateVersionCode = globalSettings.latestVersionCode },
            )
        }
            }
        }
    }
}

@Composable
private fun TvTopCommandBar(
    selectedTab: AppTab,
    viewLayout: ChannelViewLayout,
    onSelectTab: (AppTab) -> Unit,
    onToggleLayout: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Brand badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_nrg_logo),
                        contentDescription = stringResource(R.string.app_name_tv),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.app_name_tv),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.onBackground,
                                maxLines = 1,
                            )
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = colors.secondary.copy(alpha = 0.22f),
                            ) {
                                Text(
                                    text = stringResource(R.string.tv_lite_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.secondary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.tv_edition_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primary,
                            maxLines = 1,
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Horizontal Liquid Glass TV pill navigation (distinct icons from Mobile!)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            cornerRadius = 16.dp,
                            elevation = 8.dp,
                            tintAlpha = 0.78f,
                        )
                        .padding(4.dp),
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        var focused by remember { mutableStateOf(false) }
                        Surface(
                            onClick = { onSelectTab(tab) },
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                focused -> colors.primaryContainer
                                selected -> colors.primaryContainer.copy(alpha = 0.30f)
                                else -> colors.surface
                            },
                            border = BorderStroke(
                                width = if (focused) 2.5.dp else 1.dp,
                                color = when {
                                    focused -> colors.primary
                                    selected -> colors.primary.copy(alpha = 0.8f)
                                    else -> colors.outline
                                },
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .onFocusChanged { focused = it.isFocused }
                                .testTag("tv_nav_tab_${tab.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                TabIcon(
                                    tab = tab,
                                    selected = selected || focused,
                                    isTv = true,
                                    tint = if (focused || selected) Color.White else colors.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (focused || selected) Color.White else colors.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (selectedTab == AppTab.CHANNELS || selectedTab == AppTab.FAVORITES) {
                        var layoutFocused by remember { mutableStateOf(false) }
                        Surface(
                            onClick = onToggleLayout,
                            shape = RoundedCornerShape(10.dp),
                            color = if (layoutFocused) colors.surfaceContainerHighest else colors.surface,
                            border = BorderStroke(
                                width = if (layoutFocused) 2.5.dp else 1.dp,
                                color = if (layoutFocused) colors.primary else colors.outline,
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .onFocusChanged { layoutFocused = it.isFocused }
                                .testTag("toggle_layout_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (viewLayout == ChannelViewLayout.GRID) {
                                        Icons.AutoMirrored.Filled.FormatListBulleted
                                    } else {
                                        Icons.Filled.GridView
                                    },
                                    contentDescription = stringResource(
                                        if (viewLayout == ChannelViewLayout.GRID) {
                                            R.string.action_list_view
                                        } else {
                                            R.string.action_grid_view
                                        }
                                    ),
                                    tint = if (layoutFocused) colors.primary else colors.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = colors.outline)
        }
    }
}

@Composable
private fun TabIcon(
    tab: AppTab,
    selected: Boolean,
    isTv: Boolean,
    tint: Color = Color.Unspecified,
) {
    val icon = if (isTv) {
        when (tab) {
            AppTab.CHANNELS -> if (selected) Icons.Filled.ConnectedTv else Icons.Outlined.Tv
            AppTab.FAVORITES -> if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline
            AppTab.PLAYLIST -> Icons.Filled.Tune
            AppTab.ACCOUNT -> if (selected) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle
        }
    } else {
        when (tab) {
            AppTab.CHANNELS -> if (selected) Icons.Filled.LiveTv else Icons.Outlined.LiveTv
            AppTab.FAVORITES -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
            AppTab.PLAYLIST -> if (selected) Icons.AutoMirrored.Filled.PlaylistPlay else Icons.AutoMirrored.Outlined.PlaylistPlay
            AppTab.ACCOUNT -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
        }
    }
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (tint == Color.Unspecified) androidx.compose.material3.LocalContentColor.current else tint,
        modifier = Modifier.size(20.dp),
    )
}

@Composable
private fun PlayerStageCard(
    uiState: IptvUiState,
    viewModel: IptvViewModel,
    onRequestPip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val tvOsdState by viewModel.tvOsdState.collectAsStateWithLifecycle()
    val exoPlayer by viewModel.playerFlow.collectAsStateWithLifecycle()
    val activeChannel = uiState.activeChannel
    val colors = MaterialTheme.colorScheme
    val isTv = LocalIsTvTheme.current || uiState.isTvEdition || uiState.isTvDevice

    val activeQualityLabel = playerState.selectedTrackQualityId?.let { id ->
        playerState.availableQualities.firstOrNull { it.id == id }?.let { "${it.height}p" }
    } ?: stringResource(uiState.qualityPreset.labelRes)

    if (activeChannel != null) {
        VideoPlayerPanel(
            channel = activeChannel,
            exoPlayer = exoPlayer,
            playerState = playerState,
            resizeMode = uiState.resizeMode,
            userAgentMode = uiState.userAgentMode,
            activeQualityLabel = activeQualityLabel,
            isFullscreen = false,
            isLandscapeForced = uiState.isLandscapeForced,
            isInPipMode = false,
            isFavorite = activeChannel.id in uiState.favoriteIds,
            onTogglePlayPause = viewModel::togglePlayPause,
            onToggleMute = viewModel::toggleMute,
            onPreviousChannel = viewModel::playPreviousChannel,
            onNextChannel = viewModel::playNextChannel,
            onCycleResizeMode = viewModel::cycleResizeMode,
            onCycleUserAgentMode = viewModel::cycleUserAgentModeAndRetry,
            onOpenQualityDialog = { viewModel.showQualityDialog(true) },
            onToggleFullscreen = viewModel::toggleFullscreen,
            onToggleRotate = viewModel::toggleLandscapeRotation,
            onEnterPip = onRequestPip,
            onRetry = viewModel::retryPlayback,
            onToggleFavorite = { viewModel.toggleFavorite(activeChannel.id) },
            onClose = viewModel::closePlayer,
            tvOsdVolumePercent = tvOsdState.volumePercent,
            tvOsdVolumeTick = tvOsdState.volumeTick,
            tvOsdChannelTick = tvOsdState.channelTick,
            isTvDevice = isTv,
            overscanLeftPercent = LocalTvOverscan.current.leftPercent,
            overscanRightPercent = LocalTvOverscan.current.rightPercent,
            overscanTopPercent = LocalTvOverscan.current.topPercent,
            overscanBottomPercent = LocalTvOverscan.current.bottomPercent,
            onOpenChannelList = { viewModel.setQuickChannelOverlay(true) },
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(if (isTv) 12.dp else 16.dp)),
        )
    } else {
        Surface(
            shape = RoundedCornerShape(if (isTv) 14.dp else 18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = if (isTv) {
                                listOf(Color(0xFF071326), Color(0xFF0E2547), Color(0xFF080E1B))
                            } else {
                                listOf(Color(0xFF0A1811), Color(0xFF122B1E), Color(0xFF0C120E))
                            }
                        )
                    )
                    .padding(18.dp),
            ) {
                LiveBadge(modifier = Modifier.align(Alignment.TopStart))

                Image(
                    painter = painterResource(id = R.drawable.img_nrg_logo),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp)
                        .size(88.dp)
                        .clip(RoundedCornerShape(22.dp)),
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.secondary.copy(alpha = 0.20f),
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Text(
                        text = stringResource(R.string.playlist_stats_channels, uiState.channels.size),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.secondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.select_channel_prompt),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.select_channel_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    var startFocused by remember { mutableStateOf(false) }
                    Button(
                        onClick = viewModel::playFirstOrLastChannel,
                        enabled = uiState.channels.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryContainer),
                        border = if (startFocused) BorderStroke(2.5.dp, colors.primary) else null,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .onFocusChanged { startFocused = it.isFocused }
                            .testTag("hero_start_watching_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.start_watching))
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelBrowserContent(
    uiState: IptvUiState,
    viewModel: IptvViewModel,
    includePlayerHeader: Boolean,
    isTvLayout: Boolean,
    onRequestPip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeChannel = uiState.activeChannel
    val channels = uiState.filteredChannels
    val countries = uiState.countries
    val categories = uiState.categories
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var showTvSearch by remember { mutableStateOf(!isTvLayout) }

    LaunchedEffect(showTvSearch) {
        if (isTvLayout && !showTvSearch) {
            viewModel.setSearchFocused(false)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            viewModel.setSearchFocused(false)
        }
    }

    val showScrollTop by remember(uiState.viewLayout) {
        derivedStateOf {
            if (uiState.viewLayout == ChannelViewLayout.GRID) {
                gridState.firstVisibleItemIndex > 2
            } else {
                listState.firstVisibleItemIndex > 2
            }
        }
    }

    Column(modifier = modifier) {
        // Player header (phone portrait only)
        if (includePlayerHeader) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlayerStageCard(
                    uiState = uiState,
                    viewModel = viewModel,
                    onRequestPip = onRequestPip,
                )
                if (activeChannel != null) {
                    QuickScreenControlBar(
                        resizeMode = uiState.resizeMode,
                        isLandscapeForced = uiState.isLandscapeForced,
                        onFullscreen = viewModel::toggleFullscreen,
                        onRotate = viewModel::toggleLandscapeRotation,
                        onPip = onRequestPip,
                        onCycleResize = viewModel::cycleResizeMode,
                    )
                }
            }
        }

        // Pinned sticky channel header + filters — STAYS AT TOP, NEVER scrolls away or disappears!
        Surface(
            color = if (isTvLayout) colors.surfaceContainerLow else colors.background,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (isTvLayout) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.selectedTab == AppTab.FAVORITES) {
                                stringResource(R.string.tab_favorites)
                            } else {
                                stringResource(R.string.tv_pinned_list_title)
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.onBackground,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.primary.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "${channels.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))

                        if (showScrollTop) {
                            var topFocused by remember { mutableStateOf(false) }
                            Surface(
                                onClick = {
                                    scope.launch {
                                        if (uiState.viewLayout == ChannelViewLayout.GRID) {
                                            gridState.scrollToItem(0)
                                        } else {
                                            listState.scrollToItem(0)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (topFocused) colors.primaryContainer else colors.surface,
                                border = BorderStroke(if (topFocused) 2.dp else 1.dp, if (topFocused) colors.primary else colors.outline),
                                modifier = Modifier
                                    .size(48.dp)
                                    .onFocusChanged { topFocused = it.isFocused }
                                    .testTag("scroll_to_top_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowUp,
                                        contentDescription = stringResource(R.string.action_scroll_top),
                                        tint = if (topFocused) Color.White else colors.primary,
                                    )
                                }
                            }
                        }

                        var searchBtnFocused by remember { mutableStateOf(false) }
                        Surface(
                            onClick = { showTvSearch = !showTvSearch },
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                searchBtnFocused -> colors.primaryContainer
                                showTvSearch -> colors.primary.copy(alpha = 0.18f)
                                else -> Color.Transparent
                            },
                            border = if (searchBtnFocused) BorderStroke(2.dp, colors.primary) else null,
                            modifier = Modifier
                                .size(48.dp)
                                .onFocusChanged { searchBtnFocused = it.isFocused }
                                .testTag("tv_toggle_search_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = stringResource(R.string.search_hint),
                                    tint = if (searchBtnFocused) Color.White else if (showTvSearch) colors.primary else colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Search input (collapsible on TV so D-pad Up never triggers keyboard over the channel list)
                if (!isTvLayout || showTvSearch) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_hint),
                                color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = colors.primary,
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { viewModel.updateSearchQuery("") },
                                    modifier = Modifier.testTag("clear_search_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = stringResource(R.string.clear_search),
                                        tint = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outline,
                            focusedTextColor = colors.onBackground,
                            unfocusedTextColor = colors.onBackground,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .padding(top = 4.dp)
                            .onFocusChanged { viewModel.setSearchFocused(it.isFocused) }
                            .testTag("channel_search_input"),
                    )
                }

                // Country + Category Filter Pills (custom high-contrast focus borders on TV!)
                if (uiState.selectedTab == AppTab.CHANNELS) {
                    LazyRow(
                        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(countries, key = { "ctry_$it" }, contentType = { "country_chip" }) { country ->
                            val label = if (country == IptvUiState.ALL_COUNTRIES) {
                                "🌍 " + stringResource(R.string.country_all)
                            } else {
                                "${countryToFlag(country)} $country"
                            }
                            val selected = uiState.selectedCountry == country
                            if (isTvLayout) {
                                TvFilterPill(
                                    label = label,
                                    selected = selected,
                                    isGoldAccent = true,
                                    onClick = {
                                        viewModel.selectCountry(country)
                                        scope.launch {
                                            if (uiState.viewLayout == ChannelViewLayout.GRID) {
                                                gridState.scrollToItem(0)
                                            } else {
                                                listState.scrollToItem(0)
                                            }
                                        }
                                    },
                                    tag = "country_chip_$country",
                                )
                            } else {
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.selectCountry(country) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.secondary.copy(alpha = 0.24f),
                                        selectedLabelColor = colors.secondary,
                                        containerColor = colors.surface,
                                        labelColor = colors.onSurfaceVariant,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = colors.outline,
                                        selectedBorderColor = colors.secondary.copy(alpha = 0.7f),
                                    ),
                                    modifier = Modifier.testTag("country_chip_$country"),
                                )
                            }
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(categories, key = { it }, contentType = { "category_chip" }) { category ->
                            val label = if (category == IptvUiState.ALL_CATEGORIES) {
                                stringResource(R.string.category_all)
                            } else {
                                category
                            }
                            val selected = uiState.selectedCategory == category
                            if (isTvLayout) {
                                TvFilterPill(
                                    label = label,
                                    selected = selected,
                                    isGoldAccent = false,
                                    onClick = {
                                        viewModel.selectCategory(category)
                                        scope.launch {
                                            if (uiState.viewLayout == ChannelViewLayout.GRID) {
                                                gridState.scrollToItem(0)
                                            } else {
                                                listState.scrollToItem(0)
                                            }
                                        }
                                    },
                                    tag = "category_chip_$category",
                                )
                            } else {
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.selectCategory(category) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.primaryContainer.copy(alpha = 0.28f),
                                        selectedLabelColor = colors.primary,
                                        containerColor = colors.surface,
                                        labelColor = colors.onSurfaceVariant,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = colors.outline,
                                        selectedBorderColor = colors.primary.copy(alpha = 0.6f),
                                    ),
                                    modifier = Modifier.testTag("category_chip_$category"),
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                }

                if (isTvLayout) {
                    HorizontalDivider(color = colors.outline)
                }
            }
        }

        // Scrollable Channel Grid / List pinned strictly underneath the header
        if (channels.isEmpty() && !uiState.isLoadingPlaylist) {
            EmptyChannelsState(
                isFavoritesTab = uiState.selectedTab == AppTab.FAVORITES && uiState.searchQuery.isBlank(),
                isTv = isTvLayout,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        } else if (uiState.viewLayout == ChannelViewLayout.GRID) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = 156.dp),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                items(channels, key = { it.id }, contentType = { "channel_card" }) { channel ->
                    val locked = !uiState.isCustomPlaylist && !uiState.isPremiumActive &&
                        channel.number > SubscriptionConstants.FREE_CHANNEL_LIMIT
                    ChannelGridCard(
                        channel = channel,
                        isActive = activeChannel?.id == channel.id,
                        isFavorite = channel.id in uiState.favoriteIds,
                        isLocked = locked,
                        onClick = { viewModel.playChannel(channel) },
                        onToggleFavorite = { viewModel.toggleFavorite(channel.id) },
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                items(channels, key = { it.id }, contentType = { "channel_row" }) { channel ->
                    val locked = !uiState.isCustomPlaylist && !uiState.isPremiumActive &&
                        channel.number > SubscriptionConstants.FREE_CHANNEL_LIMIT
                    ChannelListRow(
                        channel = channel,
                        isActive = activeChannel?.id == channel.id,
                        isFavorite = channel.id in uiState.favoriteIds,
                        isLocked = locked,
                        onClick = { viewModel.playChannel(channel) },
                        onToggleFavorite = { viewModel.toggleFavorite(channel.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TvFilterPill(
    label: String,
    selected: Boolean,
    isGoldAccent: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    val colors = MaterialTheme.colorScheme
    val accent = if (isGoldAccent) colors.secondary else colors.primary
    var focused by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = when {
            focused -> colors.surfaceContainerHighest
            selected -> accent.copy(alpha = 0.24f)
            else -> colors.surface
        },
        border = BorderStroke(
            width = if (focused) 2.5.dp else 1.dp,
            color = when {
                focused -> colors.primary
                selected -> accent.copy(alpha = 0.85f)
                else -> colors.outline
            },
        ),
        modifier = Modifier
            .height(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .testTag(tag),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (focused) Color.White else if (selected) accent else colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MiniNowPlayingBar(
    channel: IptvChannel,
    isPlaying: Boolean,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val glassShape = remember { RoundedCornerShape(20.dp) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = glassShape,
                cornerRadius = 20.dp,
                elevation = 10.dp,
                tintAlpha = 0.84f,
            )
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChannelLogo(
                name = channel.name,
                logoUrl = channel.logoUrl,
                cornerRadius = 8.dp,
                padding = 4.dp,
                modifier = Modifier.size(width = 48.dp, height = 34.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LiveBadge(compact = true)
                    Text(
                        text = stringResource(R.string.now_playing_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.testTag("mini_play_pause_button"),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.action_pause else R.string.action_play
                    ),
                    tint = colors.primary,
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("mini_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyChannelsState(
    isFavoritesTab: Boolean,
    isTv: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isFavoritesTab) {
                    if (isTv) Icons.Filled.Star else Icons.Filled.Favorite
                } else {
                    Icons.Filled.Search
                },
                contentDescription = null,
                tint = if (isFavoritesTab) {
                    if (isTv) colors.secondary else LiveCrimson
                } else {
                    colors.onSurfaceVariant
                },
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(
                if (isFavoritesTab) R.string.empty_favorites_title else R.string.empty_search_title
            ),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(
                if (isFavoritesTab) R.string.empty_favorites_subtitle else R.string.empty_search_subtitle
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TvNumberZapOsd(
    osdState: TvOsdState,
    modifier: Modifier = Modifier,
) {
    if (osdState.numberInputBuffer.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceContainerLow.copy(alpha = 0.96f),
        border = BorderStroke(2.dp, if (osdState.numberNotFound) LiveCrimson else colors.primary),
        shadowElevation = if (LocalLowPowerMode.current) 0.dp else 8.dp,
        modifier = modifier.testTag("tv_number_zap_osd"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.osd_number_zap_label),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
            Text(
                text = "#${osdState.numberInputBuffer}_",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = if (osdState.numberNotFound) LiveCrimson else colors.primary,
            )
            val previewText = when {
                osdState.numberPreviewChannel != null -> osdState.numberPreviewChannel.name
                osdState.numberNotFound -> stringResource(R.string.osd_number_not_found_short)
                else -> ""
            }
            if (previewText.isNotEmpty()) {
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (osdState.numberNotFound) LiveCrimson else colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

