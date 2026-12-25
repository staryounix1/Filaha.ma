package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import org.json.JSONArray
import org.json.JSONObject

data class CachedWeatherSnapshot(
    val region: String,
    val temperatureC: Double,
    val humidityPct: Int,
    val windKmh: Double,
    val rainChancePct: Int,
    val conditionAr: String,
    val advisoryAr: String,
    val alertsJson: List<String>,
    val updatedLabel: String,
    val days: List<CachedWeatherDay>,
    val isLive: Boolean,
)

data class CachedWeatherDay(
    val dayLabel: String,
    val conditionAr: String,
    val highTemp: Int,
    val lowTemp: Int,
    val rainChance: Int,
)

data class CachedPrefsPayload(
    val language: String = "العربية",
    val darkMode: Boolean = false,
    val soundEnabled: Boolean = true,
    val selectedRegion: String = "الرباط - سلا - القنيطرة",
    val selectedWarehouse: String = "مخزن برشيد المركزي",
    val appliedCoupon: String? = null,
    val favoriteIds: Set<String> = setOf("p_tomato", "p_olive_oil"),
    val userName: String = "تعاونية سوس الفلاحية",
    val userEmail: String = "",
    val userPhone: String = "+212 6 12 34 56 78",
    val followedSellers: Set<String> = emptySet(),
    val avatarUri: String? = null,
    val rememberMe: Boolean = true,
    val productionModeOnly: Boolean = false,
)

data class QueuedOfflineAction(
    val id: String,
    val type: String, // ACCEPT_ORDER, REJECT_ORDER, SHIPMENT_STAGE, SUBMIT_POD, LIVE_GPS
    val payloadJson: String,
    val createdAtLabel: String = "محفوظ محلياً",
)

/**
 * Offline persistence cache for rural connectivity reliability.
 */
class FellahOfflineCache(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("fellah_offline_cache_v1", Context.MODE_PRIVATE)

    fun savePreferences(payload: CachedPrefsPayload) {
        val obj = JSONObject().apply {
            put("language", payload.language)
            put("darkMode", payload.darkMode)
            put("soundEnabled", payload.soundEnabled)
            put("selectedRegion", payload.selectedRegion)
            put("selectedWarehouse", payload.selectedWarehouse)
            put("appliedCoupon", payload.appliedCoupon ?: JSONObject.NULL)
            put("favoriteIds", JSONArray(payload.favoriteIds.toList()))
            put("userName", payload.userName)
            put("userEmail", payload.userEmail)
            put("userPhone", payload.userPhone)
            put("followedSellers", JSONArray(payload.followedSellers.toList()))
            put("avatarUri", payload.avatarUri ?: JSONObject.NULL)
            put("rememberMe", payload.rememberMe)
            put("productionModeOnly", payload.productionModeOnly)
        }
        prefs.edit().putString("prefs_json", obj.toString()).apply()
    }

    fun loadPreferences(): CachedPrefsPayload? {
        val raw = prefs.getString("prefs_json", null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val favArr = obj.optJSONArray("favoriteIds")
            val favs = buildSet {
                if (favArr != null) {
                    for (i in 0 until favArr.length()) add(favArr.getString(i))
                }
            }
            val followArr = obj.optJSONArray("followedSellers")
            val follows = buildSet {
                if (followArr != null) {
                    for (i in 0 until followArr.length()) add(followArr.getString(i))
                }
            }
            CachedPrefsPayload(
                language = obj.optString("language", "العربية"),
                darkMode = obj.optBoolean("darkMode", false),
                soundEnabled = obj.optBoolean("soundEnabled", true),
                selectedRegion = obj.optString("selectedRegion", "الرباط - سلا - القنيطرة"),
                selectedWarehouse = obj.optString("selectedWarehouse", "مخزن برشيد المركزي"),
                appliedCoupon = if (obj.isNull("appliedCoupon")) null else obj.optString("appliedCoupon"),
                favoriteIds = favs,
                userName = obj.optString("userName", "أحمد العلوي"),
                userEmail = obj.optString("userEmail", "ahmed.alaoui@fellahmarket.ma"),
                userPhone = obj.optString("userPhone", "+212 6 12 34 56 78"),
                followedSellers = follows,
                avatarUri = if (obj.isNull("avatarUri")) null else obj.optString("avatarUri"),
                rememberMe = obj.optBoolean("rememberMe", true),
                productionModeOnly = obj.optBoolean("productionModeOnly", false),
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveWeather(snapshot: CachedWeatherSnapshot) {
        val daysArr = JSONArray()
        snapshot.days.forEach { d ->
            daysArr.put(
                JSONObject().apply {
                    put("dayLabel", d.dayLabel)
                    put("conditionAr", d.conditionAr)
                    put("highTemp", d.highTemp)
                    put("lowTemp", d.lowTemp)
                    put("rainChance", d.rainChance)
                }
            )
        }
        val alertsArr = JSONArray(snapshot.alertsJson)
        val obj = JSONObject().apply {
            put("region", snapshot.region)
            put("temperatureC", snapshot.temperatureC)
            put("humidityPct", snapshot.humidityPct)
            put("windKmh", snapshot.windKmh)
            put("rainChancePct", snapshot.rainChancePct)
            put("conditionAr", snapshot.conditionAr)
            put("advisoryAr", snapshot.advisoryAr)
            put("alerts", alertsArr)
            put("updatedLabel", snapshot.updatedLabel)
            put("days", daysArr)
        }
        prefs.edit().putString("weather_${snapshot.region}", obj.toString()).apply()
    }

    fun loadWeather(region: String): CachedWeatherSnapshot? {
        val raw = prefs.getString("weather_$region", null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val daysArr = obj.optJSONArray("days") ?: JSONArray()
            val days = buildList {
                for (i in 0 until daysArr.length()) {
                    val d = daysArr.getJSONObject(i)
                    add(
                        CachedWeatherDay(
                            dayLabel = d.optString("dayLabel"),
                            conditionAr = d.optString("conditionAr"),
                            highTemp = d.optInt("highTemp"),
                            lowTemp = d.optInt("lowTemp"),
                            rainChance = d.optInt("rainChance"),
                        )
                    )
                }
            }
            val alertsArr = obj.optJSONArray("alerts") ?: JSONArray()
            val alerts = buildList {
                for (i in 0 until alertsArr.length()) add(alertsArr.getString(i))
            }
            CachedWeatherSnapshot(
                region = obj.optString("region", region),
                temperatureC = obj.optDouble("temperatureC", 24.0),
                humidityPct = obj.optInt("humidityPct", 55),
                windKmh = obj.optDouble("windKmh", 12.0),
                rainChancePct = obj.optInt("rainChancePct", 10),
                conditionAr = obj.optString("conditionAr", "معتدل"),
                advisoryAr = obj.optString("advisoryAr", ""),
                alertsJson = alerts,
                updatedLabel = obj.optString("updatedLabel", "محفوظ محلياً"),
                days = days,
                isLive = false,
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveCartQuantities(cartMap: Map<String, Int>) {
        val obj = JSONObject()
        cartMap.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("cart_map", obj.toString()).apply()
    }

    fun loadCartQuantities(): Map<String, Int>? {
        val raw = prefs.getString("cart_map", null) ?: return null
        return try {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key -> put(key, obj.optInt(key, 1)) }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun saveCropDraft(draft: com.example.model.PendingCropDraft) {
        val imgs = JSONArray(draft.imageUris)
        val obj = JSONObject().apply {
            put("name", draft.name)
            put("categoryId", draft.categoryId)
            put("priceMad", draft.priceMad)
            put("wholesalePriceMad", draft.wholesalePriceMad ?: JSONObject.NULL)
            put("quantityKg", draft.quantityKg)
            put("unitAr", draft.unitAr)
            put("minOrderQty", draft.minOrderQty)
            put("qualityGrade", draft.qualityGrade)
            put("harvestDate", draft.harvestDate)
            put("deliveryOption", draft.deliveryOption)
            put("region", draft.region)
            put("hasOnssa", draft.hasOnssa)
            put("onssaCertNumber", draft.onssaCertNumber)
            put("onssaCertUri", draft.onssaCertUri ?: JSONObject.NULL)
            put("descriptionAr", draft.descriptionAr)
            put("imageUri", draft.imageUri ?: JSONObject.NULL)
            put("imageUris", imgs)
        }
        prefs.edit().putString("crop_draft_json", obj.toString()).apply()
    }

    fun loadCropDraft(): com.example.model.PendingCropDraft? {
        val raw = prefs.getString("crop_draft_json", null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val imgsArr = obj.optJSONArray("imageUris")
            val imgs = buildList {
                if (imgsArr != null) {
                    for (i in 0 until imgsArr.length()) {
                        val s = imgsArr.optString(i)
                        if (s.isNotBlank()) add(s)
                    }
                }
            }
            com.example.model.PendingCropDraft(
                name = obj.optString("name", ""),
                categoryId = obj.optString("categoryId", "produce"),
                priceMad = obj.optDouble("priceMad", 0.0),
                wholesalePriceMad = if (obj.isNull("wholesalePriceMad")) null else obj.optDouble("wholesalePriceMad"),
                quantityKg = obj.optInt("quantityKg", 0),
                unitAr = obj.optString("unitAr", "كغ"),
                minOrderQty = obj.optInt("minOrderQty", 1).coerceAtLeast(1),
                qualityGrade = obj.optString("qualityGrade", "ممتاز (Calibre A)"),
                harvestDate = obj.optString("harvestDate", "اليوم"),
                deliveryOption = obj.optString("deliveryOption", "متوفر الشحن"),
                region = obj.optString("region", "جهة سوس ماسة - تارودانت"),
                hasOnssa = obj.optBoolean("hasOnssa", false),
                onssaCertNumber = obj.optString("onssaCertNumber", ""),
                onssaCertUri = if (obj.isNull("onssaCertUri")) null else obj.optString("onssaCertUri"),
                descriptionAr = obj.optString("descriptionAr", ""),
                imageUri = if (obj.isNull("imageUri")) null else obj.optString("imageUri"),
                imageUris = imgs,
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearCropDraft() {
        prefs.edit().remove("crop_draft_json").apply()
    }

    fun loadOutbox(): List<QueuedOfflineAction> {
        val raw = prefs.getString("offline_outbox_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val type = o.optString("type")
                    val payload = o.optString("payloadJson")
                    if (id.isNotBlank() && type.isNotBlank()) {
                        add(
                            QueuedOfflineAction(
                                id = id,
                                type = type,
                                payloadJson = payload,
                                createdAtLabel = o.optString("createdAtLabel", "محفوظ محلياً"),
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveOutbox(actions: List<QueuedOfflineAction>) {
        val arr = JSONArray()
        actions.forEach { action ->
            arr.put(
                JSONObject().apply {
                    put("id", action.id)
                    put("type", action.type)
                    put("payloadJson", action.payloadJson)
                    put("createdAtLabel", action.createdAtLabel)
                }
            )
        }
        prefs.edit().putString("offline_outbox_json", arr.toString()).apply()
    }

    fun enqueueOutbox(action: QueuedOfflineAction, dedupKeyPrefix: String? = null): List<QueuedOfflineAction> {
        val current = loadOutbox().let { list ->
            if (dedupKeyPrefix != null) list.filterNot { it.id.startsWith(dedupKeyPrefix) } else list
        }
        val next = (current + action).takeLast(50)
        saveOutbox(next)
        return next
    }

    fun removeOutboxItem(actionId: String): List<QueuedOfflineAction> {
        val next = loadOutbox().filterNot { it.id == actionId }
        saveOutbox(next)
        return next
    }
}

fun isCurrentlyOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

fun observeNetworkAvailability(context: Context): Flow<Boolean> = callbackFlow {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    if (cm == null) {
        trySend(true)
        close()
        return@callbackFlow
    }
    trySend(isCurrentlyOnline(context))

    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            trySend(true)
        }

        override fun onLost(network: Network) {
            trySend(isCurrentlyOnline(context))
        }
    }
    val req = NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .build()
    cm.registerNetworkCallback(req, callback)
    awaitClose {
        try {
            cm.unregisterNetworkCallback(callback)
        } catch (_: Exception) {
        }
    }
}.distinctUntilChanged()
