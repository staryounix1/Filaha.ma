package com.example.ui.sheets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.state.formatMad
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.exportOrderInvoicePdf
import com.example.util.shareOrderInvoiceText
import java.util.Locale

private enum class PaymentOption(val titleAr: String, val subtitleAr: String, val icon: ImageVector) {
    COD("الدفع عند الاستلام", "نقداً للموزع عند استلام الطلب", Icons.Rounded.Payments),
    CARD("بطاقة بنكية (CMI)", "•••• 4829 بطاقة محفوظة / بوابة CMI", Icons.Rounded.CreditCard),
    BANK("تحويل بنكي (RIB)", "RIB: 230 810 00451290001234 88", Icons.Rounded.AccountBalance),
    AGENCY("كاش بلوس / وفاكاش", "أدخل رمز التحويل (Code de transfert)", Icons.Rounded.Store),
}

/**
 * Sheet #1: CheckoutPaymentSheet (fellah_market_7)
 */
@Composable
fun CheckoutPaymentSheet(
    cartItems: List<CartItem>,
    savedCards: List<SavedPaymentCard> = emptyList(),
    deliveryFeeMad: Double,
    discountMad: Double,
    totalMad: Double,
    defaultAddress: String,
    onDismiss: () -> Unit,
    onConfirmOrder: (paymentLabel: String, address: String) -> Unit,
    onConfirmOrderDetailed: ((paymentLabel: String, address: String, term: PaymentTermOption, receiptUri: String?, refCode: String?) -> Unit)? = null,
    onCopied: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedPayment by remember { mutableStateOf(PaymentOption.COD) }
    var selectedTerm by remember { mutableStateOf(PaymentTermOption.CASH_COD) }
    var transferRefCode by remember { mutableStateOf("") }
    var receiptUri by remember { mutableStateOf<String?>(null) }
    var deliveryAddress by remember { mutableStateOf(defaultAddress) }
    val selectedItems = cartItems.filter { it.selected }
    val primaryCard = savedCards.firstOrNull { it.isPrimary } ?: savedCards.firstOrNull()
    val displayTotal = totalMad
    val displayFee = deliveryFeeMad

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) receiptUri = uri.toString()
    }

    FellahSheetContainer(onDismiss = onDismiss) {
        FellahSheetHeader(
            icon = Icons.Rounded.VerifiedUser,
            title = "إتمام الطلب والدفع الآمن",
            subtitle = "راجع طلبك واختر وسيلة الدفع المناسبة",
            onClose = onDismiss,
        )

        FellahSheetCard {
            Text(
                text = "ملخص الطلب (${selectedItems.size} منتجات)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimarySheet,
            )
            if (selectedItems.isNotEmpty()) {
                selectedItems.forEach { item ->
                    FellahSheetInfoRow(
                        label = "${item.product.nameAr} × ${item.quantity}",
                        value = formatMad(item.product.priceMad * item.quantity),
                        valueBold = false,
                    )
                }
            } else {
                Text(
                    text = "لا توجد منتجات محددة في السلة حالياً.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorRed,
                )
            }
            HorizontalDivider(color = OutlineVariantSheet.copy(alpha = 0.5f))
            FellahSheetInfoRow("رسوم التوصيل", if (displayFee == 0.0) "مجاني" else formatMad(displayFee))
            if (discountMad > 0) {
                FellahSheetInfoRow("الخصم", "-${formatMad(discountMad)}", valueColor = PrimaryHarvest)
            }
            FellahSheetInfoRow(
                label = "الإجمالي المستحق",
                value = String.format(Locale.US, "%.2f درهم", displayTotal),
                valueColor = PrimaryHarvest,
            )
        }

        Text(
            text = "وسيلة الدفع",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimarySheet,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PaymentOption.entries.forEach { option ->
                val isSelected = selectedPayment == option
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) PrimarySoft else SurfaceLightSheet,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) PrimaryHarvest else OutlineVariantSheet.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedPayment = option },
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedPayment = option },
                                colors = RadioButtonDefaults.colors(selectedColor = PrimaryHarvest),
                            )
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) SurfaceLowest else SurfaceContainerSheet),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(option.icon, contentDescription = null, tint = PrimaryHarvest, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.titleAr,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimarySheet,
                                )
                                Text(
                                    text = when {
                                        option == PaymentOption.BANK -> "التحويل إلى الحساب الرسمي للمنصة"
                                        option == PaymentOption.CARD && primaryCard != null -> "${primaryCard.brand} •••• ${primaryCard.last4} (${primaryCard.expiry})"
                                        option == PaymentOption.CARD -> "لم يتم حفظ بطاقة بعد (يمكنك إضافتها من حسابك)"
                                        else -> option.subtitleAr
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondarySheet,
                                )
                            }
                        }

                        if (option == PaymentOption.BANK && isSelected) {
                            val rib = "230 810 00451290001234 88"
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceLowest,
                                border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = rib,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 11.sp,
                                            ),
                                            color = TextPrimarySheet,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            copyToClipboard(context, "RIB", rib)
                                            onCopied("تم نسخ رقم الحساب البنكي RIB")
                                        },
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ RIB", modifier = Modifier.size(16.dp), tint = PrimaryHarvest)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("نسخ", color = PrimaryHarvest, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("checkout_upload_receipt_button"),
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (receiptUri == null) "إرفاق وصل التحويل البنكي" else "تم إرفاق الوصل ✓")
                            }
                        }
                        if (option == PaymentOption.AGENCY && isSelected) {
                            OutlinedTextField(
                                value = transferRefCode,
                                onValueChange = { transferRefCode = it },
                                label = { Text("رمز التحويل (Code de transfert)") },
                                placeholder = { Text("مثال: CP-847291") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = fellahSheetFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("checkout_transfer_ref_input"),
                            )
                        }
                        if (option == PaymentOption.CARD && isSelected) {
                            Text(
                                text = "ملاحظة: المعالجة البنكية المباشرة عبر CMI تتطلب تفعيل مفاتيح التاجر في السيرفر؛ حالياً يُسجل الطلب بانتظار تأكيد الدفع.",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnWarningSoft,
                            )
                        }
                    }
                }
            }
        }

        // B2B Deferred Invoice Payment Terms (Strictly no interest / no loans)
        Text(
            text = "شروط الفوترة المهنية B2B (بدون فوائد)",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimarySheet,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PaymentTermOption.entries.forEach { term ->
                FilterChip(
                    selected = selectedTerm == term,
                    onClick = { selectedTerm = term },
                    label = { Text(term.labelAr) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("checkout_term_${term.name.lowercase()}"),
                )
            }
        }
        Text(
            text = selectedTerm.subtitleAr,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondarySheet,
        )

        OutlinedTextField(
            value = deliveryAddress,
            onValueChange = { deliveryAddress = it },
            label = { Text("عنوان التوصيل") },
            leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = PrimaryHarvest) },
            shape = RoundedCornerShape(14.dp),
            colors = fellahSheetFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("checkout_address_input"),
        )

        FellahSheetPrimaryButton(
            text = "تأكيد الطلب • ${String.format(Locale.US, "%.2f درهم", displayTotal)}",
            onClick = {
                val combinedLabel = if (selectedTerm == PaymentTermOption.CASH_COD) {
                    selectedPayment.titleAr
                } else {
                    "${selectedPayment.titleAr} • ${selectedTerm.labelAr}"
                }
                if (onConfirmOrderDetailed != null) {
                    onConfirmOrderDetailed(combinedLabel, deliveryAddress, selectedTerm, receiptUri, transferRefCode.ifBlank { null })
                } else {
                    onConfirmOrder(combinedLabel, deliveryAddress)
                }
            },
            icon = Icons.Rounded.CheckCircle,
            enabled = selectedItems.isNotEmpty(),
            testTag = "checkout_confirm_button",
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = PrimaryHarvest, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "معاملة آمنة ومحمية 100% عبر فلاح ماركت",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondarySheet,
            )
        }
    }
}

/**
 * Sheet #2: OrdersModalsSheet (fellah_market_1) — 3 tabs: invoice, rate, cancel
 */
@Composable
fun OrdersModalsSheet(
    order: FellahOrder,
    initialTab: OrdersModalTab,
    onDismiss: () -> Unit,
    onRateOrder: (orderId: String, rating: Int, comment: String) -> Unit,
    onCancelOrder: (orderId: String, reason: String) -> Unit,
    onActionMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var rating by remember { mutableIntStateOf(order.ratingGiven ?: 5) }
    val quickTags = listOf("جودة عالية", "توصيل سريع", "تغليف ممتاز")
    var selectedTags by remember { mutableStateOf(setOf("جودة عالية")) }
    var comment by remember { mutableStateOf("") }
    val cancelReasons = listOf(
        "تأخر موعد التوصيل عن المتوقع",
        "أرغب في تعديل المنتجات أو العنوان",
        "تم الطلب عن طريق الخطأ",
        "سبب آخر",
    )
    var selectedReason by remember { mutableStateOf(cancelReasons.first()) }

    val ratingLabel = when (rating) {
        1 -> "سيء جداً"
        2 -> "ضعيف"
        3 -> "متوسط"
        4 -> "جيد جداً"
        else -> "ممتاز"
    }

    FellahSheetContainer(
        onDismiss = onDismiss,
        topPills = {
            FellahSheetTabPills(
                items = OrdersModalTab.entries,
                selected = activeTab,
                labelProvider = { it.labelAr },
                onSelect = { activeTab = it },
            )
        },
    ) {
        when (activeTab) {
            OrdersModalTab.INVOICE -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "تفاصيل الفاتورة",
                    subtitle = "رقم الطلب ${order.id} • ${order.dateLabel}",
                    onClose = onDismiss,
                )

                FellahSheetCard {
                    FellahSheetInfoRow("البائع / التعاونية", order.sellerAr)
                    FellahSheetInfoRow("رقم الطلب", order.id, mono = true)
                    FellahSheetInfoRow("وسيلة الدفع", order.paymentLabel, valueBold = false)
                }

                FellahSheetCard(backgroundColor = SurfaceLowest, borderColor = OutlineVariantSheet.copy(alpha = 0.6f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("المنتج", style = MaterialTheme.typography.labelMedium, color = TextSecondarySheet, modifier = Modifier.weight(1.4f))
                        Text("الكمية", style = MaterialTheme.typography.labelMedium, color = TextSecondarySheet, modifier = Modifier.weight(0.8f), textAlign = TextAlign.Center)
                        Text("السعر", style = MaterialTheme.typography.labelMedium, color = TextSecondarySheet, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
                    }
                    HorizontalDivider(color = SurfaceContainerSheet)
                    if (order.items.isNotEmpty()) {
                        order.items.forEach { item ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(item.nameAr, style = MaterialTheme.typography.bodyMedium, color = TextPrimarySheet, modifier = Modifier.weight(1.4f))
                                Text(item.qtyLabel, style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet, modifier = Modifier.weight(0.8f), textAlign = TextAlign.Center)
                                Text(formatMad(order.subtotalMad / order.items.size.coerceAtLeast(1)), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
                            }
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(order.itemsSummaryAr, style = MaterialTheme.typography.bodyMedium, color = TextPrimarySheet, modifier = Modifier.weight(1.4f))
                            Text(order.itemsCountLabel, style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet, modifier = Modifier.weight(0.8f), textAlign = TextAlign.Center)
                            Text(formatMad(order.subtotalMad), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
                        }
                    }
                    HorizontalDivider(color = SurfaceContainerSheet)
                    val tva = (order.subtotalMad * 0.07)
                    FellahSheetInfoRow("المجموع الفرعي", formatMad(order.subtotalMad), valueBold = false)
                    FellahSheetInfoRow("رسوم التوصيل", formatMad(order.deliveryFeeMad), valueBold = false)
                    FellahSheetInfoRow("الضريبة (TVA)", String.format(Locale.US, "%.2f د.م", tva), valueBold = false)
                    HorizontalDivider(color = OutlineVariantSheet.copy(alpha = 0.6f))
                    FellahSheetInfoRow(
                        label = "الإجمالي المدفوع",
                        value = if (order.totalMad > 0) String.format(Locale.US, "%.2f درهم", order.totalMad) else "70.60 درهم",
                        valueColor = PrimaryHarvest,
                    )
                }

                FellahSheetFooterPair(
                    secondaryText = "مشاركة",
                    onSecondary = {
                        shareOrderInvoiceText(context, order)
                        onDismiss()
                    },
                    primaryText = "تحميل الفاتورة",
                    onPrimary = {
                        val file = exportOrderInvoicePdf(context, order)
                        onActionMessage(
                            if (file != null) "تم إنشاء ومشاركة فاتورة PDF للطلب ${order.id}"
                            else "تعذر تصدير الفاتورة"
                        )
                        onDismiss()
                    },
                    primaryIcon = Icons.Rounded.Download,
                )
            }

            OrdersModalTab.RATE -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Star,
                    title = "تقييم الطلب",
                    subtitle = "شاركنا تجربتك مع ${order.sellerAr}",
                    onClose = onDismiss,
                    iconTint = SecondaryAmber,
                    iconBg = WarningSoft,
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "تقييم $star",
                                    tint = if (star <= rating) HarvestGold else OutlineVariantSheet,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }
                    }
                    Surface(color = WarningSoft, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            text = ratingLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = OnWarningSoft,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        )
                    }
                }

                Text("ما الذي أعجبك؟", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickTags.forEach { tag ->
                        val picked = tag in selectedTags
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (picked) PrimarySoft else SurfaceLowSheet,
                            border = BorderStroke(1.dp, if (picked) PrimaryHarvest else OutlineVariantSheet.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    selectedTags = if (picked) selectedTags - tag else selectedTags + tag
                                },
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium),
                                color = if (picked) PrimaryHarvest else TextSecondarySheet,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("ملاحظة إضافية (اختياري)") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = fellahSheetFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                FellahSheetPrimaryButton(
                    text = "إرسال التقييم",
                    onClick = {
                        val combined = buildString {
                            if (selectedTags.isNotEmpty()) append(selectedTags.joinToString(" • "))
                            if (comment.isNotBlank()) {
                                if (isNotEmpty()) append(" — ")
                                append(comment.trim())
                            }
                        }
                        onRateOrder(order.id, rating, combined)
                    },
                    icon = Icons.Rounded.Send,
                )
            }

            OrdersModalTab.CANCEL -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Cancel,
                    title = "إلغاء الطلب",
                    subtitle = "يرجى اختيار سبب إلغاء الطلب ${order.id}",
                    onClose = onDismiss,
                    iconTint = ErrorRed,
                    iconBg = ErrorContainerLight,
                )

                FellahSheetAlertBanner(
                    icon = Icons.Rounded.WarningAmber,
                    title = "تنبيه قبل الإلغاء",
                    message = "في حال تم الدفع الإلكتروني، يتم استرجاع المبلغ خلال 24 إلى 72 ساعة عمل.",
                    containerColor = WarningSoft,
                    contentColor = OnWarningSoft,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cancelReasons.forEach { reason ->
                        val picked = selectedReason == reason
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (picked) ErrorContainerLight.copy(alpha = 0.45f) else SurfaceLightSheet,
                            border = BorderStroke(1.dp, if (picked) ErrorRed else OutlineVariantSheet.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedReason = reason },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = picked,
                                    onClick = { selectedReason = reason },
                                    colors = RadioButtonDefaults.colors(selectedColor = ErrorRed),
                                )
                                Text(
                                    text = reason,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal),
                                    color = TextPrimarySheet,
                                )
                            }
                        }
                    }
                }

                FellahSheetFooterPair(
                    secondaryText = "تراجع",
                    onSecondary = onDismiss,
                    primaryText = "تأكيد الإلغاء",
                    onPrimary = { onCancelOrder(order.id, selectedReason) },
                    primaryColor = ErrorRed,
                    primaryIcon = Icons.Rounded.DeleteOutline,
                )
            }
        }
    }
}

private data class RouteStation(
    val title: String,
    val detail: String,
    val timeLabel: String,
    val done: Boolean,
    val current: Boolean = false,
)

/**
 * Sheet #11: OrderTrackingFullRouteSheet (fellah_market_12)
 */
@Composable
fun OrderTrackingFullRouteSheet(
    order: FellahOrder? = null,
    onDismiss: () -> Unit,
    onCallCourier: () -> Unit,
) {
    val isCancelled = order?.status == OrderStatus.CANCELLED
    val isCompleted = order?.status == OrderStatus.COMPLETED
    val isDelivering = order?.status == OrderStatus.DELIVERING
    val sellerLabel = order?.sellerAr ?: "تعاونية سوس الفلاحية"
    val stations = listOf(
        RouteStation(sellerLabel, "تجهيز الصناديق وفحص الجودة", order?.dateLabel?.take(10) ?: "تم", done = !isCancelled),
        RouteStation("محطة الفرز والتبريد", "شحن عبر مركبة مبردة", if (isDelivering || isCompleted) "تم" else "قيد الانتظار", done = isDelivering || isCompleted, current = order?.status == OrderStatus.PROCESSING),
        RouteStation("نقطة التوزيع المحلية", "في طريقها إلى العنوان", if (isCompleted) "تم" else if (isDelivering) "الآن" else "--:--", done = isCompleted, current = isDelivering),
        RouteStation("عنوان المستلم", order?.etaLabel ?: "حسب الموعد المحدد", if (isCompleted) "مكتمل" else "--:--", done = isCompleted),
    )

    FellahSheetContainer(onDismiss = onDismiss) {
        FellahSheetHeader(
            icon = Icons.Rounded.Route,
            title = "المسار الكامل للشحنة",
            subtitle = if (order != null) "الطلب ${order.id} • من $sellerLabel" else "تفاصيل مسار التوصيل",
            onClose = onDismiss,
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isCancelled) ErrorContainerLight else PrimarySoft,
            border = BorderStroke(1.dp, (if (isCancelled) ErrorRed else PrimaryHarvest).copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    if (isCancelled) Icons.Rounded.Cancel else Icons.Rounded.LocalShipping,
                    contentDescription = null,
                    tint = if (isCancelled) ErrorRed else PrimaryHarvest,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order?.status?.labelAr ?: "في الطريق إليك الآن",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isCancelled) ErrorRed else PrimaryHarvest,
                    )
                    Text(
                        text = order?.etaLabel ?: "الوصول المقدر حسب موقع التسليم",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimarySheet,
                    )
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            stations.forEachIndexed { index, station ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        station.done -> PrimaryHarvest
                                        station.current -> PrimarySoft
                                        else -> SurfaceContainerSheet
                                    }
                                )
                                .then(
                                    if (station.current) Modifier.border(2.dp, PrimaryHarvest, CircleShape) else Modifier
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                station.done -> Icon(Icons.Rounded.Check, contentDescription = null, tint = SurfaceLowest, modifier = Modifier.size(14.dp))
                                station.current -> Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PrimaryHarvest))
                                else -> Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(OutlineVariantSheet))
                            }
                        }
                        if (index < stations.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(44.dp)
                                    .background(if (station.done) PrimaryHarvest else SurfaceContainerSheet),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = if (index < stations.lastIndex) 16.dp else 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = station.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (station.current) PrimaryHarvest else TextPrimarySheet,
                            )
                            Text(
                                text = station.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondarySheet,
                            )
                        }
                        Surface(
                            color = if (station.current) PrimarySoft else SurfaceLowSheet,
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = station.timeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (station.current) PrimaryHarvest else TextSecondarySheet,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        FellahSheetPrimaryButton(
            text = "الاتصال بالموزع",
            onClick = onCallCourier,
            icon = Icons.Rounded.Call,
        )
    }
}
