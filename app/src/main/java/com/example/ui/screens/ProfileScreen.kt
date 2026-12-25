package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AccountCoreTab
import com.example.model.AccountExtrasTab
import com.example.model.FellahScreen
import com.example.util.FellahSystemNotifier
import com.example.util.rememberUriImageBitmap

/**
 * Trader Screen 5 (html__21): حسابي والإعدادات (Strictly Trader Account & Preferences).
 * Zero Farmer or Admin portals.
 */
@Composable
fun ProfileScreen(
    userName: String,
    userEmail: String,
    userPhone: String,
    selectedRegion: String = "الدار البيضاء - سطات",
    selectedLanguage: String = "العربية",
    darkModeEnabled: Boolean = false,
    instantNotifsEnabled: Boolean = true,
    productionModeOnly: Boolean = false,
    isAdminAccount: Boolean = false,
    isRoleLocked: Boolean = false,
    pendingApprovalsCount: Int = 0,
    followedSellers: Set<String> = emptySet(),
    avatarUri: String? = null,
    onAvatarPicked: (String) -> Unit = {},
    onNavigate: (FellahScreen) -> Unit,
    onSignOut: () -> Unit,
    onOpenAccountCore: (AccountCoreTab) -> Unit = {},
    onOpenAccountExtras: (AccountExtrasTab) -> Unit = {},
    onLanguageSelected: (String) -> Unit = {},
    onDarkModeChange: (Boolean) -> Unit = {},
    onInstantNotifsChange: (Boolean) -> Unit = {},
    onProductionModeChange: (Boolean) -> Unit = {},
    onOpenAdminConsole: () -> Unit = {},
    onUnfollowSeller: (String) -> Unit = {},
    onVisitSeller: (String) -> Unit = {},
    supabaseConfigured: Boolean = false,
    supabaseSyncing: Boolean = false,
    supabaseStatusText: String = "",
    onSyncSupabase: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val avatarBmp = rememberUriImageBitmap(avatarUri)
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onInstantNotifsChange(granted)
    }
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onAvatarPicked(uri.toString())
    }

    var showLanguageDialog by remember { mutableStateOf(false) }
    var showFollowedDialog by remember { mutableStateOf(false) }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("اختر اللغة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("العربية", "Français", "ⵜⴰⵎⴰⵣⵉⵖⵜ").forEach { lang ->
                        val active = lang == selectedLanguage
                        Surface(
                            onClick = {
                                onLanguageSelected(lang)
                                showLanguageDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) cs.primary.copy(alpha = 0.14f) else cs.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(lang, fontWeight = FontWeight.Bold, color = cs.onSurface)
                                if (active) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = cs.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) { Text("إغلاق") }
            },
        )
    }

    if (showFollowedDialog) {
        AlertDialog(
            onDismissRequest = { showFollowedDialog = false },
            title = { Text("الفلاحون والتعاونيات المتابعة", fontWeight = FontWeight.Bold) },
            text = {
                if (followedSellers.isEmpty()) {
                    Text("لم تتابع أي فلاح أو تعاونية بعد. يمكنك متابعة الموردين من صفحة تفاصيل المحصول.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        followedSellers.forEach { seller ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cs.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = seller,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                showFollowedDialog = false
                                                onVisitSeller(seller)
                                            },
                                    )
                                    TextButton(
                                        onClick = { onUnfollowSeller(seller) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Text("إلغاء", color = cs.error)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFollowedDialog = false }) { Text("حسناً") }
            },
        )
    }

    val displayName = userName.ifBlank { "شركة الأطلس للخضر" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Trader Identity Card (html__21)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("trader_avatar_picker"),
                    ) {
                        if (avatarBmp != null) {
                            Image(
                                bitmap = avatarBmp,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, cs.primary, CircleShape),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(cs.primary.copy(alpha = 0.14f))
                                    .border(2.dp, cs.primary, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Storefront, contentDescription = displayName, tint = cs.primary, modifier = Modifier.size(30.dp))
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(displayName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = cs.onSurface)
                        Text("تاجر جملة وتوزيع • $selectedRegion", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        if (userEmail.isNotBlank() || userPhone.isNotBlank()) {
                            Text(
                                text = listOfNotNull(userPhone.takeIf { it.isNotBlank() }, userEmail.takeIf { it.isNotBlank() }).joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        if (isRoleLocked) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = cs.secondaryContainer,
                                modifier = Modifier.padding(top = 4.dp).testTag("trader_role_locked_badge"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = cs.onSecondaryContainer, modifier = Modifier.size(12.dp))
                                    Text("دور التاجر مقفول (وضع الإنتاج)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSecondaryContainer)
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = { onOpenAccountCore(AccountCoreTab.PROFILE) },
                        modifier = Modifier.size(48.dp).testTag("trader_edit_profile_button"),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل البيانات", tint = cs.primary)
                    }
                }
            }
        }

        // Group 1: Shortcuts (html__21)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    TraderAccountRow(
                        icon = Icons.Rounded.LocationOn,
                        title = "العناوين والمخازن المحفوظة",
                        onClick = { onOpenAccountCore(AccountCoreTab.ADDRESSES) },
                        testTag = "trader_acc_addresses",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.FavoriteBorder,
                        title = "المفضلة",
                        onClick = { onOpenAccountExtras(AccountExtrasTab.FAVORITES) },
                        testTag = "trader_acc_favorites",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.Groups,
                        title = "الفلاحون المتابعون",
                        trailingBadge = if (followedSellers.isNotEmpty()) "${followedSellers.size}" else null,
                        onClick = { showFollowedDialog = true },
                        testTag = "trader_acc_followed",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.CreditCard,
                        title = "طرق الدفع",
                        onClick = { onOpenAccountCore(AccountCoreTab.PAYMENTS) },
                        testTag = "trader_acc_payments",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.LocalOffer,
                        title = "الكوبونات",
                        onClick = { onOpenAccountExtras(AccountExtrasTab.COUPONS) },
                        testTag = "trader_acc_coupons",
                    )
                }
            }
        }

        // Group 2: Preferences, Dark Mode & Supabase Sync (html__21)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    TraderAccountRow(
                        icon = Icons.Rounded.Language,
                        title = "اللغة",
                        trailingText = selectedLanguage,
                        onClick = { showLanguageDialog = true },
                        testTag = "trader_acc_language",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .clickable { onDarkModeChange(!darkModeEnabled) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("trader_acc_dark_mode"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
                            Text("الوضع الليلي", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Switch(
                            checked = darkModeEnabled,
                            onCheckedChange = onDarkModeChange,
                        )
                    }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("trader_acc_notifs"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
                            Text("إشعارات الطلبات الفورية", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Switch(
                            checked = instantNotifsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !FellahSystemNotifier.hasNotificationPermission(context)) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onInstantNotifsChange(enabled)
                                }
                            },
                        )
                    }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("trader_production_mode_switch_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
                            Text("وضع الإنتاج (بيانات حية فقط)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Switch(
                            checked = productionModeOnly,
                            onCheckedChange = onProductionModeChange,
                            modifier = Modifier.testTag("trader_production_mode_switch"),
                        )
                    }
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.CloudSync,
                        title = "المزامنة مع Supabase",
                        trailingBadge = when {
                            supabaseSyncing -> "جاري المزامنة..."
                            supabaseConfigured -> "متصل"
                            else -> "محلي"
                        },
                        trailingBadgeContainer = if (supabaseConfigured) cs.primary.copy(alpha = 0.14f) else cs.surfaceContainerHigh,
                        trailingBadgeColor = if (supabaseConfigured) cs.primary else cs.onSurfaceVariant,
                        onClick = onSyncSupabase,
                        testTag = "trader_acc_supabase",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.Insights,
                        title = "أسعار أسواق الجملة اليومية",
                        onClick = { onNavigate(FellahScreen.WHOLESALE_PRICES) },
                        testTag = "trader_acc_wholesale_prices",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.AcUnit,
                        title = "محطات التبريد والتلفيف (Frigo)",
                        onClick = { onNavigate(FellahScreen.COLD_STORAGE) },
                        testTag = "trader_acc_cold_storage",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.Gavel,
                        title = "إدارة النزاعات وحماية الضمان",
                        onClick = { onNavigate(FellahScreen.DISPUTES) },
                        testTag = "trader_acc_disputes",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = "الخصوصية والقانون 09-08 (CNDP)",
                        onClick = { onNavigate(FellahScreen.LEGAL_CNDP) },
                        testTag = "trader_acc_legal_cndp",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.Timer,
                        title = "المزاد اليومي السريع (6 ساعات)",
                        onClick = { onNavigate(FellahScreen.FLASH_AUCTIONS) },
                        testTag = "trader_acc_flash_auctions",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.Handshake,
                        title = "العقود الموسمية (قبل الحصاد)",
                        onClick = { onNavigate(FellahScreen.PRE_HARVEST_CONTRACTS) },
                        testTag = "trader_acc_contracts",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.QrCode2,
                        title = "بطاقة التتبع QR وجودة ONSSA",
                        onClick = { onNavigate(FellahScreen.QR_PASSPORT) },
                        testTag = "trader_acc_qr_passport",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.CardGiftcard,
                        title = "سفير فلاح ماركت (الإحالة)",
                        onClick = { onNavigate(FellahScreen.REFERRAL_LOYALTY) },
                        testTag = "trader_acc_referral",
                    )
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                    TraderAccountRow(
                        icon = Icons.Rounded.SupportAgent,
                        title = "الدعم والمساعدة",
                        onClick = { onNavigate(FellahScreen.SUPPORT_CHAT) },
                        testTag = "trader_acc_support",
                    )
                    if (isAdminAccount || !productionModeOnly) {
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                        TraderAccountRow(
                            icon = Icons.Rounded.AdminPanelSettings,
                            title = if (isAdminAccount) "لوحة الإدارة والموافقات" else "معاينة لوحة الإدارة",
                            trailingBadge = if (pendingApprovalsCount > 0) "$pendingApprovalsCount" else null,
                            onClick = onOpenAdminConsole,
                            testTag = "trader_open_admin_console_row",
                        )
                    }
                }
            }
        }

        // Sign Out CTA
        item {
            Button(
                onClick = onSignOut,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.errorContainer,
                    contentColor = cs.onErrorContainer,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("trader_logout_button"),
            ) {
                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("تسجيل الخروج", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
private fun TraderAccountRow(
    icon: ImageVector,
    title: String,
    trailingText: String? = null,
    trailingBadge: String? = null,
    trailingBadgeContainer: Color? = null,
    trailingBadgeColor: Color? = null,
    onClick: () -> Unit,
    testTag: String,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurface,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!trailingText.isNullOrBlank()) {
                Text(trailingText, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurfaceVariant)
            }
            if (!trailingBadge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = trailingBadgeContainer ?: cs.primary.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = trailingBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = trailingBadgeColor ?: cs.primary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}
