package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AccountCoreTab
import com.example.model.AccountExtrasTab
import com.example.model.FellahScreen
import com.example.ui.i18n.LocalFellahStrings
import com.example.ui.theme.*
import com.example.util.rememberUriImageBitmap

/**
 * Screen fellah_market_14: User Profile, Activity Stats & Portal Switcher.
 */
@Composable
fun ProfileScreen(
    userName: String,
    userEmail: String,
    userPhone: String,
    avatarUri: String? = null,
    onAvatarPicked: (String) -> Unit = {},
    onNavigate: (FellahScreen) -> Unit,
    onSignOut: () -> Unit,
    onOpenAccountCore: (AccountCoreTab) -> Unit = {},
    onOpenAccountExtras: (AccountExtrasTab) -> Unit = {},
    supabaseConfigured: Boolean = false,
    supabaseSyncing: Boolean = false,
    supabaseStatusText: String = "",
    onSyncSupabase: () -> Unit = {},
) {
    val s = LocalFellahStrings.current
    val cs = MaterialTheme.colorScheme
    val avatarBmp = rememberUriImageBitmap(avatarUri)
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onAvatarPicked(uri.toString())
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Profile Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = FarmGreenPrimary,
                shadowElevation = 4.dp,
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("profile_avatar_picker"),
                        ) {
                            if (avatarBmp != null) {
                                Image(
                                    bitmap = avatarBmp,
                                    contentDescription = userName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(CircleShape)
                                        .border(2.5.dp, SurfaceLowest, CircleShape),
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_farmer_avatar),
                                    contentDescription = userName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(CircleShape)
                                        .border(2.5.dp, SurfaceLowest, CircleShape),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(HarvestGold),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = "تغيير الصورة الشخصية", tint = OnSurfaceCharcoal, modifier = Modifier.size(14.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(userName, style = MaterialTheme.typography.headlineMedium, color = SurfaceLowest)
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = FarmGreenFixed, modifier = Modifier.size(18.dp))
                            }
                            Text("فلاح معتمد • شريك بلدي", style = MaterialTheme.typography.labelSmall, color = SurfaceLowest.copy(alpha = 0.9f))
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(shape = RoundedCornerShape(999.dp), color = HarvestGold) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = OnSurfaceCharcoal, modifier = Modifier.size(13.dp))
                                    Text("مستخدم مميز", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Mail, contentDescription = null, tint = FarmGreenFixed, modifier = Modifier.size(14.dp))
                            Text(userEmail, style = MaterialTheme.typography.labelSmall, color = SurfaceLowest.copy(alpha = 0.92f))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Call, contentDescription = null, tint = FarmGreenFixed, modifier = Modifier.size(14.dp))
                        Text(userPhone, style = MaterialTheme.typography.labelSmall, color = SurfaceLowest.copy(alpha = 0.92f))
                    }
                }
            }
        }

        // Supabase Cloud Sync Status
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (supabaseConfigured) PrimarySoft else WarningSoft,
                border = BorderStroke(
                    1.dp,
                    if (supabaseConfigured) FarmGreenPrimary.copy(alpha = 0.25f) else OnWarningSoft.copy(alpha = 0.2f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (supabaseConfigured) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = if (supabaseConfigured) FarmGreenPrimary else OnWarningSoft,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مزامنة Supabase السحابية",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (supabaseConfigured) FarmGreenDeep else OnWarningSoft,
                        )
                        if (supabaseStatusText.isNotBlank()) {
                            Text(
                                text = supabaseStatusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (supabaseConfigured) FarmGreenPrimary else OnWarningSoft.copy(alpha = 0.85f),
                                maxLines = 1,
                            )
                        }
                    }
                    if (supabaseSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = FarmGreenPrimary,
                        )
                    } else {
                        IconButton(
                            onClick = onSyncSupabase,
                            modifier = Modifier.testTag("profile_supabase_sync"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "مزامنة Supabase",
                                tint = if (supabaseConfigured) FarmGreenPrimary else OnWarningSoft,
                            )
                        }
                    }
                }
            }
        }

        // Activity Statistics
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceLowest,
                border = BorderStroke(1.dp, CardBorderSage),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.QueryStats, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(18.dp))
                            Text("إحصائيات النشاط", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        Text("موسم 2026", style = MaterialTheme.typography.labelSmall, color = FarmGreenPrimary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ProfileStatBadge(Icons.Rounded.ShoppingBag, "48", "طلب مكتمل", Modifier.weight(1f))
                        ProfileStatBadge(Icons.Rounded.Star, "4.9", "التقييم العام", Modifier.weight(1f))
                        ProfileStatBadge(Icons.Rounded.Nature, "12", "شجرة مزروعة", Modifier.weight(1f))
                        ProfileStatBadge(Icons.Rounded.CalendarToday, "3", "سنوات معنا", Modifier.weight(1f))
                    }
                }
            }
        }

        // All Portals & Dashboards (gives access to every single Fellah-Market v3 screen!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("البوابات الذكية وإدارة الحساب", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PortalTile("لوحة الفلاح", "المحاصيل والمبيعات", Icons.Rounded.Agriculture, FarmGreenPrimary, Modifier.weight(1f)) {
                        onNavigate(FellahScreen.FARMER_DASHBOARD)
                    }
                    PortalTile("محفظة الفلاح", "24,850 د.م", Icons.Rounded.AccountBalanceWallet, EmeraldVerified, Modifier.weight(1f)) {
                        onNavigate(FellahScreen.FARMER_WALLET)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PortalTile("الطقس الفلاحي", "الرباط • 24°", Icons.Rounded.WbSunny, HarvestGold, Modifier.weight(1f)) {
                        onNavigate(FellahScreen.WEATHER)
                    }
                    PortalTile("تقارير المبيعات", "الإحصائيات والتصدير", Icons.Rounded.BarChart, LoamSecondary, Modifier.weight(1f)) {
                        onNavigate(FellahScreen.SALES_REPORTS)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PortalTile("تاجر الجملة B2B", "VIP جملة", Icons.Rounded.Storefront, FarmGreenDeep, Modifier.weight(1f)) {
                        onNavigate(FellahScreen.WHOLESALER)
                    }
                    PortalTile("مناقصة وعقد", "RFQ & Escrow", Icons.Rounded.Gavel, HarvestTertiary, Modifier.weight(1f)) {
                        onNavigate(FellahScreen.TENDER_DETAILS)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PortalTile("الإدارة العامة", "سوبر أدمن", Icons.Rounded.AdminPanelSettings, FarmGreenPrimary, Modifier.weight(1f)) {
                        onNavigate(FellahScreen.ADMIN_DASHBOARD)
                    }
                    PortalTile("النزاعات والوساطة", "الحوكمة والضمان", Icons.Rounded.Balance, CrimsonBadge, Modifier.weight(1f)) {
                        onNavigate(FellahScreen.ADMIN_GOVERNANCE)
                    }
                }
            }
        }

        // Standard Menu List
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceLowest,
                border = BorderStroke(1.dp, CardBorderSage),
            ) {
                Column {
                    ProfileMenuRow(Icons.Rounded.Inventory2, s.ordersTitle) { onNavigate(FellahScreen.ORDERS) }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    ProfileMenuRow(Icons.Rounded.LocationOn, s.accountAddresses) { onOpenAccountCore(AccountCoreTab.ADDRESSES) }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    ProfileMenuRow(Icons.Rounded.CreditCard, s.accountPayments) { onOpenAccountCore(AccountCoreTab.PAYMENTS) }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    ProfileMenuRow(Icons.Rounded.NotificationsActive, s.accountNotifications) { onOpenAccountCore(AccountCoreTab.NOTIFICATIONS) }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    ProfileMenuRow(Icons.Rounded.Person, s.accountProfile) { onOpenAccountCore(AccountCoreTab.PROFILE) }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    ProfileMenuRow(Icons.Rounded.Favorite, s.accountFavorites) { onOpenAccountExtras(AccountExtrasTab.FAVORITES) }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    ProfileMenuRow(Icons.Rounded.ConfirmationNumber, s.accountCoupons) { onOpenAccountExtras(AccountExtrasTab.COUPONS) }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    ProfileMenuRow(Icons.Rounded.Settings, s.accountSettings) { onOpenAccountExtras(AccountExtrasTab.SETTINGS) }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    ProfileMenuRow(Icons.Rounded.AddCircleOutline, "إضافة محصول جديد") { onNavigate(FellahScreen.ADD_CROP) }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    ProfileMenuRow(Icons.Rounded.VerifiedUser, "عقد الضمان الموثق (Escrow)") { onNavigate(FellahScreen.ESCROW_CONTRACT) }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    ProfileMenuRow(Icons.Rounded.SupportAgent, s.supportTitle) { onNavigate(FellahScreen.SUPPORT_CHAT) }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    ProfileMenuRow(Icons.Rounded.Policy, s.accountLegal) { onOpenAccountExtras(AccountExtrasTab.LEGAL) }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    ProfileMenuRow(
                        icon = Icons.Rounded.Logout,
                        title = s.signOut,
                        tint = CrimsonBadge,
                        onClick = onSignOut,
                        testTag = "profile_sign_out",
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatBadge(icon: ImageVector, value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(18.dp))
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = OnSurfaceCharcoal)
        Text(label, style = MaterialTheme.typography.labelSmall, color = OutlineSage, maxLines = 1)
    }
}

@Composable
private fun PortalTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .clickable { onClick() }
            .testTag("portal_$title"),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, CardBorderSage),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = OutlineSage, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    tint: Color = OnSurfaceCharcoal,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = if (tint == OnSurfaceCharcoal) FarmGreenPrimary else tint, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tint)
        }
        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = OutlineSage)
    }
}
