package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FellahSampleData
import com.example.model.TenderBid
import com.example.model.TenderMarketTab
import com.example.ui.components.TraderSubTopBar
import com.example.ui.theme.*

/**
 * Trader Screen 2 (b2b_642a4e86): الجملة والمناقصات (B2B).
 * Main bottom-nav tab rendered under TraderTopBar & TraderBottomNavBar.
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
    val cs = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Section Header: الجملة والمناقصات + B2B Badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "الجملة والمناقصات",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = cs.primary.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = "B2B",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = cs.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
        }

        // Default Receiving Warehouse Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(cs.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Warehouse, contentDescription = null, tint = cs.primary)
                        }
                        Column {
                            Text("مخزن الاستلام الافتراضي", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(selectedWarehouse, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        }
                    }
                    FilledTonalButton(
                        onClick = { onOpenTenderMarket(TenderMarketTab.WAREHOUSE) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wholesale_change_warehouse_button"),
                    ) {
                        Text("تغيير", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // Primary CTA: إنشاء طلب عروض أسعار (RFQ)
        item {
            Button(
                onClick = onCreateRfq,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("wholesale_create_rfq_button"),
            ) {
                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("إنشاء طلب عروض أسعار (RFQ)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
        }

        // Open RFQs Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "طلبات عروض الأسعار (RFQ)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
                Text(
                    text = "2 مفتوحة",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.primary,
                )
            }
        }

        // RFQ #409
        item {
            RfqSummaryCard(
                code = "#RFQ-409",
                badgeText = "3 عروض جديدة",
                badgeBg = cs.secondaryContainer,
                badgeFg = cs.onSecondaryContainer,
                title = "10 طن بطاطس موسمية (Calibre A)",
                subtitle = "التسليم: $selectedWarehouse • الإغلاق: خلال يومين",
                primaryButtonText = "مقارنة العروض",
                isPrimaryFilled = true,
                onClick = onOpenTender,
                testTag = "rfq_card_409",
            )
        }

        // RFQ #402
        item {
            RfqSummaryCard(
                code = "#RFQ-402",
                badgeText = "قيد المراجعة",
                badgeBg = cs.surfaceContainerHigh,
                badgeFg = cs.onSurfaceVariant,
                title = "5 طن طماطم دائرية ممتازة",
                subtitle = "التسليم: الدار البيضاء • تلقى 2 عروض",
                primaryButtonText = "مقارنة العروض",
                isPrimaryFilled = false,
                onClick = onOpenTender,
                testTag = "rfq_card_402",
            )
        }

        // Escrow Contracts Header
        item {
            Text(
                text = "العقود الموقعة والجارية (Escrow)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        // Escrow Contract Card #ESC-2026-88
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "#ESC-2026-88",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurfaceVariant,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = cs.primary.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "ضمان مفعّل",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Text(
                        text = "تعاونية سوس الفلاحية — برتقال نافيل",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "28,500.00 درهم",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.primary,
                        )
                        FilledTonalButton(
                            onClick = onOpenContract,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wholesale_open_contract_button"),
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("عرض العقد", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RfqSummaryCard(
    code: String,
    badgeText: String,
    badgeBg: androidx.compose.ui.graphics.Color,
    badgeFg: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    primaryButtonText: String,
    isPrimaryFilled: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(code, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurfaceVariant)
                Surface(shape = RoundedCornerShape(999.dp), color = badgeBg) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            if (isPrimaryFilled) {
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("${testTag}_action"),
                ) {
                    Text(primaryButtonText, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            } else {
                OutlinedButton(
                    onClick = onClick,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, cs.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("${testTag}_action"),
                ) {
                    Text(primaryButtonText, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                }
            }
        }
    }
}

/**
 * Trader Screen 9 (md__1 #9): تفاصيل المناقصة ومقارنة العروض.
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
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        TraderSubTopBar(
            title = "تفاصيل المناقصة ومقارنة العروض",
            subtitle = "#RFQ-409 • 10 طن بطاطس موسمية",
            badgeText = "${FellahSampleData.tenderBids.size} عروض",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "مناقصة 10 طن بطاطس موسمية (Calibre A)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onPrimaryContainer,
                        )
                        Text(
                            text = "السعر الاسترشادي الأقصى: 4.80 درهم/كغ • الدفع محمي بعقد Escrow",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onPrimaryContainer.copy(alpha = 0.88f),
                        )
                    }
                }
            }

            item {
                Text(
                    text = "عروض التعاونيات والفلاحين (${FellahSampleData.tenderBids.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
            }

            items(FellahSampleData.tenderBids, key = { it.id }) { bid ->
                val isBest = bid.id == "bid_1"
                val isSelected = selectedBidId == bid.id
                TenderBidCompareCard(
                    bid = bid,
                    isRecommended = isBest,
                    isSelected = isSelected,
                    onAccept = {
                        onAcceptBid(bid.id)
                        onOpenTenderMarket(TenderMarketTab.ACCEPT)
                    },
                )
            }

            item {
                Button(
                    onClick = onOpenContract,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("tender_open_escrow_button"),
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("مراجعة عقد الضمان الموثق (Escrow)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun TenderBidCompareCard(
    bid: TenderBid,
    isRecommended: Boolean,
    isSelected: Boolean,
    onAccept: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) cs.primary else cs.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(bid.bidderName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        if (bid.verified) {
                            Icon(Icons.Rounded.Verified, contentDescription = "موثق", tint = cs.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text("${bid.regionAr} • التوصيل خلال ${bid.deliveryDays} أيام", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
                if (isRecommended) {
                    Surface(shape = RoundedCornerShape(999.dp), color = cs.primary.copy(alpha = 0.14f)) {
                        Text(
                            text = "أفضل عرض",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${bid.pricePerKg} درهم / كغ",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.primary,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = HarvestGold, modifier = Modifier.size(16.dp))
                    Text("${bid.rating}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                }
            }

            OutlinedButton(
                onClick = onAccept,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, cs.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("tender_accept_bid_${bid.id}"),
            ) {
                Text(
                    text = if (isSelected) "تم اختيار هذا العرض ✓" else "اعتماد هذا العرض",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.primary,
                )
            }
        }
    }
}
