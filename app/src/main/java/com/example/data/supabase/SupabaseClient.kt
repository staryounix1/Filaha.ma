package com.example.data.supabase

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface SupabaseResult<out T> {
    data class Success<T>(val data: T) : SupabaseResult<T>
    data class Error(val message: String, val code: Int = -1) : SupabaseResult<Nothing>
    data object NotConfigured : SupabaseResult<Nothing>
}

data class SupabaseSession(
    val accessToken: String,
    val userId: String,
    val email: String,
    val fullName: String,
    val role: String,
)

/**
 * Lightweight native Supabase REST client built with OkHttp + org.json.
 * Covers GoTrue Auth and PostgREST CRUD without extra Gradle dependencies.
 * Never logs credentials, access tokens, or API keys.
 */
class SupabaseClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build(),
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Volatile
    var session: SupabaseSession? = null
        private set

    fun clearSession() {
        session = null
    }

    private fun buildUrl(path: String, queryParams: Map<String, String> = emptyMap()): String? {
        val raw = "${SupabaseConfig.baseUrl}/${path.trimStart('/')}"
        val parsed = raw.toHttpUrlOrNull() ?: return null
        val builder = parsed.newBuilder()
        queryParams.forEach { (k, v) -> builder.addQueryParameter(k, v) }
        return builder.build().toString()
    }

    private fun Request.Builder.applySupabaseHeaders(useUserToken: Boolean = true): Request.Builder {
        val anon = SupabaseConfig.anonKey
        val userToken = if (useUserToken) session?.accessToken else null
        header("apikey", anon)
        if (!userToken.isNullOrBlank()) {
            header("Authorization", "Bearer $userToken")
        } else if (anon.isNotBlank() && !anon.startsWith("sb_publishable_")) {
            header("Authorization", "Bearer $anon")
        }
        header("Content-Type", "application/json")
        return this
    }

    private fun parseErrorMessage(bodyText: String, code: Int): String {
        return try {
            val json = JSONObject(bodyText)
            json.optString("error_description")
                .ifBlank { json.optString("msg") }
                .ifBlank { json.optString("message") }
                .ifBlank { json.optString("error") }
                .ifBlank { "HTTP $code" }
        } catch (_: Exception) {
            "HTTP $code"
        }
    }

    // ------------------------------------------------------------------------
    // GoTrue Auth
    // ------------------------------------------------------------------------

    suspend fun signUp(
        email: String,
        password: String,
        fullName: String,
        role: String,
    ): SupabaseResult<SupabaseSession?> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext SupabaseResult.NotConfigured
        val url = buildUrl("/auth/v1/signup") ?: return@withContext SupabaseResult.Error("رابط Supabase غير صالح")
        val payload = JSONObject().apply {
            put("email", email.trim())
            put("password", password)
            put("data", JSONObject().apply {
                put("full_name", fullName.trim())
                put("role", role)
            })
        }
        val req = Request.Builder()
            .url(url)
            .applySupabaseHeaders(useUserToken = false)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        try {
            httpClient.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext SupabaseResult.Error(parseErrorMessage(text, res.code), res.code)
                }
                val json = if (text.isNotBlank()) JSONObject(text) else JSONObject()
                val token = json.optString("access_token")
                val userObj = json.optJSONObject("user") ?: json
                val userId = userObj.optString("id")
                val meta = userObj.optJSONObject("user_metadata")
                if (token.isNotBlank() && userId.isNotBlank()) {
                    val created = SupabaseSession(
                        accessToken = token,
                        userId = userId,
                        email = userObj.optString("email", email.trim()),
                        fullName = meta?.optString("full_name").orEmpty().ifBlank { fullName.trim() },
                        role = meta?.optString("role").orEmpty().ifBlank { role },
                    )
                    session = created
                    SupabaseResult.Success(created)
                } else {
                    // Email confirmation may be enabled on the Supabase project.
                    SupabaseResult.Success(null)
                }
            }
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "تعذر الاتصال بخادم المصادقة")
        }
    }

    suspend fun signIn(
        email: String,
        password: String,
    ): SupabaseResult<SupabaseSession> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext SupabaseResult.NotConfigured
        val url = buildUrl("/auth/v1/token", mapOf("grant_type" to "password"))
            ?: return@withContext SupabaseResult.Error("رابط Supabase غير صالح")
        val payload = JSONObject().apply {
            put("email", email.trim())
            put("password", password)
        }
        val req = Request.Builder()
            .url(url)
            .applySupabaseHeaders(useUserToken = false)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        try {
            httpClient.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext SupabaseResult.Error(parseErrorMessage(text, res.code), res.code)
                }
                val json = JSONObject(text)
                val token = json.optString("access_token")
                val userObj = json.optJSONObject("user") ?: JSONObject()
                val userId = userObj.optString("id")
                val meta = userObj.optJSONObject("user_metadata")
                if (token.isBlank() || userId.isBlank()) {
                    return@withContext SupabaseResult.Error("استجابة غير مكتملة من الخادم")
                }
                val active = SupabaseSession(
                    accessToken = token,
                    userId = userId,
                    email = userObj.optString("email", email.trim()),
                    fullName = meta?.optString("full_name").orEmpty(),
                    role = meta?.optString("role").orEmpty().ifBlank { "BUYER" },
                )
                session = active
                SupabaseResult.Success(active)
            }
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "تعذر تسجيل الدخول")
        }
    }

    suspend fun signInWithGoogleIdToken(
        idToken: String,
        rawNonce: String,
        fallbackRole: String = "BUYER",
    ): SupabaseResult<SupabaseSession> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext SupabaseResult.NotConfigured
        val url = buildUrl("/auth/v1/token", mapOf("grant_type" to "id_token"))
            ?: return@withContext SupabaseResult.Error("رابط Supabase غير صالح")
        val payload = JSONObject().apply {
            put("provider", "google")
            put("id_token", idToken)
            if (rawNonce.isNotBlank()) put("nonce", rawNonce)
        }
        val req = Request.Builder()
            .url(url)
            .applySupabaseHeaders(useUserToken = false)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        try {
            httpClient.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext SupabaseResult.Error(parseErrorMessage(text, res.code), res.code)
                }
                val json = JSONObject(text)
                val token = json.optString("access_token")
                val userObj = json.optJSONObject("user") ?: JSONObject()
                val userId = userObj.optString("id")
                val meta = userObj.optJSONObject("user_metadata")
                if (token.isBlank() || userId.isBlank()) {
                    return@withContext SupabaseResult.Error("استجابة غير مكتملة من خادم المصادقة")
                }
                val fullName = meta?.optString("full_name").orEmpty()
                    .ifBlank { meta?.optString("name").orEmpty() }
                val active = SupabaseSession(
                    accessToken = token,
                    userId = userId,
                    email = userObj.optString("email"),
                    fullName = fullName,
                    role = meta?.optString("role").orEmpty().ifBlank { fallbackRole },
                )
                session = active
                SupabaseResult.Success(active)
            }
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "تعذر تسجيل الدخول عبر Google")
        }
    }

    suspend fun signOut(): SupabaseResult<Unit> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) {
            clearSession()
            return@withContext SupabaseResult.NotConfigured
        }
        val currentToken = session?.accessToken
        clearSession()
        if (currentToken.isNullOrBlank()) return@withContext SupabaseResult.Success(Unit)
        val url = buildUrl("/auth/v1/logout") ?: return@withContext SupabaseResult.Success(Unit)
        val req = Request.Builder()
            .url(url)
            .header("apikey", SupabaseConfig.anonKey)
            .header("Authorization", "Bearer $currentToken")
            .post("".toRequestBody(jsonMediaType))
            .build()
        try {
            httpClient.newCall(req).execute().use {
                SupabaseResult.Success(Unit)
            }
        } catch (_: Exception) {
            SupabaseResult.Success(Unit)
        }
    }

    suspend fun resetPassword(email: String): SupabaseResult<Unit> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext SupabaseResult.NotConfigured
        val url = buildUrl("/auth/v1/recover")
            ?: return@withContext SupabaseResult.Error("رابط Supabase غير صالح")
        val payload = JSONObject().apply { put("email", email.trim()) }
        val req = Request.Builder()
            .url(url)
            .applySupabaseHeaders(useUserToken = false)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        try {
            httpClient.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext SupabaseResult.Error(parseErrorMessage(text, res.code), res.code)
                }
                SupabaseResult.Success(Unit)
            }
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "تعذر إرسال رابط استعادة كلمة المرور")
        }
    }

    suspend fun sendPhoneOtp(phone: String): SupabaseResult<Unit> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext SupabaseResult.NotConfigured
        val cleanPhone = phone.trim().replace(" ", "")
        if (cleanPhone.length < 9) {
            return@withContext SupabaseResult.Error("يرجى إدخال رقم هاتف مغربي صحيح (+212...)")
        }
        val url = buildUrl("/auth/v1/otp")
            ?: return@withContext SupabaseResult.Error("رابط Supabase غير صالح")
        val payload = JSONObject().apply {
            put("phone", cleanPhone)
            put("create_user", true)
        }
        val req = Request.Builder()
            .url(url)
            .applySupabaseHeaders(useUserToken = false)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        try {
            httpClient.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext SupabaseResult.Error(parseErrorMessage(text, res.code), res.code)
                }
                SupabaseResult.Success(Unit)
            }
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "تعذر إرسال رمز التحقق SMS")
        }
    }

    suspend fun verifyPhoneOtp(
        phone: String,
        token: String,
        role: String = "BUYER",
        fullName: String = "",
    ): SupabaseResult<SupabaseSession> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext SupabaseResult.NotConfigured
        val cleanPhone = phone.trim().replace(" ", "")
        val cleanToken = token.trim()
        if (cleanToken.length < 4) {
            return@withContext SupabaseResult.Error("يرجى إدخال رمز التحقق المكون من 6 أرقام")
        }
        val url = buildUrl("/auth/v1/verify")
            ?: return@withContext SupabaseResult.Error("رابط Supabase غير صالح")
        val payload = JSONObject().apply {
            put("phone", cleanPhone)
            put("token", cleanToken)
            put("type", "sms")
        }
        val req = Request.Builder()
            .url(url)
            .applySupabaseHeaders(useUserToken = false)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        try {
            httpClient.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext SupabaseResult.Error(parseErrorMessage(text, res.code), res.code)
                }
                val json = JSONObject(text)
                val accessToken = json.optString("access_token")
                val userObj = json.optJSONObject("user") ?: JSONObject()
                val userId = userObj.optString("id")
                val meta = userObj.optJSONObject("user_metadata")
                if (accessToken.isBlank() || userId.isBlank()) {
                    return@withContext SupabaseResult.Error("رمز التحقق غير صحيح أو منتهي الصلاحية")
                }
                val active = SupabaseSession(
                    accessToken = accessToken,
                    userId = userId,
                    email = userObj.optString("email").ifBlank { cleanPhone },
                    fullName = meta?.optString("full_name").orEmpty().ifBlank { fullName.trim() },
                    role = meta?.optString("role").orEmpty().ifBlank { role },
                )
                session = active
                SupabaseResult.Success(active)
            }
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "تعذر التحقق من رمز OTP")
        }
    }

    // ------------------------------------------------------------------------
    // PostgREST Generic Helpers
    // ------------------------------------------------------------------------

    suspend fun selectArray(
        table: String,
        queryParams: Map<String, String> = mapOf("select" to "*"),
    ): SupabaseResult<JSONArray> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext SupabaseResult.NotConfigured
        val url = buildUrl("/rest/v1/$table", queryParams)
            ?: return@withContext SupabaseResult.Error("رابط الاستعلام غير صالح")
        val req = Request.Builder()
            .url(url)
            .applySupabaseHeaders(useUserToken = true)
            .get()
            .build()
        try {
            httpClient.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext SupabaseResult.Error(parseErrorMessage(text, res.code), res.code)
                }
                SupabaseResult.Success(if (text.isNotBlank()) JSONArray(text) else JSONArray())
            }
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "تعذر جلب البيانات")
        }
    }

    suspend fun insert(
        table: String,
        body: JSONObject,
        upsert: Boolean = false,
    ): SupabaseResult<Unit> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext SupabaseResult.NotConfigured
        val url = buildUrl("/rest/v1/$table")
            ?: return@withContext SupabaseResult.Error("رابط الإدخال غير صالح")
        val prefer = if (upsert) "resolution=merge-duplicates,return=minimal" else "return=minimal"
        val req = Request.Builder()
            .url(url)
            .applySupabaseHeaders(useUserToken = true)
            .header("Prefer", prefer)
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        try {
            httpClient.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext SupabaseResult.Error(parseErrorMessage(text, res.code), res.code)
                }
                SupabaseResult.Success(Unit)
            }
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "تعذر حفظ البيانات")
        }
    }

    suspend fun patch(
        table: String,
        queryParams: Map<String, String>,
        body: JSONObject,
    ): SupabaseResult<Unit> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext SupabaseResult.NotConfigured
        val url = buildUrl("/rest/v1/$table", queryParams)
            ?: return@withContext SupabaseResult.Error("رابط التحديث غير صالح")
        val req = Request.Builder()
            .url(url)
            .applySupabaseHeaders(useUserToken = true)
            .header("Prefer", "return=minimal")
            .patch(body.toString().toRequestBody(jsonMediaType))
            .build()
        try {
            httpClient.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext SupabaseResult.Error(parseErrorMessage(text, res.code), res.code)
                }
                SupabaseResult.Success(Unit)
            }
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "تعذر تحديث البيانات")
        }
    }

    suspend fun delete(
        table: String,
        queryParams: Map<String, String>,
    ): SupabaseResult<Unit> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext SupabaseResult.NotConfigured
        val url = buildUrl("/rest/v1/$table", queryParams)
            ?: return@withContext SupabaseResult.Error("رابط الحذف غير صالح")
        val req = Request.Builder()
            .url(url)
            .applySupabaseHeaders(useUserToken = true)
            .delete()
            .build()
        try {
            httpClient.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext SupabaseResult.Error(parseErrorMessage(text, res.code), res.code)
                }
                SupabaseResult.Success(Unit)
            }
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "تعذر حذف البيانات")
        }
    }

    suspend fun rpc(
        functionName: String,
        params: JSONObject = JSONObject(),
    ): SupabaseResult<String> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext SupabaseResult.NotConfigured
        val url = buildUrl("/rest/v1/rpc/$functionName")
            ?: return@withContext SupabaseResult.Error("رابط الدالة السحابية غير صالح")
        val req = Request.Builder()
            .url(url)
            .applySupabaseHeaders(useUserToken = true)
            .post(params.toString().toRequestBody(jsonMediaType))
            .build()
        try {
            httpClient.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext SupabaseResult.Error(parseErrorMessage(text, res.code), res.code)
                }
                SupabaseResult.Success(text)
            }
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "تعذر تنفيذ العملية السحابية")
        }
    }

    // ------------------------------------------------------------------------
    // Supabase Storage Upload
    // ------------------------------------------------------------------------

    suspend fun uploadObject(
        bucket: String,
        objectPath: String,
        bytes: ByteArray,
        contentType: String = "image/jpeg",
        upsert: Boolean = true,
    ): SupabaseResult<String> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) return@withContext SupabaseResult.NotConfigured
        val activeToken = session?.accessToken ?: return@withContext SupabaseResult.Error("يرجى تسجيل الدخول لرفع الصور")
        val cleanPath = objectPath.trimStart('/')
        val url = buildUrl("/storage/v1/object/$bucket/$cleanPath")
            ?: return@withContext SupabaseResult.Error("رابط رفع الملف غير صالح")
        val mediaType = contentType.toMediaType()
        val req = Request.Builder()
            .url(url)
            .header("apikey", SupabaseConfig.anonKey)
            .header("Authorization", "Bearer $activeToken")
            .header("x-upsert", if (upsert) "true" else "false")
            .post(bytes.toRequestBody(mediaType))
            .build()
        try {
            httpClient.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext SupabaseResult.Error(parseErrorMessage(text, res.code), res.code)
                }
                val publicUrl = "${SupabaseConfig.baseUrl}/storage/v1/object/public/$bucket/$cleanPath"
                SupabaseResult.Success(publicUrl)
            }
        } catch (e: Exception) {
            SupabaseResult.Error(e.message ?: "تعذر رفع الصورة إلى السحابة")
        }
    }
}
