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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AdminAlert
import com.example.model.AdminModalTab
import com.example.model.AdminVerificationItem
import com.example.model.DisputeStatus
import com.example.model.EscrowDispute
import com.example.model.PendingWithdrawalAdminItem
import com.example.model.VerificationStatus
import com.example.ui.components.FellahSubHeader
import com.example.ui.theme.*
import com.example.util.openWhatsAppChat
import java.util.Locale

/**
 * Screen fellah_market_9: Super Admin Dashboard.
 */
@Composable
fun AdminDashboardScreen(
    alertsCount: Int,
    pendingVerificationsCount: Int = 0,
    pendingWithdrawalsCount: Int = 0,
    verifications: List<AdminVerificationItem> = emptyList(),
    withdrawals: List<PendingWithdrawalAdminItem> = emptyList(),
    disputes: List<EscrowDispute> = emptyList(),
    alerts: List<AdminAlert> = emptyList(),
    managedUsers: List<com.example.model.AdminManagedUser> = emptyList(),
    flashAuctions: List<com.example.model.FlashAuction> = emptyList(),
    products: List<com.example.model.Product> = emptyList(),
    groupDeals: List<com.example.model.GroupInputDeal> = emptyList(),
    contracts: List<com.example.model.PreHarvestContract> = emptyList(),
    machinery: List<com.example.model.MachineryListing> = emptyList(),
    coldHubs: List<com.example.model.ColdStorageHub> = emptyList(),
    wholesalePrices: List<com.example.model.WholesalePriceEntry> = emptyList(),
    featureFlags: com.example.model.AdminFeatureFlags = com.example.model.AdminFeatureFlags(),
    feeConfig: com.example.model.AdminFeeConfig = com.example.model.AdminFeeConfig(),
    referralSummary: com.example.model.ReferralSummary = com.example.model.ReferralSummary(),
    auditLog: List<com.example.model.AdminAuditEntry> = emptyList(),
    callbacks: AdminCommandCallbacks = AdminCommandCallbacks(),
    onBack: () -> Unit,
    onOpenGovernance: () -> Unit,
    onOpenAdminModal: (AdminModalTab) -> Unit = {},
    onNotify: (String) -> Unit = {},
) {
    AdminCommandCenterScreen(
        alertsCount = alertsCount,
        pendingVerificationsCount = pendingVerificationsCount,
        pendingWithdrawalsCount = pendingWithdrawalsCount,
        verifications = verifications,
        withdrawals = withdrawals,
        disputes = disputes,
        alerts = alerts,
        managedUsers = managedUsers,
        flashAuctions = flashAuctions,
        products = products,
        groupDeals = groupDeals,
        contracts = contracts,
        machinery = machinery,
        coldHubs = coldHubs,
        wholesalePrices = wholesalePrices,
        featureFlags = featureFlags,
        feeConfig = feeConfig,
        referralSummary = referralSummary,
        auditLog = auditLog,
        callbacks = callbacks,
        onBack = onBack,
        onOpenGovernance = onOpenGovernance,
        onOpenAdminModal = onOpenAdminModal,
        onNotify = onNotify,
    )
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

private enum class AdminGovernanceTab(val key: String, val labelAr: String) {
    VERIFICATIONS("verifications", "توثيق الوثائق"),
    WITHDRAWALS("withdrawals", "طلبات السحب البنكي"),
    DISPUTES("disputes", "النزاعات"),
    ALERTS("alerts", "التنبيهات"),
}

/**
 * Screen fellah_market_15: Admin Governance, Licenses, Verification Queue, Disputes & Payout Approvals.
 */
@Composable
fun AdminGovernanceScreen(
    alerts: List<AdminAlert>,
    verifications: List<AdminVerificationItem> = emptyList(),
    withdrawals: List<PendingWithdrawalAdminItem> = emptyList(),
    disputes: List<EscrowDispute> = emptyList(),
    onResolveAlert: (String) -> Unit,
    onReviewVerification: (submissionId: String, approve: Boolean) -> Unit = { _, _ -> },
    onReviewWithdrawal: (txId: String, approve: Boolean) -> Unit = { _, _ -> },
    onResolveDispute: (disputeId: String, resolution: DisputeStatus, note: String) -> Unit = { _, _, _ -> },
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(AdminGovernanceTab.VERIFICATIONS) }
    val pendingVerifCount = remember(verifications) { verifications.count { it.status == VerificationStatus.PENDING } }
    val pendingWithdrawCount = remember(withdrawals) { withdrawals.count { it.statusAr == "قيد التحويل" } }
    val openDisputesCount = remember(disputes) { disputes.count { it.status == DisputeStatus.OPEN || it.status == DisputeStatus.UNDER_REVIEW } }
    val openAlertsCount = remember(alerts) { alerts.count { !it.resolved } }

    Scaffold(
        containerColor = SurfaceLightSheet,
        topBar = { FellahSubHeader(title = "مركز الاعتماد والمالية والحوكمة", onBack = onBack) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("admin_governance_screen"),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AdminGovernanceTab.entries) { tab ->
                        val active = tab == selectedTab
                        val badge = when (tab) {
                            AdminGovernanceTab.VERIFICATIONS -> pendingVerifCount
                            AdminGovernanceTab.WITHDRAWALS -> pendingWithdrawCount
                            AdminGovernanceTab.DISPUTES -> openDisputesCount
                            AdminGovernanceTab.ALERTS -> openAlertsCount
                        }
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { selectedTab = tab }
                                .testTag("admin_tab_${tab.key}"),
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) PrimaryHarvest else SurfaceLowest,
                            border = BorderStroke(1.dp, if (active) PrimaryHarvest else OutlineVariantSheet.copy(alpha = 0.45f)),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    text = "${tab.labelAr} ($badge)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) SurfaceLowest else OnSurfaceCharcoal,
                                )
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                AdminGovernanceTab.VERIFICATIONS -> {
                    if (verifications.isEmpty()) {
                        item { AdminEmptyStateCard("لا توجد ملفات توثيق بانتظار المراجعة حالياً") }
                    } else {
                        items(verifications, key = { it.id }) { item ->
                            val isPending = item.status == VerificationStatus.PENDING
                            val badgeColor = when (item.status) {
                                VerificationStatus.VERIFIED -> FarmGreenFixed
                                VerificationStatus.PENDING -> WarningSoft
                                else -> ErrorContainerLight
                            }
                            val badgeFg = when (item.status) {
                                VerificationStatus.VERIFIED -> OnFarmGreenFixed
                                VerificationStatus.PENDING -> OnWarningSoft
                                else -> ErrorRed
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = SurfaceLowest,
                                border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().testTag("admin_verif_card_${item.id}"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${item.userName} • ${item.role.labelAr}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                                        Surface(shape = RoundedCornerShape(999.dp), color = badgeColor) {
                                            Text(item.status.labelAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = badgeFg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                        }
                                    }
                                    Text("${item.docTypeAr} — رقم: ${item.docNumber}", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantOlive)
                                    Text("تاريخ الإرسال: ${item.dateLabel} • الهاتف: ${item.userPhone}", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (isPending) {
                                            Button(
                                                onClick = { onReviewVerification(item.id, true) },
                                                shape = RoundedCornerShape(999.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_approve_verif_${item.id}"),
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("موافقة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                            }
                                            OutlinedButton(
                                                onClick = { onReviewVerification(item.id, false) },
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(1.dp, ErrorRed),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_reject_verif_${item.id}"),
                                            ) {
                                                Icon(Icons.Rounded.Cancel, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("رفض", color = ErrorRed, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                openWhatsAppChat(context, item.userPhone, "مرحباً ${item.userName}، بخصوص ملف التوثيق (${item.docTypeAr}) في منصة فلاح ماركت:")
                                            },
                                            modifier = Modifier.size(48.dp),
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "واتساب", tint = PrimaryHarvest)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AdminGovernanceTab.WITHDRAWALS -> {
                    if (withdrawals.isEmpty()) {
                        item { AdminEmptyStateCard("لا توجد طلبات سحب بنكي معلّقة حالياً") }
                    } else {
                        items(withdrawals, key = { it.id }) { tx ->
                            val isPending = tx.statusAr == "قيد التحويل"
                            val amtText = String.format(Locale.US, "%,.2f د.م", tx.amountMad)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = SurfaceLowest,
                                border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().testTag("admin_withdraw_card_${tx.id}"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${tx.userName} (${tx.roleLabelAr})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                                        Text(amtText, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = PrimaryHarvest)
                                    }
                                    Text("${tx.titleAr} • ${tx.dateLabel}", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantOlive)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isPending) WarningSoft else if (tx.statusAr == "مكتملة") FarmGreenFixed else ErrorContainerLight,
                                        ) {
                                            Text(
                                                text = tx.statusAr,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isPending) OnWarningSoft else if (tx.statusAr == "مكتملة") OnFarmGreenFixed else ErrorRed,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                openWhatsAppChat(context, tx.userPhone, "مرحباً ${tx.userName}، بخصوص طلب السحب البنكي بقيمة $amtText عبر فلاح ماركت:")
                                            },
                                            modifier = Modifier.size(48.dp),
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "واتساب", tint = PrimaryHarvest)
                                        }
                                    }
                                    if (isPending) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onReviewWithdrawal(tx.id, true) },
                                                shape = RoundedCornerShape(999.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_approve_withdraw_${tx.id}"),
                                            ) {
                                                Text("تأكيد التحويل", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                            }
                                            OutlinedButton(
                                                onClick = { onReviewWithdrawal(tx.id, false) },
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(1.dp, ErrorRed),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_reject_withdraw_${tx.id}"),
                                            ) {
                                                Text("رفض وإرجاع", color = ErrorRed, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AdminGovernanceTab.DISPUTES -> {
                    if (disputes.isEmpty()) {
                        item { AdminEmptyStateCard("لا توجد نزاعات مفتوحة حول الضمان حالياً") }
                    } else {
                        items(disputes, key = { it.id }) { dispute ->
                            val isOpen = dispute.status == DisputeStatus.OPEN || dispute.status == DisputeStatus.UNDER_REVIEW
                            val statusColor = when (dispute.status) {
                                DisputeStatus.OPEN -> ErrorRed
                                DisputeStatus.UNDER_REVIEW -> SecondaryAmber
                                DisputeStatus.RESOLVED_RELEASE -> PrimaryHarvest
                                DisputeStatus.RESOLVED_REFUND -> MaterialTheme.colorScheme.primary
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = SurfaceLowest,
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().testTag("admin_dispute_card_${dispute.id}"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("نزاع #${dispute.orderId}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                                        Surface(shape = RoundedCornerShape(999.dp), color = statusColor.copy(alpha = 0.14f)) {
                                            Text(dispute.status.labelAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = statusColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                        }
                                    }
                                    Text("${dispute.reason.labelAr} • ${String.format(Locale.US, "%.2f د.م", dispute.disputedAmountMad)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest)
                                    Text("مقدم الشكوى: ${dispute.openedByName} ضد ${dispute.counterpartName}", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                                    Text(dispute.description, style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantOlive)
                                    if (isOpen) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onResolveDispute(dispute.id, DisputeStatus.RESOLVED_RELEASE, "تم التحقق من سلامة التسليم وتحرير الضمان للفلاح.") },
                                                shape = RoundedCornerShape(999.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_dispute_release_${dispute.id}"),
                                            ) {
                                                Text("تحرير للفلاح", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                            }
                                            OutlinedButton(
                                                onClick = { onResolveDispute(dispute.id, DisputeStatus.RESOLVED_REFUND, "تم اعتماد الأدلة واسترداد المبلغ للمشتري.") },
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(1.dp, ErrorRed),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_dispute_refund_${dispute.id}"),
                                            ) {
                                                Text("استرداد للمشتري", color = ErrorRed, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AdminGovernanceTab.ALERTS -> {
                    if (alerts.isEmpty()) {
                        item { AdminEmptyStateCard("لا توجد تنبيهات في هذا القسم حالياً") }
                    } else {
                        items(alerts, key = { it.id }) { alert ->
                            Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f))) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier.size(10.dp).clip(CircleShape).background(if (alert.resolved) EmeraldVerified else if (alert.severityHigh) CrimsonBadge else HarvestGold),
                                            )
                                            Text(alert.categoryAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest)
                                        }
                                        Text(if (alert.resolved) "تمت المعالجة" else "مفتوح", style = MaterialTheme.typography.labelSmall, color = if (alert.resolved) EmeraldVerified else CrimsonBadge)
                                    }
                                    Text(alert.titleAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(alert.detailAr, style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantOlive)
                                    if (!alert.resolved) {
                                        Button(
                                            onClick = { onResolveAlert(alert.id) },
                                            shape = RoundedCornerShape(999.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                                            modifier = Modifier.heightIn(min = 48.dp),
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
        }
    }
}

@Composable
private fun AdminEmptyStateCard(text: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(36.dp))
            Text(text, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
        }
    }
}

