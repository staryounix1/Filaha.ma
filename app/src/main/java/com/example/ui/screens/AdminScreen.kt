package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AdminAlert
import com.example.model.AdminModalTab
import com.example.ui.components.FellahSubHeader
import com.example.ui.theme.*

/**
 * Screen fellah_market_9: Super Admin Dashboard.
 */
@Composable
fun AdminDashboardScreen(
    alertsCount: Int,
    onBack: () -> Unit,
    onOpenGovernance: () -> Unit,
    onOpenAdminModal: (AdminModalTab) -> Unit = {},
) {
    BackHandler { onBack() }

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = {
            FellahSubHeader(
                title = "لوحة الإدارة العامة",
                onBack = onBack,
                actionIcon = Icons.Rounded.Balance,
                actionDescription = "الحوكمة والوساطة",
                onAction = onOpenGovernance,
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
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = FarmGreenFixed, modifier = Modifier.size(28.dp))
                                Column {
                                    Text("سي عبد القادر بناني", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SurfaceLowest)
                                    Text("مدير المنصة العام • سوبر أدمن", style = MaterialTheme.typography.labelSmall, color = SurfaceLowest.copy(alpha = 0.85f))
                                }
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = FarmGreenFixed) {
                                Text("مستقرة 99.9%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnFarmGreenFixed, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = SurfaceLowest.copy(alpha = 0.14f)) {
                            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = HarvestGold)
                                Text("موسم جني الحوامض بسوس: ارتفاع الطلبيات بنسبة 34% هذا الصباح", style = MaterialTheme.typography.labelSmall, color = SurfaceLowest)
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminKpiTile("حجم التداولات", "1,450,200 د.م", "+15.4%", Modifier.weight(1f))
                    AdminKpiTile("الفلاحون المعتمدون", "1,240 فلاح", "98% رضا", Modifier.weight(1f))
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminKpiTile("عمولة المنصة", "43,500 د.م", "هذا الشهر", Modifier.weight(1f))
                    AdminKpiTile("تنبيهات مفتوحة", "$alertsCount قيد المتابعة", "مراجعة فورية", Modifier.weight(1f))
                }
            }

            item {
                Button(
                    onClick = onOpenGovernance,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Icon(Icons.Rounded.Balance, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("فتح مركز التراخيص والنزاعات والوساطة", style = MaterialTheme.typography.labelLarge)
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إجراءات إدارية سريعة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminQuickActionChip("توثيق فلاح", Icons.Rounded.Verified, PrimaryHarvest, PrimarySoft, Modifier.weight(1f)) {
                            onOpenAdminModal(AdminModalTab.VERIFY)
                        }
                        AdminQuickActionChip("بوليصة الشحن", Icons.Rounded.LocalShipping, PrimaryHarvest, PrimarySoft, Modifier.weight(1f)) {
                            onOpenAdminModal(AdminModalTab.WAYBILL)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminQuickActionChip("إيقاف حساب", Icons.Rounded.Block, ErrorRed, ErrorContainerLight, Modifier.weight(1f)) {
                            onOpenAdminModal(AdminModalTab.SUSPEND)
                        }
                        AdminQuickActionChip("التقرير الكامل", Icons.Rounded.Assessment, OnWarningSoft, WarningSoft, Modifier.weight(1f)) {
                            onOpenAdminModal(AdminModalTab.REPORT)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminQuickActionChip(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tint, maxLines = 1)
        }
    }
}

@Composable
private fun AdminKpiTile(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = OutlineSage)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = OnSurfaceCharcoal)
            Text(sub, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
        }
    }
}

/**
 * Screen fellah_market_15: Admin Governance, Licenses & Disputes Mediation.
 */
@Composable
fun AdminGovernanceScreen(
    alerts: List<AdminAlert>,
    onResolveAlert: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val tabs = listOf("نظرة عامة", "المحاصيل والتراخيص", "النزاعات والوساطة", "المناقصات والضمان")
    var selectedTab by remember { mutableStateOf(tabs.first()) }
    val filteredAlerts = remember(alerts, selectedTab) {
        when (selectedTab) {
            "المحاصيل والتراخيص" -> alerts.filter { it.categoryAr.contains("التراخيص") || it.categoryAr.contains("المحاصيل") || it.categoryAr.contains("توثيق") }
            "النزاعات والوساطة" -> alerts.filter { it.categoryAr.contains("الوساطة") || it.categoryAr.contains("نزاع") || it.categoryAr.contains("إيقاف") }
            "المناقصات والضمان" -> alerts.filter { it.categoryAr.contains("اللوجستيك") || it.categoryAr.contains("الضمان") || it.categoryAr.contains("المناقصات") || it.categoryAr.contains("بوليصة") }
            else -> alerts
        }
    }

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = { FellahSubHeader(title = "الإشراف والحوكمة والوساطة", onBack = onBack) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tabs) { tab ->
                        val active = tab == selectedTab
                        Surface(
                            modifier = Modifier.clickable { selectedTab = tab },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) FarmGreenPrimary else SurfaceLowest,
                            border = BorderStroke(1.dp, if (active) FarmGreenPrimary else CardBorderSage),
                        ) {
                            Text(tab, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (active) SurfaceLowest else OnSurfaceCharcoal, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                        }
                    }
                }
            }

            if (filteredAlerts.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceLowest,
                        border = BorderStroke(1.dp, CardBorderSage),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(36.dp))
                            Text("لا توجد تنبيهات في هذا القسم حالياً", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                        }
                    }
                }
            }

            items(filteredAlerts, key = { it.id }) { alert ->
                Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier.size(10.dp).clip(CircleShape).background(if (alert.resolved) EmeraldVerified else if (alert.severityHigh) CrimsonBadge else HarvestGold),
                                )
                                Text(alert.categoryAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
                            }
                            Text(if (alert.resolved) "تمت المعالجة" else "مفتوح", style = MaterialTheme.typography.labelSmall, color = if (alert.resolved) EmeraldVerified else CrimsonBadge)
                        }
                        Text(alert.titleAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(alert.detailAr, style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantOlive)
                        if (!alert.resolved) {
                            Button(
                                onClick = { onResolveAlert(alert.id) },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                            ) {
                                Text("اعتماد وإغلاق الطلب", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }
    }
}
