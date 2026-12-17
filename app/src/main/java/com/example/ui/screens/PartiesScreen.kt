package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PartyDraft
import com.example.data.PaymentDraft
import com.example.localization.LocalLanguage
import com.example.localization.LocalStrings
import com.example.localization.localizedName
import com.example.model.CompanyConfig
import com.example.model.CompanyId
import com.example.model.Party
import com.example.model.Payment
import com.example.model.PaymentMode
import com.example.ui.AdminViewModel
import com.example.ui.PartyLedgerSummary
import com.example.ui.UiState
import com.example.ui.components.AttachmentSection
import com.example.ui.components.BalanceReminderDialog
import com.example.ui.components.CompanyBadge
import com.example.ui.components.ContactPickerDialog
import com.example.ui.components.TripStatusBadge
import com.example.util.ContactsHelper
import com.example.util.DeviceContact
import com.example.util.IndianCurrencyAndWords
import com.example.util.InvoicePdfGenerator
import kotlinx.coroutines.launch

@Composable
fun PartiesScreen(
    viewModel: AdminViewModel,
    onCreateBillForParty: (Party) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val summaries by viewModel.partyLedgerSummaries.collectAsStateWithLifecycle()
    val partyDraft by viewModel.partyDraft.collectAsStateWithLifecycle()
    val paymentDraft by viewModel.paymentDraft.collectAsStateWithLifecycle()
    val configsState by viewModel.companyConfigsState.collectAsStateWithLifecycle()
    val companyConfigs = (configsState as? UiState.Success)?.data.orEmpty()

    var searchQuery by remember { mutableStateOf("") }
    var selectedPartyId by remember { mutableStateOf<String?>(null) }
    var editingParty by remember { mutableStateOf<Party?>(null) }
    var showPartyEditor by remember { mutableStateOf(false) }
    var reminderSummary by remember { mutableStateOf<PartyLedgerSummary?>(null) }

    val selectedSummary = summaries.firstOrNull { it.party.id == selectedPartyId }
    if (selectedSummary != null) {
        BackHandler { selectedPartyId = null }
        PartyDetailScreen(
            summary = selectedSummary,
            viewModel = viewModel,
            paymentDraft = paymentDraft,
            companyConfigs = companyConfigs,
            onBack = { selectedPartyId = null },
            onEditParty = {
                editingParty = it
                showPartyEditor = true
            },
            onDeleteParty = {
                viewModel.deleteParty(it.id)
                selectedPartyId = null
            },
            onCreateBill = { onCreateBillForParty(it) },
            onOpenReminder = { reminderSummary = selectedSummary }
        )
    } else {
        val filtered = remember(summaries, searchQuery) {
            val q = searchQuery.trim().lowercase()
            if (q.isBlank()) summaries
            else summaries.filter {
                it.party.name.lowercase().contains(q) ||
                    it.party.businessArea.lowercase().contains(q) ||
                    it.party.phone.lowercase().contains(q)
            }
        }

        Scaffold(
            modifier = modifier.fillMaxSize(),
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        editingParty = null
                        showPartyEditor = true
                    },
                    modifier = Modifier.testTag("parties_add_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.addParty)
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
                            .testTag("parties_search_input")
                    )

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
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
                            items(filtered, key = { it.party.id }) { item ->
                                PartyLedgerCard(
                                    summary = item,
                                    onClick = { selectedPartyId = item.party.id },
                                    onCall = { InvoicePdfGenerator.dialPhone(context, item.party.phone) },
                                    onSendReminder = { reminderSummary = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPartyEditor) {
        PartyEditorDialog(
            existing = editingParty,
            draft = partyDraft,
            onDraftChange = { if (editingParty == null) viewModel.updatePartyDraft(it) },
            onSave = { party ->
                viewModel.saveParty(party) { showPartyEditor = false }
            },
            onError = { viewModel.showMessage(it) },
            onDismiss = { showPartyEditor = false },
            onRefreshFromContacts = { currentParty, onUpdated ->
                scope.launch {
                    val contacts = ContactsHelper.loadDeviceContacts(context)
                    val matched = ContactsHelper.findBestMatch(contacts, currentParty.name, currentParty.phone)
                    if (matched != null) {
                        onUpdated(
                            currentParty.copy(
                                name = matched.name.ifBlank { currentParty.name },
                                phone = matched.phone.ifBlank { currentParty.phone },
                                address = matched.address.ifBlank { currentParty.address },
                                notes = matched.note.ifBlank { currentParty.notes }
                            )
                        )
                        viewModel.showMessage("Matched contact: ${matched.name}")
                    } else {
                        viewModel.showMessage("No matching phone contact found — pick manually.")
                    }
                }
            }
        )
    }

    reminderSummary?.let { rem ->
        BalanceReminderDialog(
            partyName = rem.party.name,
            pendingPaise = rem.pendingPaise,
            totalBilledPaise = rem.effectiveBilledPaise,
            totalPaidPaise = rem.totalPaidPaise,
            invoiceRef = null,
            defaultCompanyId = CompanyId.HEENA_ROADWAYS,
            companyConfigs = companyConfigs,
            onDismiss = { reminderSummary = null }
        )
    }
}

@Composable
private fun PartyLedgerCard(
    summary: PartyLedgerSummary,
    onClick: () -> Unit,
    onCall: () -> Unit,
    onSendReminder: () -> Unit
) {
    val strings = LocalStrings.current
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("party_card_${summary.party.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.party.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (summary.party.businessArea.isNotBlank() || summary.party.phone.isNotBlank()) {
                        Text(
                            text = listOf(summary.party.businessArea, summary.party.phone)
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (summary.party.phone.isNotBlank()) {
                    IconButton(onClick = onCall) {
                        Icon(Icons.Default.Phone, contentDescription = strings.callParty)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LedgerStatColumn(strings.totalBilled, IndianCurrencyAndWords.formatRupees(summary.effectiveBilledPaise))
                LedgerStatColumn(strings.totalPaid, IndianCurrencyAndWords.formatRupees(summary.totalPaidPaise))
                LedgerStatColumn(
                    strings.pendingBalance,
                    IndianCurrencyAndWords.formatRupees(summary.pendingPaise),
                    highlight = summary.pendingPaise > 0L
                )
            }

            if (summary.pendingPaise > 0L) {
                OutlinedButton(
                    onClick = onSendReminder,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("party_reminder_btn_${summary.party.id}")
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.sendBalanceReminder)
                }
            }
        }
    }
}

@Composable
private fun LedgerStatColumn(label: String, value: String, highlight: Boolean = false) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PartyDetailScreen(
    summary: PartyLedgerSummary,
    viewModel: AdminViewModel,
    paymentDraft: PaymentDraft,
    companyConfigs: List<CompanyConfig>,
    onBack: () -> Unit,
    onEditParty: (Party) -> Unit,
    onDeleteParty: (Party) -> Unit,
    onCreateBill: (Party) -> Unit,
    onOpenReminder: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val paymentsState by viewModel.paymentsState.collectAsStateWithLifecycle()
    val invoicesState by viewModel.invoicesState.collectAsStateWithLifecycle()
    val attachmentsState by viewModel.attachmentsState.collectAsStateWithLifecycle()

    val party = summary.party
    val partyBookings = remember(bookingsState, party) {
        (bookingsState as? UiState.Success)?.data.orEmpty().filter {
            it.partyId == party.id || it.partyName.equals(party.name, ignoreCase = true)
        }
    }
    val partyPayments = remember(paymentsState, party) {
        (paymentsState as? UiState.Success)?.data.orEmpty().filter {
            it.partyId == party.id || it.partyName.equals(party.name, ignoreCase = true)
        }
    }
    val partyInvoices = remember(invoicesState, party) {
        (invoicesState as? UiState.Success)?.data.orEmpty().filter {
            it.partyId == party.id || it.partyName.equals(party.name, ignoreCase = true)
        }
    }
    val bookingIds = remember(partyBookings) { partyBookings.map { it.id }.toSet() }
    val tripIds = remember(partyBookings) { partyBookings.mapNotNull { it.dispatchedTripId.ifBlank { null } }.toSet() }
    val partyPhotos = remember(attachmentsState, party, bookingIds, tripIds) {
        (attachmentsState as? UiState.Success)?.data.orEmpty().filter {
            it.partyId == party.id ||
                it.partyName.equals(party.name, ignoreCase = true) ||
                it.bookingId in bookingIds ||
                (it.tripId.isNotBlank() && it.tripId in tripIds)
        }
    }

    var showPaymentDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("party_detail_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Column {
                            Text(party.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            if (party.businessArea.isNotBlank()) {
                                Text(party.businessArea, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Row {
                        if (party.phone.isNotBlank()) {
                            IconButton(onClick = { InvoicePdfGenerator.dialPhone(context, party.phone) }) {
                                Icon(Icons.Default.Phone, contentDescription = strings.callParty)
                            }
                        }
                        IconButton(onClick = { onEditParty(party) }) {
                            Icon(Icons.Default.Edit, contentDescription = strings.editParty)
                        }
                        IconButton(onClick = { onDeleteParty(party) }) {
                            Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            if (party.address.isNotBlank() || party.gstNumber.isNotBlank()) {
                item {
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (party.address.isNotBlank()) Text(party.address, style = MaterialTheme.typography.bodyMedium)
                            if (party.gstNumber.isNotBlank()) {
                                Text("GSTIN: ${party.gstNumber}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            LedgerStatColumn(strings.totalBilled, IndianCurrencyAndWords.formatRupees(summary.effectiveBilledPaise))
                            LedgerStatColumn(strings.totalPaid, IndianCurrencyAndWords.formatRupees(summary.totalPaidPaise))
                            LedgerStatColumn(
                                strings.pendingBalance,
                                IndianCurrencyAndWords.formatRupees(summary.pendingPaise),
                                highlight = summary.pendingPaise > 0L
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showPaymentDialog = true },
                                modifier = Modifier.weight(1f).testTag("party_record_payment_btn")
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.recordPayment, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onCreateBill(party) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.newInvoice, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenReminder,
                            modifier = Modifier.fillMaxWidth().testTag("party_detail_reminder_btn")
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.sendBalanceReminder)
                        }
                    }
                }
            }

            if (partyPhotos.isNotEmpty()) {
                item {
                    AttachmentSection(
                        attachments = partyPhotos,
                        canAdd = false,
                        canDelete = true,
                        onAddAttachment = { _, _, _, _ -> },
                        onDeleteAttachment = { viewModel.deleteTripAttachment(it) }
                    )
                }
            }

            item {
                Text(
                    text = "${strings.navBookings} (${partyBookings.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(partyBookings, key = { it.id }) { b ->
                Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            CompanyBadge(b.companyEnum(), short = true)
                            TripStatusBadge(b.statusEnum())
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${b.pickupLocation} → ${b.dropLocation}", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(IndianCurrencyAndWords.formatRupees(b.totalAmountPaise), fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "${IndianCurrencyAndWords.displayDate(b.bookingDate)} · Fera ${b.feraCount} · ${b.vehicleNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (partyPayments.isNotEmpty()) {
                item {
                    Text(
                        text = "Payments (${partyPayments.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(partyPayments, key = { it.id }) { pay ->
                    Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${IndianCurrencyAndWords.displayDate(pay.paymentDate)} · ${pay.mode}", fontWeight = FontWeight.Medium)
                                if (pay.referenceNote.isNotBlank()) {
                                    Text(pay.referenceNote, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Text(
                                IndianCurrencyAndWords.formatRupees(pay.amountPaise),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPaymentDialog) {
        RecordPaymentDialog(
            party = party,
            draft = paymentDraft,
            invoices = partyInvoices,
            onDraftChange = { viewModel.updatePaymentDraft(it) },
            onSave = { payment, matchingInv ->
                viewModel.recordPayment(payment, matchingInv) { showPaymentDialog = false }
            },
            onDismiss = { showPaymentDialog = false }
        )
    }
}

@Composable
private fun PartyEditorDialog(
    existing: Party?,
    draft: PartyDraft,
    onDraftChange: (PartyDraft) -> Unit,
    onSave: (Party) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit,
    onRefreshFromContacts: (Party, (Party) -> Unit) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var state by remember(existing) {
        mutableStateOf(
            if (existing != null) {
                PartyDraft(
                    name = existing.name,
                    businessArea = existing.businessArea,
                    address = existing.address,
                    phone = existing.phone,
                    gstNumber = existing.gstNumber,
                    notes = existing.notes
                )
            } else {
                draft
            }
        )
    }

    val update: (PartyDraft) -> Unit = { updated ->
        state = updated
        onDraftChange(updated)
    }

    var contactList by remember { mutableStateOf<List<DeviceContact>?>(null) }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                contactList = ContactsHelper.loadDeviceContacts(context)
            }
        } else {
            onError("Contacts permission denied.")
        }
    }

    fun requestOrLoadContacts() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            scope.launch {
                contactList = ContactsHelper.loadDeviceContacts(context)
            }
        } else {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(if (existing == null) strings.addParty else strings.editParty)
                if (existing == null) {
                    Text(strings.draftAutoSaved, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { requestOrLoadContacts() },
                    modifier = Modifier.fillMaxWidth().testTag("import_contacts_btn")
                ) {
                    Icon(Icons.Default.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.importFromContacts)
                }

                if (existing != null) {
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.READ_CONTACTS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onRefreshFromContacts(
                                    existing.copy(
                                        name = state.name,
                                        phone = state.phone,
                                        address = state.address,
                                        notes = state.notes
                                    )
                                ) { updated ->
                                    update(
                                        state.copy(
                                            name = updated.name,
                                            phone = updated.phone,
                                            address = updated.address,
                                            notes = updated.notes
                                        )
                                    )
                                }
                            } else {
                                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("update_contacts_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.updateFromContacts)
                    }
                }

                OutlinedTextField(
                    value = state.name,
                    onValueChange = { update(state.copy(name = it)) },
                    label = { Text(strings.partyName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("party_name_input")
                )
                OutlinedTextField(
                    value = state.businessArea,
                    onValueChange = { update(state.copy(businessArea = it)) },
                    label = { Text(strings.businessArea) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.phone,
                    onValueChange = { update(state.copy(phone = it)) },
                    label = { Text(strings.partyPhone) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("party_phone_input")
                )
                OutlinedTextField(
                    value = state.address,
                    onValueChange = { update(state.copy(address = it)) },
                    label = { Text(strings.fullAddress) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.gstNumber,
                    onValueChange = { update(state.copy(gstNumber = it.uppercase())) },
                    label = { Text(strings.gstNumberLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.notes,
                    onValueChange = { update(state.copy(notes = it)) },
                    label = { Text("Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Party(
                            id = existing?.id ?: "",
                            name = state.name,
                            businessArea = state.businessArea,
                            address = state.address,
                            phone = state.phone,
                            gstNumber = state.gstNumber,
                            notes = state.notes
                        )
                    )
                },
                enabled = state.name.isNotBlank(),
                modifier = Modifier.testTag("save_party_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )

    contactList?.let { list ->
        ContactPickerDialog(
            contacts = list,
            onSelect = { contact ->
                update(
                    state.copy(
                        name = contact.name,
                        phone = contact.phone.ifBlank { state.phone },
                        address = contact.address.ifBlank { state.address },
                        notes = contact.note.ifBlank { state.notes }
                    )
                )
                contactList = null
            },
            onDismiss = { contactList = null }
        )
    }
}

@Composable
private fun RecordPaymentDialog(
    party: Party,
    draft: PaymentDraft,
    invoices: List<com.example.model.Invoice>,
    onDraftChange: (PaymentDraft) -> Unit,
    onSave: (Payment, com.example.model.Invoice?) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val lang = LocalLanguage.current

    var state by remember(party.id) {
        mutableStateOf(
            draft.copy(
                partyId = party.id,
                partyName = party.name,
                paymentDate = draft.paymentDate.ifBlank { IndianCurrencyAndWords.todayIsoDate() }
            )
        )
    }
    val update: (PaymentDraft) -> Unit = { updated ->
        state = updated
        onDraftChange(updated)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.recordPayment} · ${party.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompanyId.entries.forEach { c ->
                        FilterChip(
                            selected = state.companyId == c.name,
                            onClick = { update(state.copy(companyId = c.name)) },
                            label = { Text(c.shortLabel) }
                        )
                    }
                }
                OutlinedTextField(
                    value = state.amountRs,
                    onValueChange = { update(state.copy(amountRs = it.filter { ch -> ch.isDigit() })) },
                    label = { Text("Amount (Rs.)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.mode == mode.name,
                            onClick = { update(state.copy(mode = mode.name)) },
                            label = { Text(mode.name.replace("_", " ")) }
                        )
                    }
                }
                OutlinedTextField(
                    value = state.paymentDate,
                    onValueChange = { update(state.copy(paymentDate = it)) },
                    label = { Text("${strings.dateLabel} (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.referenceNote,
                    onValueChange = { update(state.copy(referenceNote = it)) },
                    label = { Text("Reference / Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val paise = IndianCurrencyAndWords.paiseFromRsPs(state.amountRs, "00")
            Button(
                onClick = {
                    val targetInv = invoices.firstOrNull {
                        it.id == state.invoiceId || (it.totalPaise > it.paidPaise && it.companyId == state.companyId)
                    }
                    onSave(
                        Payment(
                            partyId = party.id,
                            partyName = party.name,
                            invoiceId = targetInv?.id ?: state.invoiceId,
                            companyId = state.companyId,
                            amountPaise = paise,
                            paymentDate = state.paymentDate.ifBlank { IndianCurrencyAndWords.todayIsoDate() },
                            mode = state.mode,
                            referenceNote = state.referenceNote
                        ),
                        targetInv
                    )
                },
                enabled = paise > 0L,
                modifier = Modifier.testTag("save_payment_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
