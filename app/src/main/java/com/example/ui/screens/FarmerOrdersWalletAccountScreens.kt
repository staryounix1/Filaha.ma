package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.FarmerOrderStage
import com.example.model.IncomingOrder
import com.example.model.VerificationStatus
import com.example.model.WalletTransaction
import com.example.ui.theme.*
import com.example.util.FellahSystemNotifier
import com.example.util.MoroccanLogisticsCalculator
import com.example.util.rememberUriImageBitmap
import java.util.Locale

private fun formatMadTwoDec(amount: Double): String =
    String.format(Locale.US, "%,.2f درهم", amount)

private enum class IncomingOrdersTab(val label: String) {
    NEW("جديد"),
    PREP("قيد التجهيز"),
    SHIPPING("بانتظار النقل"),
    DONE("مكتمل / ملغي"),
}

/**
 * Screen 3 (html__15): منصة الفلاح — الطلبات الواردة
 */
@Composable
fun FarmerIncomingOrdersScreen(
    orders: List<IncomingOrder>,
    farmerRegion: String = "جهة سوس ماسة - تارودانت",
    onAcceptOrder: (String) -> Unit,
    onRejectOrder: (String, String) -> Unit,
    onRequestTransport: (IncomingOrder, Double, Boolean) -> Unit,
    onTrackShipment: (IncomingOrder) -> Unit,
    onUpdateOrderWeight: (orderId: String, actualWeightKg: Int, cratesCount: Int) -> Unit = { _, _, _ -> },
    onWhatsAppTrader: (IncomingOrder) -> Unit = {},
    onExportOrderPdf: (IncomingOrder) -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    var selectedTab by remember { mutableStateOf(IncomingOrdersTab.NEW) }
    var rejectingOrder by remember { mutableStateOf<IncomingOrder?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var transportOrder by remember { mutableStateOf<IncomingOrder?>(null) }
    var transportFeeInput by remember { mutableStateOf("250") }
    var consolidatedLoad by remember { mutableStateOf(false) }
    var weighingOrder by remember { mutableStateOf<IncomingOrder?>(null) }
    var actualWeightInput by remember { mutableStateOf("") }
    var cratesCountInput by remember { mutableStateOf("") }

    val newCount = remember(orders) { orders.count { it.stage == FarmerOrderStage.NEW } }
    val prepCount = remember(orders) { orders.count { it.stage == FarmerOrderStage.PREPARING } }
    val waitCount = remember(orders) { orders.count { it.stage == FarmerOrderStage.WAITING_TRANSPORT } }

    val visibleOrders = remember(orders, selectedTab) {
        when (selectedTab) {
            IncomingOrdersTab.NEW -> orders.filter { it.stage == FarmerOrderStage.NEW }
            IncomingOrdersTab.PREP -> orders.filter { it.stage == FarmerOrderStage.PREPARING }
            IncomingOrdersTab.SHIPPING -> orders.filter { it.stage == FarmerOrderStage.WAITING_TRANSPORT }
            IncomingOrdersTab.DONE -> orders.filter { it.stage == FarmerOrderStage.COMPLETED || it.stage == FarmerOrderStage.REJECTED }
        }
    }

    if (rejectingOrder != null) {
        val target = rejectingOrder!!
        AlertDialog(
            onDismissRequest = { rejectingOrder = null },
            title = { Text("رفض الطلب ${target.id}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("يرجى كتابة سبب الرفض ليظهر للتاجر:")
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        placeholder = { Text("مثال: نفدت الكمية هذا الأسبوع") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRejectOrder(target.id, rejectReason)
                        rejectReason = ""
                        rejectingOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error),
                ) {
                    Text("تأكيد الرفض")
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectingOrder = null }) { Text("إلغاء") }
            },
        )
    }

    if (weighingOrder != null) {
        val target = weighingOrder!!
        AlertDialog(
            onDismissRequest = { weighingOrder = null },
            title = { Text("وزن الميزان (الباسكول) والصناديق", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "أدخل الوزن الصافي الفعلي بعد الجني وعدد الصناديق (الكاجوات) لطلبية ${target.id}:",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = actualWeightInput,
                        onValueChange = { actualWeightInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("الوزن الصافي الفعلي (كغ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("farmer_actual_weight_input"),
                    )
                    OutlinedTextField(
                        value = cratesCountInput,
                        onValueChange = { cratesCountInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("عدد الصناديق (الكاجوات)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("farmer_crates_count_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val w = actualWeightInput.toIntOrNull()?.coerceAtLeast(1) ?: target.estimatedWeightKg
                        val c = cratesCountInput.toIntOrNull()?.coerceAtLeast(0) ?: target.cratesCount
                        onUpdateOrderWeight(target.id, w, c)
                        weighingOrder = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("farmer_confirm_weight_btn"),
                ) {
                    Text("حفظ الوزن والصناديق")
                }
            },
            dismissButton = {
                TextButton(onClick = { weighingOrder = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("إلغاء")
                }
            },
        )
    }

    if (transportOrder != null) {
        val target = transportOrder!!
        val weightToUse = target.actualWeightKg ?: target.estimatedWeightKg
        val estimate = remember(target.id, farmerRegion, weightToUse) {
            MoroccanLogisticsCalculator.estimateMoroccanFreight(
                originText = farmerRegion,
                destText = target.locationAr,
                weightKg = weightToUse,
                requiresCooling = true,
            )
        }
        AlertDialog(
            onDismissRequest = { transportOrder = null },
            title = { Text("طلب سائق نقل", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${target.cargoSummaryText()}\nالوزن المعتمد: $weightToUse كغ (${target.cratesCount} صندوق)\nالوجهة: ${target.locationAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDark) cs.primaryContainer.copy(alpha = 0.45f) else PrimarySoft,
                        modifier = Modifier.fillMaxWidth().testTag("freight_estimator_card"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "تقدير تلقائي للمسافة",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                                )
                                Text(
                                    text = "${estimate.distanceKm} كم • ${estimate.etaLabelAr}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                                )
                            }
                            Text(
                                text = estimate.breakdownAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDark) cs.onPrimaryContainer.copy(alpha = 0.85f) else PrimaryHarvest.copy(alpha = 0.85f),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = transportFeeInput,
                        onValueChange = { transportFeeInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("ميزانية النقل المقترحة (درهم)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("transport_fee_input"),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { consolidatedLoad = !consolidatedLoad },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تجميع الحمولة في شاحنة مشتركة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            Text("لتقليل كلفة النقل مع فلاحين بالمنطقة", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        Switch(
                            checked = consolidatedLoad,
                            onCheckedChange = { consolidatedLoad = it },
                            modifier = Modifier.testTag("consolidated_load_switch"),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val fee = transportFeeInput.toDoubleOrNull() ?: estimate.suggestedFeeMad
                        onRequestTransport(target, fee, consolidatedLoad)
                        transportOrder = null
                        selectedTab = IncomingOrdersTab.SHIPPING
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                ) {
                    Text("إرسال لأصحاب النقل")
                }
            },
            dismissButton = {
                TextButton(onClick = { transportOrder = null }) { Text("إلغاء") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "الطلبات الواردة",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
                Text(
                    text = "$newCount طلبات جديدة",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.secondary,
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OrderStageTabChip("جديد ($newCount)", selectedTab == IncomingOrdersTab.NEW) { selectedTab = IncomingOrdersTab.NEW }
                OrderStageTabChip("قيد التجهيز ($prepCount)", selectedTab == IncomingOrdersTab.PREP) { selectedTab = IncomingOrdersTab.PREP }
                OrderStageTabChip("بانتظار النقل ($waitCount)", selectedTab == IncomingOrdersTab.SHIPPING) { selectedTab = IncomingOrdersTab.SHIPPING }
                OrderStageTabChip("مكتمل / ملغي", selectedTab == IncomingOrdersTab.DONE) { selectedTab = IncomingOrdersTab.DONE }
            }
        }

        if (visibleOrders.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(36.dp))
                        Text(
                            text = "لا توجد طلبات في هذا التبويب حالياً",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(visibleOrders, key = { it.id }) { order ->
                IncomingOrderCard(
                    order = order,
                    isDark = isDark,
                    onAccept = { onAcceptOrder(order.id) },
                    onReject = { rejectingOrder = order },
                    onRequestTransport = {
                        val w = order.actualWeightKg ?: order.estimatedWeightKg
                        val est = MoroccanLogisticsCalculator.estimateMoroccanFreight(
                            originText = farmerRegion,
                            destText = order.locationAr,
                            weightKg = w,
                            requiresCooling = true,
                        )
                        transportFeeInput = est.suggestedFeeMad.toInt().toString()
                        consolidatedLoad = order.isConsolidatedLoad
                        transportOrder = order
                    },
                    onRecordWeight = {
                        actualWeightInput = (order.actualWeightKg ?: order.estimatedWeightKg).toString()
                        cratesCountInput = order.cratesCount.toString()
                        weighingOrder = order
                    },
                    onTrack = { onTrackShipment(order) },
                    onWhatsAppTrader = { onWhatsAppTrader(order) },
                    onExportPdf = { onExportOrderPdf(order) },
                )
            }
        }
    }
}

private fun IncomingOrder.cargoSummaryText(): String = itemsSummaryAr

@Composable
private fun OrderStageTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) cs.primary else cs.surfaceContainerLowest,
        border = if (selected) null else BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable { onClick() },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun IncomingOrderCard(
    order: IncomingOrder,
    isDark: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onRequestTransport: () -> Unit,
    onRecordWeight: () -> Unit = {},
    onTrack: () -> Unit,
    onWhatsAppTrader: () -> Unit = {},
    onExportPdf: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val (pillBg, pillFg) = when (order.stage) {
        FarmerOrderStage.NEW, FarmerOrderStage.WAITING_TRANSPORT ->
            (if (isDark) cs.secondaryContainer else WarningSoft) to (if (isDark) cs.onSecondaryContainer else OnWarningSoft)
        FarmerOrderStage.PREPARING, FarmerOrderStage.COMPLETED ->
            (if (isDark) cs.primaryContainer.copy(alpha = 0.55f) else PrimarySoft) to (if (isDark) cs.onPrimaryContainer else PrimaryHarvest)
        FarmerOrderStage.REJECTED ->
            cs.errorContainer to cs.onErrorContainer
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.id, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Text(
                        order.traderNameAr,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(shape = RoundedCornerShape(999.dp), color = pillBg) {
                    Text(
                        text = order.stage.labelAr,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = pillFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(order.itemsSummaryAr, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(15.dp))
                        Text(order.locationAr, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    if (!order.rejectReason.isNullOrBlank()) {
                        Text(
                            text = "سبب الرفض: ${order.rejectReason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.error,
                        )
                    }
                }
            }

            when (order.stage) {
                FarmerOrderStage.NEW -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            formatMadTwoDec(order.totalMad),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.primary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = cs.errorContainer,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable { onReject() },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                    Text("رفض", style = MaterialTheme.typography.labelLarge, color = cs.onErrorContainer)
                                }
                            }
                            Button(
                                onClick = onAccept,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("قبول الطلب", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
                FarmerOrderStage.PREPARING -> {
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                formatMadTwoDec(order.totalMad),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary,
                            )
                            Text(
                                text = "الوزن: ${order.actualWeightKg ?: order.estimatedWeightKg} كغ • الصناديق: ${order.cratesCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = onRecordWeight,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("farmer_weigh_order_${order.id}"),
                            ) {
                                Text("الميزان", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            Button(
                                onClick = onRequestTransport,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("طلب نقل", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
                FarmerOrderStage.WAITING_TRANSPORT -> {
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = order.shipmentNoteAr ?: "تم إرسال طلب شحن إلى أصحاب النقل",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = onTrack,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("تتبع الشحنة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
                FarmerOrderStage.COMPLETED, FarmerOrderStage.REJECTED -> {
                    Text(
                        text = "${if (order.stage == FarmerOrderStage.COMPLETED) "تم التسليم" else "تم الإلغاء"} • ${formatMadTwoDec(order.totalMad)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onWhatsAppTrader,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("farmer_order_whatsapp_${order.id}"),
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("واتساب التاجر", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
                OutlinedButton(
                    onClick = onExportPdf,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("farmer_order_pdf_${order.id}"),
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("وصل الشحن PDF", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

/**
 * Screen 4 (html__16): منصة الفلاح — المحفظة والأرباح
 */
@Composable
fun FarmerWalletTabScreen(
    balanceMad: Double,
    pendingMad: Double,
    transactions: List<WalletTransaction>,
    onWithdrawClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Text(
                text = "المحفظة والأرباح",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
            )
        }

        // Balance Summary Card (deep green primaryContainer)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = if (isDark) cs.primaryContainer else FarmGreenDeep,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "الرصيد المتاح للسحب",
                                style = MaterialTheme.typography.labelMedium,
                                color = FarmGreenFixed,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatMadTwoDec(balanceMad),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = SurfaceLowest,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SurfaceLowest.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = FarmGreenFixed,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceLowest.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = FarmGreenFixed, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "رصيد معلّق (طلبات قيد التوصيل)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SurfaceLowest,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = formatMadTwoDec(pendingMad),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = SurfaceLowest,
                            )
                        }
                    }

                    Button(
                        onClick = onWithdrawClick,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SurfaceLowest,
                            contentColor = PrimaryHarvest,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("farmer_wallet_withdraw_btn"),
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("طلب سحب بنكي", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // Financial Operations Log
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "سجل العمليات المالية",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
                Text(
                    text = "آخر 30 يوماً",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }

        if (transactions.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "لا توجد عمليات مالية مسجلة بعد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                val isPromo = tx.titleAr.contains("ترويج")
                val iconBg = when {
                    tx.isCredit -> if (isDark) cs.primaryContainer.copy(alpha = 0.55f) else PrimarySoft
                    isPromo -> cs.surfaceContainer
                    else -> if (isDark) cs.secondaryContainer else WarningSoft
                }
                val iconFg = when {
                    tx.isCredit -> if (isDark) cs.onPrimaryContainer else PrimaryHarvest
                    isPromo -> cs.onSurfaceVariant
                    else -> if (isDark) cs.onSecondaryContainer else OnWarningSoft
                }
                val iconVec = when {
                    tx.isCredit -> Icons.Rounded.ArrowDownward
                    isPromo -> Icons.Rounded.Campaign
                    else -> Icons.Rounded.AccountBalance
                }
                val amountColor = when {
                    tx.isCredit -> cs.primary
                    isPromo -> cs.error
                    else -> cs.onSurface
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(iconBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(iconVec, contentDescription = null, tint = iconFg, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.titleAr,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${tx.statusAr} • ${tx.dateAr}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${if (tx.isCredit) "+" else "-"}${formatMadTwoDec(tx.amountMad)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = amountColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Screen 5 (html__17): منصة الفلاح — حسابي والإعدادات
 */
@Composable
fun FarmerAccountScreen(
    farmerName: String,
    farmerRegion: String,
    avatarUri: String?,
    selectedLanguage: String,
    darkModeEnabled: Boolean,
    instantNotifsEnabled: Boolean,
    productionModeOnly: Boolean = false,
    isAdminAccount: Boolean = false,
    isRoleLocked: Boolean = false,
    pendingApprovalsCount: Int = 0,
    pendingMessagesCount: Int = 0,
    verificationStatus: VerificationStatus = VerificationStatus.UNVERIFIED,
    isSubmittingVerification: Boolean = false,
    supabaseConfigured: Boolean,
    supabaseSyncing: Boolean,
    supabaseStatusText: String,
    onAvatarPicked: (String) -> Unit,
    onLanguageSelected: (String) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onInstantNotifsChange: (Boolean) -> Unit,
    onProductionModeChange: (Boolean) -> Unit = {},
    onOpenAdminConsole: () -> Unit = {},
    onSubmitVerification: (docTypeAr: String, docNumber: String, uri: String) -> Unit = { _, _, _ -> },
    onSyncSupabase: () -> Unit,
    onOpenMessages: () -> Unit = {},
    onOpenWholesalePrices: () -> Unit = {},
    onOpenColdStorage: () -> Unit = {},
    onOpenDisputes: () -> Unit = {},
    onOpenLegalCndp: () -> Unit = {},
    onOpenGroupBuy: () -> Unit = {},
    onOpenContracts: () -> Unit = {},
    onOpenMachinery: () -> Unit = {},
    onOpenQrPassport: () -> Unit = {},
    onOpenFlashAuctions: () -> Unit = {},
    onOpenReferral: () -> Unit = {},
    onOpenAnnualStatement: () -> Unit = {},
    simpleVoiceModeEnabled: Boolean = false,
    onSimpleVoiceModeChange: (Boolean) -> Unit = {},
    onOpenSupport: () -> Unit,
    onSignOut: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val context = LocalContext.current
    var showLangMenu by remember { mutableStateOf(false) }
    var showVerifyDialog by remember { mutableStateOf(false) }
    var docNumberInput by remember { mutableStateOf("MA-ONSSA-4491") }
    var pickedDocUri by remember { mutableStateOf<String?>(null) }
    val avatarBitmap = rememberUriImageBitmap(avatarUri)

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onAvatarPicked(uri.toString())
    }
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) pickedDocUri = uri.toString()
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onInstantNotifsChange(granted)
    }

    if (showVerifyDialog) {
        AlertDialog(
            onDismissRequest = { showVerifyDialog = false },
            title = { Text("توثيق شهادة ONSSA للتعاونية", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = docNumberInput,
                        onValueChange = { docNumberInput = it },
                        label = { Text("رقم الاعتماد / السجل الفلاحي") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = {
                            docPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("farmer_pick_onssa_doc_btn"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (pickedDocUri != null) "تم اختيار صورة الوثيقة ✓" else "اختيار صورة الشهادة")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitVerification("شهادة ONSSA للتعاونية", docNumberInput, pickedDocUri.orEmpty())
                        showVerifyDialog = false
                    },
                    enabled = !isSubmittingVerification,
                    modifier = Modifier.testTag("farmer_submit_onssa_btn"),
                ) {
                    Text(if (isSubmittingVerification) "جاري الرفع..." else "إرسال للمراجعة")
                }
            },
            dismissButton = {
                TextButton(onClick = { showVerifyDialog = false }) { Text("إلغاء") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("farmer_account_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Profile & ONSSA card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(if (isDark) cs.primaryContainer.copy(alpha = 0.5f) else PrimarySoft)
                                .clickable {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                                .testTag("farmer_account_avatar"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (avatarBitmap != null) {
                                Image(
                                    bitmap = avatarBitmap,
                                    contentDescription = "صورة الفلاح",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.Person,
                                    contentDescription = "تغيير الصورة",
                                    tint = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = farmerName.ifBlank { "تعاونية سوس الفلاحية" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = farmerRegion,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isRoleLocked) {
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = cs.secondaryContainer,
                                    modifier = Modifier.testTag("farmer_role_locked_badge"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = cs.onSecondaryContainer, modifier = Modifier.size(12.dp))
                                        Text("دور الفلاح مقفول (وضع الإنتاج)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSecondaryContainer)
                                    }
                                }
                            }
                        }
                    }

                    val badgeBg = when (verificationStatus) {
                        VerificationStatus.VERIFIED -> if (isDark) cs.primaryContainer.copy(alpha = 0.5f) else PrimarySoft
                        VerificationStatus.PENDING -> WarningSoft
                        VerificationStatus.REJECTED -> cs.errorContainer
                        VerificationStatus.UNVERIFIED -> cs.surfaceContainerHigh
                    }
                    val badgeFg = when (verificationStatus) {
                        VerificationStatus.VERIFIED -> if (isDark) cs.onPrimaryContainer else PrimaryHarvest
                        VerificationStatus.PENDING -> OnWarningSoft
                        VerificationStatus.REJECTED -> cs.onErrorContainer
                        VerificationStatus.UNVERIFIED -> cs.onSurfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = badgeBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = verificationStatus != VerificationStatus.VERIFIED) {
                                showVerifyDialog = true
                            }
                            .testTag("farmer_onssa_status_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = badgeFg,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "توثيق ONSSA: ${verificationStatus.labelAr}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = badgeFg,
                                )
                            }
                            if (verificationStatus != VerificationStatus.VERIFIED) {
                                Text(
                                    text = "رفع وثيقة",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = badgeFg,
                                )
                            } else {
                                Text(
                                    text = "معتمد",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = badgeFg,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Prominent Direct Farmer Messaging & Chat Button
        item {
            Surface(
                onClick = onOpenMessages,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .testTag("farmer_account_messages_button"),
                shape = RoundedCornerShape(16.dp),
                color = if (isDark) cs.primaryContainer else PrimarySoft,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(cs.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Forum, contentDescription = null, tint = cs.onPrimary)
                        }
                        Column {
                            Text(
                                "المراسلات والدردشة المباشرة",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                            )
                            Text(
                                "التواصل مع التجار والناقلين وعروض الأسعار",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDark) cs.onPrimaryContainer.copy(alpha = 0.85f) else cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (pendingMessagesCount > 0) {
                            Surface(shape = RoundedCornerShape(999.dp), color = cs.primary) {
                                Text(
                                    text = "$pendingMessagesCount",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            contentDescription = null,
                            tint = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                        )
                    }
                }
            }
        }

        // Grouped Settings Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Column {
                    // Language
                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable { showLangMenu = true }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Rounded.Language, contentDescription = null, tint = cs.primary)
                                Text("اللغة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(selectedLanguage, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                            }
                        }
                        DropdownMenu(expanded = showLangMenu, onDismissRequest = { showLangMenu = false }) {
                            listOf("العربية", "Français", "Tamazight").forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text(lang) },
                                    onClick = {
                                        onLanguageSelected(lang)
                                        showLangMenu = false
                                    },
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    // Dark Mode Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = cs.primary)
                            Text("الوضع الليلي", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Switch(
                            checked = darkModeEnabled,
                            onCheckedChange = onDarkModeChange,
                            modifier = Modifier.testTag("farmer_dark_mode_switch"),
                        )
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    // Instant Order Notifications Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = cs.primary)
                            Text(
                                "إشعارات الطلبات الفورية",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Switch(
                            checked = instantNotifsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !FellahSystemNotifier.hasNotificationPermission(context)) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onInstantNotifsChange(enabled)
                                }
                            },
                            modifier = Modifier.testTag("farmer_notifs_switch"),
                        )
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    // Production Mode Only Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = cs.primary)
                            Text(
                                "وضع الإنتاج (بيانات حية فقط)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Switch(
                            checked = productionModeOnly,
                            onCheckedChange = onProductionModeChange,
                            modifier = Modifier.testTag("farmer_production_mode_switch"),
                        )
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    // Supabase Sync Status
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clickable { onSyncSupabase() }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = cs.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "المزامنة مع Supabase",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurface,
                                )
                                Text(
                                    text = if (supabaseSyncing) "جاري المزامنة..." else supabaseStatusText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (supabaseConfigured) (if (isDark) cs.primaryContainer.copy(alpha = 0.5f) else PrimarySoft) else cs.errorContainer,
                        ) {
                            Text(
                                text = if (supabaseSyncing) "..." else if (supabaseConfigured) "متصل" else "غير متصل",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (supabaseConfigured) (if (isDark) cs.onPrimaryContainer else PrimaryHarvest) else cs.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    // Support & Help
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenSupport() }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = cs.primary)
                            Text("الدعم والمساعدة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenWholesalePrices() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("farmer_open_wholesale_prices_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Insights, contentDescription = null, tint = cs.primary)
                            Text("أسعار أسواق الجملة اليومية", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenColdStorage() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("farmer_open_cold_storage_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = cs.primary)
                            Text("محطات التبريد والتلفيف (Frigo)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenDisputes() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("farmer_open_disputes_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Gavel, contentDescription = null, tint = ErrorRed)
                            Text("إدارة النزاعات وحماية الضمان", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenLegalCndp() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("farmer_open_legal_cndp_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = cs.primary)
                            Text("الخصوصية والقانون 09-08 (CNDP)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenGroupBuy() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("farmer_open_group_buy_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = cs.primary)
                            Text("الشراء الجماعي للمدخلات", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenContracts() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("farmer_open_contracts_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Handshake, contentDescription = null, tint = cs.primary)
                            Text("العقود الموسمية (قبل الحصاد)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenMachinery() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("farmer_open_machinery_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Agriculture, contentDescription = null, tint = cs.primary)
                            Text("الماكينة والكراء الفلاحي", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenQrPassport() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("farmer_open_qr_passport_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = cs.primary)
                            Text("بطاقة التتبع QR وجودة ONSSA", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenFlashAuctions() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("farmer_open_flash_auctions_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = ErrorRed)
                            Text("المزاد اليومي السريع (6 ساعات)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenAnnualStatement() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("farmer_open_annual_statement_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = cs.primary)
                            Text("كشف الحساب السنوي والفواتير", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenReferral() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("farmer_open_referral_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = HarvestGold)
                            Text("سفير فلاح ماركت (الإحالة)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = cs.primary)
                            Text("وضع الصوت والملاحة المبسطة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Switch(
                            checked = simpleVoiceModeEnabled,
                            onCheckedChange = onSimpleVoiceModeChange,
                            modifier = Modifier.testTag("farmer_simple_voice_mode_switch"),
                        )
                    }

                    if (isAdminAccount || !productionModeOnly) {
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable { onOpenAdminConsole() }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("farmer_open_admin_console_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = cs.primary)
                                Text(
                                    text = if (isAdminAccount) "لوحة الإدارة والموافقات" else "معاينة لوحة الإدارة",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurface,
                                )
                            }
                            if (pendingApprovalsCount > 0) {
                                Surface(shape = RoundedCornerShape(999.dp), color = cs.primaryContainer) {
                                    Text("$pendingApprovalsCount", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onPrimaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            } else {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Isolated Logout Button
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable { onSignOut() }
                    .testTag("farmer_logout_button"),
                shape = RoundedCornerShape(14.dp),
                color = cs.errorContainer,
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 14.dp),
                ) {
                    Icon(Icons.Rounded.Logout, contentDescription = null, tint = cs.onErrorContainer, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "تسجيل الخروج",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onErrorContainer,
                    )
                }
            }
        }
    }
}

