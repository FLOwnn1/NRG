package com.example.data.repository

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.BuildConfig
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AppSettings
import com.example.data.model.ChannelOverride
import com.example.data.model.SubscriptionConstants
import com.example.data.model.SubscriptionRequest
import com.example.data.model.TvDisplayConfig
import com.example.data.model.UserProfile
import com.example.data.model.channelOverrideDocId
import com.example.util.TvOverscanMargins
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

fun isVerifiedAdminUser(user: FirebaseUser?): Boolean {
    return user != null &&
        user.isEmailVerified &&
        user.email.equals(SubscriptionConstants.ADMIN_EMAIL, ignoreCase = true)
}

fun syncAdminLauncherIcon(context: Context, enable: Boolean) {
    runCatching {
        val pm = context.applicationContext.packageManager
        val component = ComponentName(context.applicationContext, "com.example.AdminLauncherAlias")
        val targetState = if (enable && !BuildConfig.IS_TV_EDITION) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        if (pm.getComponentEnabledSetting(component) != targetState) {
            pm.setComponentEnabledSetting(
                component,
                targetState,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAdminEmail(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Admin hesabı ilə daxil olun.")
        if (!isVerifiedAdminUser(user)) {
            throw SecurityException("Bu əməliyyat yalnız təsdiqlənmiş admin üçündür.")
        }
        return user.email ?: SubscriptionConstants.ADMIN_EMAIL
    }

    fun observeAllRequests(): Flow<List<SubscriptionRequest>> {
        val path = "subscription_requests"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    SubscriptionRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (isVerifiedAdminUser(auth.currentUser)) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeAllUsers(): Flow<List<UserProfile>> {
        val path = "users"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).sortedWith(
                    compareByDescending<UserProfile> { it.hasActiveSubscription() }
                        .thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
                )
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (isVerifiedAdminUser(auth.currentUser)) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun approveRequestAndActivate(
        request: SubscriptionRequest,
        durationDays: Int = SubscriptionConstants.durationDaysForPlan(request.planId),
    ): Result<Unit> {
        val reqRef = db.collection("subscription_requests").document(request.id)
        val userRef = db.collection("users").document(request.userId)
        val safePlanId = if (SubscriptionConstants.isYearlyPlan(request.planId)) {
            SubscriptionConstants.PLAN_YEARLY_PREMIUM
        } else {
            SubscriptionConstants.PLAN_MONTHLY_PREMIUM
        }
        val planLabel = if (safePlanId == SubscriptionConstants.PLAN_YEARLY_PREMIUM) "İllik" else "Aylıq"
        return try {
            val adminEmail = requireAdminEmail()
            val userSnap = userRef.get().await()
            val currentExpMs = userSnap.getTimestamp("subscriptionExpiresAt")?.toDate()?.time ?: 0L
            val baseMs = maxOf(System.currentTimeMillis(), currentExpMs)
            val expiresDate = Date(baseMs + durationDays * 86_400_000L)

            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to SubscriptionConstants.REQ_APPROVED,
                    "reviewedBy" to adminEmail,
                    "reviewNote" to "$planLabel abunəlik aktivləşdirildi (+$durationDays gün)",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                userRef,
                mapOf(
                    "subscriptionStatus" to SubscriptionConstants.STATUS_ACTIVE,
                    "planId" to safePlanId,
                    "billingProvider" to "manual_verified",
                    "subscriptionExpiresAt" to Timestamp(expiresDate),
                    "lastActivatedBy" to adminEmail,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${reqRef.path} & ${userRef.path}")
            Result.failure(e)
        }
    }

    suspend fun rejectRequest(
        request: SubscriptionRequest,
        note: String,
    ): Result<Unit> {
        val docPath = "subscription_requests/${request.id}"
        return try {
            val adminEmail = requireAdminEmail()
            val cleanNote = note.trim().ifBlank { "Ödəniş təsdiqlənmədi" }.take(240)
            db.collection("subscription_requests").document(request.id)
                .update(
                    mapOf(
                        "status" to SubscriptionConstants.REQ_REJECTED,
                        "reviewedBy" to adminEmail,
                        "reviewNote" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun extendUserSubscription(
        user: UserProfile,
        durationDays: Int = SubscriptionConstants.MONTHLY_DURATION_DAYS,
        planId: String = if (durationDays >= SubscriptionConstants.YEARLY_DURATION_DAYS) {
            SubscriptionConstants.PLAN_YEARLY_PREMIUM
        } else {
            SubscriptionConstants.PLAN_MONTHLY_PREMIUM
        },
    ): Result<Unit> {
        val targetId = user.userId.ifBlank { user.id }
        val docPath = "users/$targetId"
        return try {
            val adminEmail = requireAdminEmail()
            val currentExpMs = if (user.hasActiveSubscription()) {
                user.subscriptionExpiresAt?.toDate()?.time ?: System.currentTimeMillis()
            } else {
                System.currentTimeMillis()
            }
            val newExpiresDate = Date(maxOf(System.currentTimeMillis(), currentExpMs) + durationDays * 86_400_000L)
            db.collection("users").document(targetId)
                .update(
                    mapOf(
                        "subscriptionStatus" to SubscriptionConstants.STATUS_ACTIVE,
                        "planId" to planId,
                        "billingProvider" to "manual_verified",
                        "subscriptionExpiresAt" to Timestamp(newExpiresDate),
                        "lastActivatedBy" to adminEmail,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deactivateUserSubscription(user: UserProfile): Result<Unit> {
        val targetId = user.userId.ifBlank { user.id }
        val docPath = "users/$targetId"
        return try {
            val adminEmail = requireAdminEmail()
            db.collection("users").document(targetId)
                .update(
                    mapOf(
                        "subscriptionStatus" to SubscriptionConstants.STATUS_EXPIRED,
                        "planId" to SubscriptionConstants.PLAN_FREE,
                        "billingProvider" to "manual_verified",
                        "subscriptionExpiresAt" to Timestamp(Date()),
                        "lastActivatedBy" to adminEmail,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resetUserDevices(user: UserProfile): Result<Unit> {
        val targetId = user.userId.ifBlank { user.id }
        val docPath = "users/$targetId"
        return try {
            requireAdminEmail()
            db.collection("users").document(targetId)
                .update(
                    mapOf(
                        "boundDeviceIds" to emptyList<String>(),
                        "boundDeviceLabels" to emptyList<String>(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserMaxDevices(user: UserProfile, maxDevices: Int): Result<Unit> {
        val targetId = user.userId.ifBlank { user.id }
        val docPath = "users/$targetId"
        val safeLimit = maxDevices.coerceIn(1, SubscriptionConstants.MAX_ALLOWED_DEVICES)
        return try {
            requireAdminEmail()
            db.collection("users").document(targetId)
                .update(
                    mapOf(
                        "maxDevices" to safeLimit,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeGlobalSettings(): Flow<AppSettings> {
        return db.collection("app_settings").document("global")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) AppSettings(allChannelsFree = false)
                else snapshot.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AppSettings(allChannelsFree = false)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(AppSettings(allChannelsFree = false))
            }
    }

    private fun readUpdateFields(snap: DocumentSnapshot): Map<String, Any> {
        return mapOf(
            "latestVersionCode" to (snap.getLong("latestVersionCode") ?: 0L).toInt().coerceIn(0, 1_000_000),
            "latestVersionName" to snap.getString("latestVersionName").orEmpty().take(40),
            "updateMobileUrl" to snap.getString("updateMobileUrl").orEmpty().take(600),
            "updateTvUrl" to snap.getString("updateTvUrl").orEmpty().take(600),
            "updateChangelog" to snap.getString("updateChangelog").orEmpty().take(2_000),
        )
    }

    suspend fun setAllChannelsFree(enabled: Boolean): Result<Unit> {
        val docPath = "app_settings/global"
        return try {
            val adminEmail = requireAdminEmail()
            val ref = db.collection("app_settings").document("global")
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val currentUrl = snap.getString("remotePlaylistUrl").orEmpty()
                val currentVersion = snap.getLong("remotePlaylistVersion") ?: 0L
                val currentLabel = snap.getString("remotePlaylistLabel").orEmpty()
                val currentOverscan = (snap.getLong("tvOverscanPercent") ?: 0L).toInt().coerceIn(0, 15)
                val payload = buildMap<String, Any> {
                    put("allChannelsFree", enabled)
                    put("remotePlaylistUrl", currentUrl)
                    put("remotePlaylistVersion", currentVersion)
                    put("remotePlaylistLabel", currentLabel)
                    put("tvOverscanPercent", currentOverscan)
                    putAll(readUpdateFields(snap))
                    put("updatedBy", adminEmail)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.set(ref, payload)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishRemotePlaylist(url: String, label: String): Result<Long> {
        val docPath = "app_settings/global"
        return try {
            val adminEmail = requireAdminEmail()
            val cleanUrl = url.trim()
            if (cleanUrl.isNotEmpty()) {
                require(
                    cleanUrl.length <= 500 &&
                        (cleanUrl.startsWith("http://", ignoreCase = true) ||
                            cleanUrl.startsWith("https://", ignoreCase = true))
                ) {
                    "Zəhmət olmasa düzgün http:// və ya https:// M3U linki daxil edin."
                }
            }
            val cleanLabel = label.trim().take(120)
            val ref = db.collection("app_settings").document("global")
            val newVersion = db.runTransaction { tx ->
                val snap = tx.get(ref)
                val currentFree = snap.getBoolean("allChannelsFree") ?: false
                val currentOverscan = (snap.getLong("tvOverscanPercent") ?: 0L).toInt().coerceIn(0, 15)
                val nextVersion = (snap.getLong("remotePlaylistVersion") ?: 0L) + 1L
                val payload = buildMap<String, Any> {
                    put("allChannelsFree", currentFree)
                    put("remotePlaylistUrl", cleanUrl)
                    put("remotePlaylistVersion", nextVersion)
                    put("remotePlaylistLabel", cleanLabel)
                    put("tvOverscanPercent", currentOverscan)
                    putAll(readUpdateFields(snap))
                    put("updatedBy", adminEmail)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.set(ref, payload)
                nextVersion
            }.await()
            Result.success(newVersion)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setTvOverscanPercent(percent: Int): Result<Int> {
        val docPath = "app_settings/global"
        val safePercent = percent.coerceIn(0, 15)
        return try {
            val adminEmail = requireAdminEmail()
            val ref = db.collection("app_settings").document("global")
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val currentFree = snap.getBoolean("allChannelsFree") ?: false
                val currentUrl = snap.getString("remotePlaylistUrl").orEmpty()
                val currentVersion = snap.getLong("remotePlaylistVersion") ?: 0L
                val currentLabel = snap.getString("remotePlaylistLabel").orEmpty()
                val payload = buildMap<String, Any> {
                    put("allChannelsFree", currentFree)
                    put("remotePlaylistUrl", currentUrl)
                    put("remotePlaylistVersion", currentVersion)
                    put("remotePlaylistLabel", currentLabel)
                    put("tvOverscanPercent", safePercent)
                    putAll(readUpdateFields(snap))
                    put("updatedBy", adminEmail)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.set(ref, payload)
            }.await()
            Result.success(safePercent)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun normalizeApkUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        val blobRegex = Regex("""^https?://github\.com/([^/]+)/([^/]+)/blob/(.+)$""", RegexOption.IGNORE_CASE)
        val match = blobRegex.matchEntire(trimmed)
        return if (match != null) {
            val (owner, repo, path) = match.destructured
            "https://raw.githubusercontent.com/$owner/$repo/$path"
        } else {
            trimmed
        }
    }

    suspend fun publishAppUpdate(
        versionCode: Int,
        versionName: String,
        mobileUrl: String,
        tvUrl: String,
        changelog: String,
    ): Result<Unit> {
        val docPath = "app_settings/global"
        return try {
            val adminEmail = requireAdminEmail()
            val safeCode = versionCode.coerceIn(0, 1_000_000)
            val safeName = if (safeCode == 0) "" else versionName.trim().ifBlank { safeCode.toString() }.take(40)
            val safeMobileUrl = if (safeCode == 0) "" else normalizeApkUrl(mobileUrl).take(600)
            val safeTvUrl = if (safeCode == 0) "" else normalizeApkUrl(tvUrl).take(600)
            val safeChangelog = if (safeCode == 0) "" else changelog.trim().take(2_000)
            if (safeMobileUrl.isNotEmpty()) {
                require(
                    safeMobileUrl.startsWith("http://", ignoreCase = true) ||
                        safeMobileUrl.startsWith("https://", ignoreCase = true)
                ) {
                    "Mobil APK linki http:// və ya https:// ilə başlamalıdır."
                }
            }
            if (safeTvUrl.isNotEmpty()) {
                require(
                    safeTvUrl.startsWith("http://", ignoreCase = true) ||
                        safeTvUrl.startsWith("https://", ignoreCase = true)
                ) {
                    "TV APK linki http:// və ya https:// ilə başlamalıdır."
                }
            }
            if (safeCode > 0 && safeMobileUrl.isEmpty() && safeTvUrl.isEmpty()) {
                throw IllegalArgumentException("Ən azı bir APK linki daxil edin (Mobil və ya TV).")
            }
            val ref = db.collection("app_settings").document("global")
            kotlinx.coroutines.withTimeout(15_000L) {
                db.runTransaction { tx ->
                    val snap = tx.get(ref)
                    val currentFree = snap.getBoolean("allChannelsFree") ?: false
                    val rawUrl = snap.getString("remotePlaylistUrl").orEmpty().trim().take(500)
                    val currentUrl = if (
                        rawUrl.startsWith("http://", ignoreCase = true) ||
                        rawUrl.startsWith("https://", ignoreCase = true)
                    ) rawUrl else ""
                    val currentVersion = (snap.getLong("remotePlaylistVersion") ?: 0L).coerceAtLeast(0L)
                    val currentLabel = snap.getString("remotePlaylistLabel").orEmpty().take(120)
                    val currentOverscan = (snap.getLong("tvOverscanPercent") ?: 0L).toInt().coerceIn(0, 15)
                    val payload = mapOf(
                        "allChannelsFree" to currentFree,
                        "remotePlaylistUrl" to currentUrl,
                        "remotePlaylistVersion" to currentVersion,
                        "remotePlaylistLabel" to currentLabel,
                        "tvOverscanPercent" to currentOverscan,
                        "latestVersionCode" to safeCode,
                        "latestVersionName" to safeName,
                        "updateMobileUrl" to safeMobileUrl,
                        "updateTvUrl" to safeTvUrl,
                        "updateChangelog" to safeChangelog,
                        "updatedBy" to adminEmail,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    tx.set(ref, payload)
                }.await()
            }
            Result.success(Unit)
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
            Result.failure(Exception("Server vaxtında cavab vermədi. İnternet bağlantısını yoxlayın."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeTvDisplayConfigs(): Flow<List<TvDisplayConfig>> {
        val path = "tv_display_configs"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    TvDisplayConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (isVerifiedAdminUser(auth.currentUser)) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                }
                emit(emptyList())
            }
    }

    suspend fun setTvDeviceOverscan(
        deviceId: String,
        label: String,
        ownerEmail: String,
        leftPercent: Int,
        rightPercent: Int,
        topPercent: Int,
        bottomPercent: Int,
    ): Result<TvOverscanMargins> {
        val cleanId = deviceId.trim()
        val safeL = leftPercent.coerceIn(0, 20)
        val safeR = rightPercent.coerceIn(0, 20)
        val safeT = topPercent.coerceIn(0, 20)
        val safeB = bottomPercent.coerceIn(0, 20)
        val safeH = (safeL + safeR).coerceIn(0, 25)
        val safeV = (safeT + safeB).coerceIn(0, 25)
        val docPath = "tv_display_configs/$cleanId"
        return try {
            val adminEmail = requireAdminEmail()
            require(cleanId.length in 8..80 && cleanId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                "Düzgün TV cihaz kodu tapılmadı."
            }
            val cleanLabel = label.trim().ifBlank { "Android TV" }.take(80)
            val cleanOwner = ownerEmail.trim().take(254)
            db.collection("tv_display_configs").document(cleanId)
                .set(
                    mapOf(
                        "deviceId" to cleanId,
                        "label" to cleanLabel,
                        "ownerEmail" to cleanOwner,
                        "overscanPercent" to maxOf(safeH, safeV),
                        "overscanHorizontalPercent" to safeH,
                        "overscanVerticalPercent" to safeV,
                        "overscanLeftPercent" to safeL,
                        "overscanRightPercent" to safeR,
                        "overscanTopPercent" to safeT,
                        "overscanBottomPercent" to safeB,
                        "updatedBy" to adminEmail,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(
                TvOverscanMargins(
                    leftPercent = safeL,
                    rightPercent = safeR,
                    topPercent = safeT,
                    bottomPercent = safeB,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeChannelOverrides(): Flow<List<ChannelOverride>> {
        val path = "channel_overrides"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ChannelOverride::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (isVerifiedAdminUser(auth.currentUser)) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                }
                emit(emptyList())
            }
    }

    suspend fun saveChannelOverride(
        channelName: String,
        streamUrl: String,
        disabled: Boolean,
        note: String = "",
    ): Result<Unit> {
        val cleanName = channelName.trim().take(120)
        val cleanUrl = if (disabled) "" else streamUrl.trim()
        val cleanNote = note.trim().take(200)
        val docId = channelOverrideDocId(cleanName)
        val docPath = "channel_overrides/$docId"
        return try {
            val adminEmail = requireAdminEmail()
            require(cleanName.isNotBlank()) { "Kanal adını daxil edin." }
            if (!disabled) {
                require(
                    cleanUrl.length <= 600 &&
                        (cleanUrl.startsWith("http://", ignoreCase = true) ||
                            cleanUrl.startsWith("https://", ignoreCase = true))
                ) {
                    "Yeni yayım linki http:// və ya https:// ilə başlamalıdır."
                }
            }
            val payload = mapOf(
                "channelName" to cleanName,
                "streamUrl" to cleanUrl,
                "disabled" to disabled,
                "note" to cleanNote,
                "updatedBy" to adminEmail,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("channel_overrides").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addCustomChannel(
        channelName: String,
        streamUrl: String,
        country: String,
        category: String,
        logoUrl: String = "",
        note: String = "",
    ): Result<Unit> {
        val cleanName = channelName.trim().take(120)
        val cleanUrl = streamUrl.trim()
        val cleanCountry = country.trim().ifBlank { "Azərbaycan" }.take(60)
        val cleanCategory = category.trim().ifBlank { "Ümumi" }.take(60)
        val cleanLogo = logoUrl.trim().take(500)
        val cleanNote = note.trim().take(200)
        val docId = channelOverrideDocId(cleanName)
        val docPath = "channel_overrides/$docId"
        return try {
            val adminEmail = requireAdminEmail()
            require(cleanName.isNotBlank()) { "Kanal adını daxil edin." }
            require(
                cleanUrl.length <= 600 &&
                    (cleanUrl.startsWith("http://", ignoreCase = true) ||
                        cleanUrl.startsWith("https://", ignoreCase = true))
            ) {
                "Yayım linki http:// və ya https:// ilə başlamalıdır."
            }
            if (cleanLogo.isNotEmpty()) {
                require(
                    cleanLogo.startsWith("http://", ignoreCase = true) ||
                        cleanLogo.startsWith("https://", ignoreCase = true)
                ) {
                    "Loqo linki http:// və ya https:// ilə başlamalıdır."
                }
            }
            val payload = mapOf(
                "channelName" to cleanName,
                "streamUrl" to cleanUrl,
                "disabled" to false,
                "isNew" to true,
                "country" to cleanCountry,
                "category" to cleanCategory,
                "logoUrl" to cleanLogo,
                "note" to cleanNote,
                "updatedBy" to adminEmail,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("channel_overrides").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChannelOverride(overrideId: String): Result<Unit> {
        val docPath = "channel_overrides/$overrideId"
        return try {
            requireAdminEmail()
            require(overrideId.isNotBlank())
            db.collection("channel_overrides").document(overrideId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun bulkSetAllUsersSubscription(
        users: List<UserProfile>,
        activate: Boolean,
        durationDays: Int = 30,
    ): Result<Int> {
        return try {
            val adminEmail = requireAdminEmail()
            if (users.isEmpty()) return Result.success(0)
            val nowMs = System.currentTimeMillis()
            val chunks = users.chunked(400)
            var count = 0
            for (chunk in chunks) {
                val batch = db.batch()
                for (user in chunk) {
                    val targetId = user.userId.ifBlank { user.id }
                    if (targetId.isBlank()) continue
                    val ref = db.collection("users").document(targetId)
                    if (activate) {
                        val baseMs = maxOf(
                            nowMs,
                            if (user.hasActiveSubscription(nowMs)) {
                                user.subscriptionExpiresAt?.toDate()?.time ?: nowMs
                            } else {
                                nowMs
                            },
                        )
                        batch.update(
                            ref,
                            mapOf(
                                "subscriptionStatus" to SubscriptionConstants.STATUS_ACTIVE,
                                "planId" to SubscriptionConstants.PLAN_MONTHLY_PREMIUM,
                                "billingProvider" to "manual_verified",
                                "subscriptionExpiresAt" to Timestamp(Date(baseMs + durationDays * 86_400_000L)),
                                "lastActivatedBy" to adminEmail,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    } else {
                        batch.update(
                            ref,
                            mapOf(
                                "subscriptionStatus" to SubscriptionConstants.STATUS_EXPIRED,
                                "planId" to SubscriptionConstants.PLAN_FREE,
                                "billingProvider" to "manual_verified",
                                "subscriptionExpiresAt" to Timestamp(Date(nowMs)),
                                "lastActivatedBy" to adminEmail,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        )
                    }
                    count++
                }
                batch.commit().await()
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/*")
            Result.failure(e)
        }
    }
}
