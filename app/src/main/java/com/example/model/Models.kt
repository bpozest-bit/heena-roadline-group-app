package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CompanyId(
    val shortLabel: String,
    val displayName: String,
    val defaultTitle: String,
    val invoiceLabel: String,
    val topBannerText: String,
    val defaultAddress: String,
    val defaultPhoneLine: String,
    val defaultSignature: String
) {
    HEENA_ROADWAYS(
        shortLabel = "Heena",
        displayName = "Heena Roadways",
        defaultTitle = "HEENA ROADWAYS",
        invoiceLabel = "INVOICE",
        topBannerText = "|| Shree Ganeshay Namah ||",
        defaultAddress = "Makan No. 361, Block 12, Vibhag 1A, Krishnadham Awash Society, Vejalpur, Ahmedabad.",
        defaultPhoneLine = "Mo. 93281 95924, 93160 53569",
        defaultSignature = "For, HEENA ROADWAYS"
    ),
    MAMTA_PATIDAR(
        shortLabel = "Mamta",
        displayName = "Mamta Patidar",
        defaultTitle = "MAMTA PATIDAR",
        invoiceLabel = "invoice",
        topBannerText = "|| Shree Ganeshay Namah ||",
        defaultAddress = "Makan No. 361, Block 12, Vibhag 1A, Krishnadham Awash Society, Vejalpur, Ahmedabad.",
        defaultPhoneLine = "M. +91 9328195924, 9512595924",
        defaultSignature = "For, MAMTA PATIDAR"
    ),
    AMAR_TRAVEL(
        shortLabel = "Amar Travel",
        displayName = "Amar Travel & Tour Services",
        defaultTitle = "AMAR TRAVEL & TOUR SERVICES",
        invoiceLabel = "INVOICE",
        topBannerText = "|| Shree Ganeshay Namah ||",
        defaultAddress = "Makan No. 361, Block 12, Vibhag 1A, Krishnadham Awash Society, Vejalpur, Ahmedabad.",
        defaultPhoneLine = "Mo. 93281 95924",
        defaultSignature = "For, AMAR TRAVEL & TOUR SERVICES"
    );

    companion object {
        fun fromRaw(raw: String?): CompanyId =
            entries.firstOrNull { it.name == raw } ?: HEENA_ROADWAYS
    }
}

enum class TripStatus {
    PENDING,
    STARTED,
    COMPLETED;

    companion object {
        fun fromRaw(raw: String?): TripStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class TripType {
    TRANSPORT,
    LOCAL,
    OUTSTATION;

    companion object {
        fun fromRaw(raw: String?): TripType =
            entries.firstOrNull { it.name == raw } ?: TRANSPORT
    }
}

enum class VehicleStatus {
    ACTIVE,
    MAINTENANCE;

    companion object {
        fun fromRaw(raw: String?): VehicleStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class AttendanceStatus {
    PRESENT,
    HALF_DAY,
    LEAVE,
    ON_TRIP;

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

enum class AttachmentCategory {
    POD,
    CHALLAN,
    TOLL,
    FUEL,
    PARKING;

    companion object {
        fun fromRaw(raw: String?): AttachmentCategory =
            entries.firstOrNull { it.name == raw } ?: POD
    }
}

enum class InvoiceStatus {
    UNPAID,
    PARTIAL,
    PAID;

    companion object {
        fun fromRaw(raw: String?): InvoiceStatus =
            entries.firstOrNull { it.name == raw } ?: UNPAID
    }
}

enum class PaymentMode {
    CASH,
    UPI,
    BANK_TRANSFER,
    CHEQUE;

    companion object {
        fun fromRaw(raw: String?): PaymentMode =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class AppLanguage(val code: String, val nativeLabel: String) {
    EN("en", "EN"),
    HI("hi", "हिंदी"),
    GU("gu", "ગુજરાતી");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

enum class SyncIndicatorState {
    SAVED,
    SYNCING,
    OFFLINE_QUEUED
}

enum class UserRole {
    UNDECIDED,
    ADMIN,
    DRIVER
}

val DEFAULT_VEHICLE_CATEGORIES = listOf(
    "3-Wheeler",
    "4-Wheeler (Tempo / Pickup)",
    "Big Eicher 6-Wheeler",
    "Big Eicher 8-Wheeler",
    "Taxi / Car (Amar Travel)"
)

@Keep
@IgnoreExtraProperties
data class Workspace(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminName: String = "",
    val adminEmail: String = "",
    val businessGroupName: String = "Heena Roadline Group",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompanyConfig(
    @DocumentId val id: String = "",
    val companyId: String = CompanyId.HEENA_ROADWAYS.name,
    val title: String = "",
    val invoiceLabel: String = "INVOICE",
    val topBannerText: String = "|| Shree Ganeshay Namah ||",
    val address: String = "",
    val phoneLine: String = "",
    val signatureName: String = "",
    val gstin: String = "",
    val nextInvoiceNumber: Long = 1L,
    val bankName: String = "",
    val accountHolder: String = "",
    val accountNumber: String = "",
    val ifscCode: String = "",
    val branchName: String = "",
    val upiId: String = "",
    val upiQrBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun companyEnum(): CompanyId = CompanyId.fromRaw(companyId)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "companyId" to companyId,
        "title" to title.ifBlank { companyEnum().defaultTitle },
        "invoiceLabel" to invoiceLabel.ifBlank { companyEnum().invoiceLabel },
        "topBannerText" to topBannerText.ifBlank { companyEnum().topBannerText },
        "address" to address.ifBlank { companyEnum().defaultAddress },
        "phoneLine" to phoneLine.ifBlank { companyEnum().defaultPhoneLine },
        "signatureName" to signatureName.ifBlank { companyEnum().defaultSignature },
        "gstin" to gstin.trim().uppercase(),
        "nextInvoiceNumber" to nextInvoiceNumber.coerceAtLeast(1L),
        "bankName" to bankName,
        "accountHolder" to accountHolder,
        "accountNumber" to accountNumber,
        "ifscCode" to ifscCode,
        "branchName" to branchName,
        "upiId" to upiId,
        "upiQrBase64" to upiQrBase64,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "title" to title.ifBlank { companyEnum().defaultTitle },
        "invoiceLabel" to invoiceLabel.ifBlank { companyEnum().invoiceLabel },
        "topBannerText" to topBannerText.ifBlank { companyEnum().topBannerText },
        "address" to address.ifBlank { companyEnum().defaultAddress },
        "phoneLine" to phoneLine.ifBlank { companyEnum().defaultPhoneLine },
        "signatureName" to signatureName.ifBlank { companyEnum().defaultSignature },
        "gstin" to gstin.trim().uppercase(),
        "nextInvoiceNumber" to nextInvoiceNumber.coerceAtLeast(1L),
        "bankName" to bankName,
        "accountHolder" to accountHolder,
        "accountNumber" to accountNumber,
        "ifscCode" to ifscCode,
        "branchName" to branchName,
        "upiId" to upiId,
        "upiQrBase64" to upiQrBase64,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        fun defaultFor(company: CompanyId): CompanyConfig = CompanyConfig(
            id = company.name,
            companyId = company.name,
            title = company.defaultTitle,
            invoiceLabel = company.invoiceLabel,
            topBannerText = company.topBannerText,
            address = company.defaultAddress,
            phoneLine = company.defaultPhoneLine,
            signatureName = company.defaultSignature,
            nextInvoiceNumber = 1L
        )
    }
}

@Keep
@IgnoreExtraProperties
data class Vehicle(
    @DocumentId val id: String = "",
    val vehicleNumber: String = "",
    val category: String = "",
    val companyId: String = CompanyId.HEENA_ROADWAYS.name,
    val defaultDriverId: String = "",
    val defaultDriverName: String = "",
    val status: String = VehicleStatus.ACTIVE.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun companyEnum(): CompanyId = CompanyId.fromRaw(companyId)
    fun statusEnum(): VehicleStatus = VehicleStatus.fromRaw(status)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "vehicleNumber" to vehicleNumber.trim().uppercase(),
        "category" to category.trim(),
        "companyId" to companyEnum().name,
        "defaultDriverId" to defaultDriverId,
        "defaultDriverName" to defaultDriverName.trim(),
        "status" to statusEnum().name,
        "notes" to notes.trim(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "vehicleNumber" to vehicleNumber.trim().uppercase(),
        "category" to category.trim(),
        "companyId" to companyEnum().name,
        "defaultDriverId" to defaultDriverId,
        "defaultDriverName" to defaultDriverName.trim(),
        "status" to statusEnum().name,
        "notes" to notes.trim(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Driver(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val companyId: String = CompanyId.HEENA_ROADWAYS.name,
    val defaultVehicleId: String = "",
    val defaultVehicleNumber: String = "",
    val dailyWagePaise: Long = 0L,
    val perTripCommissionPaise: Long = 0L,
    val active: Boolean = true,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun companyEnum(): CompanyId = CompanyId.fromRaw(companyId)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "name" to name.trim(),
        "phone" to phone.trim(),
        "email" to email.trim().lowercase(),
        "companyId" to companyEnum().name,
        "defaultVehicleId" to defaultVehicleId,
        "defaultVehicleNumber" to defaultVehicleNumber.trim().uppercase(),
        "dailyWagePaise" to dailyWagePaise.coerceAtLeast(0L),
        "perTripCommissionPaise" to perTripCommissionPaise.coerceAtLeast(0L),
        "active" to active,
        "notes" to notes.trim(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim(),
        "phone" to phone.trim(),
        "email" to email.trim().lowercase(),
        "companyId" to companyEnum().name,
        "defaultVehicleId" to defaultVehicleId,
        "defaultVehicleNumber" to defaultVehicleNumber.trim().uppercase(),
        "dailyWagePaise" to dailyWagePaise.coerceAtLeast(0L),
        "perTripCommissionPaise" to perTripCommissionPaise.coerceAtLeast(0L),
        "active" to active,
        "notes" to notes.trim(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class DriverAttendance(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val companyId: String = CompanyId.HEENA_ROADWAYS.name,
    val attendanceDate: String = "",
    val status: String = AttendanceStatus.PRESENT.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): AttendanceStatus = AttendanceStatus.fromRaw(status)
    fun companyEnum(): CompanyId = CompanyId.fromRaw(companyId)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "driverId" to driverId,
        "driverName" to driverName.trim(),
        "companyId" to companyEnum().name,
        "attendanceDate" to attendanceDate.trim(),
        "status" to statusEnum().name,
        "notes" to notes.trim(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "driverName" to driverName.trim(),
        "companyId" to companyEnum().name,
        "status" to statusEnum().name,
        "notes" to notes.trim(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Party(
    @DocumentId val id: String = "",
    val name: String = "",
    val businessArea: String = "",
    val address: String = "",
    val phone: String = "",
    val gstNumber: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "name" to name.trim(),
        "businessArea" to businessArea.trim(),
        "address" to address.trim(),
        "phone" to phone.trim(),
        "gstNumber" to gstNumber.trim().uppercase(),
        "notes" to notes.trim(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim(),
        "businessArea" to businessArea.trim(),
        "address" to address.trim(),
        "phone" to phone.trim(),
        "gstNumber" to gstNumber.trim().uppercase(),
        "notes" to notes.trim(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val companyId: String = CompanyId.HEENA_ROADWAYS.name,
    val bookingDate: String = "",
    val bookingTime: String = "",
    val partyId: String = "",
    val partyName: String = "",
    val partyPhone: String = "",
    val pickupLocation: String = "",
    val dropLocation: String = "",
    val materialType: String = "",
    val labourIncluded: Boolean = false,
    val labourCount: Long = 0L,
    val labourChargePaise: Long = 0L,
    val vehicleId: String = "",
    val vehicleNumber: String = "",
    val vehicleCategory: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val driverEmail: String = "",
    val feraCount: Long = 1L,
    val farePaise: Long = 0L,
    val tollPermitPaise: Long = 0L,
    val eWayBillNumber: String = "",
    val challanNumber: String = "",
    val gstPercent: Long = 0L,
    val tripType: String = TripType.TRANSPORT.name,
    val status: String = TripStatus.PENDING.name,
    val invoiceId: String = "",
    val dispatchedTripId: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun companyEnum(): CompanyId = CompanyId.fromRaw(companyId)
    fun statusEnum(): TripStatus = TripStatus.fromRaw(status)
    fun tripTypeEnum(): TripType = TripType.fromRaw(tripType)
    val baseAndTollPaise: Long
        get() = farePaise + (if (labourIncluded) labourChargePaise else 0L) + tollPermitPaise
    val gstAmountPaise: Long
        get() = if (gstPercent > 0L) (baseAndTollPaise * gstPercent) / 100L else 0L
    val totalAmountPaise: Long
        get() = baseAndTollPaise + gstAmountPaise

    fun toCreateMap(): Map<String, Any> = mapOf(
        "companyId" to companyEnum().name,
        "bookingDate" to bookingDate.trim(),
        "bookingTime" to bookingTime.trim(),
        "partyId" to partyId,
        "partyName" to partyName.trim(),
        "partyPhone" to partyPhone.trim(),
        "pickupLocation" to pickupLocation.trim(),
        "dropLocation" to dropLocation.trim(),
        "materialType" to materialType.trim(),
        "labourIncluded" to labourIncluded,
        "labourCount" to (if (labourIncluded) labourCount.coerceAtLeast(0L) else 0L),
        "labourChargePaise" to (if (labourIncluded) labourChargePaise.coerceAtLeast(0L) else 0L),
        "vehicleId" to vehicleId,
        "vehicleNumber" to vehicleNumber.trim().uppercase(),
        "vehicleCategory" to vehicleCategory.trim(),
        "driverId" to driverId,
        "driverName" to driverName.trim(),
        "driverPhone" to driverPhone.trim(),
        "driverEmail" to driverEmail.trim().lowercase(),
        "feraCount" to feraCount.coerceAtLeast(1L),
        "farePaise" to farePaise.coerceAtLeast(0L),
        "tollPermitPaise" to tollPermitPaise.coerceAtLeast(0L),
        "eWayBillNumber" to eWayBillNumber.trim().uppercase(),
        "challanNumber" to challanNumber.trim().uppercase(),
        "gstPercent" to gstPercent.coerceIn(0L, 28L),
        "tripType" to tripTypeEnum().name,
        "status" to statusEnum().name,
        "invoiceId" to invoiceId,
        "dispatchedTripId" to dispatchedTripId,
        "notes" to notes.trim(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "companyId" to companyEnum().name,
        "bookingDate" to bookingDate.trim(),
        "bookingTime" to bookingTime.trim(),
        "partyId" to partyId,
        "partyName" to partyName.trim(),
        "partyPhone" to partyPhone.trim(),
        "pickupLocation" to pickupLocation.trim(),
        "dropLocation" to dropLocation.trim(),
        "materialType" to materialType.trim(),
        "labourIncluded" to labourIncluded,
        "labourCount" to (if (labourIncluded) labourCount.coerceAtLeast(0L) else 0L),
        "labourChargePaise" to (if (labourIncluded) labourChargePaise.coerceAtLeast(0L) else 0L),
        "vehicleId" to vehicleId,
        "vehicleNumber" to vehicleNumber.trim().uppercase(),
        "vehicleCategory" to vehicleCategory.trim(),
        "driverId" to driverId,
        "driverName" to driverName.trim(),
        "driverPhone" to driverPhone.trim(),
        "driverEmail" to driverEmail.trim().lowercase(),
        "feraCount" to feraCount.coerceAtLeast(1L),
        "farePaise" to farePaise.coerceAtLeast(0L),
        "tollPermitPaise" to tollPermitPaise.coerceAtLeast(0L),
        "eWayBillNumber" to eWayBillNumber.trim().uppercase(),
        "challanNumber" to challanNumber.trim().uppercase(),
        "gstPercent" to gstPercent.coerceIn(0L, 28L),
        "tripType" to tripTypeEnum().name,
        "status" to statusEnum().name,
        "invoiceId" to invoiceId,
        "dispatchedTripId" to dispatchedTripId,
        "notes" to notes.trim(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class InvoiceRow(
    val srNo: Long = 1L,
    val particulars: String = "",
    val fera: Long = 1L,
    val date: String = "",
    val amountPaise: Long = 0L,
    val bookingId: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "srNo" to srNo,
        "particulars" to particulars.trim(),
        "fera" to fera.coerceAtLeast(0L),
        "date" to date.trim(),
        "amountPaise" to amountPaise.coerceAtLeast(0L),
        "bookingId" to bookingId
    )
}

@Keep
@IgnoreExtraProperties
data class Invoice(
    @DocumentId val id: String = "",
    val invoiceNumber: Long = 1L,
    val invoiceNumberFormatted: String = "001",
    val companyId: String = CompanyId.HEENA_ROADWAYS.name,
    val companyTitle: String = "",
    val companyAddress: String = "",
    val companyPhone: String = "",
    val companySignature: String = "",
    val invoiceDate: String = "",
    val partyId: String = "",
    val partyName: String = "",
    val partyAddress: String = "",
    val partyPhone: String = "",
    val showTaxAndCompliance: Boolean = false,
    val gstin: String = "",
    val partyGstin: String = "",
    val eWayBillSummary: String = "",
    val challanSummary: String = "",
    val tollPermitPaise: Long = 0L,
    val gstPercent: Long = 0L,
    val gstAmountPaise: Long = 0L,
    val subtotalPaise: Long = 0L,
    val totalPaise: Long = 0L,
    val paidPaise: Long = 0L,
    val amountInWords: String = "",
    val status: String = InvoiceStatus.UNPAID.name,
    val rows: List<InvoiceRow> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun companyEnum(): CompanyId = CompanyId.fromRaw(companyId)
    fun statusEnum(): InvoiceStatus = InvoiceStatus.fromRaw(status)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "invoiceNumber" to invoiceNumber,
        "invoiceNumberFormatted" to invoiceNumberFormatted.trim(),
        "companyId" to companyEnum().name,
        "companyTitle" to companyTitle.trim(),
        "companyAddress" to companyAddress.trim(),
        "companyPhone" to companyPhone.trim(),
        "companySignature" to companySignature.trim(),
        "invoiceDate" to invoiceDate.trim(),
        "partyId" to partyId,
        "partyName" to partyName.trim(),
        "partyAddress" to partyAddress.trim(),
        "partyPhone" to partyPhone.trim(),
        "showTaxAndCompliance" to showTaxAndCompliance,
        "gstin" to gstin.trim().uppercase(),
        "partyGstin" to partyGstin.trim().uppercase(),
        "eWayBillSummary" to eWayBillSummary.trim(),
        "challanSummary" to challanSummary.trim(),
        "tollPermitPaise" to tollPermitPaise.coerceAtLeast(0L),
        "gstPercent" to gstPercent.coerceIn(0L, 28L),
        "gstAmountPaise" to gstAmountPaise.coerceAtLeast(0L),
        "subtotalPaise" to subtotalPaise.coerceAtLeast(0L),
        "totalPaise" to totalPaise.coerceAtLeast(0L),
        "paidPaise" to paidPaise.coerceAtLeast(0L),
        "amountInWords" to amountInWords.trim(),
        "status" to statusEnum().name,
        "rows" to rows.take(50).map { it.toMap() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "invoiceNumber" to invoiceNumber,
        "invoiceNumberFormatted" to invoiceNumberFormatted.trim(),
        "companyId" to companyEnum().name,
        "companyTitle" to companyTitle.trim(),
        "companyAddress" to companyAddress.trim(),
        "companyPhone" to companyPhone.trim(),
        "companySignature" to companySignature.trim(),
        "invoiceDate" to invoiceDate.trim(),
        "partyId" to partyId,
        "partyName" to partyName.trim(),
        "partyAddress" to partyAddress.trim(),
        "partyPhone" to partyPhone.trim(),
        "showTaxAndCompliance" to showTaxAndCompliance,
        "gstin" to gstin.trim().uppercase(),
        "partyGstin" to partyGstin.trim().uppercase(),
        "eWayBillSummary" to eWayBillSummary.trim(),
        "challanSummary" to challanSummary.trim(),
        "tollPermitPaise" to tollPermitPaise.coerceAtLeast(0L),
        "gstPercent" to gstPercent.coerceIn(0L, 28L),
        "gstAmountPaise" to gstAmountPaise.coerceAtLeast(0L),
        "subtotalPaise" to subtotalPaise.coerceAtLeast(0L),
        "totalPaise" to totalPaise.coerceAtLeast(0L),
        "paidPaise" to paidPaise.coerceAtLeast(0L),
        "amountInWords" to amountInWords.trim(),
        "status" to statusEnum().name,
        "rows" to rows.take(50).map { it.toMap() },
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val partyId: String = "",
    val partyName: String = "",
    val invoiceId: String = "",
    val companyId: String = CompanyId.HEENA_ROADWAYS.name,
    val amountPaise: Long = 0L,
    val paymentDate: String = "",
    val mode: String = PaymentMode.CASH.name,
    val referenceNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun companyEnum(): CompanyId = CompanyId.fromRaw(companyId)
    fun modeEnum(): PaymentMode = PaymentMode.fromRaw(mode)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "partyId" to partyId,
        "partyName" to partyName.trim(),
        "invoiceId" to invoiceId,
        "companyId" to companyEnum().name,
        "amountPaise" to amountPaise.coerceAtLeast(1L),
        "paymentDate" to paymentDate.trim(),
        "mode" to modeEnum().name,
        "referenceNote" to referenceNote.trim(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class DriverTrip(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val bookingId: String = "",
    val companyId: String = CompanyId.HEENA_ROADWAYS.name,
    val companyName: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val driverEmail: String = "",
    val driverUid: String = "",
    val tripDate: String = "",
    val tripTime: String = "",
    val pickupLocation: String = "",
    val dropLocation: String = "",
    val partyName: String = "",
    val partyPhone: String = "",
    val vehicleNumber: String = "",
    val vehicleCategory: String = "",
    val materialType: String = "",
    val eWayBillNumber: String = "",
    val challanNumber: String = "",
    val tripType: String = TripType.TRANSPORT.name,
    val labourIncluded: Boolean = false,
    val labourCount: Long = 0L,
    val feraCount: Long = 1L,
    val status: String = TripStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun companyEnum(): CompanyId = CompanyId.fromRaw(companyId)
    fun statusEnum(): TripStatus = TripStatus.fromRaw(status)
    fun tripTypeEnum(): TripType = TripType.fromRaw(tripType)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "adminUid" to adminUid,
        "bookingId" to bookingId,
        "companyId" to companyEnum().name,
        "companyName" to companyName.trim(),
        "driverId" to driverId,
        "driverName" to driverName.trim(),
        "driverPhone" to driverPhone.trim(),
        "driverEmail" to driverEmail.trim().lowercase(),
        "driverUid" to driverUid,
        "tripDate" to tripDate.trim(),
        "tripTime" to tripTime.trim(),
        "pickupLocation" to pickupLocation.trim(),
        "dropLocation" to dropLocation.trim(),
        "partyName" to partyName.trim(),
        "partyPhone" to partyPhone.trim(),
        "vehicleNumber" to vehicleNumber.trim().uppercase(),
        "vehicleCategory" to vehicleCategory.trim(),
        "materialType" to materialType.trim(),
        "eWayBillNumber" to eWayBillNumber.trim().uppercase(),
        "challanNumber" to challanNumber.trim().uppercase(),
        "tripType" to tripTypeEnum().name,
        "labourIncluded" to labourIncluded,
        "labourCount" to (if (labourIncluded) labourCount.coerceAtLeast(0L) else 0L),
        "feraCount" to feraCount.coerceAtLeast(1L),
        "status" to statusEnum().name,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toAdminUpdateMap(): Map<String, Any> = mapOf(
        "companyId" to companyEnum().name,
        "companyName" to companyName.trim(),
        "driverId" to driverId,
        "driverName" to driverName.trim(),
        "driverPhone" to driverPhone.trim(),
        "driverEmail" to driverEmail.trim().lowercase(),
        "driverUid" to driverUid,
        "tripDate" to tripDate.trim(),
        "tripTime" to tripTime.trim(),
        "pickupLocation" to pickupLocation.trim(),
        "dropLocation" to dropLocation.trim(),
        "partyName" to partyName.trim(),
        "partyPhone" to partyPhone.trim(),
        "vehicleNumber" to vehicleNumber.trim().uppercase(),
        "vehicleCategory" to vehicleCategory.trim(),
        "materialType" to materialType.trim(),
        "eWayBillNumber" to eWayBillNumber.trim().uppercase(),
        "challanNumber" to challanNumber.trim().uppercase(),
        "tripType" to tripTypeEnum().name,
        "labourIncluded" to labourIncluded,
        "labourCount" to (if (labourIncluded) labourCount.coerceAtLeast(0L) else 0L),
        "feraCount" to feraCount.coerceAtLeast(1L),
        "status" to statusEnum().name,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class TripAttachment(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val tripId: String = "",
    val bookingId: String = "",
    val partyId: String = "",
    val partyName: String = "",
    val driverEmail: String = "",
    val driverPhone: String = "",
    val driverUid: String = "",
    val companyId: String = CompanyId.HEENA_ROADWAYS.name,
    val category: String = AttachmentCategory.POD.name,
    val caption: String = "",
    val amountPaise: Long = 0L,
    val imageBase64: String = "",
    val uploadedByRole: String = "ADMIN",
    val uploadedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): AttachmentCategory = AttachmentCategory.fromRaw(category)
    fun companyEnum(): CompanyId = CompanyId.fromRaw(companyId)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "adminUid" to adminUid,
        "tripId" to tripId,
        "bookingId" to bookingId,
        "partyId" to partyId,
        "partyName" to partyName.trim(),
        "driverEmail" to driverEmail.trim().lowercase(),
        "driverPhone" to driverPhone.trim(),
        "driverUid" to driverUid,
        "companyId" to companyEnum().name,
        "category" to categoryEnum().name,
        "caption" to caption.trim(),
        "amountPaise" to amountPaise.coerceAtLeast(0L),
        "imageBase64" to imageBase64,
        "uploadedByRole" to uploadedByRole,
        "uploadedByUid" to uploadedByUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
