package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.model.SubscriptionConstants
import com.example.data.model.SubscriptionRequest
import com.example.data.model.UserProfile
import com.example.data.repository.isVerifiedAdminUser
import com.example.data.repository.syncAdminLauncherIcon
import com.example.ui.theme.BroadcastBlue
import com.example.ui.theme.BroadcastSky
import com.example.ui.theme.FlameAmber
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LiveCrimsonDark
import com.example.ui.theme.NightNavyBg
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AdminTab
import com.example.ui.viewmodel.AdminViewModel
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
            shape = RoundedCornerShape(24.dp),
            color = SlateSurface,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF0A1811),
                                Color(0xFF122B1E),
                                NightNavyBg,
                            )
                        )
                    )
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(BroadcastBlue.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = stringResource(R.string.admin_app_name),
                        tint = BroadcastSky,
                        modifier = Modifier.size(40.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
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
                Spacer(modifier = Modifier.height(24.dp))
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
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BroadcastBlue),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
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
            shape = RoundedCornerShape(22.dp),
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
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val requestsState by viewModel.requestsState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val globalSettings by viewModel.globalSettingsState.collectAsStateWithLifecycle()
    val channelOverrides by viewModel.channelOverridesState.collectAsStateWithLifecycle()
    val tvDisplayConfigs by viewModel.tvDisplayConfigsState.collectAsStateWithLifecycle()
    val isBulkBusy by viewModel.isBulkBusy.collectAsStateWithLifecycle()
    val isUpdateBusy by viewModel.isUpdateBusy.collectAsStateWithLifecycle()
    val updateStatus by viewModel.updateStatus.collectAsStateWithLifecycle()
    val busyIds by viewModel.busyIds.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var rejectTarget by remember { mutableStateOf<SubscriptionRequest?>(null) }
    var bulkConfirmActivate by remember { mutableStateOf<Boolean?>(null) }
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    val shortDateFormat = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }
    val builtInChannelNames = remember(context) {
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

    val allRequests = (requestsState as? CloudUiState.Success)?.data.orEmpty()
    val allUsers = (usersState as? CloudUiState.Success)?.data.orEmpty()

    val knownTvDevices = remember(allUsers, tvDisplayConfigs) {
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
        for (user in allUsers) {
            user.boundDeviceIds.forEachIndexed { idx, rawId ->
                val id = rawId.trim()
                if (id.length < 8) return@forEachIndexed
                val label = user.boundDeviceLabels.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: "Android cihaz"
                val existing = byId[id]
                if (existing == null) {
                    byId[id] = TvDevicePickerEntry(
                        deviceId = id,
                        label = label,
                        ownerEmail = user.email,
                        leftPercent = 0,
                        rightPercent = 0,
                        topPercent = 0,
                        bottomPercent = 0,
                    )
                } else if (existing.ownerEmail.isBlank() && user.email.isNotBlank()) {
                    byId[id] = existing.copy(ownerEmail = user.email)
                }
            }
        }
        byId.values.sortedWith(
            compareByDescending<TvDevicePickerEntry> { it.hasOverscan }
                .thenByDescending { it.label.contains("TV", ignoreCase = true) }
                .thenBy { it.label.lowercase(Locale.ROOT) }
        )
    }

    val pendingRequests = remember(allRequests) {
        allRequests.filter { it.status == SubscriptionConstants.REQ_PENDING }
    }
    val historyRequests = remember(allRequests) {
        allRequests.filter { it.status != SubscriptionConstants.REQ_PENDING }
    }
    val activeUsersCount = remember(allUsers) {
        allUsers.count { it.hasActiveSubscription() }
    }

    val query = searchQuery.trim().lowercase(Locale.ROOT)
    val filteredPending = remember(pendingRequests, query) {
        if (query.isEmpty()) pendingRequests
        else pendingRequests.filter {
            it.userEmail.lowercase(Locale.ROOT).contains(query) ||
                it.userName.lowercase(Locale.ROOT).contains(query) ||
                it.paymentReference.lowercase(Locale.ROOT).contains(query)
        }
    }
    val filteredHistory = remember(historyRequests, query) {
        if (query.isEmpty()) historyRequests
        else historyRequests.filter {
            it.userEmail.lowercase(Locale.ROOT).contains(query) ||
                it.userName.lowercase(Locale.ROOT).contains(query) ||
                it.paymentReference.lowercase(Locale.ROOT).contains(query)
        }
    }
    val filteredUsers = remember(allUsers, query) {
        if (query.isEmpty()) allUsers
        else allUsers.filter {
            it.email.lowercase(Locale.ROOT).contains(query) ||
                it.displayName.lowercase(Locale.ROOT).contains(query)
        }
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
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(BroadcastBlue.copy(alpha = 0.22f)),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdminMetricCard(
                    title = stringResource(R.string.admin_stat_pending),
                    value = pendingRequests.size.toString(),
                    accent = FlameAmber,
                    modifier = Modifier.weight(1f),
                )
                AdminMetricCard(
                    title = stringResource(R.string.admin_stat_active),
                    value = activeUsersCount.toString(),
                    accent = SignalEmerald,
                    modifier = Modifier.weight(1f),
                )
                AdminMetricCard(
                    title = stringResource(R.string.admin_stat_users),
                    value = allUsers.size.toString(),
                    accent = BroadcastSky,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Global Free Mode Switch Card
            AdminGlobalFreeModeCard(
                enabled = globalSettings.allChannelsFree,
                isBusy = isBulkBusy,
                onToggle = viewModel::setAllChannelsFree,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(NightNavyBg)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AdminTabChip(
                    label = if (pendingRequests.isNotEmpty()) {
                        "${stringResource(R.string.admin_tab_pending)} (${pendingRequests.size})"
                    } else {
                        stringResource(R.string.admin_tab_pending)
                    },
                    icon = Icons.Filled.HourglassTop,
                    selected = selectedTab == AdminTab.PENDING,
                    onClick = { viewModel.selectTab(AdminTab.PENDING) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_tab_pending"),
                )
                AdminTabChip(
                    label = stringResource(R.string.admin_tab_users),
                    icon = Icons.Filled.Group,
                    selected = selectedTab == AdminTab.USERS,
                    onClick = { viewModel.selectTab(AdminTab.USERS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_tab_users"),
                )
                AdminTabChip(
                    label = stringResource(R.string.admin_tab_history),
                    icon = Icons.Filled.History,
                    selected = selectedTab == AdminTab.HISTORY,
                    onClick = { viewModel.selectTab(AdminTab.HISTORY) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_tab_history"),
                )
                AdminTabChip(
                    label = stringResource(R.string.admin_tab_servers),
                    icon = Icons.Filled.CloudSync,
                    selected = selectedTab == AdminTab.SERVERS,
                    onClick = { viewModel.selectTab(AdminTab.SERVERS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_tab_servers"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedTab != AdminTab.SERVERS) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = viewModel::updateSearch,
                    placeholder = { Text(stringResource(R.string.admin_search_hint), color = TextMuted) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearch("") }) {
                                Icon(Icons.Filled.Close, contentDescription = null, tint = TextMuted)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SlateSurface,
                        unfocusedContainerColor = SlateSurface,
                        focusedBorderColor = BroadcastSky,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_search_input"),
                )

                Spacer(modifier = Modifier.height(10.dp))
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (selectedTab) {
                    AdminTab.PENDING -> {
                        when (val st = requestsState) {
                            is CloudUiState.Loading -> item { AdminLoadingRow() }
                            is CloudUiState.Error -> item { AdminErrorBanner(st.message) }
                            is CloudUiState.Success -> {
                                if (filteredPending.isEmpty()) {
                                    item { AdminEmptyBanner(stringResource(R.string.admin_empty_pending)) }
                                } else {
                                    items(filteredPending, key = { it.id }) { req ->
                                        AdminRequestCard(
                                            request = req,
                                            isBusy = req.id in busyIds,
                                            dateFormat = dateFormat,
                                            onApprove = { viewModel.approveRequest(req) },
                                            onRejectClick = { rejectTarget = req },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AdminTab.USERS -> {
                        when (val st = usersState) {
                            is CloudUiState.Loading -> item { AdminLoadingRow() }
                            is CloudUiState.Error -> item { AdminErrorBanner(st.message) }
                            is CloudUiState.Success -> {
                                if (allUsers.isNotEmpty()) {
                                    item(key = "bulk_actions_row") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Button(
                                                onClick = { bulkConfirmActivate = true },
                                                enabled = !isBulkBusy,
                                                colors = ButtonDefaults.buttonColors(containerColor = SignalEmerald),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("admin_bulk_activate_all"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = stringResource(R.string.admin_bulk_activate_all),
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { bulkConfirmActivate = false },
                                                enabled = !isBulkBusy,
                                                border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.7f)),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("admin_bulk_deactivate_all"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Block,
                                                    contentDescription = null,
                                                    tint = LiveCrimson,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = stringResource(R.string.admin_bulk_deactivate_all),
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = LiveCrimson,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                                if (filteredUsers.isEmpty()) {
                                    item { AdminEmptyBanner(stringResource(R.string.admin_empty_users)) }
                                } else {
                                    items(filteredUsers, key = { it.userId.ifBlank { it.id } }) { user ->
                                        AdminUserCard(
                                            user = user,
                                            isBusy = isBulkBusy || user.userId.ifBlank { user.id } in busyIds,
                                            dateFormat = shortDateFormat,
                                            onExtend = { viewModel.extendUser(user) },
                                            onExtendYearly = { viewModel.extendUserYearly(user) },
                                            onDeactivate = { viewModel.deactivateUser(user) },
                                            onResetDevices = { viewModel.resetDevices(user) },
                                            onSetMaxDevices = { limit -> viewModel.setMaxDevices(user, limit) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AdminTab.HISTORY -> {
                        when (val st = requestsState) {
                            is CloudUiState.Loading -> item { AdminLoadingRow() }
                            is CloudUiState.Error -> item { AdminErrorBanner(st.message) }
                            is CloudUiState.Success -> {
                                if (filteredHistory.isEmpty()) {
                                    item { AdminEmptyBanner(stringResource(R.string.admin_empty_history)) }
                                } else {
                                    items(filteredHistory, key = { "h_${it.id}" }) { req ->
                                        AdminRequestCard(
                                            request = req,
                                            isBusy = false,
                                            dateFormat = dateFormat,
                                            onApprove = {},
                                            onRejectClick = {},
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AdminTab.SERVERS -> {
                        adminServersTabContent(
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
    }

    rejectTarget?.let { target ->
        AdminRejectReasonDialog(
            request = target,
            onDismiss = { rejectTarget = null },
            onConfirm = { note ->
                viewModel.rejectRequest(target, note)
                rejectTarget = null
            },
        )
    }

    bulkConfirmActivate?.let { activate ->
        AlertDialog(
            onDismissRequest = { bulkConfirmActivate = null },
            containerColor = SlateSurface,
            title = {
                Text(
                    text = stringResource(
                        if (activate) R.string.admin_bulk_confirm_activate_title
                        else R.string.admin_bulk_confirm_deactivate_title
                    ),
                    color = TextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(
                        if (activate) R.string.admin_bulk_confirm_activate_desc
                        else R.string.admin_bulk_confirm_deactivate_desc,
                        allUsers.size,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.bulkSetAllUsers(allUsers, activate)
                        bulkConfirmActivate = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activate) SignalEmerald else LiveCrimson,
                    ),
                    modifier = Modifier.testTag("admin_bulk_confirm_button"),
                ) {
                    Text(stringResource(R.string.admin_action_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { bulkConfirmActivate = null }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun AdminMetricCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AdminGlobalFreeModeCard(
    enabled: Boolean,
    isBusy: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val accent = if (enabled) SignalEmerald else HairlineBorder
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) SignalEmerald.copy(alpha = 0.12f) else SlateSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = if (enabled) 0.7f else 1f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.LockOpen,
                contentDescription = null,
                tint = if (enabled) SignalEmerald else BroadcastSky,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.admin_global_free_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (enabled) SignalEmerald else TextPrimary,
                )
                Text(
                    text = stringResource(
                        if (enabled) R.string.admin_global_free_desc_on else R.string.admin_global_free_desc_off
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                enabled = !isBusy,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = SignalEmerald,
                ),
                modifier = Modifier.testTag("admin_global_free_switch"),
            )
        }
    }
}

@Composable
private fun AdminTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) BroadcastBlue else Color.Transparent,
        modifier = modifier.height(52.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else TextSecondary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) Color.White else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AdminRequestCard(
    request: SubscriptionRequest,
    isBusy: Boolean,
    dateFormat: SimpleDateFormat,
    onApprove: () -> Unit,
    onRejectClick: () -> Unit,
) {
    val (statusLabel, statusColor) = when (request.status) {
        SubscriptionConstants.REQ_APPROVED -> stringResource(R.string.req_status_approved) to SignalEmerald
        SubscriptionConstants.REQ_REJECTED -> stringResource(R.string.req_status_rejected) to LiveCrimson
        else -> stringResource(R.string.req_status_pending) to FlameAmber
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = request.userEmail,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Text(
                text = "${request.userName} • Kod: #${request.paymentReference}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )

            val dateStr = dateFormat.format(request.createdAt?.toDate() ?: Date())
            val isYearlyReq = SubscriptionConstants.isYearlyPlan(request.planId)
            val planColor = if (isYearlyReq) SignalEmerald else BroadcastSky
            val planLabel = if (isYearlyReq) {
                "${stringResource(R.string.plan_yearly_short)} • 365 gün"
            } else {
                "${stringResource(R.string.plan_monthly_short)} • 30 gün"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = planColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = planLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = planColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = "$dateStr • ${request.amountAzn} ₼",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }

            if (!request.reviewNote.isNullOrBlank()) {
                Text(
                    text = request.reviewNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor,
                )
            }

            if (request.status == SubscriptionConstants.REQ_PENDING) {
                HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onApprove,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = SignalEmerald),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("approve_${request.id}"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (isYearlyReq) R.string.admin_action_approve_365
                                    else R.string.admin_action_approve_30
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onRejectClick,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("reject_${request.id}"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.admin_action_reject),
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
private fun AdminUserCard(
    user: UserProfile,
    isBusy: Boolean,
    dateFormat: SimpleDateFormat,
    onExtend: () -> Unit,
    onExtendYearly: () -> Unit,
    onDeactivate: () -> Unit,
    onResetDevices: () -> Unit,
    onSetMaxDevices: (Int) -> Unit,
) {
    val active = user.hasActiveSubscription()
    val userKey = user.userId.ifBlank { user.id }
    val boundCount = user.boundDeviceIds.size
    val maxDevices = user.effectiveMaxDevices()
    val isLimitFull = boundCount >= maxDevices && boundCount > 0
    val deviceBadgeColor = when {
        isLimitFull -> FlameAmber
        boundCount > 0 -> BroadcastSky
        else -> TextMuted
    }
    val (badgeText, badgeColor) = when {
        active -> stringResource(R.string.admin_status_active) to SignalEmerald
        user.subscriptionStatus == SubscriptionConstants.STATUS_EXPIRED ->
            stringResource(R.string.admin_status_expired) to LiveCrimson
        else -> stringResource(R.string.admin_status_free) to TextMuted
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, if (active) SignalEmerald.copy(alpha = 0.35f) else HairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (active) Icons.Filled.Verified else Icons.Filled.Person,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.displayName.ifBlank { user.email.substringBefore('@') },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            if (active && user.subscriptionExpiresAt != null) {
                val isYearlyActive = SubscriptionConstants.isYearlyPlan(user.planId)
                val planColor = if (isYearlyActive) SignalEmerald else BroadcastSky
                val planShortLabel = stringResource(
                    if (isYearlyActive) R.string.plan_yearly_short else R.string.plan_monthly_short
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = planColor.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = planShortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = planColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.admin_remaining_days,
                            dateFormat.format(user.subscriptionExpiresAt.toDate()),
                            user.remainingDays(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = SignalEmerald,
                    )
                }
            }

            // Anti-sharing device binding status & controls
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NightNavyBg,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Devices,
                                contentDescription = null,
                                tint = deviceBadgeColor,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.admin_devices_badge, boundCount, maxDevices),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = deviceBadgeColor,
                            )
                        }
                        if (boundCount > 0) {
                            TextButton(
                                onClick = onResetDevices,
                                enabled = !isBusy,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("reset_devices_$userKey"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestartAlt,
                                    contentDescription = stringResource(R.string.admin_devices_reset),
                                    tint = LiveCrimson,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.admin_devices_reset),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LiveCrimson,
                                )
                            }
                        }
                    }

                    if (user.boundDeviceIds.isEmpty()) {
                        Text(
                            text = stringResource(R.string.admin_devices_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            user.boundDeviceIds.forEachIndexed { idx, _ ->
                                val label = user.boundDeviceLabels.getOrNull(idx)
                                    ?.takeIf { it.isNotBlank() }
                                    ?: "Android cihaz #${idx + 1}"
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Smartphone,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.admin_devices_limit_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        listOf(1, 2, 3).forEach { limitOption ->
                            val selected = maxDevices == limitOption
                            Surface(
                                onClick = { if (!isBusy) onSetMaxDevices(limitOption) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) BroadcastBlue else SlateSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) BroadcastSky else HairlineBorder,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("limit_${userKey}_$limitOption"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$limitOption",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) Color.White else TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onExtend,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("extend_$userKey"),
                    ) {
                        Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.admin_action_extend_30),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = onExtendYearly,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = SignalEmerald),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("extend_year_$userKey"),
                    ) {
                        Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.admin_action_extend_365),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (active) {
                    OutlinedButton(
                        onClick = onDeactivate,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("deactivate_$userKey"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Block,
                            contentDescription = null,
                            tint = LiveCrimson,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.admin_action_deactivate),
                            color = LiveCrimson,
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
private fun AdminRejectReasonDialog(
    request: SubscriptionRequest,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val defaultReason = stringResource(R.string.admin_reject_reason_default)
    var note by remember { mutableStateOf(defaultReason) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = {
            Text(
                text = stringResource(R.string.admin_reject_dialog_title),
                color = TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${request.userEmail} (#${request.paymentReference})",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.admin_reject_reason_label)) },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(note) },
                colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson),
            ) {
                Text(stringResource(R.string.admin_action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = TextSecondary)
            }
        },
    )
}

@Composable
private fun AdminLoadingRow() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = BroadcastSky)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.admin_loading_msg),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun AdminEmptyBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SlateSurface,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp),
        )
    }
}

@Composable
private fun AdminErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = LiveCrimsonDark.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier.padding(16.dp),
        )
    }
}
