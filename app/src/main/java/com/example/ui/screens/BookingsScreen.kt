package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BookingDraft
import com.example.localization.LocalLanguage
import com.example.localization.LocalStrings
import com.example.localization.localizedLabel
import com.example.localization.localizedName
import com.example.model.Booking
import com.example.model.CompanyId
import com.example.model.Driver
import com.example.model.Party
import com.example.model.TripAttachment
import com.example.model.TripStatus
import com.example.model.TripType
import com.example.model.Vehicle
import com.example.ui.AdminViewModel
import com.example.ui.UiState
import com.example.ui.components.AttachmentSection
import com.example.ui.components.CompanyBadge
import com.example.ui.components.TripStatusBadge
import com.example.util.IndianCurrencyAndWords
import com.example.util.InvoicePdfGenerator

@Composable
fun BookingsScreen(
    viewModel: AdminViewModel,
    initialOpenEditor: Boolean = false,
    onConsumedOpenEditor: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val lang = LocalLanguage.current
    val context = LocalContext.current

    val activeFilter by viewModel.activeCompanyFilter.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val partiesState by viewModel.partiesState.collectAsStateWithLifecycle()
    val vehiclesState by viewModel.vehiclesState.collectAsStateWithLifecycle()
    val driversState by viewModel.driversState.collectAsStateWithLifecycle()
    val categories by viewModel.vehicleCategories.collectAsStateWithLifecycle()
    val bookingDraft by viewModel.bookingDraft.collectAsStateWithLifecycle()
    val attachmentsState by viewModel.attachmentsState.collectAsStateWithLifecycle()

    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val parties = (partiesState as? UiState.Success)?.data.orEmpty()
    val vehicles = (vehiclesState as? UiState.Success)?.data.orEmpty()
    val drivers = (driversState as? UiState.Success)?.data.orEmpty()
    val attachments = (attachmentsState as? UiState.Success)?.data.orEmpty()

    var searchQuery by remember { mutableStateOf("") }
    var editingBooking by remember { mutableStateOf<Booking?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    LaunchedEffect(initialOpenEditor) {
        if (initialOpenEditor) {
            editingBooking = null
            showEditor = true
            onConsumedOpenEditor()
        }
    }

    val filtered = remember(bookings, activeFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        bookings.filter { b ->
            val matchCompany = activeFilter == "ALL" || b.companyId == activeFilter
            val matchSearch = q.isBlank() ||
                b.partyName.lowercase().contains(q) ||
                b.pickupLocation.lowercase().contains(q) ||
                b.dropLocation.lowercase().contains(q) ||
                b.vehicleNumber.lowercase().contains(q) ||
                b.driverName.lowercase().contains(q) ||
                b.challanNumber.lowercase().contains(q) ||
                b.eWayBillNumber.lowercase().contains(q)
            matchCompany && matchSearch
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingBooking = null
                    showEditor = true
                },
                modifier = Modifier.testTag("bookings_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.newBooking)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("bookings_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeFilter == "ALL",
                        onClick = { viewModel.setCompanyFilter("ALL") },
                        label = { Text(strings.allCompanies) }
                    )
                    CompanyId.entries.forEach { company ->
                        FilterChip(
                            selected = activeFilter == company.name,
                            onClick = { viewModel.setCompanyFilter(company.name) },
                            label = { Text(company.localizedName(lang)) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = strings.noDataYet,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { booking ->
                            val tripPhotos = attachments.filter {
                                it.bookingId == booking.id ||
                                    (booking.dispatchedTripId.isNotBlank() && it.tripId == booking.dispatchedTripId)
                            }
                            BookingDetailCard(
                                booking = booking,
                                attachments = tripPhotos,
                                onEdit = {
                                    editingBooking = booking
                                    showEditor = true
                                },
                                onDelete = { viewModel.deleteBooking(booking) },
                                onShareDriver = {
                                    viewModel.shareBookingToDriver(booking) { waMsg ->
                                        InvoicePdfGenerator.shareTextMessage(context, waMsg, preferWhatsApp = true)
                                    }
                                },
                                onCycleStatus = {
                                    val next = when (booking.statusEnum()) {
                                        TripStatus.PENDING -> TripStatus.STARTED
                                        TripStatus.STARTED -> TripStatus.COMPLETED
                                        TripStatus.COMPLETED -> TripStatus.PENDING
                                    }
                                    viewModel.updateBookingStatus(booking, next)
                                },
                                onCallParty = { InvoicePdfGenerator.dialPhone(context, booking.partyPhone) },
                                onAddPhoto = { cat, cap, amtPaise, b64 ->
                                    viewModel.saveTripAttachment(
                                        TripAttachment(
                                            tripId = booking.dispatchedTripId,
                                            bookingId = booking.id,
                                            partyId = booking.partyId,
                                            partyName = booking.partyName,
                                            driverEmail = booking.driverEmail,
                                            driverPhone = booking.driverPhone,
                                            companyId = booking.companyId,
                                            category = cat.name,
                                            caption = cap,
                                            amountPaise = amtPaise,
                                            imageBase64 = b64
                                        )
                                    )
                                },
                                onDeletePhoto = { viewModel.deleteTripAttachment(it) },
                                onError = { viewModel.showMessage(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        BookingEditorDialog(
            existing = editingBooking,
            draft = bookingDraft,
            defaultCompany = if (activeFilter == "ALL") CompanyId.HEENA_ROADWAYS.name else activeFilter,
            parties = parties,
            vehicles = vehicles,
            drivers = drivers,
            categories = categories,
            onDraftChange = { if (editingBooking == null) viewModel.updateBookingDraft(it) },
            onSave = { booking, alsoShare ->
                viewModel.saveBooking(booking, alsoShareToDriver = alsoShare) { saved ->
                    showEditor = false
                    if (alsoShare) {
                        InvoicePdfGenerator.shareTextMessage(
                            context,
                            IndianCurrencyAndWords.buildDriverWhatsAppMessage(saved),
                            preferWhatsApp = true
                        )
                    }
                }
            },
            onDismiss = { showEditor = false }
        )
    }
}

@Composable
private fun BookingDetailCard(
    booking: Booking,
    attachments: List<TripAttachment>,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShareDriver: () -> Unit,
    onCycleStatus: () -> Unit,
    onCallParty: () -> Unit,
    onAddPhoto: (com.example.model.AttachmentCategory, String, Long, String) -> Unit,
    onDeletePhoto: (String) -> Unit,
    onError: (String) -> Unit
) {
    val strings = LocalStrings.current
    var showPhotos by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompanyBadge(booking.companyEnum())
                Surface(onClick = onCycleStatus, shape = RoundedCornerShape(8.dp)) {
                    TripStatusBadge(booking.statusEnum())
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = booking.partyName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${IndianCurrencyAndWords.displayDate(booking.bookingDate)} · ${booking.bookingTime}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = IndianCurrencyAndWords.formatRupees(booking.totalAmountPaise),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = "${booking.pickupLocation} → ${booking.dropLocation}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            val details = buildList {
                if (booking.companyEnum() == CompanyId.AMAR_TRAVEL) {
                    add(
                        if (booking.tripTypeEnum() == TripType.OUTSTATION) strings.tripTypeOutstation
                        else strings.tripTypeLocal
                    )
                } else {
                    if (booking.materialType.isNotBlank()) add(booking.materialType)
                    add("Fera: ${booking.feraCount}")
                    if (booking.labourIncluded) {
                        add("${strings.withLabour} (${booking.labourCount})")
                    } else {
                        add(strings.withoutLabour)
                    }
                }
                if (booking.vehicleNumber.isNotBlank()) add("${booking.vehicleNumber} (${booking.vehicleCategory})")
                if (booking.driverName.isNotBlank()) add("Driver: ${booking.driverName}")
            }.joinToString(" · ")

            Text(
                text = details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (booking.eWayBillNumber.isNotBlank() || booking.challanNumber.isNotBlank() ||
                booking.tollPermitPaise > 0L || booking.gstPercent > 0L
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (booking.challanNumber.isNotBlank()) {
                        SmallCompliancePill("Challan: ${booking.challanNumber}")
                    }
                    if (booking.eWayBillNumber.isNotBlank()) {
                        SmallCompliancePill("E-Way: ${booking.eWayBillNumber}")
                    }
                    if (booking.tollPermitPaise > 0L) {
                        SmallCompliancePill("Toll: ${IndianCurrencyAndWords.formatRupees(booking.tollPermitPaise)}")
                    }
                    if (booking.gstPercent > 0L) {
                        SmallCompliancePill("GST ${booking.gstPercent}%")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = onShareDriver,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("share_driver_${booking.id}")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.shareToDriver, style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(onClick = { showPhotos = !showPhotos }) {
                        Text("POD (${attachments.size})")
                    }
                }
                Row {
                    if (booking.partyPhone.isNotBlank()) {
                        IconButton(onClick = onCallParty) {
                            Icon(Icons.Default.Phone, contentDescription = strings.callParty, modifier = Modifier.size(20.dp))
                        }
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = strings.edit, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = strings.delete,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (showPhotos || attachments.isNotEmpty()) {
                AttachmentSection(
                    attachments = attachments,
                    canAdd = true,
                    canDelete = true,
                    onAddAttachment = onAddPhoto,
                    onDeleteAttachment = onDeletePhoto,
                    onError = onError
                )
            }
        }
    }
}

@Composable
private fun SmallCompliancePill(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookingEditorDialog(
    existing: Booking?,
    draft: BookingDraft,
    defaultCompany: String,
    parties: List<Party>,
    vehicles: List<Vehicle>,
    drivers: List<Driver>,
    categories: List<String>,
    onDraftChange: (BookingDraft) -> Unit,
    onSave: (Booking, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val lang = LocalLanguage.current

    val initial = remember(existing) {
        if (existing != null) {
            val (fRs, fPs) = IndianCurrencyAndWords.splitRsPs(existing.farePaise)
            val (lRs, _) = IndianCurrencyAndWords.splitRsPs(existing.labourChargePaise)
            val (tRs, _) = IndianCurrencyAndWords.splitRsPs(existing.tollPermitPaise)
            BookingDraft(
                companyId = existing.companyId,
                bookingDate = existing.bookingDate.ifBlank { IndianCurrencyAndWords.todayIsoDate() },
                bookingTime = existing.bookingTime.ifBlank { IndianCurrencyAndWords.nowTime() },
                partyId = existing.partyId,
                partyName = existing.partyName,
                partyPhone = existing.partyPhone,
                pickupLocation = existing.pickupLocation,
                dropLocation = existing.dropLocation,
                materialType = existing.materialType,
                labourIncluded = existing.labourIncluded,
                labourCount = existing.labourCount.toString(),
                labourChargeRs = if (lRs > 0) lRs.toString() else "",
                vehicleId = existing.vehicleId,
                vehicleNumber = existing.vehicleNumber,
                vehicleCategory = existing.vehicleCategory,
                driverId = existing.driverId,
                driverName = existing.driverName,
                driverPhone = existing.driverPhone,
                driverEmail = existing.driverEmail,
                feraCount = existing.feraCount.toString(),
                fareRs = if (fRs > 0) fRs.toString() else "",
                farePs = fPs.toString().padStart(2, '0'),
                tollPermitRs = if (tRs > 0) tRs.toString() else "",
                eWayBillNumber = existing.eWayBillNumber,
                challanNumber = existing.challanNumber,
                gstPercent = existing.gstPercent.toString(),
                tripType = existing.tripType,
                notes = existing.notes
            )
        } else {
            draft.copy(
                companyId = draft.companyId.ifBlank { defaultCompany },
                bookingDate = draft.bookingDate.ifBlank { IndianCurrencyAndWords.todayIsoDate() },
                bookingTime = draft.bookingTime.ifBlank { IndianCurrencyAndWords.nowTime() }
            )
        }
    }

    var state by remember { mutableStateOf(initial) }
    val updateState: (BookingDraft) -> Unit = { updated ->
        state = updated
        onDraftChange(updated)
    }

    val company = CompanyId.fromRaw(state.companyId)
    val isTaxi = company == CompanyId.AMAR_TRAVEL

    var partyExpanded by remember { mutableStateOf(false) }
    var catExpanded by remember { mutableStateOf(false) }
    var vehicleExpanded by remember { mutableStateOf(false) }
    var driverExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(if (existing == null) strings.newBooking else "${strings.edit} ${strings.navBookings}")
                if (existing == null) {
                    Text(
                        text = strings.draftAutoSaved,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Company Selector
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompanyId.entries.forEach { c ->
                        FilterChip(
                            selected = company == c,
                            onClick = {
                                updateState(
                                    state.copy(
                                        companyId = c.name,
                                        tripType = if (c == CompanyId.AMAR_TRAVEL) TripType.LOCAL.name else TripType.TRANSPORT.name
                                    )
                                )
                            },
                            label = { Text(c.localizedName(lang)) }
                        )
                    }
                }

                // Party Search / Picker
                ExposedDropdownMenuBox(
                    expanded = partyExpanded,
                    onExpandedChange = { partyExpanded = !partyExpanded }
                ) {
                    OutlinedTextField(
                        value = state.partyName,
                        onValueChange = {
                            updateState(state.copy(partyName = it, partyId = ""))
                            partyExpanded = true
                        },
                        label = { Text(if (isTaxi) strings.customerName else strings.partyName) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                            .testTag("booking_party_input")
                    )
                    val matchingParties = parties.filter {
                        state.partyName.isBlank() || it.name.contains(state.partyName, ignoreCase = true)
                    }.take(8)
                    if (matchingParties.isNotEmpty()) {
                        ExposedDropdownMenu(
                            expanded = partyExpanded,
                            onDismissRequest = { partyExpanded = false }
                        ) {
                            matchingParties.forEach { party ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${party.name}${if (party.businessArea.isNotBlank()) " (${party.businessArea})" else ""}")
                                    },
                                    onClick = {
                                        updateState(
                                            state.copy(
                                                partyId = party.id,
                                                partyName = party.name,
                                                partyPhone = party.phone.ifBlank { state.partyPhone }
                                            )
                                        )
                                        partyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = state.partyPhone,
                    onValueChange = { updateState(state.copy(partyPhone = it)) },
                    label = { Text(strings.partyPhone) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isTaxi) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.tripType != TripType.OUTSTATION.name,
                            onClick = { updateState(state.copy(tripType = TripType.LOCAL.name)) },
                            label = { Text(strings.tripTypeLocal) }
                        )
                        FilterChip(
                            selected = state.tripType == TripType.OUTSTATION.name,
                            onClick = { updateState(state.copy(tripType = TripType.OUTSTATION.name)) },
                            label = { Text(strings.tripTypeOutstation) }
                        )
                    }
                }

                OutlinedTextField(
                    value = state.pickupLocation,
                    onValueChange = { updateState(state.copy(pickupLocation = it)) },
                    label = { Text(strings.pickupLocation) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_pickup_input")
                )

                OutlinedTextField(
                    value = state.dropLocation,
                    onValueChange = { updateState(state.copy(dropLocation = it)) },
                    label = { Text(if (isTaxi) strings.destinationLabel else strings.dropLocation) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_drop_input")
                )

                if (!isTaxi) {
                    OutlinedTextField(
                        value = state.materialType,
                        onValueChange = { updateState(state.copy(materialType = it)) },
                        label = { Text(strings.materialType) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.labourIncluded) strings.withLabour else strings.withoutLabour,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Switch(
                            checked = state.labourIncluded,
                            onCheckedChange = { updateState(state.copy(labourIncluded = it)) }
                        )
                    }

                    if (state.labourIncluded) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.labourCount,
                                onValueChange = { updateState(state.copy(labourCount = it.filter { ch -> ch.isDigit() })) },
                                label = { Text(strings.labourCountLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = state.labourChargeRs,
                                onValueChange = { updateState(state.copy(labourChargeRs = it.filter { ch -> ch.isDigit() })) },
                                label = { Text(strings.labourChargeLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Vehicle Category Dropdown
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = !catExpanded }
                ) {
                    OutlinedTextField(
                        value = state.vehicleCategory,
                        onValueChange = { updateState(state.copy(vehicleCategory = it)) },
                        label = { Text(strings.vehicleCategory) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    updateState(state.copy(vehicleCategory = cat))
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }

                // Vehicle Picker
                ExposedDropdownMenuBox(
                    expanded = vehicleExpanded,
                    onExpandedChange = { vehicleExpanded = !vehicleExpanded }
                ) {
                    OutlinedTextField(
                        value = state.vehicleNumber,
                        onValueChange = { updateState(state.copy(vehicleNumber = it.uppercase(), vehicleId = "")) },
                        label = { Text(strings.vehicleNumber) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = vehicleExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                    )
                    if (vehicles.isNotEmpty()) {
                        ExposedDropdownMenu(expanded = vehicleExpanded, onDismissRequest = { vehicleExpanded = false }) {
                            vehicles.forEach { v ->
                                DropdownMenuItem(
                                    text = { Text("${v.vehicleNumber} (${v.category})") },
                                    onClick = {
                                        val matchedDriver = drivers.firstOrNull { it.id == v.defaultDriverId }
                                        updateState(
                                            state.copy(
                                                vehicleId = v.id,
                                                vehicleNumber = v.vehicleNumber,
                                                vehicleCategory = v.category.ifBlank { state.vehicleCategory },
                                                driverId = matchedDriver?.id ?: state.driverId,
                                                driverName = matchedDriver?.name ?: v.defaultDriverName.ifBlank { state.driverName },
                                                driverPhone = matchedDriver?.phone ?: state.driverPhone,
                                                driverEmail = matchedDriver?.email ?: state.driverEmail
                                            )
                                        )
                                        vehicleExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Driver Picker
                ExposedDropdownMenuBox(
                    expanded = driverExpanded,
                    onExpandedChange = { driverExpanded = !driverExpanded }
                ) {
                    OutlinedTextField(
                        value = state.driverName,
                        onValueChange = { updateState(state.copy(driverName = it, driverId = "")) },
                        label = { Text(strings.assignedDriver) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = driverExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                    )
                    if (drivers.isNotEmpty()) {
                        ExposedDropdownMenu(expanded = driverExpanded, onDismissRequest = { driverExpanded = false }) {
                            drivers.filter { it.active }.forEach { d ->
                                DropdownMenuItem(
                                    text = { Text("${d.name} · ${d.phone}") },
                                    onClick = {
                                        updateState(
                                            state.copy(
                                                driverId = d.id,
                                                driverName = d.name,
                                                driverPhone = d.phone,
                                                driverEmail = d.email
                                            )
                                        )
                                        driverExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Fera + Fare Rs + Ps
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isTaxi) {
                        OutlinedTextField(
                            value = state.feraCount,
                            onValueChange = { updateState(state.copy(feraCount = it.filter { ch -> ch.isDigit() })) },
                            label = { Text(strings.feraCount) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    OutlinedTextField(
                        value = state.fareRs,
                        onValueChange = { updateState(state.copy(fareRs = it.filter { ch -> ch.isDigit() })) },
                        label = { Text(strings.fareRupees) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("booking_fare_input")
                    )
                    OutlinedTextField(
                        value = state.farePs,
                        onValueChange = { updateState(state.copy(farePs = it.filter { ch -> ch.isDigit() }.take(2))) },
                        label = { Text(strings.farePaise) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }

                // GST, E-Way Bill, Challan & Toll/Permit
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.challanNumber,
                        onValueChange = { updateState(state.copy(challanNumber = it)) },
                        label = { Text(strings.challanNumber) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.eWayBillNumber,
                        onValueChange = { updateState(state.copy(eWayBillNumber = it)) },
                        label = { Text(strings.eWayBillNumber) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.tollPermitRs,
                        onValueChange = { updateState(state.copy(tollPermitRs = it.filter { ch -> ch.isDigit() })) },
                        label = { Text(strings.tollPermitCharges) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.gstPercent,
                        onValueChange = { updateState(state.copy(gstPercent = it.filter { ch -> ch.isDigit() }.take(2))) },
                        label = { Text(strings.gstPercentLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }

                // Date & Time
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.bookingDate,
                        onValueChange = { updateState(state.copy(bookingDate = it)) },
                        label = { Text("${strings.dateLabel} (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.bookingTime,
                        onValueChange = { updateState(state.copy(bookingTime = it)) },
                        label = { Text(strings.timeLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }

                OutlinedTextField(
                    value = state.notes,
                    onValueChange = { updateState(state.copy(notes = it)) },
                    label = { Text("Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.driverName.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val b = buildBookingFromDraft(existing, state)
                            onSave(b, true)
                        },
                        enabled = state.partyName.isNotBlank() && state.pickupLocation.isNotBlank() && state.dropLocation.isNotBlank()
                    ) {
                        Text(strings.shareToDriver)
                    }
                }
                Button(
                    onClick = {
                        val b = buildBookingFromDraft(existing, state)
                        onSave(b, false)
                    },
                    enabled = state.partyName.isNotBlank() && state.pickupLocation.isNotBlank() && state.dropLocation.isNotBlank(),
                    modifier = Modifier.testTag("save_booking_button")
                ) {
                    Text(strings.save)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

private fun buildBookingFromDraft(existing: Booking?, d: BookingDraft): Booking {
    val farePaise = IndianCurrencyAndWords.paiseFromRsPs(d.fareRs, d.farePs)
    val labourPaise = IndianCurrencyAndWords.paiseFromRsPs(d.labourChargeRs, "00")
    val tollPaise = IndianCurrencyAndWords.paiseFromRsPs(d.tollPermitRs, "00")
    return Booking(
        id = existing?.id ?: "",
        companyId = d.companyId,
        bookingDate = d.bookingDate.ifBlank { IndianCurrencyAndWords.todayIsoDate() },
        bookingTime = d.bookingTime.ifBlank { IndianCurrencyAndWords.nowTime() },
        partyId = d.partyId,
        partyName = d.partyName,
        partyPhone = d.partyPhone,
        pickupLocation = d.pickupLocation,
        dropLocation = d.dropLocation,
        materialType = d.materialType,
        labourIncluded = d.labourIncluded,
        labourCount = d.labourCount.toLongOrNull() ?: 0L,
        labourChargePaise = labourPaise,
        vehicleId = d.vehicleId,
        vehicleNumber = d.vehicleNumber,
        vehicleCategory = d.vehicleCategory,
        driverId = d.driverId,
        driverName = d.driverName,
        driverPhone = d.driverPhone,
        driverEmail = d.driverEmail,
        feraCount = (d.feraCount.toLongOrNull() ?: 1L).coerceAtLeast(1L),
        farePaise = farePaise,
        tollPermitPaise = tollPaise,
        eWayBillNumber = d.eWayBillNumber,
        challanNumber = d.challanNumber,
        gstPercent = (d.gstPercent.toLongOrNull() ?: 0L).coerceIn(0L, 28L),
        tripType = d.tripType,
        status = existing?.status ?: TripStatus.PENDING.name,
        invoiceId = existing?.invoiceId ?: "",
        dispatchedTripId = existing?.dispatchedTripId ?: "",
        notes = d.notes
    )
}
