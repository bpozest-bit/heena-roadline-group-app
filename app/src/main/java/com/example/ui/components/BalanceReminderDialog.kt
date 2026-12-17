package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.localization.LocalLanguage
import com.example.localization.LocalStrings
import com.example.localization.localizedName
import com.example.model.AppLanguage
import com.example.model.CompanyConfig
import com.example.model.CompanyId
import com.example.util.IndianCurrencyAndWords
import com.example.util.InvoicePdfGenerator

@Composable
fun BalanceReminderDialog(
    partyName: String,
    pendingPaise: Long,
    totalBilledPaise: Long,
    totalPaidPaise: Long,
    invoiceRef: String?,
    defaultCompanyId: CompanyId,
    companyConfigs: List<CompanyConfig>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val initialLang = LocalLanguage.current

    var selectedLang by remember { mutableStateOf(initialLang) }
    var selectedCompany by remember { mutableStateOf(defaultCompanyId) }
    val matchingConfig = remember(companyConfigs, selectedCompany) {
        companyConfigs.firstOrNull { it.companyId == selectedCompany.name }
            ?: CompanyConfig.defaultFor(selectedCompany)
    }
    var includeQr by remember(matchingConfig) { mutableStateOf(matchingConfig.upiQrBase64.isNotBlank()) }

    val previewText = remember(selectedLang, matchingConfig, partyName, pendingPaise, invoiceRef) {
        IndianCurrencyAndWords.buildPartyPaymentReminderMessage(
            language = selectedLang,
            partyName = partyName,
            pendingPaise = pendingPaise,
            totalBilledPaise = totalBilledPaise,
            totalPaidPaise = totalPaidPaise,
            invoiceRef = invoiceRef,
            config = matchingConfig
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.sendBalanceReminder) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Language toggle for message
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { l ->
                        FilterChip(
                            selected = selectedLang == l,
                            onClick = { selectedLang = l },
                            label = { Text(l.nativeLabel) }
                        )
                    }
                }

                // Company Bank / UPI QR picker
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompanyId.entries.forEach { c ->
                        FilterChip(
                            selected = selectedCompany == c,
                            onClick = { selectedCompany = c },
                            label = { Text(c.localizedName(selectedLang)) }
                        )
                    }
                }

                if (matchingConfig.upiQrBase64.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.includeQrOnReminder, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = includeQr, onCheckedChange = { includeQr = it })
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    InvoicePdfGenerator.sharePaymentReminderWithOptionalQr(
                        context = context,
                        messageText = previewText,
                        qrBase64 = if (includeQr) matchingConfig.upiQrBase64 else null,
                        preferWhatsApp = true
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_send_reminder_btn")
            ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(strings.shareWhatsApp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
