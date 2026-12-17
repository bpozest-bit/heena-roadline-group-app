package com.example.data

import android.content.Context
import com.example.R
import com.example.model.Booking
import com.example.model.CompanyConfig
import com.example.model.CompanyId
import com.example.model.Driver
import com.example.model.DriverAttendance
import com.example.model.DriverTrip
import com.example.model.Invoice
import com.example.model.InvoiceStatus
import com.example.model.Party
import com.example.model.Payment
import com.example.model.TripAttachment
import com.example.model.TripStatus
import com.example.model.Vehicle
import com.example.model.Workspace
import com.example.util.IndianCurrencyAndWords
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class SyncSnapshot<T>(
    val items: List<T>,
    val hasPendingWrites: Boolean,
    val fromCache: Boolean
)

class HeenaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    companion object {
        fun createConfiguredFirestore(appContext: Context): FirebaseFirestore {
            val dbId = appContext.getString(R.string.firestore_database_id)
            val instance = FirebaseFirestore.getInstance(dbId)
            try {
                val settings = firestoreSettings {
                    setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                            .build()
                    )
                }
                instance.firestoreSettings = settings
            } catch (_: IllegalStateException) {
                // Firestore already started with cache settings
            }
            return instance
        }
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun workspaceRef(adminUid: String) =
        db.collection("workspaces").document(adminUid)

    suspend fun getWorkspaceIfExists(adminUid: String): Workspace? {
        val path = "workspaces/$adminUid"
        return try {
            val snap = workspaceRef(adminUid).get().await()
            if (snap.exists()) {
                snap.toObject(Workspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    suspend fun hasAssignedDriverTrips(email: String, phone: String, uid: String): Boolean {
        val cleanEmail = email.trim().lowercase()
        val cleanPhone = IndianCurrencyAndWords.normalizePhoneE164(phone)
        return try {
            val byUid = db.collection("driverTrips")
                .whereEqualTo("driverUid", uid)
                .limit(1)
                .get()
                .await()
            if (!byUid.isEmpty) return true
            if (cleanPhone.isNotBlank()) {
                val byPhone = db.collection("driverTrips")
                    .whereEqualTo("driverPhone", cleanPhone)
                    .limit(1)
                    .get()
                    .await()
                if (!byPhone.isEmpty) return true
            }
            if (cleanEmail.isNotBlank()) {
                val byEmail = db.collection("driverTrips")
                    .whereEqualTo("driverEmail", cleanEmail)
                    .limit(1)
                    .get()
                    .await()
                return !byEmail.isEmpty
            }
            false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "driverTrips")
            false
        }
    }

    suspend fun ensureWorkspaceAndCompanyConfigs(
        adminUid: String,
        adminName: String,
        adminEmail: String
    ): Result<Unit> {
        val path = "workspaces/$adminUid"
        return try {
            val uid = requireUserId()
            check(uid == adminUid) { "Signed-in user mismatch." }

            val wsSnap = workspaceRef(adminUid).get().await()
            if (!wsSnap.exists()) {
                val payload = mapOf(
                    "adminUid" to adminUid,
                    "adminName" to adminName.ifBlank { "Mahendra Patel" }.take(120),
                    "adminEmail" to adminEmail.ifBlank { "admin@heenaroadline.local" }.take(200),
                    "businessGroupName" to "Heena Roadline Group",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                workspaceRef(adminUid).set(payload).await()
            }

            CompanyId.entries.forEach { company ->
                val cfgRef = workspaceRef(adminUid).collection("companyConfigs").document(company.name)
                val cfgSnap = cfgRef.get().await()
                if (!cfgSnap.exists()) {
                    cfgRef.set(CompanyConfig.defaultFor(company).toCreateMap()).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Real-time Admin Streams ---

    fun observeCompanyConfigs(adminUid: String): Flow<SyncSnapshot<CompanyConfig>> =
        observeCollection(adminUid, "companyConfigs", CompanyConfig::class.java)

    fun observeVehicles(adminUid: String): Flow<SyncSnapshot<Vehicle>> =
        observeCollection(adminUid, "vehicles", Vehicle::class.java)

    fun observeDrivers(adminUid: String): Flow<SyncSnapshot<Driver>> =
        observeCollection(adminUid, "drivers", Driver::class.java)

    fun observeDriverAttendance(adminUid: String): Flow<SyncSnapshot<DriverAttendance>> =
        observeCollection(adminUid, "driverAttendance", DriverAttendance::class.java)

    fun observeParties(adminUid: String): Flow<SyncSnapshot<Party>> =
        observeCollection(adminUid, "parties", Party::class.java)

    fun observeBookings(adminUid: String): Flow<SyncSnapshot<Booking>> =
        observeCollection(adminUid, "bookings", Booking::class.java)

    fun observeInvoices(adminUid: String): Flow<SyncSnapshot<Invoice>> =
        observeCollection(adminUid, "invoices", Invoice::class.java)

    fun observePayments(adminUid: String): Flow<SyncSnapshot<Payment>> =
        observeCollection(adminUid, "payments", Payment::class.java)

    fun observeAdminDriverTrips(adminUid: String): Flow<SyncSnapshot<DriverTrip>> = flow {
        val uid = requireUserId()
        check(uid == adminUid)
        val path = "driverTrips"
        emitAll(
            db.collection("driverTrips")
                .whereEqualTo("adminUid", adminUid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    SyncSnapshot(
                        items = snap.toObjects(DriverTrip::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        hasPendingWrites = snap.metadata.hasPendingWrites(),
                        fromCache = snap.metadata.isFromCache
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAdminAttachments(adminUid: String): Flow<SyncSnapshot<TripAttachment>> = flow {
        val uid = requireUserId()
        check(uid == adminUid)
        val path = "tripAttachments"
        emitAll(
            db.collection("tripAttachments")
                .whereEqualTo("adminUid", adminUid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    SyncSnapshot(
                        items = snap.toObjects(TripAttachment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        hasPendingWrites = snap.metadata.hasPendingWrites(),
                        fromCache = snap.metadata.isFromCache
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeDriverTrips(
        driverEmail: String,
        driverPhone: String,
        driverUid: String
    ): Flow<SyncSnapshot<DriverTrip>> = flow {
        val uid = requireUserId()
        check(uid == driverUid)
        val cleanEmail = driverEmail.trim().lowercase()
        val cleanPhone = IndianCurrencyAndWords.normalizePhoneE164(driverPhone)
        val path = "driverTrips"

        fun snapshotFlowFor(query: com.google.firebase.firestore.Query): Flow<SyncSnapshot<DriverTrip>> =
            query.snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    SyncSnapshot(
                        items = snap.toObjects(DriverTrip::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        hasPendingWrites = snap.metadata.hasPendingWrites(),
                        fromCache = snap.metadata.isFromCache
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }

        val combinedFlow = when {
            cleanEmail.isNotBlank() && cleanPhone.isNotBlank() -> {
                kotlinx.coroutines.flow.combine(
                    snapshotFlowFor(db.collection("driverTrips").whereEqualTo("driverEmail", cleanEmail)),
                    snapshotFlowFor(db.collection("driverTrips").whereEqualTo("driverPhone", cleanPhone))
                ) { byEmail, byPhone ->
                    SyncSnapshot(
                        items = (byEmail.items + byPhone.items).distinctBy { it.id },
                        hasPendingWrites = byEmail.hasPendingWrites || byPhone.hasPendingWrites,
                        fromCache = byEmail.fromCache && byPhone.fromCache
                    )
                }
            }
            cleanPhone.isNotBlank() ->
                snapshotFlowFor(db.collection("driverTrips").whereEqualTo("driverPhone", cleanPhone))
            cleanEmail.isNotBlank() ->
                snapshotFlowFor(db.collection("driverTrips").whereEqualTo("driverEmail", cleanEmail))
            else ->
                snapshotFlowFor(db.collection("driverTrips").whereEqualTo("driverUid", driverUid))
        }
        emitAll(combinedFlow)
    }

    fun observeDriverAttachments(
        driverEmail: String,
        driverPhone: String,
        driverUid: String
    ): Flow<SyncSnapshot<TripAttachment>> = flow {
        val uid = requireUserId()
        check(uid == driverUid)
        val cleanEmail = driverEmail.trim().lowercase()
        val cleanPhone = IndianCurrencyAndWords.normalizePhoneE164(driverPhone)
        val path = "tripAttachments"

        fun snapshotFlowFor(query: com.google.firebase.firestore.Query): Flow<SyncSnapshot<TripAttachment>> =
            query.snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    SyncSnapshot(
                        items = snap.toObjects(TripAttachment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        hasPendingWrites = snap.metadata.hasPendingWrites(),
                        fromCache = snap.metadata.isFromCache
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }

        val combinedFlow = when {
            cleanEmail.isNotBlank() && cleanPhone.isNotBlank() -> {
                kotlinx.coroutines.flow.combine(
                    snapshotFlowFor(db.collection("tripAttachments").whereEqualTo("driverEmail", cleanEmail)),
                    snapshotFlowFor(db.collection("tripAttachments").whereEqualTo("driverPhone", cleanPhone))
                ) { byEmail, byPhone ->
                    SyncSnapshot(
                        items = (byEmail.items + byPhone.items).distinctBy { it.id },
                        hasPendingWrites = byEmail.hasPendingWrites || byPhone.hasPendingWrites,
                        fromCache = byEmail.fromCache && byPhone.fromCache
                    )
                }
            }
            cleanPhone.isNotBlank() ->
                snapshotFlowFor(db.collection("tripAttachments").whereEqualTo("driverPhone", cleanPhone))
            cleanEmail.isNotBlank() ->
                snapshotFlowFor(db.collection("tripAttachments").whereEqualTo("driverEmail", cleanEmail))
            else ->
                snapshotFlowFor(db.collection("tripAttachments").whereEqualTo("uploadedByUid", driverUid))
        }
        emitAll(combinedFlow)
    }

    private fun <T : Any> observeCollection(
        adminUid: String,
        collectionName: String,
        clazz: Class<T>
    ): Flow<SyncSnapshot<T>> = flow {
        val uid = requireUserId()
        check(uid == adminUid) { "Cross-workspace read denied." }
        val path = "workspaces/$adminUid/$collectionName"
        emitAll(
            workspaceRef(adminUid).collection(collectionName)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    SyncSnapshot(
                        items = snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        hasPendingWrites = snap.metadata.hasPendingWrites(),
                        fromCache = snap.metadata.isFromCache
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- Company Config ---

    suspend fun saveCompanyConfig(adminUid: String, config: CompanyConfig): Result<Unit> {
        val path = "workspaces/$adminUid/companyConfigs/${config.companyId}"
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            val docRef = workspaceRef(adminUid).collection("companyConfigs").document(config.companyId)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(config.toUpdateMap()).await()
            } else {
                docRef.set(config.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Vehicles ---

    suspend fun saveVehicle(adminUid: String, vehicle: Vehicle): Result<String> {
        val colRef = workspaceRef(adminUid).collection("vehicles")
        val docRef = if (vehicle.id.isBlank()) colRef.document() else colRef.document(vehicle.id)
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            require(vehicle.vehicleNumber.trim().length >= 2) { "Vehicle number is required." }
            require(vehicle.category.trim().length >= 2) { "Vehicle category is required." }
            if (vehicle.id.isBlank()) {
                docRef.set(vehicle.toCreateMap()).await()
            } else {
                docRef.update(vehicle.toUpdateMap()).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteVehicle(adminUid: String, vehicleId: String): Result<Unit> {
        val docRef = workspaceRef(adminUid).collection("vehicles").document(vehicleId)
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Drivers & Attendance ---

    suspend fun saveDriver(adminUid: String, driver: Driver): Result<String> {
        val colRef = workspaceRef(adminUid).collection("drivers")
        val docRef = if (driver.id.isBlank()) colRef.document() else colRef.document(driver.id)
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            require(driver.name.isNotBlank()) { "Driver name is required." }
            require(driver.phone.trim().length >= 5) { "Valid phone number is required." }
            if (driver.id.isBlank()) {
                docRef.set(driver.toCreateMap()).await()
            } else {
                docRef.update(driver.toUpdateMap()).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteDriver(adminUid: String, driverId: String): Result<Unit> {
        val docRef = workspaceRef(adminUid).collection("drivers").document(driverId)
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveDriverAttendance(adminUid: String, attendance: DriverAttendance): Result<Unit> {
        val docId = "${attendance.attendanceDate}_${attendance.driverId}".replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val docRef = workspaceRef(adminUid).collection("driverAttendance").document(docId)
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(attendance.toUpdateMap()).await()
            } else {
                docRef.set(attendance.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Parties ---

    suspend fun saveParty(adminUid: String, party: Party): Result<String> {
        val colRef = workspaceRef(adminUid).collection("parties")
        val docRef = if (party.id.isBlank()) colRef.document() else colRef.document(party.id)
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            require(party.name.isNotBlank()) { "Party name is required." }
            if (party.id.isBlank()) {
                docRef.set(party.toCreateMap()).await()
            } else {
                docRef.update(party.toUpdateMap()).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteParty(adminUid: String, partyId: String): Result<Unit> {
        val docRef = workspaceRef(adminUid).collection("parties").document(partyId)
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Bookings & Sanitized Driver Trip Dispatch ---

    suspend fun saveBooking(adminUid: String, booking: Booking): Result<String> {
        val colRef = workspaceRef(adminUid).collection("bookings")
        val docRef = if (booking.id.isBlank()) colRef.document() else colRef.document(booking.id)
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            require(booking.partyName.isNotBlank()) { "Party / customer name is required." }
            require(booking.pickupLocation.isNotBlank()) { "Pickup location is required." }
            require(booking.dropLocation.isNotBlank()) { "Drop location is required." }

            if (booking.id.isBlank()) {
                docRef.set(booking.toCreateMap()).await()
            } else {
                docRef.update(booking.toUpdateMap()).await()
            }

            if (booking.driverName.isNotBlank() && booking.dispatchedTripId.isNotBlank()) {
                syncDriverTripFromBooking(adminUid, booking.copy(id = docRef.id))
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun dispatchBookingToDriver(adminUid: String, booking: Booking): Result<String> {
        val tripId = booking.dispatchedTripId.ifBlank { booking.id }
        val tripRef = db.collection("driverTrips").document(tripId)
        val bookingRef = workspaceRef(adminUid).collection("bookings").document(booking.id)
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            require(booking.id.isNotBlank()) { "Booking must be saved first." }
            require(booking.driverName.isNotBlank()) { "Assign a driver before sharing." }

            val normalizedDriverPhone = IndianCurrencyAndWords.normalizePhoneE164(booking.driverPhone)
                .ifBlank { booking.driverPhone.trim() }
            val trip = DriverTrip(
                id = tripId,
                adminUid = adminUid,
                bookingId = booking.id,
                companyId = booking.companyId,
                companyName = booking.companyEnum().displayName,
                driverId = booking.driverId,
                driverName = booking.driverName,
                driverPhone = normalizedDriverPhone,
                driverEmail = booking.driverEmail.trim().lowercase(),
                driverUid = "",
                tripDate = booking.bookingDate,
                tripTime = booking.bookingTime,
                pickupLocation = booking.pickupLocation,
                dropLocation = booking.dropLocation,
                partyName = booking.partyName,
                partyPhone = booking.partyPhone,
                vehicleNumber = booking.vehicleNumber,
                vehicleCategory = booking.vehicleCategory,
                materialType = booking.materialType,
                eWayBillNumber = booking.eWayBillNumber,
                challanNumber = booking.challanNumber,
                tripType = booking.tripType,
                labourIncluded = booking.labourIncluded,
                labourCount = booking.labourCount,
                feraCount = booking.feraCount,
                status = booking.status
            )

            val existingTrip = tripRef.get().await()
            if (existingTrip.exists()) {
                tripRef.update(trip.toAdminUpdateMap()).await()
            } else {
                tripRef.set(trip.toCreateMap()).await()
            }

            if (booking.dispatchedTripId != tripId) {
                bookingRef.update(
                    mapOf(
                        "dispatchedTripId" to tripId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(tripId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, tripRef.path)
            Result.failure(e)
        }
    }

    private suspend fun syncDriverTripFromBooking(adminUid: String, booking: Booking) {
        val tripId = booking.dispatchedTripId.ifBlank { return }
        val tripRef = db.collection("driverTrips").document(tripId)
        val snap = tripRef.get().await()
        if (!snap.exists()) return
        val normalizedDriverPhone = IndianCurrencyAndWords.normalizePhoneE164(booking.driverPhone)
            .ifBlank { booking.driverPhone.trim() }
        val trip = DriverTrip(
            id = tripId,
            adminUid = adminUid,
            bookingId = booking.id,
            companyId = booking.companyId,
            companyName = booking.companyEnum().displayName,
            driverId = booking.driverId,
            driverName = booking.driverName,
            driverPhone = normalizedDriverPhone,
            driverEmail = booking.driverEmail.trim().lowercase(),
            driverUid = snap.getString("driverUid") ?: "",
            tripDate = booking.bookingDate,
            tripTime = booking.bookingTime,
            pickupLocation = booking.pickupLocation,
            dropLocation = booking.dropLocation,
            partyName = booking.partyName,
            partyPhone = booking.partyPhone,
            vehicleNumber = booking.vehicleNumber,
            vehicleCategory = booking.vehicleCategory,
            materialType = booking.materialType,
            eWayBillNumber = booking.eWayBillNumber,
            challanNumber = booking.challanNumber,
            tripType = booking.tripType,
            labourIncluded = booking.labourIncluded,
            labourCount = booking.labourCount,
            feraCount = booking.feraCount,
            status = booking.status
        )
        tripRef.update(trip.toAdminUpdateMap()).await()
    }

    suspend fun updateBookingStatusByAdmin(adminUid: String, booking: Booking, newStatus: TripStatus): Result<Unit> {
        val bookingRef = workspaceRef(adminUid).collection("bookings").document(booking.id)
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            bookingRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (booking.dispatchedTripId.isNotBlank()) {
                val tripRef = db.collection("driverTrips").document(booking.dispatchedTripId)
                if (tripRef.get().await().exists()) {
                    tripRef.update(
                        mapOf(
                            "status" to newStatus.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bookingRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBooking(adminUid: String, booking: Booking): Result<Unit> {
        val bookingRef = workspaceRef(adminUid).collection("bookings").document(booking.id)
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            bookingRef.delete().await()
            if (booking.dispatchedTripId.isNotBlank()) {
                db.collection("driverTrips").document(booking.dispatchedTripId).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, bookingRef.path)
            Result.failure(e)
        }
    }

    // --- Driver Mode Restricted Update ---

    suspend fun updateDriverTripStatus(trip: DriverTrip, nextStatus: TripStatus): Result<Unit> {
        val tripRef = db.collection("driverTrips").document(trip.id)
        return try {
            val uid = requireUserId()
            require(trip.id.isNotBlank()) { "Trip ID is required." }
            val claimedUid = if (trip.driverUid.isBlank()) uid else trip.driverUid
            tripRef.update(
                mapOf(
                    "status" to nextStatus.name,
                    "driverUid" to claimedUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, tripRef.path)
            Result.failure(e)
        }
    }

    // --- POD / Challan / Expense Photo Attachments (Offline-First) ---

    suspend fun saveTripAttachment(attachment: TripAttachment): Result<String> {
        val docRef = db.collection("tripAttachments").document()
        return try {
            val uid = requireUserId()
            require(attachment.imageBase64.isNotBlank()) { "Photo data cannot be empty." }
            val enriched = attachment.copy(uploadedByUid = uid)
            docRef.set(enriched.toCreateMap()).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteTripAttachment(attachmentId: String): Result<Unit> {
        val docRef = db.collection("tripAttachments").document(attachmentId)
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Invoices & Payments ---

    suspend fun saveInvoice(
        adminUid: String,
        invoice: Invoice,
        linkedBookingIds: List<String>,
        incrementCompanyCounterIfNew: Boolean
    ): Result<String> {
        val colRef = workspaceRef(adminUid).collection("invoices")
        val docRef = if (invoice.id.isBlank()) colRef.document() else colRef.document(invoice.id)
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            require(invoice.partyName.isNotBlank()) { "Party name is required." }

            if (invoice.id.isBlank()) {
                docRef.set(invoice.toCreateMap()).await()
                if (incrementCompanyCounterIfNew) {
                    val cfgRef = workspaceRef(adminUid).collection("companyConfigs").document(invoice.companyId)
                    if (cfgRef.get().await().exists()) {
                        cfgRef.update(
                            mapOf(
                                "nextInvoiceNumber" to (invoice.invoiceNumber + 1L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            } else {
                docRef.update(invoice.toUpdateMap()).await()
            }

            linkedBookingIds.filter { it.isNotBlank() }.forEach { bookingId ->
                workspaceRef(adminUid).collection("bookings").document(bookingId)
                    .update(
                        mapOf(
                            "invoiceId" to docRef.id,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteInvoice(adminUid: String, invoiceId: String): Result<Unit> {
        val docRef = workspaceRef(adminUid).collection("invoices").document(invoiceId)
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordPayment(
        adminUid: String,
        payment: Payment,
        matchingInvoice: Invoice?
    ): Result<String> {
        val payRef = workspaceRef(adminUid).collection("payments").document()
        return try {
            val uid = requireUserId()
            check(uid == adminUid)
            require(payment.amountPaise > 0L) { "Amount must be greater than zero." }
            payRef.set(payment.toCreateMap()).await()

            if (matchingInvoice != null && matchingInvoice.id.isNotBlank()) {
                val newPaid = (matchingInvoice.paidPaise + payment.amountPaise).coerceAtMost(matchingInvoice.totalPaise)
                val newStatus = when {
                    newPaid >= matchingInvoice.totalPaise -> InvoiceStatus.PAID
                    newPaid > 0L -> InvoiceStatus.PARTIAL
                    else -> InvoiceStatus.UNPAID
                }
                workspaceRef(adminUid).collection("invoices").document(matchingInvoice.id)
                    .update(
                        mapOf(
                            "paidPaise" to newPaid,
                            "status" to newStatus.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(payRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, payRef.path)
            Result.failure(e)
        }
    }
}
