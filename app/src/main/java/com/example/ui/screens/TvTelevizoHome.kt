package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ConnectedTv
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppTab
import com.example.data.model.ChannelViewLayout
import com.example.data.model.SubscriptionConstants
import com.example.data.model.countryToFlag
import com.example.ui.components.ChannelGridCard
import com.example.ui.components.QuickScreenControlBar
import com.example.ui.components.TvTelevizoChannelRow
import com.example.ui.viewmodel.IptvUiState
import com.example.ui.viewmodel.IptvViewModel
import kotlinx.coroutines.launch

/**
 * Flat, zero-shadow Televizo-style top command bar for Android TV boxes.
 * Eliminates liquidGlassSurface overdraw and alpha compositing for fast D-pad response.
 */
@Composable
fun TvTelevizoTopBar(
    selectedTab: AppTab,
    viewLayout: ChannelViewLayout,
    channelCount: Int,
    onSelectTab: (AppTab) -> Unit,
    onToggleLayout: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerLowest),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_nrg_logo),
                contentDescription = stringResource(R.string.app_name_tv),
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp)),
            )
            Text(
                text = stringResource(R.string.app_name_tv),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onBackground,
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.primary.copy(alpha = 0.16f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "$channelCount",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.primary,
                    maxLines = 1,
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppTab.entries.filter { it != AppTab.PLAYLIST }.forEach { tab ->
                    val selected = selectedTab == tab
                    var focused by remember { mutableStateOf(false) }
                    val bg = when {
                        focused -> colors.primaryContainer
                        selected -> colors.surfaceContainerHigh
                        else -> Color.Transparent
                    }
                    val contentColor = when {
                        focused -> Color.White
                        selected -> colors.primary
                        else -> colors.onSurfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .background(bg)
                            .onFocusChanged { focused = it.isFocused }
                            .clickable { onSelectTab(tab) }
                            .testTag("tv_nav_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = tvTabVector(tab, selected || focused),
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = contentColor,
                                maxLines = 1,
                            )
                        }
                        if (selected || focused) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .width(44.dp)
                                    .height(3.dp)
                                    .background(if (focused) Color.White else colors.primary),
                            )
                        }
                    }
                }

                if (selectedTab == AppTab.CHANNELS || selectedTab == AppTab.FAVORITES) {
                    var layoutFocused by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(if (layoutFocused) colors.primaryContainer else Color.Transparent)
                            .onFocusChanged { layoutFocused = it.isFocused }
                            .clickable(onClick = onToggleLayout)
                            .testTag("toggle_layout_button"),
                        contentAlignment = Alignment.Center,
                    ) {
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
                            tint = if (layoutFocused) Color.White else colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outline),
        )
    }
}

private fun tvTabVector(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.CHANNELS -> if (selected) Icons.Filled.ConnectedTv else Icons.Outlined.Tv
    AppTab.FAVORITES -> if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline
    AppTab.PLAYLIST -> Icons.Filled.Tune
    AppTab.ACCOUNT -> if (selected) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle
}

/**
 * Televizo-inspired 3-column flat TV Box workspace:
 *  [Left: Groups/Categories] | [Center: Dense Fast Channel List] | [Right: 16:9 Live Preview & Controls]
 * On narrow screens (< 780.dp) cleanly switches to a 2-column split.
 */
@Composable
fun TvTelevizoWorkspace(
    uiState: IptvUiState,
    viewModel: IptvViewModel,
    activeQualityLabel: String,
    playerStageContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val activeChannel = uiState.activeChannel
    val channels = uiState.filteredChannels
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var showTvSearch by remember { mutableStateOf(false) }

    LaunchedEffect(showTvSearch) {
        if (!showTvSearch) viewModel.setSearchFocused(false)
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.setSearchFocused(false) }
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

    val groupTitle = when {
        uiState.selectedTab == AppTab.FAVORITES -> stringResource(R.string.tab_favorites)
        uiState.selectedCategory != IptvUiState.ALL_CATEGORIES -> uiState.selectedCategory
        uiState.selectedCountry != IptvUiState.ALL_COUNTRIES -> "${countryToFlag(uiState.selectedCountry)} ${uiState.selectedCountry}"
        else -> stringResource(R.string.tv_pinned_list_title)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val showGroupSidebar = maxWidth >= 780.dp && (uiState.selectedTab == AppTab.CHANNELS || uiState.selectedTab == AppTab.FAVORITES)

        Row(modifier = Modifier.fillMaxSize()) {
            // Column 1: Televizo-style flat vertical Groups & Categories sidebar
            if (showGroupSidebar) {
                TvGroupsSidebar(
                    countries = uiState.countries,
                    categories = uiState.categories,
                    selectedCountry = uiState.selectedCountry,
                    selectedCategory = uiState.selectedCategory,
                    showRecentOnly = uiState.showRecentOnly,
                    isFavoritesSelected = uiState.selectedTab == AppTab.FAVORITES,
                    onSelectRecent = {
                        viewModel.setShowRecentOnly(true)
                        scope.launch { listState.scrollToItem(0) }
                    },
                    onSelectFavorites = {
                        viewModel.selectTab(AppTab.FAVORITES)
                        scope.launch { listState.scrollToItem(0) }
                    },
                    onSelectCountry = { country ->
                        viewModel.selectTab(AppTab.CHANNELS)
                        viewModel.selectCountry(country)
                        scope.launch {
                            if (uiState.viewLayout == ChannelViewLayout.GRID) {
                                gridState.scrollToItem(0)
                            } else {
                                listState.scrollToItem(0)
                            }
                        }
                    },
                    onSelectCategory = { category ->
                        viewModel.selectTab(AppTab.CHANNELS)
                        viewModel.selectCategory(category)
                        scope.launch {
                            if (uiState.viewLayout == ChannelViewLayout.GRID) {
                                gridState.scrollToItem(0)
                            } else {
                                listState.scrollToItem(0)
                            }
                        }
                    },
                    modifier = Modifier
                        .width(156.dp)
                        .fillMaxHeight(),
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(colors.outline),
                )
            }

            // Column 2: Fast flat Channel List / Grid
            Column(
                modifier = Modifier
                    .weight(if (showGroupSidebar) 0.47f else 0.46f)
                    .fillMaxHeight()
                    .background(colors.background),
            ) {
                // Slim sticky channel header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(colors.surfaceContainerLow)
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = groupTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${channels.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    if (showScrollTop) {
                        var topFocused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(if (topFocused) colors.primaryContainer else Color.Transparent)
                                .onFocusChanged { topFocused = it.isFocused }
                                .clickable {
                                    scope.launch {
                                        if (uiState.viewLayout == ChannelViewLayout.GRID) {
                                            gridState.scrollToItem(0)
                                        } else {
                                            listState.scrollToItem(0)
                                        }
                                    }
                                }
                                .testTag("scroll_to_top_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.action_scroll_top),
                                tint = if (topFocused) Color.White else colors.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    var searchBtnFocused by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                when {
                                    searchBtnFocused -> colors.primaryContainer
                                    showTvSearch -> colors.primary.copy(alpha = 0.20f)
                                    else -> Color.Transparent
                                }
                            )
                            .onFocusChanged { searchBtnFocused = it.isFocused }
                            .clickable { showTvSearch = !showTvSearch }
                            .testTag("tv_toggle_search_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.search_hint),
                            tint = when {
                                searchBtnFocused -> Color.White
                                showTvSearch -> colors.primary
                                else -> colors.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.outline),
                )

                if (showTvSearch) {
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
                        shape = RoundedCornerShape(8.dp),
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
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .onFocusChanged { viewModel.setSearchFocused(it.isFocused) }
                            .testTag("channel_search_input"),
                    )
                }

                if (channels.isEmpty() && !uiState.isLoadingPlaylist) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(
                                if (uiState.selectedTab == AppTab.FAVORITES && uiState.searchQuery.isBlank()) {
                                    R.string.empty_favorites_title
                                } else {
                                    R.string.empty_search_title
                                }
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                } else if (uiState.viewLayout == ChannelViewLayout.GRID) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        contentPadding = PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        items(channels, key = { it.id }, contentType = { "tv_grid_card" }) { channel ->
                            ChannelGridCard(
                                channel = channel,
                                isActive = activeChannel?.id == channel.id,
                                isFavorite = channel.id in uiState.favoriteIds,
                                isLocked = false,
                                onClick = { viewModel.playChannel(channel) },
                                onToggleFavorite = { viewModel.toggleFavorite(channel.id) },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        items(channels, key = { it.id }, contentType = { "tv_ch_row" }) { channel ->
                            TvTelevizoChannelRow(
                                channel = channel,
                                isActive = activeChannel?.id == channel.id,
                                isFavorite = channel.id in uiState.favoriteIds,
                                isLocked = false,
                                onClick = { viewModel.playChannel(channel) },
                                onToggleFavorite = { viewModel.toggleFavorite(channel.id) },
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(colors.outline),
            )

            // Column 3: Right live 16:9 preview monitor & quick controls (flat, zero shadow/overdraw)
            Column(
                modifier = Modifier
                    .weight(if (showGroupSidebar) 0.53f else 0.54f)
                    .fillMaxHeight()
                    .background(colors.surfaceContainerLowest)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                playerStageContent()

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

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surfaceContainerLow)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "#${activeChannel.number.toString().padStart(2, '0')} • ${activeChannel.name}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${activeChannel.countryFlag} ${activeChannel.country} • ${activeChannel.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.tv_tap_again_fullscreen),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvGroupsSidebar(
    countries: List<String>,
    categories: List<String>,
    selectedCountry: String,
    selectedCategory: String,
    showRecentOnly: Boolean,
    isFavoritesSelected: Boolean,
    onSelectRecent: () -> Unit,
    onSelectFavorites: () -> Unit,
    onSelectCountry: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        contentPadding = PaddingValues(vertical = 4.dp),
        modifier = modifier.background(colors.surfaceContainerLow),
    ) {
        item(key = "side_recent", contentType = { "side_recent" }) {
            TvSidebarItem(
                label = "Son izlənilən",
                selected = showRecentOnly,
                accentColor = colors.primary,
                onClick = onSelectRecent,
                tag = "side_recent_item",
            )
        }
        item(key = "side_fav", contentType = { "side_fav" }) {
            TvSidebarItem(
                label = "Seçilmişlər",
                selected = isFavoritesSelected,
                accentColor = colors.secondary,
                onClick = onSelectFavorites,
                tag = "side_fav_item",
            )
        }
        items(countries, key = { "side_ctry_$it" }, contentType = { "side_country" }) { country ->
            val label = if (country == IptvUiState.ALL_COUNTRIES) {
                "Bütün kanallar"
            } else {
                "${countryToFlag(country)} $country"
            }
            TvSidebarItem(
                label = label,
                selected = !showRecentOnly && !isFavoritesSelected && selectedCountry == country,
                accentColor = colors.primary,
                onClick = { onSelectCountry(country) },
                tag = "country_chip_$country",
            )
        }
        item(key = "side_divider", contentType = { "side_div" }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp, horizontal = 10.dp)
                    .height(1.dp)
                    .background(colors.outline),
            )
        }
        items(categories, key = { "side_cat_$it" }, contentType = { "side_category" }) { category ->
            val label = if (category == IptvUiState.ALL_CATEGORIES) {
                stringResource(R.string.category_all)
            } else {
                category
            }
            TvSidebarItem(
                label = label,
                selected = selectedCategory == category,
                accentColor = colors.primary,
                onClick = { onSelectCategory(category) },
                tag = "category_chip_$category",
            )
        }
    }
}

@Composable
private fun TvSidebarItem(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    tag: String,
) {
    val colors = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }

    val bg = when {
        focused -> colors.primaryContainer
        selected -> colors.surfaceContainerHighest
        else -> Color.Transparent
    }
    val textColor = when {
        focused -> Color.White
        selected -> accentColor
        else -> colors.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(bg)
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(48.dp)
                .background(
                    when {
                        focused -> Color.White
                        selected -> accentColor
                        else -> Color.Transparent
                    }
                ),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp),
        )
    }
}
