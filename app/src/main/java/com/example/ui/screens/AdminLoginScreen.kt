package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

/**
 * شاشة دخول الإدارة (مركز القيادة الموحد) — فلاح ماركت.
 * تُفتح بالضغط المطول على زر رفع الصوت لمدة 5 ثوانٍ.
 * يتم التحقق من صلاحيات الإدارة مباشرة عبر خادم Supabase.
 */
@Composable
fun AdminLoginScreen(
    isLoading: Boolean,
    errorMessage: String?,
    isSupabaseConfigured: Boolean,
    lockoutSecondsLeft: Int = 0,
    onSubmit: (email: String, password: String) -> Unit,
    onClearError: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val isLocked = lockoutSecondsLeft > 0
    val canSubmit = !isLoading && !isLocked && email.trim().contains("@") && password.isNotEmpty()

    Scaffold(
        containerColor = SurfaceLightSheet,
        topBar = {
            Surface(
                color = SurfaceLowest,
                border = BorderStroke(0.5.dp, OutlineVariantSheet.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.size(48.dp).testTag("admin_login_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = TextPrimarySheet,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "دخول الإدارة",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimarySheet,
                        )
                        Text(
                            text = "مركز قيادة فلاح ماركت",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondarySheet,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .testTag("admin_login_screen"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SurfaceLowest,
                border = BorderStroke(1.dp, OutlineVariantSheet.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(PrimarySoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = PrimaryHarvest,
                            modifier = Modifier.size(34.dp),
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "تسجيل دخول المشرف",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimarySheet,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "أدخل بيانات حساب الإدارة المعتمد للوصول إلى مركز القيادة الموحد",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondarySheet,
                            textAlign = TextAlign.Center,
                        )
                    }

                    if (!isSupabaseConfigured) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = WarningSoft,
                            modifier = Modifier.fillMaxWidth().testTag("admin_login_unconfigured_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = OnWarningSoft, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "خدمة التحقق السحابي غير مفعلة حالياً. يجب إعداد مفاتيح Supabase للتحقق من صلاحيات المشرف.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnWarningSoft,
                                )
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ErrorContainerLight,
                            modifier = Modifier.fillMaxWidth().testTag("admin_login_error_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(20.dp))
                                Text(
                                    text = errorMessage,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ErrorRed,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    if (isLocked) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = WarningSoft,
                            modifier = Modifier.fillMaxWidth().testTag("admin_login_lockout_banner"),
                        ) {
                            Text(
                                text = "محاولات متعددة فاشلة. يرجى الانتظار $lockoutSecondsLeft ثانية قبل إعادة المحاولة.",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = OnWarningSoft,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            if (errorMessage != null) onClearError()
                        },
                        label = { Text("البريد الإلكتروني للمشرف") },
                        placeholder = { Text("admin@example.com") },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = PrimaryHarvest) },
                        singleLine = true,
                        enabled = !isLoading && !isLocked,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_login_email_input"),
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (errorMessage != null) onClearError()
                        },
                        label = { Text("كلمة المرور") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = PrimaryHarvest) },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.size(48.dp).testTag("admin_login_toggle_password"),
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (passwordVisible) "إخفاء كلمة المرور" else "إظهار كلمة المرور",
                                    tint = TextSecondarySheet,
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        enabled = !isLoading && !isLocked,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { if (canSubmit) onSubmit(email.trim(), password) },
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_login_password_input"),
                    )

                    Button(
                        onClick = { onSubmit(email.trim(), password) },
                        enabled = canSubmit,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryHarvest),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("admin_login_submit_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = SurfaceLowest,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("جارٍ التحقق...", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("الدخول إلى لوحة الإدارة", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    TextButton(
                        onClick = onBack,
                        enabled = !isLoading,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("admin_login_cancel_button"),
                    ) {
                        Text("إلغاء والعودة", color = TextSecondarySheet, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
