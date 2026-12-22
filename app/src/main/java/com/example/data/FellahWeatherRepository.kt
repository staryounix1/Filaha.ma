package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.pow
import kotlin.math.sqrt

data class RegionCoord(
    val nameAr: String,
    val lat: Double,
    val lon: Double,
)

object FellahWeatherRepository {

    val moroccanRegions: List<RegionCoord> = listOf(
        RegionCoord("الرباط - سلا - القنيطرة", 34.0209, -6.8416),
        RegionCoord("سوس ماسة - أكادير", 30.4278, -9.5981),
        RegionCoord("مراكش - آسفي", 31.6295, -7.9811),
        RegionCoord("فاس - مكناس", 34.0331, -5.0003),
        RegionCoord("الدار البيضاء - سطات", 33.5731, -7.5898),
        RegionCoord("الجهة الشرقية - وجدة", 34.6814, -1.9086),
        RegionCoord("طنجة - تطوان - الحسيمة", 35.7595, -5.8340),
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    @SuppressLint("MissingPermission")
    fun detectNearestRegion(context: Context): String? {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
            val providers = listOf(
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER,
                LocationManager.GPS_PROVIDER,
            )
            var bestLoc: Location? = null
            for (p in providers) {
                val loc = try { lm.getLastKnownLocation(p) } catch (_: Exception) { null }
                if (loc != null && (bestLoc == null || loc.accuracy < bestLoc.accuracy)) {
                    bestLoc = loc
                }
            }
            val loc = bestLoc ?: return null
            moroccanRegions.minByOrNull { r ->
                sqrt((r.lat - loc.latitude).pow(2) + (r.lon - loc.longitude).pow(2))
            }?.nameAr
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchLiveWeather(regionName: String, cache: FellahOfflineCache): CachedWeatherSnapshot =
        withContext(Dispatchers.IO) {
            val coord = moroccanRegions.firstOrNull { regionName.contains(it.nameAr.take(6)) || it.nameAr == regionName }
                ?: moroccanRegions.first()
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${coord.lat}&longitude=${coord.lon}" +
                "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&forecast_days=6&timezone=auto"
            try {
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                    val body = resp.body?.string() ?: throw IllegalStateException("Empty body")
                    val root = JSONObject(body)
                    val cur = root.getJSONObject("current")
                    val temp = cur.optDouble("temperature_2m", 24.0)
                    val humidity = cur.optInt("relative_humidity_2m", 55)
                    val wind = cur.optDouble("wind_speed_10m", 12.0)
                    val wmoCode = cur.optInt("weather_code", 0)

                    val daily = root.getJSONObject("daily")
                    val dates = daily.getJSONArray("time")
                    val codes = daily.getJSONArray("weather_code")
                    val maxs = daily.getJSONArray("temperature_2m_max")
                    val mins = daily.getJSONArray("temperature_2m_min")
                    val rains = daily.getJSONArray("precipitation_probability_max")

                    val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val arabicDayFmt = SimpleDateFormat("EEEE", Locale("ar"))

                    val days = buildList {
                        for (i in 0 until dates.length()) {
                            val rawDate = dates.optString(i)
                            val label = if (i == 0) "اليوم" else try {
                                val parsed = dayFmt.parse(rawDate)
                                if (parsed != null) arabicDayFmt.format(parsed) else rawDate
                            } catch (_: Exception) {
                                rawDate
                            }
                            add(
                                CachedWeatherDay(
                                    dayLabel = label,
                                    conditionAr = wmoToArabic(codes.optInt(i)),
                                    highTemp = maxs.optDouble(i).toInt(),
                                    lowTemp = mins.optDouble(i).toInt(),
                                    rainChance = rains.optInt(i),
                                )
                            )
                        }
                    }

                    val todayRain = days.firstOrNull()?.rainChance ?: 5
                    val alerts = buildAgriculturalAlerts(temp, humidity, wind, todayRain, days)
                    val advisory = buildIrrigationAdvisory(temp, humidity, wind, todayRain)
                    val timeNow = SimpleDateFormat("HH:mm", Locale.US).format(Date())

                    val snapshot = CachedWeatherSnapshot(
                        region = coord.nameAr,
                        temperatureC = temp,
                        humidityPct = humidity,
                        windKmh = wind,
                        rainChancePct = todayRain,
                        conditionAr = wmoToArabic(wmoCode),
                        advisoryAr = advisory,
                        alertsJson = alerts,
                        updatedLabel = "تحديث مباشر • $timeNow",
                        days = days,
                        isLive = true,
                    )
                    cache.saveWeather(snapshot)
                    snapshot
                }
            } catch (_: Exception) {
                cache.loadWeather(coord.nameAr) ?: CachedWeatherSnapshot(
                    region = coord.nameAr,
                    temperatureC = 24.0,
                    humidityPct = 58,
                    windKmh = 14.0,
                    rainChancePct = 10,
                    conditionAr = "مشمس إلى غائم جزئياً",
                    advisoryAr = "يُنصح بالري الصباحي المبكر لتقليل التبخر والحفاظ على رطوبة التربة.",
                    alertsJson = listOf("تعذر الاتصال بخدمة الطقس — يتم عرض بيانات محفوظة مؤقتاً."),
                    updatedLabel = "بيانات محلية احتياطية",
                    days = FellahSampleData.weatherForecast.map {
                        CachedWeatherDay(it.dayAr, it.conditionAr, it.highTemp, it.lowTemp, it.rainChance)
                    },
                    isLive = false,
                )
            }
        }

    private fun wmoToArabic(code: Int): String = when (code) {
        0 -> "سماء صافية"
        1, 2 -> "غائم جزئياً"
        3 -> "غائم"
        45, 48 -> "ضباب صباحي"
        51, 53, 55, 56, 57 -> "رذاذ خفيف"
        61, 63, 65, 66, 67 -> "أمطار"
        71, 73, 75, 77 -> "تساقطات ثلجية"
        80, 81, 82 -> "زخات مطرية"
        95, 96, 99 -> "عاصفة رعدية"
        else -> "طقس معتدل"
    }

    private fun buildIrrigationAdvisory(temp: Double, humidity: Int, wind: Double, rainChance: Int): String = when {
        rainChance >= 60 -> "احتمال مرتفع للأمطار ($rainChance%). يُنصح بتعليق الري التكميلي اليوم وتأجيل الرش الوقائي إلى ما بعد توقف المطر."
        temp >= 33 -> "ارتفاع ملحوظ في الحرارة (${temp.toInt()}°). يُفضل الري بالتنقيط بعد غروب الشمس أو فجراً وتغطية التربة لتقليل التبخر."
        wind >= 28 -> "رياح قوية (${wind.toInt()} كم/س). تجنب رش المبيدات الورقية لتفادي تطايرها وضمان سلامة المحاصيل المجاورة."
        humidity >= 80 -> "رطوبة مرتفعة ($humidity%). راقب محاصيل الطماطم والبطاطس تحسباً للفطريات ووفّر تهوية جيدة للبيوت المغطاة."
        else -> "ظروف مثالية للعمل الحقلي والرش الصباحي. حافظ على وتيرة ري منتظمة صباحاً قبل الساعة 8:00."
    }

    private fun buildAgriculturalAlerts(
        temp: Double,
        humidity: Int,
        wind: Double,
        todayRain: Int,
        days: List<CachedWeatherDay>,
    ): List<String> = buildList {
        val rainyDay = days.firstOrNull { it.rainChance >= 55 }
        if (rainyDay != null) {
            add("تنبيه مطر: فرصة هطول أمطار (${rainyDay.rainChance}%) يوم ${rainyDay.dayLabel} — أجّل عمليات الحصاد المكشوف.")
        }
        if (temp >= 32) {
            add("تنبيه إجهاد حراري: الحرارة مرتفعة (${temp.toInt()}°)، زد عدد دفعات الري القصيرة للحضار.")
        }
        if (wind >= 25) {
            add("تنبيه رياح: سرعة الرياح ${wind.toInt()} كم/س — ثبّت أغطية البيوت البلاستيكية.")
        }
        if (humidity >= 78) {
            add("وقاية فطرية: الرطوبة ($humidity%) ترفع خطر البياض الزغبي والندوة.")
        }
        if (isEmpty() && todayRain < 30) {
            add("الحالة الزراعية مستقرة خلال 24 ساعة القادمة ومناسبة للجني والشحن.")
        }
    }
}
