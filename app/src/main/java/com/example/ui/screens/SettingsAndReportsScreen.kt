package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCode2
import androidx.credentials.CredentialManager
import com.example.auth.linkCurrentUserWithGoogle
import com.example.auth.linkCurrentUserWithPhoneCredential
import com.example.auth.linkCurrentUserWithPhoneOtp
import com.example.auth.sendPhoneOtp
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.LocalLanguage
import com.example.localization.LocalStrings
import com.example.localization.localizedLabel
import com.example.localization.localizedName
import com.example.model.AppLanguage
import com.example.model.CompanyConfig
import com.example.model.CompanyId
import com.example.ui.AdminViewModel
import com.example.ui.UiState
import com.example.ui.components.CompanyBadge
import com.example.util.ContactsHelper
import com.example.util.IndianCurrencyAndWords
import kotlinx.coroutines.launch

@Composable
fun SettingsAndReportsScreen(
    viewModel: AdminViewModel,
    onPreviewDriverMode: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val lang = LocalLanguage.current

    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val paymentsState by viewModel.paymentsState.collectAsStateWithLifecycle()
    val invoicesState by viewModel.invoicesState.collectAsStateWithLifecycle()
    val configsState by viewModel.companyConfigsState.collectAsStateWithLifecycle()
    val driverWorkSummaries by viewModel.driverWorkSummaries.collectAsStateWithLifecycle()

    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val invoices = (invoicesState as? UiState.Success)?.data.orEmpty()
    val configs = (configsState as? UiState.Success)?.data.orEmpty()

    var reportPeriod by remember { mutableStateOf("DAILY") }
    var editingConfig by remember { mutableStateOf<CompanyConfig?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var linkedEmail by remember { mutableStateOf(Firebase.auth.currentUser?.email.orEmpty()) }
    var linkedPhone by remember { mutableStateOf(Firebase.auth.currentUser?.phoneNumber.orEmpty()) }
    var showLinkPhoneDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }

    val report = remember(bookings, payments, invoices, reportPeriod) {
        viewModel.computeReport(bookings, payments, invoices, reportPeriod)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Language Switcher Card
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { l ->
                                FilterChip(
                                    selected = lang == l,
                                    onClick = { viewModel.setLanguage(l) },
                                    label = { Text(l.nativeLabel) },
                                    modifier = Modifier.testTag("settings_lang_${l.code}")
                                )
                            }
                        }
                    }
                }
            }

            // Linked Login Methods Card (Mobile OTP & Gmail)
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.linkedAccountsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = linkedPhone.ifBlank { "Not linked" },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (linkedPhone.isBlank()) {
                                OutlinedButton(
                                    onClick = { showLinkPhoneDialog = true },
                                    modifier = Modifier.testTag("link_mobile_btn")
                                ) {
                                    Text(strings.linkMobileAction)
                                }
                            } else {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Linked", tint = Color(0xFF16A34A))
                            }
                        }

                        HorizontalDivider(thickness = 0.5.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = linkedEmail.ifBlank { "Not linked" },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (linkedEmail.isBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        linkCurrentUserWithGoogle(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onSuccess = {
                                                linkedEmail = Firebase.auth.currentUser?.email.orEmpty()
                                                viewModel.showMessage("Gmail linked successfully")
                                            },
                                            onError = { msg -> viewModel.showMessage(msg) },
                                            scope = scope
                                        )
                                    },
                                    modifier = Modifier.testTag("link_gmail_btn")
                                ) {
                                    Text(strings.linkGmailAction)
                                }
                            } else {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Linked", tint = Color(0xFF16A34A))
                            }
                        }

                        HorizontalDivider(thickness = 0.5.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.changeAdminPinTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("****", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(
                                onClick = { showChangePinDialog = true },
                                modifier = Modifier.testTag("change_admin_pin_btn")
                            ) {
                                Text(strings.changePinAction)
                            }
                        }
                    }
                }
            }

            // Business Reports Card
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.reportsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = reportPeriod == "DAILY",
                                onClick = { reportPeriod = "DAILY" },
                                label = { Text(strings.dailyReport) },
                                modifier = Modifier.testTag("report_daily_chip")
                            )
                            FilterChip(
                                selected = reportPeriod == "MONTHLY",
                                onClick = { reportPeriod = "MONTHLY" },
                                label = { Text(strings.monthlyReport) },
                                modifier = Modifier.testTag("report_monthly_chip")
                            )
                            FilterChip(
                                selected = reportPeriod == "ANNUAL",
                                onClick = { reportPeriod = "ANNUAL" },
                                label = { Text(strings.annualReport) },
                                modifier = Modifier.testTag("report_annual_chip")
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ReportKpi("Trips", "${report.completedTrips}/${report.totalTrips}")
                            ReportKpi("Revenue", IndianCurrencyAndWords.formatRupees(report.totalRevenuePaise))
                            ReportKpi("Collected", IndianCurrencyAndWords.formatRupees(report.totalCollectedPaise))
                            ReportKpi("Pending", IndianCurrencyAndWords.formatRupees(report.totalPendingPaise))
                        }

                        HorizontalDivider()

                        report.byCompany.forEach { bucket ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompanyBadge(bucket.company, short = true)
                                Text("${bucket.tripCount} trips", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = IndianCurrencyAndWords.formatRupees(bucket.revenuePaise),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Driver Attendance & Salary/Commission Summary Card
            if (driverWorkSummaries.isNotEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(strings.driverSalarySummary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            driverWorkSummaries.forEach { dws ->
                                HorizontalDivider(thickness = 0.5.dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dws.driver.name, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "${dws.todayStatus.localizedLabel(strings)} · Month: ${dws.monthPresentDays}P/${dws.monthHalfDays}H/${dws.monthLeaveDays}L · ${dws.monthCompletedTrips}T (${dws.monthFeras}F)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = IndianCurrencyAndWords.formatRupees(dws.monthTotalPayablePaise),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Company Bill Book, GSTIN, Bank & UPI QR Cards
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(strings.bankAndUpiSettings, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            items(CompanyId.entries.size) { index ->
                val company = CompanyId.entries[index]
                val cfg = configs.firstOrNull { it.companyId == company.name } ?: CompanyConfig.defaultFor(company)
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            CompanyBadge(company)
                            Text(cfg.title, fontWeight = FontWeight.Bold)
                            Text("Next Bill No.: ${cfg.nextInvoiceNumber} · ${cfg.phoneLine}", style = MaterialTheme.typography.bodySmall)
                            if (cfg.upiId.isNotBlank() || cfg.accountNumber.isNotBlank()) {
                                Text(
                                    text = listOf(
                                        cfg.upiId.takeIf { it.isNotBlank() }?.let { "UPI: $it" },
                                        cfg.accountNumber.takeIf { it.isNotBlank() }?.let { "A/c: $it" }
                                    ).filterNotNull().joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        OutlinedButton(onClick = { editingConfig = cfg }) {
                            Icon(Icons.Default.Edit, contentDescription = strings.edit, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.edit)
                        }
                    }
                }
            }

            // Driver Preview & Sign Out
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onPreviewDriverMode,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("preview_driver_mode_btn")
                    ) {
                        Icon(Icons.Default.LocalShipping, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.previewDriverMode)
                    }

                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.signOut)
                    }
                }
            }
        }
    }

    editingConfig?.let { cfg ->
        CompanyConfigEditorDialog(
            config = cfg,
            onSave = { updated ->
                viewModel.saveCompanyConfig(updated) { editingConfig = null }
            },
            onError = { viewModel.showMessage(it) },
            onDismiss = { editingConfig = null }
        )
    }

    if (showLinkPhoneDialog) {
        LinkMobileOtpDialog(
            onLinked = {
                linkedPhone = Firebase.auth.currentUser?.phoneNumber.orEmpty()
                showLinkPhoneDialog = false
                viewModel.showMessage("Mobile number linked successfully")
            },
            onDismiss = { showLinkPhoneDialog = false }
        )
    }

    if (showChangePinDialog) {
        ChangeAdminPinDialog(
            onSavePin = { cur, next, cb -> viewModel.updateAdminPin(cur, next, cb) },
            onDone = { showChangePinDialog = false },
            onDismiss = { showChangePinDialog = false }
        )
    }
}

@Composable
private fun ChangeAdminPinDialog(
    onSavePin: (currentPin: String, newPin: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onDone: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.changePinAction) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { currentPin = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Current PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("New 4-Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    errorMsg = null
                    onSavePin(currentPin, newPin) { res ->
                        res.onSuccess { onDone() }
                            .onFailure { errorMsg = it.localizedMessage ?: strings.wrongPinError }
                    }
                },
                enabled = currentPin.length == 4 && newPin.length == 4
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun LinkMobileOtpDialog(
    onLinked: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var phoneInput by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.linkMobileAction) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (verificationId == null) {
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(16) },
                        label = { Text(strings.mobileNumberLabel) },
                        prefix = { if (!phoneInput.trim().startsWith("+")) Text("+91 ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { otpCode = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text(strings.enterOtpLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    errorMsg = null
                    isBusy = true
                    val vid = verificationId
                    if (vid == null) {
                        sendPhoneOtp(
                            context = context,
                            phoneInput = phoneInput,
                            onCodeSent = { id, _, _ ->
                                isBusy = false
                                verificationId = id
                            },
                            onAutoVerified = { credential ->
                                linkCurrentUserWithPhoneCredential(
                                    credential = credential,
                                    onSuccess = {
                                        isBusy = false
                                        onLinked()
                                    },
                                    onError = { msg ->
                                        isBusy = false
                                        errorMsg = msg
                                    },
                                    scope = scope
                                )
                            },
                            onError = { msg ->
                                isBusy = false
                                errorMsg = msg
                            }
                        )
                    } else {
                        linkCurrentUserWithPhoneOtp(
                            verificationId = vid,
                            code = otpCode,
                            onSuccess = {
                                isBusy = false
                                onLinked()
                            },
                            onError = { msg ->
                                isBusy = false
                                errorMsg = msg
                            },
                            scope = scope
                        )
                    }
                }
            ) {
                Text(if (verificationId == null) strings.sendOtpLabel else strings.verifyAndLoginLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun ReportKpi(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CompanyConfigEditorDialog(
    config: CompanyConfig,
    onSave: (CompanyConfig) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(config.title) }
    var invoiceLabel by remember { mutableStateOf(config.invoiceLabel) }
    var banner by remember { mutableStateOf(config.topBannerText) }
    var address by remember { mutableStateOf(config.address) }
    var phoneLine by remember { mutableStateOf(config.phoneLine) }
    var signature by remember { mutableStateOf(config.signatureName) }
    var gstin by remember { mutableStateOf(config.gstin) }
    var nextNo by remember { mutableStateOf(config.nextInvoiceNumber.toString()) }
    var bankName by remember { mutableStateOf(config.bankName) }
    var accHolder by remember { mutableStateOf(config.accountHolder) }
    var accNo by remember { mutableStateOf(config.accountNumber) }
    var ifsc by remember { mutableStateOf(config.ifscCode) }
    var branch by remember { mutableStateOf(config.branchName) }
    var upiId by remember { mutableStateOf(config.upiId) }
    var qrBase64 by remember { mutableStateOf(config.upiQrBase64) }

    val qrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = ContactsHelper.encodeImageUriToCompactBase64(context, uri, maxDimension = 360)
                if (encoded != null) qrBase64 = encoded
                else onError("Unable to load QR image.")
            }
        }
    }

    val qrBmp = remember(qrBase64) { ContactsHelper.decodeBase64ToBitmap(qrBase64) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(config.companyEnum().displayName) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Bill Header Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = invoiceLabel, onValueChange = { invoiceLabel = it }, label = { Text("Invoice Label") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = nextNo,
                        onValueChange = { nextNo = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Next No.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                OutlinedTextField(value = banner, onValueChange = { banner = it }, label = { Text("Top Banner") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(strings.fullAddress) }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phoneLine, onValueChange = { phoneLine = it }, label = { Text("Phone Line") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = signature, onValueChange = { signature = it }, label = { Text("Signature Line") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = gstin, onValueChange = { gstin = it.uppercase() }, label = { Text(strings.gstNumberLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                HorizontalDivider()
                OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = accHolder, onValueChange = { accHolder = it }, label = { Text("Account Holder Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = accNo, onValueChange = { accNo = it }, label = { Text("Account Number") }, singleLine = true, modifier = Modifier.weight(1.2f))
                    OutlinedTextField(value = ifsc, onValueChange = { ifsc = it.uppercase() }, label = { Text("IFSC") }, singleLine = true, modifier = Modifier.weight(0.8f))
                }
                OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("Branch") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("UPI ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                OutlinedButton(
                    onClick = {
                        qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.QrCode2, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.uploadQrCode)
                }

                if (qrBmp != null) {
                    Image(
                        bitmap = qrBmp.asImageBitmap(),
                        contentDescription = "UPI QR",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(120.dp)
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        config.copy(
                            title = title,
                            invoiceLabel = invoiceLabel,
                            topBannerText = banner,
                            address = address,
                            phoneLine = phoneLine,
                            signatureName = signature,
                            gstin = gstin,
                            nextInvoiceNumber = (nextNo.toLongOrNull() ?: 1L).coerceAtLeast(1L),
                            bankName = bankName,
                            accountHolder = accHolder,
                            accountNumber = accNo,
                            ifscCode = ifsc,
                            branchName = branch,
                            upiId = upiId,
                            upiQrBase64 = qrBase64
                        )
                    )
                }
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
