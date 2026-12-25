package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

/**
 * Privacy Policy, Terms of Service, and Morocco Law 09-08 (CNDP) compliance disclosure.
 */
@Composable
fun LegalCndpScreen(
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme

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
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("legal_cndp_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = cs.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("الخصوصية والقانون 09-08 (CNDP)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text("شروط الاستخدام وحماية المعطيات ذات الطابع الشخصي", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("legal_cndp_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LegalSectionCard(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "1. الامتثال للقانون المغربي 09-08 (CNDP)",
                    body = "تُعالج تطبيق فلاح ماركت المعطيات الشخصية للمستخدمين (الاسم، رقم الهاتف، العنوان المهني، ووثائق التوثيق ONSSA/التعاونية) وفق مقتضيات القانون رقم 09-08 المتعلق بحماية الأشخاص الذاتيين تجاه معالجة المعطيات ذات الطابع الشخصي، وتحت إشراف اللجنة الوطنية لمراقبة حماية المعطيات ذات الطابع الشخصي (CNDP).",
                )
            }
            item {
                LegalSectionCard(
                    icon = Icons.Rounded.GppGood,
                    title = "2. الصلاحيات والأمان الرقمي",
                    body = "لا يطلب التطبيق صلاحية قراءة رسائل SMS أو سجل المكالمات أو التخزين العام. تُختار الصور عبر أداة النظام الآمنة (Photo Picker)، ويُطلب إذن الميكروفون فقط عند اختيار تسجيل رسالة صوتية داخل الدردشة المباشرة، ويُحفظ الموقع الجغرافي التقريبي فقط لعرض مسارات الشحن والطقس الفلاحي.",
                )
            }
            item {
                LegalSectionCard(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "3. شروط البيع والضمان (Escrow) والأجل التجاري B2B",
                    body = "تُوثق الصفقات وفق الوزن الفعلي (الباسكول) وعدد الصناديق/الكاجوات. يقتصر خيار الأجل التجاري B2B (15 أو 30 يوماً) على جدولة الفواتير المهنية بين التجار والتعاونيات بدون أي فوائد أو قروض أو أنشطة بنكية.",
                )
            }
            item {
                LegalSectionCard(
                    icon = Icons.Rounded.Gavel,
                    title = "4. حقوق المستخدم والوساطة وحذف الحساب",
                    body = "يحق لكل مستخدم الولوج إلى معطياته الشخصية وتصحيحها أو الاعتراض عليها أو طلب حذف حسابه نهائياً عبر التواصل مع فريق الدعم داخل التطبيق. في حال وجود نزاع حول الوزن أو سلامة السلعة، يُجمد الضمان مؤقتاً حتى مراجعة الأدلة المصورة وإصدار قرار الوساطة.",
                )
            }
            item {
                LegalSectionCard(
                    icon = Icons.Rounded.ContactSupport,
                    title = "5. التواصل والمطابقة القانونية",
                    body = "لأي استفسار يخص حماية المعطيات الشخصية أو طلبات الحذف أو التوثيق التجاري، يرجى مراسلة مسؤول المعطيات عبر شاشة الدعم داخل فلاح ماركت أو البريد: privacy@fellahmarket.ma.",
                )
            }
        }
    }
}

@Composable
private fun LegalSectionCard(
    icon: ImageVector,
    title: String,
    body: String,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
            }
            Text(body, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}
