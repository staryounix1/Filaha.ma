package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.PendingRfqDraft
import com.example.ui.components.TraderSubTopBar
import com.example.ui.theme.*

/**
 * Trader Screen 8 (rfq_4af21db0): إنشاء طلب عروض أسعار (RFQ).
 */
@Composable
fun CreateRfqScreen(
    onBack: () -> Unit,
    onSubmitRfq: (crop: String, tons: String) -> Unit,
    onConfirmRfq: ((PendingRfqDraft) -> Unit)? = null,
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme

    var cropName by remember { mutableStateOf("بطاطس موسمية بيضاء") }
    var quantityNum by remember { mutableStateOf("10") }
    var unit by remember { mutableStateOf("طن") }
    var calibre by remember { mutableStateOf("ممتاز (Calibre A)") }
    var maxPrice by remember { mutableStateOf("4.80 درهم/كغ") }
    var warehouse by remember { mutableStateOf("مخزن برشيد المركزي") }
    var deadline by remember { mutableStateOf("28 دجنبر 2026") }

    var unitMenuExpanded by remember { mutableStateOf(false) }
    var calibreMenuExpanded by remember { mutableStateOf(false) }
    var warehouseMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        TraderSubTopBar(
            title = "إنشاء طلب عروض أسعار (RFQ)",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = cropName,
                        onValueChange = { cropName = it },
                        label = { Text("المحصول المطلوب") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("rfq_crop_input"),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = quantityNum,
                            onValueChange = { quantityNum = it },
                            label = { Text("الكمية المطلوبة") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("rfq_qty_input"),
                        )
                        Box(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
                            OutlinedButton(
                                onClick = { unitMenuExpanded = true },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, cs.outlineVariant),
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                            ) {
                                Text(unit, modifier = Modifier.weight(1f), color = cs.onSurface)
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = cs.onSurfaceVariant)
                            }
                            DropdownMenu(expanded = unitMenuExpanded, onDismissRequest = { unitMenuExpanded = false }) {
                                listOf("طن", "صندوق (30 كغ)", "كيس (50 كغ)").forEach { opt ->
                                    DropdownMenuItem(text = { Text(opt) }, onClick = { unit = opt; unitMenuExpanded = false })
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
                            OutlinedButton(
                                onClick = { calibreMenuExpanded = true },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, cs.outlineVariant),
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                            ) {
                                Text(calibre, maxLines = 1, modifier = Modifier.weight(1f), color = cs.onSurface)
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = cs.onSurfaceVariant)
                            }
                            DropdownMenu(expanded = calibreMenuExpanded, onDismissRequest = { calibreMenuExpanded = false }) {
                                listOf("ممتاز (Calibre A)", "درجة أولى", "صناعي / معلب").forEach { opt ->
                                    DropdownMenuItem(text = { Text(opt) }, onClick = { calibre = opt; calibreMenuExpanded = false })
                                }
                            }
                        }
                        OutlinedTextField(
                            value = maxPrice,
                            onValueChange = { maxPrice = it },
                            label = { Text("السعر الأقصى") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { warehouseMenuExpanded = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                        ) {
                            Icon(Icons.Rounded.Warehouse, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(warehouse, modifier = Modifier.weight(1f), color = cs.onSurface)
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = cs.onSurfaceVariant)
                        }
                        DropdownMenu(expanded = warehouseMenuExpanded, onDismissRequest = { warehouseMenuExpanded = false }) {
                            listOf("مخزن برشيد المركزي", "سوق الجملة - الدار البيضاء", "المنطقة اللوجستية - أيت ملول").forEach { opt ->
                                DropdownMenuItem(text = { Text(opt) }, onClick = { warehouse = opt; warehouseMenuExpanded = false })
                            }
                        }
                    }

                    OutlinedTextField(
                        value = deadline,
                        onValueChange = { deadline = it },
                        label = { Text("الموعد النهائي لتلقي العروض") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.primary.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = cs.primary)
                            Text(
                                text = "تتم حماية الصفقة عبر عقد الضمان الرقمي (Escrow) حتى مطابقة الحمولة عند الاستلام.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val qtyText = "${quantityNum.ifBlank { "10" }} $unit"
                    if (onConfirmRfq != null) {
                        onConfirmRfq(
                            PendingRfqDraft(
                                cropName = cropName.ifBlank { "بطاطس موسمية" },
                                quantityText = qtyText,
                                calibre = calibre,
                                maxPricePerKg = maxPrice,
                                warehouseName = warehouse,
                                deadline = deadline,
                            )
                        )
                    } else {
                        onSubmitRfq(cropName, quantityNum)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("rfq_publish_button"),
            ) {
                Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("نشر طلب عروض الأسعار", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

/**
 * Trader Screen 10 (escrow_38093df4): عقد الضمان الرقمي (Escrow).
 */
@Composable
fun EscrowContractScreen(
    contractSigned: Boolean,
    onBack: () -> Unit,
    onSignContract: () -> Unit,
    onRequestClauseEdit: () -> Unit = {},
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        TraderSubTopBar(
            title = "عقد الضمان الرقمي (Escrow)",
            subtitle = "#ESC-2026-88",
            badgeText = if (contractSigned) "موقّع ✓" else "محمي",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Reserved Amount Hero Card (escrow_38093df4)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "قيمة الصفقة المحجوزة في الضمان",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                            Text(
                                text = "26,800.00 درهم",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = cs.onPrimaryContainer,
                            )
                        }
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(30.dp))
                    }
                    Text(
                        text = "تعاونية سوس الفلاحية — برتقال نافيل • محمي 100% حتى تأكيد الاستلام",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onPrimaryContainer.copy(alpha = 0.88f),
                    )
                }
            }

            // Contract Clauses Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("بنود العقد", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    EscrowClauseRow(1, "التزام المورد بتسليم الكمية الكاملة بدرجة فرز (Calibre A) وشهادة ONSSA سارية.")
                    EscrowClauseRow(2, "يُحفظ المبلغ في حساب الضمان وتُحرّر الأرباح للفلاح فور تأكيد الاستلام من التاجر.")
                    EscrowClauseRow(3, "في حال التأخير أو اختلاف المواصفات يحق للتاجر طلب تحكيم فوري عبر المنصة.")

                    Button(
                        onClick = onRequestClauseEdit,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.secondaryContainer,
                            contentColor = cs.onSecondaryContainer,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("escrow_request_edit_button"),
                    ) {
                        Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("طلب تعديل بند في العقد", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            // Digital Signature Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("التوقيع الرقمي", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .background(cs.surfaceContainerLow, RoundedCornerShape(14.dp))
                            .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (contractSigned) "تم اعتماد التوقيع الرقمي ✓ (#ESC-2026-88)" else "بانتظار اعتماد التوقيع الرقمي للتاجر",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = if (contractSigned) cs.primary else cs.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Button(
                        onClick = onSignContract,
                        enabled = !contractSigned,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("escrow_sign_button"),
                    ) {
                        Icon(if (contractSigned) Icons.Rounded.Verified else Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (contractSigned) "تم توثيق العقد رقمياً ✓" else "اعتماد وتوقيع العقد رقمياً",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EscrowClauseRow(number: Int, text: String) {
    val cs = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Text(
            text = "$number.",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = cs.primary,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}
