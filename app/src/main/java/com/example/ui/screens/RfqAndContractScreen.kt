package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PendingRfqDraft
import com.example.ui.components.FellahSubHeader
import com.example.ui.theme.*

/**
 * Screen fellah_market_16: Create Wholesale RFQ Wizard.
 */
@Composable
fun CreateRfqScreen(
    onBack: () -> Unit,
    onSubmitRfq: (crop: String, tons: String) -> Unit,
    onConfirmRfq: ((PendingRfqDraft) -> Unit)? = null,
) {
    BackHandler { onBack() }
    var step by remember { mutableIntStateOf(1) }
    var selectedCrop by remember { mutableStateOf("بطاطس") }
    var tons by remember { mutableStateOf("30") }
    var calibre by remember { mutableStateOf("Calibre A - ممتاز") }
    var warehouse by remember { mutableStateOf("المنطقة اللوجستية مديونة - الدار البيضاء") }

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = { FellahSubHeader(title = "طلب عروض أسعار فلاحي (RFQ)", onBack = onBack) },
        bottomBar = {
            Surface(color = SurfaceLowest, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (step > 1) {
                        OutlinedButton(onClick = { step-- }, shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("السابق")
                        }
                    }
                    Button(
                        onClick = {
                            if (step < 3) step++
                            else if (onConfirmRfq != null) {
                                onConfirmRfq(
                                    PendingRfqDraft(
                                        cropName = selectedCrop,
                                        quantityText = "$tons طن",
                                        calibre = calibre.ifBlank { "Calibre A - ممتاز" },
                                        warehouseName = warehouse,
                                    )
                                )
                            } else {
                                onSubmitRfq(selectedCrop, tons)
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                        modifier = Modifier.weight(1.4f).height(48.dp),
                    ) {
                        Text(if (step < 3) "التالي" else "مراجعة ونشر المناقصة", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(shape = RoundedCornerShape(18.dp), color = FarmGreenPrimary) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("طرح مناقصة جملة جديدة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = SurfaceLowest)
                        Text("الخطوة $step من 3", style = MaterialTheme.typography.labelSmall, color = FarmGreenFixed)
                    }
                    Icon(Icons.Rounded.Gavel, contentDescription = null, tint = HarvestGold, modifier = Modifier.size(30.dp))
                }
            }

            Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (step) {
                        1 -> {
                            Text("1. تفاصيل المحصول المطلوب", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("بطاطس", "طماطم صناعية", "بصل", "حمضيات").forEach { crop ->
                                    FilterChip(
                                        selected = selectedCrop == crop,
                                        onClick = { selectedCrop = crop },
                                        label = { Text(crop) },
                                    )
                                }
                            }
                            OutlinedTextField(value = tons, onValueChange = { tons = it }, label = { Text("الكمية الإجمالية (طن)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        2 -> {
                            Text("2. الشروط والجودة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(value = calibre, onValueChange = { calibre = it }, label = { Text("الصنف ومستوى الفرز (Calibre)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        else -> {
                            Text("3. اللوجستيك والضمان", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            OutlinedTextField(value = warehouse, onValueChange = { warehouse = it }, label = { Text("وجهة التسليم والمستودع") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Surface(shape = RoundedCornerShape(12.dp), color = FarmGreenPrimary.copy(alpha = 0.08f)) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = FarmGreenPrimary)
                                    Text("تتم حماية الصفقة عبر حساب الضمان Escrow الرسمي حتى استلام ومطابقة الحمولة.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantOlive)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Screen fellah_market_17: Smart Escrow Contract (#AGR-2026-8942).
 */
@Composable
fun EscrowContractScreen(
    contractSigned: Boolean,
    onBack: () -> Unit,
    onSignContract: () -> Unit,
    onRequestClauseEdit: () -> Unit = {},
) {
    BackHandler { onBack() }

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = { FellahSubHeader(title = "عقد التوريد الموثق", onBack = onBack) },
        bottomBar = {
            Surface(color = SurfaceLowest, shadowElevation = 8.dp) {
                Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                    Button(
                        onClick = onSignContract,
                        enabled = !contractSigned,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (contractSigned) EmeraldVerified else FarmGreenAction,
                        ),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        Icon(if (contractSigned) Icons.Rounded.Verified else Icons.Rounded.Draw, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (contractSigned) "تم توثيق العقد بالتوقيع الرقمي ✓" else "المصادقة والتوقيع النهائي", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(22.dp)),
            ) {
                Image(painter = painterResource(R.drawable.img_contract_bg), contentDescription = "خلفية عقد الضمان", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(FarmGreenDeep.copy(alpha = 0.72f), FarmGreenDeep.copy(alpha = 0.92f)))))
                Column(modifier = Modifier.align(Alignment.CenterStart).padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(shape = RoundedCornerShape(999.dp), color = FarmGreenFixed) {
                        Text("عقد موثّق بالتشفير السيادي • AGR-2026-8942", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnFarmGreenFixed, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                    }
                    Text("توريد 30 طن بطاطس ديزيري (Désirée)", style = MaterialTheme.typography.titleLarge, color = SurfaceLowest)
                    Text("تاريخ الصياغة: 28 مارس 2026 • حساب الضمان Escrow", style = MaterialTheme.typography.labelSmall, color = SurfaceLowest.copy(alpha = 0.88f))
                }
            }

            Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("القيمة الإجمالية المصرح بها", style = MaterialTheme.typography.labelSmall, color = OutlineSage)
                    Text("88,500.00 د.م", style = MaterialTheme.typography.displayMedium, color = FarmGreenPrimary)
                    Text("رسوم التأمين والمنصة: 0.00 د.م (مشمولة)", style = MaterialTheme.typography.labelSmall, color = EmeraldVerified)
                    HorizontalDivider(color = CardBorderSage)
                    Text("فحص جودة الحقل: ممتاز (A+) • رطوبة 18% • محصول سهل سايس المعتمد موسم 2026", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantOlive)
                }
            }

            Surface(shape = RoundedCornerShape(18.dp), color = SurfaceLowest, border = BorderStroke(1.dp, CardBorderSage)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("أطراف المعاملة والمسؤولية", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    ContractPartyRow("المشتري", "مجموعة الأطلس للتموين (VIP جملة)")
                    ContractPartyRow("المورد", "تعاونية سهل سايس الفلاحية")
                    ContractPartyRow("حالة الضمان", if (contractSigned) "مفعّل وموقع رقمياً" else "بانتظار التوقيع النهائي")
                }
            }

            OutlinedButton(
                onClick = onRequestClauseEdit,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, FarmGreenPrimary),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("طلب تعديل بند أخير", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
            }
        }
    }
}

@Composable
private fun ContractPartyRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = OutlineSage)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
    }
}
