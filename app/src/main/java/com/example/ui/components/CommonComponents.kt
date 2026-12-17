package com.example.ui.components

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalLanguage
import com.example.localization.LocalStrings
import com.example.localization.localizedLabel
import com.example.localization.localizedName
import com.example.model.AppLanguage
import com.example.model.CompanyId
import com.example.model.SyncIndicatorState
import com.example.model.TripStatus
import com.example.ui.theme.AmarBg
import com.example.ui.theme.AmarBgDark
import com.example.ui.theme.AmarColor
import com.example.ui.theme.AmarOnBgDark
import com.example.ui.theme.HeenaBg
import com.example.ui.theme.HeenaBgDark
import com.example.ui.theme.HeenaColor
import com.example.ui.theme.HeenaOnBgDark
import com.example.ui.theme.MamtaBg
import com.example.ui.theme.MamtaBgDark
import com.example.ui.theme.MamtaColor
import com.example.ui.theme.MamtaOnBgDark
import com.example.ui.theme.StatusCompletedBg
import com.example.ui.theme.StatusCompletedColor
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusPendingColor
import com.example.ui.theme.StatusStartedBg
import com.example.ui.theme.StatusStartedColor
import com.example.util.DeviceContact

@Composable
fun companyBadgeColors(company: CompanyId): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    return when (company) {
        CompanyId.HEENA_ROADWAYS -> if (dark) HeenaBgDark to HeenaOnBgDark else HeenaBg to HeenaColor
        CompanyId.MAMTA_PATIDAR -> if (dark) MamtaBgDark to MamtaOnBgDark else MamtaBg to MamtaColor
        CompanyId.AMAR_TRAVEL -> if (dark) AmarBgDark to AmarOnBgDark else AmarBg to AmarColor
    }
}

fun companyAccentColor(company: CompanyId): Color = when (company) {
    CompanyId.HEENA_ROADWAYS -> HeenaColor
    CompanyId.MAMTA_PATIDAR -> MamtaColor
    CompanyId.AMAR_TRAVEL -> AmarColor
}

@Composable
fun CompanyBadge(company: CompanyId, short: Boolean = false, modifier: Modifier = Modifier) {
    val (bg, fg) = companyBadgeColors(company)
    val lang = LocalLanguage.current
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = if (short) company.shortLabel else company.localizedName(lang),
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun TripStatusBadge(status: TripStatus, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val (bg, fg) = when (status) {
        TripStatus.PENDING -> StatusPendingBg to StatusPendingColor
        TripStatus.STARTED -> StatusStartedBg to StatusStartedColor
        TripStatus.COMPLETED -> StatusCompletedBg to StatusCompletedColor
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = status.localizedLabel(strings),
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SyncStatusPill(state: SyncIndicatorState, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val (icon, label, tint, bg) = when (state) {
        SyncIndicatorState.SAVED -> Quad(
            Icons.Default.CheckCircle,
            strings.savedIndicator,
            StatusCompletedColor,
            StatusCompletedBg.copy(alpha = 0.7f)
        )
        SyncIndicatorState.SYNCING -> Quad(
            Icons.Default.Sync,
            strings.syncingIndicator,
            StatusStartedColor,
            StatusStartedBg.copy(alpha = 0.85f)
        )
        SyncIndicatorState.OFFLINE_QUEUED -> Quad(
            Icons.Default.CloudOff,
            strings.offlineIndicator,
            StatusPendingColor,
            StatusPendingBg.copy(alpha = 0.9f)
        )
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
            Text(label, color = tint, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
fun TopBarLanguageButton(
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val current = LocalLanguage.current
    val strings = LocalStrings.current

    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("top_bar_language_button")
        ) {
            Icon(
                imageVector = Icons.Default.Language,
                contentDescription = strings.languageLabel,
                modifier = Modifier.size(22.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            AppLanguage.entries.forEach { lang ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (lang == current) "✓ ${lang.nativeLabel}" else lang.nativeLabel,
                            fontWeight = if (lang == current) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectLanguage(lang)
                    }
                )
            }
        }
    }
}

@Composable
fun ObserveNetworkConnectivity(onOnlineChanged: (Boolean) -> Unit) {
    val context = LocalContext.current
    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            onOnlineChanged(true)
            return@DisposableEffect onDispose {}
        }

        fun checkCurrent(): Boolean {
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
        onOnlineChanged(checkCurrent())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                onOnlineChanged(true)
            }

            override fun onLost(network: Network) {
                onOnlineChanged(checkCurrent())
            }
        }
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            cm.registerNetworkCallback(req, callback)
        } catch (_: Exception) {
            onOnlineChanged(true)
        }
        onDispose {
            try {
                cm.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }
}

@Composable
fun ContactPickerDialog(
    contacts: List<DeviceContact>,
    onSelect: (DeviceContact) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val strings = LocalStrings.current
    val filtered = remember(contacts, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) contacts
        else contacts.filter {
            it.name.lowercase().contains(q) || it.phone.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.importFromContacts, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                if (filtered.isEmpty()) {
                    Text(
                        text = strings.noDataYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(300.dp)) {
                        items(filtered, key = { it.id }) { contact ->
                            Surface(
                                onClick = { onSelect(contact) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.name,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = contact.phone,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (contact.address.isNotBlank()) {
                                            Text(
                                                text = contact.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
