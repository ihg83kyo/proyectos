package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.LineItem
import com.example.data.calculateBreakdown
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

enum class PdfFormat(val label: String, val jobSuffix: String) {
    TICKET_80MM("Ticket 80mm", "Ticket80mm"),
    CARTA("Tamaño Carta", "Carta")
}

data class PrintableDocumentData(
    val workshopName: String,
    val docTitle: String, // "COTIZACIÓN" or "REMISIÓN DE SERVICIO"
    val folio: String,
    val dateText: String,
    val customerName: String,
    val phone: String,
    val vehicleSummary: String,
    val plates: String,
    val items: List<LineItem>,
    val includeIva: Boolean,
    val paymentMethod: String? = null,
    val cashReceived: Double? = null,
    val changeGiven: Double? = null,
    val paid: Boolean = false,
    val footerNote: String = "Gracias por su preferencia."
)

object PdfPrintHelper {

    fun createPdfFile(
        context: Context,
        data: PrintableDocumentData,
        format: PdfFormat
    ): File {
        val dir = File(context.cacheDir, "pdf").apply { mkdirs() }
        val safeFolio = data.folio.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "${safeFolio}_${format.jobSuffix}.pdf")
        val doc = buildPdfDocument(data, format)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    fun sharePdf(
        context: Context,
        data: PrintableDocumentData,
        format: PdfFormat
    ) {
        val file = createPdfFile(context, data, format)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${data.docTitle} ${data.folio} - ${data.workshopName}")
            putExtra(
                Intent.EXTRA_TEXT,
                "${data.workshopName}\n${data.docTitle} ${data.folio}\nUnidad: ${data.vehicleSummary} (${data.plates})"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Compartir PDF (${format.label})")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun printDocument(
        context: Context,
        data: PrintableDocumentData,
        format: PdfFormat
    ) {
        val printManager = context.getSystemService(PrintManager::class.java) ?: return
        val jobName = "${data.workshopName}_${data.folio}_${format.jobSuffix}"

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("${data.folio}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    val pdf = buildPdfDocument(data, format)
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    pdf.close()
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }

        val mediaSize = if (format == PdfFormat.TICKET_80MM) {
            PrintAttributes.MediaSize("THERMAL_80MM", "Ticket 80mm", 3150, 11000)
        } else {
            PrintAttributes.MediaSize.NA_LETTER
        }

        val attributes = PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        printManager.print(jobName, adapter, attributes)
    }

    private fun buildPdfDocument(data: PrintableDocumentData, format: PdfFormat): PdfDocument {
        return if (format == PdfFormat.TICKET_80MM) {
            renderTicket80mm(data)
        } else {
            renderLetter(data)
        }
    }

    private fun renderTicket80mm(data: PrintableDocumentData): PdfDocument {
        val pageWidth = 226 // ~80mm in points
        val estimatedHeight = max(420, 290 + data.items.size * 34)
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, estimatedHeight, 1).create())
        val c: Canvas = page.canvas

        val centerBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val centerNorm = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 7.5f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        val leftNorm = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.3f
            typeface = Typeface.MONOSPACE
        }
        val leftBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.6f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val rightNorm = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.3f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.RIGHT
        }
        val rightBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint().apply {
            color = Color.GRAY
            strokeWidth = 0.8f
        }

        val cx = pageWidth / 2f
        val pad = 10f
        var y = 20f

        c.drawText(data.workshopName.uppercase(), cx, y, centerBold)
        y += 12f
        c.drawText(data.docTitle, cx, y, centerNorm)
        y += 11f
        c.drawText("FOLIO: ${data.folio}", cx, y, leftBold.apply { textAlign = Paint.Align.CENTER })
        leftBold.textAlign = Paint.Align.LEFT
        y += 10f
        c.drawText(data.dateText, cx, y, centerNorm)
        y += 8f
        c.drawLine(pad, y, pageWidth - pad, y, linePaint)
        y += 12f

        c.drawText("CLI: ${data.customerName.ifBlank { "Mostrador" }.take(28)}", pad, y, leftNorm)
        y += 10f
        if (data.phone.isNotBlank()) {
            c.drawText("TEL: ${data.phone.take(26)}", pad, y, leftNorm)
            y += 10f
        }
        if (data.vehicleSummary.isNotBlank()) {
            c.drawText("UNI: ${data.vehicleSummary.take(28)}", pad, y, leftNorm)
            y += 10f
        }
        if (data.plates.isNotBlank()) {
            c.drawText("PLC: ${data.plates.uppercase()}", pad, y, leftBold)
            y += 10f
        }

        y += 2f
        c.drawLine(pad, y, pageWidth - pad, y, linePaint)
        y += 12f
        c.drawText("DESCRIPCIÓN", pad, y, leftBold)
        c.drawText("IMPORTE", pageWidth - pad, y, rightNorm)
        y += 8f
        c.drawLine(pad, y, pageWidth - pad, y, linePaint)
        y += 12f

        data.items.forEach { item ->
            val desc = item.description.ifBlank { "Servicio / Refacción" }.take(34)
            c.drawText(desc, pad, y, leftNorm)
            y += 10f
            val detail = "${formatNumberClean(item.quantity)} x ${formatMxn(item.unitPrice)}" +
                if (item.discountPercent > 0) " (-${formatNumberClean(item.discountPercent)}%)" else ""
            c.drawText(detail, pad, y, leftNorm.apply { textSize = 6.6f; color = Color.DKGRAY })
            leftNorm.textSize = 7.3f
            leftNorm.color = Color.BLACK
            c.drawText(formatMxn(item.netSubtotal), pageWidth - pad, y, rightNorm)
            y += 14f
        }

        c.drawLine(pad, y, pageWidth - pad, y, linePaint)
        y += 12f

        val breakdown = calculateBreakdown(data.items, data.includeIva)
        c.drawText("SUBTOTAL:", pad, y, leftNorm)
        c.drawText(formatMxn(breakdown.subtotalBeforeDiscount), pageWidth - pad, y, rightNorm)
        y += 11f
        if (breakdown.discountTotal > 0.0) {
            c.drawText("DESCUENTO:", pad, y, leftNorm)
            c.drawText("-${formatMxn(breakdown.discountTotal)}", pageWidth - pad, y, rightNorm)
            y += 11f
        }
        if (data.includeIva) {
            c.drawText("IVA 16%:", pad, y, leftNorm)
            c.drawText(formatMxn(breakdown.ivaTotal), pageWidth - pad, y, rightNorm)
            y += 11f
        }
        c.drawText("TOTAL:", pad, y + 2f, leftBold.apply { textSize = 9.5f })
        leftBold.textSize = 7.6f
        c.drawText(formatMxn(breakdown.grandTotal), pageWidth - pad, y + 2f, rightBold)
        y += 16f

        if (!data.paymentMethod.isNullOrBlank()) {
            c.drawText("MÉTODO: ${data.paymentMethod}", pad, y, leftBold)
            y += 11f
            if (data.paymentMethod == "Efectivo" && (data.cashReceived ?: 0.0) > 0.0) {
                c.drawText("RECIBIDO:", pad, y, leftNorm)
                c.drawText(formatMxn(data.cashReceived ?: 0.0), pageWidth - pad, y, rightNorm)
                y += 10f
                c.drawText("CAMBIO:", pad, y, leftNorm)
                c.drawText(formatMxn(data.changeGiven ?: 0.0), pageWidth - pad, y, rightNorm)
                y += 11f
            }
            if (data.paid) {
                c.drawText("*** PAGADO ***", cx, y + 4f, centerBold.apply { textSize = 9f })
                centerBold.textSize = 11f
                y += 16f
            }
        }

        y += 8f
        c.drawLine(pad, y, pageWidth - pad, y, linePaint)
        y += 12f
        c.drawText(data.footerNote, cx, y, centerNorm)
        doc.finishPage(page)
        return doc
    }

    private fun renderLetter(data: PrintableDocumentData): PdfDocument {
        val pageWidth = 612
        val pageHeight = 792
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val c: Canvas = page.canvas

        val margin = 38f
        val navyPaint = Paint().apply { color = Color.parseColor("#0F172A") }
        val amberPaint = Paint().apply { color = Color.parseColor("#F59E0B") }
        val subtleBgPaint = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
            style = Paint.Style.STROKE
        }
        val titleWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 10f
            typeface = Typeface.SANS_SERIF
        }
        val folioAmber = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F59E0B")
            textSize = 15f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val bodyDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.SANS_SERIF
        }
        val bodyBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 8.5f
            typeface = Typeface.SANS_SERIF
        }
        val monoRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.RIGHT
        }
        val monoRightBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        // Header banner
        c.drawRect(0f, 0f, pageWidth.toFloat(), 96f, navyPaint)
        c.drawRect(0f, 92f, pageWidth.toFloat(), 96f, amberPaint)
        c.drawText(data.workshopName.uppercase(), margin, 44f, titleWhite)
        c.drawText(data.docTitle, margin, 66f, subWhite)
        c.drawText(data.folio, pageWidth - margin, 44f, folioAmber)
        c.drawText(data.dateText, pageWidth - margin, 66f, subWhite.apply { textAlign = Paint.Align.RIGHT })
        subWhite.textAlign = Paint.Align.LEFT

        // Info card
        var y = 118f
        c.drawRoundRect(margin, y, pageWidth - margin, y + 68f, 8f, 8f, subtleBgPaint)
        c.drawRoundRect(margin, y, pageWidth - margin, y + 68f, 8f, 8f, borderPaint)
        c.drawText("CLIENTE", margin + 14f, y + 20f, bodyMuted)
        c.drawText(data.customerName.ifBlank { "Cliente Mostrador" }, margin + 14f, y + 36f, bodyBold)
        if (data.phone.isNotBlank()) {
            c.drawText("Tel: ${data.phone}", margin + 14f, y + 52f, bodyMuted)
        }
        c.drawText("VEHÍCULO / PLACAS", pageWidth / 2f, y + 20f, bodyMuted)
        c.drawText(data.vehicleSummary.ifBlank { "Sin especificar" }, pageWidth / 2f, y + 36f, bodyBold)
        c.drawText("Placas: ${data.plates.ifBlank { "N/A" }}", pageWidth / 2f, y + 52f, bodyMuted)

        // Table header
        y += 90f
        c.drawRect(margin, y, pageWidth - margin, y + 24f, navyPaint)
        val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText("DESCRIPCIÓN", margin + 10f, y + 15f, thPaint)
        c.drawText("TIPO", 320f, y + 15f, thPaint)
        c.drawText("CANT.", 408f, y + 15f, thPaint)
        c.drawText("P. UNIT.", 480f, y + 15f, thPaint.apply { textAlign = Paint.Align.RIGHT })
        c.drawText("IMPORTE", pageWidth - margin - 10f, y + 15f, thPaint)
        y += 24f

        data.items.take(18).forEachIndexed { idx, item ->
            if (idx % 2 == 1) {
                c.drawRect(margin, y, pageWidth - margin, y + 22f, subtleBgPaint)
            }
            c.drawLine(margin, y + 22f, pageWidth - margin, y + 22f, borderPaint)
            c.drawText(item.description.take(46), margin + 10f, y + 14f, bodyDark)
            c.drawText(item.type.label, 320f, y + 14f, bodyMuted)
            c.drawText(formatNumberClean(item.quantity), 412f, y + 14f, bodyDark)
            c.drawText(formatMxn(item.unitPrice), 480f, y + 14f, monoRight)
            c.drawText(formatMxn(item.netSubtotal), pageWidth - margin - 10f, y + 14f, monoRight)
            y += 22f
        }

        // Totals box
        y += 18f
        val breakdown = calculateBreakdown(data.items, data.includeIva)
        val boxLeft = 360f
        c.drawRoundRect(boxLeft, y, pageWidth - margin, y + 88f, 8f, 8f, subtleBgPaint)
        c.drawRoundRect(boxLeft, y, pageWidth - margin, y + 88f, 8f, 8f, borderPaint)

        var ty = y + 20f
        c.drawText("Subtotal", boxLeft + 14f, ty, bodyMuted)
        c.drawText(formatMxn(breakdown.subtotalBeforeDiscount), pageWidth - margin - 14f, ty, monoRight)
        ty += 16f
        if (breakdown.discountTotal > 0.0) {
            c.drawText("Descuento", boxLeft + 14f, ty, bodyMuted)
            c.drawText("-${formatMxn(breakdown.discountTotal)}", pageWidth - margin - 14f, ty, monoRight)
            ty += 16f
        }
        if (data.includeIva) {
            c.drawText("IVA (16%)", boxLeft + 14f, ty, bodyMuted)
            c.drawText(formatMxn(breakdown.ivaTotal), pageWidth - margin - 14f, ty, monoRight)
            ty += 16f
        }
        c.drawLine(boxLeft + 12f, ty - 6f, pageWidth - margin - 12f, ty - 6f, borderPaint)
        c.drawText("TOTAL", boxLeft + 14f, ty + 10f, bodyBold.apply { textSize = 11f })
        bodyBold.textSize = 9.5f
        c.drawText(formatMxn(breakdown.grandTotal), pageWidth - margin - 14f, ty + 10f, monoRightBold)

        // Payment badge on left
        if (!data.paymentMethod.isNullOrBlank()) {
            c.drawText("Método de pago: ${data.paymentMethod}", margin, y + 22f, bodyBold)
            if (data.paid) {
                val emeraldText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#059669")
                    textSize = 11f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                c.drawText("ESTADO: COBRADO", margin, y + 40f, emeraldText)
            }
            if (data.paymentMethod == "Efectivo" && (data.cashReceived ?: 0.0) > 0.0) {
                c.drawText(
                    "Recibido: ${formatMxn(data.cashReceived ?: 0.0)}  ·  Cambio: ${formatMxn(data.changeGiven ?: 0.0)}",
                    margin,
                    y + 58f,
                    bodyMuted
                )
            }
        }

        // Signature lines
        val sigY = pageHeight - 108f
        c.drawLine(margin + 20f, sigY, 240f, sigY, borderPaint)
        c.drawLine(pageWidth - 240f, sigY, pageWidth - margin - 20f, sigY, borderPaint)
        c.drawText("Firma del Taller", 130f, sigY + 16f, bodyMuted.apply { textAlign = Paint.Align.CENTER })
        c.drawText("Firma del Cliente", pageWidth - 130f, sigY + 16f, bodyMuted)
        bodyMuted.textAlign = Paint.Align.LEFT

        c.drawText(
            data.footerNote,
            pageWidth / 2f,
            pageHeight - 40f,
            bodyMuted.apply { textAlign = Paint.Align.CENTER }
        )

        doc.finishPage(page)
        return doc
    }
}
