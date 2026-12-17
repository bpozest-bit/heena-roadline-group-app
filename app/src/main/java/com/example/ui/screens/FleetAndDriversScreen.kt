package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Phone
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.LocalLanguage
import com.example.localization.LocalStrings
import com.example.localization.localizedLabel
import com.example.localization.localizedName
import com.example.model.AttendanceStatus
import com.example.model.CompanyId
import com.example.model.Driver
import com.example.model.Vehicle
import com.example.model.VehicleStatus
import com.example.ui.AdminViewModel
import com.example.ui.DriverWorkSummary
import com.example.ui.UiState
import com.example.ui.components.CompanyBadge
import com.example.ui.components.ContactPickerDialog
import com.example.util.ContactsHelper
import com.example.util.DeviceContact
import com.example.util.IndianCurrencyAndWords
import com.example.util.InvoicePdfGenerator
import kotlinx.coroutines.launch

@Composable
fun FleetAndDriversScreen(
    viewModel: AdminViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current

    val vehiclesState by viewModel.vehiclesState.collectAsStateWithLifecycle()
    val driversState by viewModel.driversState.collectAsStateWithLifecycle()
    val driverSummaries by viewModel.driverWorkSummaries.collectAsStateWithLifecycle()
    val categories by viewModel.vehicleCategories.collectAsStateWithLifecycle()

    val vehicles = (vehiclesState as? UiState.Success)?.data.orEmpty()
    val drivers = (driversState as? UiState.Success)?.data.orEmpty()

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var showVehicleDialog by remember { mutableStateOf(false) }

    var editingDriver by remember { mutableStateOf<Driver?>(null) }
    var showDriverDialog by remember { mutableStateOf(false) }

    var categoryEditOld by remember { mutableStateOf<String?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> { editingVehicle = null; showVehicleDialog = true }
                        1 -> { categoryEditOld = null; showCategoryDialog = true }
                        2 -> { editingDriver = null; showDriverDialog = true }
                    }
                },
                modifier = Modifier.testTag("fleet_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(modifier = Modifier.fillMaxSize().widthIn(max = 760.dp)) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("${strings.vehiclesTab} (${vehicles.size})") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("${strings.categoriesTab} (${categories.size})") }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("${strings.driversTab} (${drivers.size})") }
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            if (vehicles.isEmpty()) {
                                item { Text(strings.noDataYet, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            } else {
                                items(vehicles, key = { it.id }) { v ->
                                    VehicleCard(
                                        vehicle = v,
                                        onEdit = { editingVehicle = v; showVehicleDialog = true },
                                        onDelete = { viewModel.deleteVehicle(v.id) }
                                    )
                                }
                            }
                        }
                        1 -> {
                            items(categories, key = { it }) { cat ->
                                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(cat, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        Row {
                                            IconButton(onClick = { categoryEditOld = cat; showCategoryDialog = true }) {
                                                Icon(Icons.Default.Edit, contentDescription = strings.edit)
                                            }
                                            IconButton(onClick = { viewModel.removeVehicleCategory(cat) }) {
                                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        2 -> {
                            if (driverSummaries.isEmpty()) {
                                item { Text(strings.noDataYet, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            } else {
                                items(driverSummaries, key = { it.driver.id }) { summary ->
                                    DriverAttendanceCard(
                                        summary = summary,
                                        onMarkAttendance = { status -> viewModel.markDriverAttendance(summary.driver, status) },
                                        onCall = { InvoicePdfGenerator.dialPhone(context, summary.driver.phone) },
                                        onEdit = { editingDriver = summary.driver; showDriverDialog = true },
                                        onDelete = { viewModel.deleteDriver(summary.driver.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVehicleDialog) {
        VehicleEditorDialog(
            existing = editingVehicle,
            categories = categories,
            drivers = drivers,
            onSave = { viewModel.saveVehicle(it) { showVehicleDialog = false } },
            onDismiss = { showVehicleDialog = false }
        )
    }

    if (showCategoryDialog) {
        CategoryEditorDialog(
            existingName = categoryEditOld,
            onSave = { newName ->
                if (categoryEditOld != null) {
                    viewModel.renameVehicleCategory(categoryEditOld!!, newName)
                } else {
                    viewModel.addVehicleCategory(newName)
                }
                showCategoryDialog = false
            },
            onDismiss = { showCategoryDialog = false }
        )
    }

    if (showDriverDialog) {
        DriverEditorDialog(
            existing = editingDriver,
            vehicles = vehicles,
            onSave = { viewModel.saveDriver(it) { showDriverDialog = false } },
            onError = { viewModel.showMessage(it) },
            onDismiss = { showDriverDialog = false }
        )
    }
}

@Composable
private fun VehicleCard(vehicle: Vehicle, onEdit: () -> Unit, onDelete: () -> Unit) {
    val strings = LocalStrings.current
    val isActive = vehicle.statusEnum() == VehicleStatus.ACTIVE
    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    CompanyBadge(vehicle.companyEnum(), short = true)
                    Surface(
                        color = if (isActive) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (isActive) strings.activeStatus else strings.maintenanceStatus,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(vehicle.vehicleNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${vehicle.category}${if (vehicle.defaultDriverName.isNotBlank()) " · ${vehicle.defaultDriverName}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = strings.edit) }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun DriverAttendanceCard(
    summary: DriverWorkSummary,
    onMarkAttendance: (AttendanceStatus) -> Unit,
    onCall: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    val d = summary.driver
    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CompanyBadge(d.companyEnum(), short = true)
                        Text(d.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = listOf(d.phone, d.email, d.defaultVehicleNumber).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onCall) { Icon(Icons.Default.Phone, contentDescription = strings.callParty) }
                    IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = strings.edit) }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Daily / Weekly / Monthly Completed Trips & Feras
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Today: ${summary.dayCompletedTrips}T / ${summary.dayFeras}F", style = MaterialTheme.typography.labelMedium)
                Text("Week: ${summary.weekCompletedTrips}T / ${summary.weekFeras}F", style = MaterialTheme.typography.labelMedium)
                Text("Month: ${summary.monthCompletedTrips}T / ${summary.monthFeras}F", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }

            // Today's Attendance Status Chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AttendanceStatus.entries.forEach { st ->
                    FilterChip(
                        selected = summary.todayStatus == st,
                        onClick = { onMarkAttendance(st) },
                        label = { Text(st.localizedLabel(strings)) },
                        modifier = Modifier.testTag("att_${d.id}_${st.name}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VehicleEditorDialog(
    existing: Vehicle?,
    categories: List<String>,
    drivers: List<Driver>,
    onSave: (Vehicle) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val lang = LocalLanguage.current
    var number by remember { mutableStateOf(existing?.vehicleNumber ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: categories.firstOrNull().orEmpty()) }
    var companyId by remember { mutableStateOf(existing?.companyId ?: CompanyId.HEENA_ROADWAYS.name) }
    var defaultDriverId by remember { mutableStateOf(existing?.defaultDriverId ?: "") }
    var defaultDriverName by remember { mutableStateOf(existing?.defaultDriverName ?: "") }
    var status by remember { mutableStateOf(existing?.status ?: VehicleStatus.ACTIVE.name) }
    var catExpanded by remember { mutableStateOf(false) }
    var drvExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) strings.addVehicle else "${strings.edit} Vehicle") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompanyId.entries.forEach { c ->
                        FilterChip(
                            selected = companyId == c.name,
                            onClick = { companyId = c.name },
                            label = { Text(c.localizedName(lang)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it.uppercase() },
                    label = { Text(strings.vehicleNumber) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("vehicle_number_input")
                )
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text(strings.vehicleCategory) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryEditable)
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        categories.forEach { c ->
                            DropdownMenuItem(text = { Text(c) }, onClick = { category = c; catExpanded = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = drvExpanded, onExpandedChange = { drvExpanded = !drvExpanded }) {
                    OutlinedTextField(
                        value = defaultDriverName,
                        onValueChange = { defaultDriverName = it; defaultDriverId = "" },
                        label = { Text(strings.assignedDriver) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = drvExpanded) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryEditable)
                    )
                    ExposedDropdownMenu(expanded = drvExpanded, onDismissRequest = { drvExpanded = false }) {
                        drivers.forEach { d ->
                            DropdownMenuItem(
                                text = { Text(d.name) },
                                onClick = { defaultDriverId = d.id; defaultDriverName = d.name; drvExpanded = false }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = status == VehicleStatus.ACTIVE.name,
                        onClick = { status = VehicleStatus.ACTIVE.name },
                        label = { Text(strings.activeStatus) }
                    )
                    FilterChip(
                        selected = status == VehicleStatus.MAINTENANCE.name,
                        onClick = { status = VehicleStatus.MAINTENANCE.name },
                        label = { Text(strings.maintenanceStatus) }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Vehicle(
                            id = existing?.id ?: "",
                            vehicleNumber = number,
                            category = category,
                            companyId = companyId,
                            defaultDriverId = defaultDriverId,
                            defaultDriverName = defaultDriverName,
                            status = status
                        )
                    )
                },
                enabled = number.trim().length >= 2 && category.trim().length >= 2
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun CategoryEditorDialog(
    existingName: String?,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf(existingName ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingName == null) strings.addCategory else strings.edit) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.vehicleCategory) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onSave(name) }, enabled = name.trim().length >= 2) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun DriverEditorDialog(
    existing: Driver?,
    vehicles: List<Vehicle>,
    onSave: (Driver) -> Unit,
    onError: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val lang = LocalLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var email by remember { mutableStateOf(existing?.email ?: "") }
    var companyId by remember { mutableStateOf(existing?.companyId ?: CompanyId.HEENA_ROADWAYS.name) }
    var vehicleNumber by remember { mutableStateOf(existing?.defaultVehicleNumber ?: "") }
    var dailyWageRs by remember {
        mutableStateOf(if ((existing?.dailyWagePaise ?: 0L) > 0) (existing!!.dailyWagePaise / 100L).toString() else "")
    }
    var commissionRs by remember {
        mutableStateOf(if ((existing?.perTripCommissionPaise ?: 0L) > 0) (existing!!.perTripCommissionPaise / 100L).toString() else "")
    }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var contactList by remember { mutableStateOf<List<DeviceContact>?>(null) }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) scope.launch { contactList = ContactsHelper.loadDeviceContacts(context) }
        else onError("Contacts permission denied.")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) strings.addDriver else "${strings.edit} Driver") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
                        if (granted) scope.launch { contactList = ContactsHelper.loadDeviceContacts(context) }
                        else contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.importFromContacts)
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompanyId.entries.forEach { c ->
                        FilterChip(
                            selected = companyId == c.name,
                            onClick = { companyId = c.name },
                            label = { Text(c.localizedName(lang)) }
                        )
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Driver Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.partyPhone) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Google Email (For Driver Login)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = vehicleNumber,
                    onValueChange = { vehicleNumber = it.uppercase() },
                    label = { Text("Default ${strings.vehicleNumber}") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dailyWageRs,
                        onValueChange = { dailyWageRs = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Daily Wage (Rs.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = commissionRs,
                        onValueChange = { commissionRs = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Per Trip Comm. (Rs.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.activeStatus)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val matchedVehicle = vehicles.firstOrNull { it.vehicleNumber.equals(vehicleNumber.trim(), ignoreCase = true) }
                    onSave(
                        Driver(
                            id = existing?.id ?: "",
                            name = name,
                            phone = phone,
                            email = email,
                            companyId = companyId,
                            defaultVehicleId = matchedVehicle?.id ?: (existing?.defaultVehicleId ?: ""),
                            defaultVehicleNumber = vehicleNumber,
                            dailyWagePaise = IndianCurrencyAndWords.paiseFromRsPs(dailyWageRs, "00"),
                            perTripCommissionPaise = IndianCurrencyAndWords.paiseFromRsPs(commissionRs, "00"),
                            active = active
                        )
                    )
                },
                enabled = name.isNotBlank() && phone.trim().length >= 5
            ) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )

    contactList?.let { list ->
        ContactPickerDialog(
            contacts = list,
            onSelect = { c ->
                name = c.name
                phone = c.phone.ifBlank { phone }
                contactList = null
            },
            onDismiss = { contactList = null }
        )
    }
}
