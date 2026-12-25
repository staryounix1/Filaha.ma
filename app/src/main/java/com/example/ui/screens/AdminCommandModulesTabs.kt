package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.*
import com.example.util.openWhatsAppChat
import java.util.Locale

enum class AdminManageSubTab(val key: String, val labelAr: String) {
    USERS("users", "المستخدمون"),
    AUCTIONS("auctions", "المزادات"),
    CROPS("crops", "المحاصيل"),
    INPUTS_CONTRACTS("inputs", "المدخلات والعقود"),
    MACHINERY_COLD("machinery", "الآليات والتبريد"),
    WHOLESALE("wholesale", "أسعار الجملة"),
}

enum class AdminVerifySubTab(val key: String, val labelAr: String) {
    KYC("kyc", "توثيق الوثائق"),
    DISPUTES("disputes", "النزاعات"),
    ALERTS("alerts", "التنبيهات"),
}

data class AdminCommandCallbacks(
    val onReviewVerification: (submissionId: String, approve: Boolean) -> Unit = { _, _ -> },
    val onReviewWithdrawal: (txId: String, approve: Boolean) -> Unit = { _, _ -> },
    val onResolveDispute: (disputeId: String, resolution: DisputeStatus, note: String) -> Unit = { _, _, _ -> },
    val onResolveAlert: (String) -> Unit = {},
    val onUpdateUserStatus: (userId: String, status: AdminUserAccountStatus, reason: String) -> Unit = { _, _, _ -> },
    val onToggleAuctionPaused: (String) -> Unit = {},
    val onExtendAuction: (String) -> Unit = {},
    val onToggleAuctionClosed: (String) -> Unit = {},
    val onToggleProductPaused: (String) -> Unit = {},
    val onDeleteProduct: (String) -> Unit = {},
    val onToggleGroupDealOpen: (String) -> Unit = {},
    val onUpdateContractStatus: (String, SupplyContractStatus) -> Unit = { _, _ -> },
    val onToggleMachineryAvailable: (String) -> Unit = {},
    val onToggleColdStorageActive: (String) -> Unit = {},
    val onAddWholesalePrice: (WholesaleMarketCity, String, Double) -> Unit = { _, _, _ -> },
    val onUpdateFeatureFlags: ((AdminFeatureFlags) -> AdminFeatureFlags, String, Boolean) -> Unit = { _, _, _ -> },
    val onUpdateFeeConfig: (AdminFeeConfig) -> Unit = {},
)

internal fun LazyListScope.commandManageItems(
    selectedSubTab: AdminManageSubTab,
    onSelectSubTab: (AdminManageSubTab) -> Unit,
    users: List<AdminManagedUser>,
    auctions: List<FlashAuction>,
    products: List<Product>,
    groupDeals: List<GroupInputDeal>,
    contracts: List<PreHarvestContract>,
    machinery: List<MachineryListing>,
    coldHubs: List<ColdStorageHub>,
    wholesalePrices: List<WholesalePriceEntry>,
    onRequestUserAction: (AdminManagedUser, AdminUserAccountStatus) -> Unit,
    callbacks: AdminCommandCallbacks,
) {
    item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AdminManageSubTab.entries) { sub ->
                val active = sub == selectedSubTab
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) PrimaryHarvest else SurfaceLowest,
                    border = if (active) null else BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelectSubTab(sub) }
                        .testTag("admin_manage_sub_${sub.key}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(
                            text = sub.labelAr,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (active) SurfaceLowest else TextSecondarySheet,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

    when (selectedSubTab) {
        AdminManageSubTab.USERS -> {
            item {
                SectionHintCard(
                    title = "إدارة الحسابات والحظر والتعليق",
                    subtitle = "تحكم فوري في تفعيل، تقييد المزادات، تعليق، أو حظر الحسابات مع توثيق السبب في سجل الرقابة.",
                )
            }
            items(users, key = { it.id }) { user ->
                ManagedUserCard(
                    user = user,
                    onRequestAction = { status -> onRequestUserAction(user, status) },
                )
            }
        }

        AdminManageSubTab.AUCTIONS -> {
            item {
                SectionHintCard(
                    title = "برج مراقبة المزادات السريعة",
                    subtitle = "إيقاف مؤقت للمراجعة، تمديد الوقت ساعتين، أو إغلاق/إعادة فتح أي مزاد مباشر.",
                )
            }
            items(auctions, key = { it.id }) { auc ->
                AdminAuctionControlCard(
                    auction = auc,
                    onTogglePause = { callbacks.onToggleAuctionPaused(auc.id) },
                    onExtend = { callbacks.onExtendAuction(auc.id) },
                    onToggleClose = { callbacks.onToggleAuctionClosed(auc.id) },
                )
            }
        }

        AdminManageSubTab.CROPS -> {
            item {
                SectionHintCard(
                    title = "الرقابة على المحاصيل والإعلانات",
                    subtitle = "إخفاء أو إعادة تفعيل المحاصيل أو حذف الإعلانات المخالفة فوراً.",
                )
            }
            items(products.take(20), key = { it.id }) { prod ->
                AdminProductControlCard(
                    product = prod,
                    onTogglePause = { callbacks.onToggleProductPaused(prod.id) },
                    onDelete = { callbacks.onDeleteProduct(prod.id) },
                )
            }
        }

        AdminManageSubTab.INPUTS_CONTRACTS -> {
            item {
                Text("الشراء الجماعي للمدخلات (${groupDeals.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
            }
            items(groupDeals, key = { it.id }) { deal ->
                AdminToggleEntityCard(
                    title = deal.titleAr,
                    subtitle = "${deal.supplierAr} • ${deal.pledgedQty}/${deal.targetQty} ${deal.unitAr}",
                    badgeText = if (deal.isOpen) "مفتوح" else "مغلق",
                    isActive = deal.isOpen,
                    toggleLabel = if (deal.isOpen) "إغلاق العرض" else "إعادة فتح",
                    onToggle = { callbacks.onToggleGroupDealOpen(deal.id) },
                    tag = "admin_deal_toggle_${deal.id}",
                )
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text("العقود الموسمية قبل الحصاد (${contracts.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
            }
            items(contracts, key = { it.id }) { contract ->
                val isActive = contract.status == SupplyContractStatus.ACTIVE
                AdminToggleEntityCard(
                    title = "${contract.cropNameAr} • ${contract.buyerNameAr}",
                    subtitle = "${contract.qtyPerDeliveryKg} كغ (${contract.frequency.labelAr}) • ${String.format(Locale.US, "%.2f", contract.agreedPricePerKgMad)} د.م/كغ",
                    badgeText = contract.status.labelAr,
                    isActive = isActive || contract.status == SupplyContractStatus.OPEN,
                    toggleLabel = if (isActive) "إيقاف مؤقت" else "تفعيل العقد",
                    onToggle = {
                        callbacks.onUpdateContractStatus(
                            contract.id,
                            if (isActive) SupplyContractStatus.PAUSED else SupplyContractStatus.ACTIVE,
                        )
                    },
                    tag = "admin_contract_toggle_${contract.id}",
                )
            }
        }

        AdminManageSubTab.MACHINERY_COLD -> {
            item {
                Text("الآليات والكراء الفلاحي (${machinery.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
            }
            items(machinery, key = { it.id }) { m ->
                AdminToggleEntityCard(
                    title = m.titleAr,
                    subtitle = "${m.ownerNameAr} • ${m.regionAr} • ${String.format(Locale.US, "%.0f", m.pricePerDayMad)} د.م/يوم",
                    badgeText = if (m.available) "متاح" else "معطل",
                    isActive = m.available,
                    toggleLabel = if (m.available) "تعطيل" else "تفعيل",
                    onToggle = { callbacks.onToggleMachineryAvailable(m.id) },
                    tag = "admin_mach_toggle_${m.id}",
                )
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text("محطات التبريد والتلفيف (${coldHubs.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
            }
            items(coldHubs, key = { it.id }) { hub ->
                AdminToggleEntityCard(
                    title = hub.nameAr,
                    subtitle = "${hub.cityAr} • متاح ${hub.availableTons}/${hub.capacityTons} طن • ${hub.tempRangeLabel}",
                    badgeText = if (hub.isActive) "نشطة" else "متوقفة",
                    isActive = hub.isActive,
                    toggleLabel = if (hub.isActive) "تعطيل المحطة" else "تفعيل المحطة",
                    onToggle = { callbacks.onToggleColdStorageActive(hub.id) },
                    tag = "admin_hub_toggle_${hub.id}",
                )
            }
        }

        AdminManageSubTab.WHOLESALE -> {
            item {
                AdminWholesaleAddCard(onAdd = callbacks.onAddWholesalePrice)
            }
            items(wholesalePrices.take(15), key = { it.id }) { wp ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceLowest,
                    border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(wp.cropNameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                            Text("${wp.city.labelAr} • ${wp.updatedLabel}", style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet)
                        }
                        Surface(shape = RoundedCornerShape(999.dp), color = PrimarySoft) {
                            Text(
                                text = "${String.format(Locale.US, "%.2f", wp.avgPriceMad)} د.م/${wp.unitAr}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                color = PrimaryHarvest,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHintCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PrimarySoft.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet)
        }
    }
}

@Composable
private fun ManagedUserCard(
    user: AdminManagedUser,
    onRequestAction: (AdminUserAccountStatus) -> Unit,
) {
    val context = LocalContext.current
    val (bg, fg) = when (user.status) {
        AdminUserAccountStatus.ACTIVE -> PrimarySoft to PrimaryHarvest
        AdminUserAccountStatus.BID_RESTRICTED -> WarningSoft to OnWarningSoft
        AdminUserAccountStatus.SUSPENDED -> WarningSoft to SecondaryAmber
        AdminUserAccountStatus.BANNED -> ErrorContainerLight to ErrorRed
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("admin_user_card_${user.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(user.nameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                    Text("${user.role.labelAr} • ${user.regionAr} • ${user.ordersCount} عملية", style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet)
                }
                Surface(shape = RoundedCornerShape(999.dp), color = bg) {
                    Text(user.status.labelAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = fg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
            if (user.statusReasonAr.isNotBlank()) {
                Text("السبب: ${user.statusReasonAr}", style = MaterialTheme.typography.labelSmall, color = SecondaryAmber)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (user.status != AdminUserAccountStatus.ACTIVE) {
                    Button(
                        onClick = { onRequestAction(AdminUserAccountStatus.ACTIVE) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_user_activate_${user.id}"),
                    ) {
                        Text("تفعيل", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                } else {
                    OutlinedButton(
                        onClick = { onRequestAction(AdminUserAccountStatus.BID_RESTRICTED) },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, SecondaryAmber.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text("تقييد", color = SecondaryAmber, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                }
                if (user.status != AdminUserAccountStatus.SUSPENDED) {
                    OutlinedButton(
                        onClick = { onRequestAction(AdminUserAccountStatus.SUSPENDED) },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, SecondaryAmber.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_user_suspend_${user.id}"),
                    ) {
                        Text("تعليق", color = SecondaryAmber, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                }
                if (user.status != AdminUserAccountStatus.BANNED) {
                    OutlinedButton(
                        onClick = { onRequestAction(AdminUserAccountStatus.BANNED) },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_user_ban_${user.id}"),
                    ) {
                        Text("حظر", color = ErrorRed, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                }
                IconButton(
                    onClick = { openWhatsAppChat(context, user.phone, "مرحباً ${user.nameAr}، تواصل من إدارة فلاح ماركت:") },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "واتساب", tint = PrimaryHarvest)
                }
            }
        }
    }
}

@Composable
private fun AdminAuctionControlCard(
    auction: FlashAuction,
    onTogglePause: () -> Unit,
    onExtend: () -> Unit,
    onToggleClose: () -> Unit,
) {
    val (label, bg, fg) = when {
        auction.isClosed -> Triple("مغلق", ErrorContainerLight, ErrorRed)
        auction.isPaused -> Triple("موقوف مؤقتاً", WarningSoft, OnWarningSoft)
        else -> Triple("مباشر • ${auction.minutesRemaining / 60}س", PrimarySoft, PrimaryHarvest)
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("admin_auction_card_${auction.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(auction.cropNameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${auction.sellerNameAr} • أعلى عرض ${String.format(Locale.US, "%,.0f", auction.currentBidMad)} د.م", style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet)
                }
                Surface(shape = RoundedCornerShape(999.dp), color = bg) {
                    Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = fg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onTogglePause,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_auction_pause_${auction.id}"),
                ) { Text(if (auction.isPaused) "استئناف" else "إيقاف", color = TextPrimarySheet, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
                OutlinedButton(
                    onClick = onExtend,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, PrimaryHarvest.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text("+2 ساعة", color = PrimaryHarvest, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
                Button(
                    onClick = onToggleClose,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (auction.isClosed) PrimaryHarvest else ErrorRed),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(if (auction.isClosed) "فتح" else "إغلاق", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
            }
        }
    }
}

@Composable
private fun AdminProductControlCard(
    product: Product,
    onTogglePause: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("admin_product_card_${product.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(product.nameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${product.sellerNameAr} • ${String.format(Locale.US, "%.2f", product.priceMad)} د.م/${product.unitAr} • مخزون ${product.stockKg}", style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet)
                }
                Surface(shape = RoundedCornerShape(999.dp), color = if (product.isPaused) WarningSoft else PrimarySoft) {
                    Text(if (product.isPaused) "مخفي" else "نشط", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (product.isPaused) OnWarningSoft else PrimaryHarvest, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onTogglePause,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_product_toggle_${product.id}"),
                ) { Text(if (product.isPaused) "تفعيل الإعلان" else "إيقاف مؤقت", color = TextPrimarySheet, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.55f)),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("حذف", color = ErrorRed, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
            }
        }
    }
}

@Composable
private fun AdminToggleEntityCard(
    title: String,
    subtitle: String,
    badgeText: String,
    isActive: Boolean,
    toggleLabel: String,
    onToggle: () -> Unit,
    tag: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet, maxLines = 2)
                }
                Surface(shape = RoundedCornerShape(999.dp), color = if (isActive) PrimarySoft else WarningSoft) {
                    Text(badgeText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (isActive) PrimaryHarvest else OnWarningSoft, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            OutlinedButton(
                onClick = onToggle,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, if (isActive) OutlineVariantSheet.copy(alpha = 0.6f) else PrimaryHarvest),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag),
            ) {
                Text(toggleLabel, color = if (isActive) TextPrimarySheet else PrimaryHarvest, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun AdminWholesaleAddCard(onAdd: (WholesaleMarketCity, String, Double) -> Unit) {
    var crop by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var city by remember { mutableStateOf(WholesaleMarketCity.CASABLANCA) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("إضافة / تحديث سعر الجملة اليومي", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(WholesaleMarketCity.entries) { c ->
                    FilterChip(
                        selected = c == city,
                        onClick = { city = c },
                        label = { Text(c.labelAr, maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = crop,
                    onValueChange = { crop = it },
                    label = { Text("المنتوج") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.3f),
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("د.م/كغ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.9f),
                )
            }
            Button(
                onClick = {
                    val p = price.toDoubleOrNull() ?: 0.0
                    if (crop.isNotBlank() && p > 0.0) {
                        onAdd(city, crop, p)
                        crop = ""
                        price = ""
                    }
                },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("نشر السعر المرجعي", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

internal fun LazyListScope.commandVerificationItems(
    selectedSubTab: AdminVerifySubTab,
    onSelectSubTab: (AdminVerifySubTab) -> Unit,
    verifications: List<AdminVerificationItem>,
    disputes: List<EscrowDispute>,
    alerts: List<AdminAlert>,
    callbacks: AdminCommandCallbacks,
) {
    item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AdminVerifySubTab.entries) { sub ->
                val active = sub == selectedSubTab
                val count = when (sub) {
                    AdminVerifySubTab.KYC -> verifications.count { it.status == VerificationStatus.PENDING }
                    AdminVerifySubTab.DISPUTES -> disputes.count { it.status == DisputeStatus.OPEN || it.status == DisputeStatus.UNDER_REVIEW }
                    AdminVerifySubTab.ALERTS -> alerts.count { !it.resolved }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) PrimaryHarvest else SurfaceLowest,
                    border = if (active) null else BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelectSubTab(sub) }
                        .testTag("admin_verify_sub_${sub.key}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text("${sub.labelAr} ($count)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (active) SurfaceLowest else TextSecondarySheet)
                    }
                }
            }
        }
    }

    when (selectedSubTab) {
        AdminVerifySubTab.KYC -> {
            if (verifications.isEmpty()) {
                item { CommandEmptyCard("لا توجد ملفات توثيق بانتظار المراجعة") }
            } else {
                items(verifications, key = { it.id }) { item ->
                    val isPending = item.status == VerificationStatus.PENDING
                    val (bg, fg) = when (item.status) {
                        VerificationStatus.VERIFIED -> PrimarySoft to PrimaryHarvest
                        VerificationStatus.PENDING -> WarningSoft to OnWarningSoft
                        else -> ErrorContainerLight to ErrorRed
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceLowest,
                        border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${item.userName} • ${item.role.labelAr}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                                Surface(shape = RoundedCornerShape(999.dp), color = bg) {
                                    Text(item.status.labelAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = fg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                            Text("${item.docTypeAr} — ${item.docNumber}", style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
                            if (isPending) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { callbacks.onReviewVerification(item.id, true) },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) { Text("اعتماد", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)) }
                                    OutlinedButton(
                                        onClick = { callbacks.onReviewVerification(item.id, false) },
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) { Text("رفض", color = ErrorRed, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)) }
                                }
                            }
                        }
                    }
                }
            }
        }

        AdminVerifySubTab.DISPUTES -> {
            if (disputes.isEmpty()) {
                item { CommandEmptyCard("لا توجد نزاعات ضمان مفتوحة") }
            } else {
                items(disputes, key = { it.id }) { d ->
                    val isOpen = d.status == DisputeStatus.OPEN || d.status == DisputeStatus.UNDER_REVIEW
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceLowest,
                        border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("نزاع #${d.orderId}", style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                                Surface(shape = RoundedCornerShape(999.dp), color = if (isOpen) WarningSoft else PrimarySoft) {
                                    Text(d.status.labelAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (isOpen) OnWarningSoft else PrimaryHarvest, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                            Text("${d.reason.labelAr} • ${String.format(Locale.US, "%,.0f د.م", d.disputedAmountMad)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SecondaryAmber)
                            Text(d.description, style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
                            if (isOpen) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { callbacks.onResolveDispute(d.id, DisputeStatus.RESOLVED_RELEASE, "تحرير الضمان للفلاح بعد التحقق") },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) { Text("تحرير للفلاح", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
                                    OutlinedButton(
                                        onClick = { callbacks.onResolveDispute(d.id, DisputeStatus.RESOLVED_REFUND, "استرداد الضمان للمشتري") },
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) { Text("استرداد", color = ErrorRed, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
                                }
                            }
                        }
                    }
                }
            }
        }

        AdminVerifySubTab.ALERTS -> {
            if (alerts.isEmpty()) {
                item { CommandEmptyCard("لا توجد تنبيهات حالية") }
            } else {
                items(alerts, key = { it.id }) { a ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceLowest,
                        border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(a.categoryAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest)
                                Surface(shape = RoundedCornerShape(999.dp), color = if (a.resolved) PrimarySoft else WarningSoft) {
                                    Text(if (a.resolved) "مغلق" else "مفتوح", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (a.resolved) PrimaryHarvest else OnWarningSoft, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                            Text(a.titleAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                            Text(a.detailAr, style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
                            if (!a.resolved) {
                                Button(
                                    onClick = { callbacks.onResolveAlert(a.id) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) { Text("اعتماد وإغلاق", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.commandEscrowFinanceItems(
    withdrawals: List<PendingWithdrawalAdminItem>,
    feeConfig: AdminFeeConfig,
    referralSummary: ReferralSummary,
    callbacks: AdminCommandCallbacks,
) {
    item {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceLowest,
            border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الضمان المالي (Escrow)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                Text("94,200 د.م", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = PrimaryHarvest)
                Text("العمولة الحالية: ${String.format(Locale.US, "%.1f", feeConfig.commissionPct)}% • مدة الحجز: ${feeConfig.escrowHoldHours} ساعة", style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet)
            }
        }
    }
    item {
        AdminFeeConfigCard(feeConfig = feeConfig, onSave = callbacks.onUpdateFeeConfig)
    }
    item {
        Text("طلبات السحب البنكي (${withdrawals.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
    }
    items(withdrawals, key = { it.id }) { tx ->
        val isPending = tx.statusAr == "قيد التحويل"
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SurfaceLowest,
            border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${tx.userName} (${tx.roleLabelAr})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                    Text(String.format(Locale.US, "%,.0f د.م", tx.amountMad), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = PrimaryHarvest)
                }
                Text("${tx.titleAr} • ${tx.dateLabel}", style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet)
                if (isPending) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { callbacks.onReviewWithdrawal(tx.id, true) },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) { Text("تأكيد التحويل", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
                        OutlinedButton(
                            onClick = { callbacks.onReviewWithdrawal(tx.id, false) },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) { Text("رفض وإرجاع", color = ErrorRed, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
                    }
                }
            }
        }
    }
    item {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = PrimarySoft.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("برنامج الولاء والإحالة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest)
                    Text("دعوات نشطة: ${referralSummary.invitedCount} • خصومات مكتسبة: ${referralSummary.earnedDiscountsCount}", style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet)
                }
                Text("${feeConfig.referralDiscountPct}% خصم", style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), color = PrimaryHarvest)
            }
        }
    }
}

@Composable
private fun AdminFeeConfigCard(feeConfig: AdminFeeConfig, onSave: (AdminFeeConfig) -> Unit) {
    var comm by remember(feeConfig) { mutableStateOf(String.format(Locale.US, "%.1f", feeConfig.commissionPct)) }
    var fee by remember(feeConfig) { mutableStateOf(String.format(Locale.US, "%.0f", feeConfig.transportBaseFeeMad)) }
    var hours by remember(feeConfig) { mutableStateOf("${feeConfig.escrowHoldHours}") }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("إعدادات العمولات والضمان", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(comm, { comm = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("عمولة %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(fee, { fee = it.filter { c -> c.isDigit() } }, label = { Text("نقل د.م") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(hours, { hours = it.filter { c -> c.isDigit() } }, label = { Text("حجز س") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
            }
            Button(
                onClick = {
                    onSave(
                        feeConfig.copy(
                            commissionPct = comm.toDoubleOrNull() ?: feeConfig.commissionPct,
                            transportBaseFeeMad = fee.toDoubleOrNull() ?: feeConfig.transportBaseFeeMad,
                            escrowHoldHours = hours.toIntOrNull() ?: feeConfig.escrowHoldHours,
                        ),
                    )
                },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text("حفظ الإعدادات", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)) }
        }
    }
}

internal fun LazyListScope.commandControlSettingsItems(
    flags: AdminFeatureFlags,
    auditLog: List<AdminAuditEntry>,
    onOpenExport: () -> Unit,
    onUpdateFlags: ((AdminFeatureFlags) -> AdminFeatureFlags, String, Boolean) -> Unit,
    regionalCard: @Composable () -> Unit,
) {
    item {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceLowest,
            border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("admin_feature_flags_card"),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("تفعيل / تعطيل ميزات المنصة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                Text("تحكم فوري في إظهار أو إيقاف وحدات التطبيق (Feature Flags)", style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet)
                Spacer(Modifier.height(6.dp))
                FlagSwitchRow("وضع الصيانة العام", "يوقف العمليات الجديدة مؤقتاً", flags.maintenanceModeEnabled, isAlert = true, tag = "flag_maintenance") { v ->
                    onUpdateFlags({ it.copy(maintenanceModeEnabled = v) }, "وضع الصيانة العام", v)
                }
                FlagSwitchRow("المزاد اليومي السريع", "تصفية 6 ساعات", flags.flashAuctionsEnabled, tag = "flag_auctions") { v ->
                    onUpdateFlags({ it.copy(flashAuctionsEnabled = v) }, "المزاد السريع", v)
                }
                FlagSwitchRow("الشراء الجماعي للمدخلات", "بذور، أسمدة، أعلاف، كاجوات", flags.groupInputBuyEnabled, tag = "flag_group_buy") { v ->
                    onUpdateFlags({ it.copy(groupInputBuyEnabled = v) }, "الشراء الجماعي", v)
                }
                FlagSwitchRow("العقود الموسمية قبل الحصاد", "التوريد المتكرر", flags.preHarvestContractsEnabled, tag = "flag_contracts") { v ->
                    onUpdateFlags({ it.copy(preHarvestContractsEnabled = v) }, "العقود الموسمية", v)
                }
                FlagSwitchRow("كراء الآليات الفلاحية", "جرارات، درون، حصادات", flags.machineryRentalEnabled, tag = "flag_machinery") { v ->
                    onUpdateFlags({ it.copy(machineryRentalEnabled = v) }, "كراء الآليات", v)
                }
                FlagSwitchRow("التبريد والتلفيف (Frigo)", "حجز غرف التبريد", flags.coldStorageEnabled, tag = "flag_cold") { v ->
                    onUpdateFlags({ it.copy(coldStorageEnabled = v) }, "التبريد والتلفيف", v)
                }
                FlagSwitchRow("أسعار أسواق الجملة", "المؤشر اليومي", flags.wholesalePricesEnabled, tag = "flag_wholesale") { v ->
                    onUpdateFlags({ it.copy(wholesalePricesEnabled = v) }, "أسعار الجملة", v)
                }
                FlagSwitchRow("بطاقة التتبع QR وONSSA", "شهادات المصدر الرقمية", flags.qrPassportEnabled, tag = "flag_qr") { v ->
                    onUpdateFlags({ it.copy(qrPassportEnabled = v) }, "بطاقة QR", v)
                }
                FlagSwitchRow("برنامج الولاء والإحالة", "سفير فلاح ماركت", flags.referralProgramEnabled, tag = "flag_referral") { v ->
                    onUpdateFlags({ it.copy(referralProgramEnabled = v) }, "برنامج الإحالة", v)
                }
                FlagSwitchRow("وضع الصوت المبسط", "قراءة صوتية للأرقام", flags.simpleVoiceModeEnabled, tag = "flag_voice") { v ->
                    onUpdateFlags({ it.copy(simpleVoiceModeEnabled = v) }, "وضع الصوت", v)
                }
            }
        }
    }
    item { regionalCard() }
    item {
        Button(
            onClick = onOpenExport,
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("command_reports_export_button"),
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("تصدير التقرير الشامل (PDF / CSV)", style = MaterialTheme.typography.labelLarge)
        }
    }
    item {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceLowest,
            border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("admin_audit_log_card"),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("سجل الرقابة الإداري (Audit Log)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                auditLog.take(8).forEach { entry ->
                    Surface(shape = RoundedCornerShape(14.dp), color = SurfaceLowSheet, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("${entry.actionLabelAr} • ${entry.targetLabelAr}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (entry.reasonAr.isNotBlank()) {
                                    Text(entry.reasonAr, style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Text(entry.timeLabel, style = MaterialTheme.typography.labelSmall, color = PrimaryHarvest)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlagSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    isAlert: Boolean = false,
    tag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = if (isAlert && checked) ErrorRed else TextPrimarySheet)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SurfaceLowest,
                checkedTrackColor = if (isAlert) ErrorRed else PrimaryHarvest,
            ),
            modifier = Modifier.testTag(tag),
        )
    }
    HorizontalDivider(color = OutlineVariantSheet.copy(alpha = 0.25f))
}

@Composable
private fun CommandEmptyCard(text: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = PrimaryHarvest, modifier = Modifier.size(32.dp))
            Text(text, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
        }
    }
}

@Composable
internal fun AdminUserReasonDialog(
    user: AdminManagedUser,
    targetStatus: AdminUserAccountStatus,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val presetReasons = remember(targetStatus) {
        when (targetStatus) {
            AdminUserAccountStatus.ACTIVE -> listOf("تم التحقق وحل المشكل")
            AdminUserAccountStatus.BID_RESTRICTED -> listOf("تأخر متكرر في التسليم", "عروض غير جدية")
            AdminUserAccountStatus.SUSPENDED -> listOf("عدم تأكيد الدفع", "مراجعة وثائق ONSSA", "شكوى جودة")
            AdminUserAccountStatus.BANNED -> listOf("تزوير وثائق", "احتيال مالي", "مخالفات جسيمة متكررة")
        }
    }
    var reason by remember(targetStatus) { mutableStateOf(presetReasons.firstOrNull().orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceLowest,
        title = { Text("${targetStatus.labelAr}: ${user.nameAr}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("يتم تسجيل الإجراء والسبب في سجل الرقابة الإداري (Audit Log).", style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presetReasons) { p ->
                        FilterChip(
                            selected = reason == p,
                            onClick = { reason = p },
                            label = { Text(p, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("سبب الإجراء") },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_reason_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.ifBlank { targetStatus.labelAr }) },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (targetStatus == AdminUserAccountStatus.BANNED) ErrorRed else PrimaryHarvest,
                ),
                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_reason_confirm_button"),
            ) { Text("تأكيد") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء", color = TextSecondarySheet) }
        },
    )
}
