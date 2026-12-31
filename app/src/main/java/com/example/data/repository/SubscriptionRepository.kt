package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AppSettings
import com.example.data.model.ChannelOverride
import com.example.data.model.SubscriptionConstants
import com.example.data.model.SubscriptionRequest
import com.example.data.model.TvDisplayConfig
import com.example.data.model.UserProfile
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

class SubscriptionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Zəhmət olmasa əvvəlcə Google hesabı ilə daxil olun.")
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = (user.displayName ?: user.email?.substringBefore('@') ?: "İstifadəçi")
                    .trim()
                    .take(120)
                    .ifBlank { "İstifadəçi" }
                val safeEmail = (user.email ?: "unknown@example.com").trim().take(254)
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("email", safeEmail)
                    put("displayName", safeName)
                    user.photoUrl?.toString()?.takeIf { it.isNotBlank() && it.length <= 500 }?.let {
                        put("photoUrl", it)
                    }
                    put("subscriptionStatus", SubscriptionConstants.STATUS_INACTIVE)
                    put("planId", SubscriptionConstants.PLAN_FREE)
                    put("billingProvider", "none")
                    put("maxDevices", SubscriptionConstants.DEFAULT_MAX_DEVICES)
                    put("boundDeviceIds", emptyList<String>())
                    put("boundDeviceLabels", emptyList<String>())
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                }
                throw error
            }
    }

    fun observeUserRequests(userId: String): Flow<List<SubscriptionRequest>> {
        val path = "subscription_requests"
        return db.collection(path)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    SubscriptionRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    suspend fun submitSubscriptionRequest(
        userEmail: String,
        userName: String,
        paymentReference: String,
        planId: String = SubscriptionConstants.PLAN_MONTHLY_PREMIUM,
    ): Result<Unit> {
        var docPath = "subscription_requests"
        return try {
            val uid = requireUserId()
            val cleanRef = paymentReference.trim()
            require(cleanRef.length in 4..120) {
                "Ödəniş kodu 4–120 simvol arasında olmalıdır."
            }
            val safePlanId = if (SubscriptionConstants.isYearlyPlan(planId)) {
                SubscriptionConstants.PLAN_YEARLY_PREMIUM
            } else {
                SubscriptionConstants.PLAN_MONTHLY_PREMIUM
            }
            val safeAmount = SubscriptionConstants.priceForPlan(safePlanId)
            val safeName = userName.trim().take(120).ifBlank { "İstifadəçi" }
            val safeEmail = userEmail.trim().take(254).ifBlank { "unknown@example.com" }
            val docRef = db.collection("subscription_requests").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "userEmail" to safeEmail,
                "userName" to safeName,
                "planId" to safePlanId,
                "amountAzn" to safeAmount,
                "paymentReference" to cleanRef,
                "status" to SubscriptionConstants.REQ_PENDING,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun bindDeviceIfAllowed(
        userId: String,
        deviceId: String,
        deviceLabel: String,
    ): Result<Boolean> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            if (uid != userId) return Result.failure(SecurityException("İcazəsiz cihaz qeydiyyatı."))
            val cleanId = deviceId.trim()
            val cleanLabel = deviceLabel.trim().take(64).ifBlank { "Android cihaz" }
            require(cleanId.length in 8..80) { "Yanlış cihaz identifikatoru." }

            val docRef = db.collection("users").document(userId)
            val bound = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) return@runTransaction false

                val rawMax = snap.getLong("maxDevices")?.toInt()
                    ?: SubscriptionConstants.DEFAULT_MAX_DEVICES
                val maxDevices = rawMax.coerceIn(1, SubscriptionConstants.MAX_ALLOWED_DEVICES)

                @Suppress("UNCHECKED_CAST")
                val currentIds = (snap.get("boundDeviceIds") as? List<String>)
                    ?.filter { it.isNotBlank() }
                    ?: emptyList()

                if (cleanId in currentIds) {
                    return@runTransaction true
                }

                if (currentIds.size >= maxDevices) {
                    return@runTransaction false
                }

                @Suppress("UNCHECKED_CAST")
                val rawLabels = (snap.get("boundDeviceLabels") as? List<String>) ?: emptyList()
                val alignedLabels = currentIds.mapIndexed { idx, _ ->
                    rawLabels.getOrNull(idx)?.trim()?.take(64)?.ifBlank { "Android cihaz" }
                        ?: "Android cihaz"
                }

                val newIds = currentIds + cleanId
                val newLabels = alignedLabels + cleanLabel
                tx.update(
                    docRef,
                    mapOf(
                        "boundDeviceIds" to newIds,
                        "boundDeviceLabels" to newLabels,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                true
            }.await()

            Result.success(bound)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelPendingRequest(requestId: String): Result<Unit> {
        val docPath = "subscription_requests/$requestId"
        return try {
            requireUserId()
            require(requestId.isNotBlank())
            db.collection("subscription_requests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeGlobalSettings(): Flow<AppSettings> {
        return db.collection("app_settings").document("global")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) {
                    AppSettings(allChannelsFree = false)
                } else {
                    snapshot.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppSettings(allChannelsFree = false)
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(AppSettings(allChannelsFree = false))
            }
    }

    fun observeChannelOverrides(): Flow<List<ChannelOverride>> {
        return db.collection("channel_overrides")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ChannelOverride::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
    }

    fun observeTvDisplayConfig(deviceId: String): Flow<TvDisplayConfig?> {
        val cleanId = deviceId.trim()
        if (cleanId.length < 8) return kotlinx.coroutines.flow.flowOf(null)
        return db.collection("tv_display_configs").document(cleanId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(
                    TvDisplayConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(null)
            }
    }

    suspend fun registerTvDeviceIfNeeded(
        deviceId: String,
        label: String,
        ownerEmail: String,
    ) {
        val cleanId = deviceId.trim()
        if (cleanId.length < 8 || auth.currentUser == null) return
        val cleanLabel = label.trim().ifBlank { "Android TV" }.take(80)
        val cleanEmail = ownerEmail.trim().take(254)
        val ref = db.collection("tv_display_configs").document(cleanId)
        runCatching {
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "deviceId" to cleanId,
                        "label" to cleanLabel,
                        "ownerEmail" to cleanEmail,
                        "overscanPercent" to 0,
                        "overscanHorizontalPercent" to 0,
                        "overscanVerticalPercent" to 0,
                        "overscanLeftPercent" to 0,
                        "overscanRightPercent" to 0,
                        "overscanTopPercent" to 0,
                        "overscanBottomPercent" to 0,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val existingLabel = snap.getString("label").orEmpty()
                val existingEmail = snap.getString("ownerEmail").orEmpty()
                if (existingLabel != cleanLabel || existingEmail != cleanEmail) {
                    ref.update(
                        mapOf(
                            "label" to cleanLabel,
                            "ownerEmail" to cleanEmail,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
        }
    }
}
