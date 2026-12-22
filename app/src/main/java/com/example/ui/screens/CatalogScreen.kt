package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FellahSampleData
import com.example.model.Product
import com.example.ui.components.FellahProductCard
import com.example.ui.components.FellahSearchBar
import com.example.ui.theme.*

/**
 * Screen fellah_market_11: Categories & Catalog Grid Screen.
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
) {
    val filtered = products.filter { p ->
        val matchesCategory = selectedCategoryId == "all" || p.categoryId == selectedCategoryId
        val matchesQuery = searchQuery.isBlank() || p.nameAr.contains(searchQuery) || p.originAr.contains(searchQuery)
        matchesCategory && matchesQuery
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceCanvas),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(2) }) {
            FellahSearchBar(
                query = searchQuery,
                onQueryChange = onSearchChange,
                placeholder = "ابحث عن محصول، بذور، أو معدات...",
            )
        }

        item(span = { GridItemSpan(2) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FellahSampleData.catalogFilterChips) { (id, label) ->
                    val isSelected = selectedCategoryId == id
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) FarmGreenPrimary else SurfaceLowest,
                        border = BorderStroke(1.dp, if (isSelected) FarmGreenPrimary else CardBorderSage),
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clickable { onCategorySelected(id) }
                            .testTag("catalog_chip_$id"),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) SurfaceLowest else OnSurfaceCharcoal,
                            )
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(2) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "المنتجات المتوفرة (${filtered.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = OnSurfaceCharcoal,
                )
                Text(
                    text = "مباشرة من الضيعة",
                    style = MaterialTheme.typography.labelSmall,
                    color = FarmGreenPrimary,
                )
            }
        }

        items(filtered, key = { it.id }) { product ->
            FellahProductCard(
                product = product,
                isFavorite = product.id in favoriteIds,
                onProductClick = { onProductClick(product) },
                onFavoriteClick = { onFavoriteClick(product.id) },
                onAddToCart = { onAddToCart(product) },
            )
        }

        item(span = { GridItemSpan(2) }) {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
