package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DraftPreferences
import com.example.data.HeenaRepository
import com.example.data.SyncSnapshot
import com.example.model.AppLanguage
import com.example.model.AttachmentCategory
import com.example.model.DriverTrip
import com.example.model.SyncIndicatorState
import com.example.model.TripAttachment
import com.example.model.TripStatus
import com.example.util.IndianCurrencyAndWords
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DriverViewModel(
    private val repository: HeenaRepository,
    private val draftPrefs: DraftPreferences,
    val driverUid: String,
    val driverEmail: String,
    val driverPhone: String = ""
) : ViewModel() {

    private val normalizedPhone = IndianCurrencyAndWords.normalizePhoneE164(driverPhone)

    private val _isOnline = MutableStateFlow(true)
    private val _isUploading = MutableStateFlow(false)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val language: StateFlow<AppLanguage> = draftPrefs.languageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AppLanguage.EN
    )

    private val rawTripsStream = repository.observeDriverTrips(driverEmail, normalizedPhone, driverUid)
        .map<SyncSnapshot<DriverTrip>, UiState<SyncSnapshot<DriverTrip>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("DriverVM", "Error observing driver trips", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load trips"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val rawAttachmentsStream = repository.observeDriverAttachments(driverEmail, normalizedPhone, driverUid)
        .map<SyncSnapshot<TripAttachment>, UiState<SyncSnapshot<TripAttachment>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("DriverVM", "Error observing driver attachments", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load photos"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val tripsState: StateFlow<UiState<List<DriverTrip>>> = rawTripsStream.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(
                state.data.items.sortedWith(
                    compareBy<DriverTrip> {
                        when (it.statusEnum()) {
                            TripStatus.STARTED -> 0
                            TripStatus.PENDING -> 1
                            TripStatus.COMPLETED -> 2
                        }
                    }.thenByDescending { it.tripDate }
                )
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val attachmentsState: StateFlow<UiState<List<TripAttachment>>> = rawAttachmentsStream.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(
                state.data.items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val syncIndicator: StateFlow<SyncIndicatorState> = combine(
        _isOnline,
        _isUploading,
        rawTripsStream,
        rawAttachmentsStream
    ) { online, uploading, t, a ->
        val pending = listOf(t, a).any {
            @Suppress("UNCHECKED_CAST")
            (it as? UiState.Success<SyncSnapshot<*>>)?.data?.hasPendingWrites == true
        }
        when {
            !online -> SyncIndicatorState.OFFLINE_QUEUED
            uploading || pending -> SyncIndicatorState.SYNCING
            else -> SyncIndicatorState.SAVED
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SyncIndicatorState.SAVED)

    fun setOnlineStatus(online: Boolean) {
        _isOnline.value = online
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { draftPrefs.setLanguage(lang) }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun advanceTripStatus(trip: DriverTrip) {
        val next = when (trip.statusEnum()) {
            TripStatus.PENDING -> TripStatus.STARTED
            TripStatus.STARTED -> TripStatus.COMPLETED
            TripStatus.COMPLETED -> return
        }
        viewModelScope.launch {
            repository.updateDriverTripStatus(trip, next)
                .onSuccess { _snackbarMessage.value = "Trip marked as ${next.name}" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Unable to update trip status" }
        }
    }

    fun uploadTripPhoto(
        trip: DriverTrip,
        category: AttachmentCategory,
        caption: String,
        amountPaise: Long,
        imageBase64: String,
        alsoMarkCompleted: Boolean = false
    ) {
        viewModelScope.launch {
            _isUploading.value = true
            val att = TripAttachment(
                adminUid = trip.adminUid,
                tripId = trip.id,
                bookingId = trip.bookingId,
                partyId = "",
                partyName = trip.partyName,
                driverEmail = trip.driverEmail.ifBlank { driverEmail.trim().lowercase() },
                driverPhone = trip.driverPhone.ifBlank { normalizedPhone },
                driverUid = driverUid,
                companyId = trip.companyId,
                category = category.name,
                caption = caption,
                amountPaise = amountPaise,
                imageBase64 = imageBase64,
                uploadedByRole = "DRIVER",
                uploadedByUid = driverUid
            )
            val res = repository.saveTripAttachment(att)
            if (res.isSuccess && alsoMarkCompleted && trip.statusEnum() == TripStatus.STARTED) {
                repository.updateDriverTripStatus(trip, TripStatus.COMPLETED)
            }
            _isUploading.value = false
            res.onSuccess {
                _snackbarMessage.value = "Photo saved (${category.name})"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to upload photo"
            }
        }
    }
}
