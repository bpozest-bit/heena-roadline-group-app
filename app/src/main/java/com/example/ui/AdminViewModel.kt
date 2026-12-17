package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BookingDraft
import com.example.data.DraftPreferences
import com.example.data.HeenaRepository
import com.example.data.InvoiceDraft
import com.example.data.PartyDraft
import com.example.data.PaymentDraft
import com.example.data.SyncSnapshot
import com.example.model.AppLanguage
import com.example.model.AttendanceStatus
import com.example.model.Booking
import com.example.model.CompanyConfig
import com.example.model.CompanyId
import com.example.model.DEFAULT_VEHICLE_CATEGORIES
import com.example.model.Driver
import com.example.model.DriverAttendance
import com.example.model.DriverTrip
import com.example.model.Invoice
import com.example.model.Party
import com.example.model.Payment
import com.example.model.SyncIndicatorState
import com.example.model.TripAttachment
import com.example.model.TripStatus
import com.example.model.Vehicle
import com.example.util.IndianCurrencyAndWords
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class PartyLedgerSummary(
    val party: Party,
    val tripCount: Int,
    val totalBookedPaise: Long,
    val totalBilledPaise: Long,
    val totalPaidPaise: Long
) {
    val effectiveBilledPaise: Long get() = if (totalBilledPaise > 0L) totalBilledPaise else totalBookedPaise
    val pendingPaise: Long get() = (effectiveBilledPaise - totalPaidPaise).coerceAtLeast(0L)
}

data class CompanyReportBucket(
    val company: CompanyId,
    val tripCount: Int,
    val revenuePaise: Long,
    val labourPaise: Long,
    val collectedPaise: Long
)

data class PeriodReportSummary(
    val totalTrips: Int,
    val completedTrips: Int,
    val totalRevenuePaise: Long,
    val totalCollectedPaise: Long,
    val totalPendingPaise: Long,
    val byCompany: List<CompanyReportBucket>
)

data class DriverWorkSummary(
    val driver: Driver,
    val todayStatus: AttendanceStatus,
    val dayCompletedTrips: Int,
    val dayFeras: Long,
    val weekCompletedTrips: Int,
    val weekFeras: Long,
    val monthCompletedTrips: Int,
    val monthFeras: Long,
    val monthPresentDays: Int,
    val monthHalfDays: Int,
    val monthLeaveDays: Int,
    val monthEstimatedWagePaise: Long,
    val monthEstimatedCommissionPaise: Long
) {
    val monthTotalPayablePaise: Long get() = monthEstimatedWagePaise + monthEstimatedCommissionPaise
}

class AdminViewModel(
    private val repository: HeenaRepository,
    private val draftPrefs: DraftPreferences,
    val adminUid: String,
    val adminName: String,
    val adminEmail: String
) : ViewModel() {

    private val _isOnline = MutableStateFlow(true)
    private val _isDraftSaving = MutableStateFlow(false)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val language: StateFlow<AppLanguage> = draftPrefs.languageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AppLanguage.EN
    )

    val activeCompanyFilter: StateFlow<String> = draftPrefs.activeCompanyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = "ALL"
    )

    val vehicleCategories: StateFlow<List<String>> = draftPrefs.vehicleCategoriesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DEFAULT_VEHICLE_CATEGORIES
    )

    val bookingDraft: StateFlow<BookingDraft> = draftPrefs.bookingDraftFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = BookingDraft()
    )

    val partyDraft: StateFlow<PartyDraft> = draftPrefs.partyDraftFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PartyDraft()
    )

    val paymentDraft: StateFlow<PaymentDraft> = draftPrefs.paymentDraftFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PaymentDraft()
    )

    val invoiceDraft: StateFlow<InvoiceDraft> = draftPrefs.invoiceDraftFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = InvoiceDraft()
    )

    private val companyConfigsStream = wrapSnapshotFlow("companyConfigs", repository.observeCompanyConfigs(adminUid))
    private val vehiclesStream = wrapSnapshotFlow("vehicles", repository.observeVehicles(adminUid))
    private val driversStream = wrapSnapshotFlow("drivers", repository.observeDrivers(adminUid))
    private val attendanceStream = wrapSnapshotFlow("driverAttendance", repository.observeDriverAttendance(adminUid))
    private val partiesStream = wrapSnapshotFlow("parties", repository.observeParties(adminUid))
    private val rawBookingsStream = wrapSnapshotFlow("bookings", repository.observeBookings(adminUid))
    private val driverTripsStream = wrapSnapshotFlow("driverTrips", repository.observeAdminDriverTrips(adminUid))
    private val attachmentsStream = wrapSnapshotFlow("tripAttachments", repository.observeAdminAttachments(adminUid))
    private val invoicesStream = wrapSnapshotFlow("invoices", repository.observeInvoices(adminUid))
    private val paymentsStream = wrapSnapshotFlow("payments", repository.observePayments(adminUid))

    val companyConfigsState: StateFlow<UiState<List<CompanyConfig>>> = companyConfigsStream.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(state.data.items)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val vehiclesState: StateFlow<UiState<List<Vehicle>>> = vehiclesStream.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(state.data.items.sortedBy { it.vehicleNumber })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val driversState: StateFlow<UiState<List<Driver>>> = driversStream.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(state.data.items.sortedBy { it.name.lowercase() })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val attendanceState: StateFlow<UiState<List<DriverAttendance>>> = attendanceStream.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(state.data.items)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val partiesState: StateFlow<UiState<List<Party>>> = partiesStream.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(state.data.items.sortedBy { it.name.lowercase() })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val bookingsState: StateFlow<UiState<List<Booking>>> = combine(
        rawBookingsStream,
        driverTripsStream
    ) { bookingsRes, tripsRes ->
        when (bookingsRes) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> bookingsRes
            is UiState.Success -> {
                val tripStatusByBookingId = (tripsRes as? UiState.Success)?.data?.items
                    ?.associate { it.bookingId to it.status }
                    .orEmpty()
                val merged = bookingsRes.data.items.map { b ->
                    val driverStatus = tripStatusByBookingId[b.id]
                    if (driverStatus != null && driverStatus != b.status) {
                        b.copy(status = driverStatus)
                    } else {
                        b
                    }
                }.sortedWith(
                    compareByDescending<Booking> { it.bookingDate }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
                UiState.Success(merged)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminDriverTripsState: StateFlow<UiState<List<DriverTrip>>> = driverTripsStream.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(state.data.items.sortedByDescending { it.tripDate })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val attachmentsState: StateFlow<UiState<List<TripAttachment>>> = attachmentsStream.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(
                state.data.items.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val invoicesState: StateFlow<UiState<List<Invoice>>> = invoicesStream.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(
                state.data.items.sortedWith(
                    compareByDescending<Invoice> { it.invoiceDate }
                        .thenByDescending { it.invoiceNumber }
                )
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val paymentsState: StateFlow<UiState<List<Payment>>> = paymentsStream.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(
                state.data.items.sortedWith(
                    compareByDescending<Payment> { it.paymentDate }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val partyLedgerSummaries: StateFlow<List<PartyLedgerSummary>> = combine(
        partiesState,
        bookingsState,
        invoicesState,
        paymentsState
    ) { pState, bState, iState, payState ->
        val parties = (pState as? UiState.Success)?.data.orEmpty()
        val bookings = (bState as? UiState.Success)?.data.orEmpty()
        val invoices = (iState as? UiState.Success)?.data.orEmpty()
        val payments = (payState as? UiState.Success)?.data.orEmpty()

        parties.map { party ->
            val pBookings = bookings.filter {
                it.partyId == party.id || it.partyName.equals(party.name, ignoreCase = true)
            }
            val pInvoices = invoices.filter {
                it.partyId == party.id || it.partyName.equals(party.name, ignoreCase = true)
            }
            val pPayments = payments.filter {
                it.partyId == party.id || it.partyName.equals(party.name, ignoreCase = true)
            }
            PartyLedgerSummary(
                party = party,
                tripCount = pBookings.size,
                totalBookedPaise = pBookings.sumOf { it.totalAmountPaise },
                totalBilledPaise = pInvoices.sumOf { it.totalPaise },
                totalPaidPaise = pPayments.sumOf { it.amountPaise }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val driverWorkSummaries: StateFlow<List<DriverWorkSummary>> = combine(
        driversState,
        attendanceState,
        bookingsState
    ) { dState, attState, bState ->
        val drivers = (dState as? UiState.Success)?.data.orEmpty()
        val attendanceList = (attState as? UiState.Success)?.data.orEmpty()
        val bookings = (bState as? UiState.Success)?.data.orEmpty()

        val today = IndianCurrencyAndWords.todayIsoDate()
        val monthPrefix = today.take(7)
        val weekStart = weekStartIsoDate()

        drivers.map { driver ->
            val driverBookings = bookings.filter {
                (driver.id.isNotBlank() && it.driverId == driver.id) ||
                    it.driverName.equals(driver.name, ignoreCase = true)
            }
            val completedBookings = driverBookings.filter { it.statusEnum() == TripStatus.COMPLETED }
            val hasStartedToday = driverBookings.any {
                it.bookingDate == today && it.statusEnum() == TripStatus.STARTED
            }

            val dayCompleted = completedBookings.filter { it.bookingDate == today }
            val weekCompleted = completedBookings.filter { it.bookingDate >= weekStart && it.bookingDate <= today }
            val monthCompleted = completedBookings.filter { it.bookingDate.startsWith(monthPrefix) }

            val driverAtt = attendanceList.filter { it.driverId == driver.id }
            val todayRecord = driverAtt.firstOrNull { it.attendanceDate == today }
            val todayStatus = when {
                todayRecord != null -> todayRecord.statusEnum()
                hasStartedToday -> AttendanceStatus.ON_TRIP
                else -> AttendanceStatus.PRESENT
            }

            val monthAtt = driverAtt.filter { it.attendanceDate.startsWith(monthPrefix) }
            val presentDays = monthAtt.count {
                it.statusEnum() == AttendanceStatus.PRESENT || it.statusEnum() == AttendanceStatus.ON_TRIP
            }
            val halfDays = monthAtt.count { it.statusEnum() == AttendanceStatus.HALF_DAY }
            val leaveDays = monthAtt.count { it.statusEnum() == AttendanceStatus.LEAVE }

            val wagePaise = (presentDays * driver.dailyWagePaise) + (halfDays * (driver.dailyWagePaise / 2L))
            val commissionPaise = monthCompleted.size * driver.perTripCommissionPaise

            DriverWorkSummary(
                driver = driver,
                todayStatus = todayStatus,
                dayCompletedTrips = dayCompleted.size,
                dayFeras = dayCompleted.sumOf { it.feraCount },
                weekCompletedTrips = weekCompleted.size,
                weekFeras = weekCompleted.sumOf { it.feraCount },
                monthCompletedTrips = monthCompleted.size,
                monthFeras = monthCompleted.sumOf { it.feraCount },
                monthPresentDays = presentDays,
                monthHalfDays = halfDays,
                monthLeaveDays = leaveDays,
                monthEstimatedWagePaise = wagePaise,
                monthEstimatedCommissionPaise = commissionPaise
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val syncIndicator: StateFlow<SyncIndicatorState> = combine(
        _isOnline,
        _isDraftSaving,
        rawBookingsStream,
        partiesStream,
        invoicesStream,
        attachmentsStream
    ) { values ->
        val online = values[0] as Boolean
        val draftSaving = values[1] as Boolean
        val pending = listOf(values[2], values[3], values[4], values[5]).any {
            @Suppress("UNCHECKED_CAST")
            (it as? UiState.Success<SyncSnapshot<*>>)?.data?.hasPendingWrites == true
        }
        when {
            !online -> SyncIndicatorState.OFFLINE_QUEUED
            draftSaving || pending -> SyncIndicatorState.SYNCING
            else -> SyncIndicatorState.SAVED
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SyncIndicatorState.SAVED)

    init {
        viewModelScope.launch {
            repository.ensureWorkspaceAndCompanyConfigs(adminUid, adminName, adminEmail)
        }
    }

    private fun weekStartIsoDate(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun <T> wrapSnapshotFlow(
        tag: String,
        flow: Flow<SyncSnapshot<T>>
    ): StateFlow<UiState<SyncSnapshot<T>>> =
        flow
            .map<SyncSnapshot<T>, UiState<SyncSnapshot<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("AdminVM", "Error observing $tag", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $tag"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun setOnlineStatus(online: Boolean) {
        _isOnline.value = online
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { draftPrefs.setLanguage(lang) }
    }

    fun updateAdminPin(
        currentPin: String,
        newPin: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val res = draftPrefs.updateAdminPin(currentPin, newPin)
            res.onSuccess { _snackbarMessage.value = "Admin PIN updated" }
            onResult(res)
        }
    }

    fun setCompanyFilter(filter: String) {
        viewModelScope.launch { draftPrefs.setActiveCompany(filter) }
    }

    // --- Auto-Save Drafts ---

    fun updateBookingDraft(draft: BookingDraft) {
        viewModelScope.launch {
            _isDraftSaving.value = true
            draftPrefs.saveBookingDraft(draft)
            _isDraftSaving.value = false
        }
    }

    fun clearBookingDraft() {
        viewModelScope.launch { draftPrefs.clearBookingDraft() }
    }

    fun updatePartyDraft(draft: PartyDraft) {
        viewModelScope.launch {
            _isDraftSaving.value = true
            draftPrefs.savePartyDraft(draft)
            _isDraftSaving.value = false
        }
    }

    fun clearPartyDraft() {
        viewModelScope.launch { draftPrefs.clearPartyDraft() }
    }

    fun updatePaymentDraft(draft: PaymentDraft) {
        viewModelScope.launch {
            _isDraftSaving.value = true
            draftPrefs.savePaymentDraft(draft)
            _isDraftSaving.value = false
        }
    }

    fun clearPaymentDraft() {
        viewModelScope.launch { draftPrefs.clearPaymentDraft() }
    }

    fun updateInvoiceDraft(draft: InvoiceDraft) {
        viewModelScope.launch {
            _isDraftSaving.value = true
            draftPrefs.saveInvoiceDraft(draft)
            _isDraftSaving.value = false
        }
    }

    fun clearInvoiceDraft() {
        viewModelScope.launch { draftPrefs.clearInvoiceDraft() }
    }

    // --- Vehicle Categories ---

    fun addVehicleCategory(category: String) {
        val clean = category.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val current = vehicleCategories.value
            if (current.none { it.equals(clean, ignoreCase = true) }) {
                draftPrefs.saveVehicleCategories(current + clean)
                _snackbarMessage.value = "Category added: $clean"
            }
        }
    }

    fun renameVehicleCategory(oldName: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val updated = vehicleCategories.value.map { if (it == oldName) clean else it }.distinct()
            draftPrefs.saveVehicleCategories(updated)
            _snackbarMessage.value = "Category updated"
        }
    }

    fun removeVehicleCategory(category: String) {
        viewModelScope.launch {
            val updated = vehicleCategories.value.filterNot { it == category }
            draftPrefs.saveVehicleCategories(updated.ifEmpty { DEFAULT_VEHICLE_CATEGORIES })
        }
    }

    // --- Bookings ---

    fun saveBooking(
        booking: Booking,
        alsoShareToDriver: Boolean = false,
        onSaved: (Booking) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isDraftSaving.value = true
            val res = repository.saveBooking(adminUid, booking)
            _isDraftSaving.value = false
            res.onSuccess { savedId ->
                val savedBooking = booking.copy(id = savedId)
                if (booking.id.isBlank()) {
                    draftPrefs.clearBookingDraft()
                }
                if (alsoShareToDriver && savedBooking.driverName.isNotBlank()) {
                    val dispatchRes = repository.dispatchBookingToDriver(adminUid, savedBooking)
                    dispatchRes.onSuccess { tripId ->
                        onSaved(savedBooking.copy(dispatchedTripId = tripId))
                        _snackbarMessage.value = "Saved & shared with driver ${savedBooking.driverName}"
                    }.onFailure { err ->
                        onSaved(savedBooking)
                        _snackbarMessage.value = "Booking saved, driver share failed: ${err.localizedMessage}"
                    }
                } else {
                    onSaved(savedBooking)
                    _snackbarMessage.value = "Booking saved"
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to save booking"
            }
        }
    }

    fun shareBookingToDriver(booking: Booking, onReadyWhatsApp: (String) -> Unit) {
        viewModelScope.launch {
            if (booking.driverName.isBlank()) {
                _snackbarMessage.value = "Please assign a driver to this booking first."
                return@launch
            }
            val res = repository.dispatchBookingToDriver(adminUid, booking)
            res.onSuccess {
                _snackbarMessage.value = "Synced to ${booking.driverName}'s Driver App"
                onReadyWhatsApp(IndianCurrencyAndWords.buildDriverWhatsAppMessage(booking))
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to dispatch trip"
            }
        }
    }

    fun updateBookingStatus(booking: Booking, status: TripStatus) {
        viewModelScope.launch {
            repository.updateBookingStatusByAdmin(adminUid, booking, status)
                .onSuccess { _snackbarMessage.value = "Status updated to ${status.name}" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update status" }
        }
    }

    fun deleteBooking(booking: Booking) {
        viewModelScope.launch {
            repository.deleteBooking(adminUid, booking)
                .onSuccess { _snackbarMessage.value = "Booking deleted" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete booking" }
        }
    }

    // --- POD / Challan / Expense Attachments ---

    fun saveTripAttachment(attachment: TripAttachment, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isDraftSaving.value = true
            val normalizedPhone = IndianCurrencyAndWords.normalizePhoneE164(attachment.driverPhone)
                .ifBlank { attachment.driverPhone.trim() }
            val res = repository.saveTripAttachment(
                attachment.copy(
                    adminUid = adminUid,
                    driverPhone = normalizedPhone,
                    uploadedByRole = "ADMIN",
                    uploadedByUid = adminUid
                )
            )
            _isDraftSaving.value = false
            res.onSuccess {
                _snackbarMessage.value = "Photo saved (${attachment.category})"
                onDone()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to save photo"
            }
        }
    }

    fun deleteTripAttachment(attachmentId: String) {
        viewModelScope.launch {
            repository.deleteTripAttachment(attachmentId)
                .onSuccess { _snackbarMessage.value = "Photo removed" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to remove photo" }
        }
    }

    // --- Vehicles, Drivers & Attendance ---

    fun saveVehicle(vehicle: Vehicle, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveVehicle(adminUid, vehicle)
                .onSuccess {
                    _snackbarMessage.value = "Vehicle saved"
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save vehicle" }
        }
    }

    fun deleteVehicle(vehicleId: String) {
        viewModelScope.launch {
            repository.deleteVehicle(adminUid, vehicleId)
                .onSuccess { _snackbarMessage.value = "Vehicle removed" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to remove vehicle" }
        }
    }

    fun saveDriver(driver: Driver, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveDriver(adminUid, driver)
                .onSuccess {
                    _snackbarMessage.value = "Driver saved"
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save driver" }
        }
    }

    fun deleteDriver(driverId: String) {
        viewModelScope.launch {
            repository.deleteDriver(adminUid, driverId)
                .onSuccess { _snackbarMessage.value = "Driver removed" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to remove driver" }
        }
    }

    fun markDriverAttendance(driver: Driver, status: AttendanceStatus, date: String = IndianCurrencyAndWords.todayIsoDate()) {
        viewModelScope.launch {
            val att = DriverAttendance(
                driverId = driver.id,
                driverName = driver.name,
                companyId = driver.companyId,
                attendanceDate = date,
                status = status.name
            )
            repository.saveDriverAttendance(adminUid, att)
                .onSuccess { _snackbarMessage.value = "${driver.name}: ${status.name}" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update attendance" }
        }
    }

    // --- Parties ---

    fun saveParty(party: Party, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveParty(adminUid, party)
                .onSuccess { id ->
                    if (party.id.isBlank()) draftPrefs.clearPartyDraft()
                    _snackbarMessage.value = "Party saved"
                    onDone(id)
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save party" }
        }
    }

    fun deleteParty(partyId: String) {
        viewModelScope.launch {
            repository.deleteParty(adminUid, partyId)
                .onSuccess { _snackbarMessage.value = "Party deleted" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete party" }
        }
    }

    // --- Invoices & Payments ---

    fun saveInvoice(
        invoice: Invoice,
        linkedBookingIds: List<String>,
        incrementCounterIfNew: Boolean,
        onSaved: (Invoice) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveInvoice(adminUid, invoice, linkedBookingIds, incrementCounterIfNew)
                .onSuccess { id ->
                    if (invoice.id.isBlank()) draftPrefs.clearInvoiceDraft()
                    _snackbarMessage.value = "Invoice #${invoice.invoiceNumberFormatted} saved"
                    onSaved(invoice.copy(id = id))
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save invoice" }
        }
    }

    fun deleteInvoice(invoiceId: String) {
        viewModelScope.launch {
            repository.deleteInvoice(adminUid, invoiceId)
                .onSuccess { _snackbarMessage.value = "Invoice deleted" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete invoice" }
        }
    }

    fun recordPayment(payment: Payment, matchingInvoice: Invoice? = null, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.recordPayment(adminUid, payment, matchingInvoice)
                .onSuccess {
                    draftPrefs.clearPaymentDraft()
                    _snackbarMessage.value = "Payment recorded"
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to record payment" }
        }
    }

    // --- Company Config / Bank / UPI QR ---

    fun saveCompanyConfig(config: CompanyConfig, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveCompanyConfig(adminUid, config)
                .onSuccess {
                    _snackbarMessage.value = "${config.title} settings saved"
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save company settings" }
        }
    }

    // --- Reports Computation ---

    fun computeReport(
        bookings: List<Booking>,
        payments: List<Payment>,
        invoices: List<Invoice>,
        periodFilter: String // "DAILY", "MONTHLY", "ANNUAL"
    ): PeriodReportSummary {
        val today = IndianCurrencyAndWords.todayIsoDate()
        val monthPrefix = today.take(7)
        val yearPrefix = today.take(4)

        fun matchesPeriod(dateStr: String): Boolean = when (periodFilter) {
            "DAILY" -> dateStr == today
            "MONTHLY" -> dateStr.startsWith(monthPrefix)
            "ANNUAL" -> dateStr.startsWith(yearPrefix)
            else -> true
        }

        val pBookings = bookings.filter { matchesPeriod(it.bookingDate) }
        val pPayments = payments.filter { matchesPeriod(it.paymentDate) }
        val pInvoices = invoices.filter { matchesPeriod(it.invoiceDate) }

        val buckets = CompanyId.entries.map { company ->
            val cb = pBookings.filter { it.companyEnum() == company }
            val cp = pPayments.filter { it.companyEnum() == company }
            CompanyReportBucket(
                company = company,
                tripCount = cb.size,
                revenuePaise = cb.sumOf { it.totalAmountPaise },
                labourPaise = cb.filter { it.labourIncluded }.sumOf { it.labourChargePaise },
                collectedPaise = cp.sumOf { it.amountPaise }
            )
        }

        val totalRev = pBookings.sumOf { it.totalAmountPaise }
        val totalCol = pPayments.sumOf { it.amountPaise }
        val pendingFromInvoices = pInvoices.sumOf { (it.totalPaise - it.paidPaise).coerceAtLeast(0L) }

        return PeriodReportSummary(
            totalTrips = pBookings.size,
            completedTrips = pBookings.count { it.statusEnum() == TripStatus.COMPLETED },
            totalRevenuePaise = totalRev,
            totalCollectedPaise = totalCol,
            totalPendingPaise = if (pInvoices.isNotEmpty()) pendingFromInvoices else (totalRev - totalCol).coerceAtLeast(0L),
            byCompany = buckets
        )
    }
}
