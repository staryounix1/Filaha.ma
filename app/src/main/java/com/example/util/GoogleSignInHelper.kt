package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Base64
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.data.supabase.SupabaseConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import java.security.MessageDigest
import java.security.SecureRandom

private const val TAG = "FellahGoogleSignIn"

sealed interface GoogleSignInOutcome {
    data class Success(
        val idToken: String,
        val rawNonce: String,
        val displayName: String,
        val email: String,
    ) : GoogleSignInOutcome

    data class Cancelled(val reason: String = "") : GoogleSignInOutcome
    data class Error(val messageAr: String) : GoogleSignInOutcome
}

/**
 * Native Android Google Sign-In & One Tap powered by Jetpack Credential Manager.
 * Uses GetGoogleIdOption (One Tap) first and falls back to GetSignInWithGoogleOption
 * when triggered manually by the user.
 */
object GoogleSignInHelper {

    suspend fun clearCredentialState(context: Context) {
        try {
            val hostContext = context.findActivity() ?: context
            CredentialManager.create(hostContext)
                .clearCredentialState(ClearCredentialStateRequest())
        } catch (e: ClearCredentialException) {
            Log.w(TAG, "clearCredentialState skipped: ${e.message}")
        } catch (_: Exception) {
            // Safe no-op on devices without Credential Manager provider
        }
    }

    suspend fun requestGoogleOneTap(
        context: Context,
        autoTrigger: Boolean = false,
    ): GoogleSignInOutcome {
        if (!SupabaseConfig.isGoogleSignInConfigured) {
            return if (autoTrigger) {
                GoogleSignInOutcome.Cancelled("missing_client_id")
            } else {
                GoogleSignInOutcome.Error(
                    "تسجيل الدخول بـ Google غير مفعّل بعد: أضف GOOGLE_WEB_CLIENT_ID في الإعدادات السرية."
                )
            }
        }
        val hostContext = context.findActivity() ?: context
        val credentialManager = CredentialManager.create(hostContext)
        val rawNonce = generateRawNonce()
        val hashedNonce = sha256Hex(rawNonce)

        // 1. Native One Tap bottom sheet via GetGoogleIdOption
        val oneTapOption = GetGoogleIdOption.Builder()
            .setServerClientId(SupabaseConfig.googleWebClientId)
            .setFilterByAuthorizedAccounts(autoTrigger)
            .setAutoSelectEnabled(autoTrigger)
            .setNonce(hashedNonce)
            .build()
        val oneTapRequest = GetCredentialRequest.Builder()
            .addCredentialOption(oneTapOption)
            .build()

        return try {
            val response = credentialManager.getCredential(
                request = oneTapRequest,
                context = hostContext,
            )
            extractOutcome(response.credential, rawNonce)
        } catch (e: GetCredentialCancellationException) {
            val rawMsg = e.errorMessage?.toString().orEmpty()
            Log.w(TAG, "One Tap cancelled (auto=$autoTrigger): $rawMsg")
            if (!autoTrigger && isNonUserCancelError(rawMsg)) {
                requestExplicitGoogleSheet(credentialManager, hostContext, rawNonce, hashedNonce)
            } else {
                GoogleSignInOutcome.Cancelled(rawMsg)
            }
        } catch (e: NoCredentialException) {
            Log.w(TAG, "One Tap no credential (auto=$autoTrigger): ${e.errorMessage}")
            if (autoTrigger) {
                GoogleSignInOutcome.Cancelled("no_authorized_credential")
            } else {
                // 2. Fallback to explicit Sign in with Google native sheet when user clicks the button.
                requestExplicitGoogleSheet(credentialManager, hostContext, rawNonce, hashedNonce)
            }
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(TAG, "Invalid Google ID token", e)
            GoogleSignInOutcome.Error("رمز المصادقة من Google غير صالح.")
        } catch (e: GetCredentialException) {
            val rawMsg = e.errorMessage?.toString().orEmpty()
            Log.w(TAG, "One Tap error (auto=$autoTrigger, type=${e.type}): $rawMsg", e)
            if (autoTrigger) {
                if (isConfigError(rawMsg)) {
                    GoogleSignInOutcome.Error(formatCredentialErrorAr(rawMsg, e.type))
                } else {
                    GoogleSignInOutcome.Cancelled(rawMsg.ifBlank { e.type })
                }
            } else {
                // Retry once with explicit Google Sign-In sheet when One Tap fails for non-cancel reasons.
                val fallback = requestExplicitGoogleSheet(credentialManager, hostContext, rawNonce, hashedNonce)
                if (fallback is GoogleSignInOutcome.Cancelled && isConfigError(rawMsg)) {
                    GoogleSignInOutcome.Error(formatCredentialErrorAr(rawMsg, e.type))
                } else {
                    fallback
                }
            }
        } catch (e: Exception) {
            val rawMsg = e.message.orEmpty()
            Log.e(TAG, "One Tap unexpected error (auto=$autoTrigger): $rawMsg", e)
            if (autoTrigger) {
                GoogleSignInOutcome.Cancelled(rawMsg)
            } else {
                GoogleSignInOutcome.Error(formatCredentialErrorAr(rawMsg, e.javaClass.simpleName))
            }
        }
    }

    suspend fun requestGoogleIdToken(context: Context): GoogleSignInOutcome =
        requestGoogleOneTap(context = context, autoTrigger = false)

    private suspend fun requestExplicitGoogleSheet(
        credentialManager: CredentialManager,
        context: Context,
        rawNonce: String,
        hashedNonce: String,
    ): GoogleSignInOutcome {
        val option = GetSignInWithGoogleOption.Builder(SupabaseConfig.googleWebClientId)
            .setNonce(hashedNonce)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        return try {
            val response = credentialManager.getCredential(
                request = request,
                context = context,
            )
            extractOutcome(response.credential, rawNonce)
        } catch (e: GetCredentialCancellationException) {
            val rawMsg = e.errorMessage?.toString().orEmpty()
            Log.w(TAG, "Explicit Google sheet cancelled: $rawMsg")
            if (isNonUserCancelError(rawMsg)) {
                GoogleSignInOutcome.Error(formatCredentialErrorAr(rawMsg, e.type))
            } else {
                GoogleSignInOutcome.Cancelled(rawMsg)
            }
        } catch (e: NoCredentialException) {
            Log.w(TAG, "Explicit Google sheet no credential: ${e.errorMessage}")
            GoogleSignInOutcome.Error(
                "تعذر العثور على حساب Google جاهز على هذا الجهاز. حاول مجدداً أو استخدم البريد الإلكتروني."
            )
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(TAG, "Explicit Google sheet token parse error", e)
            GoogleSignInOutcome.Error("رمز المصادقة من Google غير صالح.")
        } catch (e: GetCredentialException) {
            val rawMsg = e.errorMessage?.toString().orEmpty()
            Log.w(TAG, "Explicit Google sheet error (type=${e.type}): $rawMsg", e)
            GoogleSignInOutcome.Error(formatCredentialErrorAr(rawMsg, e.type))
        } catch (e: Exception) {
            val rawMsg = e.message.orEmpty()
            Log.e(TAG, "Explicit Google sheet unexpected error: $rawMsg", e)
            GoogleSignInOutcome.Error(formatCredentialErrorAr(rawMsg, e.javaClass.simpleName))
        }
    }

    private fun extractOutcome(
        credential: Credential,
        rawNonce: String,
    ): GoogleSignInOutcome {
        return if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            if (googleCred.idToken.isBlank()) {
                GoogleSignInOutcome.Error("لم يتم استلام رمز ID Token من Google.")
            } else {
                GoogleSignInOutcome.Success(
                    idToken = googleCred.idToken,
                    rawNonce = rawNonce,
                    displayName = googleCred.displayName.orEmpty(),
                    email = googleCred.id,
                )
            }
        } else {
            GoogleSignInOutcome.Error("تعذر قراءة بيانات حساب Google (${credential.type}).")
        }
    }

    private fun isConfigError(rawMsg: String): Boolean {
        val m = rawMsg.lowercase()
        return m.contains("28444") ||
            m.contains("developer console") ||
            m.contains("developer_error") ||
            m.contains("reauth") ||
            m.contains("invalid") ||
            m.contains("client") ||
            m.contains("sha") ||
            m.contains("package") ||
            m.contains("not set up") ||
            m.contains("configuration") ||
            m.contains("failed to get id token") ||
            m.contains("test user") ||
            m.contains("access_denied")
    }

    private fun isNonUserCancelError(rawMsg: String): Boolean {
        if (rawMsg.isBlank()) return false
        val m = rawMsg.lowercase()
        if (m.contains("cancelled by the user") || m.contains("canceled by the user") || m.contains("user cancel")) {
            return false
        }
        return isConfigError(rawMsg) ||
            m.contains("error") ||
            m.contains("failed") ||
            m.contains("exception") ||
            m.contains("timeout")
    }

    private fun formatCredentialErrorAr(rawMsg: String, type: String): String {
        val m = rawMsg.lowercase()
        return when {
            m.contains("access_denied") || m.contains("test user") ->
                "تعذر تسجيل الدخول بهذا الحساب حالياً. يرجى المحاولة لاحقاً أو استخدام البريد الإلكتروني."
            m.contains("network") || m.contains("timeout") ->
                "تعذر الاتصال بخدمات Google. تحقق من اتصال الإنترنت."
            m.contains("28444") || m.contains("developer console") || m.contains("developer_error") || m.contains("not set up") ->
                "خدمة الدخول عبر Google غير متاحة مؤقتاً. يرجى المحاولة لاحقاً."
            else ->
                "تعذر تسجيل الدخول عبر Google. حاول مرة أخرى."
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private fun generateRawNonce(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
