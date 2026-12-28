package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.state.formatMad
import com.example.ui.theme.*

/**
 * Cooperative Group Input Buying (الشراء الجماعي للمدخلات الفلاحية).
 */
@Composable
fun GroupInputBuyScreen(
    deals: List<GroupInputDeal>,
    onJoinDeal: (dealId: String, qty: Int) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    var selectedCategory by remember { mutableStateOf(InputCategory.ALL) }
    var selectedRegion by remember { mutableStateOf(MoroccanRegions.ALL) }
    var activeDeal by remember { mutableStateOf<GroupInputDeal?>(null) }
    var qtyInput by remember { mutableStateOf("5") }

    val filtered = remember(deals, selectedCategory, selectedRegion) {
        deals.filter { d ->
            (selectedCategory == InputCategory.ALL || d.category == selectedCategory) &&
                MoroccanRegions.matches(d.regionAr, selectedRegion)
        }
    }

    activeDeal?.let { deal ->
        val qty = qtyInput.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val savedTotal = (deal.marketPriceMad - deal.factoryPriceMad) * qty
        AlertDialog(
            onDismissRequest = { activeDeal = null },
            title = { Text("الانضمام للطلب الجماعي", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(deal.titleAr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = qtyInput,
                        onValueChange = { qtyInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("الكمية المطلوبة (${deal.unitAr})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("group_buy_qty_input"),
                    )
                    Surface(shape = RoundedCornerShape(12.dp), color = PrimarySoft, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("المبلغ بثمن المصنع: ${formatMad(deal.factoryPriceMad * qty)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest)
                            Text("التوفير التقديري: ${formatMad(savedTotal)}", style = MaterialTheme.typography.labelSmall, color = PrimaryHarvest)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onJoinDeal(deal.id, qty)
                        activeDeal = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("group_buy_confirm_button"),
                ) { Text("تأكيد الانضمام") }
            },
            dismissButton = {
                TextButton(onClick = { activeDeal = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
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
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("group_buy_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = cs.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("الشراء الجماعي للمدخلات", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("أسعار المصنع للبذور والأسمدة والأعلاف والكاجوات", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("group_buy_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(InputCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.labelAr, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("group_buy_cat_${cat.name.lowercase()}"),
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
                        text = "لا توجد صفقات شراء جماعي في جهة $selectedRegion حالياً.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            items(filtered, key = { it.id }) { deal ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("group_buy_card_${deal.id}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(deal.titleAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                                Text("${deal.supplierAr} • ${deal.regionAr}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = PrimarySoft) {
                                Text(
                                    text = "وفر ${deal.savingsPercent}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PrimaryHarvest,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("ثمن المصنع: ${formatMad(deal.factoryPriceMad)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = cs.primary)
                            Text("السوق: ${formatMad(deal.marketPriceMad)}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        LinearProgressIndicator(
                            progress = { deal.progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                            color = FarmGreenAction,
                            trackColor = PrimarySoft,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${deal.pledgedQty} / ${deal.targetQty} ${deal.unitAr}", style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
                            Text("${deal.participantsCount} مشارك • ${deal.deadlineLabel}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        if (deal.joinedByMeQty > 0) {
                            Surface(shape = RoundedCornerShape(10.dp), color = WarningSoft) {
                                Text(
                                    text = "انضممت بكمية: ${deal.joinedByMeQty} ${deal.unitAr} ✓",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OnWarningSoft,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                        Button(
                            onClick = { activeDeal = deal },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("group_buy_join_${deal.id}"),
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("الانضمام للطلب الجماعي")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pre-Harvest & Recurring Supply Contracts (العقود الموسمية والتزويد المستمر).
 */
@Composable
fun PreHarvestContractsScreen(
    contracts: List<PreHarvestContract>,
    userName: String,
    defaultRegion: String,
    onCreateContract: (buyerName: String, cropName: String, qtyKg: Int, pricePerKg: Double, freq: ContractFrequency, harvestDate: String, region: String) -> Unit,
    onUpdateStatus: (contractId: String, status: SupplyContractStatus) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    var showCreateDialog by remember { mutableStateOf(false) }
    var buyerName by remember { mutableStateOf("مطعم وفندق أطلس مراكش") }
    var cropName by remember { mutableStateOf("طماطم مائدة") }
    var qtyInput by remember { mutableStateOf("500") }
    var priceInput by remember { mutableStateOf("4.8") }
    var harvestDate by remember { mutableStateOf("كل يوم إثنين — بداية الموسم") }
    var selectedFreq by remember { mutableStateOf(ContractFrequency.WEEKLY) }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("إنشاء عقد تزويد / ما قبل الحصاد", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = buyerName,
                        onValueChange = { buyerName = it },
                        label = { Text("المشتري (فندق / مطعم / تاجر)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contract_buyer_input"),
                    )
                    OutlinedTextField(
                        value = cropName,
                        onValueChange = { cropName = it },
                        label = { Text("المحصول") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyInput,
                            onValueChange = { qtyInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("الكمية (كغ)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = priceInput,
                            onValueChange = { priceInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("الثمن/كغ") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ContractFrequency.entries) { f ->
                            FilterChip(
                                selected = selectedFreq == f,
                                onClick = { selectedFreq = f },
                                label = { Text(f.labelAr) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = harvestDate,
                        onValueChange = { harvestDate = it },
                        label = { Text("موعد الحصاد / التسليم") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateContract(
                            buyerName.ifBlank { userName },
                            cropName.ifBlank { "محصول فلاحي" },
                            qtyInput.toIntOrNull()?.coerceAtLeast(10) ?: 100,
                            priceInput.toDoubleOrNull()?.coerceAtLeast(0.5) ?: 5.0,
                            selectedFreq,
                            harvestDate.ifBlank { "عند الحصاد" },
                            defaultRegion,
                        )
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("contract_submit_button"),
                ) { Text("حفظ العقد") }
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
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("contracts_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = cs.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("العقود الموسمية والتزويد المستمر", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("بيع المحصول قبل الحصاد باتفاق ثابت مع المشترين", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("عقد جديد") },
                containerColor = FarmGreenAction,
                contentColor = cs.onPrimary,
                modifier = Modifier.testTag("contracts_create_fab"),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("contracts_screen"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(contracts, key = { it.id }) { c ->
                val deliveryTotal = c.qtyPerDeliveryKg * c.agreedPricePerKgMad
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("contract_card_${c.id}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.cropNameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                                Text("${c.buyerNameAr} ↔ ${c.farmerNameAr}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (c.status == SupplyContractStatus.ACTIVE) PrimarySoft else WarningSoft,
                            ) {
                                Text(
                                    text = c.status.labelAr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (c.status == SupplyContractStatus.ACTIVE) PrimaryHarvest else OnWarningSoft,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text("${c.qtyPerDeliveryKg} كغ ${c.frequency.labelAr} • ${formatMad(c.agreedPricePerKgMad)}/كغ (${formatMad(deliveryTotal)} / تسليمة)", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                        Text("${c.harvestDateLabel} • ${c.regionAr}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        if (c.status == SupplyContractStatus.OPEN) {
                            Button(
                                onClick = { onUpdateStatus(c.id, SupplyContractStatus.ACTIVE) },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("contract_activate_${c.id}"),
                            ) { Text("اعتماد وتفعيل العقد") }
                        } else if (c.status == SupplyContractStatus.ACTIVE) {
                            OutlinedButton(
                                onClick = { onUpdateStatus(c.id, SupplyContractStatus.PAUSED) },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) { Text("إيقاف مؤقت") }
                        }
                    }
                }
            }
        }
    }
}
