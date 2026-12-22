package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BadgeStyle
import com.example.model.CartItem
import com.example.model.DeliveryMethod
import com.example.state.formatMad
import com.example.ui.components.ProductBadgePill
import com.example.ui.components.QuantityStepper
import com.example.ui.theme.*

/**
 * Screen fellah_market_7: Shopping Cart & Checkout Summary.
 */
@Composable
fun CartScreen(
    cartItems: List<CartItem>,
    selectedDelivery: DeliveryMethod,
    subtotalMad: Double,
    discountMad: Double,
    totalMad: Double,
    onToggleSelect: (String) -> Unit,
    onQuantityChange: (String, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onSelectDelivery: (DeliveryMethod) -> Unit,
    onCheckout: () -> Unit,
    onBrowseCatalog: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceCanvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = FarmGreenPrimary)
                    Text("سلة التسوق", style = MaterialTheme.typography.headlineMedium, color = OnSurfaceCharcoal)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = FarmGreenPrimary.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = "${cartItems.size} منتجات",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = FarmGreenPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }

        if (cartItems.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceLowest,
                    border = BorderStroke(1.dp, CardBorderSage),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(SurfaceLow),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.RemoveShoppingCart, contentDescription = null, tint = OutlineSage, modifier = Modifier.size(34.dp))
                        }
                        Text("سلة التسوق فارغة حالياً", style = MaterialTheme.typography.titleMedium, color = OnSurfaceCharcoal)
                        Text("تصفح أحدث المحاصيل الطازجة مباشرة من مزارع المغرب", style = MaterialTheme.typography.bodySmall, color = OutlineSage)
                        Button(
                            onClick = onBrowseCatalog,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                        ) {
                            Text("تصفح السوق")
                        }
                    }
                }
            }
        } else {
            items(cartItems, key = { it.product.id }) { item ->
                CartItemCard(
                    item = item,
                    onToggleSelect = { onToggleSelect(item.product.id) },
                    onDecrement = { onQuantityChange(item.product.id, -1) },
                    onIncrement = { onQuantityChange(item.product.id, 1) },
                    onRemove = { onRemoveItem(item.product.id) },
                )
            }

            // Delivery Method Selector
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceLowest,
                    border = BorderStroke(1.dp, CardBorderSage),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = FarmGreenPrimary)
                            Column {
                                Text("طريقة التوصيل", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                                Text("اختر الطريقة الأنسب لك", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                            }
                        }
                        DeliveryMethod.entries.forEach { method ->
                            val isSelected = selectedDelivery == method
                            val icon = when (method) {
                                DeliveryMethod.PICKUP -> Icons.Rounded.Storefront
                                DeliveryMethod.STANDARD -> Icons.Rounded.LocalShipping
                                DeliveryMethod.EXPRESS -> Icons.Rounded.Moped
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectDelivery(method) }
                                    .testTag("delivery_${method.name.lowercase()}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) FarmGreenPrimary.copy(alpha = 0.08f) else SurfaceLow,
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) FarmGreenPrimary else CardBorderSage),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) FarmGreenPrimary else SurfaceLowest),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(icon, contentDescription = null, tint = if (isSelected) SurfaceLowest else FarmGreenPrimary, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(method.titleAr, style = MaterialTheme.typography.titleSmall, color = OnSurfaceCharcoal)
                                            if (method.badgeAr != null) {
                                                Surface(shape = RoundedCornerShape(999.dp), color = HarvestGold) {
                                                    Text(
                                                        method.badgeAr,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = OnSurfaceCharcoal,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(method.subtitleAr, style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                                    }
                                    Text(
                                        text = if (method.feeMad == 0.0) "مجاناً" else formatMad(method.feeMad),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (method.feeMad == 0.0) EmeraldVerified else FarmGreenPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Order Summary Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceLowest,
                    border = BorderStroke(1.dp, CardBorderSage),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = FarmGreenPrimary)
                                Text("ملخص الطلب", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                            }
                            if (discountMad > 0) {
                                Surface(shape = RoundedCornerShape(999.dp), color = FarmGreenBright.copy(alpha = 0.16f)) {
                                    Text(
                                        "خصم مزارع فعال",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = FarmGreenPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }

                        SummaryLine("مجموع المنتجات (${cartItems.count { it.selected }})", formatMad(subtotalMad))
                        SummaryLine("رسوم التوصيل", if (selectedDelivery.feeMad == 0.0) "مجاناً" else formatMad(selectedDelivery.feeMad))
                        if (discountMad > 0) {
                            SummaryLine("الخصم الإجمالي", "- ${formatMad(discountMad)}", valueColor = EmeraldVerified)
                        }
                        HorizontalDivider(color = CardBorderSage)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("المبلغ الصافي للدفع", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                                Text("المجموع الكلي", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                            }
                            Text(
                                text = formatMad(totalMad),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = FarmGreenPrimary,
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = onCheckout,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("cart_checkout_button"),
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "إتمام الطلب والدفع الآمن • ${formatMad(totalMad)}",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(14.dp))
                                Text("دفع آمن ومشفّر 100%", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Eco, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(14.dp))
                                Text("ضمان النضارة من الفلاح", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemCard(
    item: CartItem,
    onToggleSelect: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, CardBorderSage),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = item.selected,
                onCheckedChange = { onToggleSelect() },
                colors = CheckboxDefaults.colors(checkedColor = FarmGreenPrimary),
            )
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceLow),
            ) {
                Image(
                    painter = painterResource(id = item.product.imageRes),
                    contentDescription = item.product.nameAr,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (item.product.badgeText != null) {
                    ProductBadgePill(
                        text = item.product.badgeText,
                        style = BadgeStyle.DISCOUNT,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        item.product.nameAr,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = OnSurfaceCharcoal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onRemove, modifier = Modifier.size(36.dp).minimumInteractiveComponentSize()) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف", tint = CrimsonBadge, modifier = Modifier.size(18.dp))
                    }
                }
                Text(item.product.subtitleAr, style = MaterialTheme.typography.labelSmall, color = OutlineSage, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(formatMad(item.product.priceMad), style = MaterialTheme.typography.labelLarge, color = FarmGreenPrimary)
                    if (item.product.originalPriceMad != null) {
                        Text(
                            formatMad(item.product.originalPriceMad),
                            style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                            color = OutlineSage,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QuantityStepper(
                        quantity = item.quantity,
                        onDecrement = onDecrement,
                        onIncrement = onIncrement,
                    )
                    Text(
                        text = formatMad(item.product.priceMad * item.quantity),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = OnSurfaceCharcoal,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color = OnSurfaceCharcoal) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariantOlive)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = valueColor)
    }
}
