package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.IptvChannel
import com.example.ui.theme.LocalIsTvTheme
import com.example.ui.theme.LiveCrimson

@Composable
fun ChannelGridCard(
    channel: IptvChannel,
    isActive: Boolean,
    isFavorite: Boolean,
    isLocked: Boolean = false,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lowPower = LocalLowPowerMode.current
    val isTv = LocalIsTvTheme.current
    val colors = MaterialTheme.colorScheme
    var isFocused by remember { mutableStateOf(false) }

    val borderColor = when {
        isFocused -> colors.primary
        isActive -> colors.primary.copy(alpha = 0.85f)
        else -> colors.outline
    }
    val bgColor = when {
        isFocused -> colors.surfaceContainerHighest
        isActive -> colors.surfaceContainerHigh
        else -> colors.surface
    }
    val cardRadius = if (isTv) 12.dp else 16.dp
    val favIcon = if (isTv) {
        if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline
    } else {
        if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
    }
    val favTint = when {
        isFavorite && isTv -> colors.secondary
        isFavorite -> LiveCrimson
        else -> colors.onSurfaceVariant.copy(alpha = 0.72f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isFocused && !lowPower) {
                    Modifier.graphicsLayer {
                        scaleX = 1.03f
                        scaleY = 1.03f
                    }
                } else {
                    Modifier
                }
            )
            .onFocusChanged { isFocused = it.isFocused }
            .testTag("channel_card_${channel.number}")
            .clip(RoundedCornerShape(cardRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(cardRadius),
        color = bgColor,
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else if (isActive) 1.5.dp else 1.dp,
            color = borderColor,
        ),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ChannelLogo(
                    name = channel.name,
                    logoUrl = channel.logoUrl,
                    cornerRadius = if (isTv) 8.dp else 12.dp,
                    padding = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f),
                )

                // Channel number pill at top-left
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.background.copy(alpha = 0.86f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = channel.number.toString().padStart(2, '0'),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isActive || isFocused) colors.primary else colors.onBackground,
                    )
                }

                // Premium lock badge at top-end when channel requires active subscription
                if (isLocked) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.secondary.copy(alpha = 0.24f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = stringResource(R.string.badge_premium),
                            tint = colors.secondary,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = stringResource(R.string.badge_premium),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondary,
                        )
                    }
                }

                // Active equalizer / live badge at bottom-right
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.background.copy(alpha = 0.9f))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        PlayingEqualizerBars(barColor = colors.primary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isTv) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = if (isActive || isFocused) colors.primary else colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${channel.countryFlag} ${channel.country} • ${channel.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("fav_button_${channel.number}"),
                ) {
                    Icon(
                        imageVector = favIcon,
                        contentDescription = stringResource(
                            if (isFavorite) R.string.action_favorite_remove else R.string.action_favorite_add
                        ),
                        tint = favTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ChannelListRow(
    channel: IptvChannel,
    isActive: Boolean,
    isFavorite: Boolean,
    isLocked: Boolean = false,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = LocalIsTvTheme.current
    val colors = MaterialTheme.colorScheme
    var isFocused by remember { mutableStateOf(false) }

    val borderColor = when {
        isFocused -> colors.primary
        isActive -> colors.primary.copy(alpha = 0.85f)
        else -> colors.outline
    }
    val bgColor = when {
        isFocused -> colors.surfaceContainerHighest
        isActive -> colors.surfaceContainerHigh
        else -> colors.surface
    }
    val rowRadius = if (isTv) 10.dp else 14.dp
    val favIcon = if (isTv) {
        if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline
    } else {
        if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
    }
    val favTint = when {
        isFavorite && isTv -> colors.secondary
        isFavorite -> LiveCrimson
        else -> colors.onSurfaceVariant.copy(alpha = 0.72f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused }
            .testTag("channel_row_${channel.number}")
            .clip(RoundedCornerShape(rowRadius))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(rowRadius),
        color = bgColor,
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else if (isActive) 1.5.dp else 1.dp,
            color = borderColor,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, top = if (isTv) 7.dp else 8.dp, bottom = if (isTv) 7.dp else 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isTv) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isActive || isFocused) colors.primary.copy(alpha = 0.18f)
                            else colors.background.copy(alpha = 0.55f)
                        )
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = channel.number.toString().padStart(2, '0'),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isActive || isFocused) colors.primary else colors.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            } else {
                Text(
                    text = channel.number.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActive) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.width(42.dp),
                )
            }

            ChannelLogo(
                name = channel.name,
                logoUrl = channel.logoUrl,
                cornerRadius = if (isTv) 8.dp else 10.dp,
                padding = 4.dp,
                modifier = Modifier.size(width = if (isTv) 54.dp else 62.dp, height = if (isTv) 38.dp else 42.dp),
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (isTv && (isActive || isFocused)) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    color = if (isActive || isFocused) colors.primary else colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${channel.countryFlag} ${channel.country} • ${channel.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (channel.userAgent != null) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant.copy(alpha = 0.6f),
                        )
                        Text(
                            text = "HLS",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondary,
                        )
                    }
                }
            }

            if (isLocked) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = stringResource(R.string.badge_premium),
                    tint = colors.secondary,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(16.dp),
                )
            } else if (isActive) {
                PlayingEqualizerBars(
                    barColor = colors.primary,
                    modifier = Modifier.padding(end = 6.dp),
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("fav_row_button_${channel.number}"),
            ) {
                Icon(
                    imageVector = favIcon,
                    contentDescription = stringResource(
                        if (isFavorite) R.string.action_favorite_remove else R.string.action_favorite_add
                    ),
                    tint = favTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Ultra-lightweight Televizo-style flat channel row designed specifically for Android TV boxes.
 * Avoids Surface elevation, BorderStroke allocations, shadows, and graphicsLayer transforms so
 * scrolling 500+ channels stays instant and crash-free even on 1 GB RAM Mali-400/450 boxes.
 */
@Composable
fun TvTelevizoChannelRow(
    channel: IptvChannel,
    isActive: Boolean,
    isFavorite: Boolean,
    isLocked: Boolean = false,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var isFocused by remember { mutableStateOf(false) }

    val rowBg = when {
        isFocused -> colors.primaryContainer.copy(alpha = 0.42f)
        isActive -> colors.surfaceContainerHigh
        else -> colors.background
    }
    val nameColor = when {
        isFocused -> androidx.compose.ui.graphics.Color.White
        isActive -> colors.primary
        else -> colors.onBackground
    }
    val numColor = when {
        isFocused -> androidx.compose.ui.graphics.Color.White
        isActive -> colors.primary
        else -> colors.onSurfaceVariant
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(rowBg)
                .onFocusChanged { isFocused = it.isFocused }
                .clickable(onClick = onClick)
                .testTag("channel_row_${channel.number}"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Crisp left Televizo-style focus/active bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(52.dp)
                    .background(
                        when {
                            isFocused -> colors.primary
                            isActive -> colors.primary.copy(alpha = 0.72f)
                            else -> androidx.compose.ui.graphics.Color.Transparent
                        }
                    )
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = channel.number.toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isActive || isFocused) FontWeight.Bold else FontWeight.Medium,
                ),
                color = numColor,
                maxLines = 1,
                modifier = Modifier.width(34.dp),
            )

            ChannelLogo(
                name = channel.name,
                logoUrl = channel.logoUrl,
                cornerRadius = 5.dp,
                padding = 2.dp,
                modifier = Modifier.size(width = 46.dp, height = 30.dp),
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isActive || isFocused) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = nameColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${channel.countryFlag} ${channel.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isFocused) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f) else colors.onSurfaceVariant,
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
                        .padding(end = 4.dp)
                        .size(15.dp),
                )
            } else if (isActive) {
                Box(
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(8.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(colors.primary),
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("fav_row_button_${channel.number}"),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = stringResource(
                        if (isFavorite) R.string.action_favorite_remove else R.string.action_favorite_add
                    ),
                    tint = when {
                        isFavorite -> colors.secondary
                        isFocused -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f)
                        else -> colors.onSurfaceVariant.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.size(18.dp),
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
}

