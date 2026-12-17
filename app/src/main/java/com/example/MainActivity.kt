package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.DraftPreferences
import com.example.data.HeenaRepository
import com.example.localization.LocalLanguage
import com.example.localization.LocalStrings
import com.example.localization.stringsFor
import com.example.model.AppLanguage
import com.example.model.Party
import com.example.model.TripAttachment
import com.example.model.TripStatus
import com.example.model.UserRole
import com.example.ui.AdminViewModel
import com.example.ui.DriverViewModel
import com.example.ui.UiState
import com.example.ui.components.ObserveNetworkConnectivity
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.TopBarLanguageButton
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.BookingsScreen
import com.example.ui.screens.DriverHomeScreen
import com.example.ui.screens.FleetAndDriversScreen
import com.example.ui.screens.PartiesScreen
import com.example.ui.screens.SettingsAndReportsScreen
import com.example.ui.theme.HeenaRoadlineTheme
import com.example.util.IndianCurrencyAndWords
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_BOOKINGS = "bookings"
const val ROUTE_PARTIES = "parties"
const val ROUTE_BILLING = "billing"
const val ROUTE_FLEET = "fleet"
const val ROUTE_SETTINGS = "settings"

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HeenaRoadlineTheme {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideScreen = maxWidth >= 600.dp
                    HeenaRoadlineApp(isWideScreen = isWideScreen)
                }
            }
        }
    }
}

@Composable
private fun HeenaRoadlineApp(isWideScreen: Boolean) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val draftPrefs = remember(appContext) { DraftPreferences(appContext) }
    val repository = remember(appContext) { HeenaRepository(appContext) }
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    val language by draftPrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)
    val strings = remember(language) { stringsFor(language) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var adminUnlockedByPin by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                adminUnlockedByPin = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    CompositionLocalProvider(
        LocalLanguage provides language,
        LocalStrings provides strings
    ) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                onSelectLanguage = { lang ->
                    scope.launch { draftPrefs.setLanguage(lang) }
                },
                onVerifyAdminPin = { pin -> draftPrefs.verifyAdminPin(pin) },
                onAdminPinUnlocked = {
                    adminUnlockedByPin = true
                    currentUser = Firebase.auth.currentUser
                },
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                }
            )
        } else {
            key(user.uid) {
                AuthenticatedWorkspaceShell(
                    user = user,
                    repository = repository,
                    draftPrefs = draftPrefs,
                    credentialManager = credentialManager,
                    isWideScreen = isWideScreen,
                    adminUnlockedByPin = adminUnlockedByPin,
                    onVerifyAdminPin = { pin -> draftPrefs.verifyAdminPin(pin) },
                    onSignedOut = {
                        adminUnlockedByPin = false
                        currentUser = null
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedWorkspaceShell(
    user: FirebaseUser,
    repository: HeenaRepository,
    draftPrefs: DraftPreferences,
    credentialManager: CredentialManager,
    isWideScreen: Boolean,
    adminUnlockedByPin: Boolean,
    onVerifyAdminPin: suspend (String) -> Boolean,
    onSignedOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var resolvedRole by remember(user.uid) { mutableStateOf<UserRole?>(null) }

    LaunchedEffect(user.uid, user.email, user.phoneNumber, adminUnlockedByPin) {
        val email = user.email?.trim()?.lowercase().orEmpty()
        val phoneE164 = IndianCurrencyAndWords.normalizePhoneE164(user.phoneNumber.orEmpty())
        val adminPhones = setOf("+919328195924", "+919316053569", "+919512595924")
        val hasWorkspace = repository.getWorkspaceIfExists(user.uid) != null
        val hasDriverTrips = repository.hasAssignedDriverTrips(email, phoneE164, user.uid)
        resolvedRole = when {
            adminUnlockedByPin -> UserRole.ADMIN
            hasWorkspace -> UserRole.ADMIN
            email == "bpozest@gmail.com" && user.isEmailVerified -> UserRole.ADMIN
            phoneE164 in adminPhones -> UserRole.ADMIN
            hasDriverTrips -> UserRole.DRIVER
            else -> UserRole.UNDECIDED
        }
    }

    var showAdminPinPrompt by remember { mutableStateOf(false) }

    when (val role = resolvedRole) {
        null -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        UserRole.UNDECIDED -> {
            val contactSummary = listOfNotNull(
                user.phoneNumber?.takeIf { it.isNotBlank() },
                user.email?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            RoleSelectionScreen(
                userEmail = contactSummary,
                onSelectAdmin = { showAdminPinPrompt = true },
                onSelectDriver = { resolvedRole = UserRole.DRIVER },
                onSelectLanguage = { lang -> scope.launch { draftPrefs.setLanguage(lang) } },
                onSignOut = { signOut(credentialManager, scope, onSignedOut) }
            )
            if (showAdminPinPrompt) {
                AdminPinPromptDialog(
                    onVerifyPin = onVerifyAdminPin,
                    onVerified = {
                        showAdminPinPrompt = false
                        resolvedRole = UserRole.ADMIN
                    },
                    onDismiss = { showAdminPinPrompt = false }
                )
            }
        }
        UserRole.ADMIN -> {
            AdminRootShell(
                user = user,
                repository = repository,
                draftPrefs = draftPrefs,
                credentialManager = credentialManager,
                isWideScreen = isWideScreen,
                onSignedOut = onSignedOut
            )
        }
        UserRole.DRIVER -> {
            DriverRootShell(
                user = user,
                repository = repository,
                draftPrefs = draftPrefs,
                credentialManager = credentialManager,
                onSignedOut = onSignedOut
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoleSelectionScreen(
    userEmail: String,
    onSelectAdmin: () -> Unit,
    onSelectDriver: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalStrings.current
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(strings.appTitle) },
                actions = { TopBarLanguageButton(onSelectLanguage = onSelectLanguage) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(strings.chooseRoleTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(strings.chooseRoleSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (userEmail.isNotBlank()) {
                    Text(userEmail, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }

                Card(
                    onClick = onSelectAdmin,
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("choose_admin_role_card")
                ) {
                    Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(strings.roleAdminTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(strings.roleAdminDesc, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Card(
                    onClick = onSelectDriver,
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("choose_driver_role_card")
                ) {
                    Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(strings.roleDriverTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(strings.roleDriverDesc, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.TextButton(onClick = onSignOut, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(strings.signOut)
                }
            }
        }
    }
}

@Composable
private fun AdminPinPromptDialog(
    onVerifyPin: suspend (String) -> Boolean,
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    var pinInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.adminPinLoginTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text(strings.adminPinLabel) },
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_pin_dialog_input")
                )
                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.Button(
                onClick = {
                    scope.launch {
                        if (onVerifyPin(pinInput)) {
                            onVerified()
                        } else {
                            errorText = strings.wrongPinError
                        }
                    }
                },
                enabled = pinInput.length == 4,
                modifier = Modifier.testTag("admin_pin_dialog_confirm")
            ) {
                Text(strings.unlockAdminLabel)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminRootShell(
    user: FirebaseUser,
    repository: HeenaRepository,
    draftPrefs: DraftPreferences,
    credentialManager: CredentialManager,
    isWideScreen: Boolean,
    onSignedOut: () -> Unit
) {
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val adminViewModel: AdminViewModel = viewModel(
        key = "admin_${user.uid}",
        factory = viewModelFactory {
            initializer {
                AdminViewModel(
                    repository = repository,
                    draftPrefs = draftPrefs,
                    adminUid = user.uid,
                    adminName = user.displayName ?: "Mahendra Patel",
                    adminEmail = user.email ?: ""
                )
            }
        }
    )

    ObserveNetworkConnectivity { online ->
        adminViewModel.setOnlineStatus(online)
    }

    val syncState by adminViewModel.syncIndicator.collectAsStateWithLifecycle()
    val snackbarMsg by adminViewModel.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        adminViewModel.clearSnackbar()
    }

    var isDriverPreview by remember { mutableStateOf(false) }
    var openNewBookingFlag by remember { mutableStateOf(false) }
    var preselectedBillParty by remember { mutableStateOf<Party?>(null) }

    if (isDriverPreview) {
        BackHandler { isDriverPreview = false }
        val adminTripsState by adminViewModel.adminDriverTripsState.collectAsStateWithLifecycle()
        val bookingsState by adminViewModel.bookingsState.collectAsStateWithLifecycle()
        val attachmentsState by adminViewModel.attachmentsState.collectAsStateWithLifecycle()

        DriverHomeScreen(
            tripsState = adminTripsState,
            attachmentsState = attachmentsState,
            syncState = syncState,
            isAdminPreview = true,
            onSelectLanguage = { adminViewModel.setLanguage(it) },
            onAdvanceTripStatus = { trip ->
                val booking = (bookingsState as? UiState.Success)?.data?.firstOrNull { it.id == trip.bookingId }
                val next = when (trip.statusEnum()) {
                    TripStatus.PENDING -> TripStatus.STARTED
                    TripStatus.STARTED -> TripStatus.COMPLETED
                    TripStatus.COMPLETED -> TripStatus.COMPLETED
                }
                if (booking != null) {
                    adminViewModel.updateBookingStatus(booking, next)
                }
            },
            onUploadTripPhoto = { trip, cat, cap, amtPaise, b64, alsoComplete ->
                adminViewModel.saveTripAttachment(
                    TripAttachment(
                        tripId = trip.id,
                        bookingId = trip.bookingId,
                        partyName = trip.partyName,
                        driverEmail = trip.driverEmail,
                        driverPhone = trip.driverPhone,
                        companyId = trip.companyId,
                        category = cat.name,
                        caption = cap,
                        amountPaise = amtPaise,
                        imageBase64 = b64
                    )
                )
                if (alsoComplete) {
                    val booking = (bookingsState as? UiState.Success)?.data?.firstOrNull { it.id == trip.bookingId }
                    if (booking != null) adminViewModel.updateBookingStatus(booking, TripStatus.COMPLETED)
                }
            },
            onExitPreview = { isDriverPreview = false },
            onError = { adminViewModel.showMessage(it) }
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val tabs = listOf(
        NavTab(ROUTE_DASHBOARD, strings.navDashboard, Icons.Default.Dashboard, "nav_dashboard"),
        NavTab(ROUTE_BOOKINGS, strings.navBookings, Icons.Default.LocalShipping, "nav_bookings"),
        NavTab(ROUTE_PARTIES, strings.navParties, Icons.Default.Groups, "nav_parties"),
        NavTab(ROUTE_BILLING, strings.navBilling, Icons.AutoMirrored.Filled.ReceiptLong, "nav_billing"),
        NavTab(ROUTE_FLEET, strings.navFleet, Icons.Default.DirectionsCar, "nav_fleet"),
        NavTab(ROUTE_SETTINGS, strings.navSettings, Icons.Default.MoreHoriz, "nav_settings")
    )

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(strings.appTitle, fontWeight = FontWeight.Bold) },
                actions = {
                    SyncStatusPill(syncState)
                    TopBarLanguageButton(onSelectLanguage = { adminViewModel.setLanguage(it) })
                }
            )
        },
        bottomBar = {
            if (!isWideScreen) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTo(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                            alwaysShowLabel = true,
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (isWideScreen) {
                NavigationRail {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = ROUTE_DASHBOARD,
                modifier = Modifier.weight(1f).fillMaxSize()
            ) {
                composable(ROUTE_DASHBOARD) {
                    AdminDashboardScreen(
                        viewModel = adminViewModel,
                        onNavigateBookings = { openNew ->
                            openNewBookingFlag = openNew
                            navigateTo(ROUTE_BOOKINGS)
                        },
                        onNavigateBilling = { navigateTo(ROUTE_BILLING) },
                        onNavigateReports = { navigateTo(ROUTE_SETTINGS) }
                    )
                }
                composable(ROUTE_BOOKINGS) {
                    BookingsScreen(
                        viewModel = adminViewModel,
                        initialOpenEditor = openNewBookingFlag,
                        onConsumedOpenEditor = { openNewBookingFlag = false }
                    )
                }
                composable(ROUTE_PARTIES) {
                    PartiesScreen(
                        viewModel = adminViewModel,
                        onCreateBillForParty = { party ->
                            preselectedBillParty = party
                            navigateTo(ROUTE_BILLING)
                        }
                    )
                }
                composable(ROUTE_BILLING) {
                    BillingScreen(
                        viewModel = adminViewModel,
                        preselectedParty = preselectedBillParty,
                        onConsumedPreselectedParty = { preselectedBillParty = null }
                    )
                }
                composable(ROUTE_FLEET) {
                    FleetAndDriversScreen(viewModel = adminViewModel)
                }
                composable(ROUTE_SETTINGS) {
                    SettingsAndReportsScreen(
                        viewModel = adminViewModel,
                        onPreviewDriverMode = { isDriverPreview = true },
                        onSignOut = { signOut(credentialManager, scope, onSignedOut) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DriverRootShell(
    user: FirebaseUser,
    repository: HeenaRepository,
    draftPrefs: DraftPreferences,
    credentialManager: CredentialManager,
    onSignedOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val driverViewModel: DriverViewModel = viewModel(
        key = "driver_${user.uid}",
        factory = viewModelFactory {
            initializer {
                DriverViewModel(
                    repository = repository,
                    draftPrefs = draftPrefs,
                    driverUid = user.uid,
                    driverEmail = user.email ?: "",
                    driverPhone = user.phoneNumber ?: ""
                )
            }
        }
    )

    ObserveNetworkConnectivity { online -> driverViewModel.setOnlineStatus(online) }

    val tripsState by driverViewModel.tripsState.collectAsStateWithLifecycle()
    val attachmentsState by driverViewModel.attachmentsState.collectAsStateWithLifecycle()
    val syncState by driverViewModel.syncIndicator.collectAsStateWithLifecycle()
    val snackbarMsg by driverViewModel.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        driverViewModel.clearSnackbar()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        DriverHomeScreen(
            tripsState = tripsState,
            attachmentsState = attachmentsState,
            syncState = syncState,
            isAdminPreview = false,
            onSelectLanguage = { driverViewModel.setLanguage(it) },
            onAdvanceTripStatus = { driverViewModel.advanceTripStatus(it) },
            onUploadTripPhoto = { trip, cat, cap, amtPaise, b64, alsoComplete ->
                driverViewModel.uploadTripPhoto(trip, cat, cap, amtPaise, b64, alsoComplete)
            },
            onSignOut = { signOut(credentialManager, scope, onSignedOut) },
            onError = { driverViewModel.showMessage(it) }
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }
}
