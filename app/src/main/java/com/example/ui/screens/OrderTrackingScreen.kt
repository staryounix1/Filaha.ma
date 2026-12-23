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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FellahOrder
import com.example.model.OrderStatus
import com.example.state.formatMad
import com.example.ui.components.TraderSubTopBar
import com.example.ui.theme.HarvestGold

/**
 * Trader Screen 11 (html__24): تتبع الشحنة الحية.
 */
@Composable
fun OrderTrackingScreen(
    order: FellahOrder,
    onBack: () -> Unit,
    onCallDriver: () -> Unit,
    onCallFarmer: () -> Unit = {},
    onMessageDriver: () -> Unit,
    onViewFullRoute: () -> Unit = {},
    onConfirmDelivery: () -> Unit = {},
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val isCompleted = order.status == OrderStatus.COMPLETED
    val isCancelled = order.status == OrderStatus.CANCELLED
    val isDelivering = order.status == OrderStatus.DELIVERING

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        TraderSubTopBar(
            title = "تتبع الشحنة الحية",
            subtitle = order.id,
            badgeText = when (order.status) {
                OrderStatus.DELIVERING -> "في الطريق"
                OrderStatus.PROCESSING -> "قيد التحضير"
                OrderStatus.COMPLETED -> "تم التسليم"
                OrderStatus.CANCELLED -> "ملغية"
            },
            badgeContainerColor = when (order.status) {
                OrderStatus.DELIVERING -> cs.secondaryContainer
                OrderStatus.COMPLETED -> cs.primary.copy(alpha = 0.14f)
                OrderStatus.CANCELLED -> cs.errorContainer
                OrderStatus.PROCESSING -> cs.tertiaryContainer
            },
            badgeContentColor = when (order.status) {
                OrderStatus.DELIVERING -> cs.onSecondaryContainer
                OrderStatus.COMPLETED -> cs.primary
                OrderStatus.CANCELLED -> cs.onErrorContainer
                OrderStatus.PROCESSING -> cs.onTertiaryContainer
            },
            onBack = onBack,
            actionIcon = Icons.Rounded.SupportAgent,
            onAction = onMessageDriver,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Shipment Vertical Route Timeline (html__24)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("مسار الشحنة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("الوصول: ${order.etaLabel ?: "اليوم 16:30"}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                    }

                    if (isCancelled) {
                        Surface(shape = RoundedCornerShape(12.dp), color = cs.errorContainer, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Cancel, contentDescription = null, tint = cs.onErrorContainer)
                                Text(
                                    text = if (!order.cancelReason.isNullOrBlank()) "تم إلغاء الطلب — ${order.cancelReason}" else "تم إلغاء هذا الطلب",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onErrorContainer,
                                )
                            }
                        }
                    } else {
                        VerticalStepRow(
                            title = "تم تجهيز المحصول وتحميله",
                            subtitle = order.sellerAr,
                            done = true,
                            active = order.status == OrderStatus.PROCESSING,
                            showConnector = true,
                        )
                        VerticalStepRow(
                            title = "الشاحنة في الطريق إليك",
                            subtitle = if (isDelivering) "شاحنة مبردة • على بعد 18 كم" else if (isCompleted) "اكتمل العبور" else "بانتظار الانطلاق",
                            done = isCompleted,
                            active = isDelivering,
                            showConnector = true,
                        )
                        VerticalStepRow(
                            title = "تم التسليم في المخزن",
                            subtitle = if (isCompleted) "تم تأكيد الاستلام بنجاح" else "عند الوصول والتوقيع",
                            done = isCompleted,
                            active = false,
                            showConnector = false,
                        )
                    }
                }
            }

            // Map Preview + Full Route trigger
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, cs.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(20.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_delivery_map),
                    contentDescription = "خريطة مسار الشحنة",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                FilledTonalButton(
                    onClick = onViewFullRoute,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .heightIn(min = 48.dp)
                        .testTag("tracking_full_route_button"),
                ) {
                    Icon(Icons.Rounded.Route, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("عرض المسار الكامل للشحنة", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }

            // Driver & Communication Card (html__24)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("بيانات السائق والتواصل", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_courier_avatar),
                            contentDescription = "كريم المنصوري",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, cs.primary, CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("كريم المنصوري", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            Text("شاحنة مبردة • 48-أ-91204", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = HarvestGold, modifier = Modifier.size(16.dp))
                            Text("4.9", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onCallDriver,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, cs.primary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tracking_call_driver"),
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اتصال بالسائق", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                        }
                        OutlinedButton(
                            onClick = onCallFarmer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tracking_call_farmer"),
                        ) {
                            Icon(Icons.Rounded.Agriculture, contentDescription = null, tint = cs.onSurface, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اتصال بالفلاح", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        }
                    }
                }
            }

            // Order Summary
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ملخص الشحنة (${order.itemsCountLabel})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    Text(order.itemsSummaryAr, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f), modifier = Modifier.padding(vertical = 4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الإجمالي", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text(formatMad(order.totalMad), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = cs.primary)
                    }
                }
            }

            // Confirm Delivery CTA (html__24)
            if (!isCancelled) {
                Button(
                    onClick = onConfirmDelivery,
                    enabled = !isCompleted,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("tracking_confirm_delivery_button"),
                ) {
                    Icon(if (isCompleted) Icons.Rounded.Verified else Icons.Rounded.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isCompleted) "تم تأكيد استلام الشحنة ✓" else "تأكيد استلام الشحنة",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalStepRow(
    title: String,
    subtitle: String,
    done: Boolean,
    active: Boolean,
    showConnector: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    val dotColor = when {
        done -> cs.primary
        active -> cs.secondaryContainer
        else -> cs.surfaceContainerHigh
    }
    val iconColor = when {
        done -> cs.onPrimary
        active -> cs.onSecondaryContainer
        else -> cs.onSurfaceVariant
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(dotColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (done) Icons.Rounded.Check else if (active) Icons.Rounded.LocalShipping else Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(16.dp),
                )
            }
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(22.dp)
                        .background(if (done) cs.primary else cs.outlineVariant),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (done || active) FontWeight.Bold else FontWeight.Medium),
                color = if (done || active) cs.onSurface else cs.onSurfaceVariant,
            )
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
    }
}
