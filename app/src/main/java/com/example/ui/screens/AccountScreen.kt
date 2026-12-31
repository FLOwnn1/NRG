package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.AdminActivity
import com.example.BuildConfig
import com.example.R
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.signOutWithCleanup
import com.example.data.model.CloudUiState
import com.example.data.model.SubscriptionConstants
import com.example.data.model.SubscriptionRequest
import com.example.data.model.UserProfile
import com.example.data.model.shortDeviceCode
import com.example.data.repository.isVerifiedAdminUser
import com.example.data.repository.syncAdminLauncherIcon
import com.example.ui.theme.BroadcastBlue
import com.example.ui.theme.BroadcastSky
import com.example.ui.theme.FlameAmber
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NightNavyBg
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AccountViewModel
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountTabScreen(
    currentUser: FirebaseUser?,
    accountViewModel: AccountViewModel?,
    deviceId: String = "",
    allChannelsFree: Boolean = false,
    onAuthSuccess: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(currentUser?.uid, currentUser?.email, currentUser?.isEmailVerified) {
        syncAdminLauncherIcon(context, isVerifiedAdminUser(currentUser))
    }

    if (currentUser == null || accountViewModel == null) {
        UnauthenticatedAccountView(
            deviceId = deviceId,
            allChannelsFree = allChannelsFree,
            onAuthSuccess = onAuthSuccess,
            onAuthError = onShowMessage,
            modifier = modifier,
        )
    } else {
        AuthenticatedAccountView(
            currentUser = currentUser,
            viewModel = accountViewModel,
            deviceId = deviceId,
            allChannelsFree = allChannelsFree,
            onShowMessage = onShowMessage,
            modifier = modifier,
        )
    }
}

@Composable
private fun UnauthenticatedAccountView(
    deviceId: String,
    allChannelsFree: Boolean,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (allChannelsFree) {
                item(key = "guest_global_free_banner") {
                    GlobalFreeBannerCard()
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF0A1811),
                                        Color(0xFF122B1E),
                                        Color(0xFF101512),
                                    )
                                )
                            )
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_nrg_logo),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(18.dp)),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.account_login_title),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.account_login_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        if (deviceId.length >= 8) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.account_device_code_label, shortDeviceCode(deviceId)),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = BroadcastSky,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))

                        Button(
                            onClick = {
                                isLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        onAuthError(msg)
                                    },
                                    onAuthCancelled = { isLoading = false },
                                )
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("google_sign_in_button"),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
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

            item {
                PlanOptionsPreviewCard()
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.plan_benefits_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                        )
                        BenefitRow(Icons.Filled.Tv, stringResource(R.string.plan_benefit_channels))
                        BenefitRow(Icons.Filled.Sync, stringResource(R.string.plan_benefit_auto_unlock))
                        BenefitRow(Icons.Filled.Hd, stringResource(R.string.plan_benefit_quality))
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedAccountView(
    currentUser: FirebaseUser,
    viewModel: AccountViewModel,
    deviceId: String,
    allChannelsFree: Boolean,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val userRequestsState by viewModel.userRequestsState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val isBindingDevice by viewModel.isBindingDevice.collectAsStateWithLifecycle()

    var referenceInput by remember { mutableStateOf("") }
    var selectedPlanId by remember { mutableStateOf(SubscriptionConstants.PLAN_MONTHLY_PREMIUM) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            onShowMessage(msg)
        }
    }

    val profile = (profileState as? CloudUiState.Success)?.data
    val hasActiveSub = profile?.hasActiveSubscription() == true
    val isDeviceLimitBlocked = hasActiveSub && profile != null && profile.isDeviceLimitReached(deviceId)
    val isPremiumActive = hasActiveSub && profile != null && profile.isDeviceAuthorized(deviceId)
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Profile Header Card
            item(key = "profile_header") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val photo = currentUser.photoUrl?.toString()
                        if (!photo.isNullOrBlank()) {
                            AsyncImage(
                                model = photo,
                                contentDescription = stringResource(R.string.tab_account),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentUser.displayName ?: currentUser.email?.substringBefore('@') ?: "İstifadəçi",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = currentUser.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = {
                                signOutWithCleanup(credentialManager, scope) {
                                    onShowMessage(context.getString(R.string.msg_signed_out))
                                }
                            },
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = stringResource(R.string.action_sign_out),
                                tint = TextSecondary,
                            )
                        }
                    }
                }
            }

            if (deviceId.length >= 8) {
                item(key = "auth_device_code_pill") {
                    Text(
                        text = stringResource(R.string.account_device_code_label, shortDeviceCode(deviceId)),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = BroadcastSky,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }

            if (allChannelsFree) {
                item(key = "auth_global_free_banner") {
                    GlobalFreeBannerCard()
                }
            }

            // 2. Live Subscription Status Card
            item(key = "subscription_status") {
                val accentColor = when {
                    isDeviceLimitBlocked -> LiveCrimson
                    isPremiumActive -> SignalEmerald
                    else -> FlameAmber
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        accentColor.copy(alpha = if (isPremiumActive || isDeviceLimitBlocked) 0.7f else 0.45f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(if (isDeviceLimitBlocked) "account_device_limit_card" else "account_subscription_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = when {
                                    isDeviceLimitBlocked -> Icons.Filled.WarningAmber
                                    isPremiumActive -> Icons.Filled.Verified
                                    else -> Icons.Filled.LockOpen
                                },
                                contentDescription = null,
                                tint = accentColor,
                            )
                            Text(
                                text = when {
                                    isDeviceLimitBlocked && profile != null -> stringResource(
                                        R.string.account_device_limit_title,
                                        profile.boundDeviceIds.size,
                                        profile.effectiveMaxDevices(),
                                    )
                                    isPremiumActive -> stringResource(R.string.sub_status_active)
                                    else -> stringResource(R.string.sub_status_inactive)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = accentColor,
                            )
                        }

                        when (val st = profileState) {
                            is CloudUiState.Loading -> {
                                Text(
                                    text = stringResource(R.string.status_connecting),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            is CloudUiState.Error -> {
                                Text(
                                    text = st.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LiveCrimson,
                                )
                            }
                            is CloudUiState.Success -> {
                                if (isDeviceLimitBlocked && profile != null) {
                                    val boundNames = profile.boundDeviceLabels
                                        .filter { it.isNotBlank() }
                                        .joinToString(", ")
                                        .ifBlank { "başqa cihaz" }
                                    Text(
                                        text = stringResource(R.string.account_device_limit_desc, boundNames),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                    )
                                } else if (hasActiveSub && profile != null && isBindingDevice && !isPremiumActive) {
                                    Text(
                                        text = stringResource(R.string.account_device_binding_wait),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                } else if (isPremiumActive && profile != null && profile.subscriptionExpiresAt != null) {
                                    val expDate = dateFormat.format(profile.subscriptionExpiresAt.toDate())
                                    val isYearlyActive = SubscriptionConstants.isYearlyPlan(profile.planId)
                                    val activePlanLabel = stringResource(
                                        if (isYearlyActive) R.string.plan_yearly_title else R.string.plan_monthly_title
                                    )
                                    val activePlanColor = if (isYearlyActive) SignalEmerald else MaterialTheme.colorScheme.primary
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = activePlanColor.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, activePlanColor.copy(alpha = 0.45f)),
                                    ) {
                                        Text(
                                            text = activePlanLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = activePlanColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                    Text(
                                        text = stringResource(
                                            R.string.sub_active_detail,
                                            expDate,
                                            profile.remainingDays(),
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SignalEmerald.copy(alpha = 0.14f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Devices,
                                                contentDescription = null,
                                                tint = SignalEmerald,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.account_device_badge,
                                                    profile.boundDeviceIds.size,
                                                    profile.effectiveMaxDevices(),
                                                ),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = SignalEmerald,
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = stringResource(R.string.sub_free_preview_detail),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Monthly / Yearly Plan Selector & Payment Verification Request Card
            item(key = "payment_request_card") {
                val isYearlySelected = SubscriptionConstants.isYearlyPlan(selectedPlanId)
                val selectedPriceText = stringResource(
                    if (isYearlySelected) R.string.plan_yearly_price else R.string.plan_monthly_price
                )
                val selectedAccent = if (isYearlySelected) SignalEmerald else MaterialTheme.colorScheme.primary
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.plan_select_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = selectedAccent.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = selectedPriceText,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = selectedAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PlanOptionCard(
                                title = stringResource(R.string.plan_monthly_short),
                                price = stringResource(R.string.plan_monthly_price),
                                duration = stringResource(R.string.plan_monthly_duration),
                                badge = null,
                                selected = !isYearlySelected,
                                accentColor = MaterialTheme.colorScheme.primary,
                                onClick = { selectedPlanId = SubscriptionConstants.PLAN_MONTHLY_PREMIUM },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("plan_option_monthly"),
                            )
                            PlanOptionCard(
                                title = stringResource(R.string.plan_yearly_short),
                                price = stringResource(R.string.plan_yearly_price),
                                duration = stringResource(R.string.plan_yearly_duration),
                                badge = stringResource(R.string.plan_yearly_badge),
                                selected = isYearlySelected,
                                accentColor = SignalEmerald,
                                onClick = { selectedPlanId = SubscriptionConstants.PLAN_YEARLY_PREMIUM },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("plan_option_yearly"),
                            )
                        }

                        Text(
                            text = stringResource(R.string.plan_payment_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )

                        OutlinedTextField(
                            value = referenceInput,
                            onValueChange = { referenceInput = it },
                            label = { Text(stringResource(R.string.payment_ref_label)) },
                            placeholder = { Text(stringResource(R.string.payment_ref_hint)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                focusedBorderColor = selectedAccent,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("payment_reference_input"),
                        )

                        Button(
                            onClick = {
                                viewModel.submitPaymentReference(referenceInput, selectedPlanId)
                                referenceInput = ""
                            },
                            enabled = !isSubmitting && referenceInput.trim().length >= 4,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isYearlySelected) SignalEmerald else MaterialTheme.colorScheme.primaryContainer,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_payment_request_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_submit_payment_request))
                        }
                    }
                }
            }

            // 4. User's Submitted Requests
            val userRequests = (userRequestsState as? CloudUiState.Success)?.data.orEmpty()
            if (userRequests.isNotEmpty()) {
                item(key = "my_requests_header") {
                    Text(
                        text = stringResource(R.string.my_requests_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                items(userRequests, key = { "my_${it.id}" }, contentType = { "sub_request" }) { req ->
                    SubscriptionRequestRow(
                        request = req,
                        dateFormat = dateFormat,
                        onCancel = { viewModel.cancelRequest(req.id) },
                    )
                }
            }

            // 5. Hidden owner-only entry to the single shared NRG Admin (Mobile edition only — manages both Mobile & TV)
            if (isVerifiedAdminUser(currentUser) && !BuildConfig.IS_TV_EDITION) {
                item(key = "owner_admin_launcher") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.admin_app_name),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = stringResource(R.string.admin_open_panel_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    context.startActivity(Intent(context, AdminActivity::class.java))
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_admin_panel_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.admin_open_panel))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalFreeBannerCard() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SignalEmerald.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_global_free_banner"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = null,
                tint = SignalEmerald,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = stringResource(R.string.account_global_free_banner),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = SignalEmerald,
            )
        }
    }
}

@Composable
private fun PlanOptionsPreviewCard() {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.plan_select_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.plan_monthly_short),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.plan_monthly_price),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.plan_monthly_duration),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SignalEmerald.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.plan_yearly_short),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = SignalEmerald.copy(alpha = 0.2f),
                            ) {
                                Text(
                                    text = stringResource(R.string.plan_yearly_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SignalEmerald,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    maxLines = 1,
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.plan_yearly_price),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = SignalEmerald,
                        )
                        Text(
                            text = stringResource(R.string.plan_yearly_duration),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.sub_free_preview_detail),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun PlanOptionCard(
    title: String,
    price: String,
    duration: String,
    badge: String?,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outline,
        ),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) accentColor else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!badge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SignalEmerald.copy(alpha = 0.2f),
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SignalEmerald,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(
                text = price,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = duration,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accentColor.copy(alpha = 0.9f) else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BenefitRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
        )
    }
}

@Composable
private fun SubscriptionRequestRow(
    request: SubscriptionRequest,
    dateFormat: SimpleDateFormat,
    onCancel: () -> Unit,
) {
    val (statusLabel, statusColor) = when (request.status) {
        SubscriptionConstants.REQ_APPROVED -> stringResource(R.string.req_status_approved) to SignalEmerald
        SubscriptionConstants.REQ_REJECTED -> stringResource(R.string.req_status_rejected) to LiveCrimson
        else -> stringResource(R.string.req_status_pending) to FlameAmber
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                    text = "#${request.paymentReference}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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

            val dateStr = dateFormat.format(request.createdAt?.toDate() ?: Date())
            val isYearlyReq = SubscriptionConstants.isYearlyPlan(request.planId)
            val planColor = if (isYearlyReq) SignalEmerald else MaterialTheme.colorScheme.primary
            val planShortLabel = stringResource(
                if (isYearlyReq) R.string.plan_yearly_short else R.string.plan_monthly_short
            )
            Row(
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("cancel_req_${request.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = TextMuted,
                        )
                    }
                }
            }
        }
    }
}
