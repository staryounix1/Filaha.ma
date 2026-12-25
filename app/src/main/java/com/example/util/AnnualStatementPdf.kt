package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.model.CropProfitLine
import com.example.state.formatMad
import java.io.File
import java.io.FileOutputStream

/**
 * Generates an Annual Cooperative Profit & Tax Summary PDF using native Android PdfDocument.
 */
fun exportAnnualStatementPdf(
    context: Context,
    yearLabel: String,
    cooperativeName: String,
    lines: List<CropProfitLine>,
): File? {
    return try {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerBg = Paint().apply { color = Color.parseColor("#2E5E24") }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#E3F2DD")
            textSize = 12f
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#1D2618")
            textSize = 12f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#394333")
            textSize = 11f
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#CBD5C4")
            strokeWidth = 1f
        }

        canvas.drawRect(0f, 0f, 595f, 110f, headerBg)
        canvas.drawText("Fellah Market - كشف الحساب السنوي", 40f, 48f, titlePaint)
        canvas.drawText("$cooperativeName  |  السنة المالية: $yearLabel", 40f, 78f, subtitlePaint)

        val totalGross = lines.sumOf { it.grossSalesMad }
        val totalFreight = lines.sumOf { it.freightCostMad }
        val totalFees = lines.sumOf { it.platformFeeMad }
        val totalNet = lines.sumOf { it.netProfitMad }
        val totalInvoices = lines.sumOf { it.invoicesCount }

        var y = 148f
        canvas.drawText("الملخص المالي العام", 40f, y, labelPaint)
        y += 24f
        canvas.drawText("إجمالي المبيعات: ${formatMad(totalGross)}", 40f, y, bodyPaint)
        canvas.drawText("عدد الفواتير: $totalInvoices", 330f, y, bodyPaint)
        y += 20f
        canvas.drawText("مصاريف النقل والشحن: ${formatMad(totalFreight)}", 40f, y, bodyPaint)
        canvas.drawText("رسوم المنصة (5%): ${formatMad(totalFees)}", 330f, y, bodyPaint)
        y += 22f
        canvas.drawText("الربح الصافي التقديري: ${formatMad(totalNet)}", 40f, y, labelPaint)
        y += 22f
        canvas.drawLine(40f, y, 555f, y, dividerPaint)
        y += 28f

        canvas.drawText("تفصيل الأرباح حسب المحصول", 40f, y, labelPaint)
        y += 22f
        canvas.drawText("المحصول", 40f, y, labelPaint)
        canvas.drawText("المبيعات", 210f, y, labelPaint)
        canvas.drawText("النقل", 320f, y, labelPaint)
        canvas.drawText("الصافي", 430f, y, labelPaint)
        y += 10f
        canvas.drawLine(40f, y, 555f, y, dividerPaint)
        y += 22f

        for (line in lines) {
            if (y > 780f) break
            canvas.drawText(line.cropNameAr, 40f, y, bodyPaint)
            canvas.drawText(formatMad(line.grossSalesMad), 210f, y, bodyPaint)
            canvas.drawText(formatMad(line.freightCostMad), 320f, y, bodyPaint)
            canvas.drawText(formatMad(line.netProfitMad), 430f, y, labelPaint)
            y += 24f
        }

        y += 20f
        canvas.drawLine(40f, y, 555f, y, dividerPaint)
        y += 20f
        canvas.drawText("ملاحظة: هذه الوثيقة ملخص تقديري مساعد للمحاسبة والتعاونيات عبر فلاح ماركت.", 40f, y, bodyPaint)

        doc.finishPage(page)

        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "fellah_annual_statement_$yearLabel.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "كشف الحساب السنوي - فلاح ماركت ($yearLabel)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "مشاركة كشف الحساب السنوي PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
        file
    } catch (_: Exception) {
        null
    }
}

fun sharePlainText(context: Context, subject: String, text: String): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, subject).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        true
    } catch (_: Exception) {
        false
    }
}
