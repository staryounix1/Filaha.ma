package com.example.data.supabase

import com.example.BuildConfig

/**
 * Reads Supabase configuration injected via BuildConfig by the Secrets Gradle Plugin.
 * Configure SUPABASE_URL and SUPABASE_ANON_KEY in the Secrets panel in AI Studio.
 */
object SupabaseConfig {

    val baseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() {
            val url = baseUrl
            val key = anonKey
            val validUrl = url.startsWith("https://") &&
                !url.contains("YOUR_PROJECT_ID", ignoreCase = true) &&
                url.length > 12
            val validKey = key.isNotBlank() &&
                !key.contains("YOUR_SUPABASE_ANON_KEY", ignoreCase = true) &&
                key.length >= 20
            return validUrl && validKey
        }
}
