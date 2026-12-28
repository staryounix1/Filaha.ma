package com.example.data.supabase

import com.example.BuildConfig

/**
 * Reads Supabase configuration injected via BuildConfig by the Secrets Gradle Plugin.
 * Configure SUPABASE_URL and SUPABASE_ANON_KEY in the Secrets panel in AI Studio.
 */
object SupabaseConfig {

    private fun cleanSecret(raw: String): String =
        raw.trim().trim('"', '\'').trim()

    val baseUrl: String
        get() = cleanSecret(BuildConfig.SUPABASE_URL).trimEnd('/')

    val anonKey: String
        get() = cleanSecret(BuildConfig.SUPABASE_ANON_KEY)

    val isConfigured: Boolean
        get() = missingConfigReasonAr == null

    val missingConfigReasonAr: String?
        get() {
            val url = baseUrl
            val key = anonKey
            val validUrl = url.startsWith("https://") &&
                !url.contains("YOUR_PROJECT_ID", ignoreCase = true) &&
                url.length > 12
            val validKey = key.isNotBlank() &&
                !key.contains("YOUR_SUPABASE_ANON_KEY", ignoreCase = true) &&
                key.length >= 20
            return when {
                !validUrl && !validKey -> "SUPABASE_URL و SUPABASE_ANON_KEY غير مضبوطين"
                !validUrl -> "SUPABASE_URL مفقود أو لا يبدأ بـ https://"
                !validKey -> "SUPABASE_ANON_KEY مفقود أو غير مكتمل"
                else -> null
            }
        }

    val googleWebClientId: String
        get() = cleanSecret(BuildConfig.GOOGLE_WEB_CLIENT_ID)

    val isGoogleSignInConfigured: Boolean
        get() {
            val id = googleWebClientId
            return id.endsWith(".apps.googleusercontent.com") &&
                !id.contains("YOUR_GOOGLE_WEB_CLIENT_ID", ignoreCase = true)
        }
}
