package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.localization.LocalLanguage
import com.example.localization.LocalStrings
import com.example.localization.localizedName
import com.example.model.Booking
import com.example.model.CompanyId
import com.example.model.TripAttachment
import com.example.model.TripStatus
import com.example.ui.AdminViewModel
import com.example.ui.UiState
import com.example.ui.components.CompanyBadge
import com.example.ui.components.TripStatusBadge
import com.example.ui.components.companyAccentColor
import com.example.util.IndianCurrencyAndWords
import com.example.util.InvoicePdfGenerator

@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel,
    onNavigateBookings: (openNew: Boolean) -> Unit,
    onNavigateBilling: () -> Unit,
    onNavigateReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val lang = LocalLanguage.current
    val context = LocalContext.current

    val activeFilter by viewModel.activeCompanyFilter.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val ledgerSummaries by viewModel.partyLedgerSummaries.collectAsStateWithLifecycle()
    val attachmentsState by viewModel.attachmentsState.collectAsStateWithLifecycle()
    val driverWorkSummaries by viewModel.driverWorkSummaries.collectAsStateWithLifecycle()

    val allBookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val attachments = (attachmentsState as? UiState.Success)?.data.orEmpty()
    val filteredBookings = if (activeFilter == "ALL") {
        allBookings
    } else {
        allBookings.filter { it.companyId == activeFilter }
    }

    val today = IndianCurrencyAndWords.todayIsoDate()
    val todayTrips = filteredBookings.filter { it.bookingDate == today }
    val activePending = filteredBookings.count { it.statusEnum() != TripStatus.COMPLETED }
    val todayRevenuePaise = todayTrips.sumOf { it.totalAmountPaise }
    val totalPendingPaise = ledgerSummaries.sumOf { it.pendingPaise }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Banner Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_logistics_1797486583552),
                            contentDescription = strings.signInTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xE60E2E47), Color(0x990E2E47))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = strings.signInTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${viewModel.adminName} · ${IndianCurrencyAndWords.displayDate(today)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFDE68A)
                            )
                            Text(
                                text = "${driverWorkSummaries.size} Drivers · ${attachments.size} POD/Receipts",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Company Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeFilter == "ALL",
                        onClick = { viewModel.setCompanyFilter("ALL") },
                        label = { Text(strings.allCompanies) },
                        modifier = Modifier.testTag("filter_company_ALL")
                    )
                    CompanyId.entries.forEach { company ->
                        val accent = companyAccentColor(company)
                        FilterChip(
                            selected = activeFilter == company.name,
                            onClick = { viewModel.setCompanyFilter(company.name) },
                            label = { Text(company.localizedName(lang)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.16f),
                                selectedLabelColor = accent
                            ),
                            modifier = Modifier.testTag("filter_company_${company.name}")
                        )
                    }
                }
            }

            // KPI Grid (2 x 2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            title = strings.todayTrips,
                            value = todayTrips.size.toString(),
                            icon = Icons.Default.LocalShipping,
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = strings.activeTrips,
                            value = activePending.toString(),
                            icon = Icons.Default.PendingActions,
                            accent = Color(0xFFD97706),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiMetricCard(
                            title = strings.todayRevenue,
                            value = IndianCurrencyAndWords.formatRupees(todayRevenuePaise),
                            icon = Icons.Default.AccountBalanceWallet,
                            accent = Color(0xFF0F766E),
                            modifier = Modifier.weight(1f)
                        )
                        KpiMetricCard(
                            title = strings.pendingBalance,
                            value = IndianCurrencyAndWords.formatRupees(totalPendingPaise),
                            icon = Icons.Default.ReceiptLong,
                            accent = Color(0xFFB91C1C),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Quick Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onNavigateBookings(true) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dash_new_booking_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.newBooking, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = onNavigateBilling,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dash_new_invoice_btn")
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.newInvoice, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onNavigateReports,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dash_reports_btn")
                    ) {
                        Icon(Icons.Default.Assessment, contentDescription = strings.reportsTitle)
                    }
                }
            }

            // Recent Bookings Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.navBookings} (${filteredBookings.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (filteredBookings.isNotEmpty()) {
                        androidx.compose.material3.TextButton(onClick = { onNavigateBookings(false) }) {
                            Text("View All")
                        }
                    }
                }
            }

            when (bookingsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(
                            text = (bookingsState as UiState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                is UiState.Success -> {
                    if (filteredBookings.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(strings.noDataYet, style = MaterialTheme.typography.titleMedium)
                                    Button(onClick = { onNavigateBookings(true) }) {
                                        Icon(Icons.Default.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.newBooking)
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredBookings.take(15), key = { it.id }) { booking ->
                            val photoCount = attachments.count {
                                it.bookingId == booking.id ||
                                    (booking.dispatchedTripId.isNotBlank() && it.tripId == booking.dispatchedTripId)
                            }
                            DashboardBookingCard(
                                booking = booking,
                                photoCount = photoCount,
                                onShareDriver = {
                                    viewModel.shareBookingToDriver(booking) { waMsg ->
                                        InvoicePdfGenerator.shareTextMessage(context, waMsg, preferWhatsApp = true)
                                    }
                                },
                                onCallParty = {
                                    InvoicePdfGenerator.dialPhone(context, booking.partyPhone)
                                },
                                onOpenBookings = { onNavigateBookings(false) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.padding(6.dp).size(16.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardBookingCard(
    booking: Booking,
    photoCount: Int,
    onShareDriver: () -> Unit,
    onCallParty: () -> Unit,
    onOpenBookings: () -> Unit
) {
    val strings = LocalStrings.current
    Card(
        onClick = onOpenBookings,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompanyBadge(booking.companyEnum(), short = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (photoCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "$photoCount POD",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                    TripStatusBadge(booking.statusEnum())
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = booking.partyName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = IndianCurrencyAndWords.formatRupees(booking.totalAmountPaise),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = "${booking.pickupLocation} → ${booking.dropLocation}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        append(IndianCurrencyAndWords.displayDate(booking.bookingDate))
                        if (booking.vehicleNumber.isNotBlank()) append(" · ${booking.vehicleNumber}")
                        if (booking.driverName.isNotBlank()) append(" · ${booking.driverName}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row {
                    if (booking.partyPhone.isNotBlank()) {
                        IconButton(onClick = onCallParty) {
                            Icon(Icons.Default.Phone, contentDescription = strings.callParty, modifier = Modifier.size(20.dp))
                        }
                    }
                    IconButton(onClick = onShareDriver) {
                        Icon(Icons.Default.Share, contentDescription = strings.shareToDriver, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
