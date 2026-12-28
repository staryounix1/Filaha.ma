package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.state.formatMad
import com.example.ui.theme.*
import com.example.util.QrCodeGenerator
import com.example.util.openPhoneDialer
import com.example.util.rememberVoiceReadout
import com.example.util.sharePlainText

/**
 * Agricultural Machinery Rental Marketplace (الماكينة والكراء الفلاحي).
 */
@Composable
fun MachineryRentalScreen(
    listings: List<MachineryListing>,
    bookings: List<MachineryBooking>,
    onBookMachinery: (listing: MachineryListing, byHectare: Boolean, qty: Int, dateLabel: String) -> Unit,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit = {},
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    var selectedType by remember { mutableStateOf(MachineryType.ALL) }
    var selectedRegion by remember { mutableStateOf(MoroccanRegions.ALL) }
    var activeListing by remember { mutableStateOf<MachineryListing?>(null) }
    var byHectare by remember { mutableStateOf(false) }
    var qtyInput by remember { mutableStateOf("2") }
    var dateInput by remember { mutableStateOf("الأسبوع القادم") }

    val filtered = remember(listings, selectedType, selectedRegion) {
        listings.filter { m ->
            (selectedType == MachineryType.ALL || m.type == selectedType) &&
                MoroccanRegions.matches(m.regionAr, selectedRegion)
        }
    }

    activeListing?.let { item ->
        val qty = qtyInput.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val unitRate = if (byHectare) item.pricePerHaMad else item.pricePerDayMad
        AlertDialog(
            onDismissRequest = { activeListing = null },
            title = { Text("حجز الآلية: ${item.type.labelAr}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(item.titleAr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !byHectare,
                            onClick = { byHectare = false },
                            label = { Text("باليوم (${formatMad(item.pricePerDayMad)})") },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        )
                        FilterChip(
                            selected = byHectare,
                            onClick = { byHectare = true },
                            label = { Text("بالهكتار (${formatMad(item.pricePerHaMad)})") },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        )
                    }
                    OutlinedTextField(
                        value = qtyInput,
                        onValueChange = { qtyInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text(if (byHectare) "عدد الهكتارات" else "عدد الأيام") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("machinery_qty_input"),
                    )
                    OutlinedTextField(
                        value = dateInput,
                        onValueChange = { dateInput = it },
                        label = { Text("التاريخ المطلوب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Surface(shape = RoundedCornerShape(12.dp), color = PrimarySoft, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "التكلفة التقديرية: ${formatMad(unitRate * qty)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = PrimaryHarvest,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBookMachinery(item, byHectare, qty, dateInput.ifBlank { "قريباً" })
                        activeListing = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("machinery_confirm_button"),
                ) { Text("تأكيد الحجز") }
            },
            dismissButton = {
                TextButton(onClick = { activeListing = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
            },
        )
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            Surface(color = cs.surfaceContainerLowest, shadowElevation = 2.dp, border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.45f))) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("machinery_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = cs.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("الماكينة والكراء الفلاحي", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("جرارات، حصادات ودرونات رش باليوم أو بالهكتار", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("machinery_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MachineryType.entries) { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.labelAr, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("machinery_type_${t.name.lowercase()}"),
                        )
                    }
                }
            }
            item {
                NationalRegionFilterRow(
                    selectedRegion = selectedRegion,
                    onSelectRegion = { selectedRegion = it },
                )
            }
            if (filtered.isEmpty()) {
                item {
                    Text(
                        text = "لا توجد آليات متاحة في جهة $selectedRegion حالياً.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            items(filtered, key = { it.id }) { m ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("machinery_card_${m.id}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.titleAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                                Text("${m.ownerNameAr} • ${m.regionAr}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = PrimarySoft) {
                                Text("★ ${m.rating}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                        Text(m.specsAr, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("باليوم: ${formatMad(m.pricePerDayMad)}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                            Text("بالهكتار: ${formatMad(m.pricePerHaMad)}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = HarvestGold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { activeListing = m },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("machinery_book_${m.id}"),
                            ) {
                                Icon(Icons.Rounded.Agriculture, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("حجز الآلية")
                            }
                            OutlinedButton(
                                onClick = {
                                    val ok = openPhoneDialer(context, m.ownerPhone)
                                    if (!ok) onShowMessage("الهاتف: ${m.ownerPhone}")
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = "اتصال بالمالك", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            if (bookings.isNotEmpty()) {
                item {
                    Text("حجوزات الآليات (${bookings.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                }
                items(bookings, key = { it.id }) { b ->
                    Surface(shape = RoundedCornerShape(14.dp), color = PrimarySoft, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.listingTitleAr, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest)
                                Text("${b.quantity} ${b.unitLabel} • ${b.dateLabel}", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariantOlive)
                            }
                            Text(formatMad(b.totalMad), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = PrimaryHarvest)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Crop Traceability & ONSSA Quality QR Passport Screen (بطاقة التتبع QR).
 */
@Composable
fun QrPassportScreen(
    products: List<Product>,
    farmerRegion: String,
    farmerName: String,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit = {},
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val tts = rememberVoiceReadout()
    val safeProducts = remember(products) {
        if (products.isNotEmpty()) products else emptyList()
    }
    var selectedProductId by remember(safeProducts) {
        mutableStateOf(safeProducts.firstOrNull()?.id ?: "demo")
    }
    val selected = safeProducts.firstOrNull { it.id == selectedProductId }
    val passportCode = "FM-QR-${selected?.id?.take(6)?.uppercase() ?: "SOUSS1"}"
    val payload = "https://fellahmarket.ma/qr/$passportCode"
    val matrix = remember(payload) { QrCodeGenerator.encode(payload) }

    val summarySpeech = if (selected != null) {
        "بطاقة تتبع محصول ${selected.nameAr}، المصدر ${selected.originAr.ifBlank { farmerRegion }}، التعاونية ${selected.sellerNameAr.ifBlank { farmerName }}، الثمن ${formatMad(selected.priceMad)} لل${selected.unitAr}، ${selected.certAr}."
    } else {
        "بطاقة تتبع فلاح ماركت الرقمية برمز كيو آر."
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            Surface(color = cs.surfaceContainerLowest, shadowElevation = 2.dp, border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.45f))) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("qr_passport_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = cs.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("بطاقة التتبع (QR) وجودة ONSSA", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("رمز حقيقي قابل للمسح يوثق مصدر المحصول والقطف", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                    IconButton(
                        onClick = {
                            val ok = tts.speak(summarySpeech)
                            if (!ok) onShowMessage("تم تجهيز القراءة الصوتية: فعّل محرك TTS العربي على الجهاز")
                        },
                        modifier = Modifier.size(48.dp).testTag("qr_voice_readout_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "قراءة البطاقة صوتياً", tint = cs.primary)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("qr_passport_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (safeProducts.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(safeProducts, key = { it.id }) { prod ->
                            FilterChip(
                                selected = prod.id == selectedProductId,
                                onClick = { selectedProductId = prod.id },
                                label = { Text(prod.nameAr, maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("qr_product_${prod.id}"),
                            )
                        }
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.5.dp, FarmGreenAction.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().testTag("qr_passport_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(shape = RoundedCornerShape(999.dp), color = PrimarySoft) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = PrimaryHarvest, modifier = Modifier.size(16.dp))
                                Text("شهادة تتبع فلاح ماركت • $passportCode", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest)
                            }
                        }

                        // Real ISO/IEC 18004 QR code drawn on Compose Canvas
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .background(Color.White, RoundedCornerShape(16.dp))
                                .padding(14.dp)
                                .testTag("qr_code_canvas"),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val dim = matrix.size
                                val cell = size.width / dim.toFloat()
                                for (r in 0 until dim) {
                                    for (c in 0 until dim) {
                                        if (matrix[r][c]) {
                                            drawRect(
                                                color = Color(0xFF142410),
                                                topLeft = Offset(c * cell, r * cell),
                                                size = Size(cell + 0.4f, cell + 0.4f),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = selected?.nameAr ?: "محصول فلاحي مغربي معتمد",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = cs.onSurface,
                        )
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                        PassportDetailRow("التعاونية / المنتج", selected?.sellerNameAr?.ifBlank { farmerName } ?: farmerName)
                        PassportDetailRow("الجهة والمصدر", selected?.originAr?.ifBlank { farmerRegion } ?: farmerRegion)
                        PassportDetailRow("تاريخ القطف", selected?.harvestDate?.takeIf { it.isNotBlank() } ?: "حصاد طازج — اليوم")
                        PassportDetailRow("المطابقة الصحية", selected?.onssaCertNumber?.takeIf { it.isNotBlank() }?.let { "ONSSA • رقم $it" } ?: "ONSSA / قابلية التتبع الرقمية")
                        PassportDetailRow("السعر المعلن", if (selected != null) "${formatMad(selected.priceMad)} / ${selected.unitAr}" else "حسب المزاد")

                        Button(
                            onClick = {
                                val shareBody = "$summarySpeech\nالرابط: $payload"
                                val ok = sharePlainText(context, "بطاقة تتبع محصول - فلاح ماركت", shareBody)
                                if (!ok) onShowMessage("تم تجهيز نص البطاقة: $passportCode")
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("qr_share_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مشاركة بطاقة التتبع (QR)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PassportDetailRow(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
    }
}
