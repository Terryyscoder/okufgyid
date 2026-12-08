package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.CatalogItemEntity
import com.example.data.local.ExcelCsvParser
import com.example.data.model.Bill
import com.example.data.model.BusinessProfile
import com.example.data.model.PaymentStatus
import java.io.File
import java.io.FileOutputStream

object InvoicePdfHelper {

    fun createInvoicePdfUri(
        context: Context,
        bill: Bill,
        profile: BusinessProfile
    ): Uri {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#23211E")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#23211E")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#3E3B35")
            textSize = 10.5f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#7B776F")
            textSize = 9.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E3DFD5")
            strokeWidth = 1f
        }

        var y = 48f
        canvas.drawText(profile.businessName.ifBlank { "VoiceKhata Pro Store" }, 40f, y, titlePaint)
        val rightLabel = "INVOICE #${bill.invoiceNumber}"
        val rightW = boldPaint.measureText(rightLabel)
        canvas.drawText(rightLabel, 555f - rightW, y, boldPaint)
        y += 18f

        if (profile.address.isNotBlank()) {
            canvas.drawText(profile.address, 40f, y, mutedPaint)
            y += 14f
        }
        val contactLine = listOfNotNull(
            profile.phone1.takeIf { it.isNotBlank() }?.let { "Ph: $it" },
            profile.gstin.takeIf { it.isNotBlank() }?.let { "GSTIN: $it" }
        ).joinToString("  |  ")
        if (contactLine.isNotBlank()) {
            canvas.drawText(contactLine, 40f, y, mutedPaint)
            y += 14f
        }

        y += 8f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 20f

        canvas.drawText("BILL TO: ${bill.partyName}", 40f, y, boldPaint)
        val invNumText = "INVOICE NUMBER: ${bill.invoiceNumber}"
        canvas.drawText(invNumText, 360f, y, bodyPaint)
        y += 15f
        val invDateText = "INVOICE DATE: ${formatInvoiceDateTime(bill.createdAt)}"
        canvas.drawText(invDateText, 360f, y, bodyPaint)
        y += 24f

        // Table Header
        val headerBg = Paint().apply { color = Color.parseColor("#F5F3EC") }
        canvas.drawRect(40f, y - 14f, 555f, y + 6f, headerBg)
        canvas.drawText("#", 48f, y, boldPaint)
        canvas.drawText("Item Name", 76f, y, boldPaint)
        canvas.drawText("Qty", 315f, y, boldPaint)
        canvas.drawText("Price/Unit", 390f, y, boldPaint)
        canvas.drawText("Amount", 495f, y, boldPaint)
        y += 16f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 18f

        if (bill.items.isEmpty()) {
            canvas.drawText("1", 48f, y, bodyPaint)
            canvas.drawText(bill.billType.replace("_", " "), 76f, y, bodyPaint)
            canvas.drawText("1", 315f, y, bodyPaint)
            canvas.drawText(formatRupees(bill.totalAmount, showDecimalsIfWhole = true), 390f, y, bodyPaint)
            canvas.drawText(formatRupees(bill.totalAmount, showDecimalsIfWhole = true), 495f, y, bodyPaint)
            y += 20f
        } else {
            bill.items.forEachIndexed { idx, item ->
                if (y > 720f) return@forEachIndexed
                canvas.drawText("${idx + 1}", 48f, y, bodyPaint)
                canvas.drawText(item.name.take(36), 76f, y, bodyPaint)
                canvas.drawText("${formatNumberPlain(item.quantity, false)} ${item.unit}", 315f, y, bodyPaint)
                canvas.drawText(formatRupees(item.pricePerUnit, true), 390f, y, bodyPaint)
                canvas.drawText(formatRupees(item.amount, true), 495f, y, bodyPaint)
                y += 18f
            }
        }

        y += 6f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 22f

        canvas.drawText("INVOICE AMOUNT IN WORDS", 40f, y, mutedPaint)
        canvas.drawText("Sub Total", 370f, y, bodyPaint)
        canvas.drawText(formatNumberPlain(bill.totalAmount, true), 495f, y, bodyPaint)
        y += 16f

        canvas.drawText(amountInIndianWords(bill.totalAmount), 40f, y, bodyPaint)
        canvas.drawText("Total", 370f, y, boldPaint)
        canvas.drawText(formatRupees(bill.totalAmount, true), 495f, y, boldPaint)
        y += 16f

        canvas.drawText("Received", 370f, y, bodyPaint)
        canvas.drawText(formatNumberPlain(bill.receivedAmount, true), 495f, y, bodyPaint)
        y += 16f

        if (bill.balanceAmount > 0.01) {
            canvas.drawText("Balance Due", 370f, y, boldPaint)
            canvas.drawText(formatRupees(bill.balanceAmount, true), 495f, y, boldPaint)
            y += 16f
        }

        // Status Stamp
        val status = bill.statusEnum
        val stampColor = when (status) {
            PaymentStatus.PAID -> Color.parseColor("#1AA966")
            PaymentStatus.UNPAID -> Color.parseColor("#D93025")
            PaymentStatus.HALF_PAID -> Color.parseColor("#D97706")
        }
        val stampBorder = Paint().apply {
            color = stampColor
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            isAntiAlias = true
        }
        val stampTextPaint = Paint().apply {
            color = stampColor
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.save()
        canvas.rotate(-6f, 445f, y + 28f)
        canvas.drawRect(380f, y + 8f, 520f, y + 40f, stampBorder)
        val tw = stampTextPaint.measureText(status.stampLabel)
        canvas.drawText(status.stampLabel, 450f - tw / 2f, y + 29f, stampTextPaint)
        canvas.restore()

        y += 75f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 18f
        canvas.drawText(profile.businessName.ifBlank { "VoiceKhata Pro" }, 40f, y, boldPaint)
        y += 14f
        canvas.drawText("Please use #${bill.invoiceNumber} as a further reference number", 40f, y, mutedPaint)
        y += 14f
        canvas.drawText("Thank you for your business", 40f, y, mutedPaint)

        pdfDocument.finishPage(page)

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "VoiceKhata_Invoice_${bill.invoiceNumber}.pdf")
        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun shareFileUri(context: Context, uri: Uri, mimeType: String, subject: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }

    fun createBillsCsvUri(context: Context, bills: List<Bill>): Uri {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "VoiceKhata_Bills_Report.csv")
        val sb = StringBuilder()
        sb.appendLine("Invoice #,Type,Party,Status,Total,Received,Balance,Date")
        for (bill in bills) {
            val safeParty = "\"${bill.partyName.replace("\"", "\"\"")}\""
            sb.appendLine(
                "${bill.invoiceNumber},${bill.billType},$safeParty,${bill.statusEnum.stampLabel}," +
                    "${bill.totalAmount},${bill.receivedAmount},${bill.balanceAmount},\"${formatInvoiceDateTime(bill.createdAt)}\""
            )
        }
        file.writeText(sb.toString())
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun createCatalogCsvUri(context: Context, items: List<CatalogItemEntity>): Uri {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "VoiceKhata_Items_Catalog.csv")
        file.writeText(ExcelCsvParser.buildCatalogCsv(items))
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun createTempCameraImageUri(context: Context): Uri {
        val camDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(camDir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
