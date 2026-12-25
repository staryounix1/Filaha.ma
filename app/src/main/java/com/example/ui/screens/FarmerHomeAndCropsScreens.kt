package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CachedWeatherSnapshot
import com.example.model.FarmerCropTab
import com.example.model.IncomingOrder
import com.example.model.Product
import com.example.ui.theme.*
import com.example.util.rememberUriImageBitmap
import java.util.Locale

private fun formatMadPlain(amount: Double): String {
    return if (amount % 1.0 == 0.0) {
        String.format(Locale.US, "%,d درهم", amount.toLong())
    } else {
        String.format(Locale.US, "%,.2f درهم", amount)
    }
}

private fun formatMadPerUnit(amount: Double, unit: String): String =
    String.format(Locale.US, "%.2f درهم/%s", amount, unit.ifBlank { "كغ" })

/**
 * Screen 1 (html__13): منصة الفلاح — الرئيسية (لوحة الفلاح)
 */
@Composable
fun FarmerHomeScreen(
    farmerName: String,
    farmerRegion: String,
    activeCropsCount: Int,
    newOrdersCount: Int,
    walletBalanceMad: Double,
    liveWeather: CachedWeatherSnapshot?,
    latestNewOrder: IncomingOrder?,
    onAddCrop: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenReports: () -> Unit,
    onAcceptOrder: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val primarySoftBg = if (isDark) cs.primaryContainer.copy(alpha = 0.45f) else PrimarySoft
    val primarySoftFg = if (isDark) cs.onPrimaryContainer else OnPrimarySoftCompat(cs.primary)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // 1. Farmer / Cooperative Identity Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(primarySoftBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = primarySoftFg,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = farmerName.ifBlank { "تعاونية سوس الفلاحية" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = primarySoftBg,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = primarySoftFg,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = "موثق ONSSA",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = primarySoftFg,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = farmerRegion,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // 2. Today's Metrics (أرقام اليوم) 2x2 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "أرقام اليوم",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FarmerKpiCard(
                        title = "المحاصيل النشطة",
                        value = "$activeCropsCount محصول",
                        icon = Icons.Rounded.Eco,
                        iconTint = cs.primary,
                        valueColor = cs.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    FarmerKpiCard(
                        title = "طلبات واردة جديدة",
                        value = "$newOrdersCount طلبات",
                        icon = Icons.Rounded.Inbox,
                        iconTint = cs.secondary,
                        valueColor = cs.secondary,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FarmerKpiCard(
                        title = "الرصيد المتاح",
                        value = formatMadPlain(walletBalanceMad),
                        icon = Icons.Rounded.AccountBalanceWallet,
                        iconTint = cs.primary,
                        valueColor = cs.primary,
                        modifier = Modifier.weight(1f),
                    )
                    FarmerKpiCard(
                        title = "معدل التقييم",
                        value = "4.9 / 5",
                        icon = Icons.Rounded.Star,
                        iconTint = cs.secondary,
                        valueColor = cs.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 3. Live Weather & Agricultural Alert Card
        item {
            val tempC = liveWeather?.temperatureC?.toInt() ?: 26
            val cond = liveWeather?.conditionAr ?: "مشمس ومستقر"
            val humidity = liveWeather?.humidityPct ?: 42
            val advisory = liveWeather?.advisoryAr
                ?: "تنبيه زراعي: ينصح بالري الصباحي قبل الساعة 09:00 لتقليل التبخر والحفاظ على جودة الطماطم والحوامض."
            val regionShort = farmerRegion.substringBefore("—").substringBefore("-").trim()

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenWeather() }
                    .testTag("farmer_home_weather_card"),
                shape = RoundedCornerShape(16.dp),
                color = if (isDark) cs.primaryContainer else FarmGreenDeep,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = null,
                                tint = FarmGreenFixed,
                                modifier = Modifier.size(32.dp),
                            )
                            Column {
                                Text(
                                    text = "طقس $regionShort اليوم",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FarmGreenFixed,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${tempC}°C • $cond",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = SurfaceLowest,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SurfaceLowest.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = "رطوبة $humidity%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = SurfaceLowest,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceLowest.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WaterDrop,
                                contentDescription = null,
                                tint = FarmGreenFixed,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = advisory,
                                style = MaterialTheme.typography.bodySmall,
                                color = SurfaceLowest,
                            )
                        }
                    }
                }
            }
        }

        // 4. Quick Actions (إجراءات سريعة)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "إجراءات سريعة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FarmerQuickActionButton(
                        label = "إضافة محصول جديد",
                        icon = Icons.Rounded.AddCircle,
                        isPrimary = true,
                        iconTint = cs.onPrimary,
                        onClick = onAddCrop,
                        testTag = "farmer_quick_add_crop",
                        modifier = Modifier.weight(1f),
                    )
                    FarmerQuickActionButton(
                        label = "آخر الطلبات الواردة",
                        icon = Icons.Rounded.LocalShipping,
                        isPrimary = false,
                        iconTint = cs.secondary,
                        onClick = onOpenOrders,
                        testTag = "farmer_quick_orders",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FarmerQuickActionButton(
                        label = "الطقس والتنبيهات",
                        icon = Icons.Rounded.Cloud,
                        isPrimary = false,
                        iconTint = cs.primary,
                        onClick = onOpenWeather,
                        testTag = "farmer_quick_weather",
                        modifier = Modifier.weight(1f),
                    )
                    FarmerQuickActionButton(
                        label = "تقارير المبيعات",
                        icon = Icons.Rounded.BarChart,
                        isPrimary = false,
                        iconTint = cs.primary,
                        onClick = onOpenReports,
                        testTag = "farmer_quick_reports",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 5. Latest Incoming Order Preview
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "أحدث طلب وارد",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                    )
                    TextButton(onClick = onOpenOrders) {
                        Text(
                            text = "عرض الكل ($newOrdersCount)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.primary,
                        )
                    }
                }

                if (latestNewOrder != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = latestNewOrder.id,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "${latestNewOrder.traderNameAr} — ${latestNewOrder.locationAr}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isDark) cs.secondaryContainer else WarningSoft,
                                ) {
                                    Text(
                                        text = "جديد",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isDark) cs.onSecondaryContainer else OnWarningSoft,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Text(
                                text = latestNewOrder.itemsSummaryAr,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )

                            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = formatMadPlain(latestNewOrder.totalMad),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.primary,
                                )
                                Button(
                                    onClick = { onAcceptOrder(latestNewOrder.id) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("farmer_home_accept_order"),
                                ) {
                                    Text(
                                        text = "قبول الطلب",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, tint = cs.primary, modifier = Modifier.size(32.dp))
                            Text(
                                text = "لا توجد طلبات جديدة بانتظار المراجعة حالياً",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FarmerKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.heightIn(min = 96.dp),
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FarmerQuickActionButton(
    label: String,
    icon: ImageVector,
    isPrimary: Boolean,
    iconTint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .heightIn(min = 58.dp)
            .clickable { onClick() }
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = if (isPrimary) cs.primary else cs.surfaceContainerLowest,
        border = if (isPrimary) null else BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                color = if (isPrimary) cs.onPrimary else cs.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private enum class CropFilter(val label: String) {
    ALL("الكل"),
    ACTIVE("نشط"),
    LOW("مخزون منخفض"),
    OUT("منتهي"),
}

/**
 * Screen 2 (html__14): منصة الفلاح — محاصيلي (إدارة السلعة)
 */
@Composable
fun FarmerCropsScreen(
    products: List<Product>,
    currentUserId: String?,
    onAddCrop: () -> Unit,
    onDuplicateCrop: (Product) -> Unit = {},
    onOpenCropModal: (Product, FarmerCropTab) -> Unit,
    onTogglePause: (String) -> Unit,
    onDeleteCrop: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(CropFilter.ALL) }
    var pendingDelete by remember { mutableStateOf<Product?>(null) }

    // Scope strictly to farmer's own listings when signed into Supabase
    val myCrops = remember(products, currentUserId) {
        if (currentUserId != null) {
            val own = products.filter { it.sellerId == currentUserId }
            own.ifEmpty { emptyList() }
        } else {
            products
        }
    }

    val activeCount = remember(myCrops) { myCrops.count { !it.isPaused && it.stockKg > 20 } }
    val lowCount = remember(myCrops) { myCrops.count { !it.isPaused && it.stockKg in 1..20 } }
    val outCount = remember(myCrops) { myCrops.count { it.stockKg <= 0 } }

    val visibleCrops = remember(myCrops, search, filter) {
        myCrops.filter { p ->
            val matchQuery = search.isBlank() ||
                p.nameAr.contains(search, ignoreCase = true) ||
                p.originAr.contains(search, ignoreCase = true)
            val matchFilter = when (filter) {
                CropFilter.ALL -> true
                CropFilter.ACTIVE -> !p.isPaused && p.stockKg > 20
                CropFilter.LOW -> !p.isPaused && p.stockKg in 1..20
                CropFilter.OUT -> p.stockKg <= 0
            }
            matchQuery && matchFilter
        }
    }

    if (pendingDelete != null) {
        val target = pendingDelete!!
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف المحصول؟", fontWeight = FontWeight.Bold) },
            text = { Text("هل أنت متأكد من حذف «${target.nameAr}» نهائياً من قائمة محاصيلك؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCrop(target.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error),
                ) {
                    Text("تأكيد الحذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("إلغاء") }
            },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "محاصيلي",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                    )
                    Text(
                        text = "${myCrops.size} محصول مسجل",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ابحث في محاصيلك...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = cs.onSurfaceVariant) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = cs.surfaceContainerLowest,
                        unfocusedContainerColor = cs.surfaceContainerLowest,
                        unfocusedBorderColor = cs.outlineVariant.copy(alpha = 0.6f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("farmer_crops_search"),
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CropFilterChip("الكل (${myCrops.size})", filter == CropFilter.ALL) { filter = CropFilter.ALL }
                    CropFilterChip("نشط ($activeCount)", filter == CropFilter.ACTIVE) { filter = CropFilter.ACTIVE }
                    CropFilterChip("مخزون منخفض ($lowCount)", filter == CropFilter.LOW) { filter = CropFilter.LOW }
                    CropFilterChip("منتهي ($outCount)", filter == CropFilter.OUT) { filter = CropFilter.OUT }
                }
            }

            if (visibleCrops.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = cs.primary, modifier = Modifier.size(40.dp))
                            Text(
                                text = if (myCrops.isEmpty()) "لم تضف أي محصول بعد" else "لا توجد محاصيل تطابق البحث",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                            )
                            Text(
                                text = "أضف محصولك الأول مع الصور والسعر ليظهر مباشرة للتجار.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                            Button(
                                onClick = onAddCrop,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إضافة محصول جديد")
                            }
                        }
                    }
                }
            } else {
                items(visibleCrops, key = { it.id }) { crop ->
                    FarmerCropManageCard(
                        crop = crop,
                        isDark = isDark,
                        onEditPrice = { onOpenCropModal(crop, FarmerCropTab.PRICE) },
                        onPromote = { onOpenCropModal(crop, FarmerCropTab.PROMOTE) },
                        onDetails = { onOpenCropModal(crop, FarmerCropTab.DETAILS) },
                        onDuplicate = { onDuplicateCrop(crop) },
                        onPauseOrDelete = {
                            if (crop.stockKg <= 20) pendingDelete = crop else onTogglePause(crop.id)
                        },
                    )
                }
            }
        }

        // Large Pill FAB (+ إضافة محصول)
        ExtendedFloatingActionButton(
            onClick = onAddCrop,
            containerColor = cs.primary,
            contentColor = cs.onPrimary,
            shape = RoundedCornerShape(999.dp),
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = {
                Text(
                    text = "إضافة محصول",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .heightIn(min = 52.dp)
                .testTag("farmer_crops_add_fab"),
        )
    }
}

@Composable
private fun CropFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) cs.primary else cs.surfaceContainerLowest,
        border = if (selected) null else BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable { onClick() },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FarmerCropManageCard(
    crop: Product,
    isDark: Boolean,
    onEditPrice: () -> Unit,
    onPromote: () -> Unit,
    onDetails: () -> Unit,
    onDuplicate: () -> Unit,
    onPauseOrDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isOut = crop.stockKg <= 0
    val isLow = !isOut && crop.stockKg <= 20
    val statusLabel = when {
        crop.isPaused -> "موقوف"
        isOut -> "منتهي"
        isLow -> "مخزون منخفض"
        else -> "نشط"
    }
    val statusBg = when {
        crop.isPaused || isOut -> cs.errorContainer
        isLow -> if (isDark) cs.secondaryContainer else WarningSoft
        else -> if (isDark) cs.primaryContainer.copy(alpha = 0.5f) else PrimarySoft
    }
    val statusFg = when {
        crop.isPaused || isOut -> cs.onErrorContainer
        isLow -> if (isDark) cs.onSecondaryContainer else OnWarningSoft
        else -> if (isDark) cs.onPrimaryContainer else cs.primary
    }
    val imgBitmap = rememberUriImageBitmap(crop.imageUri)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(statusBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (imgBitmap != null) {
                            Image(
                                bitmap = imgBitmap,
                                contentDescription = crop.nameAr,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Image(
                                painter = painterResource(id = crop.imageRes),
                                contentDescription = crop.nameAr,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = crop.nameAr,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "المخزون: ${crop.stockKg} ${crop.unitAr} • ${formatMadPerUnit(crop.priceMad, crop.unitAr)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(shape = RoundedCornerShape(999.dp), color = statusBg) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

            // 4-action footer row matching html__14
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CropMiniAction(
                    label = "السعر",
                    icon = Icons.Rounded.Edit,
                    bg = cs.surfaceContainerLow,
                    fg = cs.onSurface,
                    onClick = onEditPrice,
                    modifier = Modifier.weight(1f),
                )
                CropMiniAction(
                    label = "ترويج",
                    icon = Icons.Rounded.Campaign,
                    bg = if (isOut) cs.surfaceContainerLow else if (isDark) cs.secondaryContainer else WarningSoft,
                    fg = if (isOut) cs.onSurfaceVariant else if (isDark) cs.onSecondaryContainer else OnWarningSoft,
                    onClick = onPromote,
                    modifier = Modifier.weight(1f),
                )
                CropMiniAction(
                    label = "تفاصيل",
                    icon = Icons.Rounded.Info,
                    bg = cs.surfaceContainerLow,
                    fg = cs.onSurface,
                    onClick = onDetails,
                    modifier = Modifier.weight(1f),
                )
                CropMiniAction(
                    label = when {
                        isOut || isLow -> "حذف"
                        crop.isPaused -> "تفعيل"
                        else -> "إيقاف"
                    },
                    icon = when {
                        isOut || isLow -> Icons.Rounded.Delete
                        crop.isPaused -> Icons.Rounded.PlayCircle
                        else -> Icons.Rounded.PauseCircle
                    },
                    bg = if (crop.isPaused) cs.primaryContainer.copy(alpha = 0.5f) else cs.errorContainer,
                    fg = if (crop.isPaused) cs.primary else cs.onErrorContainer,
                    onClick = onPauseOrDelete,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedButton(
                onClick = onDuplicate,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("crop_duplicate_${crop.id}"),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("نسخ وإعادة نشر بضغطة واحدة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun CropMiniAction(
    label: String,
    icon: ImageVector,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun OnPrimarySoftCompat(fallback: androidx.compose.ui.graphics.Color): androidx.compose.ui.graphics.Color =
    if (fallback == FarmGreenPrimary) PrimaryHarvest else fallback
