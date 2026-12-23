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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.FellahScreen
import com.example.model.Product
import com.example.model.UserRole
import com.example.state.formatMad
import com.example.ui.components.FellahSearchBar
import com.example.ui.theme.*
import com.example.util.rememberUriImageBitmap

private data class TraderCategoryTile(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val tintColor: Color,
    val containerColor: Color,
)

private val traderCategoryTiles = listOf(
    TraderCategoryTile("produce", "خضر وفواكه", Icons.Rounded.Eco, Color(0xFF0E6E2B), Color(0xFFDCFCE7)),
    TraderCategoryTile("crops", "محاصيل", Icons.Rounded.Grass, Color(0xFF92400E), Color(0xFFFEF3C7)),
    TraderCategoryTile("oil_honey", "زيت وعسل", Icons.Rounded.WaterDrop, Color(0xFFA16207), Color(0xFFFEF9C3)),
    TraderCategoryTile("livestock", "مواشي", Icons.Rounded.Pets, Color(0xFF9A3412), Color(0xFFFFEDD5)),
    TraderCategoryTile("seeds", "بذور", Icons.Rounded.Spa, Color(0xFF065F46), Color(0xFFD1FAE5)),
    TraderCategoryTile("equipment", "معدات", Icons.Rounded.PrecisionManufacturing, Color(0xFF1E40AF), Color(0xFFDBEAFE)),
    TraderCategoryTile("fodder", "أعلاف", Icons.Rounded.Agriculture, Color(0xFF5B21B6), Color(0xFFEDE9FE)),
    TraderCategoryTile("dates", "تمور", Icons.Rounded.BakeryDining, Color(0xFF991B1B), Color(0xFFFEE2E2)),
)

/**
 * Trader Screen 1 (html__18): السوق (الرئيسية).
 * Strictly isolated for Trader/Buyer role with zero Farmer or Admin portals.
 */
@Composable
fun HomeScreen(
    searchQuery: String,
    favoriteIds: Set<String>,
    products: List<Product>,
    userRole: UserRole = UserRole.TRADER,
    onSearchChange: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onViewAllCatalog: () -> Unit,
    onProductClick: (Product) -> Unit,
    onFavoriteClick: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    onNavigate: (FellahScreen) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val activeProducts = remember(products, searchQuery) {
        val visible = products.filter { !it.isPaused }
        if (searchQuery.isBlank()) {
            visible
        } else {
            val q = searchQuery.trim()
            visible.filter {
                it.nameAr.contains(q, ignoreCase = true) ||
                    it.originAr.contains(q, ignoreCase = true) ||
                    it.sellerNameAr.contains(q, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Search Bar + Quick Filter shortcut to Catalog
        item {
            FellahSearchBar(
                query = searchQuery,
                onQueryChange = onSearchChange,
                placeholder = "ابحث عن طماطم، بطاطس، تعاونية...",
                onFilterClick = onViewAllCatalog,
                modifier = Modifier.testTag("trader_home_search"),
            )
        }

        // B2B Hero Banner (matches html__18)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.primaryContainer,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "تسوّق بالجملة مباشرة من الفلاح",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.onPrimaryContainer,
                    )
                    Text(
                        text = "اطرح مناقصة أو اطلب توريداً فورياً بأسعار الضيعة وجودة ONSSA",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onPrimaryContainer.copy(alpha = 0.88f),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onNavigate(FellahScreen.CREATE_RFQ) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.surfaceContainerLowest,
                                contentColor = cs.primary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("trader_banner_rfq_button"),
                        ) {
                            Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("طلب جملة (RFQ)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        FilledTonalButton(
                            onClick = onViewAllCatalog,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = cs.onPrimaryContainer.copy(alpha = 0.16f),
                                contentColor = cs.onPrimaryContainer,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("trader_banner_catalog_button"),
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("الكتالوج الكامل", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }

        // 8 Categories Grid (4x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "الأقسام الثمانية",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    traderCategoryTiles.chunked(4).forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowTiles.forEach { tile ->
                                Surface(
                                    onClick = { onCategoryClick(tile.id) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = cs.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 84.dp)
                                        .testTag("trader_cat_${tile.id}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(tile.containerColor),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = tile.icon,
                                                contentDescription = tile.label,
                                                tint = tile.tintColor,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Text(
                                            text = tile.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section Header: عروض اليوم وأحدث المحاصيل + عرض الكل
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "عروض اليوم وأحدث المحاصيل",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
                TextButton(
                    onClick = onViewAllCatalog,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("trader_home_view_all"),
                ) {
                    Text(
                        text = "عرض الكل",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                    )
                }
            }
        }

        if (activeProducts.isEmpty()) {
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
                        Icon(Icons.Rounded.SearchOff, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(36.dp))
                        Text("لا توجد محاصيل مطابقة لبحثك", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        TextButton(onClick = { onSearchChange("") }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("إظهار جميع المحاصيل")
                        }
                    }
                }
            }
        } else {
            items(activeProducts.take(10), key = { it.id }) { product ->
                TraderHomeProductCard(
                    product = product,
                    isFavorite = product.id in favoriteIds,
                    onOpenDetails = { onProductClick(product) },
                    onToggleFavorite = { onFavoriteClick(product.id) },
                    onAddToCart = { onAddToCart(product) },
                )
            }
        }
    }
}

@Composable
private fun TraderHomeProductCard(
    product: Product,
    isFavorite: Boolean,
    onOpenDetails: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val uriBitmap = rememberUriImageBitmap(product.imageUri ?: product.imageUris.firstOrNull())
    val hasOnssa = !product.certAr.contains("بدون")
    val minOrderLabel = if (product.minOrderQty > 1) "${product.minOrderQty} ${product.unitAr}" else "50 كغ"

    Surface(
        onClick = onOpenDetails,
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trader_product_card_${product.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (uriBitmap != null) {
                    Image(
                        bitmap = uriBitmap,
                        contentDescription = product.nameAr,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                } else {
                    Image(
                        painter = painterResource(id = product.imageRes),
                        contentDescription = product.nameAr,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (hasOnssa) {
                            Surface(shape = RoundedCornerShape(999.dp), color = cs.primary.copy(alpha = 0.12f)) {
                                Text(
                                    text = "ONSSA",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (product.isFeaturedOffer || product.badgeText != null) {
                            Surface(shape = RoundedCornerShape(999.dp), color = cs.secondaryContainer) {
                                Text(
                                    text = product.badgeText ?: "عرض اليوم",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = product.nameAr,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${product.sellerNameAr} • ${product.originAr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("trader_fav_${product.id}"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                        tint = if (isFavorite) cs.error else cs.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = formatMad(product.priceMad),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.primary,
                        )
                        Text(
                            text = "/ ${product.unitAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "الحد الأدنى: $minOrderLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = onAddToCart,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("trader_add_cart_${product.id}"),
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("أضف للسلة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
