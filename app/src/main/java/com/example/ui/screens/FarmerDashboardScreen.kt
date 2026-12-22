package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AddCropTab
import com.example.model.FarmerCropTab
import com.example.model.PendingCropDraft
import com.example.model.Product
import com.example.state.formatMad
import com.example.ui.components.FellahSubHeader
import com.example.ui.components.VerifiedFarmChip
import com.example.ui.theme.*
import com.example.util.rememberUriImageBitmap

/**
 * Screen _3: Farmer Dashboard.
 */
@Composable
fun FarmerDashboardScreen(
    products: List<Product>,
    walletBalanceMad: Double,
    onBack: () -> Unit,
    onAddCrop: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenCropModal: (Product, FarmerCropTab) -> Unit = { _, _ -> },
) {
    BackHandler { onBack() }
    var showAllProducts by remember { mutableStateOf(false) }
    val visibleProducts = if (showAllProducts) products else products.take(6)
    val totalStockKg = remember(products) { products.sumOf { it.stockKg } }
    val avgRating = remember(products) {
        if (products.isEmpty()) 4.8 else products.map { it.rating }.average()
    }

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = {
            FellahSubHeader(
                title = "لوحة الفلاح",
                onBack = onBack,
                actionIcon = Icons.Rounded.AddCircle,
                actionDescription = "محصول جديد",
                onAction = onAddCrop,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddCrop,
                containerColor = FarmGreenAction,
                contentColor = SurfaceLowest,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("محصول جديد", style = MaterialTheme.typography.labelLarge) },
                modifier = Modifier.testTag("farmer_add_crop_fab"),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Farmer Identity Header Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = FarmGreenPrimary,
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.img_farmer_avatar),
                                contentDescription = "أحمد الفلاحي",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(CircleShape),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("أحمد الفلاحي", style = MaterialTheme.typography.titleLarge, color = SurfaceLowest)
                                    Surface(shape = RoundedCornerShape(999.dp), color = FarmGreenFixed) {
                                        Text("معتمد", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnFarmGreenFixed, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = FarmGreenFixed, modifier = Modifier.size(14.dp))
                                    Text("جهة سوس ماسة - إقليم تارودانت", style = MaterialTheme.typography.labelSmall, color = SurfaceLowest.copy(alpha = 0.9f))
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FarmerKpiBox("${totalStockKg}", "كغ متوفر", Modifier.weight(1f))
                            FarmerKpiBox(formatMad(walletBalanceMad), "الرصيد المتاح", Modifier.weight(1.3f))
                            FarmerKpiBox(String.format(java.util.Locale.US, "%.1f ★", avgRating), "التقييم", Modifier.weight(0.9f))
                        }
                    }
                }
            }

            // Quick Actions Row
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickActionTile("المحفظة", Icons.Rounded.AccountBalanceWallet, Modifier.weight(1f), onOpenWallet)
                    QuickActionTile("التقارير", Icons.Rounded.BarChart, Modifier.weight(1f), onOpenReports)
                    QuickActionTile("الطقس", Icons.Rounded.WbSunny, Modifier.weight(1f), onOpenWeather)
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("محاصيلي المعروضة (${products.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                    VerifiedFarmChip("موسم 2026")
                }
            }

            items(visibleProducts, key = { it.id }) { p ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceLowest,
                    border = BorderStroke(1.dp, CardBorderSage),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCropModal(p, FarmerCropTab.PRICE) },
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        val pickedBmp = rememberUriImageBitmap(p.imageUri)
                        if (pickedBmp != null) {
                            Image(
                                bitmap = pickedBmp,
                                contentDescription = p.nameAr,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                            )
                        } else {
                            Image(
                                painter = painterResource(id = p.imageRes),
                                contentDescription = p.nameAr,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.nameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                            Text("المخزون: ${p.stockKg} ${p.unitAr} • ${p.originAr}", style = MaterialTheme.typography.labelSmall, color = OutlineSage, maxLines = 1)
                            Text("${formatMad(p.priceMad)} / ${p.unitAr}", style = MaterialTheme.typography.labelLarge, color = FarmGreenPrimary)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(shape = RoundedCornerShape(999.dp), color = FarmGreenBright.copy(alpha = 0.14f)) {
                                Text("نشط", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                            Text(
                                text = "تعديل / ترويج",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SecondaryAmber,
                            )
                        }
                    }
                }
            }

            if (products.size > 6) {
                item {
                    OutlinedButton(
                        onClick = { showAllProducts = !showAllProducts },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, FarmGreenPrimary),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(
                            text = if (showAllProducts) "إظهار أقل" else "عرض كل المحاصيل (${products.size})",
                            color = FarmGreenPrimary,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FarmerKpiBox(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceLowest.copy(alpha = 0.16f),
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = SurfaceLowest, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = SurfaceLowest.copy(alpha = 0.88f), maxLines = 1)
        }
    }
}

@Composable
private fun QuickActionTile(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, CardBorderSage),
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
        }
    }
}

/**
 * Screen fellah_market_2: Add New Crop 3-Step Wizard.
 */
@Composable
fun AddCropWizardScreen(
    onBack: () -> Unit,
    onPublish: (name: String, categoryId: String, priceMad: Double, quantityKg: Int, region: String) -> Unit,
    onOpenAddCropSheet: ((PendingCropDraft, AddCropTab) -> Unit)? = null,
) {
    BackHandler { onBack() }
    var step by remember { mutableIntStateOf(1) }
    var cropName by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("produce") }
    var priceText by remember { mutableStateOf("14") }
    var quantityText by remember { mutableStateOf("150") }
    var region by remember { mutableStateOf("جهة سوس ماسة - تارودانت") }
    var hasOnssa by remember { mutableStateOf(true) }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) pickedImageUri = uri
    }
    val pickedBitmap = rememberUriImageBitmap(pickedImageUri?.toString())

    val progress = step / 3f

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = {
            FellahSubHeader(
                title = "إضافة محصول جديد",
                onBack = onBack,
                actionIcon = Icons.Rounded.DeleteOutline,
                actionDescription = "حذف المسودة",
                onAction = {
                    val draft = PendingCropDraft(
                        name = cropName.ifBlank { "طماطم كرزية سوس" },
                        categoryId = selectedCategory,
                        priceMad = priceText.toDoubleOrNull() ?: 14.0,
                        quantityKg = quantityText.toIntOrNull() ?: 100,
                        region = region,
                        hasOnssa = hasOnssa,
                        imageUri = pickedImageUri?.toString(),
                    )
                    onOpenAddCropSheet?.invoke(draft, AddCropTab.DELETE)
                },
            )
        },
        bottomBar = {
            Surface(color = SurfaceLowest, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (step > 1) {
                        OutlinedButton(
                            onClick = { step-- },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, FarmGreenPrimary),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text("السابق", color = FarmGreenPrimary)
                        }
                    }
                    Button(
                        onClick = {
                            if (step < 3) step++
                            else {
                                val draft = PendingCropDraft(
                                    name = cropName.ifBlank { "طماطم كرزية سوس" },
                                    categoryId = selectedCategory,
                                    priceMad = priceText.toDoubleOrNull() ?: 14.0,
                                    quantityKg = quantityText.toIntOrNull() ?: 100,
                                    region = region,
                                    hasOnssa = hasOnssa,
                                    imageUri = pickedImageUri?.toString(),
                                )
                                if (onOpenAddCropSheet != null) {
                                    onOpenAddCropSheet(draft, AddCropTab.PREVIEW)
                                } else {
                                    onPublish(draft.name, draft.categoryId, draft.priceMad, draft.quantityKg, draft.region)
                                }
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                        modifier = Modifier.weight(1.5f).height(48.dp).testTag("add_crop_next_button"),
                    ) {
                        Text(if (step < 3) "الخطوة التالية" else "معاينة ونشر المحصول", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Wizard Progress Card
            Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الخطوة $step من 3: ${when (step) { 1 -> "البيانات الأساسية"; 2 -> "التسعير والكميات"; else -> "الموقع والشهادات" }}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("${(progress * 100).toInt()}% مكتمل", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                        color = FarmGreenAction,
                        trackColor = SurfaceLow,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        WizardStepLabel("المحصول", step >= 1)
                        WizardStepLabel("التسعير والكميات", step >= 2)
                        WizardStepLabel("الموقع والشهادات", step >= 3)
                    }
                }
            }

            when (step) {
                1 -> {
                    Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.AddAPhoto, contentDescription = null, tint = FarmGreenPrimary)
                                Text("صور المحصول الطازج", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            Text("التقط صوراً حية لثمارك من الضيعة أو صناديق الجني لجذب المشترين والمطاعم والأسواق.", style = MaterialTheme.typography.bodySmall, color = OutlineSage)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                ) {
                                    if (pickedBitmap != null) {
                                        Image(bitmap = pickedBitmap, contentDescription = "صورة المحصول", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    } else {
                                        Image(painter = painterResource(R.drawable.img_prod_tomatoes), contentDescription = "صورة رئيسية", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                    Surface(shape = RoundedCornerShape(999.dp), color = FarmGreenPrimary, modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp)) {
                                        Text(if (pickedBitmap != null) "مرفوعة" else "رئيسية", color = SurfaceLowest, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = SurfaceLow,
                                    border = BorderStroke(1.5.dp, FarmGreenPrimary.copy(alpha = 0.4f)),
                                ) {
                                    Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "اختيار صورة", tint = FarmGreenPrimary)
                                        Text("اختر صورة", style = MaterialTheme.typography.labelSmall, color = FarmGreenPrimary)
                                    }
                                }
                            }
                            Surface(shape = RoundedCornerShape(12.dp), color = FarmGreenPrimary.copy(alpha = 0.08f)) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(16.dp))
                                    Text("الصور الواضحة التي تُظهر الصندوق والختم ترفع سرعة البيع بنسبة 40%.", style = MaterialTheme.typography.labelSmall, color = FarmGreenPrimary)
                                }
                            }
                        }
                    }

                    Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("بيانات المحصول والصنف", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(
                                value = cropName,
                                onValueChange = { cropName = it },
                                label = { Text("اسم المحصول (مثال: طماطم كرزية)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text("تصنيف المنتوج الفلاحي", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("produce" to "خضروات", "crops" to "حبوب", "honey" to "عسل", "seeds" to "بذور").forEach { (id, label) ->
                                    FilterChip(
                                        selected = selectedCategory == id,
                                        onClick = { selectedCategory = id },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }
                    }
                }
                2 -> {
                    Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("التسعير والكميات المتاحة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(
                                value = priceText,
                                onValueChange = { priceText = it },
                                label = { Text("السعر المقترح (د.م / كغ)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = quantityText,
                                onValueChange = { quantityText = it },
                                label = { Text("الكمية الإجمالية (كغ)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                else -> {
                    Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("الموقع الجغرافي والشهادات", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(
                                value = region,
                                onValueChange = { region = it },
                                label = { Text("الجهة / الإقليم") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("شهادة السلامة الصحية ONSSA", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("تمنح منتجك شارة فلاح معتمد", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                                }
                                Switch(
                                    checked = hasOnssa,
                                    onCheckedChange = { hasOnssa = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = FarmGreenAction),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardStepLabel(label: String, active: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(
            if (active) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (active) FarmGreenPrimary else OutlineSage,
            modifier = Modifier.size(14.dp),
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) FarmGreenPrimary else OutlineSage)
    }
}
