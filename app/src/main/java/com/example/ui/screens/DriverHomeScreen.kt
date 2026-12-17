package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalStrings
import com.example.model.AppLanguage
import com.example.model.AttachmentCategory
import com.example.model.CompanyId
import com.example.model.DriverTrip
import com.example.model.SyncIndicatorState
import com.example.model.TripAttachment
import com.example.model.TripStatus
import com.example.model.TripType
import com.example.ui.UiState
import com.example.ui.components.AddAttachmentDialog
import com.example.ui.components.AttachmentSection
import com.example.ui.components.CompanyBadge
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.TopBarLanguageButton
import com.example.ui.components.TripStatusBadge
import com.example.util.IndianCurrencyAndWords
import com.example.util.InvoicePdfGenerator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverHomeScreen(
    tripsState: UiState<List<DriverTrip>>,
    attachmentsState: UiState<List<TripAttachment>>,
    syncState: SyncIndicatorState,
    isAdminPreview: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onAdvanceTripStatus: (DriverTrip) -> Unit,
    onUploadTripPhoto: (
        trip: DriverTrip,
        category: AttachmentCategory,
        caption: String,
        amountPaise: Long,
        imageBase64: String,
        alsoComplete: Boolean
    ) -> Unit,
    onExitPreview: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onError: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current

    var completeWithPodTrip by remember { mutableStateOf<DriverTrip?>(null) }

    val attachments = (attachmentsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isAdminPreview) strings.previewDriverMode else strings.driverModeTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                navigationIcon = {
                    if (isAdminPreview) {
                        IconButton(onClick = onExitPreview, modifier = Modifier.testTag("exit_driver_preview_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.exitDriverPreview)
                        }
                    }
                },
                actions = {
                    SyncStatusPill(syncState)
                    TopBarLanguageButton(onSelectLanguage = onSelectLanguage)
                    if (!isAdminPreview) {
                        IconButton(onClick = onSignOut, modifier = Modifier.testTag("driver_sign_out_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = strings.signOut)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (tripsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(tripsState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    val trips = tripsState.data
                    if (trips.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = strings.driverNoTrips,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(trips, key = { it.id }) { trip ->
                                val tripPhotos = attachments.filter {
                                    it.tripId == trip.id || (trip.bookingId.isNotBlank() && it.bookingId == trip.bookingId)
                                }
                                DriverTripCard(
                                    trip = trip,
                                    attachments = tripPhotos,
                                    onCallParty = { InvoicePdfGenerator.dialPhone(context, trip.partyPhone) },
                                    onAdvanceStatus = {
                                        if (trip.statusEnum() == TripStatus.STARTED) {
                                            onAdvanceTripStatus(trip)
                                        } else {
                                            onAdvanceTripStatus(trip)
                                        }
                                    },
                                    onCompleteWithPod = { completeWithPodTrip = trip },
                                    onAddPhoto = { cat, cap, amtPaise, b64 ->
                                        onUploadTripPhoto(trip, cat, cap, amtPaise, b64, false)
                                    },
                                    onError = onError
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    completeWithPodTrip?.let { trip ->
        AddAttachmentDialog(
            defaultCategory = AttachmentCategory.POD,
            titleOverride = "${strings.completeTrip} · POD / Challan",
            onDismiss = { completeWithPodTrip = null },
            onSave = { cat, cap, amtPaise, b64 ->
                completeWithPodTrip = null
                onUploadTripPhoto(trip, cat, cap, amtPaise, b64, true)
            },
            onError = onError
        )
    }
}

@Composable
private fun DriverTripCard(
    trip: DriverTrip,
    attachments: List<TripAttachment>,
    onCallParty: () -> Unit,
    onAdvanceStatus: () -> Unit,
    onCompleteWithPod: () -> Unit,
    onAddPhoto: (AttachmentCategory, String, Long, String) -> Unit,
    onError: (String) -> Unit
) {
    val strings = LocalStrings.current
    val status = trip.statusEnum()

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth().testTag("driver_trip_card_${trip.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompanyBadge(trip.companyEnum())
                TripStatusBadge(status)
            }

            Text(
                text = "${IndianCurrencyAndWords.displayDate(trip.tripDate)} · ${trip.tripTime}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Route
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${strings.pickupLocation}: ${trip.pickupLocation}", fontWeight = FontWeight.SemiBold)
                    Text("${strings.dropLocation}: ${trip.dropLocation}", fontWeight = FontWeight.SemiBold)
                }
            }

            // Party & 1-tap Call
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(trip.partyName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (trip.partyPhone.isNotBlank()) {
                        Text(trip.partyPhone, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (trip.partyPhone.isNotBlank()) {
                    OutlinedButton(onClick = onCallParty, modifier = Modifier.testTag("driver_call_party_${trip.id}")) {
                        Icon(Icons.Default.Phone, contentDescription = strings.callParty, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.callParty)
                    }
                }
            }

            // Vehicle, Labour, Compliance Info (Zero Financial Info)
            val infoLines = buildList {
                if (trip.vehicleNumber.isNotBlank() || trip.vehicleCategory.isNotBlank()) {
                    add("${trip.vehicleNumber} (${trip.vehicleCategory})".trim())
                }
                if (trip.companyEnum() == CompanyId.AMAR_TRAVEL) {
                    add(if (trip.tripTypeEnum() == TripType.OUTSTATION) strings.tripTypeOutstation else strings.tripTypeLocal)
                } else {
                    if (trip.materialType.isNotBlank()) add("${strings.materialType}: ${trip.materialType}")
                    add(
                        if (trip.labourIncluded) "${strings.withLabour} (${trip.labourCount})"
                        else strings.withoutLabour
                    )
                    add("${strings.feraCount}: ${trip.feraCount}")
                }
                if (trip.challanNumber.isNotBlank()) add("Challan: ${trip.challanNumber}")
                if (trip.eWayBillNumber.isNotBlank()) add("E-Way: ${trip.eWayBillNumber}")
            }
            infoLines.forEach { line ->
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }

            HorizontalDivider()

            // Status Action Buttons
            when (status) {
                TripStatus.PENDING -> {
                    Button(
                        onClick = onAdvanceStatus,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("driver_start_${trip.id}")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.startTrip, style = MaterialTheme.typography.titleMedium)
                    }
                }
                TripStatus.STARTED -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onCompleteWithPod,
                            modifier = Modifier.weight(1f).height(50.dp).testTag("driver_pod_complete_${trip.id}")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("POD + ${strings.completeTrip}", maxLines = 1)
                        }
                        Button(
                            onClick = onAdvanceStatus,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.weight(1f).height(50.dp).testTag("driver_complete_${trip.id}")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.completeTrip, maxLines = 1)
                        }
                    }
                }
                TripStatus.COMPLETED -> {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.tripCompletedLabel, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // POD / Challan / Expense Photos Section
            AttachmentSection(
                attachments = attachments,
                canAdd = true,
                canDelete = false,
                onAddAttachment = onAddPhoto,
                onError = onError
            )
        }
    }
}
