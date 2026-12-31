package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppSettings
import com.example.data.model.ChannelOverride
import com.example.data.model.CloudUiState
import com.example.data.model.SubscriptionConstants
import com.example.data.model.SubscriptionRequest
import com.example.data.model.TvDisplayConfig
import com.example.data.model.UserProfile
import com.example.data.model.shortDeviceCode
import com.example.data.repository.AdminRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AdminTab {
    PENDING,
    USERS,
    HISTORY,
    SERVERS,
}

class AdminViewModel(
    private val repository: AdminRepository,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AdminTab.PENDING)
    val selectedTab: StateFlow<AdminTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _busyIds = MutableStateFlow<Set<String>>(emptySet())
    val busyIds: StateFlow<Set<String>> = _busyIds.asStateFlow()

    private val _isBulkBusy = MutableStateFlow(false)
    val isBulkBusy: StateFlow<Boolean> = _isBulkBusy.asStateFlow()

    private val _isUpdateBusy = MutableStateFlow(false)
    val isUpdateBusy: StateFlow<Boolean> = _isUpdateBusy.asStateFlow()

    private val _updateStatus = MutableStateFlow<Pair<Boolean, String>?>(null)
    val updateStatus: StateFlow<Pair<Boolean, String>?> = _updateStatus.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val globalSettingsState: StateFlow<AppSettings> =
        repository.observeGlobalSettings()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = AppSettings(allChannelsFree = false),
            )

    val channelOverridesState: StateFlow<List<ChannelOverride>> =
        repository.observeChannelOverrides()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList(),
            )

    val tvDisplayConfigsState: StateFlow<List<TvDisplayConfig>> =
        repository.observeTvDisplayConfigs()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = emptyList(),
            )

    val requestsState: StateFlow<CloudUiState<List<SubscriptionRequest>>> =
        repository.observeAllRequests()
            .map<List<SubscriptionRequest>, CloudUiState<List<SubscriptionRequest>>> {
                CloudUiState.Success(it)
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(CloudUiState.Error((fsErr ?: error).localizedMessage ?: "Sorğular yüklənmədi"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = CloudUiState.Loading,
            )

    val usersState: StateFlow<CloudUiState<List<UserProfile>>> =
        repository.observeAllUsers()
            .map<List<UserProfile>, CloudUiState<List<UserProfile>>> {
                CloudUiState.Success(it)
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(CloudUiState.Error((fsErr ?: error).localizedMessage ?: "İstifadəçilər yüklənmədi"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = CloudUiState.Loading,
            )

    fun selectTab(tab: AdminTab) {
        _selectedTab.value = tab
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun approveRequest(request: SubscriptionRequest) {
        if (request.status != SubscriptionConstants.REQ_PENDING) return
        val days = SubscriptionConstants.durationDaysForPlan(request.planId)
        val label = if (SubscriptionConstants.isYearlyPlan(request.planId)) "1 illik (365 gün)" else "30 günlük"
        viewModelScope.launch {
            _busyIds.value = _busyIds.value + request.id
            val result = repository.approveRequestAndActivate(request, durationDays = days)
            _busyIds.value = _busyIds.value - request.id
            result.onSuccess {
                _messages.tryEmit("${request.userEmail} üçün $label abunəlik aktivləşdirildi.")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Təsdiqləmə zamanı xəta baş verdi.")
            }
        }
    }

    fun rejectRequest(request: SubscriptionRequest, note: String) {
        if (request.status != SubscriptionConstants.REQ_PENDING) return
        viewModelScope.launch {
            _busyIds.value = _busyIds.value + request.id
            val result = repository.rejectRequest(request, note)
            _busyIds.value = _busyIds.value - request.id
            result.onSuccess {
                _messages.tryEmit("Sorğu rədd edildi.")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Rədd etmə zamanı xəta baş verdi.")
            }
        }
    }

    fun extendUser(user: UserProfile) {
        val key = user.userId.ifBlank { user.id }
        viewModelScope.launch {
            _busyIds.value = _busyIds.value + key
            val result = repository.extendUserSubscription(
                user = user,
                durationDays = SubscriptionConstants.MONTHLY_DURATION_DAYS,
                planId = SubscriptionConstants.PLAN_MONTHLY_PREMIUM,
            )
            _busyIds.value = _busyIds.value - key
            result.onSuccess {
                _messages.tryEmit("${user.email} abunəliyi +30 gün uzadıldı.")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Uzatma zamanı xəta baş verdi.")
            }
        }
    }

    fun extendUserYearly(user: UserProfile) {
        val key = user.userId.ifBlank { user.id }
        viewModelScope.launch {
            _busyIds.value = _busyIds.value + key
            val result = repository.extendUserSubscription(
                user = user,
                durationDays = SubscriptionConstants.YEARLY_DURATION_DAYS,
                planId = SubscriptionConstants.PLAN_YEARLY_PREMIUM,
            )
            _busyIds.value = _busyIds.value - key
            result.onSuccess {
                _messages.tryEmit("${user.email} abunəliyi +1 il (365 gün) uzadıldı.")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Uzatma zamanı xəta baş verdi.")
            }
        }
    }

    fun deactivateUser(user: UserProfile) {
        val key = user.userId.ifBlank { user.id }
        viewModelScope.launch {
            _busyIds.value = _busyIds.value + key
            val result = repository.deactivateUserSubscription(user)
            _busyIds.value = _busyIds.value - key
            result.onSuccess {
                _messages.tryEmit("${user.email} abunəliyi dayandırıldı.")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Dayandırma zamanı xəta baş verdi.")
            }
        }
    }

    fun resetDevices(user: UserProfile) {
        val key = user.userId.ifBlank { user.id }
        viewModelScope.launch {
            _busyIds.value = _busyIds.value + key
            val result = repository.resetUserDevices(user)
            _busyIds.value = _busyIds.value - key
            result.onSuccess {
                _messages.tryEmit("${user.email} üçün bağlanmış cihazlar sıfırlandı.")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Cihazlar sıfırlana bilmədi.")
            }
        }
    }

    fun setMaxDevices(user: UserProfile, maxDevices: Int) {
        if (user.effectiveMaxDevices() == maxDevices) return
        val key = user.userId.ifBlank { user.id }
        viewModelScope.launch {
            _busyIds.value = _busyIds.value + key
            val result = repository.updateUserMaxDevices(user, maxDevices)
            _busyIds.value = _busyIds.value - key
            result.onSuccess {
                _messages.tryEmit("${user.email} üçün cihaz limiti $maxDevices olaraq yeniləndi.")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Cihaz limiti yenilənə bilmədi.")
            }
        }
    }

    fun setAllChannelsFree(enabled: Boolean) {
        if (_isBulkBusy.value) return
        viewModelScope.launch {
            _isBulkBusy.value = true
            val result = repository.setAllChannelsFree(enabled)
            _isBulkBusy.value = false
            result.onSuccess {
                _messages.tryEmit(
                    if (enabled) {
                        "Bütün kanallar hamı üçün pulsuz edildi!"
                    } else {
                        "Pulsuz rejim bağlandı. Abunəlik qaydaları bərpa edildi."
                    }
                )
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Ayar yenilənə bilmədi.")
            }
        }
    }

    fun bulkSetAllUsers(users: List<UserProfile>, activate: Boolean) {
        if (_isBulkBusy.value || users.isEmpty()) return
        viewModelScope.launch {
            _isBulkBusy.value = true
            val result = repository.bulkSetAllUsersSubscription(users, activate, durationDays = 30)
            _isBulkBusy.value = false
            result.onSuccess { count ->
                _messages.tryEmit(
                    if (activate) {
                        "$count istifadəçinin abunəliyi +30 gün aktivləşdirildi."
                    } else {
                        "$count istifadəçinin abunəliyi deaktiv edildi."
                    }
                )
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Toplu əməliyyat zamanı xəta baş verdi.")
            }
        }
    }

    fun publishRemotePlaylist(url: String, label: String) {
        if (_isBulkBusy.value) return
        viewModelScope.launch {
            _isBulkBusy.value = true
            val result = repository.publishRemotePlaylist(url, label)
            _isBulkBusy.value = false
            result.onSuccess { version ->
                if (url.isBlank()) {
                    _messages.tryEmit("Bütün cihazlar daxili siyahıya qaytarıldı (v$version).")
                } else {
                    _messages.tryEmit("Yeni server siyahısı yayımlandı (v$version). Cihazlar avtomatik yenilənəcək!")
                }
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Server linki yayımlana bilmədi.")
            }
        }
    }

    fun publishAppUpdate(
        versionCode: Int,
        versionName: String,
        mobileUrl: String,
        tvUrl: String,
        changelog: String,
    ) {
        if (_isUpdateBusy.value) return
        viewModelScope.launch {
            _isUpdateBusy.value = true
            _updateStatus.value = null
            try {
                val result = repository.publishAppUpdate(
                    versionCode = versionCode,
                    versionName = versionName,
                    mobileUrl = mobileUrl,
                    tvUrl = tvUrl,
                    changelog = changelog,
                )
                result.onSuccess {
                    val msg = if (versionCode == 0) {
                        "Yeniləmə bildirişi bağlandı."
                    } else {
                        "v$versionName (#$versionCode) yeniləməsi bütün cihazlara göndərildi!"
                    }
                    _updateStatus.value = true to msg
                    _messages.tryEmit(msg)
                }.onFailure { err ->
                    val msg = err.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Yeniləmə yayımlana bilmədi."
                    _updateStatus.value = false to msg
                    _messages.tryEmit(msg)
                }
            } finally {
                _isUpdateBusy.value = false
            }
        }
    }

    fun setTvDeviceOverscan(
        deviceId: String,
        label: String,
        ownerEmail: String,
        leftPercent: Int,
        rightPercent: Int,
        topPercent: Int,
        bottomPercent: Int,
    ) {
        if (_isBulkBusy.value) return
        viewModelScope.launch {
            _isBulkBusy.value = true
            val result = repository.setTvDeviceOverscan(
                deviceId = deviceId,
                label = label,
                ownerEmail = ownerEmail,
                leftPercent = leftPercent,
                rightPercent = rightPercent,
                topPercent = topPercent,
                bottomPercent = bottomPercent,
            )
            _isBulkBusy.value = false
            val code = shortDeviceCode(deviceId)
            result.onSuccess { m ->
                _messages.tryEmit(
                    if (!m.hasAny) {
                        "$label (#$code) tam ekrana (0%) qaytarıldı."
                    } else {
                        "$label (#$code): Sol ${m.leftPercent}% • Sağ ${m.rightPercent}% • Üst ${m.topPercent}% • Alt ${m.bottomPercent}%"
                    }
                )
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "TV ekran ayarı saxlanıla bilmədi.")
            }
        }
    }

    fun saveChannelOverride(
        channelName: String,
        streamUrl: String,
        disabled: Boolean,
        note: String,
        onSaved: () -> Unit = {},
    ) {
        if (_isBulkBusy.value) return
        viewModelScope.launch {
            _isBulkBusy.value = true
            val result = repository.saveChannelOverride(channelName, streamUrl, disabled, note)
            _isBulkBusy.value = false
            result.onSuccess {
                _messages.tryEmit(
                    if (disabled) {
                        "$channelName bütün cihazlarda gizlədildi."
                    } else {
                        "$channelName linki bütün cihazlarda yeniləndi!"
                    }
                )
                onSaved()
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Kanal düzəlişi saxlanıla bilmədi.")
            }
        }
    }

    fun addCustomChannel(
        channelName: String,
        streamUrl: String,
        country: String,
        category: String,
        logoUrl: String,
        note: String,
        onSaved: () -> Unit = {},
    ) {
        if (_isBulkBusy.value) return
        viewModelScope.launch {
            _isBulkBusy.value = true
            val result = repository.addCustomChannel(
                channelName = channelName,
                streamUrl = streamUrl,
                country = country,
                category = category,
                logoUrl = logoUrl,
                note = note,
            )
            _isBulkBusy.value = false
            result.onSuccess {
                _messages.tryEmit("$channelName bütün cihazlara əlavə edildi!")
                onSaved()
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Kanal əlavə edilə bilmədi.")
            }
        }
    }

    fun deleteChannelOverride(override: ChannelOverride) {
        viewModelScope.launch {
            _busyIds.value = _busyIds.value + override.id
            val result = repository.deleteChannelOverride(override.id)
            _busyIds.value = _busyIds.value - override.id
            result.onSuccess {
                _messages.tryEmit("${override.channelName} düzəlişi silindi.")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Düzəliş silinə bilmədi.")
            }
        }
    }
}
