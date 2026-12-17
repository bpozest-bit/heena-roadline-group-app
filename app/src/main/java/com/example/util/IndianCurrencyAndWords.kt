package com.example.util

import com.example.model.AppLanguage
import com.example.model.Booking
import com.example.model.CompanyConfig
import com.example.model.CompanyId
import com.example.model.Invoice
import com.example.model.TripType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object IndianCurrencyAndWords {

    fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun nowTime(): String =
        SimpleDateFormat("hh:mm a", Locale.US).format(Date())

    fun normalizePhoneE164(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        val digits = trimmed.filter { it.isDigit() }
        if (digits.length < 7) return ""
        return when {
            trimmed.startsWith("+") -> "+$digits"
            digits.length == 10 -> "+91$digits"
            digits.length == 11 && digits.startsWith("0") -> "+91${digits.drop(1)}"
            digits.length == 12 && digits.startsWith("91") -> "+$digits"
            else -> "+$digits"
        }
    }

    fun displayDate(isoDate: String): String {
        if (isoDate.isBlank()) return ""
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDate)
            if (parsed != null) SimpleDateFormat("dd/MM/yyyy", Locale.US).format(parsed) else isoDate
        } catch (_: Exception) {
            isoDate
        }
    }

    fun paiseFromRsPs(rupeesStr: String, paiseStr: String = "00"): Long {
        val cleanRs = rupeesStr.trim().filter { it.isDigit() }
        val cleanPs = paiseStr.trim().filter { it.isDigit() }.take(2)
        val rs = cleanRs.toLongOrNull() ?: 0L
        val ps = (cleanPs.toLongOrNull() ?: 0L).coerceIn(0L, 99L)
        return rs * 100L + ps
    }

    fun splitRsPs(totalPaise: Long): Pair<Long, Long> {
        val safe = totalPaise.coerceAtLeast(0L)
        return (safe / 100L) to (safe % 100L)
    }

    fun formatRupees(totalPaise: Long, includeSymbol: Boolean = true): String {
        val negative = totalPaise < 0
        val absPaise = abs(totalPaise)
        val rs = absPaise / 100L
        val ps = absPaise % 100L
        val formattedRs = formatIndianGrouping(rs)
        val prefix = buildString {
            if (negative) append("-")
            if (includeSymbol) append("₹")
        }
        return if (ps == 0L) {
            "$prefix$formattedRs"
        } else {
            "$prefix$formattedRs.${ps.toString().padStart(2, '0')}"
        }
    }

    fun formatIndianGrouping(number: Long): String {
        val s = number.toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        val rest = s.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRest,$lastThree"
    }

    private val ones = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    )

    private val tens = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    )

    private fun twoDigitsToWords(n: Int): String {
        return when {
            n == 0 -> ""
            n < 20 -> ones[n]
            else -> {
                val t = tens[n / 10]
                val o = ones[n % 10]
                if (o.isEmpty()) t else "$t $o"
            }
        }
    }

    private fun threeDigitsToWords(n: Int): String {
        val h = n / 100
        val rem = n % 100
        return buildString {
            if (h > 0) {
                append(ones[h]).append(" Hundred")
                if (rem > 0) append(" ")
            }
            if (rem > 0) append(twoDigitsToWords(rem))
        }
    }

    fun numberToIndianWords(num: Long): String {
        if (num == 0L) return "Zero"
        var n = num
        val parts = mutableListOf<String>()

        val crores = (n / 10_000_000L).toInt()
        n %= 10_000_000L
        if (crores > 0) {
            parts.add("${if (crores >= 100) threeDigitsToWords(crores) else twoDigitsToWords(crores)} Crore")
        }

        val lakhs = (n / 100_000L).toInt()
        n %= 100_000L
        if (lakhs > 0) {
            parts.add("${twoDigitsToWords(lakhs)} Lakh")
        }

        val thousands = (n / 1_000L).toInt()
        n %= 1_000L
        if (thousands > 0) {
            parts.add("${twoDigitsToWords(thousands)} Thousand")
        }

        val rest = n.toInt()
        if (rest > 0) {
            parts.add(threeDigitsToWords(rest))
        }

        return parts.joinToString(" ").trim()
    }

    fun amountToWords(totalPaise: Long): String {
        val (rs, ps) = splitRsPs(totalPaise)
        val rsWords = numberToIndianWords(rs)
        return if (ps > 0L) {
            "Rupees $rsWords and ${twoDigitsToWords(ps.toInt())} Paise Only"
        } else {
            "Rupees $rsWords Only"
        }
    }

    fun buildDriverWhatsAppMessage(booking: Booking): String {
        val company = booking.companyEnum()
        return buildString {
            appendLine("*${company.defaultTitle}* — Trip Assignment")
            appendLine("Date: ${displayDate(booking.bookingDate)} | ${booking.bookingTime}")
            appendLine("Party: ${booking.partyName}")
            if (booking.partyPhone.isNotBlank()) {
                appendLine("Party Ph: ${booking.partyPhone}")
            }
            appendLine("Pickup: ${booking.pickupLocation}")
            appendLine("Drop: ${booking.dropLocation}")
            if (company == CompanyId.AMAR_TRAVEL) {
                val tripLabel = if (booking.tripTypeEnum() == TripType.OUTSTATION) "National / Outstation" else "Local Cab"
                appendLine("Cab Type: ${booking.vehicleCategory} ($tripLabel)")
            } else {
                if (booking.materialType.isNotBlank()) {
                    appendLine("Material: ${booking.materialType}")
                }
                val labourText = if (booking.labourIncluded) {
                    "With Labour (${booking.labourCount})"
                } else {
                    "Without Labour"
                }
                appendLine("Labour: $labourText")
                appendLine("Fera: ${booking.feraCount}")
            }
            if (booking.challanNumber.isNotBlank()) {
                appendLine("Challan No: ${booking.challanNumber}")
            }
            if (booking.eWayBillNumber.isNotBlank()) {
                appendLine("E-Way Bill: ${booking.eWayBillNumber}")
            }
            if (booking.vehicleNumber.isNotBlank()) {
                appendLine("Vehicle: ${booking.vehicleNumber} (${booking.vehicleCategory})")
            }
            appendLine("Status: ${booking.status}")
            append("Please upload POD / expense photo & update status in the Driver App.")
        }
    }

    fun buildInvoiceWhatsAppMessage(invoice: Invoice, config: CompanyConfig?): String {
        return buildString {
            appendLine("*${invoice.companyTitle}*")
            appendLine("Invoice No.: ${invoice.invoiceNumberFormatted}")
            appendLine("Date: ${displayDate(invoice.invoiceDate)}")
            appendLine("M/s. ${invoice.partyName}")
            appendLine("Total Amount: ${formatRupees(invoice.totalPaise)}")
            appendLine("(${invoice.amountInWords})")
            if (config != null && config.upiId.isNotBlank()) {
                appendLine("UPI ID: ${config.upiId}")
            }
            if (config != null && config.accountNumber.isNotBlank()) {
                appendLine("Bank: ${config.bankName} | A/C: ${config.accountNumber} | IFSC: ${config.ifscCode}")
            }
            append("Thank you for your business!")
        }
    }

    fun buildPartyPaymentReminderMessage(
        language: AppLanguage,
        partyName: String,
        pendingPaise: Long,
        totalBilledPaise: Long,
        totalPaidPaise: Long,
        invoiceRef: String?,
        config: CompanyConfig?
    ): String {
        val companyName = config?.title?.ifBlank { CompanyId.HEENA_ROADWAYS.defaultTitle }
            ?: "Heena Roadline Group"
        val pendingStr = formatRupees(pendingPaise)
        val billedStr = formatRupees(totalBilledPaise)
        val paidStr = formatRupees(totalPaidPaise)

        return buildString {
            when (language) {
                AppLanguage.EN -> {
                    appendLine("*$companyName — Payment Reminder*")
                    appendLine("Dear M/s. $partyName,")
                    if (!invoiceRef.isNullOrBlank()) {
                        appendLine("Gentle reminder for pending Invoice #$invoiceRef.")
                    } else {
                        appendLine("Gentle reminder regarding your transport account balance:")
                        appendLine("Total Billed: $billedStr | Paid: $paidStr")
                    }
                    appendLine("*Pending Balance: $pendingStr*")
                }
                AppLanguage.HI -> {
                    appendLine("*$companyName — बकाया पेमेंट रिमाइंडर*")
                    appendLine("प्रिय श्रीमान / मेसर्स $partyName,")
                    if (!invoiceRef.isNullOrBlank()) {
                        appendLine("बिल नं. #$invoiceRef का बकाया भुगतान बाकी है।")
                    } else {
                        appendLine("आपके खाते का विवरण:")
                        appendLine("कुल बिल: $billedStr | जमा: $paidStr")
                    }
                    appendLine("*बकाया राशि: $pendingStr*")
                }
                AppLanguage.GU -> {
                    appendLine("*$companyName — બાકી પેમેન્ટ રિમાઇન્ડર*")
                    appendLine("શ્રીમાન / મેસર્સ $partyName,")
                    if (!invoiceRef.isNullOrBlank()) {
                        appendLine("બિલ નં. #$invoiceRef નું બાકી પેમેન્ટ નીચે મુજબ છે:")
                    } else {
                        appendLine("તમારા ખાતાની વિગત:")
                        appendLine("કુલ બિલ: $billedStr | જમા: $paidStr")
                    }
                    appendLine("*કુલ બાકી રકમ: $pendingStr*")
                }
            }
            if (config != null) {
                if (config.upiId.isNotBlank()) {
                    appendLine("UPI ID: ${config.upiId}")
                }
                if (config.accountNumber.isNotBlank()) {
                    appendLine("Bank: ${config.bankName}")
                    if (config.accountHolder.isNotBlank()) appendLine("Name: ${config.accountHolder}")
                    appendLine("A/c: ${config.accountNumber} | IFSC: ${config.ifscCode}")
                }
                if (config.phoneLine.isNotBlank()) {
                    appendLine("Contact: ${config.phoneLine}")
                }
            }
            append(
                when (language) {
                    AppLanguage.EN -> "Please share payment confirmation once done. Thank you!"
                    AppLanguage.HI -> "कृपया पेमेंट करने के बाद स्क्रीनशॉट भेजें। धन्यवाद!"
                    AppLanguage.GU -> "પેમેન્ટ કર્યા પછી કૃપા કરીને મેસેજ મોકલશો. આભાર!"
                }
            )
        }
    }
}
