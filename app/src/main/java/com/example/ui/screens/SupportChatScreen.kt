package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ChatMessage
import com.example.ui.components.TraderSubTopBar
import com.example.util.openPhoneDialer

private val supportFaqItems = listOf(
    "كيف يعمل عقد الضمان الرقمي (Escrow)؟" to
        "يتم حجز قيمة صفقة الجملة في حساب ضمان محايد داخل فلاح ماركت، ولا يتم تحويلها للفلاح إلا بعد استلامك للحمولة ومطابقتها للمواصفات المتفق عليها.",
    "كيف أتتبع شحنتي الحية؟" to
        "من تبويب «طلباتي» اضغط على «تتبع الشحنة» لمشاهدة المسار المباشر والتواصل الفوري مع السائق أو الفلاح وتأكيد الاستلام.",
    "ما هي طرق الدفع المتاحة للتجار؟" to
        "يمكنك الدفع نقداً عند الاستلام، أو بالبطاقة البنكية، أو عبر التحويل البنكي الموثق لصفقات الجملة.",
)

/**
 * Trader Screen 12 (html__25): الدعم والمساعدة.
 */
@Composable
fun SupportChatScreen(
    messages: List<ChatMessage>,
    onSendMessage: (String) -> Unit,
    onBack: () -> Unit,
    onQuickAction: (String) -> Unit,
    onAttachClick: () -> Unit = {},
    hasBottomNav: Boolean = false,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var draft by remember { mutableStateOf("") }
    var expandedFaqIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        TraderSubTopBar(
            title = "الدعم والمساعدة",
            onBack = onBack,
            actionIcon = Icons.Rounded.Call,
            actionLabel = "اتصال مباشر",
            onAction = {
                val ok = openPhoneDialer(context, "+212537000000")
                if (!ok) onQuickAction("مكتب الدعم المباشر: +212 5 37 00 00 00")
            },
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(cs.onPrimaryContainer.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = cs.onPrimaryContainer)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "دردشة مع الدعم الفني للتجار",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer,
                            )
                            Text(
                                text = "سلمى التازي • متاحة الآن للرد الفوري",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (msg.isFromUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.isFromUser) 4.dp else 18.dp,
                        ),
                        color = if (msg.isFromUser) cs.primary else cs.surfaceContainerLowest,
                        border = if (msg.isFromUser) null else BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.widthIn(max = 290.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!msg.isFromUser) {
                                Text(msg.senderName, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = if (msg.isFromUser) cs.onPrimary else cs.onSurface)
                            Text(msg.timeLabel, style = MaterialTheme.typography.labelSmall, color = if (msg.isFromUser) cs.onPrimary.copy(alpha = 0.78f) else cs.onSurfaceVariant)
                        }
                    }
                }
            }

            // Expandable FAQ section (html__25)
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "الأسئلة الشائعة",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
            }

            items(supportFaqItems.indices.toList()) { idx ->
                val (q, a) = supportFaqItems[idx]
                val expanded = expandedFaqIndex == idx
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedFaqIndex = if (expanded) -1 else idx },
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(q, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface, modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant,
                            )
                        }
                        if (expanded) {
                            Text(a, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Composer input bar
        Surface(
            color = cs.surfaceContainerLowest,
            border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.6f)),
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (hasBottomNav) Modifier else Modifier.navigationBarsPadding())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onAttachClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(cs.primary.copy(alpha = 0.12f))
                        .testTag("support_attach_button"),
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = "إرفاق صورة أو فاتورة", tint = cs.primary)
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("اكتب رسالتك لفريق الدعم...") },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).testTag("support_chat_input"),
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSendMessage(draft)
                            draft = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(cs.primary)
                        .testTag("support_send_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال", tint = cs.onPrimary)
                }
            }
        }
    }
}
