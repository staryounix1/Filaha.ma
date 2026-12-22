package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FellahSampleData
import com.example.model.WalletTransaction
import com.example.state.formatMad
import com.example.ui.components.FellahSubHeader
import com.example.ui.theme.*
import com.example.util.exportSalesReportCsv
import com.example.util.exportSalesReportPdf

/**
 * Screen fellah_market_5: Farmer Wallet & Payouts.
 */
@Composable
fun FarmerWalletScreen(
    balanceMad: Double,
    pendingMad: Double,
    transactions: List<WalletTransaction>,
    onBack: () -> Unit,
    onWithdraw: (Double) -> Unit,
    onOpenWithdrawSheet: (() -> Unit)? = null,
) {
    BackHandler { onBack() }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var withdrawAmount by remember { mutableStateOf("2500") }

    if (showWithdrawDialog) {
        AlertDialog(
            onDismissRequest = { showWithdrawDialog = false },
            title = { Text("طلب سحب الأرباح") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الرصيد المتاح للسحب الفوري: ${formatMad(balanceMad)}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = withdrawAmount,
                        onValueChange = { withdrawAmount = it },
                        label = { Text("المبلغ (د.م)") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onWithdraw(withdrawAmount.toDoubleOrNull() ?: 0.0)
                        showWithdrawDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                ) { Text("تأكيد السحب") }
            },
            dismissButton = {
                TextButton(onClick = { showWithdrawDialog = false }) { Text("إلغاء") }
            },
        )
    }

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = { FellahSubHeader(title = "محفظة الفلاح", onBack = onBack) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(shape = RoundedCornerShape(22.dp), color = FarmGreenPrimary, shadowElevation = 4.dp) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = FarmGreenFixed)
                                Text("الرصيد الصافي القابل للسحب الفوري", style = MaterialTheme.typography.labelMedium, color = SurfaceLowest.copy(alpha = 0.9f))
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = FarmGreenFixed) {
                                Text("نشط", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnFarmGreenFixed, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                        }
                        Text(formatMad(balanceMad), style = MaterialTheme.typography.displayMedium, color = SurfaceLowest)
                        Surface(shape = RoundedCornerShape(12.dp), color = SurfaceLowest.copy(alpha = 0.14f)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("معلق للطلبات قيد التسليم (4 طلبات):", style = MaterialTheme.typography.labelSmall, color = SurfaceLowest.copy(alpha = 0.9f))
                                Text(formatMad(pendingMad), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = HarvestFixed)
                            }
                        }
                        Button(
                            onClick = {
                                if (onOpenWithdrawSheet != null) onOpenWithdrawSheet()
                                else showWithdrawDialog = true
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HarvestGold, contentColor = OnSurfaceCharcoal),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("طلب سحب الأرباح الآن", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(16.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(FarmGreenBright.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Savings, contentDescription = null, tint = FarmGreenPrimary)
                            }
                            Column {
                                Text("إعفاء عمولة السحب (0%)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("متبقي لديك 2 عمليات مجانية هذا الشهر", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                            }
                        }
                        Text("0.00 د.م", style = MaterialTheme.typography.labelLarge, color = EmeraldVerified)
                    }
                }
            }

            item {
                Text("سجل المعاملات المالية", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
            }

            items(transactions, key = { it.id }) { tx ->
                Surface(shape = RoundedCornerShape(16.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(if (tx.isCredit) EmeraldVerified.copy(alpha = 0.12f) else LoamSecondary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (tx.isCredit) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = if (tx.isCredit) EmeraldVerified else LoamSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.titleAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                            Text("${tx.dateAr} • ${tx.statusAr}", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                        }
                        Text(
                            text = "${if (tx.isCredit) "+" else "-"}${formatMad(tx.amountMad)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (tx.isCredit) EmeraldVerified else OnSurfaceCharcoal,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Screen fellah_market_13: Sales Reports & Analytics.
 */
@Composable
fun SalesReportsScreen(
    selectedRange: String,
    onSelectRange: (String) -> Unit,
    onExport: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val context = androidx.compose.ui.platform.LocalContext.current
    val ranges = listOf("هذا الأسبوع", "هذا الشهر", "3 أشهر", "هذا العام")
    val (salesTotal, salesTrend, ordersCount, ordersTrend, rangePoints) = remember(selectedRange) {
        when (selectedRange) {
            "هذا الأسبوع" -> SalesRangeData(
                totalLabel = "12,480 د.م",
                salesTrend = "+9.2%",
                ordersLabel = "36 طلب",
                ordersTrend = "+6.5%",
                points = listOf(
                    "الإث" to 1.4f, "الثل" to 1.9f, "الأر" to 1.7f,
                    "الخم" to 2.2f, "الجم" to 2.8f, "السب" to 2.5f,
                ),
            )
            "3 أشهر" -> SalesRangeData(
                totalLabel = "138,900 د.م",
                salesTrend = "+22.1%",
                ordersLabel = "412 طلب",
                ordersTrend = "+16.8%",
                points = listOf(
                    "أكتوبر" to 38f, "نونبر" to 46f, "دجنبر" to 54.9f,
                ),
            )
            "هذا العام" -> SalesRangeData(
                totalLabel = "514,250 د.م",
                salesTrend = "+31.4%",
                ordersLabel = "1,680 طلب",
                ordersTrend = "+24.0%",
                points = listOf(
                    "فب" to 32f, "أب" to 44f, "يون" to 58f,
                    "غشت" to 64f, "أكت" to 72f, "دج" to 85f,
                ),
            )
            else -> SalesRangeData(
                totalLabel = "48,620 د.م",
                salesTrend = "+18.4%",
                ordersLabel = "142 طلب",
                ordersTrend = "+12.0%",
                points = FellahSampleData.monthlySalesData,
            )
        }
    }

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = {
            FellahSubHeader(
                title = "تقارير المبيعات التفصيلية",
                onBack = onBack,
                actionIcon = Icons.Rounded.Download,
                actionDescription = "تصدير",
                onAction = {
                    val file = exportSalesReportPdf(context, selectedRange, rangePoints)
                    onExport(if (file != null) "PDF" else "PDF (خطأ)")
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ranges.forEach { range ->
                        val active = range == selectedRange
                        Surface(
                            modifier = Modifier.weight(1f).clickable { onSelectRange(range) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) FarmGreenPrimary else SurfaceLowest,
                            border = BorderStroke(1.dp, if (active) FarmGreenPrimary else CardBorderSage),
                        ) {
                            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(range, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (active) SurfaceLowest else OnSurfaceCharcoal, maxLines = 1)
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReportKpiCard("إجمالي المبيعات", salesTotal, salesTrend, FarmGreenPrimary, Modifier.weight(1f))
                    ReportKpiCard("الطلبات المكتملة", ordersCount, ordersTrend, HarvestTertiary, Modifier.weight(1f))
                }
            }

            // Area Chart built with native Compose Canvas
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("منحنى نمو الإيرادات (ألف د.م) — $selectedRange", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        val points = rangePoints
                        Canvas(modifier = Modifier.fillMaxWidth().height(170.dp)) {
                            val maxVal = points.maxOf { it.second }.coerceAtLeast(1f)
                            val stepX = size.width / (points.size - 1).coerceAtLeast(1)
                            val coords = points.mapIndexed { idx, p ->
                                Offset(
                                    x = idx * stepX,
                                    y = size.height - (p.second / maxVal) * (size.height * 0.85f) - 10f,
                                )
                            }
                            val linePath = Path().apply {
                                coords.forEachIndexed { idx, c ->
                                    if (idx == 0) moveTo(c.x, c.y) else lineTo(c.x, c.y)
                                }
                            }
                            val areaPath = Path().apply {
                                addPath(linePath)
                                lineTo(coords.last().x, size.height)
                                lineTo(coords.first().x, size.height)
                                close()
                            }
                            drawPath(
                                path = areaPath,
                                brush = Brush.verticalGradient(listOf(FarmGreenAction.copy(alpha = 0.28f), Color.Transparent)),
                            )
                            drawPath(path = linePath, color = FarmGreenPrimary, style = Stroke(width = 6f))
                            coords.forEach { c ->
                                drawCircle(color = SurfaceLowest, radius = 9f, center = c)
                                drawCircle(color = FarmGreenPrimary, radius = 6f, center = c)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            points.forEach { (month, _) ->
                                Text(month, style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val file = exportSalesReportPdf(context, selectedRange, rangePoints)
                            onExport(if (file != null) "PDF" else "PDF (خطأ)")
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, FarmGreenPrimary),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = CrimsonBadge, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تقرير PDF", color = OnSurfaceCharcoal)
                    }
                    OutlinedButton(
                        onClick = {
                            val file = exportSalesReportCsv(context, selectedRange, rangePoints)
                            onExport(if (file != null) "CSV" else "CSV (خطأ)")
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, FarmGreenPrimary),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.TableView, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ملف CSV", color = OnSurfaceCharcoal)
                    }
                }
            }
        }
    }
}

private data class SalesRangeData(
    val totalLabel: String,
    val salesTrend: String,
    val ordersLabel: String,
    val ordersTrend: String,
    val points: List<Pair<String, Float>>,
)

@Composable
private fun ReportKpiCard(title: String, value: String, trend: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = OutlineSage)
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = OnSurfaceCharcoal)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                Text(trend, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = tint)
            }
        }
    }
}
