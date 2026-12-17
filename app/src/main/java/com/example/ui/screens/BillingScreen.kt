package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Preview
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.InvoiceDraft
import com.example.data.InvoiceDraftRow
import com.example.localization.LocalLanguage
import com.example.localization.LocalStrings
import com.example.localization.localizedName
import com.example.model.Booking
import com.example.model.CompanyConfig
import com.example.model.CompanyId
import com.example.model.Invoice
import com.example.model.InvoiceRow
import com.example.model.InvoiceStatus
import com.example.model.Party
import com.example.ui.AdminViewModel
import com.example.ui.UiState
import com.example.ui.components.BalanceReminderDialog
import com.example.ui.components.CompanyBadge
import com.example.ui.components.companyAccentColor
import com.example.util.IndianCurrencyAndWords
import com.example.util.InvoicePdfGenerator

@Composable
fun BillingScreen(
    viewModel: AdminViewModel,
    preselectedParty: Party? = null,
    onConsumedPreselectedParty: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val lang = LocalLanguage.current
    val context = LocalContext.current

    val activeFilter by viewModel.activeCompanyFilter.collectAsStateWithLifecycle()
    val invoicesState by viewModel.invoicesState.collectAsStateWithLifecycle()
    val configsState by viewModel.companyConfigsState.collectAsStateWithLifecycle()
    val partiesState by viewModel.partiesState.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val invoiceDraft by viewModel.invoiceDraft.collectAsStateWithLifecycle()

    val invoices = (invoicesState as? UiState.Success)?.data.orEmpty()
    val configs = (configsState as? UiState.Success)?.data.orEmpty()
    val parties = (partiesState as? UiState.Success)?.data.orEmpty()
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()

    var showBuilder by remember { mutableStateOf(false) }
    var previewInvoice by remember { mutableStateOf<Invoice?>(null) }
    var reminderInvoice by remember { mutableStateOf<Invoice?>(null) }

    LaunchedEffect(preselectedParty) {
        if (preselectedParty != null) {
            viewModel.updateInvoiceDraft(
                invoiceDraft.copy(
                    partyId = preselectedParty.id,
                    partyName = preselectedParty.name,
                    partyAddress = preselectedParty.address,
                    partyPhone = preselectedParty.phone,
                    partyGstin = preselectedParty.gstNumber
                )
            )
            showBuilder = true
            onConsumedPreselectedParty()
        }
    }

    val filtered = remember(invoices, activeFilter) {
        if (activeFilter == "ALL") invoices else invoices.filter { it.companyId == activeFilter }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showBuilder = true },
                modifier = Modifier.testTag("billing_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.newInvoice)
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeFilter == "ALL",
                        onClick = { viewModel.setCompanyFilter("ALL") },
                        label = { Text(strings.allCompanies) }
                    )
                    CompanyId.entries.forEach { c ->
                        FilterChip(
                            selected = activeFilter == c.name,
                            onClick = { viewModel.setCompanyFilter(c.name) },
                            label = { Text(c.localizedName(lang)) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(strings.noDataYet, style = MaterialTheme.typography.bodyLarge)
                                Button(onClick = { showBuilder = true }) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.newInvoice)
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { inv ->
                            val cfg = configs.firstOrNull { it.companyId == inv.companyId }
                                ?: CompanyConfig.defaultFor(inv.companyEnum())
                            val pending = (inv.totalPaise - inv.paidPaise).coerceAtLeast(0L)
                            InvoiceListCard(
                                invoice = inv,
                                onPreview = { previewInvoice = inv },
                                onSharePdf = {
                                    val file = InvoicePdfGenerator.generateInvoicePdf(context, inv, cfg)
                                    val msg = IndianCurrencyAndWords.buildInvoiceWhatsAppMessage(inv, cfg)
                                    InvoicePdfGenerator.sharePdfFile(context, file, msg, preferWhatsApp = true)
                                },
                                onSendReminder = if (pending > 0L) {
                                    { reminderInvoice = inv }
                                } else null,
                                onDelete = { viewModel.deleteInvoice(inv.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBuilder) {
        InvoiceBuilderDialog(
            draft = invoiceDraft,
            configs = configs,
            parties = parties,
            bookings = bookings,
            onDraftChange = { viewModel.updateInvoiceDraft(it) },
            onPreview = { builtInv -> previewInvoice = builtInv },
            onSaveAndShare = { builtInv, linkedIds, incrementCounter ->
                val cfg = configs.firstOrNull { it.companyId == builtInv.companyId }
                    ?: CompanyConfig.defaultFor(builtInv.companyEnum())
                viewModel.saveInvoice(builtInv, linkedIds, incrementCounter) { saved ->
                    showBuilder = false
                    val file = InvoicePdfGenerator.generateInvoicePdf(context, saved, cfg)
                    val msg = IndianCurrencyAndWords.buildInvoiceWhatsAppMessage(saved, cfg)
                    InvoicePdfGenerator.sharePdfFile(context, file, msg, preferWhatsApp = true)
                }
            },
            onDismiss = { showBuilder = false }
        )
    }

    previewInvoice?.let { inv ->
        val cfg = configs.firstOrNull { it.companyId == inv.companyId }
            ?: CompanyConfig.defaultFor(inv.companyEnum())
        BillBookPreviewDialog(
            invoice = inv,
            config = cfg,
            onSharePdf = {
                val file = InvoicePdfGenerator.generateInvoicePdf(context, inv, cfg)
                val msg = IndianCurrencyAndWords.buildInvoiceWhatsAppMessage(inv, cfg)
                InvoicePdfGenerator.sharePdfFile(context, file, msg, preferWhatsApp = true)
            },
            onDismiss = { previewInvoice = null }
        )
    }

    reminderInvoice?.let { inv ->
        val pending = (inv.totalPaise - inv.paidPaise).coerceAtLeast(0L)
        BalanceReminderDialog(
            partyName = inv.partyName,
            pendingPaise = pending,
            totalBilledPaise = inv.totalPaise,
            totalPaidPaise = inv.paidPaise,
            invoiceRef = inv.invoiceNumberFormatted,
            defaultCompanyId = inv.companyEnum(),
            companyConfigs = configs,
            onDismiss = { reminderInvoice = null }
        )
    }
}

@Composable
private fun InvoiceListCard(
    invoice: Invoice,
    onPreview: () -> Unit,
    onSharePdf: () -> Unit,
    onSendReminder: (() -> Unit)?,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    val (statusBg, statusFg) = when (invoice.statusEnum()) {
        InvoiceStatus.PAID -> Color(0xFFD1FAE5) to Color(0xFF047857)
        InvoiceStatus.PARTIAL -> Color(0xFFFEF3C7) to Color(0xFFB45309)
        InvoiceStatus.UNPAID -> Color(0xFFFEE2E2) to Color(0xFFB91C1C)
    }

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
                CompanyBadge(invoice.companyEnum())
                Surface(color = statusBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = invoice.status,
                        color = statusFg,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "No. ${invoice.invoiceNumberFormatted} · ${invoice.partyName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${IndianCurrencyAndWords.displayDate(invoice.invoiceDate)} · ${invoice.rows.size} rows",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = IndianCurrencyAndWords.formatRupees(invoice.totalPaise),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (invoice.paidPaise in 1 until invoice.totalPaise) {
                        Text(
                            text = "Paid: ${IndianCurrencyAndWords.formatRupees(invoice.paidPaise)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onPreview, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                        Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.previewBillBook, style = MaterialTheme.typography.labelMedium)
                    }
                    Button(onClick = onSharePdf, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row {
                    if (onSendReminder != null) {
                        IconButton(onClick = onSendReminder) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = strings.sendBalanceReminder)
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvoiceBuilderDialog(
    draft: InvoiceDraft,
    configs: List<CompanyConfig>,
    parties: List<Party>,
    bookings: List<Booking>,
    onDraftChange: (InvoiceDraft) -> Unit,
    onPreview: (Invoice) -> Unit,
    onSaveAndShare: (Invoice, List<String>, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val lang = LocalLanguage.current

    val initialCompany = CompanyId.fromRaw(draft.companyId)
    val defaultCfg = configs.firstOrNull { it.companyId == initialCompany.name } ?: CompanyConfig.defaultFor(initialCompany)
    var state by remember {
        mutableStateOf(
            draft.copy(
                invoiceDate = draft.invoiceDate.ifBlank { IndianCurrencyAndWords.todayIsoDate() },
                invoiceNumber = draft.invoiceNumber.ifBlank { defaultCfg.nextInvoiceNumber.toString().padStart(3, '0') }
            )
        )
    }
    val update: (InvoiceDraft) -> Unit = { updated ->
        state = updated
        onDraftChange(updated)
    }

    val currentCompany = CompanyId.fromRaw(state.companyId)
    val config = configs.firstOrNull { it.companyId == currentCompany.name } ?: CompanyConfig.defaultFor(currentCompany)
    var partyExpanded by remember { mutableStateOf(false) }

    fun buildInvoiceModel(): Pair<Invoice, List<String>> {
        val rows = state.rows
            .filter { it.particulars.isNotBlank() || it.amountRs.isNotBlank() }
            .mapIndexed { idx, r ->
                InvoiceRow(
                    srNo = (idx + 1).toLong(),
                    particulars = r.particulars.ifBlank { "-" },
                    fera = r.fera.toLongOrNull() ?: 1L,
                    date = r.date.ifBlank { state.invoiceDate },
                    amountPaise = IndianCurrencyAndWords.paiseFromRsPs(r.amountRs, r.amountPs),
                    bookingId = r.bookingId
                )
            }
        val subtotal = rows.sumOf { it.amountPaise }
        val toll = if (state.showTaxAndCompliance) IndianCurrencyAndWords.paiseFromRsPs(state.tollPermitRs, "00") else 0L
        val gstPct = if (state.showTaxAndCompliance) (state.gstPercent.toLongOrNull() ?: 0L).coerceIn(0L, 28L) else 0L
        val gstAmt = if (gstPct > 0L) ((subtotal + toll) * gstPct) / 100L else 0L
        val grandTotal = subtotal + toll + gstAmt
        val invNum = state.invoiceNumber.filter { it.isDigit() }.toLongOrNull()?.coerceAtLeast(1L)
            ?: config.nextInvoiceNumber

        val inv = Invoice(
            invoiceNumber = invNum,
            invoiceNumberFormatted = state.invoiceNumber.ifBlank { invNum.toString().padStart(3, '0') },
            companyId = currentCompany.name,
            companyTitle = config.title.ifBlank { currentCompany.defaultTitle },
            companyAddress = config.address.ifBlank { currentCompany.defaultAddress },
            companyPhone = config.phoneLine.ifBlank { currentCompany.defaultPhoneLine },
            companySignature = config.signatureName.ifBlank { currentCompany.defaultSignature },
            invoiceDate = state.invoiceDate.ifBlank { IndianCurrencyAndWords.todayIsoDate() },
            partyId = state.partyId,
            partyName = state.partyName,
            partyAddress = state.partyAddress,
            partyPhone = state.partyPhone,
            showTaxAndCompliance = state.showTaxAndCompliance,
            gstin = config.gstin,
            partyGstin = state.partyGstin,
            eWayBillSummary = state.eWayBillSummary,
            challanSummary = state.challanSummary,
            tollPermitPaise = toll,
            gstPercent = gstPct,
            gstAmountPaise = gstAmt,
            subtotalPaise = subtotal,
            totalPaise = grandTotal,
            paidPaise = 0L,
            amountInWords = IndianCurrencyAndWords.amountToWords(grandTotal),
            status = InvoiceStatus.UNPAID.name,
            rows = rows
        )
        return inv to rows.mapNotNull { it.bookingId.ifBlank { null } }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(strings.newInvoice)
                Text(strings.draftAutoSaved, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompanyId.entries.forEach { c ->
                        FilterChip(
                            selected = currentCompany == c,
                            onClick = {
                                val nextCfg = configs.firstOrNull { it.companyId == c.name } ?: CompanyConfig.defaultFor(c)
                                update(
                                    state.copy(
                                        companyId = c.name,
                                        invoiceNumber = nextCfg.nextInvoiceNumber.toString().padStart(3, '0')
                                    )
                                )
                            },
                            label = { Text(c.localizedName(lang)) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.invoiceNumber,
                        onValueChange = { update(state.copy(invoiceNumber = it)) },
                        label = { Text("No.") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                    OutlinedTextField(
                        value = state.invoiceDate,
                        onValueChange = { update(state.copy(invoiceDate = it)) },
                        label = { Text(strings.dateLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = partyExpanded,
                    onExpandedChange = { partyExpanded = !partyExpanded }
                ) {
                    OutlinedTextField(
                        value = state.partyName,
                        onValueChange = { update(state.copy(partyName = it, partyId = "")) },
                        label = { Text("M/s. (${strings.partyName})") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                            .testTag("invoice_party_input")
                    )
                    val matching = parties.filter {
                        state.partyName.isBlank() || it.name.contains(state.partyName, ignoreCase = true)
                    }.take(8)
                    if (matching.isNotEmpty()) {
                        ExposedDropdownMenu(expanded = partyExpanded, onDismissRequest = { partyExpanded = false }) {
                            matching.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.name) },
                                    onClick = {
                                        update(
                                            state.copy(
                                                partyId = p.id,
                                                partyName = p.name,
                                                partyAddress = p.address,
                                                partyPhone = p.phone,
                                                partyGstin = p.gstNumber
                                            )
                                        )
                                        partyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Pull unbilled party trips
                val matchingBookings = remember(bookings, state.partyId, state.partyName, state.companyId) {
                    bookings.filter { b ->
                        b.companyId == currentCompany.name &&
                            b.invoiceId.isBlank() &&
                            ((state.partyId.isNotBlank() && b.partyId == state.partyId) ||
                                (state.partyName.isNotBlank() && b.partyName.equals(state.partyName, ignoreCase = true)))
                    }
                }
                if (matchingBookings.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val pulledRows = matchingBookings.map { b ->
                                val (rs, ps) = IndianCurrencyAndWords.splitRsPs(b.farePaise + if (b.labourIncluded) b.labourChargePaise else 0L)
                                InvoiceDraftRow(
                                    particulars = "${b.pickupLocation} to ${b.dropLocation}${if (b.materialType.isNotBlank()) " (${b.materialType})" else ""}",
                                    fera = b.feraCount.toString(),
                                    date = b.bookingDate,
                                    amountRs = rs.toString(),
                                    amountPs = ps.toString().padStart(2, '0'),
                                    bookingId = b.id
                                )
                            }
                            val eway = matchingBookings.mapNotNull { it.eWayBillNumber.ifBlank { null } }.distinct().joinToString(", ")
                            val chln = matchingBookings.mapNotNull { it.challanNumber.ifBlank { null } }.distinct().joinToString(", ")
                            val tollRs = (matchingBookings.sumOf { it.tollPermitPaise } / 100L)
                            val maxGst = matchingBookings.maxOfOrNull { it.gstPercent } ?: 0L
                            update(
                                state.copy(
                                    rows = pulledRows,
                                    eWayBillSummary = eway.ifBlank { state.eWayBillSummary },
                                    challanSummary = chln.ifBlank { state.challanSummary },
                                    tollPermitRs = if (tollRs > 0L) tollRs.toString() else state.tollPermitRs,
                                    gstPercent = if (maxGst > 0L) maxGst.toString() else state.gstPercent
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("pull_party_trips_btn")
                    ) {
                        Text("${strings.pullPartyTrips} (${matchingBookings.size})")
                    }
                }

                // Compliance Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.showGstCompliancePdf, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(
                        checked = state.showTaxAndCompliance,
                        onCheckedChange = { update(state.copy(showTaxAndCompliance = it)) },
                        modifier = Modifier.testTag("toggle_gst_pdf")
                    )
                }

                if (state.showTaxAndCompliance) {
                    OutlinedTextField(
                        value = state.partyGstin,
                        onValueChange = { update(state.copy(partyGstin = it.uppercase())) },
                        label = { Text("Party GSTIN") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = state.eWayBillSummary,
                            onValueChange = { update(state.copy(eWayBillSummary = it)) },
                            label = { Text(strings.eWayBillNumber) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.challanSummary,
                            onValueChange = { update(state.copy(challanSummary = it)) },
                            label = { Text(strings.challanNumber) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = state.tollPermitRs,
                            onValueChange = { update(state.copy(tollPermitRs = it.filter { ch -> ch.isDigit() })) },
                            label = { Text(strings.tollPermitCharges) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.gstPercent,
                            onValueChange = { update(state.copy(gstPercent = it.filter { ch -> ch.isDigit() }.take(2))) },
                            label = { Text(strings.gstPercentLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                }

                HorizontalDivider()

                state.rows.forEachIndexed { idx, row ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedTextField(
                                value = row.particulars,
                                onValueChange = { txt ->
                                    val copy = state.rows.toMutableList()
                                    copy[idx] = row.copy(particulars = txt)
                                    update(state.copy(rows = copy))
                                },
                                label = { Text("${idx + 1}. Particulars") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (state.rows.size > 1) {
                                IconButton(onClick = {
                                    val copy = state.rows.toMutableList().apply { removeAt(idx) }
                                    update(state.copy(rows = copy))
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedTextField(
                                value = row.fera,
                                onValueChange = { txt ->
                                    val copy = state.rows.toMutableList()
                                    copy[idx] = row.copy(fera = txt.filter { ch -> ch.isDigit() })
                                    update(state.copy(rows = copy))
                                },
                                label = { Text(strings.feraCount) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(0.6f)
                            )
                            OutlinedTextField(
                                value = row.amountRs,
                                onValueChange = { txt ->
                                    val copy = state.rows.toMutableList()
                                    copy[idx] = row.copy(amountRs = txt.filter { ch -> ch.isDigit() })
                                    update(state.copy(rows = copy))
                                },
                                label = { Text("Rs.") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = row.amountPs,
                                onValueChange = { txt ->
                                    val copy = state.rows.toMutableList()
                                    copy[idx] = row.copy(amountPs = txt.filter { ch -> ch.isDigit() }.take(2))
                                    update(state.copy(rows = copy))
                                },
                                label = { Text("Ps.") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(0.55f)
                            )
                        }
                    }
                }

                TextButton(
                    onClick = {
                        update(state.copy(rows = state.rows + InvoiceDraftRow(date = state.invoiceDate)))
                    }
                ) {
                    Text("+ ${strings.addRow}")
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        val (inv, _) = buildInvoiceModel()
                        onPreview(inv)
                    },
                    enabled = state.partyName.isNotBlank()
                ) {
                    Text(strings.previewBillBook)
                }
                Button(
                    onClick = {
                        val (inv, ids) = buildInvoiceModel()
                        onSaveAndShare(inv, ids, true)
                    },
                    enabled = state.partyName.isNotBlank(),
                    modifier = Modifier.testTag("save_share_invoice_btn")
                ) {
                    Text(strings.generatePdf)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun BillBookPreviewDialog(
    invoice: Invoice,
    config: CompanyConfig,
    onSharePdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val accent = companyAccentColor(invoice.companyEnum())
    val displayRowsCount = maxOf(19, invoice.rows.size)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                // Printed Bill Book Header Replica
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, Color(0xFF1E293B))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(accent.copy(alpha = 0.08f))
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(config.invoiceLabel, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = Color(0xFF0F172A))
                            Text(config.topBannerText, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = accent)
                            Spacer(Modifier.width(24.dp))
                        }
                        Text(invoice.companyTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = accent, textAlign = TextAlign.Center)
                        Text(invoice.companyAddress, style = MaterialTheme.typography.labelSmall, color = Color(0xFF334155), textAlign = TextAlign.Center)
                        Text(invoice.companyPhone, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A), textAlign = TextAlign.Center)
                        if (invoice.showTaxAndCompliance && invoice.gstin.isNotBlank()) {
                            Text("GSTIN: ${invoice.gstin}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        }
                    }

                    HorizontalDivider(color = Color(0xFF1E293B))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("No. : ${invoice.invoiceNumberFormatted}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        Text("Date : ${IndianCurrencyAndWords.displayDate(invoice.invoiceDate)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    }
                    Text(
                        "M/s. : ${invoice.partyName}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    HorizontalDivider(color = Color(0xFF1E293B))

                    // Table Header
                    Row(
                        modifier = Modifier.fillMaxWidth().background(accent.copy(alpha = 0.08f)).padding(4.dp)
                    ) {
                        Text("Sr", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.4f), color = Color(0xFF0F172A))
                        Text("Particulars", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2.2f), color = Color(0xFF0F172A))
                        Text("Fera", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.55f), color = Color(0xFF0F172A))
                        Text("Amount", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f), color = Color(0xFF0F172A))
                    }

                    for (i in 0 until displayRowsCount) {
                        val row = invoice.rows.getOrNull(i)
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)) {
                            Text(row?.srNo?.toString() ?: "", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.4f), color = Color(0xFF334155))
                            Text(row?.particulars ?: "", style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(2.2f), color = Color(0xFF0F172A))
                            Text(row?.fera?.toString() ?: "", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.55f), color = Color(0xFF0F172A))
                            Text(
                                if (row != null && row.amountPaise > 0) IndianCurrencyAndWords.formatRupees(row.amountPaise, includeSymbol = false) else "",
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f),
                                color = Color(0xFF0F172A)
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = Color(0xFFCBD5E1))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Rupees : ${invoice.amountInWords}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), color = Color(0xFF0F172A))
                        Text("TOTAL: ${IndianCurrencyAndWords.formatRupees(invoice.totalPaise)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = accent)
                    }
                    Text(
                        text = invoice.companySignature,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = onSharePdf) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.generatePdf)
                    }
                }
            }
        }
    }
}
