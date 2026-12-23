package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Product
import com.example.state.formatMad
import com.example.ui.components.FellahSearchBar
import com.example.ui.components.TraderSubTopBar
import com.example.util.rememberUriImageBitmap

private val catalogCategories = listOf(
    "all" to "كل الأقسام",
    "produce" to "خضر وفواكه",
    "crops" to "محاصيل",
    "oil_honey" to "زيت وعسل",
    "livestock" to "مواشي",
    "seeds" to "بذور",
    "equipment" to "معدات",
    "fodder" to "أعلاف",
    "dates" to "تمور",
)

private val catalogRegions = listOf(
    "كل الجهات",
    "سوس ماسة",
    "الدار البيضاء - سطات",
    "فاس - مكناس",
    "الرباط - سلا - القنيطرة",
    "مراكش - آسفي",
    "الجهة الشرقية",
    "درعة تافيلالت",
    "طنجة تطوان الحسيمة",
)

/**
 * Trader Screen 6 (html__22): الكتالوج والفلترة المتقدمة.
 */
@Composable
fun CatalogScreen(
    products: List<Product>,
    selectedCategoryId: String,
    searchQuery: String,
    favoriteIds: Set<String>,
    onSearchChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onProductClick: (Product) -> Unit,
    onFavoriteClick: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    onBack: () -> Unit = {},
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme

    var selectedRegion by remember { mutableStateOf("كل الجهات") }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var regionMenuExpanded by remember { mutableStateOf(false) }
    var filterWholesale by remember { mutableStateOf(false) }
    var filterRetail by remember { mutableStateOf(false) }
    var filterOnssa by remember { mutableStateOf(false) }
    var filterGradeA by remember { mutableStateOf(false) }

    val filtered = remember(
        products,
        selectedCategoryId,
        searchQuery,
        selectedRegion,
        filterWholesale,
        filterRetail,
        filterOnssa,
        filterGradeA,
    ) {
        products.filter { p ->
            if (p.isPaused) return@filter false
            val matchesCategory = when (selectedCategoryId) {
                "all" -> true
                "oil_honey" -> p.categoryId in setOf("honey", "oil_honey") || p.nameAr.contains("زيت") || p.nameAr.contains("عسل")
                "fodder" -> p.categoryId in setOf("livestock", "fodder") || p.nameAr.contains("فصة") || p.nameAr.contains("علف") || p.nameAr.contains("أعلاف")
                "dates" -> p.categoryId == "dates" || p.nameAr.contains("تمر")
                else -> p.categoryId == selectedCategoryId
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                p.nameAr.contains(q, ignoreCase = true) ||
                p.originAr.contains(q, ignoreCase = true) ||
                p.sellerNameAr.contains(q, ignoreCase = true)
            val regionKeyword = selectedRegion.split("-").first().trim()
            val matchesRegion = selectedRegion == "كل الجهات" ||
                p.originAr.contains(regionKeyword, ignoreCase = true)
            val matchesWholesale = !filterWholesale || (p.wholesalePriceMad != null || p.minOrderQty >= 10 || p.stockKg >= 100)
            val matchesRetail = !filterRetail || p.minOrderQty <= 10
            val matchesOnssa = !filterOnssa || !p.certAr.contains("بدون")
            val matchesGradeA = !filterGradeA || p.qualityGrade.contains("A", ignoreCase = true) || p.qualityGrade.contains("ممتاز")

            matchesCategory && matchesQuery && matchesRegion && matchesWholesale && matchesRetail && matchesOnssa && matchesGradeA
        }
    }

    val currentCategoryLabel = catalogCategories.firstOrNull { it.first == selectedCategoryId }?.second ?: "كل الأقسام"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        TraderSubTopBar(
            title = "الكتالوج والفلترة المتقدمة",
            badgeText = "${filtered.size} منتج",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Search & Filter Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FellahSearchBar(
                            query = searchQuery,
                            onQueryChange = onSearchChange,
                            placeholder = "ابحث عن محصول، صنف، أو جهة...",
                            modifier = Modifier.testTag("catalog_search_input"),
                        )

                        // Two Dropdown Filters: القسم & الجهة
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedButton(
                                    onClick = { categoryMenuExpanded = true },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, cs.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("catalog_category_dropdown"),
                                ) {
                                    Text(currentCategoryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), color = cs.onSurface)
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = cs.onSurfaceVariant)
                                }
                                DropdownMenu(
                                    expanded = categoryMenuExpanded,
                                    onDismissRequest = { categoryMenuExpanded = false },
                                ) {
                                    catalogCategories.forEach { (id, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                onCategorySelected(id)
                                                categoryMenuExpanded = false
                                            },
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedButton(
                                    onClick = { regionMenuExpanded = true },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, cs.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("catalog_region_dropdown"),
                                ) {
                                    Text(selectedRegion, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), color = cs.onSurface)
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = cs.onSurfaceVariant)
                                }
                                DropdownMenu(
                                    expanded = regionMenuExpanded,
                                    onDismissRequest = { regionMenuExpanded = false },
                                ) {
                                    catalogRegions.forEach { region ->
                                        DropdownMenuItem(
                                            text = { Text(region) },
                                            onClick = {
                                                selectedRegion = region
                                                regionMenuExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        // 4 Quick Attribute Chips: جملة | تقسيط | شهادة ONSSA | ممتاز A1
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = filterWholesale,
                                    onClick = { filterWholesale = !filterWholesale },
                                    label = { Text("جملة", fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("catalog_chip_wholesale"),
                                )
                            }
                            item {
                                FilterChip(
                                    selected = filterRetail,
                                    onClick = { filterRetail = !filterRetail },
                                    label = { Text("تقسيط", fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("catalog_chip_retail"),
                                )
                            }
                            item {
                                FilterChip(
                                    selected = filterOnssa,
                                    onClick = { filterOnssa = !filterOnssa },
                                    label = { Text("شهادة ONSSA", fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("catalog_chip_onssa"),
                                )
                            }
                            item {
                                FilterChip(
                                    selected = filterGradeA,
                                    onClick = { filterGradeA = !filterGradeA },
                                    label = { Text("ممتاز A1", fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("catalog_chip_grade_a"),
                                )
                            }
                        }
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
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(36.dp))
                            Text("لا توجد محاصيل تطابق الفلاتر الحالية", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            TextButton(
                                onClick = {
                                    onCategorySelected("all")
                                    selectedRegion = "كل الجهات"
                                    filterWholesale = false
                                    filterRetail = false
                                    filterOnssa = false
                                    filterGradeA = false
                                    onSearchChange("")
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("إعادة ضبط الفلاتر")
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { product ->
                    TraderCatalogProductCard(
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
}

@Composable
private fun TraderCatalogProductCard(
    product: Product,
    isFavorite: Boolean,
    onOpenDetails: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val uriBitmap = rememberUriImageBitmap(product.imageUri ?: product.imageUris.firstOrNull())
    val hasOnssa = !product.certAr.contains("بدون")
    val minLabel = if (product.minOrderQty > 1) "${product.minOrderQty} ${product.unitAr}" else "50 كغ"

    Surface(
        onClick = onOpenDetails,
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("catalog_product_${product.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        modifier = Modifier.size(76.dp).clip(RoundedCornerShape(14.dp)),
                    )
                } else {
                    Image(
                        painter = painterResource(product.imageRes),
                        contentDescription = product.nameAr,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(76.dp).clip(RoundedCornerShape(14.dp)),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(product.nameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    Text("${product.originAr} • ${if (hasOnssa) "ONSSA معتمد" else "غير معتمد"}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${formatMad(product.priceMad)} / ${product.unitAr}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.primary,
                        )
                        Text(
                            text = "• أدنى جملة: $minLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "مفضلة",
                        tint = if (isFavorite) cs.error else cs.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenDetails,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, cs.primary),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("عرض التفاصيل", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                }
                Button(
                    onClick = onAddToCart,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("أضف للسلة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
