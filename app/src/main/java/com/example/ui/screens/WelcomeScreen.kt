package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import com.example.R
import com.example.model.UserRole
import com.example.ui.theme.*
import com.example.util.AppSigningInfoHelper

/**
 * Screen _1: Fellah-Market Welcome / Auth Landing Screen.
 */
@Composable
fun WelcomeScreen(
    selectedRole: UserRole,
    selectedLanguage: String,
    initialEmail: String = "",
    initialRememberMe: Boolean = true,
    authError: String? = null,
    authLoading: Boolean = false,
    supabaseConfigured: Boolean = false,
    googleSignInConfigured: Boolean = false,
    googleAuthStageText: String? = null,
    onRoleSelected: (UserRole) -> Unit,
    onLanguageSelected: (String) -> Unit,
    onRememberMeChange: (Boolean) -> Unit = {},
    onClearAuthError: () -> Unit = {},
    onSignIn: (name: String, email: String, password: String, isRegister: Boolean) -> Unit,
    onSendPhoneOtp: (phone: String) -> Unit = {},
    onVerifyPhoneOtp: (phone: String, code: String, name: String) -> Unit = { _, _, _ -> },
    otpCodeSent: Boolean = false,
    onForgotPassword: () -> Unit = {},
    onGoogleSignIn: () -> Unit = {},
    onOAuthUnavailable: (String) -> Unit = {},
) {
    var isLoginTab by remember { mutableStateOf(true) }
    var usePhoneOtp by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var emailOrPhone by remember(initialEmail) { mutableStateOf(initialEmail) }
    var phoneInput by remember { mutableStateOf("+2126") }
    var otpInput by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var rememberMe by remember(initialRememberMe) { mutableStateOf(initialRememberMe) }
    var showLangMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceCanvas)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        // Hero farm plate with green gradient overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(275.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_welcome_farm),
                contentDescription = "حقول فلاحية مغربية",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                FarmGreenDeep.copy(alpha = 0.72f),
                                FarmGreenPrimary.copy(alpha = 0.58f),
                                SurfaceCanvas,
                            ),
                        ),
                    ),
            )

            // Top badge & language switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SurfaceLowest.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, SurfaceLowest.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Rounded.Eco, contentDescription = null, tint = FarmGreenFixed, modifier = Modifier.size(15.dp))
                        Text(
                            text = "سوق فلاحي موثوق 100%",
                            color = SurfaceLowest,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                Box {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SurfaceLowest.copy(alpha = 0.92f),
                        modifier = Modifier.clickable { showLangMenu = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(16.dp))
                            Text(selectedLanguage, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal)
                            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = OnSurfaceCharcoal, modifier = Modifier.size(16.dp))
                        }
                    }
                    DropdownMenu(expanded = showLangMenu, onDismissRequest = { showLangMenu = false }) {
                        listOf("العربية", "Français", "Tamazight").forEach { lang ->
                            DropdownMenuItem(
                                text = { Text(lang) },
                                onClick = {
                                    onLanguageSelected(lang)
                                    showLangMenu = false
                                },
                            )
                        }
                    }
                }
            }

            // Center brand emblem
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 24.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(SurfaceLowest)
                        .border(2.dp, HarvestGold.copy(alpha = 0.7f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Agriculture,
                        contentDescription = "Fellah Market",
                        tint = FarmGreenPrimary,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = SurfaceLowest, fontWeight = FontWeight.ExtraBold)) { append("Fellah") }
                        withStyle(SpanStyle(color = FarmGreenFixed, fontWeight = FontWeight.ExtraBold)) { append("-Market") }
                    },
                    fontSize = 28.sp,
                )
                Text(
                    text = "معاً نحو فلاحة أفضل ومستدامة",
                    style = MaterialTheme.typography.titleMedium,
                    color = SurfaceLowest,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "سوق فلاحي عصري يربط المزارع بالمستهلك مباشرة",
                    style = MaterialTheme.typography.bodySmall,
                    color = SurfaceLowest.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Main Auth Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .offset(y = (-18).dp),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceLowest,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, CardBorderSage),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Login / Register segmented pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(SurfaceLow)
                        .padding(4.dp),
                ) {
                    AuthModeTab(
                        text = "تسجيل الدخول",
                        icon = Icons.AutoMirrored.Rounded.Login,
                        selected = isLoginTab,
                        onClick = {
                            isLoginTab = true
                            onClearAuthError()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    AuthModeTab(
                        text = "إنشاء حساب",
                        icon = Icons.Rounded.PersonAdd,
                        selected = !isLoginTab,
                        onClick = {
                            isLoginTab = false
                            onClearAuthError()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "اختر منصتك للدخول:",
                    style = MaterialTheme.typography.titleSmall,
                    color = OnSurfaceCharcoal,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoleSelectorCard(
                        role = UserRole.FARMER,
                        shortLabel = "فلاح",
                        icon = Icons.Rounded.Agriculture,
                        selected = selectedRole == UserRole.FARMER,
                        onClick = { onRoleSelected(UserRole.FARMER) },
                        modifier = Modifier.weight(1f),
                    )
                    RoleSelectorCard(
                        role = UserRole.TRADER,
                        shortLabel = "تاجر",
                        icon = Icons.Rounded.Storefront,
                        selected = selectedRole == UserRole.TRADER,
                        onClick = { onRoleSelected(UserRole.TRADER) },
                        modifier = Modifier.weight(1f),
                    )
                    RoleSelectorCard(
                        role = UserRole.TRANSPORTER,
                        shortLabel = "صاحب نقل",
                        icon = Icons.Rounded.LocalShipping,
                        selected = selectedRole == UserRole.TRANSPORTER,
                        onClick = { onRoleSelected(UserRole.TRANSPORTER) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = selectedRole.subtitleAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = FarmGreenPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Email vs Phone OTP method selector (manual OTP, zero SMS permission)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = !usePhoneOtp,
                        onClick = {
                            usePhoneOtp = false
                            onClearAuthError()
                        },
                        label = { Text("البريد الإلكتروني", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Outlined.MailOutline, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("welcome_method_email"),
                    )
                    FilterChip(
                        selected = usePhoneOtp,
                        onClick = {
                            usePhoneOtp = true
                            onClearAuthError()
                        },
                        label = { Text("هاتف OTP", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("welcome_method_phone_otp"),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!isLoginTab) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it
                            onClearAuthError()
                        },
                        label = {
                            Text(
                                when (selectedRole) {
                                    UserRole.FARMER -> "الاسم الكامل أو اسم التعاونية"
                                    UserRole.TRADER -> "اسم التاجر أو الشركة"
                                    UserRole.TRANSPORTER -> "اسم السائق أو شركة النقل"
                                }
                            )
                        },
                        leadingIcon = { Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = FarmGreenPrimary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (usePhoneOtp) {
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = {
                            phoneInput = it.filter { ch -> ch.isDigit() || ch == '+' }
                            onClearAuthError()
                        },
                        label = { Text("رقم الهاتف المغربي") },
                        placeholder = { Text("+212612345678") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = FarmGreenPrimary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("welcome_phone_input"),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (otpCodeSent) {
                        OutlinedTextField(
                            value = otpInput,
                            onValueChange = {
                                otpInput = it.filter { ch -> ch.isDigit() }.take(6)
                                onClearAuthError()
                            },
                            label = { Text("رمز التحقق (6 أرقام)") },
                            placeholder = { Text("123456") },
                            leadingIcon = { Icon(Icons.Rounded.Pin, contentDescription = null, tint = FarmGreenPrimary) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("welcome_otp_code_input"),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = { onSendPhoneOtp(phoneInput) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("إعادة إرسال الرمز SMS", color = FarmGreenPrimary)
                        }
                    } else {
                        Text(
                            text = "ستتوصل برسالة SMS تحتوي رمز دخول مؤقت (إدخال يدوي آمن دون قراءة الرسائل).",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnSurfaceVariantOlive,
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = emailOrPhone,
                        onValueChange = {
                            emailOrPhone = it
                            onClearAuthError()
                        },
                        label = { Text("البريد الإلكتروني") },
                        placeholder = { Text("example@domain.com") },
                        leadingIcon = { Icon(Icons.Outlined.MailOutline, contentDescription = null, tint = FarmGreenPrimary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("welcome_email_input"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            onClearAuthError()
                        },
                        label = { Text("كلمة المرور") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = FarmGreenPrimary) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "إظهار كلمة المرور",
                                    tint = OutlineSage,
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("welcome_password_input"),
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = rememberMe,
                                onCheckedChange = {
                                    rememberMe = it
                                    onRememberMeChange(it)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = FarmGreenPrimary),
                            )
                            Text("تذكر بياناتي", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariantOlive)
                        }
                        TextButton(onClick = onForgotPassword) {
                            Icon(Icons.Rounded.LockReset, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("نسيت كلمة المرور؟", style = MaterialTheme.typography.labelSmall, color = FarmGreenPrimary)
                        }
                    }
                }

                if (!authError.isNullOrBlank()) {
                    val isGoogleAuthError = authError.contains("Google", ignoreCase = true) ||
                        authError.contains("SHA-1", ignoreCase = true) ||
                        authError.contains("OAuth", ignoreCase = true) ||
                        authError.contains("Test Users", ignoreCase = true)
                    val ctx = LocalContext.current
                    val signingInfo = remember(isGoogleAuthError) {
                        if (isGoogleAuthError) AppSigningInfoHelper.getCurrentSigningSnapshot(ctx) else null
                    }
                    var shaCopied by remember(authError) { mutableStateOf(false) }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ErrorContainerLight,
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .testTag("welcome_error_banner"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = OnErrorContainerDark, modifier = Modifier.size(18.dp))
                                Text(
                                    text = authError,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = OnErrorContainerDark,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            if (signingInfo != null) {
                                HorizontalDivider(color = ErrorRed.copy(alpha = 0.2f))
                                Text(
                                    text = "الحزمة: ${signingInfo.packageName}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = OnErrorContainerDark,
                                )
                                Text(
                                    text = "SHA-1: ${signingInfo.sha1Fingerprint}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = OnErrorContainerDark,
                                )
                                TextButton(
                                    onClick = {
                                        val clipboard = ctx.getSystemService(ClipboardManager::class.java)
                                        clipboard?.setPrimaryClip(
                                            ClipData.newPlainText("SHA-1", signingInfo.sha1Fingerprint)
                                        )
                                        shaCopied = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("copy_sha1_button"),
                                ) {
                                    Icon(
                                        imageVector = if (shaCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = if (shaCopied) "تم نسخ بصمة SHA-1" else "نسخ بصمة SHA-1",
                                        tint = OnErrorContainerDark,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (shaCopied) "تم نسخ SHA-1 ✓" else "نسخ SHA-1",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = OnErrorContainerDark,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        if (usePhoneOtp) {
                            if (otpCodeSent) {
                                onVerifyPhoneOtp(phoneInput, otpInput, fullName)
                            } else {
                                onSendPhoneOtp(phoneInput)
                            }
                        } else {
                            onSignIn(fullName, emailOrPhone, password, !isLoginTab)
                        }
                    },
                    enabled = !authLoading,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FarmGreenAction),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("welcome_submit_button"),
                ) {
                    if (authLoading) {
                        CircularProgressIndicator(
                            color = SurfaceLowest,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (usePhoneOtp) "جاري التحقق..." else if (isLoginTab) "جاري الدخول..." else "جاري إنشاء الحساب...",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    } else {
                        Text(
                            text = when {
                                usePhoneOtp && !otpCodeSent -> "إرسال رمز التحقق (OTP)"
                                usePhoneOtp && otpCodeSent -> "تأكيد الرمز والدخول"
                                isLoginTab -> "دخول إلى منصة ${selectedRole.labelAr}"
                                else -> "إنشاء حساب جديد"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = CardBorderSage)
                    Text(
                        text = "  أو المتابعة السريعة عبر  ",
                        style = MaterialTheme.typography.labelSmall,
                        color = OutlineSage,
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = CardBorderSage)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onGoogleSignIn,
                        enabled = !authLoading && googleAuthStageText == null,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardBorderSage),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("google_sign_in_button"),
                    ) {
                        Text(
                            text = when {
                                !googleAuthStageText.isNullOrBlank() -> googleAuthStageText
                                authLoading -> "جاري..."
                                else -> "Google"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = OnSurfaceCharcoal,
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = { onOAuthUnavailable("Facebook") },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardBorderSage),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("Facebook", style = MaterialTheme.typography.labelLarge, color = Color(0xFF1877F2))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (supabaseConfigured && googleSignInConfigured) {
                        FarmGreenFixed.copy(alpha = 0.25f)
                    } else {
                        ErrorContainerLight.copy(alpha = 0.7f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (supabaseConfigured && googleSignInConfigured) {
                            FarmGreenPrimary.copy(alpha = 0.25f)
                        } else {
                            ErrorRed.copy(alpha = 0.3f)
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_readiness_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (supabaseConfigured && googleSignInConfigured) {
                                Icons.Rounded.CloudDone
                            } else {
                                Icons.Rounded.CloudOff
                            },
                            contentDescription = null,
                            tint = if (supabaseConfigured && googleSignInConfigured) FarmGreenPrimary else OnErrorContainerDark,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = buildString {
                                append(if (supabaseConfigured) "Supabase متصل" else "Supabase غير مهيأ")
                                append("  •  ")
                                append(if (googleSignInConfigured) "Google جاهز" else "Google غير مهيأ")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (supabaseConfigured && googleSignInConfigured) FarmGreenPrimary else OnErrorContainerDark,
                        )
                    }
                }
            }
        }

        // Promo banner for new farmers
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(18.dp),
            color = FarmGreenPrimary,
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceLowest.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.EnergySavingsLeaf, contentDescription = null, tint = FarmGreenFixed)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("فلاح جديد معنا؟", style = MaterialTheme.typography.labelLarge, color = SurfaceLowest)
                        Text(
                            "احصل على باقة ترويجية مجانية لأول 3 محاصيل!",
                            style = MaterialTheme.typography.bodySmall,
                            color = SurfaceLowest.copy(alpha = 0.9f),
                        )
                    }
                }
                TextButton(
                    onClick = {
                        onRoleSelected(UserRole.FARMER)
                        isLoginTab = false
                    },
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = HarvestGold,
                        contentColor = OnSurfaceCharcoal,
                    ),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text("سجّل الآن", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Trust footer row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TrustMiniTile(Icons.Rounded.VerifiedUser, "حماية مشفرة", "معاملات آمنة 100%", Modifier.weight(1f))
            TrustMiniTile(Icons.Rounded.SupportAgent, "دعم فلاحي", "مرافقة يومية 24/7", Modifier.weight(1f))
            TrustMiniTile(Icons.Rounded.LocalShipping, "توصيل ريفي", "شحن مباشر للمزارع", Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun AuthModeTab(
    text: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(999.dp),
        color = if (selected) FarmGreenPrimary else Color.Transparent,
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) SurfaceLowest else OutlineSage, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) SurfaceLowest else OnSurfaceVariantOlive,
            )
        }
    }
}

@Composable
private fun RoleSelectorCard(
    role: UserRole,
    shortLabel: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .heightIn(min = 78.dp)
            .clickable { onClick() }
            .testTag("role_${role.name.lowercase()}"),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) FarmGreenPrimary.copy(alpha = 0.1f) else SurfaceLow,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) FarmGreenPrimary else CardBorderSage),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) FarmGreenPrimary else OutlineSage, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = shortLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (selected) FarmGreenPrimary else OnSurfaceCharcoal,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun TrustMiniTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceLowest,
        border = BorderStroke(1.dp, CardBorderSage),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = FarmGreenPrimary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(3.dp))
            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OnSurfaceCharcoal, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = OutlineSage, maxLines = 1, textAlign = TextAlign.Center, fontSize = 9.sp)
        }
    }
}
