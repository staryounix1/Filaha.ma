package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BadgeStyle
import com.example.model.FellahScreen
import com.example.model.Product
import com.example.state.formatMad
import com.example.ui.i18n.LocalFellahStrings
import com.example.ui.theme.*
import com.example.util.rememberUriImageBitmap

@Composable
fun FellahTopHeader(
    subtitle: String = "معاً نحو فلاحة أفضل",
    unreadNotifications: Int = 2,
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalFellahStrings.current
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = cs.surfaceContainerLowest.copy(alpha = 0.96f),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(FarmGreenPrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Agriculture,
                        contentDescription = s.appTitle,
                        tint = SurfaceLowest,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = s.appTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.primary,
                        maxLines = 1,
                    )
                    Text(
                        text = if (subtitle == "معاً نحو فلاحة أفضل") s.appTagline else subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.TopEnd) {
                    IconButton(
                        onClick = onNotificationClick,
                        modifier = Modifier.testTag("header_notifications_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SurfaceLow)
                                .border(1.dp, CardBorderSage, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "الإشعارات",
                                tint = OnSurfaceCharcoal,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (unreadNotifications > 0) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp, end = 6.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(CrimsonBadge),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = unreadNotifications.toString(),
                                color = SurfaceLowest,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onProfileClick,
                    modifier = Modifier.testTag("header_profile_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(FarmGreenPrimary.copy(alpha = 0.1f))
                            .border(1.dp, FarmGreenPrimary.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "حسابي",
                            tint = FarmGreenPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FellahSubHeader(
    title: String,
    onBack: () -> Unit,
    actionIcon: ImageVector? = null,
    actionDescription: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = cs.surfaceContainerLowest,
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("sub_header_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = LocalFellahStrings.current.back,
                    tint = cs.onSurface,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            if (actionIcon != null && onAction != null) {
                IconButton(
                    onClick = onAction,
                    modifier = Modifier.testTag("sub_header_action_button"),
                ) {
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = actionDescription ?: "إجراء",
                        tint = cs.primary,
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }
    }
}

@Composable
fun FellahSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "ابحث عن منتج أو خدمة...",
    onFilterClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val s = LocalFellahStrings.current
    val cs = MaterialTheme.colorScheme
    val displayPlaceholder = if (placeholder == "ابحث عن منتج أو خدمة...") s.searchPlaceholder else placeholder
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = FarmGreenAction.copy(alpha = 0.08f),
                spotColor = FarmGreenAction.copy(alpha = 0.08f),
            ),
        shape = RoundedCornerShape(999.dp),
        color = cs.surfaceContainerLowest.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = displayPlaceholder,
                tint = cs.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = displayPlaceholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                    cursorBrush = SolidColor(cs.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "مسح البحث",
                        tint = OutlineSage,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            IconButton(
                onClick = onFilterClick,
                modifier = Modifier.testTag("search_filter_button"),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(FarmGreenPrimary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "تصفية",
                        tint = FarmGreenPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

private data class NavTab(
    val screen: FellahScreen,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val tag: String,
)

@Composable
fun FellahBottomNavBar(
    currentScreen: FellahScreen,
    cartBadgeCount: Int,
    onSelectTab: (FellahScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalFellahStrings.current
    val cs = MaterialTheme.colorScheme
    val tabs = listOf(
        NavTab(FellahScreen.HOME, s.navHome, Icons.Outlined.Home, Icons.Rounded.Home, "nav_home"),
        NavTab(FellahScreen.CATALOG, s.navCatalog, Icons.Outlined.GridView, Icons.Rounded.GridView, "nav_catalog"),
        NavTab(FellahScreen.CART, s.navCart, Icons.Outlined.ShoppingCart, Icons.Rounded.ShoppingCart, "nav_cart"),
        NavTab(FellahScreen.ORDERS, s.navOrders, Icons.Outlined.ReceiptLong, Icons.Rounded.ReceiptLong, "nav_orders"),
        NavTab(FellahScreen.PROFILE, s.navProfile, Icons.Outlined.AccountCircle, Icons.Rounded.AccountCircle, "nav_profile"),
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = cs.surfaceContainerLowest.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .heightIn(min = 64.dp)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val isSelected = currentScreen == tab.screen
                val tint = if (isSelected) cs.primary else cs.onSurfaceVariant
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTab(tab.screen) }
                        .padding(vertical = 4.dp)
                        .testTag(tab.tag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isSelected) FarmGreenAction.copy(alpha = 0.12f) else Color.Transparent)
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        if (tab.screen == FellahScreen.CART && cartBadgeCount > 0) {
                            Box(
                                modifier = Modifier
                                    .offset(x = (-6).dp, y = (-2).dp)
                                    .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                    .clip(CircleShape)
                                    .background(CrimsonBadge)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (cartBadgeCount > 99) "99+" else cartBadgeCount.toString(),
                                    color = SurfaceLowest,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = tint,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun ProductBadgePill(
    text: String,
    style: BadgeStyle,
    modifier: Modifier = Modifier,
) {
    val bgColor = when (style) {
        BadgeStyle.DISCOUNT -> HarvestGold
        BadgeStyle.NEW -> FarmGreenBright
        BadgeStyle.BEST_SELLER -> FarmGreenContainer
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = SurfaceLowest,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
    }
}

@Composable
fun FellahProductCard(
    product: Product,
    isFavorite: Boolean,
    onProductClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalFellahStrings.current
    val cs = MaterialTheme.colorScheme
    val pickedBmp = rememberUriImageBitmap(product.imageUri)
    Surface(
        modifier = modifier
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = FarmGreenAction.copy(alpha = 0.06f),
                spotColor = FarmGreenAction.copy(alpha = 0.06f),
            )
            .clickable { onProductClick() }
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.08f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.surfaceContainerLow),
            ) {
                if (pickedBmp != null) {
                    Image(
                        bitmap = pickedBmp,
                        contentDescription = product.nameAr,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Image(
                        painter = painterResource(id = product.imageRes),
                        contentDescription = product.nameAr,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (product.badgeText != null) {
                    ProductBadgePill(
                        text = product.badgeText,
                        style = product.badgeStyle,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    )
                }
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .testTag("fav_${product.id}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(SurfaceLowest.copy(alpha = 0.9f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "مفضلة",
                            tint = if (isFavorite) CrimsonBadge else OutlineSage,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = product.nameAr,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = OnSurfaceCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = product.subtitleAr,
                style = MaterialTheme.typography.labelSmall,
                color = OutlineSage,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "${if (product.priceMad % 1.0 == 0.0) product.priceMad.toInt() else product.priceMad} د.م/${product.unitAr}",
                    style = MaterialTheme.typography.labelLarge,
                    color = FarmGreenPrimary,
                    maxLines = 1,
                )
                if (product.originalPriceMad != null) {
                    Text(
                        text = formatMad(product.originalPriceMad),
                        style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                        color = OutlineSage,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onAddToCart,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
                    .testTag("add_cart_${product.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddShoppingCart,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = s.addToCart,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun QuantityStepper(
    quantity: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    allowTrashOnOne: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = SurfaceLow,
        border = BorderStroke(1.dp, CardBorderSage),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 2.dp),
        ) {
            IconButton(
                onClick = onDecrement,
                modifier = Modifier.size(36.dp).minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = if (allowTrashOnOne && quantity <= 1) Icons.Outlined.DeleteOutline else Icons.Rounded.Remove,
                    contentDescription = "إنقاص الكمية",
                    tint = if (allowTrashOnOne && quantity <= 1) CrimsonBadge else FarmGreenPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = quantity.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = OnSurfaceCharcoal,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            IconButton(
                onClick = onIncrement,
                modifier = Modifier.size(36.dp).minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "زيادة الكمية",
                    tint = FarmGreenPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
fun VerifiedFarmChip(
    text: String = "معتمد",
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = FarmGreenPrimary.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, FarmGreenPrimary.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = EmeraldVerified,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = FarmGreenPrimary,
                maxLines = 1,
            )
        }
    }
}
