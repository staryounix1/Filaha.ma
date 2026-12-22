package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ChatMessage
import com.example.ui.components.FellahSubHeader
import com.example.ui.theme.*
import com.example.util.openPhoneDialer

/**
 * Screen fellah_market_4: Support & Live Chat Center.
 */
@Composable
fun SupportChatScreen(
    messages: List<ChatMessage>,
    onSendMessage: (String) -> Unit,
    onBack: () -> Unit,
    onQuickAction: (String) -> Unit,
    onAttachClick: () -> Unit = {},
) {
    BackHandler { onBack() }
    val context = androidx.compose.ui.platform.LocalContext.current
    var draft by remember { mutableStateOf("") }
    var showFaqDialog by remember { mutableStateOf(false) }

    if (showFaqDialog) {
        AlertDialog(
            onDismissRequest = { showFaqDialog = false },
            title = { Text("الأسئلة الشائعة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("• كيف أتتبع طلبي؟\nمن تبويب «طلباتي» اضغط على «تتبع مباشر» لمشاهدة حالة الطلب والمسار.", style = MaterialTheme.typography.bodySmall)
                    Text("• ما هي رسوم التوصيل؟\nالاستلام مجاني، التوصيل العادي 15 د.م، والسريع 25 د.م (مجاني بكوبون FREESHIP).", style = MaterialTheme.typography.bodySmall)
                    Text("• كيف أبيع محاصيلي؟\nافتح حسابك ← «لوحة الفلاح» ← «محصول جديد» وأضف الصورة والسعر.", style = MaterialTheme.typography.bodySmall)
                    Text("• كيف أسحب أرباحي؟\nمن «محفظة الفلاح» اضغط «طلب سحب الأرباح الآن» (الحد الأدنى 100 د.م).", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showFaqDialog = false }) {
                    Text("حسناً", color = FarmGreenPrimary, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FellahSubHeader(
                title = "مركز الدعم والمساعدة",
                onBack = onBack,
                actionIcon = Icons.Rounded.Call,
                actionDescription = "اتصل بنا",
                onAction = {
                    val ok = openPhoneDialer(context, "+212537000000")
                    if (!ok) onQuickAction("مكتب الرباط: +212 5 37 00 00 00")
                },
            )
        },
        bottomBar = {
            Surface(color = SurfaceLowest, shadowElevation = 8.dp, border = BorderStroke(1.dp, CardBorderSage)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onAttachClick,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PrimarySoft)
                            .testTag("support_attach_button"),
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = "إرفاق صورة أو فاتورة", tint = PrimaryHarvest)
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("اكتب رسالتك هنا...") },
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
                            .background(FarmGreenAction)
                            .testTag("support_send_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال", tint = SurfaceLowest)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(shape = RoundedCornerShape(20.dp), color = FarmGreenPrimary) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Image(
                            painter = painterResource(R.drawable.img_support_agent),
                            contentDescription = "سلمى التازي",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(54.dp).clip(CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("الدعم المباشر متاح الآن", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = FarmGreenFixed)
                            Text("سلمى التازي • متخصصة طلبات التعاونيات", style = MaterialTheme.typography.bodySmall, color = SurfaceLowest)
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SupportQuickTile("الدردشة", Icons.Rounded.Chat, Modifier.weight(1f)) {
                        if (draft.isBlank()) draft = "مرحباً، أحتاج مساعدة بخصوص "
                    }
                    SupportQuickTile("الشكاوى", Icons.Rounded.VerifiedUser, Modifier.weight(1f)) {
                        draft = "شكوى بخصوص الطلب #: "
                        onQuickAction("اكتب تفاصيل الشكوى وأرسلها وسيتم حفظها في سجل الدعم")
                    }
                    SupportQuickTile("اتصل بنا", Icons.Rounded.Call, Modifier.weight(1f)) {
                        val ok = openPhoneDialer(context, "+212537000000")
                        if (!ok) onQuickAction("مكتب الرباط: +212 5 37 00 00 00")
                    }
                    SupportQuickTile("الأسئلة", Icons.Rounded.MenuBook, Modifier.weight(1f)) {
                        showFaqDialog = true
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
                        color = if (msg.isFromUser) FarmGreenPrimary else SurfaceLowest,
                        border = if (msg.isFromUser) null else BorderStroke(1.dp, CardBorderSage),
                        modifier = Modifier.widthIn(max = 290.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!msg.isFromUser) {
                                Text(msg.senderName, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = FarmGreenPrimary)
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = if (msg.isFromUser) SurfaceLowest else OnSurfaceCharcoal)
                            Text(msg.timeLabel, style = MaterialTheme.typography.labelSmall, color = if (msg.isFromUser) SurfaceLowest.copy(alpha = 0.78f) else OutlineSage)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupportQuickTile(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, CardBorderSage),
    ) {
        Column(modifier = Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(3.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
        }
    }
}
