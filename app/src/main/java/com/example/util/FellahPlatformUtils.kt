package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import com.example.model.FellahOrder
import com.example.state.formatMad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

fun openPhoneDialer(context: Context, phoneNumber: String): Boolean {
    return try {
        val cleaned = phoneNumber.replace(" ", "").trim()
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

fun getFileDisplayName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "image_selected.jpg"
    } catch (_: Exception) {
        "image_selected.jpg"
    }
}

@Composable
fun rememberUriImageBitmap(uriString: String?): ImageBitmap? {
    val context = androidx.compose.ui.platform.LocalContext.current
    val state = produceState<ImageBitmap?>(initialValue = null, key1 = uriString) {
        value = if (uriString.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                try {
                    val uri = Uri.parse(uriString)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val options = BitmapFactory.Options().apply { inSampleSize = 2 }
                        val bmp: Bitmap? = BitmapFactory.decodeStream(stream, null, options)
                        bmp?.asImageBitmap()
                    }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
    return state.value
}

private fun ensureExportsDir(context: Context): File {
    val dir = File(context.cacheDir, "exports")
    if (!dir.exists()) dir.mkdirs()
    return dir
}

private fun shareExportFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
}

fun exportOrderInvoicePdf(context: Context, order: FellahOrder): File? {
    return try {
        val dir = ensureExportsDir(context)
        val safeId = order.id.replace(Regex("[^A-Za-z0-9_-]"), "")
        val outFile = File(dir, "invoice_${safeId.ifBlank { "order" }}.pdf")

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val headerPaint = Paint().apply {
            color = Color.rgb(14, 110, 43)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, 595f, 110f, headerPaint)

        val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            isFakeBoldText = true
        }
        val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 252, 231)
            textSize = 13f
        }
        canvas.drawText("Fellah Market — Facture / Invoice", 36f, 54f, whiteTitle)
        canvas.drawText("Order ID: ${order.id}   |   ${order.dateLabel}", 36f, 82f, whiteSub)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(63, 73, 62)
            textSize = 12f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 28, 27)
            textSize = 13f
            isFakeBoldText = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(200, 215, 202)
            strokeWidth = 1f
        }

        var y = 152f
        canvas.drawText("Seller / Cooperative:", 36f, y, labelPaint)
        canvas.drawText(order.sellerAr, 200f, y, valuePaint)
        y += 28f
        canvas.drawText("Payment Method:", 36f, y, labelPaint)
        canvas.drawText(order.paymentLabel, 200f, y, valuePaint)
        y += 28f
        canvas.drawText("Status:", 36f, y, labelPaint)
        canvas.drawText(order.status.labelAr, 200f, y, valuePaint)

        y += 26f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 28f

        canvas.drawText("Items Summary", 36f, y, valuePaint)
        y += 24f
        if (order.items.isNotEmpty()) {
            order.items.forEach { item ->
                canvas.drawText("• ${item.nameAr}", 44f, y, valuePaint)
                canvas.drawText(item.qtyLabel, 430f, y, labelPaint)
                y += 24f
            }
        } else {
            canvas.drawText("• ${order.itemsSummaryAr} (${order.itemsCountLabel})", 44f, y, valuePaint)
            y += 24f
        }

        y += 14f
        canvas.drawLine(36f, y, 559f, y, linePaint)
        y += 30f

        val tva = order.subtotalMad * 0.07
        canvas.drawText("Subtotal:", 340f, y, labelPaint)
        canvas.drawText(formatMad(order.subtotalMad), 460f, y, valuePaint)
        y += 24f
        canvas.drawText("Delivery:", 340f, y, labelPaint)
        canvas.drawText(formatMad(order.deliveryFeeMad), 460f, y, valuePaint)
        y += 24f
        canvas.drawText("TVA (7%):", 340f, y, labelPaint)
        canvas.drawText(String.format(Locale.US, "%.2f MAD", tva), 460f, y, valuePaint)
        y += 28f
        val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 110, 43)
            textSize = 16f
            isFakeBoldText = true
        }
        canvas.drawText("Total Paid:", 340f, y, totalPaint)
        canvas.drawText(String.format(Locale.US, "%.2f MAD", order.totalMad), 460f, y, totalPaint)

        y += 80f
        canvas.drawText("Generated by Fellah Market • ONSSA Verified Marketplace", 36f, y, labelPaint)

        document.finishPage(page)
        FileOutputStream(outFile).use { document.writeTo(it) }
        document.close()

        shareExportFile(context, outFile, "application/pdf", "مشاركة الفاتورة PDF")
        outFile
    } catch (_: Exception) {
        null
    }
}

fun exportSalesReportPdf(
    context: Context,
    rangeLabel: String,
    monthlyData: List<Pair<String, Float>>,
): File? {
    return try {
        val dir = ensureExportsDir(context)
        val outFile = File(dir, "fellah_sales_report.pdf")

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint().apply { color = Color.rgb(14, 110, 43) }
        canvas.drawRect(0f, 0f, 595f, 108f, headerPaint)
        val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 23f
            isFakeBoldText = true
        }
        val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 252, 231)
            textSize = 13f
        }
        canvas.drawText("Fellah Market — Sales Report", 36f, 52f, whiteTitle)
        canvas.drawText("Period: $rangeLabel   |   Total Revenue: 48,620 MAD   |   Orders: 142", 36f, 80f, whiteSub)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(63, 73, 62)
            textSize = 12f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 28, 27)
            textSize = 13f
            isFakeBoldText = true
        }
        val barPaint = Paint().apply { color = Color.rgb(27, 138, 56) }

        var y = 152f
        canvas.drawText("Monthly Revenue Breakdown (thousand MAD)", 36f, y, boldPaint)
        y += 28f
        val maxVal = monthlyData.maxOfOrNull { it.second }?.coerceAtLeast(1f) ?: 1f
        monthlyData.forEach { (month, value) ->
            canvas.drawText(month, 36f, y + 14f, labelPaint)
            val barWidth = (value / maxVal) * 320f
            canvas.drawRect(140f, y, 140f + barWidth, y + 18f, barPaint)
            canvas.drawText(String.format(Locale.US, "%.1f K MAD", value), 475f, y + 14f, boldPaint)
            y += 34f
        }

        document.finishPage(page)
        FileOutputStream(outFile).use { document.writeTo(it) }
        document.close()

        shareExportFile(context, outFile, "application/pdf", "مشاركة تقرير المبيعات PDF")
        outFile
    } catch (_: Exception) {
        null
    }
}

fun exportSalesReportCsv(
    context: Context,
    rangeLabel: String,
    monthlyData: List<Pair<String, Float>>,
): File? {
    return try {
        val dir = ensureExportsDir(context)
        val outFile = File(dir, "fellah_sales_report.csv")
        val sb = StringBuilder()
        sb.appendLine("Period,Month,Revenue_Thousand_MAD")
        monthlyData.forEach { (month, value) ->
            sb.appendLine("\"$rangeLabel\",\"$month\",${String.format(Locale.US, "%.2f", value)}")
        }
        outFile.writeText(sb.toString(), Charsets.UTF_8)
        shareExportFile(context, outFile, "text/csv", "مشاركة تقرير المبيعات CSV")
        outFile
    } catch (_: Exception) {
        null
    }
}

fun shareOrderInvoiceText(context: Context, order: FellahOrder) {
    val msg = buildString {
        appendLine("فاتورة فلاح ماركت ${order.id}")
        appendLine("التاريخ: ${order.dateLabel}")
        appendLine("البائع: ${order.sellerAr}")
        appendLine("المنتجات: ${order.itemsSummaryAr}")
        appendLine("الإجمالي: ${formatMad(order.totalMad)}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, msg)
    }
    context.startActivity(Intent.createChooser(intent, "مشاركة الفاتورة").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    })
}
