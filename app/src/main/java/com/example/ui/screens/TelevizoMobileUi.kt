package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppTab
import com.example.data.model.ChannelSortMode
import com.example.data.model.ChannelViewLayout
import com.example.data.model.IptvChannel
import com.example.data.model.QualityPreset
import com.example.ui.components.ChannelGridCard
import com.example.ui.components.ChannelLogo
import com.example.ui.components.QuickScreenControlBar
import com.example.ui.components.TvTelevizoChannelRow
import com.example.ui.viewmodel.IptvUiState
import com.example.ui.viewmodel.IptvViewModel
import com.google.firebase.auth.FirebaseUser

private enum class TelevizoMobilePage {
    HOME,
    GROUP_LIST,
    SETTINGS,
    ACCOUNT,
}

/**
 * Authentic Televizo-inspired Mobile UI in Deep Black & Purple (v2.1):
 * - Zero bottom glass bar, zero shadows, zero heavy gradients, locked 60fps flat rows.
 * - Matches Televizo Home, Overflow Menu (Tam axtarış / Sıralama / Görünüş), Search Bar, and Settings.
 * - No "Çalma listeleri" row and no subscription/premium UI.
 * - Keeps Google Sign-In & owner Admin Panel entry inside Settings -> Hesab.
 */
@Composable
fun TelevizoMobileScaffold(
    uiState: IptvUiState,
    viewModel: IptvViewModel,
    isPlaying: Boolean,
    currentUser: FirebaseUser?,
    deviceId: String,
    onRequestPip: () -> Unit,
    onAuthSuccess: () -> Unit,
    onShowMessage: (String) -> Unit,
    onExitRequest: () -> Unit,
    playerStageContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var page by remember { mutableStateOf(TelevizoMobilePage.HOME) }
    var activeGroupTitle by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showLayoutDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }

    val countryCounts = remember(uiState.channels) {
        val map = LinkedHashMap<String, Int>()
        uiState.channels.forEach { ch ->
            map[ch.country] = (map[ch.country] ?: 0) + 1
        }
        map
    }

    val searchResults = remember(uiState.channels, uiState.searchQuery, uiState.sortMode) {
        val q = uiState.searchQuery.trim().lowercase()
        val matched = if (q.isEmpty()) emptyList() else {
            uiState.channels.filter {
                it.searchIndex.contains(q) || it.number.toString() == q
            }
        }
        if (uiState.sortMode == ChannelSortMode.NAME) matched.sortedBy { it.name.lowercase() } else matched
    }

    BackHandler(enabled = true) {
        when {
            searchActive -> {
                searchActive = false
                viewModel.updateSearchQuery("")
            }
            page == TelevizoMobilePage.ACCOUNT -> page = TelevizoMobilePage.SETTINGS
            page == TelevizoMobilePage.SETTINGS -> page = TelevizoMobilePage.HOME
            page == TelevizoMobilePage.GROUP_LIST -> page = TelevizoMobilePage.HOME
            else -> onExitRequest()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when {
            searchActive -> {
                TelevizoSearchTopBar(
                    query = uiState.searchQuery,
                    onQueryChange = viewModel::updateSearchQuery,
                    onClose = {
                        searchActive = false
                        viewModel.updateSearchQuery("")
                    },
                )
            }
            page == TelevizoMobilePage.HOME -> {
                TelevizoHomeTopBar(
                    showOverflowMenu = showOverflowMenu,
                    onSearchClick = { searchActive = true },
                    onSettingsClick = { page = TelevizoMobilePage.SETTINGS },
                    onOverflowToggle = { showOverflowMenu = it },
                    onFullSearch = {
                        showOverflowMenu = false
                        searchActive = true
                    },
                    onSortClick = {
                        showOverflowMenu = false
                        showSortDialog = true
                    },
                    onOpenLayoutDialog = {
                        showOverflowMenu = false
                        showLayoutDialog = true
                    },
                )
            }
            page == TelevizoMobilePage.GROUP_LIST -> {
                TelevizoSubTopBar(
                    title = activeGroupTitle,
                    isCloseIcon = false,
                    onBack = {
                        page = TelevizoMobilePage.HOME
                        viewModel.updateSearchQuery("")
                    },
                    trailing = {
                        IconButton(
                            onClick = { searchActive = true },
                            modifier = Modifier.testTag("group_search_button"),
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Axtar", tint = colors.onBackground)
                        }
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
                                contentDescription = "Görünüş",
                                tint = colors.onBackground,
                            )
                        }
                    },
                )
            }
            page == TelevizoMobilePage.SETTINGS -> {
                TelevizoSubTopBar(
                    title = "Ayarlar",
                    isCloseIcon = true,
                    onBack = { page = TelevizoMobilePage.HOME },
                )
            }
            page == TelevizoMobilePage.ACCOUNT -> {
                TelevizoSubTopBar(
                    title = "Hesab (Google giriş)",
                    isCloseIcon = false,
                    onBack = { page = TelevizoMobilePage.SETTINGS },
                )
            }
        }

        // Body content
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                searchActive && uiState.searchQuery.isNotBlank() -> {
                    TelevizoChannelListBody(
                        channels = searchResults,
                        activeChannelId = uiState.activeChannel?.id,
                        favoriteIds = uiState.favoriteIds,
                        viewLayout = uiState.viewLayout,
                        onPlayChannel = { ch -> viewModel.playChannel(ch) },
                        onToggleFavorite = viewModel::toggleFavorite,
                        emptyText = "Uyğun kanal tapılmadı",
                    )
                }
                page == TelevizoMobilePage.HOME -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.background),
                    ) {
                        item(key = "grp_all") {
                            TelevizoGroupRow(
                                label = "Bütün kanallar",
                                count = uiState.channels.size,
                                onClick = {
                                    activeGroupTitle = "Bütün kanallar"
                                    viewModel.selectTab(AppTab.CHANNELS)
                                    viewModel.selectCountry(IptvUiState.ALL_COUNTRIES)
                                    page = TelevizoMobilePage.GROUP_LIST
                                },
                                tag = "group_row_all",
                            )
                        }
                        item(key = "grp_recent") {
                            TelevizoGroupRow(
                                label = "Son izlənilən",
                                count = uiState.recentChannelIds.size.takeIf { it > 0 },
                                onClick = {
                                    activeGroupTitle = "Son izlənilən"
                                    viewModel.setShowRecentOnly(true)
                                    page = TelevizoMobilePage.GROUP_LIST
                                },
                                tag = "group_row_recent",
                            )
                        }
                        item(key = "grp_fav") {
                            TelevizoGroupRow(
                                label = "Seçilmişlər",
                                count = uiState.favoriteCount.takeIf { it > 0 },
                                labelColor = colors.secondary,
                                onClick = {
                                    activeGroupTitle = "Seçilmişlər"
                                    viewModel.selectTab(AppTab.FAVORITES)
                                    page = TelevizoMobilePage.GROUP_LIST
                                },
                                tag = "group_row_favorites",
                            )
                        }
                        items(
                            items = uiState.countries.filter { it != IptvUiState.ALL_COUNTRIES },
                            key = { "grp_ctry_$it" },
                            contentType = { "group_row" },
                        ) { country ->
                            val title = if (country == "Beynəlxalq") country else "$country Kanalları"
                            TelevizoGroupRow(
                                label = title,
                                count = countryCounts[country],
                                onClick = {
                                    activeGroupTitle = title
                                    viewModel.selectTab(AppTab.CHANNELS)
                                    viewModel.selectCountry(country)
                                    page = TelevizoMobilePage.GROUP_LIST
                                },
                                tag = "group_row_$country",
                            )
                        }
                    }
                }
                page == TelevizoMobilePage.GROUP_LIST -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isLandscapeWide = maxWidth >= 680.dp && uiState.activeChannel != null
                        if (isLandscapeWide) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                TelevizoChannelListBody(
                                    channels = uiState.filteredChannels,
                                    activeChannelId = uiState.activeChannel.id,
                                    favoriteIds = uiState.favoriteIds,
                                    viewLayout = uiState.viewLayout,
                                    onPlayChannel = { ch -> viewModel.playChannel(ch) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    emptyText = if (uiState.selectedTab == AppTab.FAVORITES) {
                                        "Hələ seçilmiş kanal yoxdur"
                                    } else if (uiState.showRecentOnly) {
                                        "Hələ izlənilmiş kanal yoxdur"
                                    } else {
                                        "Bu qrupda kanal tapılmadı"
                                    },
                                    modifier = Modifier.weight(0.46f).fillMaxHeight(),
                                )
                                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(colors.outline))
                                Column(
                                    modifier = Modifier
                                        .weight(0.54f)
                                        .fillMaxHeight()
                                        .background(colors.background)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    playerStageContent()
                                    QuickScreenControlBar(
                                        resizeMode = uiState.resizeMode,
                                        isLandscapeForced = uiState.isLandscapeForced,
                                        onFullscreen = viewModel::toggleFullscreen,
                                        onRotate = viewModel::toggleLandscapeRotation,
                                        onPip = onRequestPip,
                                        onCycleResize = viewModel::cycleResizeMode,
                                        isTvMode = uiState.isTvEdition || uiState.isTvDevice,
                                        onOpenChannelList = { viewModel.setQuickChannelOverlay(true) },
                                        onOpenQualityDialog = { viewModel.showQualityDialog(true) },
                                    )
                                }
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (uiState.activeChannel != null) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color.Black)
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        playerStageContent()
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
                                TelevizoChannelListBody(
                                    channels = uiState.filteredChannels,
                                    activeChannelId = uiState.activeChannel?.id,
                                    favoriteIds = uiState.favoriteIds,
                                    viewLayout = uiState.viewLayout,
                                    onPlayChannel = { ch -> viewModel.playChannel(ch) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    emptyText = if (uiState.selectedTab == AppTab.FAVORITES) {
                                        "Hələ seçilmiş kanal yoxdur"
                                    } else if (uiState.showRecentOnly) {
                                        "Hələ izlənilmiş kanal yoxdur"
                                    } else {
                                        "Bu qrupda kanal tapılmadı"
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                page == TelevizoMobilePage.SETTINGS -> {
                    TelevizoSettingsList(
                        uiState = uiState,
                        currentUserEmail = currentUser?.email,
                        onOpenAccount = { page = TelevizoMobilePage.ACCOUNT },
                        onRefreshList = viewModel::refreshServersNow,
                        onOpenQuality = { showQualityDialog = true },
                        onToggleLowPower = { viewModel.setLowPowerMode(!uiState.lowPowerMode) },
                        onOpenSort = { showSortDialog = true },
                        onOpenLayout = { showLayoutDialog = true },
                    )
                }
                page == TelevizoMobilePage.ACCOUNT -> {
                    AccountTabScreen(
                        currentUser = currentUser,
                        accountViewModel = null,
                        deviceId = deviceId,
                        allChannelsFree = true,
                        onAuthSuccess = onAuthSuccess,
                        onShowMessage = onShowMessage,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // Slim flat mini-player bar (only when a channel is active outside Group List)
        val activeChannel = uiState.activeChannel
        if (activeChannel != null && page != TelevizoMobilePage.GROUP_LIST && !searchActive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.outline),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(colors.surface)
                    .clickable {
                        activeGroupTitle = "Bütün kanallar"
                        viewModel.selectTab(AppTab.CHANNELS)
                        viewModel.selectCountry(IptvUiState.ALL_COUNTRIES)
                        page = TelevizoMobilePage.GROUP_LIST
                    }
                    .padding(start = 12.dp, end = 4.dp)
                    .navigationBarsPadding()
                    .testTag("mini_player_bar"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChannelLogo(
                    name = activeChannel.name,
                    logoUrl = activeChannel.logoUrl,
                    cornerRadius = 5.dp,
                    padding = 2.dp,
                    modifier = Modifier.size(width = 44.dp, height = 30.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeChannel.name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${activeChannel.countryFlag} ${activeChannel.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                        maxLines = 1,
                    )
                }
                IconButton(
                    onClick = viewModel::togglePlayPause,
                    modifier = Modifier.testTag("mini_play_pause_button"),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Dayandır" else "Oynat",
                        tint = colors.primary,
                    )
                }
                IconButton(
                    onClick = viewModel::closePlayer,
                    modifier = Modifier.testTag("mini_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Bağla",
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showSortDialog) {
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            containerColor = colors.surfaceContainerHigh,
            title = { Text("Sıralama", color = colors.onBackground) },
            text = {
                Column {
                    listOf(
                        ChannelSortMode.NUMBER to "Kanal nömrəsinə görə",
                        ChannelSortMode.NAME to "Adına görə (A–Z)",
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable {
                                    viewModel.selectSortMode(mode)
                                    showSortDialog = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = uiState.sortMode == mode,
                                onClick = {
                                    viewModel.selectSortMode(mode)
                                    showSortDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.primary),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, color = colors.onBackground)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSortDialog = false }) {
                    Text("Bağla", color = colors.primary)
                }
            },
        )
    }

    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            containerColor = colors.surfaceContainerHigh,
            title = { Text("Yayım keyfiyyəti", color = colors.onBackground) },
            text = {
                Column {
                    QualityPreset.entries.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable {
                                    viewModel.selectQualityPreset(preset)
                                    showQualityDialog = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = uiState.qualityPreset == preset,
                                onClick = {
                                    viewModel.selectQualityPreset(preset)
                                    showQualityDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.primary),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(preset.labelRes), color = colors.onBackground)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) {
                    Text("Bağla", color = colors.primary)
                }
            },
        )
    }
    if (showLayoutDialog) {
        AlertDialog(
            onDismissRequest = { showLayoutDialog = false },
            containerColor = colors.surfaceContainerHigh,
            title = { Text("Görünüş", color = colors.onBackground) },
            text = {
                Column {
                    listOf(
                        ChannelViewLayout.LIST to "Siyahı",
                        ChannelViewLayout.GRID to "Şəbəkə",
                    ).forEach { (layout, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable {
                                    if (uiState.viewLayout != layout) viewModel.toggleViewLayout()
                                    showLayoutDialog = false
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = uiState.viewLayout == layout,
                                onClick = {
                                    if (uiState.viewLayout != layout) viewModel.toggleViewLayout()
                                    showLayoutDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.primary),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, color = colors.onBackground)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLayoutDialog = false }) {
                    Text("Bağla", color = colors.primary)
                }
            },
        )
    }
}

/**
 * Exact Televizo-style wordmark adapted for NRG in vibrant purple:
 * Bold crisp white uppercase letters + purple circle with dark cut-out play triangle.
 */
@Composable
fun TelevizoWordmark(
    text: String = "NRG",
    suffix: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 21.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.6.sp,
            ),
            color = colors.onBackground,
            maxLines = 1,
        )
        Canvas(modifier = Modifier.size(21.dp)) {
            drawCircle(color = colors.primary)
            val cx = size.width * 0.54f
            val cy = size.height * 0.50f
            val r = size.minDimension * 0.27f
            val path = Path().apply {
                moveTo(cx - r * 0.72f, cy - r * 0.92f)
                lineTo(cx + r * 0.96f, cy)
                lineTo(cx - r * 0.72f, cy + r * 0.92f)
                close()
            }
            drawPath(path = path, color = colors.background)
        }
        if (suffix != null) {
            Text(
                text = suffix,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                ),
                color = colors.primary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TelevizoHomeTopBar(
    showOverflowMenu: Boolean,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onOverflowToggle: (Boolean) -> Unit,
    onFullSearch: () -> Unit,
    onSortClick: () -> Unit,
    onOpenLayoutDialog: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().background(colors.surfaceContainerLow)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 16.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TelevizoWordmark(text = stringResource(R.string.app_name))
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = onSearchClick,
                modifier = Modifier.testTag("home_search_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Axtar",
                    tint = colors.onBackground,
                    modifier = Modifier.size(23.dp),
                )
            }
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.testTag("home_settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Ayarlar",
                    tint = colors.onBackground,
                    modifier = Modifier.size(22.dp),
                )
            }
            Box {
                IconButton(
                    onClick = { onOverflowToggle(true) },
                    modifier = Modifier.testTag("home_overflow_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Menyu",
                        tint = colors.onBackground,
                        modifier = Modifier.size(23.dp),
                    )
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { onOverflowToggle(false) },
                    modifier = Modifier
                        .width(218.dp)
                        .background(colors.surfaceContainerHigh),
                ) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Filled.Search, null, tint = colors.onBackground, modifier = Modifier.size(20.dp)) },
                        text = {
                            Text(
                                "Tam axtarış",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = colors.onBackground,
                            )
                        },
                        onClick = onFullSearch,
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, null, tint = colors.onBackground, modifier = Modifier.size(20.dp)) },
                        text = {
                            Text(
                                "Sıralama",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = colors.onBackground,
                            )
                        },
                        trailingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = onSortClick,
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Filled.GridView, null, tint = colors.onBackground, modifier = Modifier.size(20.dp)) },
                        text = {
                            Text(
                                "Görünüş",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = colors.onBackground,
                            )
                        },
                        trailingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = onOpenLayoutDialog,
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.background))
    }
}

@Composable
private fun TelevizoSearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    Column(modifier = Modifier.fillMaxWidth().background(colors.surfaceContainerLow)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("search_close_button"),
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Bağla", tint = colors.onBackground)
            }
            Box(modifier = Modifier.weight(1f).padding(start = 6.dp, end = 12.dp)) {
                if (query.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(22.dp)
                                .background(colors.primary),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "Axtar...",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = colors.primary.copy(alpha = 0.80f),
                        )
                    }
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        color = colors.onBackground,
                    ),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("channel_search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "Təmizlə", tint = colors.onSurfaceVariant)
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.background))
    }
}

@Composable
private fun TelevizoSubTopBar(
    title: String,
    isCloseIcon: Boolean,
    onBack: () -> Unit,
    trailing: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().background(colors.surfaceContainerLow)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("sub_topbar_back_button"),
            ) {
                Icon(
                    imageVector = if (isCloseIcon) Icons.Filled.Close else Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Geri",
                    tint = colors.onBackground,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            trailing()
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outline))
    }
}

@Composable
private fun TelevizoGroupRow(
    label: String,
    count: Int?,
    labelColor: Color = MaterialTheme.colorScheme.onBackground,
    onClick: () -> Unit,
    tag: String,
) {
    val colors = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    val rowBg = if (focused) colors.primaryContainer.copy(alpha = 0.55f) else colors.surface
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(rowBg)
                .onFocusChanged { focused = it.isFocused }
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp)
                .testTag(tag),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (focused) Color.White else labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (count != null) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (focused) Color.White else colors.onBackground.copy(alpha = 0.88f),
                    modifier = Modifier.padding(end = 10.dp),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (focused) Color.White else colors.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(if (focused) colors.primary else colors.background),
        )
    }
}

@Composable
private fun TelevizoChannelListBody(
    channels: List<IptvChannel>,
    activeChannelId: String?,
    favoriteIds: Set<String>,
    viewLayout: ChannelViewLayout,
    emptyText: String,
    onPlayChannel: (IptvChannel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    if (channels.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    } else if (viewLayout == ChannelViewLayout.GRID) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier.fillMaxSize(),
        ) {
            items(channels, key = { it.id }, contentType = { "ch_grid" }) { channel ->
                ChannelGridCard(
                    channel = channel,
                    isActive = activeChannelId == channel.id,
                    isFavorite = channel.id in favoriteIds,
                    isLocked = false,
                    onClick = { onPlayChannel(channel) },
                    onToggleFavorite = { onToggleFavorite(channel.id) },
                )
            }
        }
    } else {
        LazyColumn(modifier = modifier.fillMaxSize()) {
            items(channels, key = { it.id }, contentType = { "ch_flat_row" }) { channel ->
                TvTelevizoChannelRow(
                    channel = channel,
                    isActive = activeChannelId == channel.id,
                    isFavorite = channel.id in favoriteIds,
                    isLocked = false,
                    onClick = { onPlayChannel(channel) },
                    onToggleFavorite = { onToggleFavorite(channel.id) },
                )
            }
        }
    }
}

@Composable
private fun TelevizoSettingsList(
    uiState: IptvUiState,
    currentUserEmail: String?,
    onOpenAccount: () -> Unit,
    onRefreshList: () -> Unit,
    onOpenQuality: () -> Unit,
    onToggleLowPower: () -> Unit,
    onOpenSort: () -> Unit,
    onOpenLayout: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // Notice: NO "Premium" row and NO "Çalma listeleri" row per user request.
        item(key = "set_account") {
            TelevizoSettingsRow(
                label = "Hesab (Google giriş)",
                value = currentUserEmail?.substringBefore('@') ?: "Giriş et",
                onClick = onOpenAccount,
                tag = "settings_account_row",
            )
        }
        item(key = "set_refresh") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .background(colors.surface)
                        .clickable(onClick = onRefreshList)
                        .padding(horizontal = 18.dp)
                        .testTag("settings_refresh_row"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Siyahını yenilə",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    if (uiState.isSyncingRemote) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = colors.primary,
                            strokeWidth = 2.dp,
                        )
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.background))
            }
        }
        item(key = "set_quality") {
            TelevizoSettingsRow(
                label = "Yayım keyfiyyəti",
                value = stringResource(uiState.qualityPreset.labelRes),
                onClick = onOpenQuality,
                tag = "settings_quality_row",
            )
        }
        item(key = "set_sort") {
            TelevizoSettingsRow(
                label = "Sıralama",
                value = if (uiState.sortMode == ChannelSortMode.NAME) "A–Z" else "Nömrə",
                onClick = onOpenSort,
                tag = "settings_sort_row",
            )
        }
        item(key = "set_layout") {
            TelevizoSettingsRow(
                label = "Görünüş",
                value = if (uiState.viewLayout == ChannelViewLayout.GRID) "Şəbəkə" else "Siyahı",
                onClick = onOpenLayout,
                tag = "settings_layout_row",
            )
        }
        item(key = "set_lowpower") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .background(colors.surface)
                        .clickable(onClick = onToggleLowPower)
                        .padding(horizontal = 18.dp)
                        .testTag("settings_low_power_row"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Yüngül performans rejimi",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = uiState.lowPowerMode,
                        onCheckedChange = { onToggleLowPower() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.primaryContainer,
                        ),
                    )
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.background))
            }
        }
        item(key = "set_version_footer") {
            Text(
                text = "${stringResource(R.string.app_name)}, versiya ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
            )
        }
    }
}

@Composable
private fun TelevizoSettingsRow(
    label: String,
    value: String? = null,
    onClick: () -> Unit,
    tag: String,
) {
    val colors = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    val rowBg = if (focused) colors.primaryContainer.copy(alpha = 0.55f) else colors.surface
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(rowBg)
                .onFocusChanged { focused = it.isFocused }
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp)
                .testTag(tag),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (focused) Color.White else colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (focused) Color.White.copy(alpha = 0.9f) else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (focused) Color.White else colors.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(if (focused) colors.primary else colors.background),
        )
    }
}
