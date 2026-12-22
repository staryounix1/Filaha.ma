package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FellahSampleData
import com.example.model.TenderMarketTab
import com.example.state.formatMad
import com.example.ui.components.FellahSubHeader
import com.example.ui.components.VerifiedFarmChip
import com.example.ui.theme.*

/**
 * Screen fellah_market_8: Wholesaler / B2B Dashboard.
 */
@Composable
fun WholesalerScreen(
    onBack: () -> Unit,
    onOpenTender: () -> Unit,
    onCreateRfq: () -> Unit,
    onOpenContract: () -> Unit,
    selectedWarehouse: String = "مخزن برشيد المركزي",
    onOpenTenderMarket: (TenderMarketTab) -> Unit = {},
) {
    BackHandler { onBack() }

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = {
            FellahSubHeader(
                title = "فضاء تاجر الجملة B2B",
                onBack = onBack,
                actionIcon = Icons.Rounded.AddCircle,
                actionDescription = "مناقصة جديدة",
                onAction = onCreateRfq,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(shape = RoundedCornerShape(22.dp), color = FarmGreenDeep) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(SurfaceLowest.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = FarmGreenFixed)
                                }
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("مجموعة الأطلس للتموين", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SurfaceLowest)
                                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = FarmGreenFixed, modifier = Modifier.size(16.dp))
                                    }
                                    Text("معرف التاجر: #MA-WHL-8942", style = MaterialTheme.typography.labelSmall, color = SurfaceLowest.copy(alpha = 0.85f))
                                }
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = HarvestGold) {
                                Text("VIP جملة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }

                        HorizontalDivider(color = SurfaceLowest.copy(alpha = 0.18f))

                        Text("التسهيلات الائتمانية المتاحة (Plafond Crédit)", style = MaterialTheme.typography.labelSmall, color = SurfaceLowest.copy(alpha = 0.85f))
                        Text("480,000 د.م", style = MaterialTheme.typography.displayMedium, color = SurfaceLowest)
                        LinearProgressIndicator(
                            progress = { 0.32f },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                            color = HarvestGold,
                            trackColor = SurfaceLowest.copy(alpha = 0.2f),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("المستخدم: 32%", style = MaterialTheme.typography.labelSmall, color = SurfaceLowest.copy(alpha = 0.85f))
                            Text("مستحق: 12 يوم", style = MaterialTheme.typography.labelSmall, color = HarvestFixed)
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WholesaleMetric("142.5 طن", "حجم الشهر الحالي", "+18%", Icons.Rounded.TrendingUp, Modifier.weight(1f))
                    WholesaleMetric("6 شاحنات", "قيد الشحن المبرد", "نشط", Icons.Rounded.LocalShipping, Modifier.weight(1f))
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onCreateRfq,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("طلب عروض (RFQ)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    OutlinedButton(
                        onClick = onOpenContract,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, FarmGreenPrimary),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("عقود الضمان", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onOpenTenderMarket(TenderMarketTab.WAREHOUSE) },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, CardBorderSage),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Warehouse, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(selectedWarehouse.take(16), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onOpenTenderMarket(TenderMarketTab.BID) },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, SecondaryAmber),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Rounded.PriceChange, contentDescription = null, tint = SecondaryAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تقديم عرض سعر", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SecondaryAmber, maxLines = 1)
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenTender() },
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceLowest,
                    border = BorderStroke(1.dp, CardBorderSage),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Surface(shape = RoundedCornerShape(999.dp), color = HarvestGold.copy(alpha = 0.2f)) {
                                Text("نشطة - بانتظار القرار", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = HarvestTertiary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                            Text("#TQ-710", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
                        }
                        Text("توريد بطاطس ديسيري (Désirée) - 30 طن", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("مستودع مديونة - الدار البيضاء • السعر الاسترشادي: 2.80 د.م/كغ", style = MaterialTheme.typography.bodySmall, color = OutlineSage)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("ينتهي خلال: 14 ساعة و 25 دقيقة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = HarvestOrange)
                            Text("عرض التفاصيل ←", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WholesaleMetric(value: String, label: String, badge: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Icon(icon, contentDescription = null, tint = FarmGreenPrimary)
                Text(badge, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldVerified)
            }
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = OutlineSage)
        }
    }
}

/**
 * Screen fellah_market_6: B2B Tender / RFQ Details (#TQ-710).
 */
@Composable
fun TenderDetailsScreen(
    selectedBidId: String?,
    onBack: () -> Unit,
    onAcceptBid: (String) -> Unit,
    onOpenContract: () -> Unit,
    onOpenTenderMarket: (TenderMarketTab) -> Unit = {},
) {
    BackHandler { onBack() }

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = {
            FellahSubHeader(
                title = "تفاصيل المناقصة #TQ-710",
                onBack = onBack,
                actionIcon = Icons.Rounded.VerifiedUser,
                actionDescription = "عقد الضمان",
                onAction = onOpenContract,
            )
        },
        bottomBar = {
            Surface(color = SurfaceLowest, shadowElevation = 8.dp) {
                Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                    Button(
                        onClick = onOpenContract,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("مراجعة عقد الضمان الموثق (Escrow)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VerifiedFarmChip("نشطة - بانتظار القرار")
                        Text("توريد بطاطس ديسيري (Désirée) - 30 طن", style = MaterialTheme.typography.headlineMedium)
                        Text("المنطقة اللوجستية مديونة - الدار البيضاء", style = MaterialTheme.typography.bodySmall, color = OutlineSage)
                        HorizontalDivider(color = CardBorderSage)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("الكمية المطلوبة", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                                Text("30 طن", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
                            }
                            Column {
                                Text("السعر الاسترشادي", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                                Text("2.80 د.م/كغ", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = HarvestTertiary)
                            }
                        }
                        Text("درجة أولى (Calibre A)، خالية من العيوب، إنتاج موسمي حديث. أكياس شبكية 25 كغ أو صناديق بلاستيكية مكدسة.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantOlive)
                    }
                }
            }

            item {
                Text("العروض المقدمة من التعاونيات (${FellahSampleData.tenderBids.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }

            items(FellahSampleData.tenderBids, key = { it.id }) { bid ->
                val accepted = selectedBidId == bid.id
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (accepted) FarmGreenPrimary.copy(alpha = 0.08f) else SurfaceLowest,
                    border = BorderStroke(if (accepted) 2.dp else 1.dp, if (accepted) FarmGreenPrimary else CardBorderSage),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(bid.bidderName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("${bid.regionAr} • تسليم خلال ${bid.deliveryDays} أيام • ★ ${bid.rating}", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                            }
                            Text("${formatMad(bid.pricePerKg)}/كغ", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = FarmGreenPrimary)
                        }
                        Button(
                            onClick = {
                                onAcceptBid(bid.id)
                                onOpenTenderMarket(TenderMarketTab.ACCEPT)
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (accepted) EmeraldVerified else FarmGreenAction),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(if (accepted) "تم قبول العرض المبدئي ✓" else "اعتماد هذا العرض", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}
