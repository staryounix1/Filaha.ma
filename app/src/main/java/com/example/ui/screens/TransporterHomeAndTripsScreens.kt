package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.TransporterJob
import com.example.model.TransporterTripStatus
import com.example.model.VehicleProfile
import com.example.state.formatMad
import com.example.ui.components.OpenStreetMapLiveView
import com.example.ui.components.TransporterSubTopBar
import com.example.ui.theme.*
import com.example.util.getLastKnownCoarseCoordinates

/**
 * 1. طلبات النقل (الرئيسية) — html__26
 */
@Composable
fun TransporterRequestsScreen(
    jobs: List<TransporterJob>,
    vehicleProfile: VehicleProfile,
    todayTripsCount: Int,
    todayEarningsMad: Double,
    onOpenTaskDetails: (TransporterJob) -> Unit,
    onAcceptTask: (String) -> Unit,
    onPostReturnTrip: (origin: String, destination: String, feeMad: Double, cargoHint: String) -> Unit = { _, _, _, _ -> },
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.red < 0.2f

    var selectedQuickChip by remember { mutableStateOf("الكل") }
    var filterRegion by remember { mutableStateOf("كل الجهات") }
    var filterCargo by remember { mutableStateOf("الكل") }
    var minFeeText by remember { mutableStateOf("") }
    var showFilterModal by remember { mutableStateOf(false) }
    var showPostReturnDialog by remember { mutableStateOf(false) }
    var returnOrigin by remember { mutableStateOf("الدار البيضاء") }
    var returnDest by remember { mutableStateOf("أكادير / سوس ماسة") }
    var returnFeeInput by remember { mutableStateOf("850") }
    var returnCargoHint by remember { mutableStateOf("شاحنة مبردة فارغة في طريق العودة") }
    var pendingAcceptJob by remember { mutableStateOf<TransporterJob?>(null) }

    val openTasks = remember(jobs) {
        jobs.filter { it.status == TransporterTripStatus.OPEN }
    }

    val filteredTasks = remember(openTasks, selectedQuickChip, filterRegion, filterCargo, minFeeText) {
        val minFee = minFeeText.toDoubleOrNull() ?: 0.0
        openTasks.filter { task ->
            val quickMatch = when (selectedQuickChip) {
                "سوس ماسة" -> task.originTitleAr.contains("سوس") || task.originTitleAr.contains("أولاد") || task.originTitleAr.contains("أكادير")
                "مبردة" -> task.requiresCooling
                "عودة فارغة" -> task.isReturnTrip
                "أجرة +1,000 د.م" -> task.feeMad >= 1000.0
                else -> true
            }
            val regionMatch = when (filterRegion) {
                "كل الجهات" -> true
                "سوس ماسة" -> task.originTitleAr.contains("سوس") || task.originTitleAr.contains("أولاد") || task.originTitleAr.contains("أكادير")
                "الدار البيضاء - سطات" -> task.destinationTitleAr.contains("الدار") || task.originTitleAr.contains("الدار")
                "فاس - مكناس" -> task.originTitleAr.contains("مكناس") || task.originTitleAr.contains("فاس")
                else -> true
            }
            val cargoMatch = when (filterCargo) {
                "نقل مبرد" -> task.requiresCooling
                "نقل عادي" -> !task.requiresCooling
                else -> true
            }
            quickMatch && regionMatch && cargoMatch && task.feeMad >= minFee
        }
    }

    if (showPostReturnDialog) {
        AlertDialog(
            onDismissRequest = { showPostReturnDialog = false },
            containerColor = cs.surfaceContainerLowest,
            title = { Text("نشر رحلة عودة فارغة (Retour à vide)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = returnOrigin,
                        onValueChange = { returnOrigin = it },
                        label = { Text("نقطة الانطلاق") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("return_trip_origin_input"),
                    )
                    OutlinedTextField(
                        value = returnDest,
                        onValueChange = { returnDest = it },
                        label = { Text("وجهة العودة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = returnFeeInput,
                        onValueChange = { returnFeeInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("سعر مخفض (درهم)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = returnCargoHint,
                        onValueChange = { returnCargoHint = it },
                        label = { Text("ملاحظة عن الشاحنة / الحمولة المتاحة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val fee = returnFeeInput.toDoubleOrNull()?.coerceAtLeast(100.0) ?: 850.0
                        onPostReturnTrip(returnOrigin.ifBlank { "الدار البيضاء" }, returnDest.ifBlank { "أكادير" }, fee, returnCargoHint)
                        showPostReturnDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("return_trip_submit_button"),
                ) {
                    Text("نشر الرحلة")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPostReturnDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("إلغاء")
                }
            },
        )
    }

    if (showFilterModal) {
        AlertDialog(
            onDismissRequest = { showFilterModal = false },
            containerColor = cs.surfaceContainerLowest,
            title = {
                Text(
                    text = "فلترة طلبات النقل",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("الجهة", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("كل الجهات", "سوس ماسة", "الدار البيضاء - سطات", "فاس - مكناس").forEach { reg ->
                            val sel = filterRegion == reg
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { filterRegion = reg },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) (if (isDark) cs.primaryContainer else PrimarySoft) else cs.surfaceContainerLow,
                                border = if (sel) BorderStroke(1.dp, cs.primary) else null,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(reg, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                                    if (sel) Icon(Icons.Rounded.Check, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Text("نوع الحمولة", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("الكل", "نقل مبرد", "نقل عادي").forEach { cargo ->
                            val sel = filterCargo == cargo
                            FilterChip(
                                selected = sel,
                                onClick = { filterCargo = cargo },
                                label = { Text(cargo, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = minFeeText,
                        onValueChange = { minFeeText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("أقل أجرة (درهم)") },
                        placeholder = { Text("1000") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showFilterModal = false },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("apply_transport_filter_button"),
                ) {
                    Text("تطبيق الفلتر")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        filterRegion = "كل الجهات"
                        filterCargo = "الكل"
                        minFeeText = ""
                        showFilterModal = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("إعادة ضبط")
                }
            },
        )
    }

    pendingAcceptJob?.let { job ->
        AlertDialog(
            onDismissRequest = { pendingAcceptJob = null },
            containerColor = cs.surfaceContainerLowest,
            title = {
                Text(
                    text = "تأكيد قبول المهمة ${job.id}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(
                    text = "سيتم حجز المهمة باسمك وإشعار ${job.farmerNameAr} و${job.traderNameAr} فوراً. يرجى الالتزام بموعد التحميل ${job.pickupScheduleLabel}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = job.id
                        pendingAcceptJob = null
                        onAcceptTask(id)
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_accept_task_modal_button"),
                ) {
                    Text("تأكيد القبول")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingAcceptJob = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("إلغاء")
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("transporter_requests_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Today's KPIs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "مؤشرات اليوم",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                    )
                    Text(
                        text = "${vehicleProfile.vehicleType} • ${vehicleProfile.maxCapacity}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TransporterKpiBox(
                        label = "رحلات اليوم",
                        value = "$todayTripsCount رحلات",
                        valueColor = cs.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    TransporterKpiBox(
                        label = "أرباح اليوم",
                        value = "${todayEarningsMad.toInt()} د.م",
                        valueColor = cs.primary,
                        modifier = Modifier.weight(1f),
                    )
                    TransporterKpiBox(
                        label = "التقييم",
                        value = "4.9 ★",
                        valueColor = SecondaryAmber,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Quick Filters Header & Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "مهام النقل المفتوحة (${filteredTasks.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                    )
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showFilterModal = true }
                            .testTag("open_transport_filter_button"),
                        shape = RoundedCornerShape(999.dp),
                        color = cs.surfaceContainerLowest,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp), tint = cs.onSurface)
                            Text("فلترة متقدمة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showPostReturnDialog = true },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("open_post_return_trip_button"),
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("نشر عودة فارغة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    listOf("الكل", "عودة فارغة", "سوس ماسة", "مبردة", "أجرة +1,000 د.م").forEach { chip ->
                        val selected = selectedQuickChip == chip
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedQuickChip = chip },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) cs.primary else cs.surfaceContainerLowest,
                            border = if (selected) null else BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = chip,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filteredTasks.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(34.dp))
                        Text("لا توجد مهام تطابق الفلتر الحالي", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        TextButton(
                            onClick = {
                                selectedQuickChip = "الكل"
                                filterRegion = "كل الجهات"
                                filterCargo = "الكل"
                                minFeeText = ""
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("عرض كل المهام")
                        }
                    }
                }
            }
        } else {
            items(filteredTasks, key = { it.id }) { task ->
                OpenTransportTaskCard(
                    task = task,
                    isDark = isDark,
                    onDetailsClick = { onOpenTaskDetails(task) },
                    onAcceptClick = { pendingAcceptJob = task },
                )
            }
        }
    }
}

@Composable
private fun TransporterKpiBox(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OpenTransportTaskCard(
    task: TransporterJob,
    isDark: Boolean,
    onDetailsClick: () -> Unit,
    onAcceptClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onDetailsClick() },
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = task.id,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurfaceVariant,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (task.isReturnTrip) SecondaryContainerAmber.copy(alpha = 0.25f) else if (isDark) cs.primaryContainer.copy(alpha = 0.55f) else PrimarySoft,
                    ) {
                        Text(
                            text = if (task.isReturnTrip) "عودة فارغة • Retour" else "OPEN",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (task.isReturnTrip) OnWarningSoft else if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (task.requiresCooling) WarningSoft else cs.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (task.requiresCooling) Icons.Rounded.AcUnit else Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = if (task.requiresCooling) OnWarningSoft else cs.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (task.requiresCooling) "تبريد ${task.coolingTempLabel}" else "نقل عادي",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (task.requiresCooling) OnWarningSoft else cs.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${task.originTitleAr} ← ${task.destinationTitleAr}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
                Text(
                    text = task.cargoSummaryAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }

            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "أجرة النقل الصافية",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                    Text(
                        text = "${task.feeMad.toInt()} درهم",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onDetailsClick,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("التفاصيل", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Button(
                        onClick = onAcceptClick,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("accept_task_${task.id}"),
                    ) {
                        Text("قبول المهمة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

/**
 * 2. رحلاتي — html__27
 */
@Composable
fun TransporterTripsScreen(
    jobs: List<TransporterJob>,
    onTrackTrip: (TransporterJob) -> Unit,
    onUpdateStatusTrip: (TransporterJob) -> Unit,
    onStartBookedTrip: (TransporterJob) -> Unit,
    onOpenDetails: (TransporterJob) -> Unit,
    onCallParty: (TransporterJob) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.red < 0.2f

    var selectedStatus by remember { mutableStateOf(TransporterTripStatus.IN_TRANSIT) }

    val statusTabs = remember(jobs) {
        listOf(
            TransporterTripStatus.IN_TRANSIT to "في الطريق (${jobs.count { it.status == TransporterTripStatus.IN_TRANSIT }})",
            TransporterTripStatus.BOOKED to "محجوزة (${jobs.count { it.status == TransporterTripStatus.BOOKED }})",
            TransporterTripStatus.LOADING to "قيد التحميل",
            TransporterTripStatus.COMPLETED to "مكتملة (${jobs.count { it.status == TransporterTripStatus.COMPLETED }})",
            TransporterTripStatus.CANCELLED to "ملغية",
        )
    }

    val filteredTrips = remember(jobs, selectedStatus) {
        jobs.filter { it.status == selectedStatus }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("transporter_trips_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                statusTabs.forEach { (status, label) ->
                    val selected = selectedStatus == status
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { selectedStatus = status }
                            .testTag("trip_tab_${status.name.lowercase()}"),
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) cs.primary else cs.surfaceContainerLowest,
                        border = if (selected) null else BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        if (filteredTrips.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.4f)),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Route, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(34.dp))
                        Text(
                            text = "لا توجد رحلات في حالة «${selectedStatus.labelAr}»",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                        )
                    }
                }
            }
        } else {
            items(filteredTrips, key = { it.id }) { trip ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = trip.id,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurfaceVariant,
                            )
                            val pillBg = when (trip.status) {
                                TransporterTripStatus.BOOKED -> WarningSoft
                                TransporterTripStatus.CANCELLED -> cs.errorContainer
                                else -> if (isDark) cs.primaryContainer.copy(alpha = 0.55f) else PrimarySoft
                            }
                            val pillFg = when (trip.status) {
                                TransporterTripStatus.BOOKED -> OnWarningSoft
                                TransporterTripStatus.CANCELLED -> cs.onErrorContainer
                                else -> if (isDark) cs.onPrimaryContainer else PrimaryHarvest
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = pillBg) {
                                Text(
                                    text = if (trip.status == TransporterTripStatus.BOOKED) trip.pickupScheduleLabel else trip.status.labelAr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = pillFg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${trip.originTitleAr} ← ${trip.destinationTitleAr}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                            )
                            Text(
                                text = "الفلاح: ${trip.farmerNameAr} • التاجر: ${trip.traderNameAr}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceContainerLow,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("أجرة الرحلة", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                    Text(
                                        text = "${trip.feeMad.toInt()} درهم",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = cs.primary,
                                    )
                                }
                                Text(
                                    text = when (trip.status) {
                                        TransporterTripStatus.IN_TRANSIT -> "المتبقي: ${trip.remainingKm} كم"
                                        TransporterTripStatus.COMPLETED -> trip.completedDateLabel.ifBlank { "مكتملة" }
                                        else -> trip.cargoSummaryAr
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            when (trip.status) {
                                TransporterTripStatus.BOOKED -> {
                                    Button(
                                        onClick = { onStartBookedTrip(trip) },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("بدء الرحلة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                    FilledTonalButton(
                                        onClick = { onOpenDetails(trip) },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("التفاصيل", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }

                                TransporterTripStatus.COMPLETED, TransporterTripStatus.CANCELLED -> {
                                    FilledTonalButton(
                                        onClick = { onOpenDetails(trip) },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("عرض التفاصيل", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }

                                else -> {
                                    Button(
                                        onClick = { onTrackTrip(trip) },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("التتبع", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                    FilledTonalButton(
                                        onClick = { onUpdateStatusTrip(trip) },
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("trip_update_status_${trip.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("الحالة", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                    }
                                }
                            }

                            FilledTonalButton(
                                onClick = { onCallParty(trip) },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = "اتصال", tint = cs.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("اتصال", color = cs.primary, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 3. الخريطة والتتبع الحي (OpenStreetMap) — html__28
 */
@Composable
fun TransporterLiveMapScreen(
    trip: TransporterJob,
    isOffline: Boolean,
    isDark: Boolean,
    onSyncLiveGps: (String) -> Unit,
    onBroadcastDeviceCoordinates: (jobId: String, lat: Double, lng: Double) -> Unit = { _, _, _ -> },
    onOpenGoogleMaps: (TransporterJob) -> Unit,
    onOpenWaze: (TransporterJob) -> Unit,
    onCallWarehouse: (TransporterJob) -> Unit,
    onOpenExecution: (TransporterJob) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val coords = getLastKnownCoarseCoordinates(context)
            if (coords != null) {
                onBroadcastDeviceCoordinates(trip.id, coords.first, coords.second)
            } else {
                onSyncLiveGps(trip.id)
            }
        } else {
            onSyncLiveGps(trip.id)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("transporter_live_map_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            OpenStreetMapLiveView(
                originLabel = "الضيعة (${trip.originTitleAr})",
                originLat = trip.originLat,
                originLng = trip.originLng,
                destLabel = "مخزن التاجر (${trip.destinationTitleAr})",
                destLat = trip.destLat,
                destLng = trip.destLng,
                truckLat = trip.currentLat,
                truckLng = trip.currentLng,
                speedKmh = trip.speedKmh,
                isOffline = isOffline,
                isDark = isDark,
                onRecenter = { onSyncLiveGps(trip.id) },
            )
        }

        // Route ETA & Remaining Distance Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(trip.id, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = cs.onSurfaceVariant)
                            Text("الوقت المتوقع للوصول (ETA)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        }
                        Text(
                            text = trip.etaLabelAr,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.primary,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.surfaceContainerLow)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("المسافة المتبقية", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text("${trip.remainingKm} كم", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("حرارة المبرد", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = if (trip.coolerTempAlert) "⚠ ${trip.coolerTempActual} (تحذير!)" else trip.coolerTempActual,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (trip.coolerTempAlert) ErrorRed else cs.primary,
                            )
                        }
                    }
                    if (trip.coolerTempAlert) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ErrorContainerLight,
                            modifier = Modifier.fillMaxWidth().testTag("cooler_temp_alert_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "تنبيه: ارتفعت حرارة المبرد عن النطاق الموصى به (${trip.coolingTempLabel}). يرجى الفحص فوراً لحماية الحمولة.",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OnErrorContainerDark,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Supabase GPS Sharing Status Banner + Real Coarse Location Button
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) cs.primaryContainer.copy(alpha = 0.55f) else PrimarySoft,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSyncLiveGps(trip.id) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Sensors,
                            contentDescription = null,
                            tint = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مشاركة الموقع الحي (Supabase Realtime)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
                            )
                            Text(
                                text = "التاجر والفلاح يتابعان مسارك لحظة بلحظة • اضغط لتحديث الخطوة",
                                style = MaterialTheme.typography.bodySmall,
                                color = (if (isDark) cs.onPrimaryContainer else PrimaryHarvest).copy(alpha = 0.85f),
                            )
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                val coords = getLastKnownCoarseCoordinates(context)
                                if (coords != null) {
                                    onBroadcastDeviceCoordinates(trip.id, coords.first, coords.second)
                                } else {
                                    onSyncLiveGps(trip.id)
                                }
                            } else {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("broadcast_real_gps_button"),
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "بث موقعي الحقيقي (GPS تقريبي)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }

        // External Navigation & Quick Warehouse Call
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onOpenGoogleMaps(trip) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("open_google_maps_button"),
                    ) {
                        Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("فتح Google Maps", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onOpenWaze(trip) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("open_waze_button"),
                    ) {
                        Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("فتح Waze", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }

                FilledTonalButton(
                    onClick = { onCallWarehouse(trip) },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("call_warehouse_button"),
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("اتصال سريع بمخزن التاجر (${trip.traderNameAr})", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }

                OutlinedButton(
                    onClick = { onOpenExecution(trip) },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("تحديث مرحلة تنفيذ الرحلة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

/**
 * 6. تفاصيل طلب النقل وقبول المهمة — html__31
 */
@Composable
fun TransporterTaskDetailsScreen(
    task: TransporterJob,
    onBack: () -> Unit,
    onCallFarmer: (TransporterJob) -> Unit,
    onWhatsAppFarmer: (TransporterJob) -> Unit = {},
    onExportWaybill: (TransporterJob) -> Unit = {},
    onAcceptTask: (String) -> Unit,
    onOpenExecution: (TransporterJob) -> Unit,
) {
    BackHandler { onBack() }
    val cs = MaterialTheme.colorScheme
    val isDark = cs.background.red < 0.2f
    var showAcceptModal by remember { mutableStateOf(false) }

    if (showAcceptModal) {
        AlertDialog(
            onDismissRequest = { showAcceptModal = false },
            containerColor = cs.surfaceContainerLowest,
            title = {
                Text(
                    text = "تأكيد قبول المهمة؟",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(
                    text = "بتأكيدك سيتم ربط المهمة ${task.id} بمركبتك وإبلاغ ${task.farmerNameAr} و${task.traderNameAr} بموعد التحميل.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAcceptModal = false
                        onAcceptTask(task.id)
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("task_details_confirm_accept_button"),
                ) {
                    Text("نعم، أقبل المهمة")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAcceptModal = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("تراجع")
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("transporter_task_details_screen"),
    ) {
        TransporterSubTopBar(
            title = "تفاصيل طلب النقل",
            subtitle = task.id,
            badgeText = task.status.labelAr,
            badgeContainerColor = if (isDark) cs.primaryContainer.copy(alpha = 0.55f) else PrimarySoft,
            badgeContentColor = if (isDark) cs.onPrimaryContainer else PrimaryHarvest,
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Cargo Specs Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("مواصفات الحمولة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (task.requiresCooling) WarningSoft else cs.surfaceContainerLow,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        if (task.requiresCooling) Icons.Rounded.AcUnit else Icons.Rounded.LocalShipping,
                                        contentDescription = null,
                                        tint = if (task.requiresCooling) OnWarningSoft else cs.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = if (task.requiresCooling) "تبريد ${task.coolingTempLabel} مطلوب" else "نقل عادي",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (task.requiresCooling) OnWarningSoft else cs.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(cs.surfaceContainerLow)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("المنتج", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                Text(task.productTitleAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("الوزن والكمية", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                Text(task.weightLabelAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            }
                        }
                    }
                }
            }

            // Route Addresses
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("مسار الاستلام والتسليم", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                            Text("${task.distanceKm} كم تقريباً", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                        }

                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isDark) cs.primaryContainer else PrimarySoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Agriculture, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("عنوان الاستلام (الفلاح)", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                Text(task.farmerNameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                                Text(task.originAddressAr, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }

                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))

                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(WarningSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Warehouse, contentDescription = null, tint = OnWarningSoft, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("عنوان التسليم (التاجر)", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                Text(task.traderNameAr, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                                Text(task.destinationAddressAr, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Net Fee & Primary Actions Hero Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = cs.primaryContainer,
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "أجرة النقل الصافية",
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.onPrimaryContainer,
                            )
                            Text(
                                text = "${task.feeMad.toInt()} درهم",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { onCallFarmer(task) },
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cs.surfaceContainerLow,
                                    contentColor = PrimaryHarvest,
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("call_farmer_task_button"),
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("اتصال بالفلاح", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }

                            if (task.status == TransporterTripStatus.OPEN) {
                                Button(
                                    onClick = { showAcceptModal = true },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = androidx.compose.ui.graphics.Color.White,
                                        contentColor = PrimaryHarvest,
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("task_details_accept_button"),
                                ) {
                                    Text("قبول المهمة", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }
                            } else {
                                Button(
                                    onClick = { onOpenExecution(task) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = androidx.compose.ui.graphics.Color.White,
                                        contentColor = PrimaryHarvest,
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    Text("متابعة التنفيذ", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onWhatsAppFarmer(task) },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, cs.onPrimaryContainer.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("task_whatsapp_farmer_button"),
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("واتساب الفلاح", color = cs.onPrimaryContainer, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            OutlinedButton(
                                onClick = { onExportWaybill(task) },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, cs.onPrimaryContainer.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("task_export_waybill_button"),
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("وصل الشحن PDF", color = cs.onPrimaryContainer, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }
    }
}
