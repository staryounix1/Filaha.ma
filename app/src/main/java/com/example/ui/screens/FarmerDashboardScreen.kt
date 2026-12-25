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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FellahSampleData
import com.example.model.AddCropTab
import com.example.model.FarmerCropTab
import com.example.model.PendingCropDraft
import com.example.model.Product
import com.example.state.formatMad
import com.example.ui.components.FellahSubHeader
import com.example.ui.components.VerifiedFarmChip
import com.example.ui.theme.*
import com.example.util.createCameraImageUri
import com.example.util.rememberUriImageBitmap

private val cropUnits = listOf(
    "كغ",
    "صندوق (قاصة)",
    "خنشة 50 كغ",
    "طن",
    "لتر",
    "ربطة",
    "طقم",
)

private val qualityGrades = listOf(
    "ممتاز — البروميان (Calibre A)",
    "جيد جداً — الدوزيام (Calibre B)",
    "بيو / عضوي",
    "عادي / غير مفروز (توت فنان)",
)

private val harvestReadinessOptions = listOf(
    "جاهز للجني فوراً",
    "على الشجر (جني عند الطلب)",
    "مخزّن مبرّد",
)

private val deliveryOptions = listOf(
    "استلام من الضيعة فقط",
    "متوفر الشحن",
    "شامل التوصيل",
)

private val moroccanRegions = listOf(
    "جهة سوس ماسة - تارودانت",
    "جهة سوس ماسة - اشتوكة أيت باها",
    "جهة مراكش - آسفي",
    "جهة فاس - مكناس",
    "جهة الرباط - سلا - القنيطرة",
    "جهة الدار البيضاء - سطات",
    "جهة بني ملال - خنيفرة",
    "جهة الشرق - بركان",
    "جهة طنجة - تطوان - الحسيمة",
    "جهة درعة - تافيلالت",
    "جهة كلميم - واد نون",
    "جهة العيون - الساقية الحمراء",
)

/**
 * Screen _3: Farmer Dashboard — filtered to the authenticated farmer's own listings.
 */
@Composable
fun FarmerDashboardScreen(
    products: List<Product>,
    currentUserId: String? = null,
    farmerName: String = "أحمد الفلاحي",
    farmerRegion: String = "جهة سوس ماسة - تارودانت",
    walletBalanceMad: Double,
    onBack: () -> Unit,
    onAddCrop: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenCropModal: (Product, FarmerCropTab) -> Unit = { _, _ -> },
) {
    BackHandler { onBack() }
    val ownProducts = remember(products, currentUserId) {
        if (!currentUserId.isNullOrBlank()) {
            products.filter { it.sellerId == currentUserId }
        } else {
            products.filter { it.sellerId == "local_farmer" }
        }
    }
    var showAllProducts by remember { mutableStateOf(false) }
    val visibleProducts = if (showAllProducts) ownProducts else ownProducts.take(6)
    val totalStock = remember(ownProducts) { ownProducts.sumOf { it.stockKg } }
    val avgRating = remember(ownProducts) {
        if (ownProducts.isEmpty()) 0.0 else ownProducts.map { it.rating }.average()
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
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = FarmGreenPrimary,
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.img_farmer_avatar),
                                contentDescription = farmerName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(CircleShape),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(farmerName.ifBlank { "فلاح معتمد" }, style = MaterialTheme.typography.titleLarge, color = SurfaceLowest, maxLines = 1)
                                    Surface(shape = RoundedCornerShape(999.dp), color = FarmGreenFixed) {
                                        Text("فلاح", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnFarmGreenFixed, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = FarmGreenFixed, modifier = Modifier.size(14.dp))
                                    Text(farmerRegion, style = MaterialTheme.typography.labelSmall, color = SurfaceLowest.copy(alpha = 0.9f), maxLines = 1)
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FarmerKpiBox("${ownProducts.size}", "محصول نشط", Modifier.weight(0.95f))
                            FarmerKpiBox("$totalStock", "إجمالي الكمية", Modifier.weight(1f))
                            FarmerKpiBox(formatMad(walletBalanceMad), "الرصيد المتاح", Modifier.weight(1.25f))
                        }
                        if (ownProducts.isNotEmpty()) {
                            Text(
                                text = "متوسط تقييم محاصيلك: ${String.format(java.util.Locale.US, "%.1f ★", avgRating)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FarmGreenFixed,
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickActionTile("المحفظة", Icons.Rounded.AccountBalanceWallet, Modifier.weight(1f), onOpenWallet)
                    QuickActionTile("التقارير", Icons.Rounded.BarChart, Modifier.weight(1f), onOpenReports)
                    QuickActionTile("الطقس", Icons.Rounded.WbSunny, Modifier.weight(1f), onOpenWeather)
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("محاصيلي الخاصة (${ownProducts.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                    VerifiedFarmChip("موسم 2026")
                }
            }

            if (ownProducts.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceLowest,
                        border = BorderStroke(1.dp, CardBorderSage),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.Eco, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(44.dp))
                            Text(
                                text = "لم تنشر أي محصول بعد",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = OnSurfaceCharcoal,
                            )
                            Text(
                                text = "هنا تظهر محاصيلك الخاصة فقط. أضف أول محصول لك مع صوره والسعر ووحدة البيع ليظهر للمشترين.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OutlineSage,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onAddCrop,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("أضف أول محصول", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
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
                            Box(modifier = Modifier.size(64.dp)) {
                                val pickedBmp = rememberUriImageBitmap(p.imageUri ?: p.imageUris.firstOrNull())
                                if (pickedBmp != null) {
                                    Image(
                                        bitmap = pickedBmp,
                                        contentDescription = p.nameAr,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = p.imageRes),
                                        contentDescription = p.nameAr,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                                    )
                                }
                                if (p.imageUris.size > 1) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = FarmGreenPrimary.copy(alpha = 0.88f),
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp),
                                    ) {
                                        Text(
                                            text = "${p.imageUris.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SurfaceLowest,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.nameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                                Text("${p.qualityGrade} • المتوفر: ${p.stockKg} ${p.unitAr}", style = MaterialTheme.typography.labelSmall, color = OutlineSage, maxLines = 1)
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

                if (ownProducts.size > 6) {
                    item {
                        OutlinedButton(
                            onClick = { showAllProducts = !showAllProducts },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, FarmGreenPrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(
                                text = if (showAllProducts) "إظهار أقل" else "عرض كل المحاصيل (${ownProducts.size})",
                                color = FarmGreenPrimary,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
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
 * Screen fellah_market_2: Upgraded 3-Step Add Crop Wizard with multi-photo gallery,
 * direct camera capture, Moroccan selling units, wholesale pricing, validation,
 * auto-saved draft, region dropdown, delivery option, and ONSSA certificate attachment.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddCropWizardScreen(
    initialDraft: PendingCropDraft = PendingCropDraft(),
    isSignedIn: Boolean = false,
    onDraftChanged: (PendingCropDraft) -> Unit = {},
    onBack: () -> Unit,
    onPublish: (name: String, categoryId: String, priceMad: Double, quantityKg: Int, region: String) -> Unit,
    onOpenAddCropSheet: ((PendingCropDraft, AddCropTab) -> Unit)? = null,
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var step by remember { mutableIntStateOf(1) }
    var cropName by remember { mutableStateOf(initialDraft.name) }
    var description by remember { mutableStateOf(initialDraft.descriptionAr) }
    var selectedCategory by remember { mutableStateOf(initialDraft.categoryId) }
    var priceText by remember {
        mutableStateOf(if (initialDraft.priceMad > 0) initialDraft.priceMad.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } else "")
    }
    var wholesalePriceText by remember {
        mutableStateOf(initialDraft.wholesalePriceMad?.takeIf { it > 0 }?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "")
    }
    var quantityText by remember { mutableStateOf(if (initialDraft.quantityKg > 0) initialDraft.quantityKg.toString() else "") }
    var minOrderText by remember { mutableStateOf(initialDraft.minOrderQty.coerceAtLeast(1).toString()) }
    var selectedUnit by remember { mutableStateOf(initialDraft.unitAr.ifBlank { "كغ" }) }
    var selectedQuality by remember { mutableStateOf(initialDraft.qualityGrade.ifBlank { qualityGrades.first() }) }
    var harvestDate by remember { mutableStateOf(initialDraft.harvestDate.ifBlank { "اليوم" }) }
    var region by remember { mutableStateOf(initialDraft.region.ifBlank { moroccanRegions.first() }) }
    var regionMenuOpen by remember { mutableStateOf(false) }
    var deliveryOption by remember { mutableStateOf(initialDraft.deliveryOption.ifBlank { "متوفر الشحن" }) }
    var hasOnssa by remember { mutableStateOf(initialDraft.hasOnssa) }
    var onssaNumber by remember { mutableStateOf(initialDraft.onssaCertNumber) }
    var onssaCertUri by remember { mutableStateOf(initialDraft.onssaCertUri) }
    var harvestReadiness by remember { mutableStateOf(initialDraft.harvestReadiness.ifBlank { harvestReadinessOptions.first() }) }
    var allowGroupTransport by remember { mutableStateOf(initialDraft.allowGroupTransport) }
    var imageUris by remember {
        mutableStateOf(
            if (initialDraft.imageUris.isNotEmpty()) initialDraft.imageUris
            else listOfNotNull(initialDraft.imageUri)
        )
    }
    var stepError by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun buildCurrentDraft(): PendingCropDraft = PendingCropDraft(
        name = cropName.trim(),
        categoryId = selectedCategory,
        priceMad = priceText.replace(",", ".").toDoubleOrNull() ?: 0.0,
        wholesalePriceMad = wholesalePriceText.replace(",", ".").toDoubleOrNull()?.takeIf { it > 0 },
        quantityKg = quantityText.toIntOrNull() ?: 0,
        unitAr = selectedUnit,
        minOrderQty = minOrderText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
        qualityGrade = selectedQuality,
        harvestDate = harvestDate.trim().ifBlank { "اليوم" },
        deliveryOption = deliveryOption,
        region = region,
        hasOnssa = hasOnssa,
        onssaCertNumber = onssaNumber.trim(),
        onssaCertUri = onssaCertUri,
        descriptionAr = description.trim(),
        imageUri = imageUris.firstOrNull(),
        imageUris = imageUris,
        harvestReadiness = harvestReadiness,
        allowGroupTransport = allowGroupTransport,
    )

    // Auto-save draft locally whenever key fields change
    LaunchedEffect(
        cropName, description, selectedCategory, priceText, wholesalePriceText, quantityText,
        minOrderText, selectedUnit, selectedQuality, harvestDate, region, deliveryOption,
        hasOnssa, onssaNumber, onssaCertUri, imageUris, harvestReadiness, allowGroupTransport,
    ) {
        onDraftChanged(buildCurrentDraft())
    }

    val multiPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
    ) { uris ->
        if (uris.isNotEmpty()) {
            imageUris = (imageUris + uris.map { it.toString() }).distinct().take(5)
            stepError = null
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            imageUris = (imageUris + uri.toString()).distinct().take(5)
            stepError = null
        }
    }

    val certPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onssaCertUri = uri.toString()
    }

    fun validateStep(current: Int): String? = when (current) {
        1 -> when {
            cropName.trim().length < 2 -> "يرجى إدخال اسم المحصول (حرفين على الأقل)"
            else -> null
        }
        2 -> {
            val price = priceText.replace(",", ".").toDoubleOrNull() ?: 0.0
            val qty = quantityText.toIntOrNull() ?: 0
            val minOrd = minOrderText.toIntOrNull() ?: 1
            when {
                price <= 0.0 -> "يرجى إدخال سعر بيع صحيح أكبر من 0"
                qty <= 0 -> "يرجى إدخال الكمية المتوفرة بشكل صحيح"
                minOrd < 1 -> "الحد الأدنى للطلب يجب أن يكون 1 على الأقل"
                else -> null
            }
        }
        else -> null
    }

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
                    onOpenAddCropSheet?.invoke(buildCurrentDraft(), AddCropTab.DELETE)
                },
            )
        },
        bottomBar = {
            Surface(color = SurfaceLowest, shadowElevation = 8.dp) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    if (stepError != null) {
                        Text(
                            text = stepError!!,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (step > 1) {
                            OutlinedButton(
                                onClick = {
                                    stepError = null
                                    step--
                                },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, FarmGreenPrimary),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text("السابق", color = FarmGreenPrimary)
                            }
                        }
                        Button(
                            onClick = {
                                val err = validateStep(step)
                                if (err != null) {
                                    stepError = err
                                } else {
                                    stepError = null
                                    if (step < 3) {
                                        step++
                                    } else {
                                        val draft = buildCurrentDraft()
                                        if (onOpenAddCropSheet != null) {
                                            onOpenAddCropSheet(draft, AddCropTab.PREVIEW)
                                        } else {
                                            onPublish(draft.name, draft.categoryId, draft.priceMad, draft.quantityKg, draft.region)
                                        }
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
            if (!isSignedIn) {
                Surface(shape = RoundedCornerShape(14.dp), color = WarningSoft) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = OnWarningSoft, modifier = Modifier.size(18.dp))
                        Text(
                            text = "أنت غير مسجّل الدخول بـ Supabase: سيُحفظ المحصول محلياً فقط حتى تسجّل الدخول لرفع الصور ونشره لجميع المشترين.",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnWarningSoft,
                        )
                    }
                }
            }

            // Wizard Progress Card
            Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "الخطوة $step من 3: ${when (step) { 1 -> "الصور والتصنيف"; 2 -> "التسعير والوحدة والجودة"; else -> "الجهة والشهادات" }}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text("${(progress * 100).toInt()}% مكتمل", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                        color = FarmGreenAction,
                        trackColor = SurfaceLow,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        WizardStepLabel("المحصول والصور", step >= 1)
                        WizardStepLabel("التسعير والوحدة", step >= 2)
                        WizardStepLabel("الجهة وONSSA", step >= 3)
                    }
                }
            }

            when (step) {
                1 -> {
                    Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.AddAPhoto, contentDescription = null, tint = FarmGreenPrimary)
                                    Text("صور المحصول (${imageUris.size}/5)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                            Text("أضف حتى 5 صور واضحة للسلعة (الصندوق، الجودة، الختم). الصورة الأولى هي الرئيسية.", style = MaterialTheme.typography.bodySmall, color = OutlineSage)

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        val uri = createCameraImageUri(context)
                                        if (uri != null) {
                                            pendingCameraUri = uri
                                            cameraLauncher.launch(uri)
                                        }
                                    },
                                    enabled = imageUris.size < 5,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, FarmGreenPrimary),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("التقاط بالكاميرا", style = MaterialTheme.typography.labelMedium, color = FarmGreenPrimary)
                                }
                                OutlinedButton(
                                    onClick = {
                                        multiPhotoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = imageUris.size < 5,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, FarmGreenPrimary),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("من المعرض", style = MaterialTheme.typography.labelMedium, color = FarmGreenPrimary)
                                }
                            }

                            if (imageUris.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    itemsIndexed(imageUris, key = { idx, u -> "${idx}_$u" }) { index, uriStr ->
                                        val bmp = rememberUriImageBitmap(uriStr)
                                        Box(
                                            modifier = Modifier
                                                .size(92.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(SurfaceLow)
                                                .clickable {
                                                    if (index > 0) {
                                                        imageUris = listOf(uriStr) + imageUris.filterNot { it == uriStr }
                                                    }
                                                },
                                        ) {
                                            if (bmp != null) {
                                                Image(bitmap = bmp, contentDescription = "صورة المحصول ${index + 1}", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                            }
                                            if (index == 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = FarmGreenPrimary,
                                                    modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp),
                                                ) {
                                                    Text("رئيسية", color = SurfaceLowest, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                                                }
                                            }
                                            IconButton(
                                                onClick = { imageUris = imageUris.filterIndexed { i, _ -> i != index } },
                                                modifier = Modifier.align(Alignment.TopEnd).size(28.dp).background(SurfaceLowest.copy(alpha = 0.85f), CircleShape),
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = "حذف الصورة", tint = ErrorRed, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("بيانات المحصول والتصنيف", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(
                                value = cropName,
                                onValueChange = {
                                    cropName = it
                                    stepError = null
                                },
                                label = { Text("اسم المحصول * (مثال: طماطم كرزية سوس)") },
                                singleLine = true,
                                isError = stepError != null && cropName.trim().length < 2,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("add_crop_name_input"),
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text("وصف مختصر (اختياري: طريقة الزراعة، الطعم، التعبئة)") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text("تصنيف المنتوج (${FellahSampleData.categories.size} أقسام)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                FellahSampleData.categories.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat.id,
                                        onClick = { selectedCategory = cat.id },
                                        label = { Text(cat.titleAr, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("وحدة البيع والتسعير", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text("اختر وحدة البيع المناسبة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                cropUnits.forEach { unit ->
                                    FilterChip(
                                        selected = selectedUnit == unit,
                                        onClick = { selectedUnit = unit },
                                        label = { Text(unit, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = priceText,
                                    onValueChange = {
                                        priceText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                                        stepError = null
                                    },
                                    label = { Text("السعر (د.م / $selectedUnit) *") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("add_crop_price_input"),
                                )
                                OutlinedTextField(
                                    value = wholesalePriceText,
                                    onValueChange = {
                                        wholesalePriceText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                                    },
                                    label = { Text("سعر الجملة (اختياري)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = quantityText,
                                    onValueChange = {
                                        quantityText = it.filter { ch -> ch.isDigit() }
                                        stepError = null
                                    },
                                    label = { Text("الكمية المتوفرة ($selectedUnit) *") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("add_crop_qty_input"),
                                )
                                OutlinedTextField(
                                    value = minOrderText,
                                    onValueChange = { minOrderText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("أقل طلب ($selectedUnit)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Text("تعبئة سريعة (وحدات السوق المغربي)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            val presets = listOf(
                                Triple("صندوق 20 كغ", "صندوق (قاصة)", "20"),
                                Triple("خنشة 50 كغ", "خنشة 50 كغ", "50"),
                                Triple("250 كغ", "كغ", "250"),
                                Triple("500 كغ", "كغ", "500"),
                                Triple("1 طن", "طن", "1"),
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                presets.forEachIndexed { idx, (label, unit, qty) ->
                                    FilterChip(
                                        selected = selectedUnit == unit && quantityText == qty,
                                        onClick = {
                                            selectedUnit = unit
                                            quantityText = qty
                                            stepError = null
                                        },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("crop_qty_preset_$idx"),
                                    )
                                }
                            }

                            HorizontalDivider(color = CardBorderSage)
                            Text("الجودة / العيار", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                qualityGrades.forEach { grade ->
                                    FilterChip(
                                        selected = selectedQuality == grade,
                                        onClick = { selectedQuality = grade },
                                        label = { Text(grade, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }

                            Text("جاهزية المحصول", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                harvestReadinessOptions.forEach { opt ->
                                    FilterChip(
                                        selected = harvestReadiness == opt,
                                        onClick = { harvestReadiness = opt },
                                        label = { Text(opt, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }

                            Text("تاريخ الجني / الحصاد", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("اليوم", "أمس", "هذا الأسبوع").forEach { quick ->
                                    FilterChip(
                                        selected = harvestDate == quick,
                                        onClick = { harvestDate = quick },
                                        label = { Text(quick, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = harvestDate,
                                onValueChange = { harvestDate = it },
                                label = { Text("تاريخ أو وصف الجني") },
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
                            Text("الموقع الجغرافي والتوصيل", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))

                            ExposedDropdownMenuBox(
                                expanded = regionMenuOpen,
                                onExpandedChange = { regionMenuOpen = !regionMenuOpen },
                            ) {
                                OutlinedTextField(
                                    value = region,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("الجهة / الإقليم") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = regionMenuOpen) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                                )
                                ExposedDropdownMenu(
                                    expanded = regionMenuOpen,
                                    onDismissRequest = { regionMenuOpen = false },
                                ) {
                                    moroccanRegions.forEach { reg ->
                                        DropdownMenuItem(
                                            text = { Text(reg) },
                                            onClick = {
                                                region = reg
                                                regionMenuOpen = false
                                            },
                                        )
                                    }
                                }
                            }

                            Text("طريقة التسليم", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                deliveryOptions.forEach { opt ->
                                    FilterChip(
                                        selected = deliveryOption == opt,
                                        onClick = { deliveryOption = opt },
                                        label = { Text(opt, style = MaterialTheme.typography.labelSmall) },
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("دعم تجميع الشاحنة (شاحنة مشتركة)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("للفلاحين الصغار: دمج الحمولة مع ضيعات مجاورة لتقليل تكلفة النقل", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                                }
                                Switch(
                                    checked = allowGroupTransport,
                                    onCheckedChange = { allowGroupTransport = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = FarmGreenAction),
                                )
                            }

                            HorizontalDivider(color = CardBorderSage)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("شهادة السلامة الصحية ONSSA", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("تمنح منتجك موثوقية أعلى لدى المشترين وتجار الجملة", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                                }
                                Switch(
                                    checked = hasOnssa,
                                    onCheckedChange = { hasOnssa = it },
                                    colors = SwitchDefaults.colors(checkedTrackColor = FarmGreenAction),
                                )
                            }

                            if (hasOnssa) {
                                OutlinedTextField(
                                    value = onssaNumber,
                                    onValueChange = { onssaNumber = it },
                                    label = { Text("رقم شهادة ONSSA (اختياري)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                val certBmp = rememberUriImageBitmap(onssaCertUri)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            certPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, FarmGreenPrimary),
                                        modifier = Modifier.weight(1f).height(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (onssaCertUri != null) "تغيير صورة الشهادة" else "إرفاق صورة الشهادة",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = FarmGreenPrimary,
                                        )
                                    }
                                    if (certBmp != null) {
                                        Image(
                                            bitmap = certBmp,
                                            contentDescription = "صورة شهادة ONSSA",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)),
                                        )
                                    }
                                }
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
