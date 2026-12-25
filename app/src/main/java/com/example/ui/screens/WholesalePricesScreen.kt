package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Product
import com.example.model.WholesaleMarketCity
import com.example.model.WholesalePriceEntry
import com.example.state.formatMad
import com.example.ui.theme.*

/**
 * Daily Moroccan Wholesale Market Reference Prices Board
 * (Casablanca, Inezgane/Agadir, Meknes, Fes) with comparison against farmer's products.
 */
@Composable
fun WholesalePricesScreen(
    prices: List<WholesalePriceEntry>,
    myProducts: List<Product> = emptyList(),
    onBack: () -> Unit,
    onRefresh: () -> Unit = {},
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    var selectedCity by remember { mutableStateOf(WholesaleMarketCity.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredPrices = remember(prices, selectedCity, searchQuery) {
        prices.filter { entry ->
            val cityMatch = selectedCity == WholesaleMarketCity.ALL || entry.city == selectedCity
            val queryMatch = searchQuery.isBlank() ||
                entry.cropNameAr.contains(searchQuery.trim(), ignoreCase = true) ||
                entry.city.labelAr.contains(searchQuery.trim(), ignoreCase = true)
            cityMatch && queryMatch
        }
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            Surface(
                color = cs.surfaceContainerLowest,
                shadowElevation = 2.dp,
                border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("wholesale_prices_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = cs.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "أسعار أسواق الجملة اليومية",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                        )
                        Text(
                            text = "مؤشر استرشادي: الدار البيضاء • إنزكان • مكناس • فاس",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary,
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.size(48.dp).testTag("wholesale_prices_refresh_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "تحديث الأسعار", tint = cs.primary)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("wholesale_prices_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PrimarySoft,
                    border = BorderStroke(1.dp, FarmGreenPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Insights, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "قرار بيع مبني على معطيات السوق",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = PrimaryHarvest,
                            )
                            Text(
                                text = "قارن ثمن محصولك بمتوسط أسواق الجملة قبل التفاوض مع الوسطاء.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnSurfaceVariantOlive,
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث عن محصول (طماطم، بطاطس، بصل...)") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = cs.primary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("wholesale_prices_search_input"),
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WholesaleMarketCity.entries) { city ->
                        FilterChip(
                            selected = selectedCity == city,
                            onClick = { selectedCity = city },
                            label = { Text(city.labelAr) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("wholesale_city_${city.name.lowercase()}"),
                        )
                    }
                }
            }

            if (filteredPrices.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = OutlineSage, modifier = Modifier.size(36.dp))
                            Text("لا توجد أسعار مطابقة لبحثك", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                        }
                    }
                }
            } else {
                items(filteredPrices, key = { it.id }) { entry ->
                    val matchingProduct = myProducts.firstOrNull { prod ->
                        val firstWord = entry.cropNameAr.split(" ").firstOrNull().orEmpty()
                        firstWord.length >= 3 && prod.nameAr.contains(firstWord, ignoreCase = true)
                    }
                    val trendPositive = entry.trendPercent > 0.2
                    val trendNegative = entry.trendPercent < -0.2
                    val trendColor = when {
                        trendPositive -> FarmGreenPrimary
                        trendNegative -> ErrorRed
                        else -> OutlineSage
                    }
                    val trendIcon = when {
                        trendPositive -> Icons.AutoMirrored.Rounded.TrendingUp
                        trendNegative -> Icons.AutoMirrored.Rounded.TrendingDown
                        else -> Icons.AutoMirrored.Rounded.TrendingFlat
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("wholesale_card_${entry.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.cropNameAr,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface,
                                    )
                                    Text(
                                        text = "${entry.city.labelAr} • ${entry.updatedLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = trendColor.copy(alpha = 0.12f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(trendIcon, contentDescription = null, tint = trendColor, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = if (entry.trendPercent > 0) "+${entry.trendPercent}%" else "${entry.trendPercent}%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = trendColor,
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PriceBandPill("الأدنى", formatMad(entry.minPriceMad), cs.surfaceContainerLow, cs.onSurface, Modifier.weight(1f))
                                PriceBandPill("المتوسط", formatMad(entry.avgPriceMad), PrimarySoft, PrimaryHarvest, Modifier.weight(1f))
                                PriceBandPill("الأعلى", formatMad(entry.maxPriceMad), SecondaryContainerAmber.copy(alpha = 0.25f), OnSurfaceCharcoal, Modifier.weight(1f))
                            }

                            if (matchingProduct != null) {
                                val diff = matchingProduct.priceMad - entry.avgPriceMad
                                val compareText = when {
                                    diff > 0.2 -> "سعرك (${formatMad(matchingProduct.priceMad)}) أعلى من متوسط الجملة بـ ${formatMad(diff)}"
                                    diff < -0.2 -> "سعرك (${formatMad(matchingProduct.priceMad)}) تنافسي أقل من المتوسط بـ ${formatMad(-diff)}"
                                    else -> "سعرك (${formatMad(matchingProduct.priceMad)}) مطابق لمتوسط سوق الجملة"
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = cs.primary.copy(alpha = 0.08f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Rounded.CompareArrows, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "مقارنة مع محصولك: $compareText",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = cs.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceBandPill(
    label: String,
    value: String,
    bgColor: androidx.compose.ui.graphics.Color,
    fgColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.78f))
            Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = fgColor)
        }
    }
}
