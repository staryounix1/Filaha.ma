package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FellahScreen
import com.example.ui.i18n.LocalFellahStrings
import com.example.ui.theme.*

/**
 * Shared top app bar for the 5 main Transporter tabs (html__26..html__30).
 */
@Composable
fun TransporterTopBar(
    currentScreen: FellahScreen,
    isAvailable: Boolean,
    activeTripsCount: Int,
    onToggleAvailability: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.red < 0.2f

    val subtitle = when (currentScreen) {
        FellahScreen.TRANSPORTER_MAP -> "التتبع الحي والملاحة"
        FellahScreen.TRANSPORTER_WALLET -> "أرباحي والمحفظة"
        FellahScreen.TRANSPORTER_ACCOUNT -> "حسابي والمركبة"
        else -> "بوابة النقل والتوصيل"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(cs.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = "فلاح ماركت للنقل",
                        tint = cs.onPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Column {
                    Text(
                        text = "فلاح ماركت",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            when (currentScreen) {
                FellahScreen.TRANSPORTER_HOME -> {
                    val bg = if (isAvailable) {
                        if (isDark) cs.primaryContainer.copy(alpha = 0.55f) else PrimarySoft
                    } else {
                        WarningSoft
                    }
                    val fg = if (isAvailable) {
                        if (isDark) cs.onPrimaryContainer else PrimaryHarvest
                    } else {
                        OnWarningSoft
                    }
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onToggleAvailability() }
                            .testTag("transporter_availability_toggle"),
                        shape = RoundedCornerShape(999.dp),
                        color = bg,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (isAvailable) cs.primary else SecondaryAmber),
                            )
                            Text(
                                text = if (isAvailable) "متاح للمهام" else "مشغول حالياً",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = fg,
                            )
                        }
                    }
                }

                FellahScreen.TRANSPORTER_TRIPS -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) cs.primaryContainer.copy(alpha = 0.55f) else PrimarySoft,
                    ) {
                        Text(
                            text = "$activeTripsCount رحلات نشطة",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                FellahScreen.TRANSPORTER_MAP -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) cs.primaryContainer.copy(alpha = 0.55f) else PrimarySoft,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(cs.primary),
                            )
                            Text(
                                text = "GPS متصل",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                            )
                        }
                    }
                }

                FellahScreen.TRANSPORTER_WALLET -> {
                    Text(
                        text = "RIB: •••• 8841",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurfaceVariant,
                    )
                }

                FellahScreen.TRANSPORTER_ACCOUNT -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) cs.primaryContainer.copy(alpha = 0.55f) else PrimarySoft,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Supabase متزامن",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                            )
                        }
                    }
                }

                else -> Unit
            }
        }
    }
}

/**
 * Contextual sub-screen header for the 6 Transporter sub-screens.
 */
@Composable
fun TransporterSubTopBar(
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeContainerColor: Color? = null,
    badgeContentColor: Color? = null,
    onBack: () -> Unit,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    actionContainerColor: Color? = null,
    actionContentColor: Color? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("transporter_sub_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = LocalFellahStrings.current.back,
                    tint = cs.onSurface,
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeContainerColor ?: PrimarySoft,
                    modifier = Modifier.padding(end = if (onAction == null) 8.dp else 0.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeContentColor ?: PrimaryHarvest,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            if (onAction != null && !actionLabel.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onAction() }
                        .testTag("transporter_sub_action_button"),
                    shape = RoundedCornerShape(999.dp),
                    color = actionContainerColor ?: cs.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (actionIcon != null) {
                            Icon(
                                imageVector = actionIcon,
                                contentDescription = null,
                                tint = actionContentColor ?: cs.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = actionContentColor ?: cs.primary,
                        )
                    }
                }
            }
        }
    }
}

private data class TransporterNavItem(
    val screen: FellahScreen,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val transporterNavItems = listOf(
    TransporterNavItem(FellahScreen.TRANSPORTER_HOME, "الطلبات", Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping, "transporter_nav_requests"),
    TransporterNavItem(FellahScreen.TRANSPORTER_TRIPS, "رحلاتي", Icons.Rounded.Route, Icons.Outlined.Route, "transporter_nav_trips"),
    TransporterNavItem(FellahScreen.TRANSPORTER_MAP, "الخريطة", Icons.Rounded.Map, Icons.Outlined.Map, "transporter_nav_map"),
    TransporterNavItem(FellahScreen.TRANSPORTER_WALLET, "أرباحي", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "transporter_nav_wallet"),
    TransporterNavItem(FellahScreen.TRANSPORTER_ACCOUNT, "حسابي", Icons.Rounded.Person, Icons.Outlined.Person, "transporter_nav_account"),
)

private fun transporterParentTab(currentScreen: FellahScreen): FellahScreen = when (currentScreen) {
    FellahScreen.TRANSPORTER_HOME, FellahScreen.TRANSPORTER_TASK_DETAILS -> FellahScreen.TRANSPORTER_HOME
    FellahScreen.TRANSPORTER_TRIPS, FellahScreen.TRANSPORTER_TRIP_EXECUTION, FellahScreen.TRANSPORTER_POD -> FellahScreen.TRANSPORTER_TRIPS
    FellahScreen.TRANSPORTER_MAP -> FellahScreen.TRANSPORTER_MAP
    FellahScreen.TRANSPORTER_WALLET -> FellahScreen.TRANSPORTER_WALLET
    FellahScreen.TRANSPORTER_ACCOUNT, FellahScreen.TRANSPORTER_VEHICLE, FellahScreen.TRANSPORTER_REPORTS, FellahScreen.TRANSPORTER_SUPPORT, FellahScreen.SUPPORT_CHAT -> FellahScreen.TRANSPORTER_ACCOUNT
    else -> currentScreen
}

/**
 * Fixed 5-tab bottom navigation bar shared across all 11 Transporter screens.
 */
@Composable
fun TransporterBottomNavBar(
    currentScreen: FellahScreen,
    activeTripsCount: Int,
    onSelectTab: (FellahScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val activeParent = transporterParentTab(currentScreen)
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            transporterNavItems.forEach { item ->
                val selected = activeParent == item.screen
                val showBadge = item.screen == FellahScreen.TRANSPORTER_TRIPS && activeTripsCount > 0
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectTab(item.screen) }
                        .testTag(item.testTag),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(vertical = 4.dp),
                    ) {
                        Box(contentAlignment = Alignment.TopStart) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = if (selected) cs.primary else cs.onSurfaceVariant,
                                modifier = Modifier.size(24.dp),
                            )
                            if (showBadge) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = SecondaryContainerAmber,
                                    modifier = Modifier.offset(x = (-10).dp, y = (-5).dp),
                                ) {
                                    Text(
                                        text = if (activeTripsCount > 99) "99+" else activeTripsCount.toString(),
                                        color = cs.onSecondaryContainer,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            ),
                            color = if (selected) cs.primary else cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
