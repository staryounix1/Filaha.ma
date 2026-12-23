package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.CartItem
import com.example.model.DeliveryMethod
import com.example.state.formatMad
import com.example.util.rememberUriImageBitmap

/**
 * Trader Screen 3 (html__19): السلة (Cart & Inline Promo/Payment Checkout).
 */
@Composable
fun CartScreen(
    cartItems: List<CartItem>,
    selectedDelivery: DeliveryMethod,
    subtotalMad: Double,
    discountMad: Double,
    totalMad: Double,
    deliveryFeeMad: Double = selectedDelivery.feeMad,
    appliedCouponCode: String? = null,
    onToggleSelect: (String) -> Unit,
    onQuantityChange: (String, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onSelectDelivery: (DeliveryMethod) -> Unit,
    onApplyCoupon: (String) -> Unit = {},
    onCheckout: () -> Unit,
    onBrowseCatalog: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var promoInput by remember(appliedCouponCode) { mutableStateOf(appliedCouponCode ?: "") }
    var selectedPayment by remember { mutableStateOf("عند الاستلام") }

    if (cartItems.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(cs.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = cs.primary, modifier = Modifier.size(40.dp))
                }
                Text("سلة المشتريات فارغة حالياً", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                Text("أضف محاصيل طازجة أو صفقات جملة مباشرة من السوق.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                Button(
                    onClick = onBrowseCatalog,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("cart_browse_catalog_button"),
                ) {
                    Text("تصفح الكتالوج", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header: السلة + count
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("السلة", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = cs.onSurface)
                Text("${cartItems.size} منتجات", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.primary)
            }
        }

        // Cart Items
        items(cartItems, key = { it.product.id }) { item ->
            TraderCartItemCard(
                item = item,
                onToggleSelect = { onToggleSelect(item.product.id) },
                onDecrement = { onQuantityChange(item.product.id, -1) },
                onIncrement = { onQuantityChange(item.product.id, +1) },
                onRemove = { onRemoveItem(item.product.id) },
            )
        }

        // Promo Code Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = promoInput,
                        onValueChange = { promoInput = it },
                        placeholder = { Text("أدخل كود الخصم (مثل FELLAH20)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cart_promo_input"),
                    )
                    Button(
                        onClick = { onApplyCoupon(promoInput) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("cart_promo_apply_button"),
                    ) {
                        Text("تطبيق", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // Delivery Mode Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("طريقة الشحن", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    DeliveryMethod.entries.forEach { method ->
                        val active = selectedDelivery == method
                        FilterChip(
                            selected = active,
                            onClick = { onSelectDelivery(method) },
                            label = {
                                Text(
                                    text = "${method.titleAr} (${if (method.feeMad == 0.0) "مجاني" else formatMad(method.feeMad)})",
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
        }

        // Payment Method Grid (html__19)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("طريقة الدفع", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val options = listOf(
                            Triple("عند الاستلام", Icons.Rounded.Payments, "cart_pay_cod"),
                            Triple("بطاقة بنكية", Icons.Rounded.CreditCard, "cart_pay_card"),
                            Triple("تحويل بنكي", Icons.Rounded.AccountBalance, "cart_pay_bank"),
                        )
                        options.forEach { (label, icon, tag) ->
                            val selected = selectedPayment == label
                            Surface(
                                onClick = { selectedPayment = label },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) cs.primary.copy(alpha = 0.12f) else cs.surfaceContainerLow,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 66.dp)
                                    .testTag(tag),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(icon, contentDescription = label, tint = if (selected) cs.primary else cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) cs.primary else cs.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Totals Summary & Primary Checkout CTA
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CartSummaryLine("المجموع الفرعي", formatMad(subtotalMad))
                    CartSummaryLine("رسوم التوصيل المبرد", if (deliveryFeeMad == 0.0) "مجاني" else formatMad(deliveryFeeMad))
                    if (discountMad > 0.0) {
                        CartSummaryLine("الخصم المطبق", "- ${formatMad(discountMad)}", valueColor = cs.primary)
                    }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("الإجمالي", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text(formatMad(totalMad), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = cs.primary)
                    }
                    Button(
                        onClick = onCheckout,
                        enabled = totalMad > 0.0,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("cart_checkout_button"),
                    ) {
                        Text("إتمام الطلب • ${formatMad(totalMad)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun TraderCartItemCard(
    item: CartItem,
    onToggleSelect: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onRemove: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val uriBmp = rememberUriImageBitmap(item.product.imageUri ?: item.product.imageUris.firstOrNull())
    val lineTotal = item.product.priceMad * item.quantity

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, if (item.selected) cs.primary.copy(alpha = 0.35f) else cs.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Checkbox(
                    checked = item.selected,
                    onCheckedChange = { onToggleSelect() },
                    modifier = Modifier.testTag("cart_select_${item.product.id}"),
                )
                if (uriBmp != null) {
                    Image(
                        bitmap = uriBmp,
                        contentDescription = item.product.nameAr,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
                    )
                } else {
                    Image(
                        painter = painterResource(item.product.imageRes),
                        contentDescription = item.product.nameAr,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(item.product.nameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    Text("${formatMad(item.product.priceMad)} / ${item.product.unitAr} • ${item.product.sellerNameAr}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("cart_delete_${item.product.id}"),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = cs.error)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerLow)
                            .border(1.dp, cs.outlineVariant, CircleShape)
                            .clickable { onDecrement() }
                            .testTag("cart_dec_${item.product.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "إنقاص الكمية", tint = cs.onSurface, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "${item.quantity}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(cs.primary)
                            .clickable { onIncrement() }
                            .testTag("cart_inc_${item.product.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "زيادة الكمية", tint = cs.onPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    text = formatMad(lineTotal),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.primary,
                )
            }
        }
    }
}

@Composable
private fun CartSummaryLine(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color? = null,
) {
    val cs = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = valueColor ?: cs.onSurface)
    }
}
