package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.DEFAULT_VEHICLE_CATEGORIES
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "heena_roadline_prefs")

data class BookingDraft(
    val companyId: String = "HEENA_ROADWAYS",
    val bookingDate: String = "",
    val bookingTime: String = "",
    val partyId: String = "",
    val partyName: String = "",
    val partyPhone: String = "",
    val pickupLocation: String = "",
    val dropLocation: String = "",
    val materialType: String = "",
    val labourIncluded: Boolean = false,
    val labourCount: String = "2",
    val labourChargeRs: String = "",
    val vehicleId: String = "",
    val vehicleNumber: String = "",
    val vehicleCategory: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val driverEmail: String = "",
    val feraCount: String = "1",
    val fareRs: String = "",
    val farePs: String = "00",
    val tollPermitRs: String = "",
    val eWayBillNumber: String = "",
    val challanNumber: String = "",
    val gstPercent: String = "0",
    val tripType: String = "TRANSPORT",
    val notes: String = ""
)

data class PartyDraft(
    val name: String = "",
    val businessArea: String = "",
    val address: String = "",
    val phone: String = "",
    val gstNumber: String = "",
    val notes: String = ""
)

data class PaymentDraft(
    val partyId: String = "",
    val partyName: String = "",
    val invoiceId: String = "",
    val companyId: String = "HEENA_ROADWAYS",
    val amountRs: String = "",
    val paymentDate: String = "",
    val mode: String = "CASH",
    val referenceNote: String = ""
)

data class InvoiceDraftRow(
    val particulars: String = "",
    val fera: String = "1",
    val date: String = "",
    val amountRs: String = "",
    val amountPs: String = "00",
    val bookingId: String = ""
)

data class InvoiceDraft(
    val companyId: String = "HEENA_ROADWAYS",
    val invoiceNumber: String = "",
    val invoiceDate: String = "",
    val partyId: String = "",
    val partyName: String = "",
    val partyAddress: String = "",
    val partyPhone: String = "",
    val partyGstin: String = "",
    val showTaxAndCompliance: Boolean = false,
    val eWayBillSummary: String = "",
    val challanSummary: String = "",
    val tollPermitRs: String = "",
    val gstPercent: String = "0",
    val rows: List<InvoiceDraftRow> = listOf(InvoiceDraftRow())
)

class DraftPreferences(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val ACTIVE_COMPANY = stringPreferencesKey("active_company_filter")
        val VEHICLE_CATEGORIES = stringPreferencesKey("vehicle_categories_json")
        val BOOKING_DRAFT = stringPreferencesKey("booking_draft_json")
        val PARTY_DRAFT = stringPreferencesKey("party_draft_json")
        val PAYMENT_DRAFT = stringPreferencesKey("payment_draft_json")
        val INVOICE_DRAFT = stringPreferencesKey("invoice_draft_json")
        val ADMIN_PIN_HASH = stringPreferencesKey("admin_pin_sha256")
    }

    companion object {
        private const val PIN_SALT = "hrg_admin_pin_v1:"
        private const val DEFAULT_ADMIN_PIN_HASH =
            "5371de5b1d406bf5978a331510cd346ff1fa73461a8f481eff77bd06a72de9af"

        private fun hashPin(pin: String): String {
            val bytes = MessageDigest.getInstance("SHA-256")
                .digest((PIN_SALT + pin.trim()).toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE])
    }

    val activeCompanyFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_COMPANY] ?: "ALL"
    }

    val vehicleCategoriesFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.VEHICLE_CATEGORIES]
        if (raw.isNullOrBlank()) {
            DEFAULT_VEHICLE_CATEGORIES
        } else {
            try {
                val arr = JSONArray(raw)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i).trim()
                        if (v.isNotEmpty()) add(v)
                    }
                }
                list.ifEmpty { DEFAULT_VEHICLE_CATEGORIES }
            } catch (_: Exception) {
                DEFAULT_VEHICLE_CATEGORIES
            }
        }
    }

    val bookingDraftFlow: Flow<BookingDraft> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.BOOKING_DRAFT] ?: return@map BookingDraft()
        try {
            val j = JSONObject(raw)
            BookingDraft(
                companyId = j.optString("companyId", "HEENA_ROADWAYS"),
                bookingDate = j.optString("bookingDate", ""),
                bookingTime = j.optString("bookingTime", ""),
                partyId = j.optString("partyId", ""),
                partyName = j.optString("partyName", ""),
                partyPhone = j.optString("partyPhone", ""),
                pickupLocation = j.optString("pickupLocation", ""),
                dropLocation = j.optString("dropLocation", ""),
                materialType = j.optString("materialType", ""),
                labourIncluded = j.optBoolean("labourIncluded", false),
                labourCount = j.optString("labourCount", "2"),
                labourChargeRs = j.optString("labourChargeRs", ""),
                vehicleId = j.optString("vehicleId", ""),
                vehicleNumber = j.optString("vehicleNumber", ""),
                vehicleCategory = j.optString("vehicleCategory", ""),
                driverId = j.optString("driverId", ""),
                driverName = j.optString("driverName", ""),
                driverPhone = j.optString("driverPhone", ""),
                driverEmail = j.optString("driverEmail", ""),
                feraCount = j.optString("feraCount", "1"),
                fareRs = j.optString("fareRs", ""),
                farePs = j.optString("farePs", "00"),
                tollPermitRs = j.optString("tollPermitRs", ""),
                eWayBillNumber = j.optString("eWayBillNumber", ""),
                challanNumber = j.optString("challanNumber", ""),
                gstPercent = j.optString("gstPercent", "0"),
                tripType = j.optString("tripType", "TRANSPORT"),
                notes = j.optString("notes", "")
            )
        } catch (_: Exception) {
            BookingDraft()
        }
    }

    val partyDraftFlow: Flow<PartyDraft> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.PARTY_DRAFT] ?: return@map PartyDraft()
        try {
            val j = JSONObject(raw)
            PartyDraft(
                name = j.optString("name", ""),
                businessArea = j.optString("businessArea", ""),
                address = j.optString("address", ""),
                phone = j.optString("phone", ""),
                gstNumber = j.optString("gstNumber", ""),
                notes = j.optString("notes", "")
            )
        } catch (_: Exception) {
            PartyDraft()
        }
    }

    val paymentDraftFlow: Flow<PaymentDraft> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.PAYMENT_DRAFT] ?: return@map PaymentDraft()
        try {
            val j = JSONObject(raw)
            PaymentDraft(
                partyId = j.optString("partyId", ""),
                partyName = j.optString("partyName", ""),
                invoiceId = j.optString("invoiceId", ""),
                companyId = j.optString("companyId", "HEENA_ROADWAYS"),
                amountRs = j.optString("amountRs", ""),
                paymentDate = j.optString("paymentDate", ""),
                mode = j.optString("mode", "CASH"),
                referenceNote = j.optString("referenceNote", "")
            )
        } catch (_: Exception) {
            PaymentDraft()
        }
    }

    val invoiceDraftFlow: Flow<InvoiceDraft> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.INVOICE_DRAFT] ?: return@map InvoiceDraft()
        try {
            val j = JSONObject(raw)
            val rowsArr = j.optJSONArray("rows") ?: JSONArray()
            val rows = buildList {
                for (i in 0 until rowsArr.length()) {
                    val r = rowsArr.optJSONObject(i) ?: continue
                    add(
                        InvoiceDraftRow(
                            particulars = r.optString("particulars", ""),
                            fera = r.optString("fera", "1"),
                            date = r.optString("date", ""),
                            amountRs = r.optString("amountRs", ""),
                            amountPs = r.optString("amountPs", "00"),
                            bookingId = r.optString("bookingId", "")
                        )
                    )
                }
            }.ifEmpty { listOf(InvoiceDraftRow()) }
            InvoiceDraft(
                companyId = j.optString("companyId", "HEENA_ROADWAYS"),
                invoiceNumber = j.optString("invoiceNumber", ""),
                invoiceDate = j.optString("invoiceDate", ""),
                partyId = j.optString("partyId", ""),
                partyName = j.optString("partyName", ""),
                partyAddress = j.optString("partyAddress", ""),
                partyPhone = j.optString("partyPhone", ""),
                partyGstin = j.optString("partyGstin", ""),
                showTaxAndCompliance = j.optBoolean("showTaxAndCompliance", false),
                eWayBillSummary = j.optString("eWayBillSummary", ""),
                challanSummary = j.optString("challanSummary", ""),
                tollPermitRs = j.optString("tollPermitRs", ""),
                gstPercent = j.optString("gstPercent", "0"),
                rows = rows
            )
        } catch (_: Exception) {
            InvoiceDraft()
        }
    }

    suspend fun verifyAdminPin(pin: String): Boolean {
        val clean = pin.trim()
        if (clean.length != 4 || !clean.all { it.isDigit() }) return false
        val storedHex = context.dataStore.data.map { prefs ->
            prefs[Keys.ADMIN_PIN_HASH] ?: DEFAULT_ADMIN_PIN_HASH
        }.first()
        val candidateHex = hashPin(clean)
        return MessageDigest.isEqual(
            storedHex.toByteArray(Charsets.UTF_8),
            candidateHex.toByteArray(Charsets.UTF_8)
        )
    }

    suspend fun updateAdminPin(currentPin: String, newPin: String): Result<Unit> {
        val cleanNew = newPin.trim()
        if (cleanNew.length != 4 || !cleanNew.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("PIN must be exactly 4 digits."))
        }
        if (!verifyAdminPin(currentPin)) {
            return Result.failure(IllegalArgumentException("Current PIN is incorrect."))
        }
        context.dataStore.edit { it[Keys.ADMIN_PIN_HASH] = hashPin(cleanNew) }
        return Result.success(Unit)
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setActiveCompany(companyFilter: String) {
        context.dataStore.edit { it[Keys.ACTIVE_COMPANY] = companyFilter }
    }

    suspend fun saveVehicleCategories(categories: List<String>) {
        val arr = JSONArray()
        categories.forEach { arr.put(it) }
        context.dataStore.edit { it[Keys.VEHICLE_CATEGORIES] = arr.toString() }
    }

    suspend fun saveBookingDraft(draft: BookingDraft) {
        val j = JSONObject().apply {
            put("companyId", draft.companyId)
            put("bookingDate", draft.bookingDate)
            put("bookingTime", draft.bookingTime)
            put("partyId", draft.partyId)
            put("partyName", draft.partyName)
            put("partyPhone", draft.partyPhone)
            put("pickupLocation", draft.pickupLocation)
            put("dropLocation", draft.dropLocation)
            put("materialType", draft.materialType)
            put("labourIncluded", draft.labourIncluded)
            put("labourCount", draft.labourCount)
            put("labourChargeRs", draft.labourChargeRs)
            put("vehicleId", draft.vehicleId)
            put("vehicleNumber", draft.vehicleNumber)
            put("vehicleCategory", draft.vehicleCategory)
            put("driverId", draft.driverId)
            put("driverName", draft.driverName)
            put("driverPhone", draft.driverPhone)
            put("driverEmail", draft.driverEmail)
            put("feraCount", draft.feraCount)
            put("fareRs", draft.fareRs)
            put("farePs", draft.farePs)
            put("tollPermitRs", draft.tollPermitRs)
            put("eWayBillNumber", draft.eWayBillNumber)
            put("challanNumber", draft.challanNumber)
            put("gstPercent", draft.gstPercent)
            put("tripType", draft.tripType)
            put("notes", draft.notes)
        }
        context.dataStore.edit { it[Keys.BOOKING_DRAFT] = j.toString() }
    }

    suspend fun clearBookingDraft() {
        context.dataStore.edit { it.remove(Keys.BOOKING_DRAFT) }
    }

    suspend fun savePartyDraft(draft: PartyDraft) {
        val j = JSONObject().apply {
            put("name", draft.name)
            put("businessArea", draft.businessArea)
            put("address", draft.address)
            put("phone", draft.phone)
            put("gstNumber", draft.gstNumber)
            put("notes", draft.notes)
        }
        context.dataStore.edit { it[Keys.PARTY_DRAFT] = j.toString() }
    }

    suspend fun clearPartyDraft() {
        context.dataStore.edit { it.remove(Keys.PARTY_DRAFT) }
    }

    suspend fun savePaymentDraft(draft: PaymentDraft) {
        val j = JSONObject().apply {
            put("partyId", draft.partyId)
            put("partyName", draft.partyName)
            put("invoiceId", draft.invoiceId)
            put("companyId", draft.companyId)
            put("amountRs", draft.amountRs)
            put("paymentDate", draft.paymentDate)
            put("mode", draft.mode)
            put("referenceNote", draft.referenceNote)
        }
        context.dataStore.edit { it[Keys.PAYMENT_DRAFT] = j.toString() }
    }

    suspend fun clearPaymentDraft() {
        context.dataStore.edit { it.remove(Keys.PAYMENT_DRAFT) }
    }

    suspend fun saveInvoiceDraft(draft: InvoiceDraft) {
        val rowsArr = JSONArray()
        draft.rows.forEach { row ->
            rowsArr.put(
                JSONObject().apply {
                    put("particulars", row.particulars)
                    put("fera", row.fera)
                    put("date", row.date)
                    put("amountRs", row.amountRs)
                    put("amountPs", row.amountPs)
                    put("bookingId", row.bookingId)
                }
            )
        }
        val j = JSONObject().apply {
            put("companyId", draft.companyId)
            put("invoiceNumber", draft.invoiceNumber)
            put("invoiceDate", draft.invoiceDate)
            put("partyId", draft.partyId)
            put("partyName", draft.partyName)
            put("partyAddress", draft.partyAddress)
            put("partyPhone", draft.partyPhone)
            put("partyGstin", draft.partyGstin)
            put("showTaxAndCompliance", draft.showTaxAndCompliance)
            put("eWayBillSummary", draft.eWayBillSummary)
            put("challanSummary", draft.challanSummary)
            put("tollPermitRs", draft.tollPermitRs)
            put("gstPercent", draft.gstPercent)
            put("rows", rowsArr)
        }
        context.dataStore.edit { it[Keys.INVOICE_DRAFT] = j.toString() }
    }

    suspend fun clearInvoiceDraft() {
        context.dataStore.edit { it.remove(Keys.INVOICE_DRAFT) }
    }
}
