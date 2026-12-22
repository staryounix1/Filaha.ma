package com.example.ui.sheets

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.getFileDisplayName
import com.example.util.rememberUriImageBitmap

/**
 * Sheet #8: NewTenderConfirmSheet (fellah_market_16)
 */
@Composable
fun NewTenderConfirmSheet(
    draft: PendingRfqDraft,
    onDismiss: () -> Unit,
    onPublishTender: (PendingRfqDraft) -> Unit,
) {
    FellahSheetContainer(onDismiss = onDismiss) {
        FellahSheetHeader(
            icon = Icons.Rounded.Gavel,
            title = "تأكيد نشر المناقصة",
            subtitle = "راجع تفاصيل طلب عروض الأسعار قبل الإرسال للموردين",
            onClose = onDismiss,
        )

        FellahSheetCard {
            FellahSheetInfoRow("المحصول المطلوب", draft.cropName)
            FellahSheetInfoRow("الكمية المطلوبة", draft.quantityText, valueColor = PrimaryHarvest)
            FellahSheetInfoRow("الصنف / الفرز", draft.calibre)
            FellahSheetInfoRow("السعر الاسترشادي الأقصى", draft.maxPricePerKg)
            FellahSheetInfoRow("مخزن التسليم", draft.warehouseName, valueBold = false)
            FellahSheetInfoRow("آخر أجل لتقديم العروض", draft.deadline, valueColor = SecondaryAmber)
        }

        FellahSheetAlertBanner(
            icon = Icons.Rounded.VerifiedUser,
            title = "ضمان سوق الجملة (B2B)",
            message = "ستصل المناقصة فوراً إلى التعاونيات المعتمدة والموثقة بشهادة السلامة الصحية ONSSA.",
            containerColor = PrimarySoft,
            contentColor = PrimaryHarvest,
        )

        FellahSheetFooterPair(
            secondaryText = "تعديل",
            onSecondary = onDismiss,
            primaryText = "نشر المناقصة",
            onPrimary = { onPublishTender(draft) },
            primaryIcon = Icons.Rounded.Publish,
        )
    }
}

/**
 * Sheet #9: TenderMarketModalsSheet (fellah_market_8 & 6) — 3 tabs: bid, accept, warehouse
 */
@Composable
fun TenderMarketModalsSheet(
    initialTab: TenderMarketTab,
    selectedWarehouse: String,
    onDismiss: () -> Unit,
    onSubmitBid: (pricePerKg: String, qty: String) -> Unit,
    onConfirmAccept: () -> Unit,
    onSelectWarehouse: (String) -> Unit,
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var bidPrice by remember { mutableStateOf("4.50") }
    var bidQty by remember { mutableStateOf("5,000 كغ") }
    var bidNote by remember { mutableStateOf("") }

    val warehouses = remember {
        listOf(
            "مخزن برشيد المركزي" to "السعة المتاحة: 80 طن • تبريد متكامل",
            "مخزن مكناس الفلاحي" to "السعة المتاحة: 45 طن • قريب من الطريق السيار",
            "مخزن أيت ملول" to "السعة المتاحة: 60 طن • منصة تصدير سوس",
        )
    }
    var pickedWarehouse by remember(selectedWarehouse) { mutableStateOf(selectedWarehouse) }

    FellahSheetContainer(
        onDismiss = onDismiss,
        topPills = {
            FellahSheetTabPills(
                items = TenderMarketTab.entries,
                selected = activeTab,
                labelProvider = { it.labelAr },
                onSelect = { activeTab = it },
            )
        },
    ) {
        when (activeTab) {
            TenderMarketTab.BID -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.PriceChange,
                    title = "تقديم عرض سعر",
                    subtitle = "مناقصة توريد 5 طن بطاطس موسمية",
                    onClose = onDismiss,
                )

                OutlinedTextField(
                    value = bidPrice,
                    onValueChange = { bidPrice = it },
                    label = { Text("السعر المقترح (درهم / كغ)") },
                    leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null, tint = PrimaryHarvest) },
                    shape = RoundedCornerShape(14.dp),
                    colors = fellahSheetFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bidQty,
                    onValueChange = { bidQty = it },
                    label = { Text("الكمية المتاحة") },
                    leadingIcon = { Icon(Icons.Rounded.Scale, contentDescription = null, tint = PrimaryHarvest) },
                    shape = RoundedCornerShape(14.dp),
                    colors = fellahSheetFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bidNote,
                    onValueChange = { bidNote = it },
                    label = { Text("ملاحظة للمشتري (شروط التعبئة أو النقل)") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = fellahSheetFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                FellahSheetPrimaryButton(
                    text = "إرسال العرض",
                    icon = Icons.Rounded.Send,
                    onClick = { onSubmitBid(bidPrice, bidQty) },
                )
            }

            TenderMarketTab.ACCEPT -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Handshake,
                    title = "قبول العرض المبدئي",
                    subtitle = "سيتم إنشاء مسودة عقد ضمان Escrow تلقائياً",
                    onClose = onDismiss,
                )

                FellahSheetCard(backgroundColor = PrimarySoft, borderColor = PrimaryHarvest.copy(alpha = 0.25f)) {
                    FellahSheetInfoRow("المورد / التعاونية", "تعاونية دكالة")
                    FellahSheetInfoRow("السعر المتفق عليه", "4.50 درهم / كغ", valueColor = PrimaryHarvest)
                    FellahSheetInfoRow("الكمية", "5,000 كغ")
                    HorizontalDivider(color = PrimaryHarvest.copy(alpha = 0.2f))
                    FellahSheetInfoRow("الإجمالي المضمون", "22,500 درهم", valueColor = PrimaryHarvest)
                }

                FellahSheetFooterPair(
                    secondaryText = "تراجع",
                    onSecondary = onDismiss,
                    primaryText = "تأكيد القبول",
                    onPrimary = onConfirmAccept,
                    primaryIcon = Icons.Rounded.CheckCircle,
                )
            }

            TenderMarketTab.WAREHOUSE -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Warehouse,
                    title = "تغيير مخزن التسليم",
                    subtitle = "اختر المحطة اللوجستية الأنسب لاستلام الشحنة",
                    onClose = onDismiss,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    warehouses.forEach { (name, detail) ->
                        val picked = pickedWarehouse == name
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
                                .clickable { pickedWarehouse = name },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                RadioButton(
                                    selected = picked,
                                    onClick = { pickedWarehouse = name },
                                    colors = RadioButtonDefaults.colors(selectedColor = PrimaryHarvest),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                                    Text(detail, style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
                                }
                            }
                        }
                    }
                }

                FellahSheetPrimaryButton(
                    text = "اعتماد المخزن المحدد",
                    icon = Icons.Rounded.Check,
                    onClick = { onSelectWarehouse(pickedWarehouse) },
                )
            }
        }
    }
}

/**
 * Sheet #10: AdminModalsSheet (fellah_market_9 & 15) — 4 tabs: verify, waybill, suspend, report
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminModalsSheet(
    initialTab: AdminModalTab,
    onDismiss: () -> Unit,
    onActionMessage: (String) -> Unit,
    onAdminDecision: ((category: String, title: String, detail: String, resolved: Boolean) -> Unit)? = null,
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    val suspendReasons = listOf("مخالفة معايير الجودة", "تأخير متكرر في التسليم", "شكاوى موثقة من المشترين", "معلومات توثيق غير مطابقة")
    var selectedReason by remember { mutableStateOf(suspendReasons.first()) }
    var reasonMenuOpen by remember { mutableStateOf(false) }
    var selectedDuration by remember { mutableStateOf("7 أيام") }

    FellahSheetContainer(
        onDismiss = onDismiss,
        topPills = {
            FellahSheetTabPills(
                items = AdminModalTab.entries,
                selected = activeTab,
                labelProvider = { it.labelAr },
                onSelect = { activeTab = it },
            )
        },
    ) {
        when (activeTab) {
            AdminModalTab.VERIFY -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Verified,
                    title = "توثيق فلاح / تعاونية",
                    subtitle = "تعاونية النخيل • تارودانت",
                    onClose = onDismiss,
                )

                DocumentCheckRow("البطاقة الوطنية (CIN)", "ملف PDF موثق • واضح ومطابق", true)
                DocumentCheckRow("شهادة الفلاح / التعاونية", "رقم التعاونية: 2026-TAR-114", true)

                FellahSheetFooterPair(
                    secondaryText = "رفض الطلب",
                    secondaryTextColor = ErrorRed,
                    onSecondary = {
                        onAdminDecision?.invoke("التراخيص", "رفض توثيق تعاونية النخيل", "تم رفض الطلب مع إرسال ملاحظة المراجعة.", true)
                        onActionMessage("تم رفض طلب توثيق تعاونية النخيل مع إرسال ملاحظة")
                        onDismiss()
                    },
                    primaryText = "موافقة وتوثيق",
                    onPrimary = {
                        onAdminDecision?.invoke("التراخيص", "اعتماد توثيق تعاونية النخيل", "تم منح شارة التعاونية الموثقة.", true)
                        onActionMessage("تم توثيق تعاونية النخيل ومنح شارة الثقة")
                        onDismiss()
                    },
                    primaryIcon = Icons.Rounded.VerifiedUser,
                )
            }

            AdminModalTab.WAYBILL -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.LocalShipping,
                    title = "بوليصة الشحن اللوجستي",
                    subtitle = "معاينة واعتماد الشحنة المبردة",
                    onClose = onDismiss,
                )

                FellahSheetCard {
                    FellahSheetInfoRow("رقم البوليصة", "#WB-2026-4412", mono = true, valueColor = PrimaryHarvest)
                    FellahSheetInfoRow("الناقل المعتمد", "شركة أطلس للنقل المبرد")
                    FellahSheetInfoRow("المسار", "أكادير ← الدار البيضاء")
                    FellahSheetInfoRow("الوزن الصافي", "1,200 كغ")
                    FellahSheetInfoRow("درجة التبريد", "4°C مطابقة", valueColor = PrimaryHarvest)
                }

                FellahSheetFooterPair(
                    secondaryText = "رفض",
                    secondaryTextColor = ErrorRed,
                    onSecondary = {
                        onAdminDecision?.invoke("اللوجستيك", "رفض بوليصة الشحن #WB-2026-4412", "تم تسجيل رفض البوليصة وإخطار الناقل.", true)
                        onActionMessage("تم رفض بوليصة الشحن #WB-2026-4412")
                        onDismiss()
                    },
                    primaryText = "قبول البوليصة",
                    onPrimary = {
                        onAdminDecision?.invoke("اللوجستيك", "اعتماد بوليصة الشحن #WB-2026-4412", "تم قبول الشحنة المبردة واعتماد المسار.", true)
                        onActionMessage("تم اعتماد بوليصة الشحن #WB-2026-4412")
                        onDismiss()
                    },
                    primaryIcon = Icons.Rounded.CheckCircle,
                )
            }

            AdminModalTab.SUSPEND -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Block,
                    title = "إيقاف حساب",
                    subtitle = "تطبيق إجراء إداري مؤقت أو دائم",
                    onClose = onDismiss,
                    iconTint = ErrorRed,
                    iconBg = ErrorContainerLight,
                )

                ExposedDropdownMenuBox(
                    expanded = reasonMenuOpen,
                    onExpandedChange = { reasonMenuOpen = !reasonMenuOpen },
                ) {
                    OutlinedTextField(
                        value = selectedReason,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("سبب الإيقاف") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = reasonMenuOpen) },
                        shape = RoundedCornerShape(14.dp),
                        colors = fellahSheetFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                    )
                    ExposedDropdownMenu(
                        expanded = reasonMenuOpen,
                        onDismissRequest = { reasonMenuOpen = false },
                    ) {
                        suspendReasons.forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r) },
                                onClick = {
                                    selectedReason = r
                                    reasonMenuOpen = false
                                },
                            )
                        }
                    }
                }

                Text("مدة الإيقاف", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("7 أيام", "30 يوماً", "دائم").forEach { dur ->
                        val picked = selectedDuration == dur
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (picked) ErrorRed else SurfaceLowSheet,
                            border = if (picked) null else BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedDuration = dur },
                        ) {
                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(dur, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (picked) SurfaceLowest else TextPrimarySheet)
                            }
                        }
                    }
                }

                FellahSheetFooterPair(
                    secondaryText = "تراجع",
                    onSecondary = onDismiss,
                    primaryText = "تأكيد الإيقاف",
                    onPrimary = {
                        onAdminDecision?.invoke("الوساطة", "إيقاف حساب ($selectedDuration)", "السبب: $selectedReason", true)
                        onActionMessage("تم إيقاف الحساب لمدة $selectedDuration ($selectedReason)")
                        onDismiss()
                    },
                    primaryColor = ErrorRed,
                    primaryIcon = Icons.Rounded.GppBad,
                )
            }

            AdminModalTab.REPORT -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.Assessment,
                    title = "التقرير الكامل للمنصة",
                    subtitle = "ملخص الأداء الشهري • دجنبر 2026",
                    onClose = onDismiss,
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMiniTile("حجم المبيعات", "482,900 د.م", PrimarySoft, PrimaryHarvest, Modifier.weight(1f))
                    KpiMiniTile("إجمالي الطلبات", "1,842", SurfaceLowSheet, TextPrimarySheet, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMiniTile("الفلاحون النشطون", "318", PrimarySoft, PrimaryHarvest, Modifier.weight(1f))
                    KpiMiniTile("متوسط الرضا", "4.8 / 5", WarningSoft, OnWarningSoft, Modifier.weight(1f))
                }

                FellahSheetPrimaryButton(
                    text = "تصدير التقرير الكامل (PDF / CSV)",
                    icon = Icons.Rounded.Download,
                    onClick = {
                        onActionMessage("تم تصدير التقرير الكامل بنجاح (PDF / CSV)")
                        onDismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun DocumentCheckRow(title: String, subtitle: String, verified: Boolean) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceLightSheet,
        border = BorderStroke(1.dp, SurfaceContainerSheet),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Description, contentDescription = null, tint = PrimaryHarvest, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimarySheet)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondarySheet)
            }
            if (verified) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "مطابق", tint = PrimaryHarvest, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun KpiMiniTile(
    label: String,
    value: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.85f))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = fg)
        }
    }
}

/**
 * Sheet #12: WholesaleEditClauseSheet (fellah_market_17)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WholesaleEditClauseSheet(
    onDismiss: () -> Unit,
    onSubmitClause: (clause: String, details: String) -> Unit,
) {
    val clauses = listOf(
        "موعد التسليم النهائي",
        "نوع التعبئة والصناديق",
        "شرط الدفع الجزئي",
        "الكمية الدنيا للشحنة",
    )
    var selectedClause by remember { mutableStateOf(clauses.first()) }
    var menuOpen by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf("") }

    FellahSheetContainer(onDismiss = onDismiss) {
        FellahSheetHeader(
            icon = Icons.Rounded.EditNote,
            title = "طلب تعديل بند أخير",
            subtitle = "اتفاقية الجملة #WH-8820",
            onClose = onDismiss,
        )

        ExposedDropdownMenuBox(
            expanded = menuOpen,
            onExpandedChange = { menuOpen = !menuOpen },
        ) {
            OutlinedTextField(
                value = selectedClause,
                onValueChange = {},
                readOnly = true,
                label = { Text("البند المطلوب تعديله") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuOpen) },
                shape = RoundedCornerShape(14.dp),
                colors = fellahSheetFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(),
            )
            ExposedDropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
            ) {
                clauses.forEach { c ->
                    DropdownMenuItem(
                        text = { Text(c) },
                        onClick = {
                            selectedClause = c
                            menuOpen = false
                        },
                    )
                }
            }
        }

        OutlinedTextField(
            value = details,
            onValueChange = { details = it },
            label = { Text("تفاصيل التعديل المقترح") },
            minLines = 4,
            shape = RoundedCornerShape(14.dp),
            colors = fellahSheetFieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )

        FellahSheetFooterPair(
            secondaryText = "إلغاء",
            onSecondary = onDismiss,
            primaryText = "إرسال الطلب",
            onPrimary = { onSubmitClause(selectedClause, details) },
            primaryIcon = Icons.Rounded.Send,
        )
    }
}

/**
 * Sheet #13: AuthSupportModalsSheet (_1 Login & fellah_market_4 Support) — 3 tabs: reset, attach, notifs
 */
@Composable
fun AuthSupportModalsSheet(
    initialTab: AuthSupportTab,
    notifications: List<NotificationItem>,
    onDismiss: () -> Unit,
    onActionMessage: (String) -> Unit,
    onResetPassword: ((String) -> Unit)? = null,
    onSendAttachment: ((fileName: String, localUri: String?) -> Unit)? = null,
) {
    val context = LocalContext.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var resetContact by remember { mutableStateOf("") }
    var resetError by remember { mutableStateOf<String?>(null) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
            selectedFileName = getFileDisplayName(context, uri)
        }
    }
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            selectedImageUri = null
            selectedFileName = getFileDisplayName(context, uri)
        }
    }
    val thumbBmp = rememberUriImageBitmap(selectedImageUri?.toString())

    FellahSheetContainer(
        onDismiss = onDismiss,
        topPills = {
            FellahSheetTabPills(
                items = AuthSupportTab.entries,
                selected = activeTab,
                labelProvider = { it.labelAr },
                onSelect = { activeTab = it },
            )
        },
    ) {
        when (activeTab) {
            AuthSupportTab.RESET -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.LockReset,
                    title = "استعادة كلمة المرور",
                    subtitle = "أدخل بريدك الإلكتروني أو رقم هاتفك لإرسال رمز التحقق",
                    onClose = onDismiss,
                )

                OutlinedTextField(
                    value = resetContact,
                    onValueChange = { resetContact = it },
                    label = { Text("البريد الإلكتروني أو رقم الهاتف") },
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = PrimaryHarvest) },
                    shape = RoundedCornerShape(14.dp),
                    colors = fellahSheetFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (resetError != null) {
                    Text(resetError!!, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                }

                FellahSheetPrimaryButton(
                    text = "إرسال رمز التحقق",
                    icon = Icons.Rounded.Send,
                    onClick = {
                        val clean = resetContact.trim()
                        if (!clean.contains("@") && clean.filter { it.isDigit() }.length < 9) {
                            resetError = "يرجى إدخال بريد إلكتروني صحيح أو رقم هاتف صالح"
                        } else {
                            resetError = null
                            if (onResetPassword != null) {
                                onResetPassword(clean)
                            } else {
                                onActionMessage("تم إرسال رمز التحقق إلى $clean")
                            }
                            onDismiss()
                        }
                    },
                )
            }

            AuthSupportTab.ATTACH -> {
                FellahSheetHeader(
                    icon = Icons.Rounded.AttachFile,
                    title = "إرفاق صورة أو فاتورة",
                    subtitle = "ساعد فريق الدعم الفني بفحص طلبك بشكل أسرع",
                    onClose = onDismiss,
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PrimarySoft.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawRoundRect(
                                color = PrimaryHarvest,
                                cornerRadius = CornerRadius(18.dp.toPx()),
                                style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))),
                            )
                        },
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (thumbBmp != null) {
                            Image(
                                bitmap = thumbBmp,
                                contentDescription = selectedFileName ?: "صورة مرفقة",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceLowest),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = PrimaryHarvest, modifier = Modifier.size(26.dp))
                            }
                        }
                        Text(
                            text = selectedFileName ?: "اختر صورة أو ملفاً للإرفاق",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimarySheet,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "PNG, JPG أو PDF • الحد الأقصى 5 ميغابايت",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondarySheet,
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FellahSheetSecondaryButton(
                        text = "اختيار صورة",
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                    FellahSheetSecondaryButton(
                        text = "اختيار ملف",
                        onClick = { docPicker.launch(arrayOf("image/*", "application/pdf")) },
                        modifier = Modifier.weight(1f),
                    )
                }

                FellahSheetPrimaryButton(
                    text = "إرسال المرفق للدعم",
                    icon = Icons.Rounded.Send,
                    enabled = selectedFileName != null,
                    onClick = {
                        val name = selectedFileName ?: return@FellahSheetPrimaryButton
                        if (onSendAttachment != null) {
                            onSendAttachment(name, selectedImageUri?.toString())
                        } else {
                            onActionMessage("تم إرسال المرفق ($name) لفريق الدعم")
                        }
                        onDismiss()
                    },
                )
            }

            AuthSupportTab.NOTIFS -> {
                val unreadCount = notifications.count { it.unread }
                FellahSheetHeader(
                    icon = Icons.Rounded.Notifications,
                    title = "الإشعارات",
                    subtitle = "آخر تحديثات طلباتك ورسائل الدعم",
                    onClose = onDismiss,
                    badgeText = if (unreadCount > 0) "$unreadCount جديد" else "مقروءة",
                )

                if (notifications.isEmpty()) {
                    FellahSheetCard {
                        Text(
                            text = "لا توجد إشعارات حالياً.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondarySheet,
                        )
                    }
                } else {
                    notifications.forEach { n ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (n.unread) PrimarySoft else SurfaceLowSheet,
                            border = if (n.unread) BorderStroke(1.dp, PrimaryHarvest.copy(alpha = 0.25f)) else null,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (n.unread) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                                    contentDescription = null,
                                    tint = if (n.unread) PrimaryHarvest else TextSecondarySheet,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(n.titleAr, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimarySheet)
                                    Text(n.timeAr, style = MaterialTheme.typography.labelSmall, color = TextSecondarySheet)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
