package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.QualityPreset
import com.example.data.model.countryToFlag
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LocalIsTvTheme
import com.example.ui.viewmodel.IptvUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaylistScreen(
    uiState: IptvUiState,
    onSelectCountry: (String) -> Unit,
    onToggleLowPowerMode: (Boolean) -> Unit,
    onSelectQualityPreset: (QualityPreset) -> Unit,
    onRefreshServers: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isTv = LocalIsTvTheme.current || uiState.isTvEdition
    val colors = MaterialTheme.colorScheme
    val countryBreakdown = remember(uiState.channels) {
        uiState.channels
            .groupingBy { it.country }
            .eachCount()
            .entries
            .sortedWith(
                compareBy<Map.Entry<String, Int>> {
                    when (it.key) {
                        "Azərbaycan" -> 0
                        "Türkiyə" -> 1
                        "Rusiya" -> 2
                        "İngiltərə" -> 3
                        "Beynəlxalq" -> 99
                        else -> 10
                    }
                }.thenByDescending { it.value }
            )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isTv) 980.dp else 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(if (isTv) 14.dp else 18.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.primaryContainer.copy(alpha = 0.28f),
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    imageVector = if (isTv) Icons.Filled.Tune else Icons.AutoMirrored.Filled.PlaylistPlay,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.playlist_header_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.onBackground,
                                )
                                Text(
                                    text = stringResource(
                                        if (uiState.isTvEdition) R.string.app_name_tv else R.string.app_name
                                    ) + " • " +
                                        stringResource(R.string.playlist_stats_channels, uiState.channels.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (uiState.isTvDevice || uiState.isTvEdition) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.secondary.copy(alpha = 0.22f),
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (uiState.isUltraLowRam || uiState.isTvEdition) {
                                                R.string.tv_lite_badge
                                            } else {
                                                R.string.tv_mode_badge
                                            }
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.secondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatBadge(
                                icon = Icons.Filled.Tv,
                                label = stringResource(R.string.playlist_stats_channels, uiState.channels.size),
                                tint = colors.primary,
                                modifier = Modifier.weight(1f),
                            )
                            StatBadge(
                                icon = Icons.Filled.Public,
                                label = stringResource(R.string.playlist_stats_countries, countryBreakdown.size),
                                tint = colors.primary,
                                modifier = Modifier.weight(1f),
                            )
                            StatBadge(
                                icon = if (isTv) Icons.Filled.Star else Icons.Filled.Favorite,
                                label = stringResource(R.string.playlist_stats_favorites, uiState.favoriteCount),
                                tint = if (isTv) colors.secondary else LiveCrimson,
                                modifier = Modifier.weight(1f),
                            )
                            StatBadge(
                                icon = Icons.Filled.Category,
                                label = stringResource(R.string.playlist_stats_categories, uiState.categoryCount),
                                tint = colors.secondary,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.playlist_clean_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.isRemoteSynced) {
                                        stringResource(R.string.remote_sync_active_status, uiState.remoteVersion)
                                    } else {
                                        stringResource(R.string.remote_sync_builtin_status)
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (uiState.isRemoteSynced) colors.primary else colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (uiState.activeOverridesCount > 0) {
                                    Text(
                                        text = stringResource(R.string.remote_sync_hotfix_count, uiState.activeOverridesCount),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.secondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                            var syncFocused by remember { mutableStateOf(false) }
                            Button(
                                onClick = onRefreshServers,
                                enabled = !uiState.isSyncingRemote,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryContainer),
                                border = if (syncFocused) BorderStroke(2.5.dp, colors.primary) else null,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .onFocusChanged { syncFocused = it.isFocused }
                                    .testTag("refresh_servers_button"),
                            ) {
                                if (uiState.isSyncingRemote) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = stringResource(R.string.action_refresh_servers),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(if (isTv) 14.dp else 18.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Public,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = stringResource(R.string.country_section_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onBackground,
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            countryBreakdown.forEach { (country, count) ->
                                var focused by remember { mutableStateOf(false) }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (focused) colors.surfaceContainerHighest else colors.surfaceContainerHigh,
                                    border = BorderStroke(
                                        width = if (focused) 2.5.dp else 1.dp,
                                        color = if (focused) colors.primary else colors.outline,
                                    ),
                                    modifier = Modifier
                                        .onFocusChanged { focused = it.isFocused }
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectCountry(country) }
                                        .testTag("playlist_country_$country"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(text = countryToFlag(country))
                                        Text(
                                            text = country,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (focused) colors.primary else colors.onBackground,
                                        )
                                        Text(
                                            text = count.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(if (isTv) 14.dp else 18.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = stringResource(R.string.perf_section_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onBackground,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.perf_low_power_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onBackground,
                                )
                                Text(
                                    text = stringResource(R.string.perf_low_power_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.lowPowerMode,
                                onCheckedChange = onToggleLowPowerMode,
                                modifier = Modifier.testTag("low_power_mode_switch"),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.perf_default_quality),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                QualityPreset.entries.forEach { preset ->
                                    val selected = uiState.qualityPreset == preset
                                    var focused by remember { mutableStateOf(false) }
                                    Surface(
                                        onClick = { onSelectQualityPreset(preset) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            focused -> colors.surfaceContainerHighest
                                            selected -> colors.primaryContainer
                                            else -> colors.surfaceContainerHigh
                                        },
                                        border = BorderStroke(
                                            width = if (focused) 2.5.dp else 1.dp,
                                            color = if (focused || selected) colors.primary else colors.outline,
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .onFocusChanged { focused = it.isFocused }
                                            .testTag("default_quality_${preset.name.lowercase()}"),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = stringResource(preset.labelRes),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (selected || focused) Color.White else colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.isTvDevice || uiState.isUltraLowRam) {
                            Text(
                                text = stringResource(R.string.tv_ram_optimized_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondary,
                            )
                        }
                        if (uiState.isTvDevice) {
                            Text(
                                text = stringResource(R.string.tv_remote_bar_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.primary,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StatBadge(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
