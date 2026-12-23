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
import com.example.ui.theme.SecondaryContainerAmber

/**
 * Shared top app bar for the 5 main tabs of the isolated Trader platform (html__18..html__21).
 */
@Composable
fun TraderTopBar(
    unreadNotifications: Int,
    onNotificationClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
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
                        imageVector = Icons.Rounded.Agriculture,
                        contentDescription = "فلاح ماركت",
                        tint = cs.onPrimary,
                        modifier = Modifier.size(22.dp),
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
                        text = "منصة التاجر والمشترين",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            IconButton(
                onClick = onNotificationClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("trader_notifications_button"),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerLow),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "الإشعارات",
                        tint = cs.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                    if (unreadNotifications > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = 8.dp, start = 9.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(SecondaryContainerAmber),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Contextual sub-screen header for the 7 Trader sub-screens (Catalog, Product Details, RFQ, Tender Details, Escrow, Tracking, Support).
 */
@Composable
fun TraderSubTopBar(
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeContainerColor: Color? = null,
    badgeContentColor: Color? = null,
    onBack: () -> Unit,
    actionIcon: ImageVector? = null,
    actionLabel: String? = null,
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
                    .testTag("trader_sub_back_button"),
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
                    color = badgeContainerColor ?: cs.primary.copy(alpha = 0.12f),
                    modifier = Modifier.padding(end = if (actionIcon == null) 8.dp else 0.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = badgeContentColor ?: cs.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            if (actionIcon != null && onAction != null) {
                if (!actionLabel.isNullOrBlank()) {
                    TextButton(
                        onClick = onAction,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("trader_sub_action_button"),
                        colors = ButtonDefaults.textButtonColors(contentColor = cs.primary),
                    ) {
                        Icon(actionIcon, contentDescription = actionLabel, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(actionLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                } else {
                    IconButton(
                        onClick = onAction,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("trader_sub_action_button"),
                    ) {
                        Icon(
                            imageVector = actionIcon,
                            contentDescription = "إجراء",
                            tint = cs.primary,
                        )
                    }
                }
            }
        }
    }
}

private data class TraderNavItem(
    val screen: FellahScreen,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val traderNavItems = listOf(
    TraderNavItem(FellahScreen.HOME, "السوق", Icons.Rounded.Storefront, Icons.Outlined.Storefront, "trader_nav_home"),
    TraderNavItem(FellahScreen.WHOLESALER, "الجملة", Icons.Rounded.Gavel, Icons.Outlined.Gavel, "trader_nav_wholesale"),
    TraderNavItem(FellahScreen.CART, "السلة", Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart, "trader_nav_cart"),
    TraderNavItem(FellahScreen.ORDERS, "طلباتي", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "trader_nav_orders"),
    TraderNavItem(FellahScreen.PROFILE, "حسابي", Icons.Rounded.Person, Icons.Outlined.Person, "trader_nav_profile"),
)

private fun traderParentTab(currentScreen: FellahScreen): FellahScreen = when (currentScreen) {
    FellahScreen.HOME, FellahScreen.CATALOG, FellahScreen.PRODUCT_DETAILS -> FellahScreen.HOME
    FellahScreen.WHOLESALER, FellahScreen.CREATE_RFQ, FellahScreen.TENDER_DETAILS, FellahScreen.ESCROW_CONTRACT -> FellahScreen.WHOLESALER
    FellahScreen.CART -> FellahScreen.CART
    FellahScreen.ORDERS, FellahScreen.ORDER_TRACKING -> FellahScreen.ORDERS
    FellahScreen.PROFILE, FellahScreen.SUPPORT_CHAT -> FellahScreen.PROFILE
    else -> currentScreen
}

/**
 * Fixed 5-tab bottom navigation bar shared across all 12 Trader screens.
 */
@Composable
fun TraderBottomNavBar(
    currentScreen: FellahScreen,
    cartBadgeCount: Int,
    onSelectTab: (FellahScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val activeParent = traderParentTab(currentScreen)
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
            traderNavItems.forEach { item ->
                val selected = activeParent == item.screen
                val showBadge = item.screen == FellahScreen.CART && cartBadgeCount > 0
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
                                        text = if (cartBadgeCount > 99) "99+" else cartBadgeCount.toString(),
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
