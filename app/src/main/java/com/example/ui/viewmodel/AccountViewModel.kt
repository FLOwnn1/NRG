package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CloudUiState
import com.example.data.model.SubscriptionRequest
import com.example.data.model.UserProfile
import com.example.data.repository.SubscriptionRepository
import com.google.firebase.auth.FirebaseUser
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

class AccountViewModel(
    private val repository: SubscriptionRepository,
    private val currentUser: FirebaseUser,
) : ViewModel() {

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _isBindingDevice = MutableStateFlow(false)
    val isBindingDevice: StateFlow<Boolean> = _isBindingDevice.asStateFlow()

    private val _deviceBindFailed = MutableStateFlow(false)
    val deviceBindFailed: StateFlow<Boolean> = _deviceBindFailed.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUser)
        }
    }

    val profileState: StateFlow<CloudUiState<UserProfile?>> =
        repository.observeUserProfile(currentUser.uid)
            .map<UserProfile?, CloudUiState<UserProfile?>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(CloudUiState.Error((firestoreError ?: error).localizedMessage ?: "Profil yüklənmədi"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = CloudUiState.Loading,
            )

    val userRequestsState: StateFlow<CloudUiState<List<SubscriptionRequest>>> =
        repository.observeUserRequests(currentUser.uid)
            .map<List<SubscriptionRequest>, CloudUiState<List<SubscriptionRequest>>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(CloudUiState.Error((firestoreError ?: error).localizedMessage ?: "Sorğular yüklənmədi"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = CloudUiState.Loading,
            )

    fun submitPaymentReference(
        reference: String,
        planId: String = com.example.data.model.SubscriptionConstants.PLAN_MONTHLY_PREMIUM,
    ) {
        val clean = reference.trim()
        if (clean.length !in 4..120) {
            _messages.tryEmit("Ödəniş kodu ən azı 4 simvol olmalıdır.")
            return
        }
        val isYearly = com.example.data.model.SubscriptionConstants.isYearlyPlan(planId)
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.submitSubscriptionRequest(
                userEmail = currentUser.email ?: "",
                userName = currentUser.displayName ?: currentUser.email?.substringBefore('@') ?: "İstifadəçi",
                paymentReference = clean,
                planId = planId,
            )
            _isSubmitting.value = false
            result.onSuccess {
                _messages.tryEmit(
                    if (isYearly) {
                        "İllik abunəlik sorğunuz göndərildi. Təsdiqlənəndə 1 illik abunəlik açılacaq."
                    } else {
                        "Aylıq abunəlik sorğunuz göndərildi. Təsdiqlənəndə 30 günlük abunəlik açılacaq."
                    }
                )
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Sorğu göndərilə bilmədi.")
            }
        }
    }

    fun bindCurrentDevice(deviceId: String, deviceLabel: String) {
        if (_isBindingDevice.value || deviceId.isBlank()) return
        viewModelScope.launch {
            _isBindingDevice.value = true
            val result = repository.bindDeviceIfAllowed(
                userId = currentUser.uid,
                deviceId = deviceId,
                deviceLabel = deviceLabel,
            )
            _isBindingDevice.value = false
            result.onSuccess { allowed ->
                _deviceBindFailed.value = !allowed
            }.onFailure {
                _deviceBindFailed.value = true
            }
        }
    }

    fun cancelRequest(requestId: String) {
        viewModelScope.launch {
            val result = repository.cancelPendingRequest(requestId)
            result.onSuccess {
                _messages.tryEmit("Sorğu ləğv edildi.")
            }.onFailure {
                _messages.tryEmit("Sorğu ləğv edilə bilmədi.")
            }
        }
    }
}
