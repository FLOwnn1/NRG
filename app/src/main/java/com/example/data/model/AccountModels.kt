package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object SubscriptionConstants {
    const val ADMIN_EMAIL = "kazimlirecebelix@gmail.com"
    const val PLAN_FREE = "free"
    const val PLAN_MONTHLY_PREMIUM = "monthly_premium"
    const val PLAN_YEARLY_PREMIUM = "yearly_premium"
    const val STATUS_INACTIVE = "inactive"
    const val STATUS_ACTIVE = "active"
    const val STATUS_EXPIRED = "expired"
    const val REQ_PENDING = "pending"
    const val REQ_APPROVED = "approved"
    const val REQ_REJECTED = "rejected"
    const val MONTHLY_PRICE_AZN = 4.99
    const val YEARLY_PRICE_AZN = 39.99
    const val MONTHLY_DURATION_DAYS = 30
    const val YEARLY_DURATION_DAYS = 365
    const val FREE_CHANNEL_LIMIT = 10
    const val DEFAULT_MAX_DEVICES = 1
    const val MAX_ALLOWED_DEVICES = 10

    fun isYearlyPlan(planId: String?): Boolean = planId == PLAN_YEARLY_PREMIUM

    fun durationDaysForPlan(planId: String?): Int {
        return if (isYearlyPlan(planId)) YEARLY_DURATION_DAYS else MONTHLY_DURATION_DAYS
    }

    fun priceForPlan(planId: String?): Double {
        return if (isYearlyPlan(planId)) YEARLY_PRICE_AZN else MONTHLY_PRICE_AZN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val subscriptionStatus: String = SubscriptionConstants.STATUS_INACTIVE,
    val planId: String = SubscriptionConstants.PLAN_FREE,
    val billingProvider: String = "none",
    val subscriptionExpiresAt: Timestamp? = null,
    val lastActivatedBy: String? = null,
    val maxDevices: Int = SubscriptionConstants.DEFAULT_MAX_DEVICES,
    val boundDeviceIds: List<String> = emptyList(),
    val boundDeviceLabels: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun hasActiveSubscription(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (subscriptionStatus != SubscriptionConstants.STATUS_ACTIVE) return false
        val expiresMs = subscriptionExpiresAt?.toDate()?.time ?: return false
        return expiresMs > nowMs
    }

    fun remainingDays(nowMs: Long = System.currentTimeMillis()): Int {
        val expiresMs = subscriptionExpiresAt?.toDate()?.time ?: return 0
        val diff = expiresMs - nowMs
        if (diff <= 0L) return 0
        return ((diff + 86_399_999L) / 86_400_000L).toInt()
    }

    fun effectiveMaxDevices(): Int {
        return maxDevices.coerceIn(1, SubscriptionConstants.MAX_ALLOWED_DEVICES)
    }

    fun isDeviceBound(deviceId: String): Boolean {
        return deviceId.isNotBlank() && deviceId in boundDeviceIds
    }

    fun isDeviceAuthorized(deviceId: String): Boolean {
        if (deviceId.isBlank()) return false
        return deviceId in boundDeviceIds
    }

    fun isDeviceLimitReached(deviceId: String): Boolean {
        return deviceId.isNotBlank() &&
            deviceId !in boundDeviceIds &&
            boundDeviceIds.size >= effectiveMaxDevices()
    }
}

@Keep
@IgnoreExtraProperties
data class SubscriptionRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val planId: String = SubscriptionConstants.PLAN_MONTHLY_PREMIUM,
    val amountAzn: Double = SubscriptionConstants.MONTHLY_PRICE_AZN,
    val paymentReference: String = "",
    val status: String = SubscriptionConstants.REQ_PENDING,
    val reviewedBy: String? = null,
    val reviewNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    val allChannelsFree: Boolean = false,
    val remotePlaylistUrl: String = "",
    val remotePlaylistVersion: Long = 0L,
    val remotePlaylistLabel: String = "",
    val tvOverscanPercent: Int = 0,
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val updateMobileUrl: String = "",
    val updateTvUrl: String = "",
    val updateChangelog: String = "",
    val updatedBy: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun updateUrlFor(isTvEdition: Boolean): String {
        val candidate = if (isTvEdition) updateTvUrl.trim() else updateMobileUrl.trim()
        return candidate.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }.orEmpty()
    }

    fun hasNewerUpdate(currentVersionCode: Int, isTvEdition: Boolean): Boolean {
        return latestVersionCode > currentVersionCode && updateUrlFor(isTvEdition).isNotEmpty()
    }
}

@Keep
@IgnoreExtraProperties
data class ChannelOverride(
    @DocumentId val id: String = "",
    val channelName: String = "",
    val streamUrl: String = "",
    val disabled: Boolean = false,
    val note: String = "",
    val isNew: Boolean = false,
    val country: String = "",
    val category: String = "",
    val logoUrl: String = "",
    val updatedBy: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TvDisplayConfig(
    @DocumentId val id: String = "",
    val deviceId: String = "",
    val label: String = "",
    val ownerEmail: String = "",
    val overscanPercent: Int = 0,
    val overscanHorizontalPercent: Int = -1,
    val overscanVerticalPercent: Int = -1,
    val overscanLeftPercent: Int = -1,
    val overscanRightPercent: Int = -1,
    val overscanTopPercent: Int = -1,
    val overscanBottomPercent: Int = -1,
    val updatedBy: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun effectiveHorizontalPercent(): Int {
        val raw = if (overscanHorizontalPercent >= 0) overscanHorizontalPercent else overscanPercent
        return raw.coerceIn(0, 25)
    }

    fun effectiveVerticalPercent(): Int {
        val raw = if (overscanVerticalPercent >= 0) overscanVerticalPercent else overscanPercent
        return raw.coerceIn(0, 25)
    }

    fun effectiveLeftPercent(): Int {
        val raw = if (overscanLeftPercent >= 0) overscanLeftPercent else (effectiveHorizontalPercent() / 2)
        return raw.coerceIn(0, 20)
    }

    fun effectiveRightPercent(): Int {
        val raw = if (overscanRightPercent >= 0) overscanRightPercent else (effectiveHorizontalPercent() - (effectiveHorizontalPercent() / 2))
        return raw.coerceIn(0, 20)
    }

    fun effectiveTopPercent(): Int {
        val raw = if (overscanTopPercent >= 0) overscanTopPercent else (effectiveVerticalPercent() / 2)
        return raw.coerceIn(0, 20)
    }

    fun effectiveBottomPercent(): Int {
        val raw = if (overscanBottomPercent >= 0) overscanBottomPercent else (effectiveVerticalPercent() - (effectiveVerticalPercent() / 2))
        return raw.coerceIn(0, 20)
    }
}

fun shortDeviceCode(deviceId: String): String {
    return deviceId.trim().take(8).uppercase(java.util.Locale.ROOT)
}

/**
 * Normalizes channel names across Turkish/Azerbaijani diacritics (İ/I/ı/i, ə/e, ş/s, ç/c, ğ/g, ö/o, ü/u),
 * combining marks, punctuation, whitespace, and trailing resolution tags like "(1080p)" or "(720p)"
 * so hiding/hotfixing "APA TV" matches "APA TV (1080p)" and "Idman TV" matches "İdman TV".
 */
fun normalizeChannelKey(channelName: String): String {
    val lowered = channelName.trim()
        .replace('İ', 'i')
        .replace('I', 'i')
        .replace('ı', 'i')
        .lowercase(java.util.Locale.ROOT)
        .replace("\u0307", "")
        .replace('ə', 'e')
        .replace('ş', 's')
        .replace('ç', 'c')
        .replace('ğ', 'g')
        .replace('ö', 'o')
        .replace('ü', 'u')
    val withoutRes = lowered
        .replace(Regex("\\s*\\(\\s*\\d{3,4}p\\s*\\)\\s*"), " ")
        .replace(Regex("\\s*\\(\\s*(hd|fhd|sd|uhd|4k)\\s*\\)\\s*"), " ")
    return withoutRes.replace(Regex("[^a-z0-9]+"), "")
}

fun channelOverrideDocId(channelName: String): String {
    val normalized = normalizeChannelKey(channelName)
    val slug = channelName.trim().lowercase(java.util.Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(80)
    val hash = (normalized.hashCode().toUInt()).toString(16)
    return if (slug.isBlank()) "ch_$hash" else "${slug}_$hash"
}

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}
