package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.CachedWeatherDay
import com.example.data.CachedWeatherSnapshot
import com.example.data.FellahSampleData
import com.example.data.FellahWeatherRepository
import com.example.model.AgronomyCropType
import com.example.ui.components.FellahSubHeader
import com.example.ui.i18n.LocalFellahStrings
import com.example.ui.theme.*
import kotlin.math.roundToInt

/**
 * Screen _2: Live Weather & Agricultural Advisory Dashboard powered by Open-Meteo API + offline cache + coarse location auto-detection.
 */
@Composable
fun WeatherScreen(
    selectedRegion: String,
    liveWeather: CachedWeatherSnapshot?,
    isLoading: Boolean,
    onRegionSelected: (String) -> Unit,
    onRefreshWeather: () -> Unit,
    onShowMessage: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val s = LocalFellahStrings.current
    var showRegionMenu by remember { mutableStateOf(false) }
    var selectedCrop by remember { mutableStateOf(AgronomyCropType.TOMATO) }
    var areaHaInput by remember { mutableStateOf("2") }

    LaunchedEffect(Unit) {
        if (liveWeather == null) onRefreshWeather()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val detected = FellahWeatherRepository.detectNearestRegion(context)
            if (detected != null) {
                onRegionSelected(detected)
                onShowMessage("تم تحديد جهتك تلقائياً: $detected")
            } else {
                onShowMessage("تعذر قراءة آخر موقع معروف — يمكنك اختيار الجهة يدوياً")
            }
        } else {
            onShowMessage("لم يتم منح إذن الموقع — اختر جهتك يدوياً")
        }
    }

    val tempText = liveWeather?.temperatureC?.roundToInt()?.toString() ?: "24"
    val conditionText = liveWeather?.conditionAr ?: "طقس معتدل ومناسب للعمل الحقلي"
    val humidityText = "${liveWeather?.humidityPct ?: 58}%"
    val windText = "${liveWeather?.windKmh?.roundToInt() ?: 14} كم/س"
    val rainText = "${liveWeather?.rainChancePct ?: 5}%"
    val updatedText = liveWeather?.updatedLabel ?: s.weatherLoading
    val advisoryText = liveWeather?.advisoryAr?.ifBlank { null }
        ?: "يُنصح بالري الصباحي المبكر لتقليل التبخر والحفاظ على رطوبة التربة."
    val alertsList = liveWeather?.alertsJson?.takeIf { it.isNotEmpty() }
        ?: listOf("الحالة الزراعية مستقرة خلال 24 ساعة القادمة.")
    val forecastDays: List<CachedWeatherDay> = liveWeather?.days?.takeIf { it.isNotEmpty() }
        ?: FellahSampleData.weatherForecast.map {
            CachedWeatherDay(it.dayAr, it.conditionAr, it.highTemp, it.lowTemp, it.rainChance)
        }

    val cs = MaterialTheme.colorScheme

    Scaffold(
        containerColor = cs.background,
        topBar = {
            FellahSubHeader(
                title = s.weatherTitle,
                onBack = onBack,
                actionIcon = Icons.Rounded.Refresh,
                actionDescription = s.weatherRefresh,
                onAction = onRefreshWeather,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("weather_screen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showRegionMenu = true },
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surfaceContainerLowest,
                            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = cs.primary)
                                    Column {
                                        Text(
                                            selectedRegion,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurface,
                                        )
                                        Text(
                                            updatedText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (liveWeather?.isLive == true) PrimarySoft else WarningSoft,
                                ) {
                                    Text(
                                        text = if (liveWeather?.isLive == true) s.weatherLiveBadge else s.weatherCachedBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (liveWeather?.isLive == true) PrimaryHarvest else OnWarningSoft,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = cs.primary)
                            }
                        }
                        DropdownMenu(expanded = showRegionMenu, onDismissRequest = { showRegionMenu = false }) {
                            FellahWeatherRepository.moroccanRegions.forEach { region ->
                                DropdownMenuItem(
                                    text = { Text(region.nameAr) },
                                    onClick = {
                                        onRegionSelected(region.nameAr)
                                        showRegionMenu = false
                                    },
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, cs.primary),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.weatherAutoDetect, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.primary, maxLines = 1)
                        }
                        Button(
                            onClick = onRefreshWeather,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FarmGreenPrimary, contentColor = SurfaceLowest),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = SurfaceLowest,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.weatherRefresh, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.verticalGradient(listOf(FarmGreenPrimary, FarmGreenDeep)))
                        .padding(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(selectedRegion, style = MaterialTheme.typography.labelMedium, color = SurfaceLowest.copy(alpha = 0.88f))
                                Text("$tempText°", fontSize = 54.sp, fontWeight = FontWeight.ExtraBold, color = SurfaceLowest)
                                Text(conditionText, style = MaterialTheme.typography.titleSmall, color = FarmGreenFixed)
                            }
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(HarvestGold.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if ((liveWeather?.rainChancePct ?: 0) >= 55) Icons.Rounded.Thunderstorm else Icons.Rounded.WbSunny,
                                    contentDescription = null,
                                    tint = HarvestGold,
                                    modifier = Modifier.size(46.dp),
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            WeatherMiniMetric(s.weatherHumidity, humidityText)
                            WeatherMiniMetric(s.weatherWind, windText)
                            WeatherMiniMetric(s.weatherRain, rainText)
                            WeatherMiniMetric(s.weatherUv, if ((liveWeather?.temperatureC ?: 24.0) >= 30) "مرتفع" else "متوسط")
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WarningSoft.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, HarvestGold.copy(alpha = 0.4f)),
                ) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = OnWarningSoft)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                s.weatherAdviceTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = OnWarningSoft,
                            )
                            Text(
                                advisoryText,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimarySheet,
                            )
                        }
                    }
                }
            }

            // Interactive Irrigation, Fertilizer & Disease Risk Estimator
            item {
                val areaHa = areaHaInput.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 1.0
                val temp = liveWeather?.temperatureC ?: 24.0
                val humidity = liveWeather?.humidityPct ?: 58
                val heatFactor = if (temp >= 30.0) 1.25 else if (temp <= 15.0) 0.8 else 1.0
                val rainDiscount = if ((liveWeather?.rainChancePct ?: 0) >= 50) 0.7 else 1.0
                val weeklyWaterM3 = (selectedCrop.baseWaterM3PerHaWeek * areaHa * heatFactor * rainDiscount).roundToInt()
                val nKg = (selectedCrop.nitrogenKgHa * areaHa).roundToInt()
                val pKg = (selectedCrop.phosphorusKgHa * areaHa).roundToInt()
                val kKg = (selectedCrop.potassiumKgHa * areaHa).roundToInt()
                val diseaseRisk = when {
                    humidity >= 72 && temp in 15.0..27.0 -> "خطر مرتفع للفطريات والبياض (الميلديو) — يُنصح بتهوية البيوت المغطاة والمراقبة الوقائية."
                    temp >= 33.0 -> "خطر إجهاد حراري والعنكبوت الأحمر — قسّم الري لفترات صباحية ومسائية."
                    else -> "خطر الأمراض منخفض حالياً — استمر في برنامج المراقبة الأسبوعي."
                }
                val isHighRisk = humidity >= 72 && temp in 15.0..27.0 || temp >= 33.0

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("agronomy_estimator_card"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Calculate, contentDescription = null, tint = cs.primary)
                            Text(
                                text = "حاسبة الري والتسميد والإنذار الوقائي",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(AgronomyCropType.entries) { crop ->
                                FilterChip(
                                    selected = selectedCrop == crop,
                                    onClick = { selectedCrop = crop },
                                    label = { Text(crop.labelAr) },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("agronomy_crop_${crop.name.lowercase()}"),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = areaHaInput,
                            onValueChange = { areaHaInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("المساحة (هكتار)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("agronomy_area_input"),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = RoundedCornerShape(12.dp), color = PrimarySoft, modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("احتياج الري/أسبوع", style = MaterialTheme.typography.labelSmall, color = PrimaryHarvest)
                                    Text("$weeklyWaterM3 م³", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = PrimaryHarvest)
                                }
                            }
                            Surface(shape = RoundedCornerShape(12.dp), color = SecondaryContainerAmber.copy(alpha = 0.25f), modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("تركيبة NPK", style = MaterialTheme.typography.labelSmall, color = OnSurfaceCharcoal)
                                    Text(selectedCrop.npkRatio, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = OnSurfaceCharcoal)
                                }
                            }
                        }
                        Text(
                            text = "التسميد الموسمي التقديري لـ $areaHa هكتار: N=${nKg} كغ • P=${pKg} كغ • K=${kKg} كغ",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurfaceVariant,
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isHighRisk) ErrorContainerLight else PrimarySoft,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    if (isHighRisk) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isHighRisk) ErrorRed else FarmGreenPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = diseaseRisk,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isHighRisk) OnErrorContainerDark else PrimaryHarvest,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    s.weatherAlertsTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onBackground,
                )
            }

            items(alertsList) { alert ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.TipsAndUpdates, contentDescription = null, tint = SecondaryAmber, modifier = Modifier.size(20.dp))
                        Text(alert, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                    }
                }
            }

            item {
                Text(
                    s.weatherForecastTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onBackground,
                )
            }

            items(forecastDays) { day ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(day.dayLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            Text(day.conditionAr, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = Color(0xFF0284C7), modifier = Modifier.size(16.dp))
                            Text("${day.rainChance}%", style = MaterialTheme.typography.labelSmall, color = Color(0xFF0284C7))
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Text("${day.highTemp}° / ${day.lowTemp}°", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherMiniMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = SurfaceLowest)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SurfaceLowest.copy(alpha = 0.8f))
    }
}
