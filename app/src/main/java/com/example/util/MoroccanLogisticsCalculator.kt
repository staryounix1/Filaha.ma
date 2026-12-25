package com.example.util

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class MoroccanHubCoord(
    val nameAr: String,
    val keywords: List<String>,
    val lat: Double,
    val lng: Double,
)

data class FreightEstimate(
    val originLat: Double,
    val originLng: Double,
    val destLat: Double,
    val destLng: Double,
    val distanceKm: Int,
    val etaLabelAr: String,
    val suggestedFeeMad: Double,
    val breakdownAr: String,
)

object MoroccanLogisticsCalculator {

    private val hubs = listOf(
        MoroccanHubCoord("سوس ماسة (تارودانت/أكادير)", listOf("سوس", "تارودانت", "أولاد تايمة", "أكادير", "اشتوكة", "إنزكان"), 30.3970, -9.2111),
        MoroccanHubCoord("الدار البيضاء - سطات", listOf("الدار البيضاء", "كازا", "برشيد", "سطات", "مولاي رشيد", "الجديدة"), 33.5731, -7.5898),
        MoroccanHubCoord("الرباط - سلا - القنيطرة", listOf("الرباط", "سلا", "القنيطرة", "الغرب", "تمارة"), 34.0209, -6.8416),
        MoroccanHubCoord("مراكش - آسفي", listOf("مراكش", "آسفي", "قلعة السراغنة", "المسيرة", "الحوز"), 31.6295, -7.9811),
        MoroccanHubCoord("فاس - مكناس", listOf("فاس", "مكناس", "سايس", "إفران", "تازة", "بنسودة"), 33.8935, -5.5473),
        MoroccanHubCoord("طنجة - تطوان - الحسيمة", listOf("طنجة", "تطوان", "الحسيمة", "العرائش", "وزان", "الشمال"), 35.7595, -5.8340),
        MoroccanHubCoord("الجهة الشرقية (بركان/وجدة)", listOf("وجدة", "بركان", "الناظور", "الشرق", "الشرقية"), 34.6814, -1.9086),
        MoroccanHubCoord("بني ملال - خنيفرة", listOf("بني ملال", "خنيفرة", "تادلة", "الفقيه بن صالح"), 32.3373, -6.3498),
        MoroccanHubCoord("درعة - تافيلالت", listOf("ميدلت", "الرشيدية", "ورزازات", "زاكورة", "درعة"), 31.9314, -4.4266),
    )

    fun resolveCoordinates(locationText: String, fallbackIndex: Int = 0): MoroccanHubCoord {
        val normalized = locationText.trim()
        hubs.firstOrNull { hub ->
            hub.keywords.any { kw -> normalized.contains(kw, ignoreCase = true) }
        }?.let { return it }
        return hubs[fallbackIndex.coerceIn(0, hubs.lastIndex)]
    }

    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun estimateMoroccanFreight(
        originText: String,
        destText: String,
        weightKg: Int,
        requiresCooling: Boolean = true,
    ): FreightEstimate {
        val origin = resolveCoordinates(originText, fallbackIndex = 0)
        val dest = resolveCoordinates(destText, fallbackIndex = 1)
        val straightKm = haversineKm(origin.lat, origin.lng, dest.lat, dest.lng)
        // Intra-city fallback minimum 28 km, otherwise highway factor x1.18
        val roadKm = if (straightKm < 5.0) 28 else (straightKm * 1.18).roundToInt().coerceAtLeast(35)

        val safeWeightKg = weightKg.coerceAtLeast(100)
        val baseFixed = 120.0
        val distanceRate = roadKm * 3.10
        val weightRate = (safeWeightKg / 100.0) * 18.0
        val coolingMultiplier = if (requiresCooling) 1.18 else 1.0

        val rawFee = (baseFixed + distanceRate + weightRate) * coolingMultiplier
        // Round to nearest 10 MAD with floor of 180 MAD
        val roundedFee = ((rawFee / 10.0).roundToInt() * 10).coerceAtLeast(180).toDouble()

        val hoursDecimal = roadKm / 68.0
        val totalMinutes = (hoursDecimal * 60).roundToInt().coerceAtLeast(35)
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        val etaLabel = if (h > 0) "$h س $m د" else "$m د"

        val breakdown = "المسافة المقدرة ~$roadKm كم • الحمولة $safeWeightKg كغ${if (requiresCooling) " • شحن مبرد (+18%)" else ""}"

        return FreightEstimate(
            originLat = origin.lat,
            originLng = origin.lng,
            destLat = dest.lat,
            destLng = dest.lng,
            distanceKm = roadKm,
            etaLabelAr = etaLabel,
            suggestedFeeMad = roundedFee,
            breakdownAr = breakdown,
        )
    }
}
