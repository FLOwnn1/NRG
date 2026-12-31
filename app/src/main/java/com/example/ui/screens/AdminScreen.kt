package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.signOutWithCleanup
import com.example.data.model.CloudUiState
import com.example.data.repository.isVerifiedAdminUser
import com.example.data.repository.syncAdminLauncherIcon
import com.example.ui.theme.BroadcastBlue
import com.example.ui.theme.BroadcastSky
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AdminViewModel
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Simplified NRG Admin Panel (v2.1):
 * - All subscription / payment / user-plan management completely removed.
 * - Retains Google Sign-In admin verification, Server/Playlist publishing, Channel overrides,
 *   Per-TV Overscan margin controls, and In-App Auto-Update publishing.
 */
@Composable
fun AdminAppRoot(
    currentUser: FirebaseUser?,
    viewModel: AdminViewModel?,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(currentUser?.uid, currentUser?.email, currentUser?.isEmailVerified) {
        syncAdminLauncherIcon(context, isVerifiedAdminUser(currentUser))
    }

    LaunchedEffect(viewModel) {
        viewModel?.messages?.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        when {
            currentUser == null -> {
                AdminLoginView(
                    credentialManager = credentialManager,
                    onError = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                    modifier = Modifier.padding(innerPadding),
                )
            }

            !isVerifiedAdminUser(currentUser) -> {
                AdminUnauthorizedView(
                    email = currentUser.email.orEmpty(),
                    onSignOut = {
                        signOutWithCleanup(credentialManager, scope) {
                            scope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.msg_signed_out))
                            }
                        }
                    },
                    modifier = Modifier.padding(innerPadding),
                )
            }

            viewModel != null -> {
                AdminDashboardView(
                    adminEmail = currentUser.email.orEmpty(),
                    viewModel = viewModel,
                    onSignOut = {
                        signOutWithCleanup(credentialManager, scope) {
                            scope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.msg_signed_out))
                            }
                        }
                    },
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

@Composable
private fun AdminLoginView(
    credentialManager: CredentialManager,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SlateSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BroadcastBlue.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = stringResource(R.string.admin_app_name),
                        tint = BroadcastSky,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.admin_login_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.admin_login_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = {
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = { isLoading = false },
                            onAuthError = { msg ->
                                isLoading = false
                                onError(msg)
                            },
                            onAuthCancelled = { isLoading = false },
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastBlue),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_google_sign_in_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_sign_in_google),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminUnauthorizedView(
    email: String,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SlateSurface,
            border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = null,
                    tint = LiveCrimson,
                    modifier = Modifier.size(48.dp),
                )
                Text(
                    text = stringResource(R.string.admin_unauthorized_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )
                Text(
                    text = stringResource(R.string.admin_unauthorized_desc, email),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("unauthorized_sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_sign_out))
                }
            }
        }
    }
}

@Composable
private fun AdminDashboardView(
    adminEmail: String,
    viewModel: AdminViewModel,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val globalSettings by viewModel.globalSettingsState.collectAsStateWithLifecycle()
    val channelOverrides by viewModel.channelOverridesState.collectAsStateWithLifecycle()
    val tvDisplayConfigs by viewModel.tvDisplayConfigsState.collectAsStateWithLifecycle()
    val isBulkBusy by viewModel.isBulkBusy.collectAsStateWithLifecycle()
    val isUpdateBusy by viewModel.isUpdateBusy.collectAsStateWithLifecycle()
    val updateStatus by viewModel.updateStatus.collectAsStateWithLifecycle()
    val busyIds by viewModel.busyIds.collectAsStateWithLifecycle()

    var selectedSection by remember { mutableStateOf(AdminServerSection.UPDATE) }
    val context = LocalContext.current
    var builtInChannelNames by remember { mutableStateOf<List<String>>(emptyList()) }

    // Load channel names off the UI thread so Admin Panel opens instantaneously
    LaunchedEffect(context) {
        builtInChannelNames = withContext(Dispatchers.IO) {
            runCatching {
                context.resources.openRawResource(R.raw.default_playlist)
                    .bufferedReader(Charsets.UTF_8)
                    .useLines { lines ->
                        lines.filter { it.startsWith("#EXTINF") }
                            .mapNotNull { line ->
                                line.substringAfterLast(',', "").trim().takeIf { it.isNotEmpty() }
                            }
                            .distinct()
                            .toList()
                    }
            }.getOrDefault(emptyList())
        }
    }

    // Read TV devices directly from tvDisplayConfigs (no heavy users collection listener!)
    val knownTvDevices = remember(tvDisplayConfigs) {
        val byId = LinkedHashMap<String, TvDevicePickerEntry>()
        for (cfg in tvDisplayConfigs) {
            val id = cfg.deviceId.ifBlank { cfg.id }.trim()
            if (id.length < 8) continue
            byId[id] = TvDevicePickerEntry(
                deviceId = id,
                label = cfg.label.ifBlank { "Android TV" },
                ownerEmail = cfg.ownerEmail,
                leftPercent = cfg.effectiveLeftPercent(),
                rightPercent = cfg.effectiveRightPercent(),
                topPercent = cfg.effectiveTopPercent(),
                bottomPercent = cfg.effectiveBottomPercent(),
            )
        }
        byId.values.sortedWith(
            compareByDescending<TvDevicePickerEntry> { it.hasOverscan }
                .thenByDescending { it.label.contains("TV", ignoreCase = true) }
                .thenBy { it.label.lowercase(Locale.ROOT) }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BroadcastBlue.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = BroadcastSky,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.admin_app_name),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SignalEmerald.copy(alpha = 0.16f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(SignalEmerald)
                                )
                                Text(
                                    text = stringResource(R.string.admin_live_connected),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SignalEmerald,
                                )
                            }
                        }
                    }
                    Text(
                        text = adminEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("admin_sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = stringResource(R.string.action_sign_out),
                        tint = TextSecondary,
                    )
                }
            }

            // Flat ultra-fast Televizo-style section tabs so only 1 lightweight card composes at a time
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .background(SlateSurface),
            ) {
                AdminServerSection.entries.forEach { section ->
                    val active = selectedSection == section
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { selectedSection = section }
                            .testTag("admin_section_${section.name.lowercase(Locale.ROOT)}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = section.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (active) BroadcastSky else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .height(2.dp)
                                .background(if (active) BroadcastSky else Color.Transparent),
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                adminServersTabContent(
                    section = selectedSection,
                    globalSettings = globalSettings,
                    overrides = channelOverrides,
                    tvDevices = knownTvDevices,
                    availableChannelNames = builtInChannelNames,
                    isBusy = isBulkBusy,
                    isUpdateBusy = isUpdateBusy,
                    updateStatus = updateStatus,
                    busyIds = busyIds,
                    onPublishRemotePlaylist = viewModel::publishRemotePlaylist,
                    onSaveOverride = viewModel::saveChannelOverride,
                    onAddCustomChannel = viewModel::addCustomChannel,
                    onSaveTvOverscan = viewModel::setTvDeviceOverscan,
                    onPublishAppUpdate = viewModel::publishAppUpdate,
                    onDeleteOverride = viewModel::deleteChannelOverride,
                )
            }
        }
    }
}
