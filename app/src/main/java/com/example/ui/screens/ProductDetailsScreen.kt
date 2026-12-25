package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Product
import com.example.state.formatMad
import com.example.ui.components.FellahProductCard
import com.example.ui.components.TraderSubTopBar
import com.example.ui.theme.HarvestGold
import com.example.util.rememberUriImageBitmap

/**
 * Trader Screen 7 (html__23): تفاصيل المحصول والمزرعة.
 */
@Composable
fun ProductDetailsScreen(
    product: Product,
    relatedProducts: List<Product>,
    isFavorite: Boolean,
    isFollowing: Boolean = false,
    onBack: () -> Unit,
    onFavoriteClick: () -> Unit,
    onFollowClick: () -> Unit = {},
    onVisitFarm: (String) -> Unit = {},
    onAddToCart: (Product, Int) -> Unit,
    onBuyNow: (Product, Int) -> Unit,
    onRelatedClick: (Product) -> Unit,
    onChatSeller: () -> Unit,
    onProposePriceOffer: (product: Product, proposedPriceMad: Double, qty: Int) -> Unit = { _, _, _ -> },
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var quantity by remember(product.id) { mutableIntStateOf(product.minOrderQty.coerceAtLeast(1)) }
    var showNegotiateDialog by remember { mutableStateOf(false) }
    var offerPriceInput by remember(product.id) { mutableStateOf(String.format(java.util.Locale.US, "%.2f", product.priceMad * 0.9)) }
    var offerQtyInput by remember(product.id) { mutableStateOf(product.minOrderQty.coerceAtLeast(50).toString()) }
    val galleryUrls = remember(product.id, product.imageUri, product.imageUris) {
        buildList {
            if (product.imageUris.isNotEmpty()) addAll(product.imageUris)
            else if (!product.imageUri.isNullOrBlank()) add(product.imageUri)
        }
    }
    var selectedImageIndex by remember(product.id) { mutableIntStateOf(0) }
    val heroBmp = rememberUriImageBitmap(galleryUrls.getOrNull(selectedImageIndex) ?: product.imageUri)
    val totalGalleryCount = if (galleryUrls.isNotEmpty()) galleryUrls.size else 5
    val displayIndex = (selectedImageIndex + 1).coerceAtMost(totalGalleryCount)
    val wholesalePrice = product.wholesalePriceMad ?: (product.priceMad * 0.85)
    val minWholesale = if (product.minOrderQty > 1) product.minOrderQty else 50

    if (showNegotiateDialog) {
        AlertDialog(
            onDismissRequest = { showNegotiateDialog = false },
            title = { Text("تفاوض على السعر مع ${product.sellerNameAr}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "السعر المعلن: ${formatMad(product.priceMad)} / ${product.unitAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = offerPriceInput,
                        onValueChange = { offerPriceInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("سعرك المقترح (د.م / ${product.unitAr})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("product_offer_price_input"),
                    )
                    OutlinedTextField(
                        value = offerQtyInput,
                        onValueChange = { offerQtyInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("الكمية المطلوبة (${product.unitAr})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("product_offer_qty_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = offerPriceInput.toDoubleOrNull() ?: product.priceMad
                        val q = offerQtyInput.toIntOrNull()?.coerceAtLeast(1) ?: 50
                        showNegotiateDialog = false
                        onProposePriceOffer(product, p, q)
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("product_submit_offer_button"),
                ) {
                    Text("إرسال العرض للشات")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNegotiateDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("إلغاء")
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        TraderSubTopBar(
            title = "تفاصيل المحصول والمزرعة",
            onBack = onBack,
            actionIcon = Icons.Rounded.Share,
            onAction = {
                val shareText = buildString {
                    append(product.nameAr)
                    append(" — ")
                    append("${formatMad(product.priceMad)} / ${product.unitAr}\n")
                    append("المصدر: ${product.originAr}\n")
                    append("المورد: ${product.sellerNameAr} (${product.sellerCoopAr})\n")
                    append("متوفر عبر تطبيق فلاح ماركت")
                }
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(sendIntent, "مشاركة المحصول"))
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Product Gallery Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, cs.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(24.dp)),
            ) {
                if (heroBmp != null) {
                    Image(bitmap = heroBmp, contentDescription = product.nameAr, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Image(painter = painterResource(id = product.imageRes), contentDescription = product.nameAr, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = cs.inverseSurface.copy(alpha = 0.8f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                ) {
                    Text(
                        text = "صورة $displayIndex / $totalGalleryCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.inverseOnSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLowest.copy(alpha = 0.9f))
                        .testTag("product_detail_favorite"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "إضافة للمفضلة",
                        tint = if (isFavorite) cs.error else cs.onSurface,
                    )
                }
            }

            // Thumbnail strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val thumbCount = totalGalleryCount
                items((0 until thumbCount).toList()) { idx ->
                    val active = selectedImageIndex == idx
                    val thumbUrl = galleryUrls.getOrNull(idx)
                    val thumbBmp = rememberUriImageBitmap(thumbUrl)
                    Surface(
                        onClick = { selectedImageIndex = idx },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) cs.primary else cs.outlineVariant),
                        modifier = Modifier.size(56.dp),
                    ) {
                        if (thumbBmp != null) {
                            Image(bitmap = thumbBmp, contentDescription = "صورة ${idx + 1}", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Image(painter = painterResource(product.imageRes), contentDescription = "صورة ${idx + 1}", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }

            // ONSSA Cert + Title + Rating
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = cs.primary.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = product.onssaCertNumber ?: "MA-ONSSA-2026-4412",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = product.nameAr,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                    Text(product.originAr, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = HarvestGold, modifier = Modifier.size(16.dp))
                    Text("${product.rating} (${product.reviewCount})", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                }
            }

            // Dual Pricing Grid: سعر الجملة vs سعر التقسيط (html__23)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.primary.copy(alpha = 0.11f),
                    border = BorderStroke(1.5.dp, cs.primary.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("سعر الجملة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                        Text("${formatMad(wholesalePrice)} / ${product.unitAr}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = cs.primary)
                        Text("للطلب فوق $minWholesale ${product.unitAr}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("سعر التقسيط", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurfaceVariant)
                        Text("${formatMad(product.priceMad)} / ${product.unitAr}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = cs.onSurface)
                        Text("للطلب المباشر السريع", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
            }

            // Specs & Origin Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("مواصفات المحصول", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    SpecRow("الحد الأدنى للطلب", "${product.minOrderQty} ${product.unitAr}")
                    SpecRow("تاريخ الحصاد", product.harvestDate ?: "اليوم — طازج")
                    SpecRow("درجة الجودة", product.qualityGrade)
                    SpecRow("الشحن والتوصيل", product.deliveryOption)
                    if (product.descriptionAr.isNotBlank()) {
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
                        Text(product.descriptionAr, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            }

            // Farmer Card (متابعة | زيارة المزرعة | مراسلة الفلاح)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(cs.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Agriculture, contentDescription = null, tint = cs.primary, modifier = Modifier.size(24.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(product.sellerNameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            Text(product.sellerCoopAr, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        FilledTonalButton(
                            onClick = onFollowClick,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("product_follow_button"),
                        ) {
                            Text(if (isFollowing) "متابَع ✓" else "متابعة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onVisitFarm(product.sellerNameAr) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, cs.primary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("زيارة المزرعة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                        }
                        OutlinedButton(
                            onClick = onChatSeller,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("product_chat_seller_button"),
                        ) {
                            Icon(Icons.Rounded.Chat, contentDescription = null, tint = cs.onSurface, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("مراسلة الفلاح", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        }
                    }

                    FilledTonalButton(
                        onClick = { showNegotiateDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("product_negotiate_button"),
                    ) {
                        Icon(Icons.Rounded.PriceChange, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تفاوض على السعر (عرض مضاد مباشر)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            // Related products
            val related = relatedProducts.filter { it.id != product.id && !it.isPaused }.take(4)
            if (related.isNotEmpty()) {
                Text("محاصيل مشابهة من المزرعة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(related, key = { it.id }) { item ->
                        FellahProductCard(
                            product = item,
                            isFavorite = false,
                            onProductClick = { onRelatedClick(item) },
                            onFavoriteClick = {},
                            onAddToCart = { onAddToCart(item, 1) },
                            modifier = Modifier.width(172.dp),
                        )
                    }
                }
            }
        }

        // Bottom Add-to-Cart Sticky Action Bar (sits cleanly above TraderBottomNavBar)
        Surface(
            color = cs.surfaceContainerLowest,
            border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.5f)),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(cs.surfaceContainerLow)
                            .clickable { if (quantity > 1) quantity-- }
                            .testTag("product_qty_dec"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "إنقاص الكمية", tint = cs.onSurface, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "$quantity",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(cs.primary)
                            .clickable { quantity++ }
                            .testTag("product_qty_inc"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "زيادة الكمية", tint = cs.onPrimary, modifier = Modifier.size(18.dp))
                    }
                }

                Button(
                    onClick = { onAddToCart(product, quantity) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("product_add_to_cart_cta"),
                ) {
                    Text("إضافة إلى السلة", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }

                FilledTonalButton(
                    onClick = { onBuyNow(product, quantity) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp).testTag("product_buy_now_cta"),
                ) {
                    Text("شراء", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
    }
}
