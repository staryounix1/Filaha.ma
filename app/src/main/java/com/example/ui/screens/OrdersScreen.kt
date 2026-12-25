package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.FellahOrder
import com.example.model.OrderStatus
import com.example.model.OrdersModalTab
import com.example.state.formatMad
import com.example.ui.components.FellahSearchBar

/**
 * Trader Screen 4 (html__20): طلباتي (My Orders with Search, 5 Status Filters, Invoice PDF, Track, Cancel, Reorder & Rate).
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
    val cs = MaterialTheme.colorScheme
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(orders, selectedFilter, searchQuery) {
        orders.filter { order ->
            val matchesStatus = selectedFilter == null || order.status == selectedFilter
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                order.id.contains(q, ignoreCase = true) ||
                order.sellerAr.contains(q, ignoreCase = true) ||
                order.itemsSummaryAr.contains(q, ignoreCase = true)
            matchesStatus && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "طلباتي",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface,
                )
                TextButton(
                    onClick = onOpenSupport,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("المساعدة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }

        item {
            FellahSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "ابحث برقم الطلب أو اسم الفلاح...",
                modifier = Modifier.testTag("orders_search_bar"),
            )
        }

        item {
            val filters: List<Pair<OrderStatus?, String>> = listOf(
                null to "الكل (${orders.size})",
                OrderStatus.PROCESSING to "قيد المعالجة",
                OrderStatus.DELIVERING to "قيد التوصيل",
                OrderStatus.COMPLETED to "مكتملة",
                OrderStatus.CANCELLED to "ملغية",
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { (status, label) ->
                    val selected = selectedFilter == status
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(status) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("orders_filter_${status?.name ?: "ALL"}"),
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(36.dp))
                        Text("لا توجد طلبات مطابقة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                TraderOrderCard(
                    order = order,
                    onTrack = { onTrackOrder(order) },
                    onInvoice = { onOpenOrderModal(order, OrdersModalTab.INVOICE) },
                    onCancel = { onOpenOrderModal(order, OrdersModalTab.CANCEL) },
                    onRate = { onOpenOrderModal(order, OrdersModalTab.RATE) },
                    onReorder = { onReorder(order) },
                )
            }
        }
    }
}

@Composable
private fun TraderOrderCard(
    order: FellahOrder,
    onTrack: () -> Unit,
    onInvoice: () -> Unit,
    onCancel: () -> Unit,
    onRate: () -> Unit,
    onReorder: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val (statusBg, statusFg) = when (order.status) {
        OrderStatus.DELIVERING -> cs.secondaryContainer to cs.onSecondaryContainer
        OrderStatus.PROCESSING -> cs.tertiaryContainer to cs.onTertiaryContainer
        OrderStatus.COMPLETED -> cs.primary.copy(alpha = 0.14f) to cs.primary
        OrderStatus.CANCELLED -> cs.errorContainer to cs.onErrorContainer
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.id, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    Text("${order.sellerAr} • ${order.dateLabel}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
                Surface(shape = RoundedCornerShape(999.dp), color = statusBg) {
                    Text(
                        text = order.status.labelAr,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(order.itemsSummaryAr, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(order.itemsCountLabel, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Text(formatMad(order.totalMad), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = cs.primary)
                    }
                    if (!order.deliveryPin.isNullOrBlank() && order.status in setOf(OrderStatus.PROCESSING, OrderStatus.DELIVERING)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = cs.primary.copy(alpha = 0.12f),
                            modifier = Modifier.padding(top = 4.dp).testTag("order_pin_badge_${order.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = cs.primary, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "رمز التسليم للسائق: ${order.deliveryPin}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.primary,
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (order.status) {
                    OrderStatus.DELIVERING -> {
                        Button(
                            onClick = onTrack,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("order_track_${order.id}"),
                        ) {
                            Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تتبع الشحنة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        FilledTonalButton(
                            onClick = onInvoice,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("order_invoice_${order.id}"),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("فاتورة PDF", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }

                    OrderStatus.PROCESSING -> {
                        OutlinedButton(
                            onClick = onTrack,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, cs.primary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("order_track_${order.id}"),
                        ) {
                            Text("تتبع", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                        }
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, cs.error.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("order_cancel_${order.id}"),
                        ) {
                            Text("إلغاء الطلب", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.error)
                        }
                        IconButton(
                            onClick = onInvoice,
                            modifier = Modifier.size(48.dp).testTag("order_invoice_${order.id}"),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "فاتورة PDF", tint = cs.primary)
                        }
                    }

                    OrderStatus.COMPLETED, OrderStatus.CANCELLED -> {
                        Button(
                            onClick = onReorder,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("order_reorder_${order.id}"),
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إعادة الطلب", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        OutlinedButton(
                            onClick = onRate,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("order_rate_${order.id}"),
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (order.ratingGiven != null) "تقييم (${order.ratingGiven}/5)" else "تقييم الطلب", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        }
                        IconButton(
                            onClick = onInvoice,
                            modifier = Modifier.size(48.dp).testTag("order_invoice_${order.id}"),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "فاتورة PDF", tint = cs.primary)
                        }
                    }
                }
            }
        }
    }
}
