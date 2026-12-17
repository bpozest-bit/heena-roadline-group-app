package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.model.CompanyConfig
import com.example.model.CompanyId
import com.example.model.Invoice
import com.example.model.InvoiceRow
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object InvoicePdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 @ 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 28f
    private const val MIN_BILL_BOOK_ROWS = 19

    fun generateInvoicePdf(
        context: Context,
        invoice: Invoice,
        config: CompanyConfig?
    ): File {
        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val safeNo = invoice.invoiceNumberFormatted.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(dir, "Invoice_${invoice.companyId}_$safeNo.pdf")

        val pdf = PdfDocument()
        val allRows = invoice.rows.ifEmpty { listOf(InvoiceRow(srNo = 1, particulars = "-", fera = 0, date = "", amountPaise = 0)) }
        val rowsPerPage = 19
        val pagesCount = max(1, (allRows.size + rowsPerPage - 1) / rowsPerPage)

        val qrBitmap = decodeQrBitmap(config?.upiQrBase64.orEmpty())

        try {
            for (pageIndex in 0 until pagesCount) {
                val start = pageIndex * rowsPerPage
                val end = minOf(start + rowsPerPage, allRows.size)
                val pageRows = allRows.subList(start, end)
                val isLastPage = (pageIndex == pagesCount - 1)

                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                val page = pdf.startPage(pageInfo)
                drawInvoicePage(
                    canvas = page.canvas,
                    invoice = invoice,
                    config = config,
                    pageRows = pageRows,
                    pageIndex = pageIndex,
                    pagesCount = pagesCount,
                    isLastPage = isLastPage,
                    qrBitmap = qrBitmap
                )
                pdf.finishPage(page)
            }

            FileOutputStream(file).use { out ->
                pdf.writeTo(out)
            }
        } finally {
            qrBitmap?.recycle()
            pdf.close()
        }
        return file
    }

    private fun drawInvoicePage(
        canvas: Canvas,
        invoice: Invoice,
        config: CompanyConfig?,
        pageRows: List<InvoiceRow>,
        pageIndex: Int,
        pagesCount: Int,
        isLastPage: Boolean,
        qrBitmap: Bitmap?
    ) {
        val accentColor = when (invoice.companyEnum()) {
            CompanyId.HEENA_ROADWAYS -> Color.rgb(29, 78, 216)
            CompanyId.MAMTA_PATIDAR -> Color.rgb(194, 65, 12)
            CompanyId.AMAR_TRAVEL -> Color.rgb(15, 118, 110)
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val thinBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(148, 163, 184)
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(18, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            style = Paint.Style.FILL
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val labelBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 8.6f
        }
        val centerSmallPaint = Paint(smallPaint).apply {
            textAlign = Paint.Align.CENTER
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9f
        }
        val rightCellPaint = Paint(cellPaint).apply {
            textAlign = Paint.Align.RIGHT
        }

        val left = MARGIN
        val right = PAGE_WIDTH - MARGIN
        val contentWidth = right - left
        var y = MARGIN

        // Outer Frame
        canvas.drawRect(left, MARGIN, right, PAGE_HEIGHT - MARGIN, borderPaint)

        val invoiceLabel = config?.invoiceLabel?.ifBlank { invoice.companyEnum().invoiceLabel }
            ?: invoice.companyEnum().invoiceLabel
        val bannerText = config?.topBannerText?.ifBlank { invoice.companyEnum().topBannerText }
            ?: invoice.companyEnum().topBannerText

        val topHeaderHeight = if (invoice.showTaxAndCompliance && invoice.gstin.isNotBlank()) 112f else 102f
        canvas.drawRect(left, y, right, y + topHeaderHeight, headerBgPaint)

        canvas.drawText(invoiceLabel, left + 10f, y + 18f, Paint(labelBoldPaint).apply { textSize = 11f })
        canvas.drawText(bannerText, left + contentWidth / 2f, y + 18f, Paint(labelBoldPaint).apply {
            textAlign = Paint.Align.CENTER
            textSize = 9.5f
            color = accentColor
        })
        if (pagesCount > 1) {
            canvas.drawText("Page ${pageIndex + 1}/$pagesCount", right - 10f, y + 18f, Paint(smallPaint).apply {
                textAlign = Paint.Align.RIGHT
            })
        }

        canvas.drawText(invoice.companyTitle, left + contentWidth / 2f, y + 45f, titlePaint)
        val addressLines = wrapText(invoice.companyAddress, centerSmallPaint, contentWidth - 40f)
        var addrY = y + 61f
        addressLines.take(2).forEach { line ->
            canvas.drawText(line, left + contentWidth / 2f, addrY, centerSmallPaint)
            addrY += 11.5f
        }
        canvas.drawText(invoice.companyPhone, left + contentWidth / 2f, y + 89f, Paint(labelBoldPaint).apply {
            textAlign = Paint.Align.CENTER
            textSize = 9.3f
        })
        if (invoice.showTaxAndCompliance && invoice.gstin.isNotBlank()) {
            canvas.drawText("GSTIN: ${invoice.gstin}", left + contentWidth / 2f, y + 103f, Paint(labelBoldPaint).apply {
                textAlign = Paint.Align.CENTER
                textSize = 8.6f
            })
        }

        y += topHeaderHeight
        canvas.drawLine(left, y, right, y, borderPaint)

        // Meta row: No. :, Date :, M/s. (+ optional compliance line)
        val hasComplianceMeta = invoice.showTaxAndCompliance &&
            (invoice.partyGstin.isNotBlank() || invoice.eWayBillSummary.isNotBlank() || invoice.challanSummary.isNotBlank())
        val metaHeight = if (hasComplianceMeta) 70f else 54f
        canvas.drawText("No. : ${invoice.invoiceNumberFormatted}", left + 10f, y + 17f, labelBoldPaint)
        canvas.drawText(
            "Date : ${IndianCurrencyAndWords.displayDate(invoice.invoiceDate)}",
            right - 135f,
            y + 17f,
            labelBoldPaint
        )
        canvas.drawLine(left, y + 23f, right, y + 23f, thinBorderPaint)
        val partyLine = buildString {
            append("M/s. : ${invoice.partyName}")
            if (invoice.partyAddress.isNotBlank()) append(" (${invoice.partyAddress})")
        }
        canvas.drawText(
            ellipsize(partyLine, cellPaint, contentWidth - 20f),
            left + 10f,
            y + 41f,
            Paint(labelBoldPaint).apply { textSize = 9.5f }
        )
        if (hasComplianceMeta) {
            val complianceParts = buildList {
                if (invoice.partyGstin.isNotBlank()) add("Party GSTIN: ${invoice.partyGstin}")
                if (invoice.eWayBillSummary.isNotBlank()) add("E-Way: ${invoice.eWayBillSummary}")
                if (invoice.challanSummary.isNotBlank()) add("Challan: ${invoice.challanSummary}")
            }.joinToString(" | ")
            canvas.drawText(
                ellipsize(complianceParts, smallPaint, contentWidth - 20f),
                left + 10f,
                y + 59f,
                smallPaint
            )
        }

        y += metaHeight
        canvas.drawLine(left, y, right, y, borderPaint)

        // Table Header: Sr. No. | Particulars | Fera | Date | Amount (Rs. | Ps.)
        val colSr = 42f
        val colFera = 45f
        val colDate = 74f
        val colRs = 72f
        val colPs = 32f
        val colPart = contentWidth - colSr - colFera - colDate - colRs - colPs

        val xSr = left
        val xPart = xSr + colSr
        val xFera = xPart + colPart
        val xDate = xFera + colFera
        val xRs = xDate + colDate
        val xPs = xRs + colRs

        val tableHeaderH = 26f
        canvas.drawRect(left, y, right, y + tableHeaderH, headerBgPaint)

        canvas.drawText("Sr.No.", xSr + 6f, y + 17f, labelBoldPaint)
        canvas.drawText("Particulars", xPart + 8f, y + 17f, labelBoldPaint)
        canvas.drawText("Fera", xFera + 10f, y + 17f, labelBoldPaint)
        canvas.drawText("Date", xDate + 20f, y + 17f, labelBoldPaint)
        canvas.drawText("Rs.", xRs + 26f, y + 17f, labelBoldPaint)
        canvas.drawText("Ps.", xPs + 7f, y + 17f, labelBoldPaint)

        val rowHeight = if (hasComplianceMeta) 20.5f else 21.5f
        val totalRowsToDraw = MIN_BILL_BOOK_ROWS
        val tableBodyBottom = y + tableHeaderH + (totalRowsToDraw * rowHeight)

        listOf(xPart, xFera, xDate, xRs, xPs).forEach { vx ->
            canvas.drawLine(vx, y, vx, tableBodyBottom, thinBorderPaint)
        }
        canvas.drawLine(left, y + tableHeaderH, right, y + tableHeaderH, borderPaint)

        var rowY = y + tableHeaderH
        for (i in 0 until totalRowsToDraw) {
            val item = pageRows.getOrNull(i)
            val textY = rowY + 14.5f
            if (item != null) {
                canvas.drawText(item.srNo.toString(), xSr + 14f, textY, cellPaint)
                canvas.drawText(ellipsize(item.particulars, cellPaint, colPart - 12f), xPart + 6f, textY, cellPaint)
                if (item.fera > 0) {
                    canvas.drawText(item.fera.toString(), xFera + 18f, textY, cellPaint)
                }
                if (item.date.isNotBlank()) {
                    canvas.drawText(IndianCurrencyAndWords.displayDate(item.date), xDate + 6f, textY, cellPaint)
                }
                val (rs, ps) = IndianCurrencyAndWords.splitRsPs(item.amountPaise)
                if (item.amountPaise > 0L) {
                    canvas.drawText(IndianCurrencyAndWords.formatIndianGrouping(rs), xPs - 6f, textY, rightCellPaint)
                    canvas.drawText(ps.toString().padStart(2, '0'), right - 6f, textY, rightCellPaint)
                }
            }
            rowY += rowHeight
            canvas.drawLine(left, rowY, right, rowY, thinBorderPaint)
        }

        y = tableBodyBottom
        canvas.drawLine(left, y, right, y, borderPaint)

        // Optional Tax / Toll breakdown lines when toggle is ON
        if (isLastPage && invoice.showTaxAndCompliance && (invoice.tollPermitPaise > 0L || invoice.gstAmountPaise > 0L)) {
            if (invoice.tollPermitPaise > 0L) {
                val h = 18f
                val (tRs, tPs) = IndianCurrencyAndWords.splitRsPs(invoice.tollPermitPaise)
                canvas.drawText("Toll / Permit Charges", xRs - 110f, y + 13f, smallPaint)
                canvas.drawLine(xRs, y, xRs, y + h, thinBorderPaint)
                canvas.drawLine(xPs, y, xPs, y + h, thinBorderPaint)
                canvas.drawText(IndianCurrencyAndWords.formatIndianGrouping(tRs), xPs - 6f, y + 13f, rightCellPaint)
                canvas.drawText(tPs.toString().padStart(2, '0'), right - 6f, y + 13f, rightCellPaint)
                y += h
                canvas.drawLine(left, y, right, y, thinBorderPaint)
            }
            if (invoice.gstAmountPaise > 0L) {
                val h = 18f
                val (gRs, gPs) = IndianCurrencyAndWords.splitRsPs(invoice.gstAmountPaise)
                canvas.drawText("GST (${invoice.gstPercent}%)", xRs - 78f, y + 13f, smallPaint)
                canvas.drawLine(xRs, y, xRs, y + h, thinBorderPaint)
                canvas.drawLine(xPs, y, xPs, y + h, thinBorderPaint)
                canvas.drawText(IndianCurrencyAndWords.formatIndianGrouping(gRs), xPs - 6f, y + 13f, rightCellPaint)
                canvas.drawText(gPs.toString().padStart(2, '0'), right - 6f, y + 13f, rightCellPaint)
                y += h
                canvas.drawLine(left, y, right, y, borderPaint)
            }
        }

        // Footer: Rupees : (words) + TOTAL + Bank/UPI + Signature
        val totalRowH = 29f
        if (isLastPage) {
            val wordsText = "Rupees : ${invoice.amountInWords}"
            val wrappedWords = wrapText(wordsText, labelBoldPaint, xRs - left - 16f)
            canvas.drawText(wrappedWords.firstOrNull().orEmpty(), left + 8f, y + 12.5f, Paint(labelBoldPaint).apply { textSize = 8.4f })
            if (wrappedWords.size > 1) {
                canvas.drawText(wrappedWords[1], left + 8f, y + 23f, Paint(smallPaint).apply { textSize = 8.1f })
            }

            canvas.drawLine(xRs, y, xRs, y + totalRowH, borderPaint)
            canvas.drawLine(xPs, y, xPs, y + totalRowH, thinBorderPaint)

            val (totRs, totPs) = IndianCurrencyAndWords.splitRsPs(invoice.totalPaise)
            canvas.drawText("TOTAL", xRs - 44f, y + 18.5f, labelBoldPaint)
            canvas.drawText(
                IndianCurrencyAndWords.formatIndianGrouping(totRs),
                xPs - 6f,
                y + 18.5f,
                Paint(labelBoldPaint).apply { textAlign = Paint.Align.RIGHT }
            )
            canvas.drawText(
                totPs.toString().padStart(2, '0'),
                right - 6f,
                y + 18.5f,
                Paint(labelBoldPaint).apply { textAlign = Paint.Align.RIGHT }
            )
        } else {
            canvas.drawText("Continued on next page...", left + 10f, y + 18.5f, smallPaint)
        }

        y += totalRowH
        canvas.drawLine(left, y, right, y, borderPaint)

        // Bottom Bank / UPI QR + Signature Area
        val bottomHeight = (PAGE_HEIGHT - MARGIN) - y
        if (bottomHeight > 26f) {
            var infoX = left + 10f
            if (qrBitmap != null && bottomHeight >= 54f) {
                val qrSize = minOf(62f, bottomHeight - 14f)
                val destRect = RectF(left + 10f, y + 7f, left + 10f + qrSize, y + 7f + qrSize)
                canvas.drawBitmap(qrBitmap, null, destRect, null)
                infoX = left + 18f + qrSize
            }
            if (config != null) {
                var bankY = y + 16f
                if (config.bankName.isNotBlank() || config.accountNumber.isNotBlank()) {
                    canvas.drawText("Bank Details:", infoX, bankY, Paint(labelBoldPaint).apply { textSize = 8.3f })
                    bankY += 10.5f
                    if (config.accountHolder.isNotBlank()) {
                        canvas.drawText("A/c Name: ${config.accountHolder}", infoX, bankY, smallPaint)
                        bankY += 10.5f
                    }
                    if (config.bankName.isNotBlank()) {
                        canvas.drawText("${config.bankName} (${config.branchName})", infoX, bankY, smallPaint)
                        bankY += 10.5f
                    }
                    if (config.accountNumber.isNotBlank()) {
                        canvas.drawText("A/c: ${config.accountNumber} | IFSC: ${config.ifscCode}", infoX, bankY, smallPaint)
                        bankY += 10.5f
                    }
                }
                if (config.upiId.isNotBlank()) {
                    canvas.drawText("UPI: ${config.upiId}", infoX, bankY, Paint(labelBoldPaint).apply { textSize = 8.3f })
                }
            }

            canvas.drawText(
                invoice.companySignature,
                right - 12f,
                PAGE_HEIGHT - MARGIN - 14f,
                Paint(labelBoldPaint).apply {
                    textAlign = Paint.Align.RIGHT
                    color = accentColor
                    textSize = 10.2f
                }
            )
        }
    }

    private fun decodeQrBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (w in words) {
            val candidate = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(w)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.isNotEmpty() && paint.measureText("$trimmed...") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return if (trimmed.isEmpty()) text.take(1) else "$trimmed..."
    }

    fun sharePdfFile(context: Context, pdfFile: File, messageText: String, preferWhatsApp: Boolean) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, messageText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        launchWithOptionalWhatsApp(context, sendIntent, preferWhatsApp, "Share Invoice PDF")
    }

    fun sharePaymentReminderWithOptionalQr(
        context: Context,
        messageText: String,
        qrBase64: String?,
        preferWhatsApp: Boolean = true
    ) {
        val qrBmp = if (!qrBase64.isNullOrBlank()) decodeQrBitmap(qrBase64) else null
        if (qrBmp != null) {
            try {
                val dir = File(context.cacheDir, "shared").apply { mkdirs() }
                val qrFile = File(dir, "upi_qr_reminder.jpg")
                FileOutputStream(qrFile).use { out ->
                    qrBmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
                qrBmp.recycle()
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    qrFile
                )
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, messageText)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                launchWithOptionalWhatsApp(context, sendIntent, preferWhatsApp, "Send Payment Reminder")
                return
            } catch (_: Exception) {
                qrBmp.recycle()
            }
        }
        shareTextMessage(context, messageText, preferWhatsApp)
    }

    fun shareTextMessage(context: Context, messageText: String, preferWhatsApp: Boolean) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, messageText)
        }
        launchWithOptionalWhatsApp(context, sendIntent, preferWhatsApp, "Share via")
    }

    private fun launchWithOptionalWhatsApp(
        context: Context,
        sendIntent: Intent,
        preferWhatsApp: Boolean,
        chooserTitle: String
    ) {
        if (preferWhatsApp) {
            val pm = context.packageManager
            val waPkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
                try {
                    pm.getPackageInfo(pkg, 0)
                    true
                } catch (_: Exception) {
                    false
                }
            }
            if (waPkg != null) {
                sendIntent.setPackage(waPkg)
                try {
                    context.startActivity(sendIntent)
                    return
                } catch (_: Exception) {
                    sendIntent.setPackage(null)
                }
            }
        }
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
    }

    fun dialPhone(context: Context, phone: String) {
        val clean = phone.filter { it.isDigit() || it == '+' }
        if (clean.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
        context.startActivity(intent)
    }
}
