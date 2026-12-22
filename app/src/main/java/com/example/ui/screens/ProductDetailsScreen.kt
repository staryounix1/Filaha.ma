package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Product
import com.example.state.formatMad
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.rememberUriImageBitmap

/**
 * Screen fellah_market_10: Product Details Screen.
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
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var quantity by remember(product.id) { mutableIntStateOf(1) }
    val heroBmp = rememberUriImageBitmap(product.imageUri)

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = {
            FellahSubHeader(
                title = "تفاصيل المنتج",
                onBack = onBack,
                actionIcon = Icons.Rounded.Share,
                actionDescription = "مشاركة المنتج",
                onAction = {
                    val shareText = buildString {
                        append(product.nameAr)
                        append(" — ")
                        append("${formatMad(product.priceMad)} / ${product.unitAr}\n")
                        append("المصدر: ${product.originAr}\n")
                        append("البائع: ${product.sellerNameAr} (${product.sellerCoopAr})\n")
                        append("متوفر عبر تطبيق فلاح ماركت")
                    }
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "مشاركة المنتج"))
                },
            )
        },
        bottomBar = {
            Surface(
                color = SurfaceLowest,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, CardBorderSage),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column {
                        Text("المجموع الإجمالي", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                        Text(
                            text = formatMad(product.priceMad * quantity),
                            style = MaterialTheme.typography.titleLarge,
                            color = FarmGreenPrimary,
                        )
                    }
                    Button(
                        onClick = { onAddToCart(product, quantity) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("details_add_to_cart"),
                    ) {
                        Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("أضف إلى السلة", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { onBuyNow(product, quantity) },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.5.dp, HarvestGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = HarvestTertiary),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("فوري", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            // Hero product image with overlay pills
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .background(SurfaceLow),
            ) {
                if (heroBmp != null) {
                    Image(
                        bitmap = heroBmp,
                        contentDescription = product.nameAr,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Image(
                        painter = painterResource(id = product.imageRes),
                        contentDescription = product.nameAr,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (product.badgeText != null) {
                    ProductBadgePill(
                        text = product.badgeText,
                        style = product.badgeStyle,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp),
                    )
                }
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceLowest.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "إضافة للمفضلة",
                            tint = if (isFavorite) CrimsonBadge else OutlineSage,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Title & Pricing Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceLowest,
                    border = BorderStroke(1.dp, CardBorderSage),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VerifiedFarmChip(text = "طبيعي 100% • قطف الصباح")
                        Text(
                            text = product.nameAr,
                            style = MaterialTheme.typography.headlineMedium,
                            color = OnSurfaceCharcoal,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Place, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(16.dp))
                            Text(product.originAr, style = MaterialTheme.typography.bodySmall, color = OutlineSage)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${formatMad(product.priceMad)} / ${product.unitAr}",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = FarmGreenPrimary,
                                )
                                if (product.originalPriceMad != null) {
                                    Text(
                                        text = formatMad(product.originalPriceMad),
                                        style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                                        color = OutlineSage,
                                    )
                                }
                            }
                            QuantityStepper(
                                quantity = quantity,
                                onDecrement = { if (quantity > 1) quantity-- },
                                onIncrement = { quantity++ },
                                allowTrashOnOne = false,
                            )
                        }
                    }
                }

                // Seller / Cooperative Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceLowest,
                    border = BorderStroke(1.dp, CardBorderSage),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.img_farmer_avatar),
                                contentDescription = product.sellerNameAr,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(product.sellerNameAr, style = MaterialTheme.typography.titleMedium, color = OnSurfaceCharcoal)
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(16.dp))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = HarvestGold, modifier = Modifier.size(15.dp))
                                    Text("${product.rating} • ${product.sellerCoopAr}", style = MaterialTheme.typography.bodySmall, color = OutlineSage)
                                }
                            }
                            TextButton(
                                onClick = onFollowClick,
                                colors = ButtonDefaults.textButtonColors(
                                    containerColor = if (isFollowing) FarmGreenPrimary else FarmGreenPrimary.copy(alpha = 0.1f),
                                    contentColor = if (isFollowing) SurfaceLowest else FarmGreenPrimary,
                                ),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(if (isFollowing) "متابَع ✓" else "+ متابعة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            SellerStat("87", "منتج نشط")
                            SellerStat("2.5k", "متابع")
                            SellerStat("98%", "رضا الزبناء")
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onChatSeller,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, FarmGreenPrimary),
                                modifier = Modifier.weight(1f).height(44.dp),
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("مراسلة الفلاح", style = MaterialTheme.typography.labelMedium, color = FarmGreenPrimary)
                            }
                            OutlinedButton(
                                onClick = { onVisitFarm(product.sellerNameAr) },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, CardBorderSage),
                                modifier = Modifier.weight(1f).height(44.dp),
                            ) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = OnSurfaceCharcoal, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("زيارة المزرعة", style = MaterialTheme.typography.labelMedium, color = OnSurfaceCharcoal)
                            }
                        }
                    }
                }

                // About Product & Specs
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceLowest,
                    border = BorderStroke(1.dp, CardBorderSage),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("حول المنتوج", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                        Text(product.descriptionAr, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariantOlive)
                        HorizontalDivider(color = CardBorderSage)
                        SpecRow("الموسم", product.seasonAr)
                        SpecRow("مدة الصلاحية المقترحة", product.shelfLifeAr)
                        SpecRow("الشهادات", product.certAr)
                        SpecRow("الكمية المتوفرة", "${product.stockKg} ${product.unitAr}")
                    }
                }

                // Related crops from same farm
                Text("محاصيل أخرى من نفس المزرعة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(relatedProducts.filterNot { it.id == product.id }.take(5), key = { it.id }) { related ->
                        Surface(
                            modifier = Modifier
                                .width(138.dp)
                                .clickable { onRelatedClick(related) },
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceLowest,
                            border = BorderStroke(1.dp, CardBorderSage),
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Image(
                                    painter = painterResource(id = related.imageRes),
                                    contentDescription = related.nameAr,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(formatMad(related.priceMad), style = MaterialTheme.typography.labelLarge, color = FarmGreenPrimary)
                                Text(related.nameAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SellerStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = OutlineSage)
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = OutlineSage)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = OnSurfaceCharcoal)
    }
}
