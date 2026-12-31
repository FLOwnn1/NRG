package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.ChannelOverride
import com.example.data.model.normalizeChannelKey
import com.example.data.model.shortDeviceCode
import com.example.ui.theme.BroadcastBlue
import com.example.ui.theme.BroadcastSky
import com.example.ui.theme.FlameAmber
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class TvDevicePickerEntry(
    val deviceId: String,
    val label: String,
    val ownerEmail: String,
    val leftPercent: Int,
    val rightPercent: Int,
    val topPercent: Int,
    val bottomPercent: Int,
) {
    val hasOverscan: Boolean
        get() = leftPercent > 0 || rightPercent > 0 || topPercent > 0 || bottomPercent > 0
}

enum class AdminServerSection(val label: String) {
    UPDATE("Yeniləmə"),
    SERVER("Server"),
    TV_SCREEN("TV Ekran"),
    CHANNELS("Kanallar"),
}

fun LazyListScope.adminServersTabContent(
    section: AdminServerSection,
    globalSettings: AppSettings,
    overrides: List<ChannelOverride>,
    tvDevices: List<TvDevicePickerEntry>,
    availableChannelNames: List<String>,
    isBusy: Boolean,
    isUpdateBusy: Boolean,
    updateStatus: Pair<Boolean, String>?,
    busyIds: Set<String>,
    onPublishRemotePlaylist: (url: String, label: String) -> Unit,
    onSaveOverride: (name: String, url: String, disabled: Boolean, note: String, onDone: () -> Unit) -> Unit,
    onAddCustomChannel: (
        name: String,
        url: String,
        country: String,
        category: String,
        logoUrl: String,
        note: String,
        onDone: () -> Unit,
    ) -> Unit,
    onSaveTvOverscan: (
        deviceId: String,
        label: String,
        ownerEmail: String,
        leftPercent: Int,
        rightPercent: Int,
        topPercent: Int,
        bottomPercent: Int,
    ) -> Unit,
    onPublishAppUpdate: (
        versionCode: Int,
        versionName: String,
        mobileUrl: String,
        tvUrl: String,
        changelog: String,
    ) -> Unit,
    onDeleteOverride: (ChannelOverride) -> Unit,
) {
    when (section) {
        AdminServerSection.UPDATE -> {
            item(key = "admin_app_update_card") {
                AdminAppUpdateCard(
                    globalSettings = globalSettings,
                    isBusy = isUpdateBusy,
                    statusMessage = updateStatus,
                    onPublish = onPublishAppUpdate,
                )
            }
        }
        AdminServerSection.SERVER -> {
            item(key = "admin_remote_m3u_card") {
                AdminRemotePlaylistCard(
                    globalSettings = globalSettings,
                    isBusy = isBusy,
                    onPublish = onPublishRemotePlaylist,
                )
            }
        }
        AdminServerSection.TV_SCREEN -> {
            item(key = "admin_tv_overscan_card") {
                AdminTvOverscanCard(
                    devices = tvDevices,
                    isBusy = isBusy,
                    onSave = onSaveTvOverscan,
                )
            }
        }
        AdminServerSection.CHANNELS -> {
            item(key = "admin_add_channel_card") {
                AdminAddChannelCard(
                    isBusy = isBusy,
                    onAdd = onAddCustomChannel,
                )
            }

            item(key = "admin_hotfix_form_card") {
                AdminChannelHotfixCard(
                    availableChannelNames = availableChannelNames,
                    isBusy = isBusy,
                    onSave = onSaveOverride,
                )
            }

            if (overrides.isEmpty()) {
                item(key = "admin_hotfix_empty") {
                    AdminServersEmptyCard(stringResource(R.string.admin_hotfix_empty))
                }
            } else {
                items(overrides, key = { "ov_${it.id}" }) { ov ->
                    AdminOverrideItemCard(
                        override = ov,
                        isBusy = ov.id in busyIds,
                        onDelete = { onDeleteOverride(ov) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminTvOverscanCard(
    devices: List<TvDevicePickerEntry>,
    isBusy: Boolean,
    onSave: (
        deviceId: String,
        label: String,
        ownerEmail: String,
        leftPercent: Int,
        rightPercent: Int,
        topPercent: Int,
        bottomPercent: Int,
    ) -> Unit,
) {
    var selectedDeviceId by remember { mutableStateOf(devices.firstOrNull()?.deviceId.orEmpty()) }
    val selectedDevice = devices.firstOrNull { it.deviceId == selectedDeviceId } ?: devices.firstOrNull()
    val currentL = (selectedDevice?.leftPercent ?: 0).coerceIn(0, 20)
    val currentR = (selectedDevice?.rightPercent ?: 0).coerceIn(0, 20)
    val currentT = (selectedDevice?.topPercent ?: 0).coerceIn(0, 20)
    val currentB = (selectedDevice?.bottomPercent ?: 0).coerceIn(0, 20)
    var draftL by remember { mutableIntStateOf(currentL) }
    var draftR by remember { mutableIntStateOf(currentR) }
    var draftT by remember { mutableIntStateOf(currentT) }
    var draftB by remember { mutableIntStateOf(currentB) }
    val presets = remember { listOf(0, 2, 4, 6, 8, 10, 15, 20) }

    LaunchedEffect(devices) {
        if (selectedDeviceId.isBlank() || devices.none { it.deviceId == selectedDeviceId }) {
            selectedDeviceId = devices.firstOrNull()?.deviceId.orEmpty()
        }
    }

    LaunchedEffect(selectedDevice?.deviceId, currentL, currentR, currentT, currentB) {
        draftL = currentL
        draftR = currentR
        draftT = currentT
        draftB = currentB
    }

    val hasAnyCurrent = currentL > 0 || currentR > 0 || currentT > 0 || currentB > 0
    val hasAnyDraft = draftL > 0 || draftR > 0 || draftT > 0 || draftB > 0
    val hasUnsavedChanges = draftL != currentL || draftR != currentR || draftT != currentT || draftB != currentB

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Tv,
                    contentDescription = null,
                    tint = SignalEmerald,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.admin_tv_overscan_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    if (selectedDevice != null) {
                        Text(
                            text = "${selectedDevice.label} (#${shortDeviceCode(selectedDevice.deviceId)}) • L:$currentL% R:$currentR% T:$currentT% B:$currentB%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasAnyCurrent) SignalEmerald else TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.admin_tv_overscan_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            if (devices.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.admin_tv_overscan_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.admin_tv_overscan_pick_label),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextSecondary,
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    devices.forEach { device ->
                        val isSelected = selectedDevice?.deviceId == device.deviceId
                        val code = shortDeviceCode(device.deviceId)
                        Surface(
                            onClick = { selectedDeviceId = device.deviceId },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) SignalEmerald.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.25f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) SignalEmerald else HairlineBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_tv_device_$code"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tv,
                                    contentDescription = null,
                                    tint = if (isSelected) SignalEmerald else TextSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${device.label} (#$code)",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (device.ownerEmail.isNotBlank()) {
                                        Text(
                                            text = device.ownerEmail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (device.hasOverscan) {
                                        SignalEmerald.copy(alpha = 0.2f)
                                    } else {
                                        HairlineBorder.copy(alpha = 0.4f)
                                    },
                                ) {
                                    Text(
                                        text = if (device.hasOverscan) {
                                            "L:${device.leftPercent} R:${device.rightPercent} Ü:${device.topPercent} A:${device.bottomPercent}"
                                        } else {
                                            "0%"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (device.hasOverscan) SignalEmerald else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Live 16:9 visual preview showing independent Left, Right, Top, and Bottom edges
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .background(Color.Black, RoundedCornerShape(10.dp))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    val padL = maxWidth * (draftL / 100f)
                    val padR = maxWidth * (draftR / 100f)
                    val padT = maxHeight * (draftT / 100f)
                    val padB = maxHeight * (draftB / 100f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = padL, end = padR, top = padT, bottom = padB)
                            .background(BroadcastBlue.copy(alpha = 0.28f), RoundedCornerShape(6.dp))
                            .border(1.5.dp, SignalEmerald, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (!hasAnyDraft) {
                                "Tam ekran (0%)"
                            } else {
                                "← $draftL%  $draftR% →  •  ↑ $draftT%  $draftB% ↓"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }

                // Group 1: Left / Right (Soldan / Sağdan)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "↔  " + stringResource(R.string.admin_tv_overscan_group_h),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = BroadcastSky,
                        )
                        OverscanEdgeControl(
                            title = stringResource(R.string.admin_tv_overscan_left),
                            value = draftL,
                            presets = presets,
                            isBusy = isBusy,
                            tagPrefix = "left",
                            onChange = { draftL = it },
                        )
                        OverscanEdgeControl(
                            title = stringResource(R.string.admin_tv_overscan_right),
                            value = draftR,
                            presets = presets,
                            isBusy = isBusy,
                            tagPrefix = "right",
                            onChange = { draftR = it },
                        )
                    }
                }

                // Group 2: Up / Down (Yuxarıdan / Aşağıdan)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "↕  " + stringResource(R.string.admin_tv_overscan_group_v),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = SignalEmerald,
                        )
                        OverscanEdgeControl(
                            title = stringResource(R.string.admin_tv_overscan_top),
                            value = draftT,
                            presets = presets,
                            isBusy = isBusy,
                            tagPrefix = "top",
                            onChange = { draftT = it },
                        )
                        OverscanEdgeControl(
                            title = stringResource(R.string.admin_tv_overscan_bottom),
                            value = draftB,
                            presets = presets,
                            isBusy = isBusy,
                            tagPrefix = "bottom",
                            onChange = { draftB = it },
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.admin_tv_overscan_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )

                val target = selectedDevice
                if (target != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                onSave(
                                    target.deviceId,
                                    target.label,
                                    target.ownerEmail,
                                    draftL,
                                    draftR,
                                    draftT,
                                    draftB,
                                )
                            },
                            enabled = !isBusy && hasUnsavedChanges,
                            colors = ButtonDefaults.buttonColors(containerColor = SignalEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_tv_overscan_save_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.admin_tv_overscan_save),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (hasAnyCurrent || hasAnyDraft) {
                            OutlinedButton(
                                onClick = {
                                    draftL = 0
                                    draftR = 0
                                    draftT = 0
                                    draftB = 0
                                    onSave(target.deviceId, target.label, target.ownerEmail, 0, 0, 0, 0)
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("admin_tv_overscan_reset_button"),
                            ) {
                                Text(
                                    text = "0%",
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverscanEdgeControl(
    title: String,
    value: Int,
    presets: List<Int>,
    isBusy: Boolean,
    tagPrefix: String,
    onChange: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
            )
            Text(
                text = "$value%",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = BroadcastSky,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = { onChange((value - 1).coerceAtLeast(0)) },
                enabled = !isBusy && value > 0,
                modifier = Modifier.testTag("admin_tv_overscan_${tagPrefix}_minus"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Azalt",
                    tint = TextPrimary,
                )
            }
            Slider(
                value = value.toFloat(),
                onValueChange = { onChange(kotlin.math.round(it).toInt().coerceIn(0, 20)) },
                valueRange = 0f..20f,
                steps = 19,
                enabled = !isBusy,
                colors = SliderDefaults.colors(
                    thumbColor = SignalEmerald,
                    activeTrackColor = SignalEmerald,
                    inactiveTrackColor = HairlineBorder,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("admin_tv_overscan_${tagPrefix}_slider"),
            )
            IconButton(
                onClick = { onChange((value + 1).coerceAtMost(20)) },
                enabled = !isBusy && value < 20,
                modifier = Modifier.testTag("admin_tv_overscan_${tagPrefix}_plus"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Artır",
                    tint = TextPrimary,
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(presets) { preset ->
                val selected = value == preset
                FilterChip(
                    selected = selected,
                    onClick = { onChange(preset) },
                    label = {
                        Text(
                            text = "$preset%",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SignalEmerald.copy(alpha = 0.22f),
                        selectedLabelColor = SignalEmerald,
                        labelColor = TextSecondary,
                    ),
                    modifier = Modifier.testTag("admin_tv_overscan_${tagPrefix}_chip_$preset"),
                )
            }
        }
    }
}

@Composable
private fun AdminAppUpdateCard(
    globalSettings: AppSettings,
    isBusy: Boolean,
    statusMessage: Pair<Boolean, String>?,
    onPublish: (
        versionCode: Int,
        versionName: String,
        mobileUrl: String,
        tvUrl: String,
        changelog: String,
    ) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var lastSyncedCode by remember { mutableIntStateOf(-1) }
    var codeInput by remember {
        mutableStateOf(
            if (globalSettings.latestVersionCode > 0) globalSettings.latestVersionCode.toString() else "21"
        )
    }
    var nameInput by remember { mutableStateOf(globalSettings.latestVersionName.ifBlank { "2.1" }) }
    var mobileUrlInput by remember { mutableStateOf(globalSettings.updateMobileUrl) }
    var tvUrlInput by remember { mutableStateOf(globalSettings.updateTvUrl) }
    var changelogInput by remember { mutableStateOf(globalSettings.updateChangelog) }
    var localError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(
        globalSettings.latestVersionCode,
        globalSettings.latestVersionName,
        globalSettings.updateMobileUrl,
        globalSettings.updateTvUrl,
        globalSettings.updateChangelog,
    ) {
        if (globalSettings.latestVersionCode > 0 && globalSettings.latestVersionCode != lastSyncedCode) {
            lastSyncedCode = globalSettings.latestVersionCode
            codeInput = globalSettings.latestVersionCode.toString()
            nameInput = globalSettings.latestVersionName.ifBlank { globalSettings.latestVersionCode.toString() }
            mobileUrlInput = globalSettings.updateMobileUrl
            tvUrlInput = globalSettings.updateTvUrl
            changelogInput = globalSettings.updateChangelog
        }
    }

    val cleanMobile = mobileUrlInput.trim()
    val cleanTv = tvUrlInput.trim()
    val mobileValid = cleanMobile.isEmpty() || cleanMobile.startsWith("http://", ignoreCase = true) || cleanMobile.startsWith("https://", ignoreCase = true)
    val tvValid = cleanTv.isEmpty() || cleanTv.startsWith("http://", ignoreCase = true) || cleanTv.startsWith("https://", ignoreCase = true)
    val parsedCode = codeInput.trim().toIntOrNull() ?: 0
    val isLive = globalSettings.latestVersionCode > 0
    val hasLiveMobile = globalSettings.updateUrlFor(isTvEdition = false).isNotEmpty()
    val hasLiveTv = globalSettings.updateUrlFor(isTvEdition = true).isNotEmpty()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, if (isLive) SignalEmerald.copy(alpha = 0.55f) else BroadcastSky.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    tint = if (isLive) SignalEmerald else BroadcastSky,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.admin_update_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    if (isLive) {
                        val targets = buildList {
                            if (hasLiveMobile) add("Mobil ✓")
                            if (hasLiveTv) add("TV ✓")
                        }.joinToString(" • ").ifBlank { "Link yoxdur" }
                        Text(
                            text = "Hamıya paylaşılır: v${globalSettings.latestVersionName} (#${globalSettings.latestVersionCode}) • $targets",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = SignalEmerald,
                        )
                    } else {
                        Text(
                            text = "Hazırda aktiv yeniləmə bildirişi yoxdur",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.admin_update_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = it.filter { ch -> ch.isDigit() }.take(6)
                        localError = null
                    },
                    label = { Text(stringResource(R.string.admin_update_code_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BroadcastSky,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_update_code_input"),
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        nameInput = it.take(24)
                        localError = null
                    },
                    label = { Text(stringResource(R.string.admin_update_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BroadcastSky,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_update_name_input"),
                )
            }

            OutlinedTextField(
                value = mobileUrlInput,
                onValueChange = {
                    mobileUrlInput = it
                    localError = null
                },
                label = { Text(stringResource(R.string.admin_update_mobile_url_label)) },
                placeholder = { Text("https://.../NRG-Mobile-v2.1.apk", color = TextMuted) },
                isError = !mobileValid,
                supportingText = if (!mobileValid) {
                    { Text("Link http:// və ya https:// ilə başlamalıdır", color = LiveCrimson) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BroadcastSky,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_update_mobile_url_input"),
            )

            OutlinedTextField(
                value = tvUrlInput,
                onValueChange = {
                    tvUrlInput = it
                    localError = null
                },
                label = { Text(stringResource(R.string.admin_update_tv_url_label)) },
                placeholder = { Text("https://.../NRG-TV-v2.1.apk", color = TextMuted) },
                isError = !tvValid,
                supportingText = if (!tvValid) {
                    { Text("Link http:// və ya https:// ilə başlamalıdır", color = LiveCrimson) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BroadcastSky,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_update_tv_url_input"),
            )

            OutlinedTextField(
                value = changelogInput,
                onValueChange = {
                    changelogInput = it.take(2000)
                    localError = null
                },
                label = { Text(stringResource(R.string.admin_update_changelog_label)) },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BroadcastSky,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_update_changelog_input"),
            )

            val bannerError = localError ?: statusMessage?.takeIf { !it.first }?.second
            val bannerSuccess = statusMessage?.takeIf { it.first && localError == null }?.second
            if (bannerError != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LiveCrimson.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = bannerError,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = LiveCrimson,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            } else if (bannerSuccess != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SignalEmerald.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = bannerSuccess,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = SignalEmerald,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        when {
                            parsedCode <= 0 -> {
                                localError = "Düzgün versiya kodu yazın (məs: 22)."
                            }
                            cleanMobile.isEmpty() && cleanTv.isEmpty() -> {
                                localError = "Ən azı bir APK linki daxil edin (Mobil və ya TV)."
                            }
                            !mobileValid -> {
                                localError = "Mobil APK linki http:// və ya https:// ilə başlamalıdır."
                            }
                            !tvValid -> {
                                localError = "TV APK linki http:// və ya https:// ilə başlamalıdır."
                            }
                            else -> {
                                localError = null
                                onPublish(
                                    parsedCode,
                                    nameInput.trim().ifBlank { parsedCode.toString() },
                                    cleanMobile,
                                    cleanTv,
                                    changelogInput.trim(),
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_update_publish_button"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Yayımlanır...",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                        )
                    } else {
                        Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.admin_update_publish_button),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (isLive) {
                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            localError = null
                            lastSyncedCode = 0
                            onPublish(0, "", "", "", "")
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_update_clear_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.admin_update_clear_button),
                            color = TextSecondary,
                        )
                    }
                }
            }

            Text(
                text = "Qeyd: Bildirişin görünməsi üçün versiya kodu cihazdakı versiyadan böyük olmalıdır (hazırda v2.1 = 21, yeni üçün 22 yazın).",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }
    }
}

@Composable
private fun AdminRemotePlaylistCard(
    globalSettings: AppSettings,
    isBusy: Boolean,
    onPublish: (url: String, label: String) -> Unit,
) {
    var urlInput by remember { mutableStateOf(globalSettings.remotePlaylistUrl) }
    var labelInput by remember { mutableStateOf(globalSettings.remotePlaylistLabel) }

    LaunchedEffect(globalSettings.remotePlaylistUrl, globalSettings.remotePlaylistLabel, globalSettings.remotePlaylistVersion) {
        if (urlInput.isBlank() && globalSettings.remotePlaylistUrl.isNotBlank()) {
            urlInput = globalSettings.remotePlaylistUrl
        }
        if (labelInput.isBlank() && globalSettings.remotePlaylistLabel.isNotBlank()) {
            labelInput = globalSettings.remotePlaylistLabel
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, BroadcastSky.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudSync,
                    contentDescription = null,
                    tint = BroadcastSky,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.admin_remote_m3u_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    Text(
                        text = stringResource(R.string.admin_remote_current_version, globalSettings.remotePlaylistVersion),
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalEmerald,
                    )
                }
            }

            Text(
                text = stringResource(R.string.admin_remote_m3u_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = { Text(stringResource(R.string.admin_remote_url_label)) },
                placeholder = { Text("https://raw.githubusercontent.com/.../playlist.m3u", color = TextMuted) },
                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null, tint = BroadcastSky) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BroadcastSky,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_remote_url_input"),
            )

            OutlinedTextField(
                value = labelInput,
                onValueChange = { labelInput = it },
                label = { Text(stringResource(R.string.admin_remote_label_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BroadcastSky,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_remote_label_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onPublish(urlInput.trim(), labelInput.trim()) },
                    enabled = !isBusy && urlInput.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastBlue),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_remote_publish_button"),
                ) {
                    Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.admin_remote_publish_button),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (globalSettings.remotePlaylistUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            urlInput = ""
                            labelInput = ""
                            onPublish("", "")
                        },
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, HairlineBorder),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_remote_clear_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RestartAlt,
                            contentDescription = stringResource(R.string.admin_remote_clear_button),
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAddChannelCard(
    isBusy: Boolean,
    onAdd: (
        name: String,
        url: String,
        country: String,
        category: String,
        logoUrl: String,
        note: String,
        onDone: () -> Unit,
    ) -> Unit,
) {
    val countries = remember { listOf("Azərbaycan", "Türkiyə", "Rusiya", "Beynəlxalq") }
    val categories = remember { listOf("Ümumi", "Xəbər", "İdman", "Film / Dizi", "Uşaq", "Musiqi", "Mədəniyyət") }
    var nameInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var logoInput by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf(countries.first()) }
    var selectedCategory by remember { mutableStateOf(categories.first()) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.50f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.AddCircle,
                    contentDescription = null,
                    tint = SignalEmerald,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = stringResource(R.string.admin_add_channel_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
            }

            Text(
                text = stringResource(R.string.admin_add_channel_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text(stringResource(R.string.admin_add_channel_name_label)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SignalEmerald,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_add_channel_name_input"),
            )

            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = { Text(stringResource(R.string.admin_add_channel_url_label)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SignalEmerald,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_add_channel_url_input"),
            )

            OutlinedTextField(
                value = logoInput,
                onValueChange = { logoInput = it },
                label = { Text(stringResource(R.string.admin_add_channel_logo_label)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SignalEmerald,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_add_channel_logo_input"),
            )

            Text(
                text = stringResource(R.string.admin_add_channel_country_label),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(countries) { country ->
                    FilterChip(
                        selected = selectedCountry == country,
                        onClick = { selectedCountry = country },
                        label = { Text(country, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BroadcastBlue.copy(alpha = 0.25f),
                            selectedLabelColor = BroadcastSky,
                        ),
                    )
                }
            }

            Text(
                text = stringResource(R.string.admin_add_channel_category_label),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SignalEmerald.copy(alpha = 0.22f),
                            selectedLabelColor = SignalEmerald,
                        ),
                    )
                }
            }

            Button(
                onClick = {
                    onAdd(
                        nameInput.trim(),
                        urlInput.trim(),
                        selectedCountry,
                        selectedCategory,
                        logoInput.trim(),
                        "",
                    ) {
                        nameInput = ""
                        urlInput = ""
                        logoInput = ""
                    }
                },
                enabled = !isBusy && nameInput.trim().isNotEmpty() && urlInput.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = BroadcastBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_add_channel_submit_button"),
            ) {
                Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.admin_add_channel_button),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun AdminChannelHotfixCard(
    availableChannelNames: List<String>,
    isBusy: Boolean,
    onSave: (name: String, url: String, disabled: Boolean, note: String, onDone: () -> Unit) -> Unit,
) {
    var nameInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var hideChannel by remember { mutableStateOf(false) }

    val matchingSuggestions = remember(nameInput, availableChannelNames) {
        val q = normalizeChannelKey(nameInput)
        if (q.length < 2) emptyList()
        else availableChannelNames
            .filter { normalizeChannelKey(it).contains(q) && normalizeChannelKey(it) != q }
            .take(8)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, FlameAmber.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    tint = FlameAmber,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = stringResource(R.string.admin_hotfix_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
            }

            Text(
                text = stringResource(R.string.admin_hotfix_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text(stringResource(R.string.admin_hotfix_name_label)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FlameAmber,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_hotfix_name_input"),
            )

            if (matchingSuggestions.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.admin_hotfix_pick_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(matchingSuggestions) { suggestion ->
                            FilterChip(
                                selected = false,
                                onClick = { nameInput = suggestion },
                                label = { Text(suggestion, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                }
            }

            if (!hideChannel) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text(stringResource(R.string.admin_hotfix_url_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FlameAmber,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_hotfix_url_input"),
                )
            }

            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it },
                label = { Text(stringResource(R.string.admin_hotfix_note_label)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FlameAmber,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.admin_hotfix_disable_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = hideChannel,
                    onCheckedChange = { hideChannel = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = LiveCrimson),
                    modifier = Modifier.testTag("admin_hotfix_disable_switch"),
                )
            }

            Button(
                onClick = {
                    onSave(
                        nameInput.trim(),
                        urlInput.trim(),
                        hideChannel,
                        noteInput.trim(),
                    ) {
                        nameInput = ""
                        urlInput = ""
                        noteInput = ""
                        hideChannel = false
                    }
                },
                enabled = !isBusy && nameInput.trim().isNotEmpty() && (hideChannel || urlInput.trim().isNotEmpty()),
                colors = ButtonDefaults.buttonColors(containerColor = SignalEmerald),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_hotfix_save_button"),
            ) {
                Text(
                    text = stringResource(R.string.admin_hotfix_save_button),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun AdminOverrideItemCard(
    override: ChannelOverride,
    isBusy: Boolean,
    onDelete: () -> Unit,
) {
    val badgeColor = when {
        override.disabled -> LiveCrimson
        override.isNew -> BroadcastSky
        else -> SignalEmerald
    }
    val badgeRes = when {
        override.disabled -> R.string.admin_hotfix_badge_hidden
        override.isNew -> R.string.admin_hotfix_badge_new
        else -> R.string.admin_hotfix_badge_url
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = override.channelName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeColor.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = stringResource(badgeRes),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (override.streamUrl.isNotBlank()) {
                    Text(
                        text = override.streamUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = BroadcastSky,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (override.note.isNotBlank()) {
                    Text(
                        text = override.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                enabled = !isBusy,
                modifier = Modifier.testTag("admin_override_delete_${override.id}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.action_close),
                    tint = LiveCrimson,
                )
            }
        }
    }
}

@Composable
private fun AdminServersEmptyCard(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(18.dp),
        )
    }
}
