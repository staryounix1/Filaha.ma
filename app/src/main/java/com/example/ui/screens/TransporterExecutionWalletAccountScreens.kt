package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.TransporterExecutionStep
import com.example.model.TransporterJob
import com.example.model.VehicleProfile
import com.example.model.VerificationStatus
import com.example.model.VerificationSubmission
import com.example.model.WalletTransaction
import com.example.state.formatMad
import com.example.ui.components.TransporterSubTopBar
import com.example.ui.theme.*
import com.example.util.FellahSystemNotifier
import com.example.util.exportTransporterReportCsv
import com.example.util.exportTransporterReportPdf
import com.example.util.getFileDisplayName
import com.example.util.rememberUriImageBitmap
import java.util.Locale

/**
 * 7. تنفيذ الرحلة وتحديث الحالة (5 مراحل) — html__32
 */
@Composable
fun TransporterTripExecutionScreen(
    trip: TransporterJob,
    onBack: () -> Unit,
    onAdvanceStep: (String) -> Unit,
    onOpenPod: (String) -> Unit,
    onWhatsAppTrader: (TransporterJob) -> Unit = {},
    onExportWaybill: (TransporterJob) -> Unit = {},
    onReportIssue: (tripId: String, category: String, description: String) -> Unit,
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.red < 0.2f

    var showIssueModal by remember { mutableStateOf(false) }
    var issueCategory by remember { mutableStateOf("عطل مركبة") }
    var issueDescription by remember { mutableStateOf("") }

    if (showIssueModal) {
        AlertDialog(
            onDismissRequest = { showIssueModal = false },
            containerColor = cs.surfaceContainerLowest,
            title = {
                Text(
                    text = "إبلاغ عن مشكل في الرحلة ${trip.id}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("نوع المشكل", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("عطل مركبة", "تأخير طريق", "حرارة المبرد").forEach { cat ->
                            val sel = issueCategory == cat
                            FilterChip(
                                selected = sel,
                                onClick = { issueCategory = cat },
                                label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = issueDescription,
                        onValueChange = { issueDescription = it },
                        label = { Text("تفاصيل الحالة الميدانية") },
                        placeholder = { Text("اشرح المشكل ليتم إشعار الدعم والطرفين...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showIssueModal = false
                        onReportIssue(trip.id, issueCategory, issueDescription)
                        issueDescription = ""
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("إرسال البلاغ")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showIssueModal = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("إلغاء")
                }
            },
        )
    }

    val currentStep = trip.executionStep.coerceIn(0, 5)
    val nextActionLabel = when (currentStep) {
        0 -> "تأكيد: وصلت للضيعة"
        1 -> "تأكيد: تم التحميل"
        2 -> "تأكيد: انطلقت في الطريق"
        3 -> "تأكيد: وصلت للوجهة"
        4 -> "المتابعة لإثبات التسليم (POD)"
        else -> "الرحلة مكتملة وموثقة"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("transporter_trip_execution_screen"),
    ) {
        TransporterSubTopBar(
            title = "تنفيذ الرحلة وتحديث الحالة",
            subtitle = trip.id,
            onBack = onBack,
            actionLabel = "إبلاغ عن مشكل",
            actionIcon = Icons.Rounded.Warning,
            actionContainerColor = cs.errorContainer,
            actionContentColor = cs.onErrorContainer,
            onAction = { showIssueModal = true },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Supabase Notification Banner
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) cs.primaryContainer.copy(alpha = 0.55f) else PrimarySoft,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                        )
                        Text(
                            text = "كل تحديث للحالة يرسل إشعاراً فورياً للفلاح والتاجر عبر Supabase.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                        )
                    }
                }
            }

            // 5-Step Execution Stepper
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = "مراحل تنفيذ الرحلة",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                        )

                        TransporterExecutionStep.entries.forEach { step ->
                            val completed = currentStep > step.stepNumber || currentStep == 5
                            val isActive = currentStep == step.stepNumber && currentStep < 5
                            val subtitle = when {
                                step == TransporterExecutionStep.ARRIVED_FARM && completed -> "تم التأكيد • 08:15"
                                step == TransporterExecutionStep.LOADED && completed -> "تم توثيق ${trip.weightLabelAr} • 09:05"
                                step == TransporterExecutionStep.IN_TRANSIT && isActive -> "الحالة الحالية — متجه إلى ${trip.destinationTitleAr}"
                                step == TransporterExecutionStep.DELIVERED_POD && currentStep < 5 -> "يتطلب إثبات التسليم"
                                completed -> "تم التأكيد"
                                isActive -> "الحالة الحالية"
                                else -> "قيد الانتظار"
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (completed || isActive) 1f else 0.58f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (completed || isActive) cs.primary else cs.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    when {
                                        completed -> Icon(Icons.Rounded.Check, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(18.dp))
                                        isActive -> Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(18.dp))
                                        else -> Text(
                                            text = step.stepNumber.toString(),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${step.stepNumber}. ${step.titleAr}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isActive) cs.primary else cs.onSurface,
                                    )
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = { onWhatsAppTrader(trip) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("execution_whatsapp_trader_button"),
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("واتساب التاجر", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    FilledTonalButton(
                        onClick = { onExportWaybill(trip) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("execution_export_waybill_button"),
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("وصل الشحن PDF", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            // Primary Next Action CTA
            item {
                if (currentStep < 4) {
                    Button(
                        onClick = { onAdvanceStep(trip.id) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("advance_trip_step_button"),
                    ) {
                        Icon(Icons.Rounded.WhereToVote, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(nextActionLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                } else if (currentStep == 4) {
                    Button(
                        onClick = { onOpenPod(trip.id) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("open_pod_screen_button"),
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(nextActionLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDark) cs.primaryContainer else PrimarySoft,
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = cs.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "تم تسليم الشحنة وإثبات الاستلام بنجاح",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 8. إثبات الاستلام والتسليم (POD) — pod_7804a585
 */
@Composable
fun TransporterPodScreen(
    trip: TransporterJob,
    onBack: () -> Unit,
    onSubmitPod: (
        jobId: String,
        code: String,
        recipientName: String,
        notes: String,
        loadingPhotoUri: String?,
        deliveryPhotoUri: String?,
        actualWeightKg: Int,
        cratesDelivered: Int,
        cratesReturned: Int,
    ) -> Unit,
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.red < 0.2f

    var podCode by remember { mutableStateOf(trip.podCode) }
    var recipientName by remember { mutableStateOf(trip.recipientName) }
    var podNotes by remember { mutableStateOf(trip.podNotes) }
    val initialWeightDigits = remember(trip.id, trip.actualWeightKg, trip.weightLabelAr) {
        (trip.actualWeightKg ?: trip.weightLabelAr.filter { it.isDigit() }.toIntOrNull() ?: 500).toString()
    }
    var actualWeightInput by remember(trip.id) { mutableStateOf(initialWeightDigits) }
    var cratesDeliveredInput by remember(trip.id) { mutableStateOf(trip.cratesDelivered.takeIf { it > 0 }?.toString() ?: "25") }
    var cratesReturnedInput by remember(trip.id) { mutableStateOf(trip.cratesReturned.toString()) }
    var loadingUri by remember { mutableStateOf(trip.loadingPhotoUri) }
    var deliveryUri by remember { mutableStateOf(trip.deliveryPhotoUri) }

    val loadingPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) loadingUri = uri.toString()
    }
    val deliveryPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) deliveryUri = uri.toString()
    }
    val deliveryPreview = rememberUriImageBitmap(deliveryUri)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("transporter_pod_screen"),
    ) {
        TransporterSubTopBar(
            title = "إثبات الاستلام والتسليم (POD)",
            subtitle = "${trip.id} • fellah-media",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Photos Documentation Card (Zero-permission Android Photo Picker)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "صور توثيق الحمولة (fellah-media)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 96.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        loadingPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    }
                                    .testTag("pod_loading_photo_button"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDark) cs.primaryContainer.copy(alpha = 0.4f) else PrimarySoft.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, cs.primary),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = cs.primary, modifier = Modifier.size(28.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = if (loadingUri == "preloaded" || loadingUri != null) "صورة التحميل مرفوعة" else "رفع صورة التحميل",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.primary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 96.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        deliveryPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    }
                                    .testTag("pod_delivery_photo_button"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (deliveryUri != null) {
                                    if (isDark) cs.primaryContainer.copy(alpha = 0.4f) else PrimarySoft.copy(alpha = 0.55f)
                                } else cs.surfaceContainerLow,
                                border = BorderStroke(1.dp, if (deliveryUri != null) cs.primary else cs.outlineVariant),
                            ) {
                                if (deliveryPreview != null) {
                                    Image(
                                        bitmap = deliveryPreview,
                                        contentDescription = "صورة التسليم",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().height(96.dp),
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(28.dp))
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "التقاط / اختيار صورة التسليم",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recipient & Code Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "بيانات المستلم والتأكيد",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                        )
                        OutlinedTextField(
                            value = podCode,
                            onValueChange = { podCode = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("رمز تأكيد التسليم (من التاجر)") },
                            placeholder = { Text("مثال: 4829") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("pod_code_input"),
                            shape = RoundedCornerShape(12.dp),
                        )
                        OutlinedTextField(
                            value = recipientName,
                            onValueChange = { recipientName = it },
                            label = { Text("اسم المستلم في المخزن") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        )
                        OutlinedTextField(
                            value = podNotes,
                            onValueChange = { podNotes = it },
                            label = { Text("ملاحظات حالة السلعة") },
                            placeholder = { Text("الحمولة سليمة ومبردة بدرجة 4°C...") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        )

                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
                        Text(
                            text = "ميزان الباسكول وتتبع الصناديق الفارغة",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.primary,
                        )
                        OutlinedTextField(
                            value = actualWeightInput,
                            onValueChange = { actualWeightInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("الوزن الصافي الفعلي عند الميزان (كغ)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("pod_actual_weight_input"),
                            shape = RoundedCornerShape(12.dp),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = cratesDeliveredInput,
                                onValueChange = { cratesDeliveredInput = it.filter { ch -> ch.isDigit() } },
                                label = { Text("الصناديق المسلمة") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f).testTag("pod_crates_delivered_input"),
                                shape = RoundedCornerShape(12.dp),
                            )
                            OutlinedTextField(
                                value = cratesReturnedInput,
                                onValueChange = { cratesReturnedInput = it.filter { ch -> ch.isDigit() } },
                                label = { Text("الفارغة المرجعة") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f).testTag("pod_crates_returned_input"),
                                shape = RoundedCornerShape(12.dp),
                            )
                        }
                    }
                }
            }

            // Submit & Release Fee CTA
            item {
                Button(
                    onClick = {
                        onSubmitPod(
                            trip.id,
                            podCode,
                            recipientName,
                            podNotes,
                            loadingUri,
                            deliveryUri,
                            actualWeightInput.toIntOrNull() ?: 500,
                            cratesDeliveredInput.toIntOrNull() ?: 0,
                            cratesReturnedInput.toIntOrNull() ?: 0,
                        )
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("submit_pod_release_button"),
                ) {
                    Text(
                        text = "تأكيد التسليم وتحرير الأجرة (${formatMad(trip.feeMad)})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

/**
 * 4. أرباحي والمحفظة — html__29
 */
@Composable
fun TransporterWalletScreen(
    availableBalanceMad: Double,
    pendingBalanceMad: Double,
    transactions: List<WalletTransaction>,
    onRequestWithdraw: (amountMad: Double, methodLabel: String, destinationRef: String) -> Boolean,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.red < 0.2f

    var showWithdrawDialog by remember { mutableStateOf(false) }
    var withdrawAmountText by remember { mutableStateOf("2500") }
    var payoutMethod by remember { mutableStateOf("تحويل بنكي (RIB)") }
    var payoutRef by remember { mutableStateOf("007 780 0004512000308841 22") }

    if (showWithdrawDialog) {
        AlertDialog(
            onDismissRequest = { showWithdrawDialog = false },
            containerColor = cs.surfaceContainerLowest,
            title = {
                Text(
                    text = "طلب سحب الأرباح",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = withdrawAmountText,
                        onValueChange = { withdrawAmountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("المبلغ المطلوب (الحد الأدنى 100 درهم)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("transporter_withdraw_amount_input"),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Text("طريقة الاستلام", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("تحويل بنكي (RIB)", "كاش بلوس (CashPlus)", "وفاكاش (WafaCash)").forEach { m ->
                            val picked = payoutMethod == m
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (picked) cs.primaryContainer else cs.surfaceContainerLow,
                                border = BorderStroke(1.dp, if (picked) cs.primary else cs.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        payoutMethod = m
                                        payoutRef = if (m.contains("RIB")) "007 780 0004512000308841 22" else "CIN: BK449120"
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(m, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                    if (picked) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = payoutRef,
                        onValueChange = { payoutRef = it },
                        label = { Text(if (payoutMethod.contains("RIB")) "رقم RIB البنكي" else "رقم البطاقة الوطنية (CIN)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = withdrawAmountText.toDoubleOrNull() ?: 0.0
                        if (onRequestWithdraw(amt, payoutMethod, payoutRef.trim())) {
                            showWithdrawDialog = false
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_transporter_withdraw_button"),
                ) {
                    Text("تأكيد السحب")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showWithdrawDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("إلغاء")
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("transporter_wallet_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Wallet Summary Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = cs.primaryContainer,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("الرصيد المتاح للسحب", style = MaterialTheme.typography.labelLarge, color = cs.onPrimaryContainer)
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = cs.onPrimaryContainer)
                    }
                    Text(
                        text = String.format(Locale.US, "%,.2f درهم", availableBalanceMad),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onPrimaryContainer,
                    )
                    HorizontalDivider(color = cs.onPrimaryContainer.copy(alpha = 0.2f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("الرصيد المعلق (قيد التسليم)", style = MaterialTheme.typography.labelSmall, color = cs.onPrimaryContainer)
                            Text(
                                text = String.format(Locale.US, "%,.2f درهم", pendingBalanceMad),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer,
                            )
                        }
                        Button(
                            onClick = { showWithdrawDialog = true },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = PrimaryHarvest,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("open_transporter_withdraw_button"),
                        ) {
                            Text("طلب سحب بنكي", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }

        // Log Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("سجل أجور الرحلات والمدفوعات", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                Text("هذا الشهر", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
        }

        items(transactions, key = { it.id }) { tx ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (tx.isCredit) (if (isDark) cs.primaryContainer else PrimarySoft) else WarningSoft,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (tx.isCredit) Icons.Rounded.ArrowDownward else Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = if (tx.isCredit) (if (isDark) cs.onPrimaryContainer else PrimaryHarvest) else OnWarningSoft,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tx.titleAr,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = tx.dateAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = if (tx.isCredit) "+${tx.amountMad.toInt()} د.م" else "-${tx.amountMad.toInt()} د.م",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (tx.isCredit) cs.primary else cs.onSurface,
                    )
                }
            }
        }
    }
}

/**
 * 5. حسابي والمركبة — html__30
 */
@Composable
fun TransporterAccountScreen(
    driverName: String,
    vehicleProfile: VehicleProfile,
    completedTripsCount: Int,
    selectedLanguage: String,
    darkModeEnabled: Boolean,
    instantNotifsEnabled: Boolean,
    verificationStatus: VerificationStatus = VerificationStatus.UNVERIFIED,
    productionModeOnly: Boolean = false,
    isAdminAccount: Boolean = false,
    isRoleLocked: Boolean = false,
    pendingApprovalsCount: Int = 0,
    onLanguageSelected: (String) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onInstantNotifsChange: (Boolean) -> Unit,
    onProductionModeChange: (Boolean) -> Unit = {},
    onOpenAdminConsole: () -> Unit = {},
    onOpenVehicle: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenColdStorage: () -> Unit = {},
    onOpenDisputes: () -> Unit = {},
    onOpenLegalCndp: () -> Unit = {},
    onOpenReferral: () -> Unit = {},
    onSignOut: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.red < 0.2f
    val context = LocalContext.current
    var showLanguageDialog by remember { mutableStateOf(false) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onInstantNotifsChange(granted)
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            containerColor = cs.surfaceContainerLowest,
            title = { Text("اختر لغة التطبيق", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("العربية", "Français", "ⵜⴰⵎⴰⵣⵉⵖⵜ").forEach { lang ->
                        val sel = selectedLanguage == lang
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onLanguageSelected(lang)
                                    showLanguageDialog = false
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) (if (isDark) cs.primaryContainer else PrimarySoft) else cs.surfaceContainerLow,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(lang, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                                if (sel) Icon(Icons.Rounded.Check, contentDescription = null, tint = cs.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("إغلاق")
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("transporter_account_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Driver Identity Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(if (isDark) cs.primaryContainer else PrimarySoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = cs.primary, modifier = Modifier.size(30.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = driverName.ifBlank { "يوسف الإدريسي" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                            )
                            val verBg = when (verificationStatus) {
                                VerificationStatus.VERIFIED -> if (isDark) cs.primaryContainer else PrimarySoft
                                VerificationStatus.PENDING -> WarningSoft
                                VerificationStatus.REJECTED -> cs.errorContainer
                                VerificationStatus.UNVERIFIED -> cs.surfaceContainerHigh
                            }
                            val verFg = when (verificationStatus) {
                                VerificationStatus.VERIFIED -> cs.primary
                                VerificationStatus.PENDING -> OnWarningSoft
                                VerificationStatus.REJECTED -> cs.onErrorContainer
                                VerificationStatus.UNVERIFIED -> cs.onSurfaceVariant
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = verBg,
                                modifier = Modifier
                                    .clickable { onOpenVehicle() }
                                    .testTag("transporter_verification_badge"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = verFg, modifier = Modifier.size(13.dp))
                                    Text(verificationStatus.labelAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = verFg)
                                }
                            }
                        }
                        Text(
                            text = "تقييم 4.9 / 5 • ${82 + completedTripsCount} رحلة مكتملة",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                        if (isRoleLocked) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = cs.secondaryContainer,
                                modifier = Modifier.testTag("transporter_role_locked_badge"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = cs.onSecondaryContainer, modifier = Modifier.size(12.dp))
                                    Text("دور الناقل مقفول (وضع الإنتاج)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSecondaryContainer)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Vehicle & Regions Shortcut Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("المركبة والمناطق المغطاة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text(vehicleProfile.plateNumber, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                    }
                    Text(
                        text = "${vehicleProfile.vehicleType} • السعة: ${vehicleProfile.maxCapacity} • ${vehicleProfile.coveredRegions.joinToString("، ")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                    FilledTonalButton(
                        onClick = onOpenVehicle,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_vehicle_management_button"),
                    ) {
                        Text("إدارة المركبة والوثائق", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }

        // Settings List
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { showLanguageDialog = true }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = cs.primary)
                            Text("اللغة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Text(selectedLanguage, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = cs.primary)
                            Text("الوضع الليلي", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Switch(checked = darkModeEnabled, onCheckedChange = onDarkModeChange, modifier = Modifier.testTag("transporter_dark_mode_switch"))
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = cs.primary)
                            Text("إشعارات المهام الفورية", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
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

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = cs.primary)
                            Text(
                                "وضع الإنتاج (بيانات حية فقط)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Switch(
                            checked = productionModeOnly,
                            onCheckedChange = onProductionModeChange,
                            modifier = Modifier.testTag("transporter_production_mode_switch"),
                        )
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenReports() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("open_transporter_reports_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.BarChart, contentDescription = null, tint = cs.primary)
                            Text("تقارير الأداء والرحلات", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenSupport() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("open_transporter_support_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = cs.primary)
                            Text("الدعم والبلاغات الميدانية", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenColdStorage() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("transporter_open_cold_storage_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = cs.primary)
                            Text("محطات التبريد (Frigo)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenDisputes() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("transporter_open_disputes_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Gavel, contentDescription = null, tint = ErrorRed)
                            Text("إدارة النزاعات وحماية الضمان", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenLegalCndp() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("transporter_open_legal_cndp_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = cs.primary)
                            Text("الخصوصية والقانون 09-08 (CNDP)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onOpenReferral() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("transporter_open_referral_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = HarvestGold)
                            Text("سفير فلاح ماركت (الإحالة)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        }
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                    }

                    if (isAdminAccount || !productionModeOnly) {
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable { onOpenAdminConsole() }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("transporter_open_admin_console_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = cs.primary)
                                Text(
                                    text = if (isAdminAccount) "لوحة الإدارة والموافقات" else "معاينة لوحة الإدارة",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurface,
                                )
                            }
                            if (pendingApprovalsCount > 0) {
                                Surface(shape = RoundedCornerShape(999.dp), color = cs.primaryContainer) {
                                    Text("$pendingApprovalsCount", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onPrimaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            } else {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Logout CTA
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSignOut() }
                    .testTag("transporter_logout_button"),
                shape = RoundedCornerShape(999.dp),
                color = cs.errorContainer,
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 14.dp),
                ) {
                    Icon(Icons.Rounded.Logout, contentDescription = null, tint = cs.onErrorContainer, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("تسجيل الخروج", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = cs.onErrorContainer)
                }
            }
        }
    }
}

/**
 * 9. إدارة المركبة والوثائق — html__33
 */
@Composable
fun TransporterVehicleScreen(
    vehicleProfile: VehicleProfile,
    verificationStatus: VerificationStatus = VerificationStatus.UNVERIFIED,
    submissions: List<VerificationSubmission> = emptyList(),
    isSubmittingVerification: Boolean = false,
    onBack: () -> Unit,
    onSaveVehicle: (type: String, capacity: String, plate: String, regions: List<String>) -> Unit,
    onUploadVerificationDoc: (docTypeAr: String, docNumber: String, uri: String) -> Unit = { _, _, _ -> },
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.red < 0.2f

    var selectedType by remember { mutableStateOf(vehicleProfile.vehicleType) }
    var capacityText by remember { mutableStateOf(vehicleProfile.maxCapacity) }
    var plateText by remember { mutableStateOf(vehicleProfile.plateNumber) }
    var regions by remember { mutableStateOf(vehicleProfile.coveredRegions) }
    var activeDocType by remember { mutableStateOf("البطاقة الرمادية (Carte Grise)") }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onUploadVerificationDoc(activeDocType, plateText, uri.toString())
        }
    }

    val allMoroccanRegions = listOf(
        "سوس ماسة",
        "مراكش - آسفي",
        "الدار البيضاء - سطات",
        "الرباط - سلا - القنيطرة",
        "فاس - مكناس",
        "طنجة - تطوان",
        "الجهة الشرقية",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("transporter_vehicle_screen"),
    ) {
        TransporterSubTopBar(
            title = "إدارة المركبة والوثائق",
            badgeText = verificationStatus.labelAr,
            badgeContainerColor = if (isDark) cs.primaryContainer else PrimarySoft,
            badgeContentColor = cs.primary,
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("بيانات المركبة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("نوع المركبة", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("شاحنة مبردة", "شاحنة عادية", "بيك أب").forEach { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = { selectedType = type },
                                    label = { Text(type, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = capacityText,
                                onValueChange = { capacityText = it },
                                label = { Text("السعة القصوى") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            OutlinedTextField(
                                value = plateText,
                                onValueChange = { plateText = it },
                                label = { Text("لوحة الترقيم") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("الجهات المغطاة للعمل", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            allMoroccanRegions.forEach { reg ->
                                val active = reg in regions
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            regions = if (active && regions.size > 1) regions - reg else if (!active) regions + reg else regions
                                        },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) cs.primary else cs.surfaceContainerLow,
                                ) {
                                    Text(
                                        text = if (active) reg else "+ $reg",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) cs.onPrimary else cs.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("وثائق التوثيق (اضغط للرفع)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        listOf(
                            "رخصة السياقة (صنف C)",
                            "البطاقة الرمادية (Carte Grise)",
                            "شهادة التأمين سارية",
                        ).forEachIndexed { idx, doc ->
                            val matchingSub = submissions.firstOrNull { it.docTypeAr == doc }
                            val docStatus = matchingSub?.status ?: if (verificationStatus == VerificationStatus.VERIFIED) VerificationStatus.VERIFIED else VerificationStatus.UNVERIFIED
                            val pillBg = when (docStatus) {
                                VerificationStatus.VERIFIED -> if (isDark) cs.primaryContainer else PrimarySoft
                                VerificationStatus.PENDING -> WarningSoft
                                VerificationStatus.REJECTED -> cs.errorContainer
                                VerificationStatus.UNVERIFIED -> cs.surfaceContainerHigh
                            }
                            val pillFg = when (docStatus) {
                                VerificationStatus.VERIFIED -> cs.primary
                                VerificationStatus.PENDING -> OnWarningSoft
                                VerificationStatus.REJECTED -> cs.onErrorContainer
                                VerificationStatus.UNVERIFIED -> cs.onSurfaceVariant
                            }
                            val pillLabel = when (docStatus) {
                                VerificationStatus.VERIFIED -> "موثقة ✓"
                                VerificationStatus.PENDING -> "قيد المراجعة"
                                VerificationStatus.REJECTED -> "إعادة الرفع"
                                VerificationStatus.UNVERIFIED -> "رفع صورة"
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cs.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isSubmittingVerification) {
                                        activeDocType = doc
                                        docPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                    .testTag("transporter_upload_doc_$idx"),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(doc, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface, modifier = Modifier.weight(1f))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = pillBg,
                                    ) {
                                        Text(
                                            text = if (isSubmittingVerification && activeDocType == doc) "جاري الرفع..." else pillLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = pillFg,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { onSaveVehicle(selectedType, capacityText, plateText, regions) },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("save_vehicle_updates_button"),
                ) {
                    Text("حفظ تحديثات المركبة", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

/**
 * 10. تقارير الأداء والرحلات — html__34
 */
@Composable
fun TransporterReportsScreen(
    onBack: () -> Unit,
    onFeedback: (String) -> Unit,
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current

    var selectedPeriod by remember { mutableStateOf("شهر") }

    val stats = remember(selectedPeriod) {
        when (selectedPeriod) {
            "أسبوع" -> Triple(6, 7400.0, "98%") to listOf("الإثنين" to 1200f, "الأربعاء" to 2100f, "الجمعة" to 2400f, "الأحد" to 1700f)
            "3 أشهر" -> Triple(68, 81200.0, "96%") to listOf("أكتوبر" to 24500f, "نونبر" to 28300f, "دجنبر" to 28400f, "إضافي" to 12000f)
            "سنة" -> Triple(248, 294500.0, "97%") to listOf("الربع 1" to 64000f, "الربع 2" to 78000f, "الربع 3" to 71000f, "الربع 4" to 81500f)
            else -> Triple(24, 28400.0, "97%") to listOf("الأسبوع 1" to 6200f, "الأسبوع 2" to 7400f, "الأسبوع 3" to 8900f, "الأسبوع 4" to 5900f)
        }
    }

    val (kpiTriple, breakdown) = stats
    val maxVal = breakdown.maxOfOrNull { it.second }?.coerceAtLeast(1f) ?: 1f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("transporter_reports_screen"),
    ) {
        TransporterSubTopBar(
            title = "تقارير الأداء والرحلات",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("أسبوع", "شهر", "3 أشهر", "سنة").forEach { period ->
                        val selected = selectedPeriod == period
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedPeriod = period },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) cs.primary else cs.surfaceContainerLowest,
                            border = if (selected) null else BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = period,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("الرحلات", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text("${kpiTriple.first} رحلة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("الأرباح", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(String.format(Locale.US, "%,.0f د.م", kpiTriple.second), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("الالتزام بالوقت", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(kpiTriple.third, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("توزيع الأرباح الأسبوعي", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        breakdown.forEach { (label, amount) ->
                            val fraction = (amount / maxVal).coerceIn(0.1f, 1f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.width(64.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(cs.surfaceContainerLow),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(fraction)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(cs.primary),
                                    )
                                }
                                Text(
                                    text = "${amount.toInt()} د.م",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface,
                                    modifier = Modifier.width(64.dp),
                                    textAlign = TextAlign.End,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = {
                            val file = exportTransporterReportPdf(context, selectedPeriod, kpiTriple.first, kpiTriple.second, kpiTriple.third, breakdown)
                            onFeedback(if (file != null) "تم تصدير التقرير بصيغة PDF" else "تعذر تصدير PDF")
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("export_transporter_pdf_button"),
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تصدير PDF", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    OutlinedButton(
                        onClick = {
                            val file = exportTransporterReportCsv(context, selectedPeriod, breakdown)
                            onFeedback(if (file != null) "تم تصدير التقرير بصيغة CSV" else "تعذر تصدير CSV")
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("export_transporter_csv_button"),
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تصدير CSV", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

/**
 * 11. الدعم والبلاغات الميدانية — html__35
 */
@Composable
fun TransporterSupportScreen(
    activeTripId: String,
    onBack: () -> Unit,
    onCallDispatch: () -> Unit,
    onSubmitIncident: (tripId: String, category: String, description: String, photoUri: String?) -> Unit,
    onOpenLiveChat: () -> Unit,
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.red < 0.2f
    val context = LocalContext.current

    var selectedCategory by remember { mutableStateOf("عطل مركبة") }
    var descriptionText by remember { mutableStateOf("") }
    var attachedUri by remember { mutableStateOf<String?>(null) }
    var attachedLabel by remember { mutableStateOf<String?>(null) }
    var expandedFaqIndex by remember { mutableStateOf<Int?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            attachedUri = uri.toString()
            attachedLabel = getFileDisplayName(context, uri)
        }
    }

    val faqs = listOf(
        "متى يتم تحرير أجرة النقل في المحفظة؟" to "فور تأكيد التسليم عبر رمز POD ورفع صورة الاستلام، يتحول المبلغ للرصيد المتاح للسحب.",
        "ماذا أفعل عند تعطل التبريد أثناء الرحلة؟" to "أرسل بلاغاً ميدانياً فورياً ليتدخل أقرب ناقل بديل لحفظ جودة المحصول.",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("transporter_support_screen"),
    ) {
        TransporterSubTopBar(
            title = "الدعم والبلاغات الميدانية",
            onBack = onBack,
            actionLabel = "اتصال سريع",
            actionIcon = Icons.Rounded.Call,
            onAction = onCallDispatch,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("تقديم بلاغ ميداني سريع", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("عطل مركبة", "تأخير طريق", "تفاوت وزن الحمولة").forEach { cat ->
                                val selected = selectedCategory == cat
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { selectedCategory = cat },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) WarningSoft else cs.surfaceContainerLow,
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) OnWarningSoft else cs.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = descriptionText,
                            onValueChange = { descriptionText = it },
                            placeholder = { Text("اشرح الحالة الميدانية ليتم إشعار فريق الدعم...") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("incident_description_input"),
                            shape = RoundedCornerShape(12.dp),
                        )

                        if (attachedLabel != null) {
                            Text(
                                text = "مرفق: $attachedLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.primary,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("إرفاق صورة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            Button(
                                onClick = {
                                    onSubmitIncident(activeTripId, selectedCategory, descriptionText, attachedUri)
                                    if (descriptionText.isNotBlank()) {
                                        descriptionText = ""
                                        attachedUri = null
                                        attachedLabel = null
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("submit_incident_button"),
                            ) {
                                Text("إرسال البلاغ", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenLiveChat() },
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (isDark) cs.primaryContainer else PrimarySoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Chat, contentDescription = null, tint = cs.primary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("دردشة مباشرة مع الدعم اللوجستي", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            Text("متوسط الرد أقل من دقيقتين", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        FilledTonalButton(
                            onClick = onOpenLiveChat,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("open_transporter_live_chat_button"),
                        ) {
                            Text("فتح", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("الأسئلة الشائعة للناقلين", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        faqs.forEachIndexed { idx, (q, a) ->
                            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { expandedFaqIndex = if (expandedFaqIndex == idx) null else idx }
                                    .padding(vertical = 10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(q, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface, modifier = Modifier.weight(1f))
                                    Icon(
                                        imageVector = if (expandedFaqIndex == idx) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = cs.onSurfaceVariant,
                                    )
                                }
                                if (expandedFaqIndex == idx) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(a, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
