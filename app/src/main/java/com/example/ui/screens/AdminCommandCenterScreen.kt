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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.FellahSampleData
import com.example.model.*
import com.example.ui.theme.*
import com.example.util.exportSalesReportPdf
import com.example.util.sharePlainText

private enum class CommandPlatform(val key: String, val chipLabel: String, val filterLabel: String) {
    ALL("all", "الكل (34)", "الكل"),
    FARMER("farmer", "الفلاح (11)", "منصة الفلاح"),
    TRADER("trader", "التاجر (12)", "منصة التاجر"),
    TRANSPORTER("transporter", "النقل (11)", "منصة النقل"),
}

private enum class CommandNavTab(val key: String, val labelAr: String, val icon: ImageVector) {
    OVERVIEW("overview", "نظرة عامة", Icons.Rounded.Dashboard),
    MANAGE("ops", "الإدارة", Icons.Rounded.Tune),
    VERIFY("verify", "التوثيق", Icons.Rounded.VerifiedUser),
    ESCROW("escrow", "الضمان", Icons.Rounded.AccountBalance),
    CONTROL("reports", "التحكم", Icons.Rounded.Analytics),
}

private data class CommandOperationRow(
    val id: String,
    val platform: CommandPlatform,
    val badgeLabel: String,
    val descriptionAr: String,
    val amountAr: String,
    val statusAr: String,
    val statusIsAmber: Boolean = false,
)

private val baseCommandOperations = listOf(
    CommandOperationRow("#ORD-8842", CommandPlatform.FARMER, "الفلاح", "تعاونية سوس • طماطم (1,200 كغ)", "4,200 د.م", "طلب جديد", true),
    CommandOperationRow("#RFQ-3019", CommandPlatform.TRADER, "التاجر", "شركة الأطلس • مناقصة بطاطس (10 طن)", "38,000 د.م", "ضمان Escrow", false),
    CommandOperationRow("#TRP-9041", CommandPlatform.TRANSPORTER, "النقل", "أولاد تايمة ← الدار البيضاء (4°C)", "2,200 د.م", "في الطريق", false),
)

private data class RegionalActivityItem(val regionAr: String, val pct: Int)

private val commandRegionalActivity = listOf(
    RegionalActivityItem("سوس ماسة", 42),
    RegionalActivityItem("الدار البيضاء - سطات", 28),
    RegionalActivityItem("فاس - مكناس", 19),
)

/**
 * مركز قيادة فلاح ماركت (Fellah Market Command Center).
 * Preserves the exact design system (#F7FAF7 / #FFFFFF / #0E6E2B / Cairo / JetBrains Mono / RTL)
 * while unifying every app module, ban/suspend/restrict moderation, feature flags, fees, and audit log.
 */
@Composable
fun AdminCommandCenterScreen(
    alertsCount: Int = 0,
    pendingVerificationsCount: Int = 7,
    pendingWithdrawalsCount: Int = 0,
    verifications: List<AdminVerificationItem> = emptyList(),
    withdrawals: List<PendingWithdrawalAdminItem> = emptyList(),
    disputes: List<EscrowDispute> = emptyList(),
    alerts: List<AdminAlert> = emptyList(),
    managedUsers: List<AdminManagedUser> = emptyList(),
    flashAuctions: List<FlashAuction> = emptyList(),
    products: List<Product> = emptyList(),
    groupDeals: List<GroupInputDeal> = emptyList(),
    contracts: List<PreHarvestContract> = emptyList(),
    machinery: List<MachineryListing> = emptyList(),
    coldHubs: List<ColdStorageHub> = emptyList(),
    wholesalePrices: List<WholesalePriceEntry> = emptyList(),
    featureFlags: AdminFeatureFlags = AdminFeatureFlags(),
    feeConfig: AdminFeeConfig = AdminFeeConfig(),
    referralSummary: ReferralSummary = ReferralSummary(),
    auditLog: List<AdminAuditEntry> = emptyList(),
    callbacks: AdminCommandCallbacks = AdminCommandCallbacks(),
    onBack: () -> Unit,
    onOpenGovernance: () -> Unit,
    onOpenAdminModal: (AdminModalTab) -> Unit = {},
    onNotify: (String) -> Unit = {},
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var selectedPlatform by remember { mutableStateOf(CommandPlatform.ALL) }
    var selectedTab by remember { mutableStateOf(CommandNavTab.OVERVIEW) }
    var selectedManageSub by remember { mutableStateOf(AdminManageSubTab.USERS) }
    var selectedVerifySub by remember { mutableStateOf(AdminVerifySubTab.KYC) }
    var searchQuery by remember { mutableStateOf("") }
    var showExportModal by remember { mutableStateOf(false) }
    var tadlaApproved by remember { mutableStateOf(false) }
    var userActionTarget by remember { mutableStateOf<Pair<AdminManagedUser, AdminUserAccountStatus>?>(null) }

    val openDisputesCount = remember(disputes) {
        disputes.count { it.status == DisputeStatus.OPEN || it.status == DisputeStatus.UNDER_REVIEW }
    }
    val displayPendingCount = remember(tadlaApproved, verifications, pendingVerificationsCount) {
        val base = if (verifications.isNotEmpty()) verifications.count { it.status == VerificationStatus.PENDING } else pendingVerificationsCount.coerceAtLeast(7)
        if (tadlaApproved && base > 0) base - 1 else base
    }
    val verifyBadgeCount = displayPendingCount + openDisputesCount

    val filteredOperations = remember(selectedPlatform, searchQuery) {
        val q = searchQuery.trim().lowercase()
        baseCommandOperations.filter { row ->
            val matchesPlatform = selectedPlatform == CommandPlatform.ALL || row.platform == selectedPlatform
            val matchesQuery = q.isEmpty() ||
                row.id.lowercase().contains(q) ||
                row.descriptionAr.lowercase().contains(q) ||
                row.badgeLabel.lowercase().contains(q) ||
                row.statusAr.lowercase().contains(q)
            matchesPlatform && matchesQuery
        }
    }

    userActionTarget?.let { (user, status) ->
        AdminUserReasonDialog(
            user = user,
            targetStatus = status,
            onDismiss = { userActionTarget = null },
            onConfirm = { reason ->
                callbacks.onUpdateUserStatus(user.id, status, reason)
                userActionTarget = null
            },
        )
    }

    if (showExportModal) {
        CommandExportModal(
            onDismiss = { showExportModal = false },
            onDownloadPdf = {
                exportSalesReportPdf(context, "التقرير اليومي الشامل", FellahSampleData.monthlySalesData)
                showExportModal = false
                onNotify("تم تصدير التقرير الشامل بصيغة PDF")
            },
            onDownloadCsv = {
                val csv = buildString {
                    appendLine("id,platform,description,amount_mad,status")
                    baseCommandOperations.forEach { op ->
                        appendLine("${op.id},${op.badgeLabel},\"${op.descriptionAr}\",\"${op.amountAr}\",${op.statusAr}")
                    }
                }
                val shared = sharePlainText(context, "تقرير فلاح ماركت الشامل (CSV)", csv)
                showExportModal = false
                if (!shared) onNotify("تم تجهيز ملف CSV")
            },
        )
    }

    val contentBlock: @Composable (Boolean, androidx.compose.ui.unit.Dp) -> Unit = { isDesktop, bottomPad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("command_center_list"),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = bottomPad),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (featureFlags.maintenanceModeEnabled) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ErrorContainerLight,
                        modifier = Modifier.fillMaxWidth().testTag("admin_maintenance_active_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(20.dp))
                            Text("وضع الصيانة العام مفعّل — العمليات الجديدة متوقفة مؤقتاً", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ErrorRed)
                        }
                    }
                }
            }

            when (selectedTab) {
                CommandNavTab.OVERVIEW -> {
                    item { CommandSearchBar(query = searchQuery, onQueryChange = { searchQuery = it }) }
                    item { CommandPlatformSwitcher(selectedPlatform = selectedPlatform, onSelectPlatform = { selectedPlatform = it }) }
                    item { CommandBentoKpiGrid(isDesktop = isDesktop, pendingCount = displayPendingCount) }
                    item { CommandSupplyChainPulseCard() }
                    item { CommandOperationsSection(isDesktop = isDesktop, filterLabel = selectedPlatform.filterLabel, rows = filteredOperations) }
                    item {
                        if (isDesktop) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Box(modifier = Modifier.weight(1.2f)) {
                                    CommandVerificationQueueCard(
                                        pendingCount = displayPendingCount,
                                        tadlaApproved = tadlaApproved,
                                        onApprove = {
                                            tadlaApproved = true
                                            onNotify("تم اعتماد تعاونية تادلة للزيتون")
                                        },
                                        onReview = onOpenGovernance,
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    CommandRegionalActivityCard(
                                        regionSources = buildList {
                                            products.forEach { add(it.originAr) }
                                            managedUsers.forEach { add(it.regionAr) }
                                            groupDeals.forEach { add(it.regionAr) }
                                            contracts.forEach { add(it.regionAr) }
                                            machinery.forEach { add(it.regionAr) }
                                            coldHubs.forEach { add(it.regionAr) }
                                            flashAuctions.forEach { add(it.regionAr) }
                                        },
                                    )
                                }
                            }
                        } else {
                            CommandVerificationQueueCard(
                                pendingCount = displayPendingCount,
                                tadlaApproved = tadlaApproved,
                                onApprove = {
                                    tadlaApproved = true
                                    onNotify("تم اعتماد تعاونية تادلة للزيتون")
                                },
                                onReview = onOpenGovernance,
                            )
                        }
                    }
                    item {
                        CommandQuickModulesStrip(
                            auctionsCount = flashAuctions.count { !it.isClosed },
                            usersRestricted = managedUsers.count { it.status != AdminUserAccountStatus.ACTIVE },
                            dealsCount = groupDeals.count { it.isOpen },
                            machineryCount = machinery.count { it.available },
                            onOpenSub = { sub ->
                                selectedManageSub = sub
                                selectedTab = CommandNavTab.MANAGE
                            },
                        )
                    }
                }

                CommandNavTab.MANAGE -> commandManageItems(
                    selectedSubTab = selectedManageSub,
                    onSelectSubTab = { selectedManageSub = it },
                    users = managedUsers,
                    auctions = flashAuctions,
                    products = products,
                    groupDeals = groupDeals,
                    contracts = contracts,
                    machinery = machinery,
                    coldHubs = coldHubs,
                    wholesalePrices = wholesalePrices,
                    onRequestUserAction = { u, st -> userActionTarget = u to st },
                    callbacks = callbacks,
                )

                CommandNavTab.VERIFY -> commandVerificationItems(
                    selectedSubTab = selectedVerifySub,
                    onSelectSubTab = { selectedVerifySub = it },
                    verifications = verifications,
                    disputes = disputes,
                    alerts = alerts,
                    callbacks = callbacks,
                )

                CommandNavTab.ESCROW -> commandEscrowFinanceItems(
                    withdrawals = withdrawals,
                    feeConfig = feeConfig,
                    referralSummary = referralSummary,
                    callbacks = callbacks,
                )

                CommandNavTab.CONTROL -> commandControlSettingsItems(
                    flags = featureFlags,
                    auditLog = auditLog,
                    onOpenExport = { showExportModal = true },
                    onUpdateFlags = callbacks.onUpdateFeatureFlags,
                    regionalCard = {
                        CommandRegionalActivityCard(
                            regionSources = buildList {
                                products.forEach { add(it.originAr) }
                                managedUsers.forEach { add(it.regionAr) }
                                groupDeals.forEach { add(it.regionAr) }
                                contracts.forEach { add(it.regionAr) }
                                machinery.forEach { add(it.regionAr) }
                                coldHubs.forEach { add(it.regionAr) }
                                flashAuctions.forEach { add(it.regionAr) }
                            },
                        )
                    },
                )
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceLightSheet)
            .testTag("admin_dashboard_screen"),
    ) {
        val isDesktop = maxWidth >= 840.dp
        if (isDesktop) {
            Row(modifier = Modifier.fillMaxSize()) {
                CommandDesktopSidebar(
                    selectedTab = selectedTab,
                    selectedPlatform = selectedPlatform,
                    pendingCount = verifyBadgeCount,
                    onSelectOverview = {
                        selectedTab = CommandNavTab.OVERVIEW
                        selectedPlatform = CommandPlatform.ALL
                    },
                    onSelectPlatform = { plat ->
                        selectedTab = CommandNavTab.OVERVIEW
                        selectedPlatform = plat
                    },
                    onSelectTab = { selectedTab = it },
                )
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    CommandTopHeader(
                        onOpenExport = { showExportModal = true },
                        onOpenNotifications = {
                            selectedVerifySub = AdminVerifySubTab.ALERTS
                            selectedTab = CommandNavTab.VERIFY
                        },
                        showSyncBadge = true,
                    )
                    contentBlock(true, 24.dp)
                }
            }
        } else {
            Scaffold(
                containerColor = SurfaceLightSheet,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    CommandTopHeader(
                        onOpenExport = { showExportModal = true },
                        onOpenNotifications = {
                            selectedVerifySub = AdminVerifySubTab.ALERTS
                            selectedTab = CommandNavTab.VERIFY
                        },
                        showSyncBadge = false,
                    )
                },
                bottomBar = {
                    CommandMobileBottomNav(
                        selectedTab = selectedTab,
                        pendingCount = verifyBadgeCount,
                        onSelectTab = { selectedTab = it },
                    )
                },
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    contentBlock(false, 24.dp)
                }
            }
        }
    }
}

@Composable
private fun CommandQuickModulesStrip(
    auctionsCount: Int,
    usersRestricted: Int,
    dealsCount: Int,
    machineryCount: Int,
    onOpenSub: (AdminManageSubTab) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().testTag("command_quick_modules_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("التحكم السريع في وحدات المنصة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickModuleTile("حظر / تعليق المستخدمين", "$usersRestricted مقيد/معلق", Icons.Rounded.ManageAccounts, SecondaryAmber, WarningSoft, Modifier.weight(1f)) { onOpenSub(AdminManageSubTab.USERS) }
                QuickModuleTile("المزادات السريعة", "$auctionsCount مزاد مباشر", Icons.Rounded.Gavel, PrimaryHarvest, PrimarySoft, Modifier.weight(1f)) { onOpenSub(AdminManageSubTab.AUCTIONS) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickModuleTile("المدخلات والعقود", "$dealsCount عرض مفتوح", Icons.Rounded.Handshake, PrimaryHarvest, SurfaceLowSheet, Modifier.weight(1f)) { onOpenSub(AdminManageSubTab.INPUTS_CONTRACTS) }
                QuickModuleTile("الآليات والتبريد", "$machineryCount متاح", Icons.Rounded.Agriculture, PrimaryHarvest, SurfaceLowSheet, Modifier.weight(1f)) { onOpenSub(AdminManageSubTab.MACHINERY_COLD) }
            }
        }
    }
}

@Composable
private fun QuickModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
        }
    }
}

@Composable
private fun CommandTopHeader(
    onOpenExport: () -> Unit,
    onOpenNotifications: () -> Unit,
    showSyncBadge: Boolean,
) {
    Surface(
        color = SurfaceLowest,
        border = BorderStroke(0.5.dp, OutlineVariantSheet.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(PrimaryHarvest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Eco, contentDescription = null, tint = SurfaceLowest, modifier = Modifier.size(22.dp))
                }
                Column {
                    Text("فلاح ماركت", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                    Text("مركز القيادة الموحد", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = TextSecondarySheet)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (showSyncBadge) {
                    Surface(shape = RoundedCornerShape(999.dp), color = PrimarySoft) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PrimaryHarvest))
                            Text("Supabase متصل", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest)
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onOpenExport).testTag("command_export_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(PrimarySoft), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Download, contentDescription = "تصدير التقرير", tint = PrimaryHarvest, modifier = Modifier.size(18.dp))
                    }
                }
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onOpenNotifications).testTag("command_notifications_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(SurfaceLowSheet), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Notifications, contentDescription = "التنبيهات", tint = TextPrimarySheet, modifier = Modifier.size(18.dp))
                        Box(
                            modifier = Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = 6.dp).size(8.dp).clip(CircleShape).background(SecondaryContainerAmber),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandDesktopSidebar(
    selectedTab: CommandNavTab,
    selectedPlatform: CommandPlatform,
    pendingCount: Int,
    onSelectOverview: () -> Unit,
    onSelectPlatform: (CommandPlatform) -> Unit,
    onSelectTab: (CommandNavTab) -> Unit,
) {
    Surface(
        color = SurfaceLowest,
        border = BorderStroke(0.5.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
        modifier = Modifier.width(256.dp).fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("مركز قيادة فلاح ماركت", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp))
            SidebarNavItem("نظرة عامة", Icons.Rounded.Dashboard, selectedTab == CommandNavTab.OVERVIEW && selectedPlatform == CommandPlatform.ALL, onSelectOverview)
            SidebarNavItem("منصة الفلاح (11)", Icons.Rounded.Agriculture, selectedPlatform == CommandPlatform.FARMER) { onSelectPlatform(CommandPlatform.FARMER) }
            SidebarNavItem("منصة التاجر (12)", Icons.Rounded.Storefront, selectedPlatform == CommandPlatform.TRADER) { onSelectPlatform(CommandPlatform.TRADER) }
            SidebarNavItem("منصة النقل (11)", Icons.Rounded.LocalShipping, selectedPlatform == CommandPlatform.TRANSPORTER) { onSelectPlatform(CommandPlatform.TRANSPORTER) }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = OutlineVariantSheet.copy(alpha = 0.4f))
            SidebarNavItem("الإدارة والمستخدمون", Icons.Rounded.Tune, selectedTab == CommandNavTab.MANAGE) { onSelectTab(CommandNavTab.MANAGE) }
            SidebarNavItem("التوثيق والرقابة ($pendingCount)", Icons.Rounded.VerifiedUser, selectedTab == CommandNavTab.VERIFY) { onSelectTab(CommandNavTab.VERIFY) }
            SidebarNavItem("الضمان المالي (Escrow)", Icons.Rounded.AccountBalance, selectedTab == CommandNavTab.ESCROW) { onSelectTab(CommandNavTab.ESCROW) }
            SidebarNavItem("التحكم والتقارير", Icons.Rounded.Analytics, selectedTab == CommandNavTab.CONTROL) { onSelectTab(CommandNavTab.CONTROL) }
        }
    }
}

@Composable
private fun SidebarNavItem(label: String, icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) PrimarySoft else Color.Transparent,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = null, tint = if (active) PrimaryHarvest else TextSecondarySheet, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) PrimaryHarvest else TextPrimarySheet, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CommandSearchBar(query: String, onQueryChange: (String) -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.Search, contentDescription = "بحث", tint = TextSecondarySheet, modifier = Modifier.size(20.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text("ابحث برقم الطلب، التعاونية، التاجر...", style = MaterialTheme.typography.bodyMedium, color = TextSecondarySheet.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimarySheet),
                    cursorBrush = SolidColor(PrimaryHarvest),
                    modifier = Modifier.fillMaxWidth().testTag("command_search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "مسح", tint = TextSecondarySheet, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun CommandPlatformSwitcher(selectedPlatform: CommandPlatform, onSelectPlatform: (CommandPlatform) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        items(CommandPlatform.entries) { plat ->
            val active = plat == selectedPlatform
            Box(
                modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(999.dp)).clickable { onSelectPlatform(plat) }.testTag("command_platform_${plat.key}"),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) PrimaryHarvest else SurfaceLowest,
                    border = if (active) null else BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.5f)),
                ) {
                    Text(plat.chipLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = if (active) SurfaceLowest else TextSecondarySheet, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CommandBentoKpiGrid(isDesktop: Boolean, pendingCount: Int) {
    if (isDesktop) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CommandKpiCard("التداول اليومي", Icons.Rounded.Payments, PrimaryHarvest, "148,500 د.م", TextPrimarySheet, "+14.2%", "اليوم", PrimaryHarvest, true, Modifier.weight(1f).fillMaxHeight())
            CommandKpiCard("الطلبات والمناقصات", Icons.Rounded.ReceiptLong, PrimaryHarvest, "64 نشط", TextPrimarySheet, "12 مناقصة B2B", null, TextSecondarySheet, false, Modifier.weight(1f).fillMaxHeight())
            CommandKpiCard("الأسطول في الميدان", Icons.Rounded.LocalShipping, PrimaryHarvest, "18 شاحنة", TextPrimarySheet, "GPS متصل 100%", null, PrimaryHarvest, false, Modifier.weight(1f).fillMaxHeight())
            CommandKpiCard("تنتظر التوثيق", Icons.Rounded.VerifiedUser, SecondaryAmber, "$pendingCount ملفات", SecondaryAmber, "ONSSA / نقل", null, TextSecondarySheet, false, Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CommandKpiCard("التداول اليومي", Icons.Rounded.Payments, PrimaryHarvest, "148,500 د.م", TextPrimarySheet, "+14.2%", "اليوم", PrimaryHarvest, true, Modifier.weight(1f).fillMaxHeight())
                CommandKpiCard("الطلبات والمناقصات", Icons.Rounded.ReceiptLong, PrimaryHarvest, "64 نشط", TextPrimarySheet, "12 مناقصة B2B", null, TextSecondarySheet, false, Modifier.weight(1f).fillMaxHeight())
            }
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CommandKpiCard("الأسطول في الميدان", Icons.Rounded.LocalShipping, PrimaryHarvest, "18 شاحنة", TextPrimarySheet, "GPS متصل 100%", null, PrimaryHarvest, false, Modifier.weight(1f).fillMaxHeight())
                CommandKpiCard("تنتظر التوثيق", Icons.Rounded.VerifiedUser, SecondaryAmber, "$pendingCount ملفات", SecondaryAmber, "ONSSA / نقل", null, TextSecondarySheet, false, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun CommandKpiCard(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    value: String,
    valueColor: Color,
    subPrimary: String,
    subSecondary: String?,
    subColor: Color,
    subMono: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = SurfaceLowest, border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.4f))) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = TextSecondarySheet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = valueColor, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(subPrimary, style = MaterialTheme.typography.labelSmall.copy(fontFamily = if (subMono) JetBrainsMonoFontFamily else CairoFontFamily, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"), color = subColor, maxLines = 1)
                if (subSecondary != null) {
                    Text(subSecondary, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = subColor, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CommandSupplyChainPulseCard() {
    Surface(shape = RoundedCornerShape(24.dp), color = SurfaceLowest, border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("نبض سلسلة التوريد الحية", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(PrimaryHarvest))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PulseCell("1. المزرعة (الفلاح)", "22 شحنة جاهزة", PrimaryHarvest, SurfaceLowSheet, TextPrimarySheet, Modifier.weight(1f))
                PulseCell("2. النقل المبرد", "18 رحلة (4.3°C)", PrimaryHarvest, SurfaceLowSheet, TextPrimarySheet, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PulseCell("3. الضمان (Escrow)", "94,200 د.م", SecondaryAmber, SurfaceLowSheet, TextPrimarySheet, Modifier.weight(1f))
                PulseCell("4. التسليم (التاجر)", "41 موثق POD", PrimaryHarvest, PrimarySoft, PrimaryHarvest, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PulseCell(title: String, value: String, titleColor: Color, bgColor: Color, valueColor: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = bgColor) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = valueColor, maxLines = 1)
        }
    }
}

@Composable
private fun CommandOperationsSection(isDesktop: Boolean, filterLabel: String, rows: List<CommandOperationRow>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("سجل العمليات الموحد", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
            Text(filterLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = TextSecondarySheet, modifier = Modifier.testTag("command_filter_label"))
        }

        if (rows.isEmpty()) {
            Surface(shape = RoundedCornerShape(16.dp), color = SurfaceLowest, border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                Text("لا توجد عمليات مطابقة للبحث", style = MaterialTheme.typography.bodyMedium, color = TextSecondarySheet, textAlign = TextAlign.Center, modifier = Modifier.padding(20.dp))
            }
        } else if (isDesktop) {
            Surface(shape = RoundedCornerShape(16.dp), color = SurfaceLowest, border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(modifier = Modifier.fillMaxWidth().background(SurfaceLowSheet).padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text("المعرف", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextSecondarySheet, modifier = Modifier.weight(0.9f))
                        Text("المنصة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextSecondarySheet, modifier = Modifier.weight(0.7f))
                        Text("الوصف / المسار", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextSecondarySheet, modifier = Modifier.weight(2f))
                        Text("القيمة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextSecondarySheet, modifier = Modifier.weight(0.9f), textAlign = TextAlign.End)
                        Text("الحالة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextSecondarySheet, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
                    }
                    rows.forEachIndexed { idx, row ->
                        if (idx > 0) HorizontalDivider(color = OutlineVariantSheet.copy(alpha = 0.3f))
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).testTag("command_op_${row.id}"), verticalAlignment = Alignment.CenterVertically) {
                            Text(row.id, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"), color = TextSecondarySheet, modifier = Modifier.weight(0.9f))
                            Box(modifier = Modifier.weight(0.7f)) { PlatformBadgePill(row.platform, row.badgeLabel) }
                            Text(row.descriptionAr, style = MaterialTheme.typography.bodyMedium, color = TextPrimarySheet, modifier = Modifier.weight(2f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(row.amountAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = TextPrimarySheet, modifier = Modifier.weight(0.9f), textAlign = TextAlign.End)
                            Text(row.statusAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = if (row.statusIsAmber) SecondaryAmber else PrimaryHarvest, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row ->
                    Surface(shape = RoundedCornerShape(16.dp), color = SurfaceLowest, border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth().testTag("command_op_${row.id}")) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(row.id, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontFeatureSettings = "tnum"), color = TextSecondarySheet)
                                    PlatformBadgePill(row.platform, row.badgeLabel)
                                }
                                Text(row.descriptionAr, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = TextPrimarySheet, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(row.amountAr, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = TextPrimarySheet, maxLines = 1)
                                Text(row.statusAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = if (row.statusIsAmber) SecondaryAmber else PrimaryHarvest, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformBadgePill(platform: CommandPlatform, label: String) {
    val (bg, fg) = when (platform) {
        CommandPlatform.FARMER -> PrimarySoft to PrimaryHarvest
        CommandPlatform.TRADER -> SurfaceContainerSheet to TextPrimarySheet
        CommandPlatform.TRANSPORTER -> WarningSoft to OnWarningSoft
        CommandPlatform.ALL -> PrimarySoft to PrimaryHarvest
    }
    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = fg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
    }
}

@Composable
private fun CommandVerificationQueueCard(pendingCount: Int, tadlaApproved: Boolean, onApprove: () -> Unit, onReview: () -> Unit) {
    Surface(shape = RoundedCornerShape(24.dp), color = SurfaceLowest, border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth().testTag("command_verification_queue")) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("طابور التوثيق والاعتماد", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                Surface(shape = RoundedCornerShape(999.dp), color = WarningSoft) {
                    Text("$pendingCount", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = OnWarningSoft, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
            Surface(shape = RoundedCornerShape(16.dp), color = SurfaceLowSheet, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("تعاونية تادلة للزيتون", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimarySheet)
                        Text(if (tadlaApproved) "تم الاعتماد" else "ONSSA + CIN", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = if (tadlaApproved) PrimaryHarvest else SecondaryAmber)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onApprove, enabled = !tadlaApproved, shape = RoundedCornerShape(999.dp), colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest), contentPadding = PaddingValues(vertical = 8.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("command_approve_tadla_button")) {
                            Text(if (tadlaApproved) "معتمد" else "اعتماد", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        OutlinedButton(onClick = onReview, shape = RoundedCornerShape(999.dp), colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceLowest), border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.5f)), contentPadding = PaddingValues(vertical = 8.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("command_review_queue_button")) {
                            Text("مراجعة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandRegionalActivityCard(regionSources: List<String> = emptyList()) {
    val computed = remember(regionSources) {
        if (regionSources.isEmpty()) {
            commandRegionalActivity
        } else {
            val counts = MoroccanRegions.allTwelve.associateWith { region ->
                regionSources.count { MoroccanRegions.matches(it, region) }
            }
            val total = counts.values.sum().coerceAtLeast(1)
            counts.entries
                .filter { it.value > 0 }
                .sortedByDescending { it.value }
                .map { (region, count) ->
                    RegionalActivityItem(region, ((count * 100f) / total).toInt().coerceIn(1, 100))
                }
                .ifEmpty { commandRegionalActivity }
        }
    }
    val coveredCount = remember(regionSources) {
        MoroccanRegions.allTwelve.count { r -> regionSources.any { MoroccanRegions.matches(it, r) } }
    }
    Surface(shape = RoundedCornerShape(24.dp), color = SurfaceLowest, border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("النشاط حسب الجهات", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                Surface(shape = RoundedCornerShape(999.dp), color = PrimarySoft) {
                    Text(
                        text = "$coveredCount / 12 جهة",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                        color = PrimaryHarvest,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            computed.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.regionAr, style = MaterialTheme.typography.bodyMedium, color = TextPrimarySheet)
                        Text("${item.pct}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = PrimaryHarvest)
                    }
                    LinearProgressIndicator(progress = { item.pct / 100f }, color = PrimaryHarvest, trackColor = PrimarySoft, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)))
                }
            }
        }
    }
}

@Composable
private fun CommandExportModal(onDismiss: () -> Unit, onDownloadPdf: () -> Unit, onDownloadCsv: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)).clickable(onClick = onDismiss), contentAlignment = Alignment.BottomCenter) {
            Surface(shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), color = SurfaceLowest, modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp).clickable(enabled = false) {}.testTag("command_export_modal")) {
                Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("تصدير التقرير الشامل", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                        Box(modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onDismiss).testTag("command_export_close_button"), contentAlignment = Alignment.Center) {
                            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(SurfaceLowSheet), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = TextPrimarySheet, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Text("يتضمن التقرير إحصائيات منصات الفلاح والتاجر والنقل مع ملخص الضمان المالي.", style = MaterialTheme.typography.bodyMedium, color = TextSecondarySheet)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = onDownloadPdf, shape = RoundedCornerShape(999.dp), colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest), modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("command_export_pdf_button")) {
                            Text("تنزيل PDF", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                        Button(onClick = onDownloadCsv, shape = RoundedCornerShape(999.dp), colors = ButtonDefaults.buttonColors(containerColor = SurfaceLowSheet, contentColor = TextPrimarySheet), modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("command_export_csv_button")) {
                            Text("تنزيل CSV", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandMobileBottomNav(selectedTab: CommandNavTab, pendingCount: Int, onSelectTab: (CommandNavTab) -> Unit) {
    Surface(color = SurfaceLowest, border = BorderStroke(0.5.dp, OutlineVariantSheet.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            CommandNavTab.entries.forEach { tab ->
                val active = tab == selectedTab
                Box(modifier = Modifier.weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).clickable { onSelectTab(tab) }.testTag("command_nav_${tab.key}"), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(tab.icon, contentDescription = tab.labelAr, tint = if (active) PrimaryHarvest else TextSecondarySheet, modifier = Modifier.padding(horizontal = 6.dp).size(22.dp))
                            if (tab == CommandNavTab.VERIFY && pendingCount > 0) {
                                Surface(shape = RoundedCornerShape(999.dp), color = SecondaryContainerAmber, modifier = Modifier.offset(x = 2.dp, y = (-4).dp)) {
                                    Text("$pendingCount", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), color = Color(0xFF663500), modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                }
                            }
                        }
                        Text(tab.labelAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold), color = if (active) PrimaryHarvest else TextSecondarySheet, maxLines = 1)
                    }
                }
            }
        }
    }
}
