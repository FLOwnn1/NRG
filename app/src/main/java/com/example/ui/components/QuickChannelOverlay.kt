package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.IptvChannel
import com.example.data.model.SubscriptionConstants
import com.example.data.model.countryToFlag
import com.example.ui.theme.LocalIsTvTheme
import com.example.ui.viewmodel.IptvUiState
import kotlinx.coroutines.launch

@Composable
fun QuickChannelOverlay(
    visible: Boolean,
    channels: List<IptvChannel>,
    allChannels: List<IptvChannel> = channels,
    countries: List<String>,
    selectedCountry: String,
    activeChannelId: String?,
    isCustomPlaylist: Boolean,
    isPremiumActive: Boolean,
    onSelectCountry: (String) -> Unit,
    onSelectChannel: (IptvChannel) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lowPower = LocalLowPowerMode.current
    val isTv = LocalIsTvTheme.current
    val colors = MaterialTheme.colorScheme

    // Zero-animation instant toggle on low-RAM TV boxes keeps live video completely stutter-free
    AnimatedVisibility(
        visible = visible,
        enter = if (lowPower) EnterTransition.None else fadeIn(animationSpec = tween(durationMillis = 100)),
        exit = if (lowPower) ExitTransition.None else fadeOut(animationSpec = tween(durationMillis = 80)),
        modifier = modifier.fillMaxSize(),
    ) {
        var searchQuery by remember { mutableStateOf("") }
        var showSearchBox by remember { mutableStateOf(!isTv) }
        val focusManager = LocalFocusManager.current
        val listState = rememberLazyListState()
        val scope = rememberCoroutineScope()
        val activeFocusRequester = remember { FocusRequester() }

        val displayedChannels = remember(channels, allChannels, searchQuery) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) {
                channels
            } else {
                allChannels.filter {
                    it.searchIndex.contains(q) || it.number.toString() == q
                }
            }
        }

        val activeIndex = remember(displayedChannels, activeChannelId) {
            displayedChannels.indexOfFirst { it.id == activeChannelId }.coerceAtLeast(0)
        }

        val showScrollTop by remember {
            derivedStateOf { listState.firstVisibleItemIndex > 3 }
        }

        LaunchedEffect(visible) {
            if (visible && displayedChannels.isNotEmpty()) {
                listState.scrollToItem((activeIndex - 2).coerceAtLeast(0))
                runCatching { activeFocusRequester.requestFocus() }
            }
        }

        LaunchedEffect(selectedCountry, searchQuery) {
            if (visible && displayedChannels.isNotEmpty() && searchQuery.isNotBlank()) {
                listState.scrollToItem(0)
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Simple dim scrim backdrop to dismiss on tap outside
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.52f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
            )

            // Solid opaque pinned panel eliminates GPU alpha-blending overdraw on top of 1080p video
            Surface(
                color = colors.surfaceContainerLow,
                border = BorderStroke(if (isTv) 2.dp else 1.dp, if (isTv) colors.primary.copy(alpha = 0.45f) else colors.outline),
                shape = RoundedCornerShape(topEnd = if (isTv) 16.dp else 18.dp, bottomEnd = if (isTv) 16.dp else 18.dp),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .widthIn(min = 310.dp, max = 410.dp)
                    .fillMaxWidth(0.86f)
                    .testTag("tv_quick_channel_overlay"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    // Pinned sticky header — NEVER scrolls out of view when moving channel list up
                    Surface(
                        color = colors.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (isTv) Icons.AutoMirrored.Filled.FormatListBulleted else Icons.Filled.Menu,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.quick_list_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onBackground,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = "${stringResource(if (isTv) R.string.app_name_tv else R.string.app_name)} • ${displayedChannels.size} kanal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.primary,
                                        maxLines = 1,
                                    )
                                }

                                if (showScrollTop) {
                                    OverlayIconButton(
                                        onClick = { scope.launch { listState.scrollToItem(0) } },
                                        tag = "quick_list_top_button",
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowUp,
                                            contentDescription = stringResource(R.string.action_scroll_top),
                                            tint = colors.primary,
                                        )
                                    }
                                }

                                if (isTv) {
                                    OverlayIconButton(
                                        onClick = { showSearchBox = !showSearchBox },
                                        tag = "quick_list_toggle_search_button",
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = stringResource(R.string.search_hint),
                                            tint = if (showSearchBox) colors.primary else colors.onSurfaceVariant,
                                        )
                                    }
                                }

                                OverlayIconButton(
                                    onClick = onDismiss,
                                    tag = "quick_list_close_button",
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.action_close),
                                        tint = colors.onSurfaceVariant,
                                    )
                                }
                            }

                            // Search box (hidden by default on TV until tapped so ↑ never triggers the keyboard over the list)
                            if (showSearchBox) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.quick_list_search_hint),
                                            color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = { searchQuery = "" },
                                                modifier = Modifier.testTag("quick_list_search_clear"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Clear,
                                                    contentDescription = stringResource(R.string.action_close),
                                                    tint = colors.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = colors.background,
                                        unfocusedContainerColor = colors.surface,
                                        focusedBorderColor = colors.primary,
                                        unfocusedBorderColor = colors.outline,
                                        focusedTextColor = colors.onBackground,
                                        unfocusedTextColor = colors.onBackground,
                                        cursorColor = colors.primary,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                        .testTag("quick_list_search_input"),
                                )
                            }

                            // Pinned Country pills row
                            if (searchQuery.isBlank()) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    items(countries, key = { "ql_c_$it" }, contentType = { "ql_country" }) { country ->
                                        val selected = selectedCountry == country
                                        val label = if (country == IptvUiState.ALL_COUNTRIES) {
                                            "🌍 " + stringResource(R.string.category_all)
                                        } else {
                                            "${countryToFlag(country)} $country"
                                        }
                                        var chipFocused by remember { mutableStateOf(false) }
                                        Surface(
                                            onClick = {
                                                onSelectCountry(country)
                                                scope.launch { listState.scrollToItem(0) }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = when {
                                                chipFocused -> colors.surfaceContainerHighest
                                                selected -> colors.primaryContainer
                                                else -> colors.surface
                                            },
                                            border = BorderStroke(
                                                width = if (chipFocused) 2.5.dp else 1.dp,
                                                color = when {
                                                    chipFocused -> colors.primary
                                                    selected -> colors.primary
                                                    else -> colors.outline
                                                },
                                            ),
                                            modifier = Modifier.onFocusChanged { chipFocused = it.isFocused },
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected || chipFocused) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (selected || chipFocused) Color.White else colors.onSurfaceVariant,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = colors.outline)
                        }
                    }

                    // Scrollable channel list underneath pinned header
                    if (displayedChannels.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.empty_search_title),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        ) {
                            items(
                                items = displayedChannels,
                                key = { "ql_${it.id}" },
                                contentType = { "ql_row" },
                            ) { channel ->
                                val isActive = channel.id == activeChannelId
                                val isTargetFocus = channel.id == displayedChannels.getOrNull(activeIndex)?.id
                                val locked = !isCustomPlaylist && !isPremiumActive &&
                                    channel.number > SubscriptionConstants.FREE_CHANNEL_LIMIT
                                QuickChannelRow(
                                    channel = channel,
                                    isActive = isActive,
                                    isLocked = locked,
                                    onClick = { onSelectChannel(channel) },
                                    modifier = if (isTargetFocus) {
                                        Modifier.focusRequester(activeFocusRequester)
                                    } else {
                                        Modifier
                                    },
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.outline)
                    Text(
                        text = stringResource(R.string.quick_list_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayIconButton(
    onClick: () -> Unit,
    tag: String,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (focused) colors.surfaceContainerHighest else Color.Transparent,
        border = if (focused) BorderStroke(2.dp, colors.primary) else null,
        modifier = Modifier
            .size(48.dp)
            .onFocusChanged { focused = it.isFocused }
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun QuickChannelRow(
    channel: IptvChannel,
    isActive: Boolean,
    isLocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = LocalIsTvTheme.current
    val colors = MaterialTheme.colorScheme
    var isFocused by remember { mutableStateOf(false) }

    if (isTv) {
        val rowBg = when {
            isFocused -> colors.primaryContainer
            isActive -> colors.surfaceContainerHigh
            else -> Color.Transparent
        }
        Column(modifier = modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(rowBg)
                    .onFocusChanged { isFocused = it.isFocused }
                    .clickable(onClick = onClick)
                    .testTag("quick_channel_${channel.number}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(48.dp)
                        .background(
                            when {
                                isFocused -> Color.White
                                isActive -> colors.primary
                                else -> Color.Transparent
                            }
                        ),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = channel.number.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = when {
                        isFocused -> Color.White
                        isActive -> colors.primary
                        else -> colors.onSurfaceVariant
                    },
                    modifier = Modifier.width(36.dp),
                )
                ChannelLogo(
                    name = channel.name,
                    logoUrl = channel.logoUrl,
                    cornerRadius = 4.dp,
                    padding = 2.dp,
                    monogramOnly = true,
                    modifier = Modifier.size(width = 42.dp, height = 28.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isFocused) Color.White else if (isActive) colors.primary else colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${channel.countryFlag} ${channel.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFocused) Color.White.copy(alpha = 0.8f) else colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isLocked) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = stringResource(R.string.badge_premium),
                        tint = colors.secondary,
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(16.dp),
                    )
                } else if (isActive) {
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(8.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(if (isFocused) Color.White else colors.primary),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.outlineVariant),
            )
        }
        return
    }

    val bgColor = when {
        isFocused -> colors.surfaceContainerHighest
        isActive -> colors.surfaceContainerHigh
        else -> colors.surface
    }
    val borderColor = when {
        isFocused -> colors.primary
        isActive -> colors.primary.copy(alpha = 0.8f)
        else -> colors.outline
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused }
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("quick_channel_${channel.number}"),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(if (isFocused) 2.5.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = channel.number.toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isActive || isFocused) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.width(40.dp),
            )
            ChannelLogo(
                name = channel.name,
                logoUrl = channel.logoUrl,
                cornerRadius = 8.dp,
                padding = 4.dp,
                monogramOnly = LocalLowPowerMode.current,
                modifier = Modifier.size(width = 48.dp, height = 34.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isActive || isFocused) colors.primary else colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${channel.countryFlag} ${channel.country} • ${channel.category}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isLocked) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = stringResource(R.string.badge_premium),
                    tint = colors.secondary,
                    modifier = Modifier.size(16.dp),
                )
            } else if (isActive) {
                PlayingEqualizerBars(barColor = colors.primary)
            }
        }
    }
}
