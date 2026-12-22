package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FellahSampleData
import com.example.model.FarmCategory
import com.example.model.FellahScreen
import com.example.model.Product
import com.example.model.UserRole
import com.example.ui.components.FellahProductCard
import com.example.ui.components.FellahSearchBar
import com.example.ui.theme.*

/**
 * Screen fellah_market_3: Main Marketplace Home Screen.
 */
@Composable
fun HomeScreen(
    searchQuery: String,
    favoriteIds: Set<String>,
    products: List<Product>,
    userRole: UserRole = UserRole.BUYER,
    onSearchChange: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onViewAllCatalog: () -> Unit,
    onProductClick: (Product) -> Unit,
    onFavoriteClick: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    onNavigate: (FellahScreen) -> Unit,
) {
    val promoTarget = if (userRole == UserRole.FARMER) FellahScreen.FARMER_DASHBOARD else FellahScreen.CATALOG
    val featuredOffers = products.filter { it.isFeaturedOffer }
    val filteredProducts = if (searchQuery.isBlank()) featuredOffers
    else products.filter { it.nameAr.contains(searchQuery) || it.subtitleAr.contains(searchQuery) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceCanvas),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Floating search bar
        item {
            FellahSearchBar(
                query = searchQuery,
                onQueryChange = onSearchChange,
                onFilterClick = onViewAllCatalog,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        // Hero Banner: حصاد اليوم 🌾
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(178.dp)
                    .shadow(8.dp, RoundedCornerShape(24.dp), spotColor = FarmGreenDeep.copy(alpha = 0.25f))
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onViewAllCatalog() },
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_home_hero),
                    contentDescription = "حصاد اليوم",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    FarmGreenDeep.copy(alpha = 0.15f),
                                    FarmGreenDeep.copy(alpha = 0.86f),
                                ),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = HarvestGold,
                    ) {
                        Text(
                            text = "حصاد اليوم 🌾",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OnSurfaceCharcoal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = "منتجات فلاحية\nطبيعية 100%",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = SurfaceLowest,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Button(
                        onClick = onViewAllCatalog,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SurfaceLowest,
                            contentColor = FarmGreenPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 40.dp).testTag("hero_shop_now"),
                    ) {
                        Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تسوق الآن", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // 4x2 Agricultural Categories Grid
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeaderRow(
                    title = "الأقسام الفلاحية",
                    actionLabel = "عرض الكل",
                    onAction = onViewAllCatalog,
                )
                Spacer(modifier = Modifier.height(10.dp))
                val rows = FellahSampleData.categories.chunked(4)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { cat ->
                                CategoryTile(
                                    category = cat,
                                    onClick = { onCategoryClick(cat.id) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Latest Offers Horizontal Carousel
        item {
            Column {
                SectionHeaderRow(
                    title = "🔥 أحدث العروض",
                    actionLabel = "عرض الكل",
                    onAction = onViewAllCatalog,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
                        FellahProductCard(
                            product = product,
                            isFavorite = product.id in favoriteIds,
                            onProductClick = { onProductClick(product) },
                            onFavoriteClick = { onFavoriteClick(product.id) },
                            onAddToCart = { onAddToCart(product) },
                            modifier = Modifier.width(172.dp),
                        )
                    }
                }
            }
        }

        // Quick-access promo card: مع Fellah-Market
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onNavigate(promoTarget) },
                shape = RoundedCornerShape(20.dp),
                color = FarmGreenPrimary,
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SurfaceLowest.copy(alpha = 0.16f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = FarmGreenFixed, modifier = Modifier.size(14.dp))
                                Text("مع Fellah-Market", style = MaterialTheme.typography.labelSmall, color = SurfaceLowest)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (userRole == UserRole.FARMER) "زراعة أسهل .. وبيع أسرع" else "تسوق مباشر .. من الأرض إليك",
                            style = MaterialTheme.typography.titleLarge,
                            color = SurfaceLowest,
                        )
                        Text(
                            text = "انضم لآلاف الفلاحين والمشترين في أكبر منصة فلاحية ذكية بالمغرب.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SurfaceLowest.copy(alpha = 0.9f),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SurfaceLowest,
                            modifier = Modifier.clickable { onNavigate(promoTarget) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text("اكتشف المزيد", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_tractor_promo),
                        contentDescription = "معدات فلاحية",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                }
            }
        }

        // Value Proposition Strip (3 cards)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ValuePropCard(Icons.Rounded.LocalShipping, "توصيل للمزرعة", "خلال 24-48 ساعة", Modifier.weight(1f)) {
                    onNavigate(FellahScreen.ORDERS)
                }
                ValuePropCard(Icons.Rounded.VerifiedUser, "جودة مضمونة", "100% منتج بلدي", Modifier.weight(1f)) {
                    onViewAllCatalog()
                }
                ValuePropCard(Icons.Rounded.SupportAgent, "إرشاد فلاحي", "دعم مستمر مجاني", Modifier.weight(1f)) {
                    onNavigate(FellahScreen.SUPPORT_CHAT)
                }
            }
        }

        // Quick Tools Shortcut Strip (Weather, Wholesale B2B, Admin)
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "بوابات وخدمات متخصصة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = OnSurfaceCharcoal,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PortalChip("الطقس الفلاحي", Icons.Rounded.WbSunny, HarvestGold, Modifier.weight(1f)) {
                        onNavigate(FellahScreen.WEATHER)
                    }
                    PortalChip("فضاء الجملة", Icons.Rounded.Storefront, FarmGreenPrimary, Modifier.weight(1f)) {
                        onNavigate(FellahScreen.WHOLESALER)
                    }
                    PortalChip("لوحة الفلاح", Icons.Rounded.Agriculture, LoamSecondary, Modifier.weight(1f)) {
                        onNavigate(FellahScreen.FARMER_DASHBOARD)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = OnSurfaceCharcoal,
        )
        TextButton(onClick = onAction) {
            Text(actionLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
            Spacer(modifier = Modifier.width(2.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun CategoryTile(
    category: FarmCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clickable { onClick() }
            .testTag("category_tile_${category.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            shape = RoundedCornerShape(16.dp),
            color = SurfaceLowest,
            border = BorderStroke(1.dp, CardBorderSage),
            shadowElevation = 2.dp,
        ) {
            Image(
                painter = painterResource(id = category.imageRes),
                contentDescription = category.titleAr,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = category.titleAr,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = OnSurfaceCharcoal,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ValuePropCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, CardBorderSage),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(FarmGreenPrimary.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal, maxLines = 1, textAlign = TextAlign.Center)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = OutlineSage, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PortalChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal, maxLines = 1)
        }
    }
}
