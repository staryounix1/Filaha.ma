package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FellahOrder
import com.example.model.OrderStatus
import com.example.state.formatMad
import com.example.ui.components.FellahSubHeader
import com.example.ui.theme.*

/**
 * Screen fellah_market_12: Live Order Tracking Screen.
 */
@Composable
fun OrderTrackingScreen(
    order: FellahOrder,
    onBack: () -> Unit,
    onCallDriver: () -> Unit,
    onMessageDriver: () -> Unit,
    onViewFullRoute: () -> Unit = {},
) {
    BackHandler { onBack() }

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = {
            FellahSubHeader(
                title = "تتبع طلبك",
                onBack = onBack,
                actionIcon = Icons.Rounded.SupportAgent,
                actionDescription = "دعم الطلب",
                onAction = onMessageDriver,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Order status + Timeline Stepper Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceLowest,
                border = BorderStroke(1.dp, CardBorderSage),
                shadowElevation = 2.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("رقم الطلب: ${order.id}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                            Text("الوصول التقديري: ${order.etaLabel ?: "12 دقيقة"}", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                        }
                        Surface(shape = RoundedCornerShape(999.dp), color = HarvestGold.copy(alpha = 0.2f)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = HarvestTertiary, modifier = Modifier.size(16.dp))
                                Text(order.status.labelAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = HarvestTertiary)
                            }
                        }
                    }

                    // 4-step Horizontal Timeline synced with real order.status
                    val statusRank = when (order.status) {
                        OrderStatus.PROCESSING -> 1
                        OrderStatus.DELIVERING -> 2
                        OrderStatus.COMPLETED -> 4
                        OrderStatus.CANCELLED -> -1
                    }
                    if (statusRank == -1) {
                        Surface(shape = RoundedCornerShape(12.dp), color = ErrorContainerLight, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Cancel, contentDescription = null, tint = ErrorRed)
                                Text(
                                    text = if (!order.cancelReason.isNullOrBlank()) "تم إلغاء الطلب — ${order.cancelReason}" else "تم إلغاء هذا الطلب",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = OnErrorContainerDark,
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                        ) {
                            TimelineStep("تم التأكيد", order.dateLabel.take(10), Icons.Rounded.Check, done = statusRank >= 1, active = false, Modifier.weight(1f))
                            TimelineConnector(active = statusRank >= 1)
                            TimelineStep("التحضير", if (statusRank >= 2) "مكتمل" else "جاري", Icons.Rounded.Inventory2, done = statusRank >= 2, active = statusRank == 1, Modifier.weight(1f))
                            TimelineConnector(active = statusRank >= 2)
                            TimelineStep("التوصيل", if (statusRank >= 4) "مكتمل" else if (statusRank == 2) "الآن" else "--:--", Icons.Rounded.TwoWheeler, done = statusRank >= 4, active = statusRank == 2, Modifier.weight(1f))
                            TimelineConnector(active = statusRank >= 4)
                            TimelineStep("التسليم", if (statusRank >= 4) "تم" else "--:--", Icons.Rounded.Home, done = statusRank >= 4, active = false, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Delivery Map Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, CardBorderSage, RoundedCornerShape(20.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_delivery_map),
                    contentDescription = "خريطة التوصيل",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = SurfaceLowest.copy(alpha = 0.94f),
                    shadowElevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = HarvestOrange, modifier = Modifier.size(16.dp))
                        Text("الوصول خلال 12 دقيقة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                    }
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = FarmGreenPrimary.copy(alpha = 0.95f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Eco, contentDescription = null, tint = FarmGreenFixed, modifier = Modifier.size(16.dp))
                        Text("تعاونية الفلاح ← منزلك", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SurfaceLowest)
                    }
                }
            }

            OutlinedButton(
                onClick = onViewFullRoute,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, FarmGreenPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.Route, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("عرض المسار الكامل للشحنة", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
            }

            // Courier Contact Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceLowest,
                border = BorderStroke(1.dp, CardBorderSage),
                shadowElevation = 2.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_courier_avatar),
                            contentDescription = "أحمد العلوي سائق التوصيل",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .border(2.dp, FarmGreenPrimary, CircleShape),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("أحمد العلوي", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(16.dp))
                            }
                            Text("سائق معتمد - فلاح ماركت", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = HarvestGold, modifier = Modifier.size(15.dp))
                                Text("4.9 (245 تقييم)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onCallDriver,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                            modifier = Modifier.weight(1f).height(46.dp),
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اتصال", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onMessageDriver,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.5.dp, FarmGreenPrimary),
                            modifier = Modifier.weight(1f).height(46.dp),
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("دعم الطلب", style = MaterialTheme.typography.labelLarge, color = FarmGreenPrimary)
                        }
                    }
                }
            }

            // Order Items & Payment Breakdown
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceLowest,
                border = BorderStroke(1.dp, CardBorderSage),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("تفاصيل الطلب (${order.itemsCountLabel})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                    order.items.forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = item.imageRes),
                                contentDescription = item.nameAr,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(item.nameAr, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                            Text(item.qtyLabel, style = MaterialTheme.typography.labelMedium, color = FarmGreenPrimary)
                        }
                    }
                    HorizontalDivider(color = CardBorderSage)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("المجموع الفرعي:", style = MaterialTheme.typography.bodySmall, color = OutlineSage)
                        Text(formatMad(order.subtotalMad), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("رسوم التوصيل:", style = MaterialTheme.typography.bodySmall, color = OutlineSage)
                        Text(formatMad(order.deliveryFeeMad), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                    }
                    if (order.discountMad > 0) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("خصم المحصول الخاص:", style = MaterialTheme.typography.bodySmall, color = OutlineSage)
                            Text("- ${formatMad(order.discountMad)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = EmeraldVerified)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("المجموع الكلي:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(formatMad(order.totalMad), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = FarmGreenPrimary)
                    }
                    Text("طريقة الأداء: ${order.paymentLabel}", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                }
            }

            // Thank you footer
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = FarmGreenPrimary.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = FarmGreenPrimary)
                    Column {
                        Text("شكراً لاختيارك Fellah-Market", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
                        Text("نتمنى لك استهلاكاً صحياً ومحصولاً طازجاً!", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariantOlive)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineStep(
    label: String,
    time: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    done: Boolean,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = when {
        done -> FarmGreenPrimary
        active -> HarvestGold
        else -> SurfaceHigh
    }
    val iconTint = when {
        done -> SurfaceLowest
        active -> OnSurfaceCharcoal
        else -> OutlineSage
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (active) HarvestGold.copy(alpha = 0.25f) else androidx.compose.ui.graphics.Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (done || active) OnSurfaceCharcoal else OutlineSage, maxLines = 1)
        Text(time, style = MaterialTheme.typography.labelSmall, color = OutlineSage, maxLines = 1)
    }
}

@Composable
private fun TimelineConnector(active: Boolean) {
    Box(
        modifier = Modifier
            .padding(top = 16.dp)
            .width(14.dp)
            .height(2.5.dp)
            .background(if (active) FarmGreenPrimary else CardBorderSage),
    )
}
