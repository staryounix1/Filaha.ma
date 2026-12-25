package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.state.formatMad
import com.example.ui.theme.*
import com.example.util.openPhoneDialer
import com.example.util.rememberUriImageBitmap

/**
 * Cold Storage & Packing Station (Frigo / محطات التبريد والتلفيف) Directory & Booking Screen.
 */
@Composable
fun ColdStorageScreen(
    hubs: List<ColdStorageHub>,
    bookings: List<ColdStorageBooking>,
    onBookStorage: (hub: ColdStorageHub, cropName: String, tons: Double, days: Int) -> Unit,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit = {},
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    var selectedHubForBooking by remember { mutableStateOf<ColdStorageHub?>(null) }
    var cropName by remember { mutableStateOf("طماطم / خضار طازجة") }
    var tonsInput by remember { mutableStateOf("2") }
    var daysInput by remember { mutableStateOf("7") }

    selectedHubForBooking?.let { hub ->
        val tons = tonsInput.toDoubleOrNull()?.coerceAtLeast(0.5) ?: 1.0
        val days = daysInput.toIntOrNull()?.coerceAtLeast(1) ?: 7
        val total = tons * days * hub.ratePerTonDayMad
        AlertDialog(
            onDismissRequest = { selectedHubForBooking = null },
            title = { Text("حجز غرفة تبريد: ${hub.nameAr}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = cropName,
                        onValueChange = { cropName = it },
                        label = { Text("نوع المحصول") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("cold_booking_crop_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = tonsInput,
                            onValueChange = { tonsInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("الكمية (طن)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = daysInput,
                            onValueChange = { daysInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("عدد الأيام") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PrimarySoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("التكلفة التقديرية (${formatMad(hub.ratePerTonDayMad)} / طن / يوم)", style = MaterialTheme.typography.labelSmall, color = PrimaryHarvest)
                            Text(formatMad(total), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = PrimaryHarvest)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBookStorage(hub, cropName.ifBlank { "محصول فلاحي" }, tons, days)
                        selectedHubForBooking = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("cold_booking_confirm_button"),
                ) {
                    Text("تأكيد الحجز")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedHubForBooking = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("إلغاء")
                }
            },
        )
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            Surface(
                color = cs.surfaceContainerLowest,
                shadowElevation = 2.dp,
                border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("cold_storage_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = cs.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("محطات التبريد والتلفيف (Frigo)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("احمِ محصولك من التلف حتى البيع بأحسن ثمن", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("cold_storage_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(hubs, key = { it.id }) { hub ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("cold_hub_card_${hub.id}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(hub.nameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                                Text("${hub.cityAr} • ${hub.regionAr}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = PrimarySoft) {
                                Text(
                                    text = hub.tempRangeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PrimaryHarvest,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("المتاح: ${hub.availableTons} / ${hub.capacityTons} طن", style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                            Text("التعريفة: ${formatMad(hub.ratePerTonDayMad)}/طن/يوم", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                        }
                        Text(
                            text = "${hub.certificationAr}${if (hub.hasPackingStation) " • يتوفر فرز وتلفيف" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { selectedHubForBooking = hub },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("cold_book_btn_${hub.id}"),
                            ) {
                                Icon(Icons.Rounded.AcUnit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("حجز مساحة تبريد")
                            }
                            if (hub.phone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val ok = openPhoneDialer(context, hub.phone)
                                        if (!ok) onShowMessage("الهاتف: ${hub.phone}")
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = "اتصال بالمحطة", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (bookings.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("حجوزاتي المسجلة (${bookings.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                }
                items(bookings, key = { it.id }) { booking ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PrimarySoft,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${booking.hubNameAr} • ${booking.cropNameAr}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest)
                                Text("${booking.quantityTons} طن لمدة ${booking.durationDays} يوم • ${booking.statusAr}", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariantOlive)
                            }
                            Text(formatMad(booking.totalMad), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = PrimaryHarvest)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Escrow Dispute & Damage / Weight Discrepancy Resolution Screen.
 * Freezes escrow until admin mediation resolves the case. Uses Android Photo Picker (zero storage permission).
 */
@Composable
fun EscrowDisputeScreen(
    disputes: List<EscrowDispute>,
    defaultOrderId: String = "FM-2041",
    defaultCounterpartName: String = "الطرف الثاني في المعاملة",
    defaultAmountMad: Double = 1250.0,
    onCreateDispute: (orderId: String, counterpart: String, reason: DisputeReason, desc: String, amountMad: Double, photoUri: String?) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    var orderIdInput by remember { mutableStateOf(defaultOrderId) }
    var counterpartInput by remember { mutableStateOf(defaultCounterpartName) }
    var selectedReason by remember { mutableStateOf(DisputeReason.WEIGHT_MISMATCH) }
    var descriptionInput by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf(defaultAmountMad.toInt().toString()) }
    var evidenceUri by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) evidenceUri = uri.toString()
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            Surface(
                color = cs.surfaceContainerLowest,
                shadowElevation = 2.dp,
                border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("disputes_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = cs.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("إدارة النزاعات وحماية الضمان", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("تجميد مبلغ الصفقة مؤقتاً حتى مراجعة الدليل والوساطة", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("disputes_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("فتح نزاع جديد", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = orderIdInput,
                                onValueChange = { orderIdInput = it },
                                label = { Text("رقم الطلب") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("dispute_order_id_input"),
                            )
                            OutlinedTextField(
                                value = amountInput,
                                onValueChange = { amountInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("المبلغ (د.م)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(
                            value = counterpartInput,
                            onValueChange = { counterpartInput = it },
                            label = { Text("الطرف المعني (فلاح / تاجر / ناقل)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text("سبب النزاع:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(DisputeReason.entries) { reason ->
                                FilterChip(
                                    selected = selectedReason == reason,
                                    onClick = { selectedReason = reason },
                                    label = { Text(reason.labelAr) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = descriptionInput,
                            onValueChange = { descriptionInput = it },
                            label = { Text("اشرح الإشكال (مثال: فرق وزن الباسكول أو كاجوات ناقصة)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("dispute_description_input"),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("dispute_attach_evidence_button"),
                            ) {
                                Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (evidenceUri == null) "إرفاق صورة دليل" else "تغيير صورة الدليل")
                            }
                            if (evidenceUri != null) {
                                val bmp = rememberUriImageBitmap(evidenceUri)
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = "صورة دليل النزاع",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)),
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                if (descriptionInput.isNotBlank()) {
                                    onCreateDispute(
                                        orderIdInput.ifBlank { "FM-000" },
                                        counterpartInput.ifBlank { "الطرف الثاني" },
                                        selectedReason,
                                        descriptionInput.trim(),
                                        amountInput.toDoubleOrNull() ?: 0.0,
                                        evidenceUri,
                                    )
                                    descriptionInput = ""
                                    evidenceUri = null
                                }
                            },
                            enabled = descriptionInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dispute_submit_button"),
                        ) {
                            Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إرسال النزاع وتجميد الضمان مؤقتاً")
                        }
                    }
                }
            }

            item {
                Text("سجل النزاعات والوساطة (${disputes.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
            }

            items(disputes, key = { it.id }) { dispute ->
                val statusColor = when (dispute.status) {
                    DisputeStatus.OPEN -> ErrorRed
                    DisputeStatus.UNDER_REVIEW -> SecondaryAmber
                    DisputeStatus.RESOLVED_RELEASE -> FarmGreenPrimary
                    DisputeStatus.RESOLVED_REFUND -> cs.primary
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().testTag("dispute_item_${dispute.id}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("طلب #${dispute.orderId}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            Surface(shape = RoundedCornerShape(999.dp), color = statusColor.copy(alpha = 0.14f)) {
                                Text(dispute.status.labelAr, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = statusColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        Text("${dispute.reason.labelAr} • ${formatMad(dispute.disputedAmountMad)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.primary)
                        Text(dispute.description, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        if (!dispute.adminNote.isNullOrBlank()) {
                            Text("قرار الوسيط: ${dispute.adminNote}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
                        }
                    }
                }
            }
        }
    }
}
