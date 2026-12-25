package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.*
import com.example.state.formatMad
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.rememberUriImageBitmap
import java.util.Locale

private data class PromoPlan(
    val days: Int,
    val titleAr: String,
    val costMad: Double,
    val reachLabel: String,
    val popular: Boolean = false,
)

/**
 * Sheet #5: FarmerDashboardModalsSheet (_3) — 3 tabs: price, promote, crop details
 */
@Composable
fun FarmerDashboardModalsSheet(
    product: Product,
    walletBalanceMad: Double,
    initialTab: FarmerCropTab,
    onDismiss: () -> Unit,
    onSavePriceStock: (productId: String, newPrice: Double, newStockKg: Int) -> Unit,
    onPromoteCrop: (productName: String, days: Int, costMad: Double) -> Unit,
    onDeleteCrop: (productId: String) -> Unit,
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var priceInput by remember(product.id) { mutableStateOf(String.format(Locale.US, "%.2f", product.priceMad)) }
    var stockInput by remember(product.id) { mutableStateOf(product.stockKg.toString()) }

    val promoPlans = remember {
        listOf(
            PromoPlan(3, "3 أيام", 25.0, "ظهور معزز لـ +1,200 مشتري"),
            PromoPlan(7, "7 أيام", 50.0, "الأفضل مبيعاً • +3,500 مشتري", popular = true),
            PromoPlan(14, "14 يوماً", 85.0, "تغطية كاملة • +8,000 مشتري"),
        )
    }
    var selectedPlan by remember { mutableStateOf(promoPlans[1]) }

    FellahSheetContainer(
        onDismiss = onDismiss,
        topPills = {
            FellahSheetTabPills(
                items = FarmerCropTab.entries,
                selected = activeTab,
                labelProvider = { it.labelAr },
                onSelect = { activeTab = it },
            )
        },
    ) {
        when (activeTab) {
            FarmerCropTab.PRICE -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Edit,
                    title = "تعديل السعر والمخزون",
                    subtitle = product.nameAr,
                    onClose = onDismiss,
                )

                FellahSheetCard(backgroundColor = PrimarySoft, borderColor = PrimaryHarvest.copy(alpha = 0.25f)) {
                    FellahSheetInfoRow("السعر الحالي", "${formatMad(product.priceMad)} / ${product.unitAr}", valueColor = PrimaryHarvest)
                    FellahSheetInfoRow("الكمية المتوفرة حالياً", "${product.stockKg} كغ", valueBold = false)
                }

                OutlinedTextField(
                    value = priceInput,
                    onValueChange = { priceInput = it },
                    label = { Text("السعر الجديد (درهم / ${product.unitAr})") },
                    leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null, tint = PrimaryHarvest) },
                    shape = RoundedCornerShape(14.dp),
                    colors = fellahSheetFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = stockInput,
                    onValueChange = { stockInput = it },
                    label = { Text("الكمية المتوفرة (كغ)") },
                    leadingIcon = { Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = PrimaryHarvest) },
                    shape = RoundedCornerShape(14.dp),
                    colors = fellahSheetFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                FellahSheetFooterPair(
                    secondaryText = "إلغاء",
                    onSecondary = onDismiss,
                    primaryText = "حفظ التعديلات",
                    onPrimary = {
                        val p = priceInput.toDoubleOrNull() ?: product.priceMad
                        val s = stockInput.toIntOrNull() ?: product.stockKg
                        onSavePriceStock(product.id, p, s)
                    },
                    primaryIcon = Icons.Rounded.Save,
                )
            }

            FarmerCropTab.PROMOTE -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Campaign,
                    title = "ترويج المحصول",
                    subtitle = "اجعل محصولك يظهر في مقدمة السوق للمشترين",
                    onClose = onDismiss,
                    iconTint = SecondaryAmber,
                    iconBg = WarningSoft,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    promoPlans.forEach { plan ->
                        val picked = selectedPlan.days == plan.days
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (picked) PrimarySoft else SurfaceLightSheet,
                            border = BorderStroke(
                                width = if (picked) 1.5.dp else 1.dp,
                                color = if (picked) PrimaryHarvest else OutlineVariantSheet.copy(alpha = 0.6f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedPlan = plan },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                RadioButton(
                                    selected = picked,
                                    onClick = { selectedPlan = plan },
                                    colors = RadioButtonDefaults.colors(selectedColor = PrimaryHarvest),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(plan.titleAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                                        if (plan.popular) {
                                            Surface(color = WarningSoft, shape = RoundedCornerShape(999.dp)) {
                                                Text(
                                                    text = "الأكثر طلباً",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = OnWarningSoft,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(plan.reachLabel, style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
                                }
                                Text(
                                    text = "${plan.costMad.toInt()} درهم",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = PrimaryHarvest,
                                )
                            }
                        }
                    }
                }

                FellahSheetCard {
                    FellahSheetInfoRow("الرصيد المتاح بالمحفظة", formatMad(walletBalanceMad))
                    FellahSheetInfoRow("المبلغ المقتطع للترويج", "${selectedPlan.costMad.toInt()} درهم", valueColor = SecondaryAmber)
                    FellahSheetInfoRow("الرصيد بعد التفعيل", formatMad((walletBalanceMad - selectedPlan.costMad).coerceAtLeast(0.0)), valueColor = PrimaryHarvest)
                }

                FellahSheetPrimaryButton(
                    text = "تفعيل الترويج الآن",
                    icon = Icons.Rounded.Bolt,
                    onClick = { onPromoteCrop(product.nameAr, selectedPlan.days, selectedPlan.costMad) },
                )
            }

            FarmerCropTab.DETAILS -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Eco,
                    title = "تفاصيل المحصول",
                    subtitle = product.originAr,
                    onClose = onDismiss,
                    badgeText = "نشط",
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceLightSheet,
                    border = BorderStroke(1.dp, SurfaceContainerSheet),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val detailBmp = rememberUriImageBitmap(product.imageUri)
                        if (detailBmp != null) {
                            Image(
                                bitmap = detailBmp,
                                contentDescription = product.nameAr,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        } else {
                            Image(
                                painter = painterResource(product.imageRes),
                                contentDescription = product.nameAr,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(product.nameAr, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                            Text("${formatMad(product.priceMad)} / ${product.unitAr}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = PrimaryHarvest)
                            Text("المخزون: ${product.stockKg} كغ • تقييم ${product.rating}", style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
                        }
                    }
                }

                FellahSheetCard {
                    Text("وصف المحصول", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                    Text(
                        text = product.descriptionAr.ifBlank { "محصول فلاحي طازج عالي الجودة، مجني حديثاً ومطابق لمعايير السلامة الصحية ONSSA." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondarySheet,
                    )
                }

                FellahSheetFooterPair(
                    secondaryText = "حذف المحصول",
                    secondaryTextColor = ErrorRed,
                    onSecondary = { onDeleteCrop(product.id) },
                    primaryText = "تعديل",
                    onPrimary = { activeTab = FarmerCropTab.PRICE },
                    primaryIcon = Icons.Rounded.Edit,
                )
            }
        }
    }
}

/**
 * Sheet #6: WalletWithdrawSheet (fellah_market_5) — 4 interactive states: form, insufficient, minimum, success
 */
@Composable
fun WalletWithdrawSheet(
    availableBalanceMad: Double,
    initialTab: WithdrawStateTab,
    onDismiss: () -> Unit,
    onConfirmWithdraw: (amountMad: Double, methodLabel: String, destinationRef: String) -> Unit,
) {
    var activeTab by remember(initialTab) { mutableStateOf(if (initialTab == WithdrawStateTab.SUCCESS) WithdrawStateTab.FORM else initialTab) }
    var submittedRef by remember { mutableStateOf("") }
    var amountInput by remember {
        mutableStateOf(
            when (initialTab) {
                WithdrawStateTab.INSUFFICIENT -> String.format(Locale.US, "%.0f", availableBalanceMad + 2500)
                WithdrawStateTab.MINIMUM -> "50"
                else -> "1500"
            }
        )
    }
    var selectedMethod by remember { mutableStateOf("تحويل بنكي (RIB)") }
    var destinationInput by remember { mutableStateOf("007 780 0004512000308841 22") }

    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0

    FellahSheetContainer(onDismiss = onDismiss) {
        if (activeTab == WithdrawStateTab.SUCCESS) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(PrimarySoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = PrimaryHarvest, modifier = Modifier.size(44.dp))
                }
                Text(
                    text = "تم إرسال طلب السحب بنجاح",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimarySheet,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "سيتم تحويل مبلغ ${formatMad(if (parsedAmount > 0) parsedAmount else 1500.0)} عبر $selectedMethod خلال 24 ساعة عمل.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondarySheet,
                    textAlign = TextAlign.Center,
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceLowSheet,
                    border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("المرجع:", style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                submittedRef.ifBlank { "#WD-${System.currentTimeMillis() % 100000}" },
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = PrimaryHarvest,
                            )
                        }
                    }
                }
                FellahSheetPrimaryButton(text = "العودة للمحفظة", onClick = onDismiss)
            }
        } else {
            FellahSheetHeader(
                icon = Icons.Rounded.AccountBalanceWallet,
                title = "سحب الأرباح",
                subtitle = "الرصيد القابل للسحب: ${formatMad(availableBalanceMad)}",
                onClose = onDismiss,
            )

            if (activeTab == WithdrawStateTab.INSUFFICIENT || parsedAmount > availableBalanceMad) {
                FellahSheetAlertBanner(
                    icon = Icons.Rounded.ErrorOutline,
                    title = "الرصيد غير كافٍ",
                    message = "المبلغ المطلوب يتجاوز رصيدك المتاح حالياً (${formatMad(availableBalanceMad)}).",
                    containerColor = ErrorContainerLight,
                    contentColor = OnErrorContainerDark,
                )
            } else if (activeTab == WithdrawStateTab.MINIMUM || (parsedAmount in 0.01..99.99)) {
                FellahSheetAlertBanner(
                    icon = Icons.Rounded.WarningAmber,
                    title = "أقل من الحد الأدنى للسحب",
                    message = "الحد الأدنى المسموح به لطلب السحب هو 100.00 درهم مغربي.",
                    containerColor = WarningSoft,
                    contentColor = OnWarningSoft,
                )
            }

            OutlinedTextField(
                value = amountInput,
                onValueChange = {
                    amountInput = it
                    activeTab = WithdrawStateTab.FORM
                },
                label = { Text("المبلغ المطلوب سحبه (درهم)") },
                leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null, tint = PrimaryHarvest) },
                isError = activeTab == WithdrawStateTab.INSUFFICIENT || parsedAmount > availableBalanceMad,
                shape = RoundedCornerShape(14.dp),
                colors = fellahSheetFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            Text("طريقة الاستلام (بنك أو وكالة تحويل)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "تحويل بنكي (RIB)" to Icons.Rounded.AccountBalance,
                    "كاش بلوس (CashPlus)" to Icons.Rounded.Storefront,
                    "وفاكاش (WafaCash)" to Icons.Rounded.LocalAtm,
                ).forEach { (method, icon) ->
                    val picked = selectedMethod == method
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (picked) PrimarySoft else SurfaceLightSheet,
                        border = BorderStroke(
                            width = if (picked) 1.5.dp else 1.dp,
                            color = if (picked) PrimaryHarvest else OutlineVariantSheet.copy(alpha = 0.6f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 68.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectedMethod = method
                                destinationInput = if (method.contains("RIB")) {
                                    "007 780 0004512000308841 22"
                                } else {
                                    "CIN: J449120"
                                }
                            }
                            .testTag("withdraw_method_${method.hashCode()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(icon, contentDescription = null, tint = if (picked) PrimaryHarvest else TextSecondarySheet, modifier = Modifier.size(20.dp))
                            Text(
                                text = method,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (picked) PrimaryHarvest else TextPrimarySheet,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = destinationInput,
                onValueChange = { destinationInput = it },
                label = {
                    Text(
                        if (selectedMethod.contains("RIB")) "رقم الحساب البنكي (RIB)"
                        else "رقم البطاقة الوطنية (CIN) لاستلام الكود"
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fellahSheetFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("withdraw_destination_input"),
            )

            FellahSheetPrimaryButton(
                text = "تأكيد طلب السحب",
                icon = Icons.Rounded.NorthEast,
                onClick = {
                    when {
                        parsedAmount > availableBalanceMad -> activeTab = WithdrawStateTab.INSUFFICIENT
                        parsedAmount < 100.0 -> activeTab = WithdrawStateTab.MINIMUM
                        else -> {
                            submittedRef = "#WD-${System.currentTimeMillis() % 100000}"
                            onConfirmWithdraw(parsedAmount, selectedMethod, destinationInput.trim())
                            activeTab = WithdrawStateTab.SUCCESS
                        }
                    }
                },
            )
        }
    }
}

/**
 * Sheet #7: AddCropModalsSheet (fellah_market_2) — 3 tabs: preview, publish, delete
 */
@Composable
fun AddCropModalsSheet(
    draft: PendingCropDraft,
    initialTab: AddCropTab,
    isPublishing: Boolean = false,
    onDismiss: () -> Unit,
    onConfirmPublish: (PendingCropDraft) -> Unit,
    onConfirmDeleteDraft: () -> Unit,
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    val previewImg = when (draft.categoryId) {
        "honey" -> R.drawable.img_prod_honey
        "crops" -> R.drawable.img_prod_grains
        "seeds" -> R.drawable.img_prod_seeds
        "equipment", "tools" -> R.drawable.img_prod_irrigation
        else -> R.drawable.img_prod_tomatoes
    }
    val photoCount = if (draft.imageUris.isNotEmpty()) draft.imageUris.size else if (!draft.imageUri.isNullOrBlank()) 1 else 0

    FellahSheetContainer(
        onDismiss = { if (!isPublishing) onDismiss() },
        topPills = {
            FellahSheetTabPills(
                items = AddCropTab.entries,
                selected = activeTab,
                labelProvider = { it.labelAr },
                onSelect = { if (!isPublishing) activeTab = it },
            )
        },
    ) {
        when (activeTab) {
            AddCropTab.PREVIEW -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Visibility,
                    title = "معاينة المحصول",
                    subtitle = "هكذا سيظهر إعلانك للمشترين في السوق",
                    onClose = { if (!isPublishing) onDismiss() },
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceLowest,
                    border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                        ) {
                            val draftBmp = rememberUriImageBitmap(draft.imageUri ?: draft.imageUris.firstOrNull())
                            if (draftBmp != null) {
                                Image(
                                    bitmap = draftBmp,
                                    contentDescription = draft.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Image(
                                    painter = painterResource(previewImg),
                                    contentDescription = draft.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Surface(
                                color = PrimaryHarvest,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .padding(12.dp)
                                    .align(Alignment.TopStart),
                            ) {
                                Text(
                                    text = draft.harvestDate.ifBlank { "جديد" },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SurfaceLowest,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            if (photoCount > 0) {
                                Surface(
                                    color = SurfaceLowest.copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.padding(12.dp).align(Alignment.BottomEnd),
                                ) {
                                    Text(
                                        text = "$photoCount صور مرفقة",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = PrimaryHarvest,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(draft.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${formatMad(draft.priceMad)} / ${draft.unitAr}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = PrimaryHarvest)
                                Text("المتوفر: ${draft.quantityKg} ${draft.unitAr}", style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
                            }
                            if (draft.wholesalePriceMad != null && draft.wholesalePriceMad > 0) {
                                Text("سعر الجملة: ${formatMad(draft.wholesalePriceMad)} / ${draft.unitAr}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest)
                            }
                            Text("${draft.qualityGrade} • أقل طلب: ${draft.minOrderQty} ${draft.unitAr}", style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
                            Text("المنطقة: ${draft.region} • ${draft.deliveryOption}", style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
                        }
                    }
                }

                FellahSheetFooterPair(
                    secondaryText = "تعديل",
                    onSecondary = onDismiss,
                    primaryText = "متابعة للنشر",
                    onPrimary = { activeTab = AddCropTab.PUBLISH },
                    primaryIcon = Icons.Rounded.Publish,
                )
            }

            AddCropTab.PUBLISH -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.TaskAlt,
                    title = "تأكيد النشر",
                    subtitle = if (isPublishing) "جاري رفع الصور وحفظ المحصول في Supabase..." else "هل أنت جاهز لإتاحة المحصول للمشترين الآن؟",
                    onClose = { if (!isPublishing) onDismiss() },
                )

                FellahSheetCard(backgroundColor = PrimarySoft, borderColor = PrimaryHarvest.copy(alpha = 0.2f)) {
                    FellahSheetInfoRow("اسم المحصول", draft.name)
                    FellahSheetInfoRow("السعر", "${formatMad(draft.priceMad)} / ${draft.unitAr}", valueColor = PrimaryHarvest)
                    if (draft.wholesalePriceMad != null && draft.wholesalePriceMad > 0) {
                        FellahSheetInfoRow("سعر الجملة", "${formatMad(draft.wholesalePriceMad)} / ${draft.unitAr}")
                    }
                    FellahSheetInfoRow("الكمية / أقل طلب", "${draft.quantityKg} ${draft.unitAr} (أقل طلب: ${draft.minOrderQty})")
                    FellahSheetInfoRow("الجودة والجني", "${draft.qualityGrade} • ${draft.harvestDate}", valueBold = false)
                    FellahSheetInfoRow("المنطقة والتوصيل", "${draft.region} • ${draft.deliveryOption}", valueBold = false)
                    FellahSheetInfoRow(
                        "الصور المرفقة",
                        if (photoCount > 0) "$photoCount صورة (ستُرفع سحابياً)" else "بدون صورة (صورة افتراضية)",
                    )
                    val onssaText = when {
                        !draft.hasOnssa -> "غير مرفقة"
                        draft.onssaCertNumber.isNotBlank() -> "معتمد • ${draft.onssaCertNumber}"
                        else -> "معتمد ✓"
                    }
                    FellahSheetInfoRow("شهادة ONSSA", onssaText, valueColor = if (draft.hasOnssa) PrimaryHarvest else TextSecondarySheet)
                }

                if (isPublishing) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = PrimaryHarvest)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("جاري الرفع إلى Supabase Storage...", style = MaterialTheme.typography.labelLarge, color = PrimaryHarvest)
                    }
                } else {
                    FellahSheetFooterPair(
                        secondaryText = "تراجع",
                        onSecondary = onDismiss,
                        primaryText = "نعم، نشر الآن",
                        onPrimary = { onConfirmPublish(draft) },
                        primaryIcon = Icons.Rounded.Check,
                    )
                }
            }

            AddCropTab.DELETE -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.DeleteForever,
                    title = "تأكيد حذف المسودة",
                    subtitle = "لا يمكن التراجع عن هذا الإجراء بعد التنفيذ",
                    onClose = onDismiss,
                    iconTint = ErrorRed,
                    iconBg = ErrorContainerLight,
                )

                FellahSheetAlertBanner(
                    icon = Icons.Rounded.WarningAmber,
                    title = "سيتم حذف جميع بيانات المحصول المدخلة",
                    message = "إذا كنت تريد تعديل السعر أو الكمية فقط، اضغط «لا، إبقاء».",
                    containerColor = ErrorContainerLight,
                    contentColor = OnErrorContainerDark,
                )

                FellahSheetFooterPair(
                    secondaryText = "لا، إبقاء",
                    onSecondary = onDismiss,
                    primaryText = "نعم، حذف",
                    onPrimary = onConfirmDeleteDraft,
                    primaryColor = ErrorRed,
                    primaryIcon = Icons.Rounded.DeleteOutline,
                )
            }
        }
    }
}
