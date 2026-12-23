package com.example.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CachedPrefsPayload
import com.example.data.CachedWeatherSnapshot
import com.example.data.FellahOfflineCache
import com.example.data.FellahSampleData
import com.example.data.FellahWeatherRepository
import com.example.data.supabase.SupabaseConfig
import com.example.data.supabase.SupabaseRepository
import com.example.data.supabase.SupabaseResult
import com.example.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class FellahUiState(
    val currentScreen: FellahScreen = FellahScreen.WELCOME,
    val backStack: List<FellahScreen> = emptyList(),
    val userRole: UserRole = UserRole.FARMER,
    val userName: String = "تعاونية سوس الفلاحية",
    val userEmail: String = "",
    val userPhone: String = "+212 6 12 34 56 78",
    val selectedLanguage: String = "العربية",
    val isLoggedIn: Boolean = false,
    val authError: String? = null,
    val authLoading: Boolean = false,
    val products: List<Product> = FellahSampleData.products,
    val favoriteIds: Set<String> = setOf("p_tomato", "p_olive_oil"),
    val selectedCategoryId: String = "all",
    val searchQuery: String = "",
    val selectedProduct: Product = FellahSampleData.products.first(),
    val cartItems: List<CartItem> = FellahSampleData.initialCart,
    val selectedDelivery: DeliveryMethod = DeliveryMethod.STANDARD,
    val orders: List<FellahOrder> = FellahSampleData.initialOrders,
    val selectedOrderFilter: OrderStatus? = null,
    val trackedOrder: FellahOrder = FellahSampleData.initialOrders.first(),
    val chatMessages: List<ChatMessage> = FellahSampleData.initialChat,
    val selectedRegion: String = FellahSampleData.regions.first(),
    val walletBalanceMad: Double = 24850.0,
    val pendingBalanceMad: Double = 5420.0,
    val walletTransactions: List<WalletTransaction> = FellahSampleData.walletTransactions,
    val selectedSalesRange: String = "هذا الشهر",
    val adminAlerts: List<AdminAlert> = FellahSampleData.initialAlerts,
    val contractSigned: Boolean = false,
    val selectedTenderBidId: String? = null,
    val notifications: List<NotificationItem> = FellahSampleData.notifications,
    val showNotificationsDialog: Boolean = false,
    val activeSheet: ActiveSheet = ActiveSheet.None,
    val savedAddresses: List<SavedAddress> = listOf(
        SavedAddress(
            id = "addr_1",
            labelAr = "المنزل — مراكش",
            cityAr = "مراكش",
            districtAr = "حي الرياض",
            streetAr = "زنقة 14، رقم 8",
            phone = "+212 6 12 34 56 78",
            isDefault = true,
        ),
        SavedAddress(
            id = "addr_2",
            labelAr = "الضيعة — تارودانت",
            cityAr = "تارودانت",
            districtAr = "طريق أكادير",
            streetAr = "تعاونية النخيل، القطعة 22",
            phone = "+212 6 61 20 84 19",
            isDefault = false,
        ),
    ),
    val savedCards: List<SavedPaymentCard> = listOf(
        SavedPaymentCard("card_1", "Visa", "4829", "08/28", isPrimary = true),
        SavedPaymentCard("card_2", "Mastercard", "1094", "11/27", isPrimary = false),
    ),
    val notificationPrefs: NotificationPreferences = NotificationPreferences(),
    val appliedCouponCode: String? = null,
    val darkModeEnabled: Boolean = false,
    val notificationSoundEnabled: Boolean = true,
    val followedSellers: Set<String> = emptySet(),
    val avatarUri: String? = null,
    val rememberMe: Boolean = true,
    val availableCoupons: List<CouponInfo> = emptyList(),
    val selectedWarehouseAr: String = "مخزن برشيد المركزي",
    val isOffline: Boolean = false,
    val liveWeather: CachedWeatherSnapshot? = null,
    val weatherLoading: Boolean = false,
    val supabaseConfigured: Boolean = SupabaseConfig.isConfigured,
    val supabaseSyncing: Boolean = false,
    val supabaseStatusText: String = if (SupabaseConfig.isConfigured) "جاهز للمزامنة السحابية" else "بانتظار إعداد مفاتيح Supabase",
    val authUserId: String? = null,
    val cropDraft: PendingCropDraft = PendingCropDraft(),
    val isPublishingCrop: Boolean = false,
    val incomingOrders: List<IncomingOrder> = defaultSampleIncomingOrders(),
    val shipments: List<ShipmentTask> = emptyList(),
    val instantOrderNotifsEnabled: Boolean = true,
    val transporterAvailable: Boolean = true,
    val transporterJobs: List<TransporterJob> = defaultSampleTransporterJobs(),
    val selectedTransporterJobId: String = "#TRN-4092",
    val activeTrackedTripId: String = "#TRP-9041",
    val transporterWalletBalanceMad: Double = 6850.0,
    val transporterPendingBalanceMad: Double = 2200.0,
    val transporterWalletTransactions: List<WalletTransaction> = defaultTransporterTransactions(),
    val vehicleProfile: VehicleProfile = VehicleProfile(),
    val incidentReports: List<FieldIncidentReport> = emptyList(),
    val snackbarMessage: String? = null,
) {
    val cartBadgeCount: Int get() = cartItems.sumOf { it.quantity }
    val selectedCartSubtotal: Double
        get() = cartItems.filter { it.selected }.sumOf { it.product.priceMad * it.quantity }
    val cartDiscount: Double
        get() {
            val base = if (selectedCartSubtotal > 40.0) 6.0 else 0.0
            val code = appliedCouponCode?.uppercase(Locale.US) ?: return base
            val coupon = availableCoupons.firstOrNull { it.code.equals(code, ignoreCase = true) }
            val couponDiscount = when {
                coupon != null && coupon.discountPercent > 0.0 -> selectedCartSubtotal * (coupon.discountPercent / 100.0)
                coupon == null && code == "FELLAH20" -> selectedCartSubtotal * 0.20
                else -> 0.0
            }
            return base + couponDiscount
        }
    val effectiveDeliveryFee: Double
        get() {
            val code = appliedCouponCode?.uppercase(Locale.US) ?: return selectedDelivery.feeMad
            val coupon = availableCoupons.firstOrNull { it.code.equals(code, ignoreCase = true) }
            val isFree = coupon?.freeShipping == true || (coupon == null && code == "FREESHIP")
            return if (isFree) 0.0 else selectedDelivery.feeMad
        }
    val cartTotal: Double
        get() = if (cartItems.none { it.selected }) 0.0 else (selectedCartSubtotal + effectiveDeliveryFee - cartDiscount).coerceAtLeast(0.0)
    val unreadNotifications: Int get() = notifications.count { it.unread }
    val newIncomingOrdersCount: Int get() = incomingOrders.count { it.stage == FarmerOrderStage.NEW }
    val activeTransporterTripsCount: Int
        get() = transporterJobs.count {
            it.status in setOf(
                TransporterTripStatus.IN_TRANSIT,
                TransporterTripStatus.BOOKED,
                TransporterTripStatus.LOADING,
            )
        }
    val selectedTransporterJob: TransporterJob
        get() = transporterJobs.firstOrNull { it.id == selectedTransporterJobId }
            ?: transporterJobs.first()
    val activeTrackedTrip: TransporterJob
        get() = transporterJobs.firstOrNull { it.id == activeTrackedTripId }
            ?: transporterJobs.firstOrNull { it.status == TransporterTripStatus.IN_TRANSIT }
            ?: transporterJobs.first()
}

private fun defaultSampleIncomingOrders(): List<IncomingOrder> = listOf(
    IncomingOrder(
        id = "#ORD-8842",
        traderNameAr = "شركة الأطلس للخضر والفواكه",
        itemsSummaryAr = "طماطم دائرية ممتازة • 40 صندوق (1,200 كغ)",
        locationAr = "سوق الجملة — الدار البيضاء",
        totalMad = 4200.0,
        stage = FarmerOrderStage.NEW,
        estimatedWeightKg = 1200,
    ),
    IncomingOrder(
        id = "#ORD-8839",
        traderNameAr = "متجر البركة للجملة",
        itemsSummaryAr = "برتقال نافيل سوس • 25 صندوق (500 كغ)",
        locationAr = "حي المسيرة — مراكش",
        totalMad = 2100.0,
        stage = FarmerOrderStage.NEW,
        estimatedWeightKg = 500,
    ),
    IncomingOrder(
        id = "#ORD-8831",
        traderNameAr = "مؤسسة الوفاق للتوزيع",
        itemsSummaryAr = "بطاطس بيضاء طرية • 30 كيس (1,500 كغ)",
        locationAr = "المنطقة الصناعية — الرباط",
        totalMad = 5700.0,
        stage = FarmerOrderStage.PREPARING,
        estimatedWeightKg = 1500,
    ),
    IncomingOrder(
        id = "#ORD-8824",
        traderNameAr = "أسواق الجنوب الكبرى",
        itemsSummaryAr = "طماطم دائرية ممتازة • 20 صندوق (600 كغ)",
        locationAr = "سوق إنزكان للجملة — أكادير",
        totalMad = 2400.0,
        stage = FarmerOrderStage.WAITING_TRANSPORT,
        shipmentNoteAr = "تم إرسال طلب شحن إلى أصحاب النقل",
        estimatedWeightKg = 600,
    ),
    IncomingOrder(
        id = "#ORD-8810",
        traderNameAr = "تعاونية الشمال التجارية",
        itemsSummaryAr = "حوامض سوس موسمية • 50 صندوق (1,000 كغ)",
        locationAr = "طنجة المتوسط",
        totalMad = 6400.0,
        stage = FarmerOrderStage.COMPLETED,
        estimatedWeightKg = 1000,
        dateLabel = "21 ديسمبر 2026",
    ),
)

private fun defaultSampleTransporterJobs(): List<TransporterJob> = listOf(
    TransporterJob(
        id = "#TRN-4092",
        originTitleAr = "أولاد تايمة (سوس ماسة)",
        originAddressAr = "دوار الكدية، أولاد تايمة — سوس ماسة",
        farmerNameAr = "تعاونية سوس الفلاحية",
        destinationTitleAr = "الدار البيضاء",
        destinationAddressAr = "المنطقة اللوجستية مولاي رشيد، الدار البيضاء",
        traderNameAr = "شركة الأطلس للخضر",
        productTitleAr = "طماطم دائرية ممتازة",
        cargoSummaryAr = "طماطم دائرية • 140 صندوق (3.5 طن) • 460 كم",
        weightLabelAr = "140 صندوق (3.5 طن)",
        distanceKm = 460,
        remainingKm = 460,
        feeMad = 2400.0,
        requiresCooling = true,
        coolingTempLabel = "4°C",
        pickupScheduleLabel = "اليوم 16:00",
        status = TransporterTripStatus.OPEN,
        originLat = 30.3970,
        originLng = -9.2111,
        destLat = 33.5731,
        destLng = -7.5898,
        currentLat = 30.3970,
        currentLng = -9.2111,
    ),
    TransporterJob(
        id = "#TRN-4095",
        originTitleAr = "مكناس (فاس مكناس)",
        originAddressAr = "طريق الحاجب، مكناس — فاس مكناس",
        farmerNameAr = "تعاونية سايس الفلاحية",
        destinationTitleAr = "الرباط",
        destinationAddressAr = "سوق الجملة العكاري، الرباط",
        traderNameAr = "مؤسسة الوفاق للتوزيع",
        productTitleAr = "بطاطس موسمية",
        cargoSummaryAr = "بطاطس موسمية • 180 كيس (5 طن) • 145 كم",
        weightLabelAr = "180 كيس (5 طن)",
        distanceKm = 145,
        remainingKm = 145,
        feeMad = 1150.0,
        requiresCooling = false,
        coolingTempLabel = "نقل عادي",
        pickupScheduleLabel = "اليوم 18:00",
        status = TransporterTripStatus.OPEN,
        originLat = 33.8935,
        originLng = -5.5473,
        destLat = 34.0209,
        destLng = -6.8416,
        currentLat = 33.8935,
        currentLng = -5.5473,
    ),
    TransporterJob(
        id = "#TRN-4099",
        originTitleAr = "أكادير",
        originAddressAr = "منطقة أيت ملول الفلاحية، أكادير",
        farmerNameAr = "مزارع سوس للخوامض",
        destinationTitleAr = "مراكش (سوق الجملة)",
        destinationAddressAr = "سوق الجملة المسيرة، مراكش",
        traderNameAr = "متجر البركة للجملة",
        productTitleAr = "حوامض برتقال",
        cargoSummaryAr = "حوامض برتقال • 100 صندوق (2.5 طن) • 250 كم",
        weightLabelAr = "100 صندوق (2.5 طن)",
        distanceKm = 250,
        remainingKm = 250,
        feeMad = 1350.0,
        requiresCooling = true,
        coolingTempLabel = "6°C",
        pickupScheduleLabel = "غداً 08:00",
        status = TransporterTripStatus.OPEN,
        originLat = 30.4278,
        originLng = -9.5981,
        destLat = 31.6295,
        destLng = -7.9811,
        currentLat = 30.4278,
        currentLng = -9.5981,
    ),
    TransporterJob(
        id = "#TRP-9041",
        originTitleAr = "أولاد تايمة",
        originAddressAr = "دوار الكدية، أولاد تايمة — سوس ماسة",
        farmerNameAr = "تعاونية سوس",
        destinationTitleAr = "الدار البيضاء (سوق الجملة)",
        destinationAddressAr = "المنطقة اللوجستية مولاي رشيد، الدار البيضاء",
        traderNameAr = "شركة الأطلس للخضر",
        productTitleAr = "طماطم دائرية ممتازة",
        cargoSummaryAr = "140 صندوق (3.5 طن) • مبردة",
        weightLabelAr = "140 صندوق (3.5 طن)",
        distanceKm = 460,
        remainingKm = 120,
        feeMad = 2200.0,
        requiresCooling = true,
        coolingTempLabel = "4°C",
        pickupScheduleLabel = "اليوم 08:15",
        status = TransporterTripStatus.IN_TRANSIT,
        executionStep = 3,
        originLat = 30.3970,
        originLng = -9.2111,
        destLat = 33.5731,
        destLng = -7.5898,
        currentLat = 32.7850,
        currentLng = -7.7520,
        etaLabelAr = "1 س 25 د",
        speedKmh = 78,
        coolerTempActual = "4.2°C",
    ),
    TransporterJob(
        id = "#TRP-9044",
        originTitleAr = "بركان",
        originAddressAr = "سهول تريفة، بركان — الجهة الشرقية",
        farmerNameAr = "مزارع الشرق",
        destinationTitleAr = "طنجة (الميناء المتوسطي)",
        destinationAddressAr = "المنطقة اللوجستية طنجة المتوسط",
        traderNameAr = "مجموعة الشمال",
        productTitleAr = "كلمانتين بركان الممتاز",
        cargoSummaryAr = "4 طن • مبردة",
        weightLabelAr = "160 صندوق (4 طن)",
        distanceKm = 530,
        remainingKm = 530,
        feeMad = 2850.0,
        requiresCooling = true,
        coolingTempLabel = "5°C",
        pickupScheduleLabel = "محجوزة — غداً 07:00",
        status = TransporterTripStatus.BOOKED,
        executionStep = 0,
        originLat = 34.9200,
        originLng = -2.3200,
        destLat = 35.7595,
        destLng = -5.8340,
        currentLat = 34.9200,
        currentLng = -2.3200,
        etaLabelAr = "5 س 40 د",
        speedKmh = 0,
        coolerTempActual = "5.0°C",
    ),
    TransporterJob(
        id = "#TRP-9038",
        originTitleAr = "أكادير",
        originAddressAr = "اشتوكة أيت باها — سوس ماسة",
        farmerNameAr = "تعاونية الأمل",
        destinationTitleAr = "الرباط",
        destinationAddressAr = "سوق الجملة العكاري، الرباط",
        traderNameAr = "أسواق العاصمة",
        productTitleAr = "بواكر وخضروات طازجة",
        cargoSummaryAr = "3 طن • مبردة",
        weightLabelAr = "120 صندوق (3 طن)",
        distanceKm = 510,
        remainingKm = 0,
        feeMad = 1850.0,
        requiresCooling = true,
        coolingTempLabel = "4°C",
        status = TransporterTripStatus.COMPLETED,
        executionStep = 5,
        completedDateLabel = "21 دجنبر 2026",
    ),
    TransporterJob(
        id = "#TRP-9032",
        originTitleAr = "مكناس",
        originAddressAr = "سهل سايس، مكناس",
        farmerNameAr = "ضيعات الأطلس",
        destinationTitleAr = "فاس",
        destinationAddressAr = "سوق الجملة بنسودة، فاس",
        traderNameAr = "تعاونية فاس",
        productTitleAr = "زيتون وبصل موسمي",
        cargoSummaryAr = "2 طن • نقل عادي",
        weightLabelAr = "80 كيس (2 طن)",
        distanceKm = 65,
        remainingKm = 0,
        feeMad = 920.0,
        requiresCooling = false,
        coolingTempLabel = "نقل عادي",
        status = TransporterTripStatus.COMPLETED,
        executionStep = 5,
        completedDateLabel = "19 دجنبر 2026",
    ),
)

private fun defaultTransporterTransactions(): List<WalletTransaction> = listOf(
    WalletTransaction("ttx_1", "رحلة #TRP-9038 (أكادير ← الرباط)", "مكتملة • 21 دجنبر 2026", 1850.0, true, "مكتملة"),
    WalletTransaction("ttx_2", "رحلة #TRP-9032 (مكناس ← فاس)", "مكتملة • 19 دجنبر 2026", 920.0, true, "مكتملة"),
    WalletTransaction("ttx_3", "تحويل بنكي (التجاري وفابنك)", "تم الصرف • 15 دجنبر 2026", 4000.0, false, "تم الصرف"),
)

private fun homeScreenForRole(role: UserRole): FellahScreen = when (role) {
    UserRole.FARMER -> FellahScreen.FARMER_HOME
    UserRole.TRADER -> FellahScreen.HOME
    UserRole.TRANSPORTER -> FellahScreen.TRANSPORTER_HOME
}

private fun translateAuthError(raw: String): String {
    val msg = raw.lowercase(Locale.US)
    return when {
        msg.contains("invalid login credentials") || msg.contains("invalid_credentials") ->
            "البريد الإلكتروني أو كلمة المرور غير صحيحة. تأكد من البيانات أو أنشئ حساباً جديداً."
        msg.contains("email not confirmed") ->
            "يرجى تأكيد بريدك الإلكتروني عبر الرابط المرسل إليك قبل تسجيل الدخول."
        msg.contains("user already registered") || msg.contains("already been registered") ->
            "هذا البريد الإلكتروني مسجل مسبقاً. اختر تبويب تسجيل الدخول."
        msg.contains("password should be at least") || msg.contains("weak_password") ->
            "كلمة المرور ضعيفة: يجب أن تتكون من 6 أحرف على الأقل."
        msg.contains("unable to validate email") || msg.contains("invalid format") ->
            "صيغة البريد الإلكتروني غير صحيحة."
        msg.contains("rate limit") || msg.contains("too many requests") ->
            "محاولات كثيرة جداً. يرجى الانتظار دقيقة ثم المحاولة مجدداً."
        msg.contains("unable to resolve host") || msg.contains("failed to connect") || msg.contains("timeout") ->
            "تعذر الاتصال بالإنترنت أو خادم Supabase. تحقق من اتصالك."
        else -> raw.ifBlank { "حدث خطأ غير متوقع أثناء المصادقة. حاول مرة أخرى." }
    }
}

class FellahViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(FellahUiState())
    val uiState: StateFlow<FellahUiState> = _uiState.asStateFlow()

    private var offlineCache: FellahOfflineCache? = null
    private val supabase = SupabaseRepository()

    fun syncFromSupabaseIfConfigured(showFeedback: Boolean = false) {
        if (!supabase.isConfigured) {
            _uiState.update {
                it.copy(
                    supabaseConfigured = false,
                    supabaseStatusText = "بانتظار إعداد مفاتيح Supabase",
                )
            }
            if (showFeedback) {
                showMessage("أضف SUPABASE_URL و SUPABASE_ANON_KEY في لوحة Secrets لتفعيل المزامنة")
            }
            return
        }
        if (_uiState.value.isOffline) {
            _uiState.update { it.copy(supabaseStatusText = "وضع عدم الاتصال — يتم استخدام النسخة المحلية") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    supabaseConfigured = true,
                    supabaseSyncing = true,
                    supabaseStatusText = "جاري المزامنة مع Supabase...",
                )
            }
            var syncedAny = false
            when (val prodRes = supabase.fetchProducts()) {
                is SupabaseResult.Success -> {
                    if (prodRes.data.isNotEmpty()) {
                        _uiState.update { it.copy(products = prodRes.data) }
                        syncedAny = true
                    }
                }
                is SupabaseResult.Error -> {
                    _uiState.update { it.copy(supabaseStatusText = "تعذرت المزامنة: ${prodRes.message}") }
                }
                SupabaseResult.NotConfigured -> Unit
            }
            when (val couponRes = supabase.fetchCoupons()) {
                is SupabaseResult.Success -> if (couponRes.data.isNotEmpty()) {
                    _uiState.update { it.copy(availableCoupons = couponRes.data) }
                    syncedAny = true
                }
                else -> Unit
            }
            if (supabase.currentSession != null) {
                when (val ordersRes = supabase.fetchOrders()) {
                    is SupabaseResult.Success -> if (ordersRes.data.isNotEmpty()) {
                        _uiState.update {
                            it.copy(
                                orders = ordersRes.data,
                                trackedOrder = ordersRes.data.first(),
                            )
                        }
                        syncedAny = true
                    }
                    else -> Unit
                }
                when (val addrRes = supabase.fetchAddresses()) {
                    is SupabaseResult.Success -> if (addrRes.data.isNotEmpty()) {
                        _uiState.update { it.copy(savedAddresses = addrRes.data) }
                        syncedAny = true
                    }
                    else -> Unit
                }
                when (val cardRes = supabase.fetchPaymentMethods()) {
                    is SupabaseResult.Success -> {
                        _uiState.update { it.copy(savedCards = cardRes.data) }
                        syncedAny = true
                    }
                    else -> Unit
                }
                when (val favRes = supabase.fetchFavorites()) {
                    is SupabaseResult.Success -> {
                        _uiState.update { it.copy(favoriteIds = favRes.data) }
                        persistCache()
                        syncedAny = true
                    }
                    else -> Unit
                }
                when (val txRes = supabase.fetchWalletTransactions()) {
                    is SupabaseResult.Success -> if (txRes.data.isNotEmpty()) {
                        _uiState.update { it.copy(walletTransactions = txRes.data) }
                        syncedAny = true
                    }
                    else -> Unit
                }
                when (val prefsRes = supabase.fetchNotificationPrefs()) {
                    is SupabaseResult.Success -> prefsRes.data?.let { p ->
                        _uiState.update { it.copy(notificationPrefs = p) }
                        syncedAny = true
                    }
                    else -> Unit
                }
                when (val notifRes = supabase.fetchNotifications()) {
                    is SupabaseResult.Success -> if (notifRes.data.isNotEmpty()) {
                        _uiState.update { it.copy(notifications = notifRes.data) }
                        syncedAny = true
                    }
                    else -> Unit
                }
                when (val chatRes = supabase.fetchSupportMessages()) {
                    is SupabaseResult.Success -> if (chatRes.data.isNotEmpty()) {
                        _uiState.update { it.copy(chatMessages = chatRes.data) }
                        syncedAny = true
                    }
                    else -> Unit
                }
                when (val alertRes = supabase.fetchAdminAlerts()) {
                    is SupabaseResult.Success -> if (alertRes.data.isNotEmpty()) {
                        _uiState.update { it.copy(adminAlerts = alertRes.data) }
                        syncedAny = true
                    }
                    else -> Unit
                }
                when (val incRes = supabase.fetchIncomingOrders()) {
                    is SupabaseResult.Success -> if (incRes.data.isNotEmpty()) {
                        _uiState.update { it.copy(incomingOrders = incRes.data) }
                        syncedAny = true
                    }
                    else -> Unit
                }
                when (val shpRes = supabase.fetchFarmerShipments()) {
                    is SupabaseResult.Success -> if (shpRes.data.isNotEmpty()) {
                        _uiState.update { it.copy(shipments = shpRes.data) }
                        syncedAny = true
                    }
                    else -> Unit
                }
                when (val trnRes = supabase.fetchTransporterShipments()) {
                    is SupabaseResult.Success -> if (trnRes.data.isNotEmpty()) {
                        _uiState.update { state ->
                            val existingSupabaseIds = state.transporterJobs.mapNotNull { it.supabaseShipmentId }.toSet()
                            val incomingJobs = trnRes.data
                                .filter { it.id !in existingSupabaseIds }
                                .map { shp ->
                                    TransporterJob(
                                        id = "#SHP-${shp.id.takeLast(4).uppercase(Locale.US)}",
                                        orderId = shp.orderId,
                                        supabaseShipmentId = shp.id,
                                        originTitleAr = shp.pickupRegion.ifBlank { "جهة سوس ماسة" },
                                        originAddressAr = shp.pickupRegion.ifBlank { "منطقة الإنتاج الفلاحية" },
                                        farmerNameAr = "تعاونية فلاحية مسجلة",
                                        destinationTitleAr = shp.dropoffAddress.ifBlank { "سوق الجملة" },
                                        destinationAddressAr = shp.dropoffAddress.ifBlank { "مخزن التاجر" },
                                        traderNameAr = "تاجر فلاح ماركت",
                                        productTitleAr = shp.cargoSummary.ifBlank { "محاصيل زراعية" },
                                        cargoSummaryAr = "${shp.cargoSummary} • ${shp.estimatedWeightKg} كغ",
                                        weightLabelAr = "${shp.estimatedWeightKg} كغ",
                                        distanceKm = 320,
                                        remainingKm = 320,
                                        feeMad = shp.feeMad,
                                        requiresCooling = true,
                                        coolingTempLabel = "4°C",
                                        status = when (shp.status.uppercase(Locale.US)) {
                                            "OPEN" -> TransporterTripStatus.OPEN
                                            "ASSIGNED" -> TransporterTripStatus.BOOKED
                                            "PICKED_UP" -> TransporterTripStatus.LOADING
                                            "IN_TRANSIT" -> TransporterTripStatus.IN_TRANSIT
                                            "DELIVERED" -> TransporterTripStatus.COMPLETED
                                            "CANCELLED" -> TransporterTripStatus.CANCELLED
                                            else -> TransporterTripStatus.OPEN
                                        },
                                        executionStep = when (shp.status.uppercase(Locale.US)) {
                                            "ASSIGNED" -> 1
                                            "PICKED_UP" -> 2
                                            "IN_TRANSIT" -> 3
                                            "DELIVERED" -> 5
                                            else -> 0
                                        },
                                    )
                                }
                            if (incomingJobs.isNotEmpty()) {
                                state.copy(transporterJobs = incomingJobs + state.transporterJobs)
                            } else state
                        }
                        syncedAny = true
                    }
                    else -> Unit
                }
            }
            _uiState.update {
                it.copy(
                    supabaseSyncing = false,
                    supabaseStatusText = if (supabase.currentSession != null) {
                        "متصل بـ Supabase"
                    } else {
                        "Supabase مفعّل (سجّل الدخول للمزامنة الكاملة)"
                    },
                    snackbarMessage = if (showFeedback) {
                        if (syncedAny) "تمت المزامنة مع Supabase بنجاح" else "الاتصال بـ Supabase جاهز"
                    } else {
                        it.snackbarMessage
                    },
                )
            }
        }
    }

    fun attachOfflineCache(cache: FellahOfflineCache) {
        if (offlineCache != null) return
        offlineCache = cache
        val saved = cache.loadPreferences()
        val savedCart = cache.loadCartQuantities()
        if (saved != null || savedCart != null) {
            _uiState.update { state ->
                val nextCart = if (!savedCart.isNullOrEmpty()) {
                    savedCart.mapNotNull { (prodId, qty) ->
                        val p = state.products.firstOrNull { it.id == prodId } ?: return@mapNotNull null
                        CartItem(p, qty.coerceAtLeast(1), true)
                    }.ifEmpty { state.cartItems }
                } else {
                    state.cartItems
                }
                state.copy(
                    selectedLanguage = saved?.language ?: state.selectedLanguage,
                    darkModeEnabled = saved?.darkMode ?: state.darkModeEnabled,
                    notificationSoundEnabled = saved?.soundEnabled ?: state.notificationSoundEnabled,
                    selectedRegion = saved?.selectedRegion ?: state.selectedRegion,
                    selectedWarehouseAr = saved?.selectedWarehouse ?: state.selectedWarehouseAr,
                    appliedCouponCode = saved?.appliedCoupon ?: state.appliedCouponCode,
                    favoriteIds = saved?.favoriteIds ?: state.favoriteIds,
                    followedSellers = saved?.followedSellers ?: state.followedSellers,
                    avatarUri = saved?.avatarUri ?: state.avatarUri,
                    rememberMe = saved?.rememberMe ?: state.rememberMe,
                    userName = saved?.userName ?: state.userName,
                    userEmail = if (saved?.userEmail == "ahmed.alaoui@fellahmarket.ma") "" else (saved?.userEmail ?: state.userEmail),
                    userPhone = saved?.userPhone ?: state.userPhone,
                    cartItems = nextCart,
                    cropDraft = cache.loadCropDraft() ?: state.cropDraft,
                    liveWeather = cache.loadWeather(saved?.selectedRegion ?: state.selectedRegion),
                )
            }
        } else {
            cache.loadCropDraft()?.let { draft ->
                _uiState.update { it.copy(cropDraft = draft) }
            }
        }
    }

    private fun persistCache() {
        val cache = offlineCache ?: return
        val s = _uiState.value
        cache.savePreferences(
            CachedPrefsPayload(
                language = s.selectedLanguage,
                darkMode = s.darkModeEnabled,
                soundEnabled = s.notificationSoundEnabled,
                selectedRegion = s.selectedRegion,
                selectedWarehouse = s.selectedWarehouseAr,
                appliedCoupon = s.appliedCouponCode,
                favoriteIds = s.favoriteIds,
                followedSellers = s.followedSellers,
                avatarUri = s.avatarUri,
                rememberMe = s.rememberMe,
                userName = s.userName,
                userEmail = s.userEmail,
                userPhone = s.userPhone,
            )
        )
        cache.saveCartQuantities(s.cartItems.associate { it.product.id to it.quantity })
    }

    fun setOffline(offline: Boolean) {
        _uiState.update { state ->
            val msg = when {
                offline && !state.isOffline -> "أنت الآن في وضع عدم الاتصال — تم تفعيل البيانات المحفوظة محلياً"
                !offline && state.isOffline -> "تمت استعادة الاتصال بالإنترنت"
                else -> state.snackbarMessage
            }
            state.copy(isOffline = offline, snackbarMessage = msg)
        }
    }

    fun refreshWeather(regionOverride: String? = null) {
        val cache = offlineCache ?: return
        val region = regionOverride ?: _uiState.value.selectedRegion
        _uiState.update { it.copy(selectedRegion = region, weatherLoading = true) }
        persistCache()
        viewModelScope.launch {
            val snap = FellahWeatherRepository.fetchLiveWeather(region, cache)
            _uiState.update {
                it.copy(
                    selectedRegion = snap.region,
                    liveWeather = snap,
                    weatherLoading = false,
                )
            }
        }
    }

    fun navigateTo(screen: FellahScreen, clearStack: Boolean = false) {
        _uiState.update { state ->
            if (state.currentScreen == screen) return@update state
            val newStack = if (clearStack) emptyList() else state.backStack + state.currentScreen
            state.copy(currentScreen = screen, backStack = newStack)
        }
    }

    fun navigateBack() {
        _uiState.update { state ->
            val previous = state.backStack.lastOrNull()
            val roleHome = homeScreenForRole(state.userRole)
            if (previous != null) {
                state.copy(currentScreen = previous, backStack = state.backStack.dropLast(1))
            } else if (state.currentScreen != roleHome && state.currentScreen != FellahScreen.WELCOME) {
                state.copy(currentScreen = roleHome)
            } else {
                state
            }
        }
    }

    fun switchTab(tab: FellahScreen) {
        _uiState.update { it.copy(currentScreen = tab, backStack = emptyList()) }
    }

    fun setRole(role: UserRole) {
        _uiState.update { it.copy(userRole = role) }
    }

    fun setLanguage(lang: String) {
        _uiState.update { it.copy(selectedLanguage = lang, snackbarMessage = "تم اختيار اللغة: $lang") }
        persistCache()
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }

    fun signIn(name: String, email: String, password: String = "", isRegister: Boolean = false) {
        val cleanEmail = email.trim()
        val fallbackName = when (_uiState.value.userRole) {
            UserRole.FARMER -> "فلاح فلاح ماركت"
            UserRole.TRADER -> "تاجر فلاح ماركت"
            UserRole.TRANSPORTER -> "سائق نقل"
        }
        val cleanName = name.trim().ifBlank { fallbackName }

        if (!supabase.isConfigured) {
            _uiState.update {
                val target = homeScreenForRole(it.userRole)
                it.copy(
                    isLoggedIn = true,
                    authError = null,
                    authLoading = false,
                    userName = cleanName,
                    userEmail = cleanEmail,
                    currentScreen = target,
                    backStack = emptyList(),
                    snackbarMessage = "مرحباً بك في فلاح ماركت (وضع المعاينة المحلية)",
                )
            }
            return
        }

        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            _uiState.update { it.copy(authError = "يرجى إدخال بريد إلكتروني صحيح.") }
            return
        }
        if (password.isBlank()) {
            _uiState.update { it.copy(authError = "يرجى إدخال كلمة المرور.") }
            return
        }
        if (isRegister && password.length < 6) {
            _uiState.update { it.copy(authError = "يجب أن تتكون كلمة المرور من 6 أحرف على الأقل.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(supabaseSyncing = true, authLoading = true, authError = null) }
            if (isRegister) {
                when (val res = supabase.signUp(cleanEmail, password, cleanName, _uiState.value.userRole)) {
                    is SupabaseResult.Success -> {
                        val sess = res.data
                        if (sess == null) {
                            _uiState.update {
                                it.copy(
                                    supabaseSyncing = false,
                                    authLoading = false,
                                    authError = "تم إنشاء الحساب! يرجى تأكيد بريدك الإلكتروني ثم تسجيل الدخول.",
                                )
                            }
                        } else {
                            supabase.upsertProfile(
                                fullName = sess.fullName.ifBlank { cleanName },
                                email = sess.email,
                                phone = _uiState.value.userPhone,
                                role = _uiState.value.userRole,
                                region = _uiState.value.selectedRegion,
                            )
                            val targetRole = _uiState.value.userRole
                            _uiState.update {
                                it.copy(
                                    isLoggedIn = true,
                                    supabaseSyncing = false,
                                    authLoading = false,
                                    authError = null,
                                    authUserId = sess.userId,
                                    userName = sess.fullName.ifBlank { cleanName },
                                    userEmail = sess.email,
                                    supabaseStatusText = "متصل بـ Supabase",
                                    currentScreen = homeScreenForRole(targetRole),
                                    backStack = emptyList(),
                                    snackbarMessage = "تم إنشاء حسابك والاتصال بـ Supabase بنجاح 🌿",
                                )
                            }
                            persistCache()
                            syncFromSupabaseIfConfigured()
                        }
                    }
                    is SupabaseResult.Error -> {
                        val friendly = translateAuthError(res.message)
                        _uiState.update {
                            it.copy(
                                supabaseSyncing = false,
                                authLoading = false,
                                authError = friendly,
                                snackbarMessage = friendly,
                            )
                        }
                    }
                    SupabaseResult.NotConfigured -> _uiState.update { it.copy(supabaseSyncing = false, authLoading = false) }
                }
            } else {
                when (val res = supabase.signIn(cleanEmail, password)) {
                    is SupabaseResult.Success -> {
                        val sess = res.data
                        val resolvedRole = UserRole.fromBackend(sess.role) ?: _uiState.value.userRole
                        _uiState.update {
                            it.copy(
                                isLoggedIn = true,
                                supabaseSyncing = false,
                                authLoading = false,
                                authError = null,
                                authUserId = sess.userId,
                                userRole = resolvedRole,
                                userName = sess.fullName.ifBlank { cleanName },
                                userEmail = sess.email,
                                supabaseStatusText = "متصل بـ Supabase",
                                currentScreen = homeScreenForRole(resolvedRole),
                                backStack = emptyList(),
                                snackbarMessage = "تم تسجيل الدخول إلى منصة ${resolvedRole.labelAr} 🌿",
                            )
                        }
                        persistCache()
                        syncFromSupabaseIfConfigured()
                    }
                    is SupabaseResult.Error -> {
                        val friendly = translateAuthError(res.message)
                        _uiState.update {
                            it.copy(
                                supabaseSyncing = false,
                                authLoading = false,
                                authError = friendly,
                                snackbarMessage = friendly,
                            )
                        }
                    }
                    SupabaseResult.NotConfigured -> _uiState.update { it.copy(supabaseSyncing = false, authLoading = false) }
                }
            }
        }
    }

    fun requestPasswordReset(email: String) {
        val clean = email.trim()
        if (!supabase.isConfigured || !clean.contains("@")) {
            showMessage("تم إرسال رمز التحقق إلى ${clean.ifBlank { "حسابك المسجل" }}")
            return
        }
        viewModelScope.launch {
            when (val res = supabase.resetPassword(clean)) {
                is SupabaseResult.Success -> showMessage("تم إرسال رابط استعادة كلمة المرور إلى $clean عبر Supabase")
                is SupabaseResult.Error -> showMessage("تعذر إرسال الرابط: ${res.message}")
                SupabaseResult.NotConfigured -> showMessage("بانتظار إعداد مفاتيح Supabase")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            supabase.signOut()
            _uiState.update {
                it.copy(
                    isLoggedIn = false,
                    authUserId = null,
                    userEmail = if (it.rememberMe) it.userEmail else "",
                    supabaseStatusText = if (supabase.isConfigured) {
                        "Supabase مفعّل (سجّل الدخول للمزامنة الكاملة)"
                    } else {
                        "بانتظار إعداد مفاتيح Supabase"
                    },
                    currentScreen = FellahScreen.WELCOME,
                    backStack = emptyList(),
                )
            }
            persistCache()
        }
    }

    fun openProduct(product: Product) {
        _uiState.update {
            it.copy(
                selectedProduct = product,
                backStack = it.backStack + it.currentScreen,
                currentScreen = FellahScreen.PRODUCT_DETAILS,
            )
        }
    }

    fun toggleFavorite(productId: String) {
        var isNowFavorite = false
        _uiState.update { state ->
            val next = if (productId in state.favoriteIds) state.favoriteIds - productId else state.favoriteIds + productId
            isNowFavorite = productId in next
            val msg = if (isNowFavorite) "تمت الإضافة إلى المفضلة" else "تمت الإزالة من المفضلة"
            state.copy(favoriteIds = next, snackbarMessage = msg)
        }
        persistCache()
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.setFavorite(productId, isNowFavorite) }
        }
    }

    fun selectCategory(categoryId: String, openCatalog: Boolean = false) {
        _uiState.update { state ->
            if (openCatalog) {
                state.copy(
                    selectedCategoryId = categoryId,
                    backStack = if (state.currentScreen == FellahScreen.CATALOG) state.backStack else state.backStack + state.currentScreen,
                    currentScreen = FellahScreen.CATALOG,
                )
            } else {
                state.copy(selectedCategoryId = categoryId)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun addToCart(product: Product, quantity: Int = 1) {
        _uiState.update { state ->
            val existing = state.cartItems.indexOfFirst { it.product.id == product.id }
            val updated = if (existing >= 0) {
                state.cartItems.mapIndexed { idx, item ->
                    if (idx == existing) item.copy(quantity = item.quantity + quantity, selected = true) else item
                }
            } else {
                state.cartItems + CartItem(product = product, quantity = quantity, selected = true)
            }
            state.copy(
                cartItems = updated,
                snackbarMessage = "تمت إضافة ${product.nameAr} إلى السلة",
            )
        }
        persistCache()
    }

    fun toggleCartItemSelection(productId: String) {
        _uiState.update { state ->
            state.copy(
                cartItems = state.cartItems.map {
                    if (it.product.id == productId) it.copy(selected = !it.selected) else it
                }
            )
        }
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        _uiState.update { state ->
            val updated = state.cartItems.mapNotNull { item ->
                if (item.product.id == productId) {
                    val newQty = item.quantity + delta
                    if (newQty <= 0) null else item.copy(quantity = newQty)
                } else {
                    item
                }
            }
            state.copy(cartItems = updated)
        }
    }

    fun removeFromCart(productId: String) {
        _uiState.update { state ->
            state.copy(
                cartItems = state.cartItems.filterNot { it.product.id == productId },
                snackbarMessage = "تم حذف المنتج من السلة",
            )
        }
    }

    fun selectDelivery(method: DeliveryMethod) {
        _uiState.update { it.copy(selectedDelivery = method) }
    }

    fun placeOrder(paymentLabel: String = "الدفع نقدًا عند الاستلام (COD)", addressOverride: String? = null) {
        var createdOrder: FellahOrder? = null
        var orderedItems: List<CartItem> = emptyList()
        var resolvedSellerId: String? = null
        var traderNameSnapshot = ""
        _uiState.update { state ->
            val selectedItems = state.cartItems.filter { it.selected }
            if (selectedItems.isEmpty()) {
                return@update state.copy(snackbarMessage = "يرجى اختيار منتج واحد على الأقل")
            }
            orderedItems = selectedItems
            val primaryProduct = selectedItems.first().product
            resolvedSellerId = primaryProduct.sellerId
            traderNameSnapshot = state.userName
            val orderId = "#FM-2026${(1200..9999).random()}"
            val newOrder = FellahOrder(
                id = orderId,
                dateLabel = "اليوم • الآن",
                status = OrderStatus.PROCESSING,
                etaLabel = state.selectedDelivery.subtitleAr,
                sellerAr = primaryProduct.sellerNameAr.ifBlank { "تعاونية سوس الفلاحية" },
                itemsSummaryAr = selectedItems.joinToString("، ") { it.product.nameAr },
                itemsCountLabel = "${selectedItems.size} منتجات طازجة",
                totalMad = state.cartTotal,
                subtotalMad = state.selectedCartSubtotal,
                deliveryFeeMad = state.effectiveDeliveryFee,
                discountMad = state.cartDiscount,
                paymentLabel = paymentLabel,
                items = selectedItems.map { OrderItemSummary(it.product.nameAr, "${itemQtyLabel(it)}", it.product.imageRes) },
            )
            createdOrder = newOrder
            val addrNote = if (!addressOverride.isNullOrBlank()) " • التوصيل إلى: $addressOverride" else ""
            state.copy(
                orders = listOf(newOrder) + state.orders,
                trackedOrder = newOrder,
                cartItems = state.cartItems.filterNot { it.selected },
                activeSheet = ActiveSheet.None,
                currentScreen = FellahScreen.ORDER_TRACKING,
                backStack = listOf(FellahScreen.ORDERS),
                snackbarMessage = "تم تأكيد طلبك بنجاح ($orderId)$addrNote",
            )
        }
        persistCache()
        createdOrder?.let { order ->
            if (supabase.currentSession != null) {
                viewModelScope.launch {
                    supabase.insertOrder(
                        order = order,
                        address = addressOverride,
                        sellerId = resolvedSellerId,
                        traderName = traderNameSnapshot,
                    )
                    if (orderedItems.isNotEmpty()) {
                        supabase.insertOrderItems(order.id, orderedItems)
                    }
                }
            }
        }
    }

    private fun itemQtyLabel(item: CartItem): String = "${item.quantity} ${item.product.unitAr}"

    fun openOrderTracking(order: FellahOrder) {
        _uiState.update {
            it.copy(
                trackedOrder = order,
                backStack = it.backStack + it.currentScreen,
                currentScreen = FellahScreen.ORDER_TRACKING,
            )
        }
    }

    fun reorder(order: FellahOrder) {
        _uiState.update { state ->
            val matchedFromItems = order.items.mapNotNull { item ->
                state.products.firstOrNull { it.nameAr == item.nameAr || order.itemsSummaryAr.contains(it.nameAr) }
            }
            val matchedFromSummary = state.products.filter { order.itemsSummaryAr.contains(it.nameAr) }
            val matched = (matchedFromItems + matchedFromSummary).distinctBy { it.id }
            if (matched.isEmpty()) {
                return@update state.copy(snackbarMessage = "لم تعد منتجات هذا الطلب متوفرة حالياً")
            }
            var updated = state.cartItems
            for (product in matched) {
                val existingIdx = updated.indexOfFirst { it.product.id == product.id }
                updated = if (existingIdx >= 0) {
                    updated.mapIndexed { idx, cartItem ->
                        if (idx == existingIdx) cartItem.copy(quantity = cartItem.quantity + 1, selected = true) else cartItem
                    }
                } else {
                    updated + CartItem(product, 1, true)
                }
            }
            state.copy(
                cartItems = updated,
                currentScreen = FellahScreen.CART,
                backStack = emptyList(),
                snackbarMessage = "تمت إعادة إضافة ${matched.size} منتج إلى السلة",
            )
        }
        persistCache()
    }

    fun setOrderFilter(status: OrderStatus?) {
        _uiState.update { it.copy(selectedOrderFilter = status) }
    }

    fun sendChatMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val userMsg = ChatMessage("u_${System.currentTimeMillis()}", "أنت", trimmed, "الآن", true)
        val replyMsg = ChatMessage(
            "r_${System.currentTimeMillis() + 1}",
            "سلمى التازي",
            "شكراً لتواصلك! تم تسجيل رسالتك وسيتابع معك فريق دعم فلاح ماركت فوراً.",
            "الآن",
            false,
        )
        _uiState.update { state ->
            state.copy(chatMessages = state.chatMessages + userMsg + replyMsg)
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.insertSupportMessage(userMsg) }
        }
    }

    fun saveCropDraft(draft: PendingCropDraft) {
        _uiState.update { it.copy(cropDraft = draft) }
        offlineCache?.saveCropDraft(draft)
    }

    fun clearCropDraft() {
        _uiState.update { it.copy(cropDraft = PendingCropDraft()) }
        offlineCache?.clearCropDraft()
    }

    fun publishNewCrop(draft: PendingCropDraft, context: android.content.Context?) {
        val cleanName = draft.name.trim()
        if (cleanName.length < 2 || draft.priceMad <= 0.0 || draft.quantityKg <= 0) {
            showMessage("يرجى إدخال اسم المحصول وسعر وكمية صحيحة قبل النشر")
            return
        }
        val stateSnap = _uiState.value
        val productId = "p_${System.currentTimeMillis()}"
        val localUris = buildList {
            if (draft.imageUris.isNotEmpty()) addAll(draft.imageUris.distinct().take(5))
            else if (!draft.imageUri.isNullOrBlank()) add(draft.imageUri)
        }
        val isSignedInAndOnline = supabase.currentSession != null && !stateSnap.isOffline

        if (!isSignedInAndOnline) {
            val localProduct = Product(
                id = productId,
                nameAr = cleanName,
                subtitleAr = "${draft.qualityGrade} • ${draft.region}",
                categoryId = draft.categoryId,
                priceMad = draft.priceMad,
                unitAr = draft.unitAr.ifBlank { "كغ" },
                badgeText = "جديد",
                badgeStyle = BadgeStyle.NEW,
                imageRes = when (draft.categoryId) {
                    "honey" -> com.example.R.drawable.img_prod_honey
                    "crops" -> com.example.R.drawable.img_prod_grains
                    "seeds" -> com.example.R.drawable.img_prod_seeds
                    "equipment", "tools" -> com.example.R.drawable.img_prod_irrigation
                    else -> com.example.R.drawable.img_prod_tomatoes
                },
                originAr = draft.region,
                sellerNameAr = stateSnap.userName,
                sellerId = stateSnap.authUserId ?: "local_farmer",
                stockKg = draft.quantityKg,
                certAr = if (draft.hasOnssa) "معيار السلامة الصحية ONSSA" else "بدون شهادة ONSSA",
                descriptionAr = draft.descriptionAr.ifBlank {
                    "محصول طازج أضيف مباشرة عبر بوابة الفلاح (${draft.qualityGrade})."
                },
                imageUri = localUris.firstOrNull(),
                imageUris = localUris,
                qualityGrade = draft.qualityGrade,
                harvestDate = draft.harvestDate.ifBlank { null },
                minOrderQty = draft.minOrderQty.coerceAtLeast(1),
                wholesalePriceMad = draft.wholesalePriceMad?.takeIf { it > 0.0 },
                deliveryOption = draft.deliveryOption,
                onssaCertNumber = draft.onssaCertNumber.ifBlank { null },
                onssaCertUrl = draft.onssaCertUri,
            )
            _uiState.update { state ->
                state.copy(
                    products = listOf(localProduct) + state.products,
                    cropDraft = PendingCropDraft(),
                    isPublishingCrop = false,
                    activeSheet = ActiveSheet.None,
                    currentScreen = FellahScreen.FARMER_CROPS,
                    backStack = emptyList(),
                    snackbarMessage = if (state.isOffline) {
                        "تم حفظ «$cleanName» محلياً (وضع عدم الاتصال) — سجّل الدخول بالإنترنت لنشره للجميع"
                    } else {
                        "تمت إضافة «$cleanName» محلياً — سجّل الدخول بـ Supabase لنشره ورفع صوره للجميع"
                    },
                )
            }
            offlineCache?.clearCropDraft()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isPublishingCrop = true) }
            val uploadedUrls = mutableListOf<String>()
            var uploadWarning: String? = null

            if (context != null) {
                localUris.forEachIndexed { idx, uriStr ->
                    if (uriStr.startsWith("https://")) {
                        uploadedUrls += uriStr
                    } else {
                        val compressed = com.example.util.readAndCompressImageBytes(context, uriStr)
                        if (compressed != null) {
                            when (val up = supabase.uploadMediaBytes("products", "${productId}_$idx.jpg", compressed.first, compressed.second)) {
                                is SupabaseResult.Success -> uploadedUrls += up.data
                                is SupabaseResult.Error -> uploadWarning = "تعذر رفع صورة إلى السحابة (${up.message}). تأكد من تشغيل supabase/extras.sql"
                                SupabaseResult.NotConfigured -> Unit
                            }
                        }
                    }
                }
            }

            var remoteOnssaUrl: String? = draft.onssaCertUri?.takeIf { it.startsWith("https://") }
            if (context != null && draft.hasOnssa && !draft.onssaCertUri.isNullOrBlank() && remoteOnssaUrl == null) {
                val compressedCert = com.example.util.readAndCompressImageBytes(context, draft.onssaCertUri)
                if (compressedCert != null) {
                    when (val up = supabase.uploadMediaBytes("certs", "${productId}_onssa.jpg", compressedCert.first, compressedCert.second)) {
                        is SupabaseResult.Success -> remoteOnssaUrl = up.data
                        is SupabaseResult.Error -> if (uploadWarning == null) uploadWarning = "تم حفظ المحصول لكن تعذر رفع صورة الشهادة"
                        SupabaseResult.NotConfigured -> Unit
                    }
                }
            }

            val finalProduct = Product(
                id = productId,
                nameAr = cleanName,
                subtitleAr = "${draft.qualityGrade} • ${draft.region}",
                categoryId = draft.categoryId,
                priceMad = draft.priceMad,
                unitAr = draft.unitAr.ifBlank { "كغ" },
                badgeText = "جديد",
                badgeStyle = BadgeStyle.NEW,
                imageRes = when (draft.categoryId) {
                    "honey" -> com.example.R.drawable.img_prod_honey
                    "crops" -> com.example.R.drawable.img_prod_grains
                    "seeds" -> com.example.R.drawable.img_prod_seeds
                    "equipment", "tools" -> com.example.R.drawable.img_prod_irrigation
                    else -> com.example.R.drawable.img_prod_tomatoes
                },
                originAr = draft.region,
                sellerNameAr = stateSnap.userName,
                sellerId = supabase.currentSession?.userId,
                stockKg = draft.quantityKg,
                certAr = if (draft.hasOnssa) "معيار السلامة الصحية ONSSA" else "بدون شهادة ONSSA",
                descriptionAr = draft.descriptionAr.ifBlank {
                    "محصول طازج أضيف مباشرة عبر بوابة الفلاح (${draft.qualityGrade})."
                },
                imageUri = uploadedUrls.firstOrNull() ?: localUris.firstOrNull(),
                imageUris = if (uploadedUrls.isNotEmpty()) uploadedUrls else localUris,
                qualityGrade = draft.qualityGrade,
                harvestDate = draft.harvestDate.ifBlank { null },
                minOrderQty = draft.minOrderQty.coerceAtLeast(1),
                wholesalePriceMad = draft.wholesalePriceMad?.takeIf { it > 0.0 },
                deliveryOption = draft.deliveryOption,
                onssaCertNumber = draft.onssaCertNumber.ifBlank { null },
                onssaCertUrl = remoteOnssaUrl ?: draft.onssaCertUri,
            )

            val dbRes = supabase.insertProduct(finalProduct)
            val feedback = when {
                dbRes is SupabaseResult.Error -> "تعذر الحفظ في Supabase: ${dbRes.message}"
                uploadWarning != null -> "تم نشر «$cleanName»! ($uploadWarning)"
                uploadedUrls.isNotEmpty() -> "تم نشر «$cleanName» ورفع ${uploadedUrls.size} صور بنجاح في Supabase!"
                else -> "تم نشر «$cleanName» بنجاح في Supabase!"
            }
            _uiState.update { state ->
                state.copy(
                    products = if (dbRes is SupabaseResult.Success) listOf(finalProduct) + state.products else state.products,
                    cropDraft = if (dbRes is SupabaseResult.Success) PendingCropDraft() else state.cropDraft,
                    isPublishingCrop = false,
                    activeSheet = ActiveSheet.None,
                    currentScreen = if (dbRes is SupabaseResult.Success) FellahScreen.FARMER_CROPS else state.currentScreen,
                    backStack = if (dbRes is SupabaseResult.Success) emptyList() else state.backStack,
                    snackbarMessage = feedback,
                )
            }
            if (dbRes is SupabaseResult.Success) {
                offlineCache?.clearCropDraft()
            }
        }
    }

    fun publishNewCrop(
        name: String,
        categoryId: String,
        priceMad: Double,
        quantityKg: Int,
        region: String,
        imageUri: String? = null,
        hasOnssa: Boolean = true,
    ) {
        publishNewCrop(
            draft = PendingCropDraft(
                name = name,
                categoryId = categoryId,
                priceMad = priceMad,
                quantityKg = quantityKg,
                region = region,
                hasOnssa = hasOnssa,
                imageUri = imageUri,
                imageUris = listOfNotNull(imageUri),
            ),
            context = null,
        )
    }

    fun requestWithdrawal(amountMad: Double) {
        var createdTx: WalletTransaction? = null
        _uiState.update { state ->
            if (amountMad <= 0 || amountMad > state.walletBalanceMad) {
                return@update state.copy(snackbarMessage = "المبلغ غير صالح أو يتجاوز الرصيد المتاح")
            }
            val newTx = WalletTransaction(
                "w_${System.currentTimeMillis()}",
                "طلب سحب بنكي فوري",
                "اليوم • الآن",
                amountMad,
                false,
                "قيد التحويل",
            )
            createdTx = newTx
            state.copy(
                walletBalanceMad = state.walletBalanceMad - amountMad,
                walletTransactions = listOf(newTx) + state.walletTransactions,
                snackbarMessage = "تم إرسال طلب سحب ${formatMad(amountMad)} بنجاح",
            )
        }
        createdTx?.let { tx ->
            if (supabase.currentSession != null) {
                viewModelScope.launch { supabase.insertWalletTransaction(tx) }
            }
        }
    }

    fun setRegion(region: String) {
        _uiState.update { it.copy(selectedRegion = region, snackbarMessage = "تم تحديث الطقس لـ $region") }
        refreshWeather(region)
    }

    fun setSalesRange(range: String) {
        _uiState.update { it.copy(selectedSalesRange = range) }
    }

    fun acceptTenderBid(bidId: String) {
        _uiState.update {
            it.copy(
                selectedTenderBidId = bidId,
                snackbarMessage = "تم قبول العرض المبدئي وإعداد مسودة عقد الضمان",
            )
        }
    }

    fun submitRfq(draft: PendingRfqDraft) {
        _uiState.update {
            it.copy(
                currentScreen = FellahScreen.TENDER_DETAILS,
                backStack = listOf(FellahScreen.WHOLESALER),
                snackbarMessage = "تم نشر طلب عروض الأسعار (${draft.quantityText} ${draft.cropName})",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.insertRfqTender(draft) }
        }
    }

    fun submitRfq(cropName: String, tons: String) {
        submitRfq(
            PendingRfqDraft(
                cropName = cropName,
                quantityText = "$tons طن",
                warehouseName = _uiState.value.selectedWarehouseAr,
            )
        )
    }

    fun signEscrowContract() {
        _uiState.update {
            it.copy(
                contractSigned = true,
                snackbarMessage = "تم توثيق العقد #AGR-2026-8942 بالتوقيع الرقمي بنجاح",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.upsertEscrowContractSigned("AGR-2026-8942", 88500.0) }
        }
    }

    fun resolveAlert(alertId: String) {
        _uiState.update { state ->
            state.copy(
                adminAlerts = state.adminAlerts.map {
                    if (it.id == alertId) it.copy(resolved = true) else it
                },
                snackbarMessage = "تم اعتماد الإجراء وإغلاق التنبيه",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.resolveAdminAlert(alertId) }
        }
    }

    fun setShowNotifications(show: Boolean) {
        _uiState.update { state ->
            val updatedNotifs = if (show) state.notifications.map { it.copy(unread = false) } else state.notifications
            state.copy(
                showNotificationsDialog = false,
                activeSheet = if (show) ActiveSheet.AuthSupport(AuthSupportTab.NOTIFS) else ActiveSheet.None,
                notifications = updatedNotifs,
            )
        }
        if (show && supabase.currentSession != null) {
            viewModelScope.launch { supabase.markAllNotificationsRead() }
        }
    }

    fun openSheet(sheet: ActiveSheet) {
        val openingNotifs = sheet is ActiveSheet.AuthSupport && sheet.tab == AuthSupportTab.NOTIFS
        _uiState.update { state ->
            val nextNotifs = if (openingNotifs) {
                state.notifications.map { it.copy(unread = false) }
            } else {
                state.notifications
            }
            state.copy(activeSheet = sheet, notifications = nextNotifs)
        }
        if (openingNotifs && supabase.currentSession != null) {
            viewModelScope.launch { supabase.markAllNotificationsRead() }
        }
    }

    fun closeSheet() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.None) }
    }

    fun rateOrder(orderId: String, rating: Int, comment: String) {
        _uiState.update { state ->
            state.copy(
                orders = state.orders.map {
                    if (it.id == orderId) it.copy(ratingGiven = rating, ratingComment = comment.ifBlank { null }) else it
                },
                activeSheet = ActiveSheet.None,
                snackbarMessage = "شكراً لتقييمك ($rating/5) للطلب $orderId",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.updateOrderRating(orderId, rating, comment.ifBlank { null }) }
        }
    }

    fun confirmOrderDelivered(orderId: String) {
        _uiState.update { state ->
            state.copy(
                orders = state.orders.map {
                    if (it.id == orderId) it.copy(status = OrderStatus.COMPLETED) else it
                },
                trackedOrder = if (state.trackedOrder.id == orderId) {
                    state.trackedOrder.copy(status = OrderStatus.COMPLETED)
                } else {
                    state.trackedOrder
                },
                snackbarMessage = "تم تأكيد استلام الشحنة $orderId بنجاح ✓",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.updateOrderCompleted(orderId) }
        }
    }

    fun cancelOrder(orderId: String, reason: String) {
        _uiState.update { state ->
            state.copy(
                orders = state.orders.map {
                    if (it.id == orderId) it.copy(status = OrderStatus.CANCELLED, cancelReason = reason.ifBlank { null }) else it
                },
                trackedOrder = if (state.trackedOrder.id == orderId) {
                    state.trackedOrder.copy(status = OrderStatus.CANCELLED, cancelReason = reason.ifBlank { null })
                } else {
                    state.trackedOrder
                },
                activeSheet = ActiveSheet.None,
                snackbarMessage = "تم إلغاء الطلب $orderId ($reason)",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.updateOrderStatus(orderId, OrderStatus.CANCELLED, reason.ifBlank { null }) }
        }
    }

    fun saveAddress(city: String, district: String, street: String, phone: String) {
        val cleanCity = city.ifBlank { "مراكش" }
        val newAddr = SavedAddress(
            id = "addr_${System.currentTimeMillis()}",
            labelAr = "${district.ifBlank { "عنوان جديد" }} — $cleanCity",
            cityAr = cleanCity,
            districtAr = district.ifBlank { "وسط المدينة" },
            streetAr = street.ifBlank { "شارع محمد الخامس" },
            phone = phone.ifBlank { _uiState.value.userPhone },
            isDefault = false,
        )
        _uiState.update {
            it.copy(
                savedAddresses = it.savedAddresses + newAddr,
                snackbarMessage = "تم حفظ العنوان الجديد في $cleanCity",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.insertAddress(newAddr) }
        }
    }

    fun setDefaultAddress(addressId: String) {
        _uiState.update { state ->
            state.copy(
                savedAddresses = state.savedAddresses.map { it.copy(isDefault = it.id == addressId) },
                snackbarMessage = "تم تحديد العنوان الافتراضي للتوصيل",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.setDefaultAddress(addressId) }
        }
    }

    fun addPaymentCard(number: String, expiry: String) {
        val digits = number.filter { it.isDigit() }
        val last4 = if (digits.length >= 4) digits.takeLast(4) else "4512"
        val brand = if (digits.startsWith("5")) "Mastercard" else "Visa"
        val newCard = SavedPaymentCard(
            id = "card_${System.currentTimeMillis()}",
            brand = brand,
            last4 = last4,
            expiry = expiry.ifBlank { "09/29" },
            isPrimary = _uiState.value.savedCards.isEmpty(),
        )
        _uiState.update {
            it.copy(
                savedCards = it.savedCards + newCard,
                snackbarMessage = "تم حفظ البطاقة •••• $last4 بأمان",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.insertPaymentMethod(newCard) }
        }
    }

    fun deletePaymentCard(cardId: String) {
        _uiState.update { state ->
            state.copy(
                savedCards = state.savedCards.filterNot { it.id == cardId },
                snackbarMessage = "تم حذف البطاقة المحفوظة",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.deletePaymentMethod(cardId) }
        }
    }

    fun saveNotificationPrefs(prefs: NotificationPreferences) {
        _uiState.update {
            it.copy(
                notificationPrefs = prefs,
                activeSheet = ActiveSheet.None,
                snackbarMessage = "تم حفظ تفضيلات الإشعارات",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.upsertNotificationPrefs(prefs) }
        }
    }

    fun updateProfileInfo(name: String, phone: String, email: String) {
        _uiState.update {
            it.copy(
                userName = name.ifBlank { it.userName },
                userPhone = phone.ifBlank { it.userPhone },
                userEmail = email.ifBlank { it.userEmail },
                activeSheet = ActiveSheet.None,
                snackbarMessage = "تم تحديث معلومات حسابك بنجاح",
            )
        }
        persistCache()
        if (supabase.currentSession != null) {
            val s = _uiState.value
            viewModelScope.launch {
                supabase.upsertProfile(s.userName, s.userEmail, s.userPhone, s.userRole, s.selectedRegion)
            }
        }
    }

    fun applyCoupon(code: String) {
        val normalized = code.trim().uppercase(Locale.US)
        _uiState.update { state ->
            val remoteMatch = state.availableCoupons.firstOrNull { it.code.equals(normalized, ignoreCase = true) }
            val fallbackMatch = state.availableCoupons.isEmpty() && (normalized == "FELLAH20" || normalized == "FREESHIP")
            if (remoteMatch != null || fallbackMatch) {
                state.copy(
                    appliedCouponCode = normalized,
                    snackbarMessage = "تم تفعيل كوبون الخصم $normalized بنجاح!",
                )
            } else {
                val hint = if (state.availableCoupons.isNotEmpty()) {
                    state.availableCoupons.joinToString(" أو ") { it.code }
                } else {
                    "FELLAH20 أو FREESHIP"
                }
                state.copy(snackbarMessage = "كود الخصم غير صالح. جرب $hint")
            }
        }
        persistCache()
    }

    fun saveGeneralSettings(lang: String, darkMode: Boolean, soundEnabled: Boolean) {
        _uiState.update {
            it.copy(
                selectedLanguage = lang,
                darkModeEnabled = darkMode,
                notificationSoundEnabled = soundEnabled,
                activeSheet = ActiveSheet.None,
                snackbarMessage = "تم حفظ الإعدادات ($lang)",
            )
        }
        persistCache()
    }

    fun updateCropPriceStock(productId: String, newPrice: Double, newStockKg: Int) {
        val safePrice = newPrice.coerceAtLeast(1.0)
        val safeStock = newStockKg.coerceAtLeast(0)
        _uiState.update { state ->
            state.copy(
                products = state.products.map {
                    if (it.id == productId) it.copy(priceMad = safePrice, stockKg = safeStock) else it
                },
                activeSheet = ActiveSheet.None,
                snackbarMessage = "تم تحديث السعر والكمية بنجاح",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.updateProductPriceStock(productId, safePrice, safeStock) }
        }
    }

    fun promoteCrop(productName: String, days: Int, costMad: Double) {
        _uiState.update { state ->
            val canPay = state.walletBalanceMad >= costMad
            if (!canPay) {
                return@update state.copy(snackbarMessage = "الرصيد غير كافٍ لتفعيل الترويج")
            }
            val tx = WalletTransaction(
                "promo_${System.currentTimeMillis()}",
                "ترويج محصول «$productName» ($days أيام)",
                "اليوم • الآن",
                costMad,
                false,
                "مكتمل",
            )
            state.copy(
                walletBalanceMad = state.walletBalanceMad - costMad,
                walletTransactions = listOf(tx) + state.walletTransactions,
                activeSheet = ActiveSheet.None,
                snackbarMessage = "تم تفعيل ترويج «$productName» لمدة $days أيام",
            )
        }
    }

    fun deleteCrop(productId: String) {
        _uiState.update { state ->
            state.copy(
                products = state.products.filterNot { it.id == productId },
                activeSheet = ActiveSheet.None,
                snackbarMessage = "تم حذف المحصول من قائمة السوق",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.deleteProduct(productId) }
        }
    }

    fun toggleCropPaused(productId: String) {
        var nextPaused = false
        var cropName = ""
        _uiState.update { state ->
            state.copy(
                products = state.products.map { p ->
                    if (p.id == productId) {
                        nextPaused = !p.isPaused
                        cropName = p.nameAr
                        p.copy(isPaused = nextPaused)
                    } else p
                },
                snackbarMessage = if (nextPaused) "تم إيقاف عرض «$cropName» مؤقتاً" else "تم إعادة تفعيل «$cropName» في السوق",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.updateProductPaused(productId, nextPaused) }
        }
    }

    fun acceptIncomingOrder(orderId: String) {
        _uiState.update { state ->
            state.copy(
                incomingOrders = state.incomingOrders.map {
                    if (it.id == orderId) it.copy(stage = FarmerOrderStage.PREPARING) else it
                },
                snackbarMessage = "تم قبول الطلب $orderId ونقله إلى «قيد التجهيز»",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.updateOrderFarmerStage(orderId, FarmerOrderStage.PREPARING) }
        }
    }

    fun rejectIncomingOrder(orderId: String, reason: String) {
        val cleanReason = reason.trim().ifBlank { "عدم توفر الكمية حالياً" }
        _uiState.update { state ->
            state.copy(
                incomingOrders = state.incomingOrders.map {
                    if (it.id == orderId) it.copy(stage = FarmerOrderStage.REJECTED, rejectReason = cleanReason) else it
                },
                snackbarMessage = "تم رفض الطلب $orderId ($cleanReason)",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.updateOrderFarmerStage(orderId, FarmerOrderStage.REJECTED, cleanReason) }
        }
    }

    fun requestTransportForOrder(order: IncomingOrder, feeMad: Double) {
        val safeFee = feeMad.coerceAtLeast(50.0)
        val shp = ShipmentTask(
            id = "shp_${System.currentTimeMillis()}",
            orderId = order.id,
            pickupRegion = _uiState.value.selectedRegion,
            dropoffAddress = order.locationAr,
            cargoSummary = order.itemsSummaryAr,
            estimatedWeightKg = order.estimatedWeightKg,
            feeMad = safeFee,
            status = "OPEN",
        )
        _uiState.update { state ->
            state.copy(
                shipments = listOf(shp) + state.shipments,
                incomingOrders = state.incomingOrders.map {
                    if (it.id == order.id) {
                        it.copy(
                            stage = FarmerOrderStage.WAITING_TRANSPORT,
                            shipmentNoteAr = "تم إرسال طلب شحن إلى أصحاب النقل • ${formatMad(safeFee)}",
                        )
                    } else it
                },
                snackbarMessage = "تم إرسال طلب نقل للطلب ${order.id} إلى أصحاب النقل",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch {
                supabase.insertShipment(shp)
                supabase.updateOrderFarmerStage(order.id, FarmerOrderStage.WAITING_TRANSPORT)
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        _uiState.update { it.copy(darkModeEnabled = enabled) }
        persistCache()
    }

    fun setInstantOrderNotifs(enabled: Boolean) {
        _uiState.update {
            it.copy(
                instantOrderNotifsEnabled = enabled,
                snackbarMessage = if (enabled) "تم تفعيل إشعارات الطلبات الفورية" else "تم إيقاف إشعارات الطلبات الفورية",
            )
        }
        if (supabase.currentSession != null) {
            val prefs = _uiState.value.notificationPrefs.copy(orderUpdates = enabled)
            _uiState.update { it.copy(notificationPrefs = prefs) }
            viewModelScope.launch { supabase.upsertNotificationPrefs(prefs) }
        }
    }

    fun setSelectedWarehouse(warehouseName: String) {
        _uiState.update {
            it.copy(
                selectedWarehouseAr = warehouseName,
                activeSheet = ActiveSheet.None,
                snackbarMessage = "تم اعتماد $warehouseName كمخزن للتسليم",
            )
        }
    }

    fun submitTenderBid(pricePerKg: String, quantityText: String) {
        val numericPrice = pricePerKg.trim().replace(",", ".").toDoubleOrNull() ?: 4.5
        _uiState.update {
            it.copy(
                activeSheet = ActiveSheet.None,
                snackbarMessage = "تم إرسال عرضك ($pricePerKg درهم/كغ • $quantityText)",
            )
        }
        if (supabase.currentSession != null) {
            val s = _uiState.value
            viewModelScope.launch {
                supabase.insertTenderBid(
                    tenderId = "TQ-710",
                    pricePerKg = numericPrice,
                    quantityNote = quantityText,
                    bidderName = s.userName,
                    regionAr = s.selectedRegion,
                )
            }
        }
    }

    fun submitClauseEdit(clauseName: String, details: String) {
        _uiState.update {
            it.copy(
                activeSheet = ActiveSheet.None,
                snackbarMessage = "تم إرسال طلب تعديل بند «$clauseName» للمراجعة",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch {
                supabase.insertContractClauseEdit("AGR-2026-8942", clauseName, details)
            }
        }
    }

    fun toggleFollowSeller(sellerName: String) {
        var nowFollowing = false
        _uiState.update { state ->
            val next = if (sellerName in state.followedSellers) {
                state.followedSellers - sellerName
            } else {
                state.followedSellers + sellerName
            }
            nowFollowing = sellerName in next
            state.copy(
                followedSellers = next,
                snackbarMessage = if (nowFollowing) "أصبحت تتابع $sellerName" else "تم إلغاء متابعة $sellerName",
            )
        }
        persistCache()
    }

    fun setAvatarUri(uri: String) {
        _uiState.update {
            it.copy(
                avatarUri = uri,
                snackbarMessage = "تم تحديث صورة الملف الشخصي محلياً",
            )
        }
        persistCache()
    }

    fun setRememberMe(enabled: Boolean) {
        _uiState.update { it.copy(rememberMe = enabled) }
        persistCache()
    }

    fun recordAdminDecision(category: String, title: String, detail: String, resolved: Boolean) {
        var matchedAlertId: String? = null
        _uiState.update { state ->
            val existing = state.adminAlerts.firstOrNull { it.categoryAr == category && !it.resolved }
            val updatedAlerts = if (existing != null) {
                matchedAlertId = existing.id
                state.adminAlerts.map {
                    if (it.id == existing.id) it.copy(resolved = resolved, detailAr = detail) else it
                }
            } else {
                listOf(
                    AdminAlert(
                        id = "adm_${System.currentTimeMillis()}",
                        titleAr = title,
                        detailAr = detail,
                        categoryAr = category,
                        severityHigh = !resolved,
                        resolved = resolved,
                    )
                ) + state.adminAlerts
            }
            state.copy(adminAlerts = updatedAlerts)
        }
        matchedAlertId?.let { alertId ->
            if (resolved && supabase.currentSession != null) {
                viewModelScope.launch { supabase.resolveAdminAlert(alertId) }
            }
        }
    }

    fun sendSupportAttachment(fileName: String, localUri: String?) {
        val msg = ChatMessage(
            id = "att_${System.currentTimeMillis()}",
            senderName = "أنت",
            text = "[مرفق] $fileName",
            timeLabel = "الآن",
            isFromUser = true,
        )
        _uiState.update { state ->
            state.copy(
                chatMessages = state.chatMessages + msg,
                activeSheet = ActiveSheet.None,
                snackbarMessage = "تم إرفاق «$fileName» داخل محادثة الدعم",
            )
        }
        if (supabase.currentSession != null) {
            val remoteUrl = localUri?.takeIf { it.startsWith("https://") }
            viewModelScope.launch { supabase.insertSupportMessage(msg, attachmentUrl = remoteUrl) }
        }
    }

    // ------------------------------------------------------------------------
    // Transporter Platform Actions
    // ------------------------------------------------------------------------

    fun toggleTransporterAvailability() {
        _uiState.update { state ->
            val next = !state.transporterAvailable
            state.copy(
                transporterAvailable = next,
                snackbarMessage = if (next) "أنت الآن متاح لاستقبال مهام النقل" else "تم تحويل حالتك إلى مشغول حالياً",
            )
        }
    }

    fun openTransporterTask(job: TransporterJob) {
        _uiState.update { it.copy(selectedTransporterJobId = job.id) }
        navigateTo(FellahScreen.TRANSPORTER_TASK_DETAILS)
    }

    fun openTransporterTripExecution(job: TransporterJob) {
        _uiState.update {
            it.copy(
                selectedTransporterJobId = job.id,
                activeTrackedTripId = job.id,
            )
        }
        navigateTo(FellahScreen.TRANSPORTER_TRIP_EXECUTION)
    }

    fun openTransporterTripOnMap(job: TransporterJob) {
        _uiState.update {
            it.copy(
                activeTrackedTripId = job.id,
                selectedTransporterJobId = job.id,
            )
        }
        switchTab(FellahScreen.TRANSPORTER_MAP)
    }

    fun acceptTransporterTask(jobId: String, openTripsAfter: Boolean = true) {
        var acceptedSupabaseId: String? = null
        var acceptedFee = 0.0
        _uiState.update { state ->
            val updated = state.transporterJobs.map { j ->
                if (j.id == jobId) {
                    acceptedSupabaseId = j.supabaseShipmentId
                    acceptedFee = j.feeMad
                    j.copy(
                        status = TransporterTripStatus.BOOKED,
                        executionStep = 0,
                        pickupScheduleLabel = "محجوزة — التحميل ${j.pickupScheduleLabel}",
                    )
                } else j
            }
            state.copy(
                transporterJobs = updated,
                selectedTransporterJobId = jobId,
                activeTrackedTripId = jobId,
                transporterPendingBalanceMad = state.transporterPendingBalanceMad + acceptedFee,
                snackbarMessage = "تم قبول المهمة $jobId وإشعار الفلاح والتاجر فوراً",
            )
        }
        acceptedSupabaseId?.let { shpId ->
            if (supabase.currentSession != null) {
                viewModelScope.launch { supabase.acceptTransporterShipment(shpId) }
            }
        }
        if (openTripsAfter) {
            switchTab(FellahScreen.TRANSPORTER_TRIPS)
        }
    }

    fun startBookedTrip(jobId: String) {
        var shpId: String? = null
        _uiState.update { state ->
            val updated = state.transporterJobs.map { j ->
                if (j.id == jobId) {
                    shpId = j.supabaseShipmentId
                    j.copy(
                        status = TransporterTripStatus.LOADING,
                        executionStep = 1,
                    )
                } else j
            }
            state.copy(
                transporterJobs = updated,
                selectedTransporterJobId = jobId,
                activeTrackedTripId = jobId,
                snackbarMessage = "بدأت تنفيذ الرحلة $jobId — تم تحديث المرحلة إلى «وصلت للضيعة»",
            )
        }
        shpId?.let { id ->
            if (supabase.currentSession != null) {
                viewModelScope.launch { supabase.updateTransporterShipmentStage(id, "ASSIGNED") }
            }
        }
        navigateTo(FellahScreen.TRANSPORTER_TRIP_EXECUTION)
    }

    fun advanceTripExecutionStep(jobId: String) {
        val currentJob = _uiState.value.transporterJobs.firstOrNull { it.id == jobId } ?: return
        val currentStep = currentJob.executionStep.coerceIn(0, 4)
        if (currentStep >= 4) {
            _uiState.update { it.copy(selectedTransporterJobId = jobId) }
            navigateTo(FellahScreen.TRANSPORTER_POD)
            return
        }
        val nextStep = currentStep + 1
        val nextStatus = when (nextStep) {
            1 -> TransporterTripStatus.LOADING
            2 -> TransporterTripStatus.LOADING
            3, 4 -> TransporterTripStatus.IN_TRANSIT
            else -> TransporterTripStatus.COMPLETED
        }
        val progressFraction = when (nextStep) {
            1 -> 0.05
            2 -> 0.15
            3 -> 0.65
            else -> 0.95
        }
        val nextLat = currentJob.originLat + (currentJob.destLat - currentJob.originLat) * progressFraction
        val nextLng = currentJob.originLng + (currentJob.destLng - currentJob.originLng) * progressFraction
        val nextRemaining = ((1.0 - progressFraction) * currentJob.distanceKm).toInt().coerceAtLeast(5)
        val stepLabel = TransporterExecutionStep.entries.first { it.stepNumber == nextStep }.titleAr

        _uiState.update { state ->
            state.copy(
                transporterJobs = state.transporterJobs.map { j ->
                    if (j.id == jobId) {
                        j.copy(
                            status = nextStatus,
                            executionStep = nextStep,
                            currentLat = nextLat,
                            currentLng = nextLng,
                            remainingKm = nextRemaining,
                            speedKmh = if (nextStep == 3) 82 else if (nextStep == 4) 15 else 0,
                        )
                    } else j
                },
                snackbarMessage = "تم تحديث الحالة إلى «$stepLabel» وإشعار التاجر والفلاح",
            )
        }
        val supabaseStatus = when (nextStep) {
            1 -> "ASSIGNED"
            2 -> "PICKED_UP"
            3, 4 -> "IN_TRANSIT"
            else -> "DELIVERED"
        }
        currentJob.supabaseShipmentId?.let { id ->
            if (supabase.currentSession != null) {
                viewModelScope.launch {
                    supabase.updateTransporterShipmentStage(id, supabaseStatus, lat = nextLat, lng = nextLng)
                }
            }
        }
    }

    fun submitTransporterPod(
        jobId: String,
        code: String,
        recipientName: String,
        notes: String,
        loadingPhotoUri: String?,
        deliveryPhotoUri: String?,
    ) {
        val cleanCode = code.trim()
        if (cleanCode.length < 4) {
            showMessage("أدخل رمز تأكيد التسليم المكوّن من 4 أرقام")
            return
        }
        val job = _uiState.value.transporterJobs.firstOrNull { it.id == jobId } ?: return
        _uiState.update { state ->
            val updated = state.transporterJobs.map { j ->
                if (j.id == jobId) {
                    j.copy(
                        status = TransporterTripStatus.COMPLETED,
                        executionStep = 5,
                        remainingKm = 0,
                        currentLat = j.destLat,
                        currentLng = j.destLng,
                        speedKmh = 0,
                        completedDateLabel = "اليوم • الآن",
                        podCode = cleanCode,
                        recipientName = recipientName.ifBlank { j.recipientName },
                        podNotes = notes,
                        loadingPhotoUri = loadingPhotoUri ?: j.loadingPhotoUri,
                        deliveryPhotoUri = deliveryPhotoUri ?: j.deliveryPhotoUri,
                    )
                } else j
            }
            val creditTx = WalletTransaction(
                id = "ttx_${System.currentTimeMillis()}",
                titleAr = "رحلة ${job.id} (${job.originTitleAr} ← ${job.destinationTitleAr})",
                dateAr = "مكتملة • اليوم",
                amountMad = job.feeMad,
                isCredit = true,
                statusAr = "مكتملة",
            )
            state.copy(
                transporterJobs = updated,
                transporterWalletBalanceMad = state.transporterWalletBalanceMad + job.feeMad,
                transporterPendingBalanceMad = (state.transporterPendingBalanceMad - job.feeMad).coerceAtLeast(0.0),
                transporterWalletTransactions = listOf(creditTx) + state.transporterWalletTransactions,
                snackbarMessage = "تم تأكيد التسليم (POD) وتحرير ${formatMad(job.feeMad)} إلى محفظتك",
            )
        }
        job.supabaseShipmentId?.let { id ->
            if (supabase.currentSession != null) {
                viewModelScope.launch {
                    supabase.updateTransporterShipmentStage(
                        shipmentId = id,
                        supabaseStatus = "DELIVERED",
                        lat = job.destLat,
                        lng = job.destLng,
                        proofPhotoUrl = deliveryPhotoUri?.takeIf { it.startsWith("https://") },
                    )
                }
            }
        }
        switchTab(FellahScreen.TRANSPORTER_WALLET)
    }

    fun requestTransporterWithdrawal(amountMad: Double): Boolean {
        val current = _uiState.value.transporterWalletBalanceMad
        if (amountMad < 100.0) {
            showMessage("الحد الأدنى للسحب البنكي هو 100 درهم")
            return false
        }
        if (amountMad > current) {
            showMessage("المبلغ المطلوب يتجاوز الرصيد المتاح (${formatMad(current)})")
            return false
        }
        _uiState.update { state ->
            val tx = WalletTransaction(
                id = "twd_${System.currentTimeMillis()}",
                titleAr = "تحويل بنكي (التجاري وفابنك)",
                dateAr = "قيد المعالجة • الآن",
                amountMad = amountMad,
                isCredit = false,
                statusAr = "تم الصرف",
            )
            state.copy(
                transporterWalletBalanceMad = (state.transporterWalletBalanceMad - amountMad).coerceAtLeast(0.0),
                transporterWalletTransactions = listOf(tx) + state.transporterWalletTransactions,
                snackbarMessage = "تم إرسال طلب سحب ${formatMad(amountMad)} إلى حسابك البنكي",
            )
        }
        return true
    }

    fun saveVehicleProfile(
        vehicleType: String,
        maxCapacity: String,
        plateNumber: String,
        coveredRegions: List<String>,
    ) {
        _uiState.update { state ->
            state.copy(
                vehicleProfile = state.vehicleProfile.copy(
                    vehicleType = vehicleType.ifBlank { state.vehicleProfile.vehicleType },
                    maxCapacity = maxCapacity.ifBlank { state.vehicleProfile.maxCapacity },
                    plateNumber = plateNumber.ifBlank { state.vehicleProfile.plateNumber },
                    coveredRegions = if (coveredRegions.isEmpty()) state.vehicleProfile.coveredRegions else coveredRegions,
                ),
                snackbarMessage = "تم حفظ تحديثات المركبة والمناطق بنجاح",
            )
        }
        navigateBack()
    }

    fun submitTransporterIncident(
        tripId: String,
        categoryAr: String,
        description: String,
        photoUri: String? = null,
    ) {
        val cleanDesc = description.trim()
        if (cleanDesc.isBlank()) {
            showMessage("يرجى كتابة وصف مختصر للحالة الميدانية")
            return
        }
        val report = FieldIncidentReport(
            id = "inc_${System.currentTimeMillis()}",
            tripId = tripId,
            categoryAr = categoryAr,
            description = cleanDesc,
            photoUri = photoUri,
            timeLabel = "الآن",
        )
        _uiState.update { state ->
            state.copy(
                incidentReports = listOf(report) + state.incidentReports,
                snackbarMessage = "تم إرسال البلاغ الميداني ($categoryAr) إلى الدعم اللوجستي",
            )
        }
    }

    fun syncLiveGpsStepOnMap(jobId: String) {
        val job = _uiState.value.transporterJobs.firstOrNull { it.id == jobId } ?: return
        val nextLat = (job.currentLat + (job.destLat - job.currentLat) * 0.15)
        val nextLng = (job.currentLng + (job.destLng - job.currentLng) * 0.15)
        val nextRemaining = (job.remainingKm - 15).coerceAtLeast(10)
        _uiState.update { state ->
            state.copy(
                transporterJobs = state.transporterJobs.map {
                    if (it.id == jobId) {
                        it.copy(
                            currentLat = nextLat,
                            currentLng = nextLng,
                            remainingKm = nextRemaining,
                        )
                    } else it
                },
                snackbarMessage = "تم بث الإحداثيات الحية إلى الفلاح والتاجر عبر Supabase",
            )
        }
        job.supabaseShipmentId?.let { id ->
            if (supabase.currentSession != null) {
                viewModelScope.launch {
                    supabase.updateTransporterShipmentStage(id, "IN_TRANSIT", lat = nextLat, lng = nextLng)
                }
            }
        }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}

fun formatMad(amount: Double): String {
    return if (amount % 1.0 == 0.0) {
        "${amount.toInt()} د.م"
    } else {
        String.format(Locale.US, "%.2f د.م", amount)
    }
}
