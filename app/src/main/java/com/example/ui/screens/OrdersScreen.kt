package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.FellahOrder
import com.example.model.OrderStatus
import com.example.model.OrdersModalTab
import com.example.state.formatMad
import com.example.ui.components.FellahSearchBar
import com.example.ui.components.VerifiedFarmChip
import com.example.ui.theme.*

/**
 * Screen fellah_market_1: Orders List Screen.
 */
@Composable
fun OrdersScreen(
    orders: List<FellahOrder>,
    selectedFilter: OrderStatus?,
    onSelectFilter: (OrderStatus?) -> Unit,
    onTrackOrder: (FellahOrder) -> Unit,
    onReorder: (FellahOrder) -> Unit,
    onOpenSupport: () -> Unit,
    onOpenOrderModal: (FellahOrder, OrdersModalTab) -> Unit = { _, _ -> },
) {
    var query by remember { mutableStateOf("") }
    val filtered = orders.filter { o ->
        val matchesStatus = selectedFilter == null || o.status == selectedFilter
        val matchesQuery = query.isBlank() || o.id.contains(query, ignoreCase = true) || o.itemsSummaryAr.contains(query)
        matchesStatus && matchesQuery
    }

    val statusTabs = listOf<Pair<OrderStatus?, String>>(
        null to "الكل (${orders.size})",
        OrderStatus.DELIVERING to "قيد التوصيل (${orders.count { it.status == OrderStatus.DELIVERING }})",
        OrderStatus.PROCESSING to "قيد المعالجة (${orders.count { it.status == OrderStatus.PROCESSING }})",
        OrderStatus.COMPLETED to "مكتملة (${orders.count { it.status == OrderStatus.COMPLETED }})",
        OrderStatus.CANCELLED to "ملغية (${orders.count { it.status == OrderStatus.CANCELLED }})",
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceCanvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            FellahSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "ابحث برقم الطلب أو اسم المنتج...",
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(statusTabs) { (status, label) ->
                    val selected = selectedFilter == status
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) FarmGreenPrimary else SurfaceLowest,
                        border = BorderStroke(1.dp, if (selected) FarmGreenPrimary else CardBorderSage),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clickable { onSelectFilter(status) }
                            .testTag("order_filter_${status?.name?.lowercase() ?: "all"}"),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) SurfaceLowest else OnSurfaceCharcoal,
                            )
                        }
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { order ->
            OrderCard(
                order = order,
                onTrackClick = { onTrackOrder(order) },
                onReorderClick = { onReorder(order) },
                onOpenModal = { tab -> onOpenOrderModal(order, tab) },
            )
        }

        // Freshness Guarantee Banner
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = FarmGreenPrimary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, FarmGreenPrimary.copy(alpha = 0.25f)),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = FarmGreenPrimary)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("ضمان النضارة والجودة بنسبة 100%", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
                        Text(
                            "محصولك يصلك طازجاً من الضيعة إلى باب بيتك. في حال عدم مطابقة أي صنف لمعايير النضارة، يمكنك طلب الاستبدال أو استرجاع المبلغ خلال ساعتين من الاستلام.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariantOlive,
                        )
                    }
                }
            }
        }

        // Support CTA Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSupport() },
                shape = RoundedCornerShape(20.dp),
                color = SurfaceLowest,
                border = BorderStroke(1.dp, CardBorderSage),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(HarvestGold.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = HarvestTertiary)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("هل تحتاج لمساعدة في طلبك؟", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                            Text("فريق الدعم الفلاحي متواجد 24/7", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                        }
                    }
                    Button(
                        onClick = onOpenSupport,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FarmGreenPrimary),
                    ) {
                        Text("تواصل معنا", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderCard(
    order: FellahOrder,
    onTrackClick: () -> Unit,
    onReorderClick: () -> Unit,
    onOpenModal: (OrdersModalTab) -> Unit,
) {
    val badgeColor = when (order.status) {
        OrderStatus.DELIVERING -> HarvestGold
        OrderStatus.PROCESSING -> LoamSecondary
        OrderStatus.COMPLETED -> EmeraldVerified
        OrderStatus.CANCELLED -> CrimsonBadge
    }
    val statusIcon = when (order.status) {
        OrderStatus.DELIVERING -> Icons.Rounded.LocalShipping
        OrderStatus.PROCESSING -> Icons.Rounded.HourglassTop
        OrderStatus.COMPLETED -> Icons.Rounded.CheckCircle
        OrderStatus.CANCELLED -> Icons.Rounded.Cancel
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, CardBorderSage),
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(999.dp), color = badgeColor.copy(alpha = 0.14f)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(statusIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(15.dp))
                        Text(order.status.labelAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = badgeColor)
                    }
                }
                Text("رقم الطلب ${order.id}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
            }

            if (order.etaLabel != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = HarvestOrange, modifier = Modifier.size(15.dp))
                    Text("موعد الوصول المقدر: ${order.etaLabel}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = HarvestOrange)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = OutlineSage, modifier = Modifier.size(14.dp))
                Text(order.dateLabel, style = MaterialTheme.typography.bodySmall, color = OutlineSage)
            }

            Text(order.itemsCountLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
            Text(order.itemsSummaryAr, style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantOlive)

            VerifiedFarmChip(text = order.sellerAr)

            if (order.ratingGiven != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = HarvestGold, modifier = Modifier.size(16.dp))
                    Text("تم تقييم الجودة (${order.ratingGiven}/5)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = HarvestTertiary)
                }
            }

            HorizontalDivider(color = CardBorderSage)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("المجموع الإجمالي:", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                    Text(formatMad(order.totalMad), style = MaterialTheme.typography.titleLarge, color = FarmGreenPrimary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (order.status == OrderStatus.DELIVERING || order.status == OrderStatus.PROCESSING) {
                        Button(
                            onClick = onTrackClick,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                            modifier = Modifier.testTag("track_order_${order.id}"),
                        ) {
                            Icon(Icons.Rounded.NearMe, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تتبع الشحنة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    } else {
                        Button(
                            onClick = onReorderClick,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إعادة الطلب", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SurfaceLowSheet,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onOpenModal(OrdersModalTab.INVOICE) },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = PrimaryHarvest, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("الفاتورة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = WarningSoft,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onOpenModal(OrdersModalTab.RATE) },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = SecondaryAmber, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تقييم", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnWarningSoft)
                    }
                }
                if (order.status != OrderStatus.CANCELLED && order.status != OrderStatus.COMPLETED) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ErrorContainerLight,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onOpenModal(OrdersModalTab.CANCEL) },
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Cancel, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إلغاء", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ErrorRed)
                        }
                    }
                }
            }
        }
    }
}
