package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CropProfitLine
import com.example.model.ReferralSummary
import com.example.state.formatMad
import com.example.ui.theme.*
import com.example.util.exportAnnualStatementPdf
import com.example.util.rememberVoiceReadout
import com.example.util.sharePlainText

/**
 * Referral & Ambassador Loyalty Program (سفير فلاح ماركت).
 */
@Composable
fun ReferralLoyaltyScreen(
    summary: ReferralSummary,
    onRedeemCode: (String) -> Unit,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit = {},
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var friendCode by remember { mutableStateOf("") }
    val progress = (summary.invitedCount.toFloat() / summary.targetForNextTier.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Scaffold(
        containerColor = cs.background,
        topBar = {
            Surface(color = cs.surfaceContainerLowest, shadowElevation = 2.dp, border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.45f))) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("referral_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = cs.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("سفير فلاح ماركت (الإحالة)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("ادعُ فلاحاً أو تاجراً واربح تخفيضاً على عمولة المنصة", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("referral_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = PrimarySoft,
                    border = BorderStroke(1.dp, FarmGreenAction.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = PrimaryHarvest, modifier = Modifier.size(36.dp))
                        Text("كود الإحالة الخاص بك", style = MaterialTheme.typography.labelLarge, color = PrimaryHarvest)
                        Surface(shape = RoundedCornerShape(14.dp), color = cs.surfaceContainerLowest) {
                            Text(
                                text = summary.myCode,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = PrimaryHarvest,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp).testTag("referral_my_code_text"),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(summary.myCode))
                                    onShowMessage("تم نسخ كود الإحالة: ${summary.myCode}")
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("referral_copy_button"),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("نسخ الكود")
                            }
                            Button(
                                onClick = {
                                    val msg = "انضم إلى تطبيق فلاح ماركت باستعمال كود الإحالة ${summary.myCode} واحصل على تخفيض في عمولة أول معاملة!"
                                    if (!sharePlainText(context, "دعوة فلاح ماركت", msg)) {
                                        onShowMessage(msg)
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("referral_share_button"),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("مشاركة")
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("تقدمك في برنامج السفراء", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                            color = HarvestGold,
                            trackColor = PrimarySoft,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${summary.invitedCount} / ${summary.targetForNextTier} مدعو نشط", style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                            Text("تخفيض العمولة: ${summary.commissionDiscountPct}%", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("تفعيل كود دعوة من صديق", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        OutlinedTextField(
                            value = friendCode,
                            onValueChange = { friendCode = it.uppercase().trim() },
                            label = { Text("مثال: SOUSS-2026") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("referral_redeem_input"),
                        )
                        Button(
                            onClick = {
                                onRedeemCode(friendCode)
                                friendCode = ""
                            },
                            enabled = friendCode.length >= 4,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("referral_redeem_button"),
                        ) { Text("تطبيق كود الإحالة") }
                    }
                }
            }
        }
    }
}

/**
 * Annual Cooperative Profit & Tax Summary Screen (كشف الحساب السنوي والفواتير الضريبية).
 */
@Composable
fun AnnualStatementScreen(
    cooperativeName: String,
    lines: List<CropProfitLine>,
    yearLabel: String = "2026",
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit = {},
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val tts = rememberVoiceReadout()
    val totalGross = remember(lines) { lines.sumOf { it.grossSalesMad } }
    val totalFreight = remember(lines) { lines.sumOf { it.freightCostMad } }
    val totalFees = remember(lines) { lines.sumOf { it.platformFeeMad } }
    val totalNet = remember(lines) { lines.sumOf { it.netProfitMad } }
    val totalInvoices = remember(lines) { lines.sumOf { it.invoicesCount } }
    val maxNet = remember(lines) { lines.maxOfOrNull { it.netProfitMad }?.coerceAtLeast(1.0) ?: 1.0 }

    val speechSummary = "ملخص سنة $yearLabel لـ $cooperativeName: إجمالي المبيعات ${formatMad(totalGross)}، مصاريف النقل ${formatMad(totalFreight)}، والربح الصافي التقديري ${formatMad(totalNet)} عبر $totalInvoices فاتورة."

    Scaffold(
        containerColor = cs.background,
        topBar = {
            Surface(color = cs.surfaceContainerLowest, shadowElevation = 2.dp, border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.45f))) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("statement_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = cs.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("كشف الحساب السنوي ($yearLabel)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("الفواتير وتحليل الربح الصافي لكل محصول", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                    IconButton(
                        onClick = {
                            if (!tts.speak(speechSummary)) onShowMessage("تم تجهيز القراءة الصوتية للتقرير")
                        },
                        modifier = Modifier.size(48.dp).testTag("statement_voice_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "قراءة الكشف السنوي صوتياً", tint = cs.primary)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("annual_statement_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = PrimarySoft, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("الربح الصافي التقديري ($yearLabel)", style = MaterialTheme.typography.labelMedium, color = PrimaryHarvest)
                        Text(formatMad(totalNet), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold), color = PrimaryHarvest)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("المبيعات: ${formatMad(totalGross)}", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariantOlive)
                            Text("النقل: ${formatMad(totalFreight)}", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariantOlive)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("رسوم المنصة: ${formatMad(totalFees)}", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariantOlive)
                            Text("الفواتير: $totalInvoices", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryHarvest)
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        val file = exportAnnualStatementPdf(context, yearLabel, cooperativeName, lines)
                        if (file != null) {
                            onShowMessage("تم تصدير كشف الحساب السنوي PDF بنجاح ✓")
                        } else {
                            onShowMessage("تعذر إنشاء ملف PDF")
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("statement_export_pdf_button"),
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تصدير كشف الحساب والفواتير PDF")
                }
            }
            item {
                Text("الربحية حسب المحصول", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
            }
            items(lines, key = { it.cropNameAr }) { line ->
                val pct = (line.netProfitMad / maxNet).toFloat().coerceIn(0.05f, 1f)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(line.cropNameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            Text("الصافي: ${formatMad(line.netProfitMad)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = cs.primary)
                        }
                        LinearProgressIndicator(
                            progress = { pct },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                            color = FarmGreenAction,
                            trackColor = PrimarySoft,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("المبيعات: ${formatMad(line.grossSalesMad)}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text("النقل: ${formatMad(line.freightCostMad)} • ${line.invoicesCount} فاتورة", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
