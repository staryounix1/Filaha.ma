package com.example.util

import android.content.Context
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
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

sealed interface GoogleSignInOutcome {
    data class Success(
        val idToken: String,
        val rawNonce: String,
        val displayName: String,
        val email: String,
    ) : GoogleSignInOutcome

    data object Cancelled : GoogleSignInOutcome
    data class Error(val messageAr: String) : GoogleSignInOutcome
}

/**
 * Native Android Google Sign-In & One Tap powered by Jetpack Credential Manager.
 * Uses GetGoogleIdOption (One Tap) first and falls back to GetSignInWithGoogleOption
 * when triggered manually by the user.
 */
object GoogleSignInHelper {

    suspend fun requestGoogleOneTap(
        context: Context,
        autoTrigger: Boolean = false,
    ): GoogleSignInOutcome {
        if (!SupabaseConfig.isGoogleSignInConfigured) {
            return if (autoTrigger) {
                GoogleSignInOutcome.Cancelled
            } else {
                GoogleSignInOutcome.Error(
                    "تسجيل الدخول بـ Google غير مفعّل بعد: أضف GOOGLE_WEB_CLIENT_ID في الإعدادات السرية."
                )
            }
        }
        val credentialManager = CredentialManager.create(context)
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
                context = context,
            )
            extractOutcome(response.credential, rawNonce)
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Cancelled
        } catch (_: NoCredentialException) {
            if (autoTrigger) {
                // Stay silent on automatic One Tap prompt if no previously authorized account exists.
                GoogleSignInOutcome.Cancelled
            } else {
                // 2. Fallback to explicit Sign in with Google native sheet when user clicks the button.
                requestExplicitGoogleSheet(credentialManager, context, rawNonce, hashedNonce)
            }
        } catch (_: GoogleIdTokenParsingException) {
            GoogleSignInOutcome.Error("رمز المصادقة من Google غير صالح.")
        } catch (e: GetCredentialException) {
            if (autoTrigger) {
                GoogleSignInOutcome.Cancelled
            } else {
                GoogleSignInOutcome.Error(e.errorMessage?.toString() ?: "تعذر تسجيل الدخول عبر Google.")
            }
        } catch (e: Exception) {
            if (autoTrigger) {
                GoogleSignInOutcome.Cancelled
            } else {
                GoogleSignInOutcome.Error(e.message ?: "تعذر تسجيل الدخول عبر Google.")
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
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInOutcome.Error("لا يوجد حساب Google جاهز على هذا الجهاز. أضف حساباً أو تأكد من SHA-1.")
        } catch (_: GoogleIdTokenParsingException) {
            GoogleSignInOutcome.Error("رمز المصادقة من Google غير صالح.")
        } catch (e: GetCredentialException) {
            GoogleSignInOutcome.Error(e.errorMessage?.toString() ?: "تعذر تسجيل الدخول عبر Google.")
        } catch (e: Exception) {
            GoogleSignInOutcome.Error(e.message ?: "تعذر تسجيل الدخول عبر Google.")
        }
    }

    private fun extractOutcome(
        credential: androidx.credentials.Credential,
        rawNonce: String,
    ): GoogleSignInOutcome {
        return if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
            GoogleSignInOutcome.Success(
                idToken = googleCred.idToken,
                rawNonce = rawNonce,
                displayName = googleCred.displayName.orEmpty(),
                email = googleCred.id,
            )
        } else {
            GoogleSignInOutcome.Error("تعذر قراءة بيانات حساب Google.")
        }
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
