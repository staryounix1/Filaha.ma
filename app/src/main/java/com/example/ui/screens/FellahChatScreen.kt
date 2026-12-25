package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ChatThreadType
import com.example.model.DirectChatMessage
import com.example.model.PriceOfferStatus
import com.example.state.formatMad
import com.example.ui.theme.*
import com.example.util.VoiceNoteRecorder
import com.example.util.openPhoneDialer
import com.example.util.openWhatsAppChat
import com.example.util.rememberUriImageBitmap
import kotlinx.coroutines.delay

private data class ChatThreadSummary(
    val threadId: String,
    val threadType: ChatThreadType,
    val partnerName: String,
    val partnerPhone: String,
    val lastText: String,
    val pendingOffersCount: Int,
)

private val farmerQuickReplies = listOf(
    "السلعة واجدة فالمزرعة ✓",
    "الميزان الفعلي جاهز ⚖️",
    "شحال من صندوق كافيك؟",
    "مرحباً، السعر قابل للنقاش 👍",
    "الناقل وصل لتحميل الحمولة 🚛",
)

/**
 * Dedicated multi-party Chat & Price Negotiation Screen for Farmers, Traders, and Transporters.
 */
@Composable
fun FellahChatScreen(
    messages: List<DirectChatMessage>,
    activeThreadId: String,
    onSelectThread: (String) -> Unit,
    onSendMessage: (
        threadId: String,
        threadType: ChatThreadType,
        partnerName: String,
        partnerPhone: String,
        text: String,
        attachmentUri: String?,
        offerPriceMad: Double?,
        offerQty: Int?,
        offerUnit: String?,
        productNameAr: String?,
    ) -> Unit,
    onRespondOffer: (messageId: String, accept: Boolean) -> Unit,
    onSendVoiceNote: (
        threadId: String,
        threadType: ChatThreadType,
        partnerName: String,
        partnerPhone: String,
        voicePath: String,
        durationSec: Int,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit = {},
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val context = LocalContext.current

    val threads = remember(messages) {
        messages
            .groupBy { it.threadId }
            .map { (tid, msgs) ->
                val latest = msgs.last()
                ChatThreadSummary(
                    threadId = tid,
                    threadType = latest.threadType,
                    partnerName = latest.partnerName,
                    partnerPhone = latest.partnerPhone,
                    lastText = latest.text,
                    pendingOffersCount = msgs.count { it.offerStatus == PriceOfferStatus.PENDING },
                )
            }
    }

    val currentThread = threads.firstOrNull { it.threadId == activeThreadId } ?: threads.firstOrNull()
    val effectiveThreadId = currentThread?.threadId ?: activeThreadId
    val currentMessages = remember(messages, effectiveThreadId) {
        messages.filter { it.threadId == effectiveThreadId }
    }

    var draftText by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<String?>(null) }
    var showOfferDialog by remember { mutableStateOf(false) }
    var offerTargetMsgId by remember { mutableStateOf<String?>(null) }
    var offerPriceInput by remember { mutableStateOf("4.5") }
    var offerQtyInput by remember { mutableStateOf("500") }
    var offerUnitInput by remember { mutableStateOf("كغ") }
    var offerProductInput by remember { mutableStateOf("طماطم سوسية ممتازة") }

    val listState = rememberLazyListState()
    LaunchedEffect(currentMessages.size, effectiveThreadId) {
        if (currentMessages.isNotEmpty()) {
            listState.scrollToItem(currentMessages.lastIndex)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) attachedImageUri = uri.toString()
    }

    val voiceRecorder = remember(context) { VoiceNoteRecorder(context) }
    DisposableEffect(voiceRecorder) {
        onDispose { voiceRecorder.release() }
    }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingElapsedSec by remember { mutableStateOf(0) }
    var playingMsgId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordingElapsedSec = 0
            while (isRecordingVoice) {
                delay(1000L)
                recordingElapsedSec += 1
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val res = voiceRecorder.startRecording()
            if (res.isSuccess) {
                isRecordingVoice = true
            } else {
                onShowMessage("تعذر تشغيل المسجل الصوتي على هذا الجهاز")
            }
        } else {
            onShowMessage("يرجى منح إذن الميكروفون لإرسال رسائل صوتية بالدارجة")
        }
    }

    if (showOfferDialog && currentThread != null) {
        AlertDialog(
            onDismissRequest = {
                showOfferDialog = false
                offerTargetMsgId = null
            },
            title = {
                Text(
                    text = if (offerTargetMsgId != null) "إرسال عرض مضاد" else "اقتراح سعر مباشر",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = offerProductInput,
                        onValueChange = { offerProductInput = it },
                        label = { Text("المحصول") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = offerPriceInput,
                            onValueChange = { offerPriceInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("الثمن (د.م)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("chat_offer_price_input"),
                        )
                        OutlinedTextField(
                            value = offerQtyInput,
                            onValueChange = { offerQtyInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("الكمية") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = offerUnitInput,
                        onValueChange = { offerUnitInput = it },
                        label = { Text("الوحدة (كغ / صندوق / طن)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val price = offerPriceInput.toDoubleOrNull() ?: 0.0
                        val qty = offerQtyInput.toIntOrNull()?.coerceAtLeast(1) ?: 100
                        if (price > 0.0) {
                            onSendMessage(
                                currentThread.threadId,
                                currentThread.threadType,
                                currentThread.partnerName,
                                currentThread.partnerPhone,
                                "عرض سعر جديد لـ $offerProductInput: ${formatMad(price)} / $offerUnitInput ($qty $offerUnitInput)",
                                null,
                                price,
                                qty,
                                offerUnitInput.ifBlank { "كغ" },
                                offerProductInput.ifBlank { "محصول فلاحي" },
                            )
                            showOfferDialog = false
                            offerTargetMsgId = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("chat_submit_offer_button"),
                ) {
                    Text("إرسال العرض")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showOfferDialog = false
                        offerTargetMsgId = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("إلغاء")
                }
            },
        )
    }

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
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("chat_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = cs.onSurface)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentThread?.partnerName ?: "المراسلات والدردشة",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = currentThread?.threadType?.labelAr ?: "تواصل مباشر مع التجار والناقلين",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary,
                            maxLines = 1,
                        )
                    }
                    if (currentThread != null && currentThread.partnerPhone.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val ok = openWhatsAppChat(
                                    context = context,
                                    phoneNumber = currentThread.partnerPhone,
                                    prefilledMessage = "السلام عليكم ${currentThread.partnerName}، بخصوص تعاملنا على فلاح ماركت:",
                                )
                                if (!ok) onShowMessage("تعذر فتح واتساب على هذا الجهاز")
                            },
                            modifier = Modifier.size(48.dp).testTag("chat_whatsapp_partner_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "فتح في واتساب", tint = FarmGreenPrimary)
                        }
                        IconButton(
                            onClick = {
                                val ok = openPhoneDialer(context, currentThread.partnerPhone)
                                if (!ok) onShowMessage("الهاتف: ${currentThread.partnerPhone}")
                            },
                            modifier = Modifier.size(48.dp).testTag("chat_call_partner_button"),
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = "اتصال هاتفي", tint = cs.primary)
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = cs.surfaceContainerLowest,
                border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(top = 6.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Quick Darija farm reply chips
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(farmerQuickReplies) { quick ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDark) cs.surfaceContainerHigh else PrimarySoft,
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        currentThread?.let { t ->
                                            onSendMessage(
                                                t.threadId,
                                                t.threadType,
                                                t.partnerName,
                                                t.partnerPhone,
                                                quick,
                                                null,
                                                null,
                                                null,
                                                null,
                                                null,
                                            )
                                        }
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                    Text(
                                        text = quick,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isDark) cs.onSurface else PrimaryHarvest,
                                    )
                                }
                            }
                        }
                    }

                    if (attachedImageUri != null) {
                        val previewBmp = rememberUriImageBitmap(attachedImageUri)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (previewBmp != null) {
                                Image(
                                    bitmap = previewBmp,
                                    contentDescription = "صورة مرفقة",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                                )
                            }
                            Text("صورة جاهزة للإرسال", style = MaterialTheme.typography.labelSmall, color = cs.primary, modifier = Modifier.weight(1f))
                            TextButton(onClick = { attachedImageUri = null }) { Text("إزالة") }
                        }
                    }

                    if (isRecordingVoice) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ErrorContainerLight,
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = ErrorRed)
                                Text(
                                    text = "جاري التسجيل... 0:${recordingElapsedSec.toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = OnErrorContainerDark,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = {
                                        voiceRecorder.cancelRecording()
                                        isRecordingVoice = false
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("إلغاء", color = ErrorRed)
                                }
                                Button(
                                    onClick = {
                                        val recorded = voiceRecorder.stopRecording()
                                        isRecordingVoice = false
                                        if (recorded != null && currentThread != null) {
                                            onSendVoiceNote(
                                                currentThread.threadId,
                                                currentThread.threadType,
                                                currentThread.partnerName,
                                                currentThread.partnerPhone,
                                                recorded.first,
                                                recorded.second,
                                            )
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("chat_stop_send_voice_button"),
                                ) {
                                    Text("إرسال")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(cs.primary.copy(alpha = 0.1f))
                                .testTag("chat_attach_photo_button"),
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = "إرفاق صورة المحصول", tint = cs.primary)
                        }
                        IconButton(
                            onClick = { showOfferDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SecondaryContainerAmber.copy(alpha = 0.25f))
                                .testTag("chat_open_offer_dialog_button"),
                        ) {
                            Icon(Icons.Rounded.PriceChange, contentDescription = "اقتراح سعر", tint = SecondaryAmber)
                        }
                        IconButton(
                            onClick = {
                                if (isRecordingVoice) {
                                    val recorded = voiceRecorder.stopRecording()
                                    isRecordingVoice = false
                                    if (recorded != null && currentThread != null) {
                                        onSendVoiceNote(
                                            currentThread.threadId,
                                            currentThread.threadType,
                                            currentThread.partnerName,
                                            currentThread.partnerPhone,
                                            recorded.first,
                                            recorded.second,
                                        )
                                    }
                                } else {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        if (voiceRecorder.startRecording().isSuccess) {
                                            isRecordingVoice = true
                                        } else {
                                            onShowMessage("تعذر تشغيل المسجل الصوتي")
                                        }
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isRecordingVoice) ErrorRed else cs.primary.copy(alpha = 0.12f))
                                .testTag("chat_voice_record_button"),
                        ) {
                            Icon(
                                if (isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = if (isRecordingVoice) "إيقاف وإرسال التسجيل" else "تسجيل رسالة صوتية",
                                tint = if (isRecordingVoice) SurfaceLowest else cs.primary,
                            )
                        }
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            placeholder = { Text("اكتب رسالة...") },
                            singleLine = true,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f).testTag("chat_message_input"),
                        )
                        IconButton(
                            onClick = {
                                val clean = draftText.trim()
                                if ((clean.isNotBlank() || attachedImageUri != null) && currentThread != null) {
                                    onSendMessage(
                                        currentThread.threadId,
                                        currentThread.threadType,
                                        currentThread.partnerName,
                                        currentThread.partnerPhone,
                                        clean.ifBlank { "تم إرفاق صورة من الضيعة" },
                                        attachedImageUri,
                                        null,
                                        null,
                                        null,
                                        null,
                                    )
                                    draftText = ""
                                    attachedImageUri = null
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(cs.primary)
                                .testTag("chat_send_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال", tint = cs.onPrimary)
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
                .testTag("fellah_chat_screen"),
        ) {
            // Thread switcher bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(threads, key = { it.threadId }) { thread ->
                    val selected = thread.threadId == effectiveThreadId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) cs.primary else cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectThread(thread.threadId) }
                            .testTag("chat_thread_${thread.threadId}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = when (thread.threadType) {
                                    ChatThreadType.TRADER -> Icons.Rounded.Storefront
                                    ChatThreadType.TRANSPORTER -> Icons.Rounded.LocalShipping
                                    ChatThreadType.SUPPORT -> Icons.Rounded.SupportAgent
                                },
                                contentDescription = null,
                                tint = if (selected) cs.onPrimary else cs.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text(
                                    text = thread.partnerName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) cs.onPrimary else cs.onSurface,
                                    maxLines = 1,
                                )
                                Text(
                                    text = if (thread.pendingOffersCount > 0) "${thread.threadType.labelAr} • ${thread.pendingOffersCount} عرض" else thread.threadType.labelAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) cs.onPrimary.copy(alpha = 0.85f) else cs.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("chat_messages_list"),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(currentMessages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isFromMe) Arrangement.End else Arrangement.Start,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (msg.isFromMe) 18.dp else 4.dp,
                                bottomEnd = if (msg.isFromMe) 4.dp else 18.dp,
                            ),
                            color = if (msg.isFromMe) cs.primary else cs.surfaceContainerLowest,
                            border = if (msg.isFromMe) null else BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier.widthIn(max = 300.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (!msg.isFromMe) {
                                    Text(
                                        text = msg.senderName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.primary,
                                    )
                                }
                                if (!msg.attachmentUri.isNullOrBlank()) {
                                    val bmp = rememberUriImageBitmap(msg.attachmentUri)
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = "صورة مرفقة في الدردشة",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)),
                                        )
                                    }
                                }
                                if (!msg.voiceNoteUri.isNullOrBlank()) {
                                    val isPlaying = playingMsgId == msg.id
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (msg.isFromMe) cs.onPrimary.copy(alpha = 0.16f) else PrimarySoft,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (isPlaying) {
                                                    voiceRecorder.stopPlayback()
                                                    playingMsgId = null
                                                } else {
                                                    playingMsgId = msg.id
                                                    val res = voiceRecorder.play(msg.voiceNoteUri) {
                                                        if (playingMsgId == msg.id) playingMsgId = null
                                                    }
                                                    if (res.isFailure) {
                                                        playingMsgId = null
                                                        onShowMessage("تعذر تشغيل الرسالة الصوتية")
                                                    }
                                                }
                                            }
                                            .testTag("chat_voice_play_${msg.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                if (isPlaying) Icons.Rounded.PauseCircle else Icons.Rounded.PlayCircle,
                                                contentDescription = "تشغيل الرسالة الصوتية",
                                                tint = if (msg.isFromMe) cs.onPrimary else cs.primary,
                                            )
                                            Icon(
                                                Icons.Rounded.GraphicEq,
                                                contentDescription = null,
                                                tint = if (msg.isFromMe) cs.onPrimary.copy(alpha = 0.85f) else cs.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Text(
                                                text = "رسالة صوتية (${msg.voiceDurationSec.coerceAtLeast(1)} ث)",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (msg.isFromMe) cs.onPrimary else PrimaryHarvest,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isFromMe) cs.onPrimary else cs.onSurface,
                                )

                                // Interactive Price Counter-Offer Card
                                if (msg.offerPriceMad != null) {
                                    val offerBg = if (msg.isFromMe) cs.onPrimary.copy(alpha = 0.14f) else PrimarySoft
                                    val offerFg = if (msg.isFromMe) cs.onPrimary else PrimaryHarvest
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = offerBg,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = msg.productNameAr ?: "عرض سعر",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = offerFg,
                                                )
                                                Text(
                                                    text = msg.offerStatus?.labelAr ?: PriceOfferStatus.PENDING.labelAr,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = offerFg,
                                                )
                                            }
                                            Text(
                                                text = "${formatMad(msg.offerPriceMad)} / ${msg.offerUnit ?: "كغ"} • الكمية: ${msg.offerQty ?: 100} ${msg.offerUnit ?: "كغ"}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = offerFg,
                                            )
                                            if (msg.offerStatus == PriceOfferStatus.PENDING && !msg.isFromMe) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Button(
                                                        onClick = { onRespondOffer(msg.id, true) },
                                                        shape = RoundedCornerShape(999.dp),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                        colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("chat_accept_offer_${msg.id}"),
                                                    ) {
                                                        Text("قبول", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            offerTargetMsgId = msg.id
                                                            offerProductInput = msg.productNameAr ?: "محصول فلاحي"
                                                            offerPriceInput = msg.offerPriceMad.toString()
                                                            offerQtyInput = (msg.offerQty ?: 100).toString()
                                                            offerUnitInput = msg.offerUnit ?: "كغ"
                                                            showOfferDialog = true
                                                        },
                                                        shape = RoundedCornerShape(999.dp),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("chat_counter_offer_${msg.id}"),
                                                    ) {
                                                        Text("مضاد", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                                    }
                                                    OutlinedButton(
                                                        onClick = { onRespondOffer(msg.id, false) },
                                                        shape = RoundedCornerShape(999.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                        border = BorderStroke(1.dp, ErrorRed),
                                                        modifier = Modifier.heightIn(min = 48.dp).testTag("chat_reject_offer_${msg.id}"),
                                                    ) {
                                                        Text("رفض", color = ErrorRed, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = msg.timeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.isFromMe) cs.onPrimary.copy(alpha = 0.75f) else cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
