package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.FlashAuction
import com.example.model.MoroccanRegions
import com.example.state.formatMad
import com.example.ui.theme.*
import com.example.util.rememberVoiceReadout

/**
 * Flash Harvest Auctions (المزاد اليومي السريع — تصفية 6 ساعات قبل التلف).
 */
@Composable
fun FlashAuctionsScreen(
    auctions: List<FlashAuction>,
    defaultRegion: String,
    onPlaceBid: (auctionId: String, amountMad: Double) -> Unit,
    onCreateAuction: (cropName: String, weightKg: Int, startPriceMad: Double, hoursLeft: Int, region: String) -> Unit,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit = {},
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val tts = rememberVoiceReadout()
    var activeBidAuction by remember { mutableStateOf<FlashAuction?>(null) }
    var bidInput by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var cropInput by remember { mutableStateOf("فراولة طازجة (تصفية سريعة)") }
    var weightInput by remember { mutableStateOf("150") }
    var startPriceInput by remember { mutableStateOf("900") }
    var hoursInput by remember { mutableStateOf("6") }
    var selectedRegion by remember { mutableStateOf(MoroccanRegions.ALL) }
    val filteredAuctions = remember(auctions, selectedRegion) {
        auctions.filter { MoroccanRegions.matches(it.regionAr, selectedRegion) }
    }

    activeBidAuction?.let { auc ->
        val minBid = auc.currentBidMad + 50.0
        AlertDialog(
            onDismissRequest = { activeBidAuction = null },
            title = { Text("تقديم مزايدة سريعة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${auc.cropNameAr} (${auc.weightKg} كغ)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("أعلى عرض حالي: ${formatMad(auc.currentBidMad)} — الحد الأدنى الجديد: ${formatMad(minBid)}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    OutlinedTextField(
                        value = bidInput,
                        onValueChange = { bidInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("مبلغ المزايدة (د.م)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("auction_bid_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = bidInput.toDoubleOrNull() ?: minBid
                        onPlaceBid(auc.id, amount)
                        activeBidAuction = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("auction_confirm_bid_button"),
                ) { Text("تثبيت العرض") }
            },
            dismissButton = {
                TextButton(onClick = { activeBidAuction = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
            },
        )
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("إطلاق مزاد سريع (تصفية اليوم)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cropInput,
                        onValueChange = { cropInput = it },
                        label = { Text("اسم المحصول") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("auction_create_crop_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = weightInput,
                            onValueChange = { weightInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("الوزن (كغ)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = startPriceInput,
                            onValueChange = { startPriceInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("سعر البدء (د.م)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = hoursInput,
                        onValueChange = { hoursInput = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("مدة المزاد (ساعات)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateAuction(
                            cropInput.ifBlank { "محصول طازج" },
                            weightInput.toIntOrNull()?.coerceAtLeast(10) ?: 100,
                            startPriceInput.toDoubleOrNull()?.coerceAtLeast(50.0) ?: 500.0,
                            hoursInput.toIntOrNull()?.coerceIn(1, 24) ?: 6,
                            defaultRegion,
                        )
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("auction_create_submit_button"),
                ) { Text("نشر المزاد") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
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
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("auctions_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = cs.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("المزاد اليومي السريع (6 ساعات)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("بيع فوري للمحاصيل الطازجة قبل التلف", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                    }
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Rounded.Gavel, contentDescription = null) },
                text = { Text("مزاد سريع") },
                containerColor = ErrorRed,
                contentColor = cs.onError,
                modifier = Modifier.testTag("auctions_create_fab"),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("auctions_screen"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NationalRegionFilterRow(
                    selectedRegion = selectedRegion,
                    onSelectRegion = { selectedRegion = it },
                )
            }
            if (filteredAuctions.isEmpty()) {
                item {
                    Text(
                        text = "لا توجد مزادات سريعة مفتوحة في جهة $selectedRegion حالياً.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            items(filteredAuctions, key = { it.id }) { auc ->
                val hrs = auc.minutesRemaining / 60
                val mins = auc.minutesRemaining % 60
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, if (auc.minutesRemaining <= 90) ErrorRed.copy(alpha = 0.55f) else cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("auction_card_${auc.id}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(auc.cropNameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                                Text("${auc.sellerNameAr} • ${auc.regionAr} • ${auc.weightKg} كغ", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = WarningSoft) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(14.dp))
                                    Text("${hrs}س ${mins}د", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ErrorRed)
                                }
                            }
                        }
                        Surface(shape = RoundedCornerShape(12.dp), color = PrimarySoft, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("أعلى عرض حالي (${auc.bidsCount} مزايدات)", style = MaterialTheme.typography.labelSmall, color = PrimaryHarvest)
                                    Text(formatMad(auc.currentBidMad), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = PrimaryHarvest)
                                }
                                Text(auc.highestBidderName.ifBlank { "لا يوجد بعد" }, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariantOlive)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    bidInput = (auc.currentBidMad + 50.0).toInt().toString()
                                    activeBidAuction = auc
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("auction_bid_btn_${auc.id}"),
                            ) {
                                Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("قدّم عرضاً أعلى")
                            }
                            OutlinedIconButton(
                                onClick = {
                                    val spoken = "مزاد سريع على ${auc.cropNameAr} وزن ${auc.weightKg} كيلوغرام. أعلى عرض حالي ${formatMad(auc.currentBidMad)}."
                                    if (!tts.speak(spoken)) onShowMessage("تم تجهيز القراءة الصوتية للمزاد")
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "قراءة تفاصيل المزاد صوتياً", tint = cs.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
