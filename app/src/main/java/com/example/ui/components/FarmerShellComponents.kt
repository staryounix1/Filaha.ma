package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FellahScreen
import com.example.ui.theme.SecondaryContainerAmber

/**
 * Shared top app header for the isolated Farmer platform (matches html__13..html__17).
 */
@Composable
fun FarmerTopBar(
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
                        text = "بوابة الفلاح والتعاونيات",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            Box(contentAlignment = Alignment.Center) {
                IconButton(
                    onClick = onNotificationClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("farmer_notifications_button"),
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
}

private data class FarmerNavItem(
    val screen: FellahScreen,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val farmerNavItems = listOf(
    FarmerNavItem(FellahScreen.FARMER_HOME, "الرئيسية", Icons.Rounded.Home, Icons.Outlined.Home, "farmer_nav_home"),
    FarmerNavItem(FellahScreen.FARMER_CROPS, "محاصيلي", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, "farmer_nav_crops"),
    FarmerNavItem(FellahScreen.FARMER_ORDERS, "الطلبات", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "farmer_nav_orders"),
    FarmerNavItem(FellahScreen.FARMER_WALLET_TAB, "المحفظة", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "farmer_nav_wallet"),
    FarmerNavItem(FellahScreen.FARMER_ACCOUNT, "حسابي", Icons.Rounded.Person, Icons.Outlined.Person, "farmer_nav_account"),
)

/**
 * Shared 5-tab bottom navigation bar strictly for the Farmer platform.
 * Displays an amber unread badge on the الطلبات tab.
 */
@Composable
fun FarmerBottomNavBar(
    currentScreen: FellahScreen,
    newOrdersCount: Int,
    onSelectTab: (FellahScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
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
            farmerNavItems.forEach { item ->
                val selected = currentScreen == item.screen
                val showBadge = item.screen == FellahScreen.FARMER_ORDERS && newOrdersCount > 0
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
                                    modifier = Modifier
                                        .offset(x = (-10).dp, y = (-5).dp),
                                ) {
                                    Text(
                                        text = if (newOrdersCount > 99) "99+" else newOrdersCount.toString(),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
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
