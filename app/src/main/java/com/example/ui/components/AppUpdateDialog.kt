package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.LiveCrimson
import com.example.util.AppUpdater
import com.example.util.UpdateDownloadState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun AppUpdateDialog(
    versionName: String,
    changelog: String,
    downloadUrl: String,
    onDismissLater: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = MaterialTheme.colorScheme

    var downloadState by remember { mutableStateOf<UpdateDownloadState>(UpdateDownloadState.Idle) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var awaitingPermissionFile by remember { mutableStateOf<File?>(null) }
    var permissionHintVisible by remember { mutableStateOf(false) }

    fun installOrRequestPermission(file: File) {
        if (AppUpdater.canRequestPackageInstalls(context)) {
            permissionHintVisible = false
            awaitingPermissionFile = null
            AppUpdater.launchPackageInstaller(context, file)
        } else {
            awaitingPermissionFile = file
            permissionHintVisible = true
            AppUpdater.openInstallPermissionSettings(context)
        }
    }

    // Automatically launch Android Package Installer right after user grants unknown-sources permission
    DisposableEffect(lifecycleOwner, awaitingPermissionFile) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val pending = awaitingPermissionFile
                if (pending != null && AppUpdater.canRequestPackageInstalls(context)) {
                    awaitingPermissionFile = null
                    permissionHintVisible = false
                    AppUpdater.launchPackageInstaller(context, pending)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(downloadState) {
        val ready = downloadState as? UpdateDownloadState.ReadyToInstall
        if (ready != null && awaitingPermissionFile == null) {
            installOrRequestPermission(ready.apkFile)
        }
    }

    fun startDownload() {
        downloadJob?.cancel()
        permissionHintVisible = false
        downloadJob = scope.launch {
            AppUpdater.downloadApk(context, downloadUrl).collect { state ->
                downloadState = state
            }
        }
    }

    val isDownloading = downloadState is UpdateDownloadState.Downloading
    val readyFile = (downloadState as? UpdateDownloadState.ReadyToInstall)?.apkFile
    val errorText = (downloadState as? UpdateDownloadState.Error)?.message

    Dialog(
        onDismissRequest = {
            if (!isDownloading) onDismissLater()
        },
        properties = DialogProperties(
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = !isDownloading,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surfaceContainerLow,
            border = BorderStroke(1.5.dp, colors.primary.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_update_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SystemUpdate,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.update_dialog_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onBackground,
                        )
                        if (versionName.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.update_version_badge, versionName),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.primary,
                            )
                        }
                    }
                }

                // Release notes / bug fixes
                val notes = changelog.trim().ifBlank { stringResource(R.string.update_default_changelog) }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.background.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.update_changelog_header),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.secondary,
                        )
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onBackground,
                        )
                    }
                }

                // Live download progress bar
                if (downloadState is UpdateDownloadState.Downloading) {
                    val dl = downloadState as UpdateDownloadState.Downloading
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (dl.percent != null) {
                            LinearProgressIndicator(
                                progress = { (dl.percent / 100f).coerceIn(0f, 1f) },
                                color = colors.primary,
                                trackColor = colors.outline,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        } else {
                            LinearProgressIndicator(
                                color = colors.primary,
                                trackColor = colors.outline,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }
                        val sizeText = if (dl.totalMb != null && dl.percent != null) {
                            String.format(Locale.US, "%d%%  •  %.1f / %.1f MB", dl.percent, dl.downloadedMb, dl.totalMb)
                        } else {
                            String.format(Locale.US, "%.1f MB", dl.downloadedMb)
                        }
                        Text(
                            text = stringResource(R.string.update_downloading_progress, sizeText),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }

                if (permissionHintVisible && readyFile != null) {
                    Text(
                        text = stringResource(R.string.update_permission_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondary,
                    )
                }

                if (errorText != null) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = LiveCrimson,
                    )
                }

                // Action buttons (D-pad focusable for TV!)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    var installFocused by remember { mutableStateOf(false) }
                    Button(
                        onClick = {
                            if (readyFile != null) {
                                installOrRequestPermission(readyFile)
                            } else {
                                startDownload()
                            }
                        },
                        enabled = !isDownloading,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryContainer),
                        border = if (installFocused) BorderStroke(2.5.dp, Color.White) else null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .onFocusChanged { installFocused = it.isFocused }
                            .testTag("update_download_button"),
                    ) {
                        Icon(
                            imageVector = if (readyFile != null) Icons.Filled.InstallMobile else Icons.Filled.Download,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                when {
                                    isDownloading -> R.string.update_downloading_short
                                    readyFile != null -> R.string.update_install_now
                                    else -> R.string.update_action_download
                                }
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }

                    var laterFocused by remember { mutableStateOf(false) }
                    OutlinedButton(
                        onClick = {
                            downloadJob?.cancel()
                            onDismissLater()
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (laterFocused) 2.dp else 1.dp,
                            color = if (laterFocused) colors.primary else colors.outline,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .onFocusChanged { laterFocused = it.isFocused }
                            .testTag("update_later_button"),
                    ) {
                        Text(
                            text = stringResource(
                                if (isDownloading) R.string.action_cancel else R.string.update_action_later
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (laterFocused) colors.primary else colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
