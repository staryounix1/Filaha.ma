package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BuildCircle
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AdminUserAccountStatus
import com.example.model.MoroccanRegions
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.OnWarningSoft
import com.example.ui.theme.OutlineVariantSheet
import com.example.ui.theme.PrimaryHarvest
import com.example.ui.theme.PrimarySoft
import com.example.ui.theme.SurfaceLightSheet
import com.example.ui.theme.TextPrimarySheet
import com.example.ui.theme.TextSecondarySheet
import com.example.ui.theme.WarningSoft

@Composable
fun PlatformMaintenanceScreen(
    onRetrySync: () -> Unit,
) {
    GuardMessageScaffold(
        icon = Icons.Outlined.BuildCircle,
        iconTint = OnWarningSoft,
        iconBg = WarningSoft,
        title = "المنصة في وضع الصيانة المؤقت",
        body = "نجري تحديثات سريعة لتحسين خدمات فلاح ماركت عبر جميع جهات المملكة. سنعود للعمل قريباً.",
        primaryButtonLabel = "إعادة التحقق",
        primaryTag = "maintenance_retry_button",
        onPrimaryClick = onRetrySync,
        secondaryButtonLabel = null,
        onSecondaryClick = null,
    )
}

@Composable
fun AccountRestrictedScreen(
    status: AdminUserAccountStatus,
    reasonAr: String,
    onSignOut: () -> Unit,
    onRetrySync: () -> Unit,
) {
    val title = if (status == AdminUserAccountStatus.BANNED) {
        "تم حظر هذا الحساب"
    } else {
        "هذا الحساب معلق مؤقتاً"
    }
    val defaultReason = if (status == AdminUserAccountStatus.BANNED) {
        "تم حظر الحساب من طرف إدارة فلاح ماركت لمخالفة شروط الاستخدام."
    } else {
        "تم تعليق الحساب مؤقتاً لحين مراجعة الإدارة."
    }
    GuardMessageScaffold(
        icon = Icons.Outlined.Block,
        iconTint = Color(0xFF991B1B),
        iconBg = Color(0xFFFEE2E2),
        title = title,
        body = reasonAr.ifBlank { defaultReason },
        primaryButtonLabel = "تحديث الحالة",
        primaryTag = "account_restricted_refresh_button",
        onPrimaryClick = onRetrySync,
        secondaryButtonLabel = "تسجيل الخروج",
        onSecondaryClick = onSignOut,
    )
}

@Composable
fun FeaturePausedScreen(
    featureTitleAr: String,
    onBack: () -> Unit,
) {
    GuardMessageScaffold(
        icon = Icons.Outlined.PauseCircleOutline,
        iconTint = PrimaryHarvest,
        iconBg = PrimarySoft,
        title = "خدمة $featureTitleAr متوقفة مؤقتاً",
        body = "تم تعطيل هذه الوحدة مؤقتاً من مركز قيادة فلاح ماركت للصيانة أو التحديث. يمكنك العودة واستخدام باقي الخدمات.",
        primaryButtonLabel = "العودة",
        primaryTag = "feature_paused_back_button",
        onPrimaryClick = onBack,
        secondaryButtonLabel = null,
        onSecondaryClick = null,
    )
}

@Composable
private fun GuardMessageScaffold(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    body: String,
    primaryButtonLabel: String,
    primaryTag: String,
    onPrimaryClick: () -> Unit,
    secondaryButtonLabel: String?,
    onSecondaryClick: (() -> Unit)?,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceLightSheet)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, OutlineVariantSheet.copy(alpha = 0.6f), RoundedCornerShape(24.dp)),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    text = title,
                    fontFamily = CairoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = TextPrimarySheet,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = body,
                    fontFamily = CairoFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = TextSecondarySheet,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onPrimaryClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag(primaryTag),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = primaryButtonLabel,
                        fontFamily = CairoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }
                if (secondaryButtonLabel != null && onSecondaryClick != null) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onSecondaryClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("guard_secondary_button"),
                    ) {
                        Text(
                            text = secondaryButtonLabel,
                            fontFamily = CairoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimarySheet,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NationalRegionFilterRow(
    selectedRegion: String,
    onSelectRegion: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(MoroccanRegions.filterOptions) { region ->
            val selected = selectedRegion == region
            Surface(
                shape = RoundedCornerShape(50),
                color = if (selected) PrimaryHarvest else Color.White,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .border(
                        width = 1.dp,
                        color = if (selected) PrimaryHarvest else OutlineVariantSheet,
                        shape = RoundedCornerShape(50),
                    )
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelectRegion(region) }
                    .testTag("region_chip_$region"),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = region,
                        fontFamily = CairoFontFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 12.sp,
                        color = if (selected) Color.White else TextPrimarySheet,
                    )
                }
            }
        }
    }
}
