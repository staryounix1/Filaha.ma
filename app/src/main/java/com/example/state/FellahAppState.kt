package com.example.state

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CachedPrefsPayload
import com.example.data.CachedWeatherSnapshot
import com.example.data.FellahOfflineCache
import com.example.data.FellahSampleData
import com.example.data.FellahWeatherRepository
import com.example.data.supabase.SupabaseConfig
import com.example.data.supabase.SupabaseRealtimeClient
import com.example.data.supabase.SupabaseRepository
import com.example.data.supabase.SupabaseResult
import com.example.model.*
import com.example.util.readAndCompressImageBytes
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
    val googleAuthStageText: String? = null,
    val suppressAutoOneTap: Boolean = false,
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
    val hasLiveCloudData: Boolean = false,
    val productionModeOnly: Boolean = false,
    val isAdminAccount: Boolean = false,
    val adminLoginLoading: Boolean = false,
    val adminLoginError: String? = null,
    val adminLoginLockoutSecondsLeft: Int = 0,
    val adminPendingVerifications: List<AdminVerificationItem> = defaultSampleAdminVerifications(),
    val adminPendingWithdrawals: List<PendingWithdrawalAdminItem> = defaultSampleAdminWithdrawals(),
    val pendingOutboxCount: Int = 0,
    val verificationStatus: VerificationStatus = VerificationStatus.UNVERIFIED,
    val verificationSubmissions: List<VerificationSubmission> = emptyList(),
    val isSubmittingVerification: Boolean = false,
    val directMessages: List<DirectChatMessage> = defaultSampleDirectMessages(),
    val activeChatThreadId: String = "thread_trader_1",
    val otpCodeSent: Boolean = false,
    val realtimeConnected: Boolean = false,
    val wholesalePrices: List<WholesalePriceEntry> = defaultSampleWholesalePrices(),
    val coldStorageHubs: List<ColdStorageHub> = defaultSampleColdStorageHubs(),
    val coldStorageBookings: List<ColdStorageBooking> = emptyList(),
    val escrowDisputes: List<EscrowDispute> = defaultSampleDisputes(),
    val mutualRatings: List<MutualRating> = emptyList(),
    val groupInputDeals: List<GroupInputDeal> = defaultSampleGroupInputDeals(),
    val preHarvestContracts: List<PreHarvestContract> = defaultSamplePreHarvestContracts(),
    val machineryListings: List<MachineryListing> = defaultSampleMachineryListings(),
    val machineryBookings: List<MachineryBooking> = emptyList(),
    val flashAuctions: List<FlashAuction> = defaultSampleFlashAuctions(),
    val annualProfitLines: List<CropProfitLine> = defaultSampleAnnualProfitLines(),
    val referralSummary: ReferralSummary = ReferralSummary(),
    val simpleVoiceModeEnabled: Boolean = false,
    val adminManagedUsers: List<AdminManagedUser> = defaultSampleAdminUsers(),
    val adminFeatureFlags: AdminFeatureFlags = AdminFeatureFlags(),
    val adminFeeConfig: AdminFeeConfig = AdminFeeConfig(),
    val adminAuditLog: List<AdminAuditEntry> = defaultSampleAdminAuditLog(),
    val currentUserAccountStatus: AdminUserAccountStatus = AdminUserAccountStatus.ACTIVE,
    val currentUserStatusReasonAr: String = "",
    val selectedNationalRegion: String = MoroccanRegions.ALL,
    val snackbarMessage: String? = null,
) {
    val isLiveCloudSession: Boolean
        get() = isLoggedIn && authUserId != null && !isOffline && supabaseConfigured

    val isRoleLocked: Boolean
        get() = productionModeOnly && isLoggedIn && authUserId != null && !isAdminAccount

    val visibleOrders: List<FellahOrder>
        get() = if (productionModeOnly) orders.filterNot { it.id in SAMPLE_ORDER_IDS } else orders

    val visibleIncomingOrders: List<IncomingOrder>
        get() = if (productionModeOnly) incomingOrders.filterNot { it.id in SAMPLE_INCOMING_IDS } else incomingOrders

    val visibleTransporterJobs: List<TransporterJob>
        get() = if (productionModeOnly) transporterJobs.filterNot { it.id in SAMPLE_JOB_IDS } else transporterJobs

    val visibleWalletTransactions: List<WalletTransaction>
        get() = if (productionModeOnly) walletTransactions.filterNot { it.id in SAMPLE_FARMER_TX_IDS } else walletTransactions

    val visibleTransporterWalletTransactions: List<WalletTransaction>
        get() = if (productionModeOnly) transporterWalletTransactions.filterNot { it.id in SAMPLE_TRANSPORTER_TX_IDS } else transporterWalletTransactions

    val effectiveFarmerWalletBalanceMad: Double
        get() = if (productionModeOnly) {
            visibleWalletTransactions.sumOf { if (it.isCredit) it.amountMad else -it.amountMad }.coerceAtLeast(0.0)
        } else {
            walletBalanceMad
        }

    val effectiveTransporterWalletBalanceMad: Double
        get() = if (productionModeOnly) {
            visibleTransporterWalletTransactions.sumOf { if (it.isCredit) it.amountMad else -it.amountMad }.coerceAtLeast(0.0)
        } else {
            transporterWalletBalanceMad
        }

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
    val newIncomingOrdersCount: Int get() = visibleIncomingOrders.count { it.stage == FarmerOrderStage.NEW }
    val pendingDirectOffersCount: Int get() = directMessages.count { it.offerStatus == PriceOfferStatus.PENDING }
    val activeTransporterTripsCount: Int
        get() = visibleTransporterJobs.count {
            it.status in setOf(
                TransporterTripStatus.IN_TRANSIT,
                TransporterTripStatus.BOOKED,
                TransporterTripStatus.LOADING,
            )
        }
    val selectedTransporterJob: TransporterJob
        get() = visibleTransporterJobs.firstOrNull { it.id == selectedTransporterJobId }
            ?: visibleTransporterJobs.firstOrNull()
            ?: transporterJobs.first()
    val activeTrackedTrip: TransporterJob
        get() = visibleTransporterJobs.firstOrNull { it.id == activeTrackedTripId }
            ?: visibleTransporterJobs.firstOrNull { it.status == TransporterTripStatus.IN_TRANSIT }
            ?: visibleTransporterJobs.firstOrNull()
            ?: transporterJobs.first()

    companion object {
        val SAMPLE_ORDER_IDS = setOf("#FM-20261123", "#FM-20261120", "#FM-20261015", "#FM-20260930")
        val SAMPLE_INCOMING_IDS = setOf("#ORD-8842", "#ORD-8839", "#ORD-8831", "#ORD-8824", "#ORD-8810")
        val SAMPLE_JOB_IDS = setOf("#TRN-4092", "#TRN-4095", "#TRN-4099", "#TRP-9041", "#TRP-9044", "#TRP-9038", "#TRP-9032")
        val SAMPLE_FARMER_TX_IDS = setOf("t1", "t2", "t3", "t4")
        val SAMPLE_TRANSPORTER_TX_IDS = setOf("ttx_1", "ttx_2", "ttx_3")
    }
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

private fun defaultSampleDirectMessages(): List<DirectChatMessage> = listOf(
    DirectChatMessage(
        id = "dm_1",
        threadId = "thread_trader_1",
        threadType = ChatThreadType.TRADER,
        partnerName = "شركة الأطلس للخضر (البيضاء)",
        partnerPhone = "+212612345678",
        senderName = "شركة الأطلس للخضر",
        text = "السلام عليكم، واش الطماطم الدائرية جاهزة للجني غداً صباحاً؟",
        timeLabel = "10:15",
        isFromMe = false,
    ),
    DirectChatMessage(
        id = "dm_2",
        threadId = "thread_trader_1",
        threadType = ChatThreadType.TRADER,
        partnerName = "شركة الأطلس للخضر (البيضاء)",
        partnerPhone = "+212612345678",
        senderName = "شركة الأطلس للخضر",
        text = "نطلب 1,200 كغ بسعر تفاوضي 3.80 د.م / كغ مع الكاجوات الفلاحية.",
        timeLabel = "10:18",
        isFromMe = false,
        productId = "p_tomato",
        productNameAr = "طماطم دائرية ممتازة",
        offerPriceMad = 3.80,
        offerQty = 1200,
        offerUnit = "كغ",
        offerStatus = PriceOfferStatus.PENDING,
    ),
    DirectChatMessage(
        id = "dm_3",
        threadId = "thread_transporter_1",
        threadType = ChatThreadType.TRANSPORTER,
        partnerName = "يوسف الإدريسي (شاحنة مبردة)",
        partnerPhone = "+212661208419",
        senderName = "يوسف الإدريسي",
        text = "وصلت قريباً لضيعات أولاد تايمة لتحميل 40 صندوقاً نحو الدار البيضاء.",
        timeLabel = "11:05",
        isFromMe = false,
    ),
    DirectChatMessage(
        id = "dm_4",
        threadId = "thread_support_1",
        threadType = ChatThreadType.SUPPORT,
        partnerName = "سلمى التازي — دعم فلاح ماركت",
        partnerPhone = "+212522481020",
        senderName = "سلمى التازي",
        text = "مرحباً بك! فريق الوساطة والضمان المالي رهن إشارتك في أي وقت.",
        timeLabel = "09:30",
        isFromMe = false,
    ),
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
        msg.contains("nonce") ->
            "فشل التحقق من nonce بين Google وSupabase: تأكد من تحديث Supabase وإعداد مزوّد Google بشكل صحيح. ($raw)"
        msg.contains("unacceptable audience") || msg.contains("invalid audience") ->
            "معرّف Google Client ID لا يطابق إعدادات Supabase: أدخل نفس Web Client ID في الجهتين. ($raw)"
        msg.contains("provider is not enabled") || msg.contains("unsupported provider") ->
            "مزوّد Google غير مفعّل في لوحة Supabase (Authentication → Providers → Google)."
        msg.contains("bad_id_token") || msg.contains("id_token") ->
            "رفض خادم Supabase رمز Google ID Token: تحقق من Web Client ID وإعدادات مزوّد Google. ($raw)"
        else -> raw.ifBlank { "حدث خطأ غير متوقع أثناء المصادقة. حاول مرة أخرى." }
    }
}

class FellahViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(FellahUiState())
    val uiState: StateFlow<FellahUiState> = _uiState.asStateFlow()

    private var offlineCache: FellahOfflineCache? = null
    private val supabase = SupabaseRepository()
    private val realtimeClient = SupabaseRealtimeClient()
    private val notifiedEventKeys = mutableSetOf<String>()
    private var hasCompletedInitialSync = false

    init {
        viewModelScope.launch {
            realtimeClient.isConnected.collect { connected ->
                _uiState.update { it.copy(realtimeConnected = connected) }
            }
        }
        viewModelScope.launch {
            realtimeClient.events.collect { _ ->
                if (_uiState.value.isLoggedIn && !_uiState.value.isOffline) {
                    syncFromSupabaseIfConfigured(showFeedback = false)
                }
            }
        }
    }

    override fun onCleared() {
        realtimeClient.disconnect()
        super.onCleared()
    }

    fun startRealtimeIfAuthenticated() {
        val token = supabase.currentSession?.accessToken
        if (!token.isNullOrBlank() && supabase.isConfigured && !_uiState.value.isOffline) {
            realtimeClient.connect(token)
        } else {
            realtimeClient.disconnect()
        }
    }

    fun syncFromSupabaseIfConfigured(showFeedback: Boolean = false, context: Context? = null) {
        if (!supabase.isConfigured) {
            val reason = SupabaseConfig.missingConfigReasonAr ?: "بانتظار إعداد مفاتيح Supabase"
            _uiState.update {
                it.copy(
                    supabaseConfigured = false,
                    supabaseStatusText = reason,
                )
            }
            if (showFeedback) {
                showMessage("$reason — تأكد من إضافتها في GitHub Secrets وإعادة البناء")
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
            // Public platform settings, growth catalogs & wholesale/cold storage (loaded for all users)
            when (val cfgRes = supabase.fetchPlatformSettings()) {
                is SupabaseResult.Success -> {
                    _uiState.update { st ->
                        st.copy(
                            adminFeatureFlags = cfgRes.data.featureFlags,
                            adminFeeConfig = cfgRes.data.feeConfig,
                        )
                    }
                    syncedAny = true
                }
                else -> Unit
            }
            when (val dealsRes = supabase.fetchGroupInputDeals()) {
                is SupabaseResult.Success -> if (dealsRes.data.isNotEmpty()) {
                    _uiState.update { it.copy(groupInputDeals = dealsRes.data) }
                    syncedAny = true
                }
                else -> Unit
            }
            when (val contractsRes = supabase.fetchPreHarvestContracts()) {
                is SupabaseResult.Success -> if (contractsRes.data.isNotEmpty()) {
                    _uiState.update { it.copy(preHarvestContracts = contractsRes.data) }
                    syncedAny = true
                }
                else -> Unit
            }
            when (val machRes = supabase.fetchMachineryListings()) {
                is SupabaseResult.Success -> if (machRes.data.isNotEmpty()) {
                    _uiState.update { it.copy(machineryListings = machRes.data) }
                    syncedAny = true
                }
                else -> Unit
            }
            when (val aucRes = supabase.fetchFlashAuctions()) {
                is SupabaseResult.Success -> if (aucRes.data.isNotEmpty()) {
                    _uiState.update { it.copy(flashAuctions = aucRes.data) }
                    syncedAny = true
                }
                else -> Unit
            }
            when (val wpRes = supabase.fetchWholesalePrices()) {
                is SupabaseResult.Success -> if (wpRes.data.isNotEmpty()) {
                    _uiState.update { it.copy(wholesalePrices = wpRes.data) }
                    syncedAny = true
                }
                else -> Unit
            }
            when (val hubRes = supabase.fetchColdStorageHubs()) {
                is SupabaseResult.Success -> if (hubRes.data.isNotEmpty()) {
                    _uiState.update { it.copy(coldStorageHubs = hubRes.data) }
                    syncedAny = true
                }
                else -> Unit
            }
            if (supabase.currentSession != null) {
                val prevOrderStatuses = _uiState.value.orders.associate { it.id to it.status }
                val prevIncomingIds = _uiState.value.incomingOrders.map { it.id }.toSet()
                val prevOpenShipmentIds = _uiState.value.shipments.filter { it.status == "OPEN" }.map { it.id }.toSet()

                when (val metaRes = supabase.fetchProfileAccountMeta()) {
                    is SupabaseResult.Success -> {
                        val meta = metaRes.data
                        val resolvedProfileRole = UserRole.fromBackend(meta.backendRole)
                        _uiState.update { st ->
                            st.copy(
                                isAdminAccount = meta.isAdmin,
                                userRole = if (!meta.isAdmin && resolvedProfileRole != null) resolvedProfileRole else st.userRole,
                                verificationStatus = meta.verificationStatus,
                                currentUserAccountStatus = meta.accountStatus,
                                currentUserStatusReasonAr = meta.statusReasonAr,
                                vehicleProfile = st.vehicleProfile.copy(isVerified = meta.verificationStatus == VerificationStatus.VERIFIED),
                            )
                        }
                        syncedAny = true
                    }
                    else -> Unit
                }
                when (val mbRes = supabase.fetchMachineryBookings()) {
                    is SupabaseResult.Success -> if (mbRes.data.isNotEmpty()) {
                        val titleById = _uiState.value.machineryListings.associate { it.id to it.titleAr }
                        _uiState.update { st ->
                            st.copy(
                                machineryBookings = mbRes.data.map { b ->
                                    b.copy(listingTitleAr = titleById[b.listingId] ?: b.listingTitleAr)
                                }
                            )
                        }
                    }
                    else -> Unit
                }
                if (_uiState.value.isAdminAccount) {
                    when (val admVerRes = supabase.fetchAdminVerifications()) {
                        is SupabaseResult.Success -> _uiState.update { it.copy(adminPendingVerifications = admVerRes.data) }
                        else -> Unit
                    }
                    when (val admWdRes = supabase.fetchAdminPendingWithdrawals()) {
                        is SupabaseResult.Success -> _uiState.update { it.copy(adminPendingWithdrawals = admWdRes.data) }
                        else -> Unit
                    }
                    when (val usersRes = supabase.fetchAdminUsers()) {
                        is SupabaseResult.Success -> if (usersRes.data.isNotEmpty()) {
                            _uiState.update { it.copy(adminManagedUsers = usersRes.data) }
                        }
                        else -> Unit
                    }
                    when (val logsRes = supabase.fetchAdminAuditLogs()) {
                        is SupabaseResult.Success -> if (logsRes.data.isNotEmpty()) {
                            _uiState.update { it.copy(adminAuditLog = logsRes.data) }
                        }
                        else -> Unit
                    }
                }
                when (val subsRes = supabase.fetchVerificationSubmissions()) {
                    is SupabaseResult.Success -> {
                        _uiState.update { st ->
                            val derivedStatus = when {
                                st.verificationStatus == VerificationStatus.VERIFIED -> VerificationStatus.VERIFIED
                                subsRes.data.any { it.status == VerificationStatus.VERIFIED } -> VerificationStatus.VERIFIED
                                subsRes.data.any { it.status == VerificationStatus.PENDING } -> VerificationStatus.PENDING
                                subsRes.data.any { it.status == VerificationStatus.REJECTED } -> VerificationStatus.REJECTED
                                else -> st.verificationStatus
                            }
                            st.copy(
                                verificationSubmissions = subsRes.data,
                                verificationStatus = derivedStatus,
                                vehicleProfile = st.vehicleProfile.copy(isVerified = derivedStatus == VerificationStatus.VERIFIED),
                            )
                        }
                    }
                    else -> Unit
                }
                when (val ordersRes = supabase.fetchOrders()) {
                    is SupabaseResult.Success -> if (ordersRes.data.isNotEmpty()) {
                        _uiState.update { st ->
                            val localPinsById = st.orders.mapNotNull { o -> o.deliveryPin?.let { o.id to it } }.toMap()
                            val mergedOrders = ordersRes.data.map { remote ->
                                if (remote.deliveryPin.isNullOrBlank()) remote.copy(deliveryPin = localPinsById[remote.id]) else remote
                            }
                            st.copy(
                                orders = mergedOrders,
                                trackedOrder = mergedOrders.firstOrNull { it.id == st.trackedOrder.id } ?: mergedOrders.first(),
                            )
                        }
                        if (context != null && _uiState.value.instantOrderNotifsEnabled) {
                            ordersRes.data.forEach { ord ->
                                val prev = prevOrderStatuses[ord.id]
                                val key = "ord_${ord.id}_${ord.status.name}"
                                if (hasCompletedInitialSync && prev != null && prev != ord.status && notifiedEventKeys.add(key)) {
                                    com.example.util.FellahSystemNotifier.notifyEvent(
                                        context = context,
                                        title = "تحديث الطلب ${ord.id}",
                                        body = "الحالة الجديدة: ${ord.status.labelAr}",
                                        notificationId = key.hashCode(),
                                    )
                                } else if (!hasCompletedInitialSync) {
                                    notifiedEventKeys.add(key)
                                }
                            }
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
                    is SupabaseResult.Success -> {
                        if (txRes.data.isNotEmpty()) {
                            val serverBalance = supabase.computeServerWalletBalance(txRes.data)
                            _uiState.update { state ->
                                if (state.userRole == UserRole.TRANSPORTER) {
                                    state.copy(
                                        transporterWalletTransactions = txRes.data,
                                        transporterWalletBalanceMad = serverBalance,
                                    )
                                } else {
                                    state.copy(
                                        walletTransactions = txRes.data,
                                        walletBalanceMad = serverBalance,
                                    )
                                }
                            }
                            syncedAny = true
                        } else if (_uiState.value.productionModeOnly) {
                            _uiState.update { state ->
                                if (state.userRole == UserRole.TRANSPORTER) {
                                    state.copy(transporterWalletTransactions = emptyList(), transporterWalletBalanceMad = 0.0)
                                } else {
                                    state.copy(walletTransactions = emptyList(), walletBalanceMad = 0.0)
                                }
                            }
                        }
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
                when (val dmRes = supabase.fetchDirectMessages()) {
                    is SupabaseResult.Success -> if (dmRes.data.isNotEmpty()) {
                        _uiState.update { st ->
                            val existingIds = dmRes.data.map { it.id }.toSet()
                            val localOnly = st.directMessages.filter { it.id !in existingIds }
                            st.copy(directMessages = dmRes.data + localOnly)
                        }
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
                        if (context != null && _uiState.value.instantOrderNotifsEnabled) {
                            incRes.data.filter { it.stage == FarmerOrderStage.NEW }.forEach { inc ->
                                val key = "inc_${inc.id}"
                                if (hasCompletedInitialSync && inc.id !in prevIncomingIds && notifiedEventKeys.add(key)) {
                                    com.example.util.FellahSystemNotifier.notifyEvent(
                                        context = context,
                                        title = "طلب جديد من ${inc.traderNameAr}",
                                        body = "${inc.itemsSummaryAr} • ${formatMad(inc.totalMad)}",
                                        notificationId = key.hashCode(),
                                    )
                                    com.example.util.playNotificationSoundCue(_uiState.value.notificationSoundEnabled)
                                } else if (!hasCompletedInitialSync) {
                                    notifiedEventKeys.add(key)
                                }
                            }
                        }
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
                        if (context != null && _uiState.value.instantOrderNotifsEnabled && _uiState.value.userRole == UserRole.TRANSPORTER) {
                            trnRes.data.filter { it.status == "OPEN" }.forEach { shp ->
                                val key = "shp_open_${shp.id}"
                                if (hasCompletedInitialSync && shp.id !in prevOpenShipmentIds && notifiedEventKeys.add(key)) {
                                    com.example.util.FellahSystemNotifier.notifyEvent(
                                        context = context,
                                        title = "مهمة نقل جديدة (${formatMad(shp.feeMad)})",
                                        body = "${shp.pickupRegion} ← ${shp.dropoffAddress}",
                                        notificationId = key.hashCode(),
                                    )
                                    com.example.util.playNotificationSoundCue(_uiState.value.notificationSoundEnabled)
                                } else if (!hasCompletedInitialSync) {
                                    notifiedEventKeys.add(key)
                                }
                            }
                        }
                        _uiState.update { state ->
                            val remoteById = trnRes.data.associateBy { it.id }
                            val mergedShipments = (trnRes.data + state.shipments.filter { it.id !in remoteById.keys })
                            val existingSupabaseIds = state.transporterJobs.mapNotNull { it.supabaseShipmentId }.toSet()
                            val updatedExistingJobs = state.transporterJobs.map { job ->
                                val remote = job.supabaseShipmentId?.let { remoteById[it] } ?: return@map job
                                job.copy(
                                    currentLat = remote.currentLat ?: job.currentLat,
                                    currentLng = remote.currentLng ?: job.currentLng,
                                    originLat = remote.originLat ?: job.originLat,
                                    originLng = remote.originLng ?: job.originLng,
                                    destLat = remote.destLat ?: job.destLat,
                                    destLng = remote.destLng ?: job.destLng,
                                    distanceKm = if (remote.freightDistanceKm > 0) remote.freightDistanceKm else job.distanceKm,
                                    deliveryPhotoUri = remote.proofPhotoUrl ?: job.deliveryPhotoUri,
                                    recipientName = remote.recipientName ?: job.recipientName,
                                    status = when (remote.status.uppercase(Locale.US)) {
                                        "OPEN" -> TransporterTripStatus.OPEN
                                        "ASSIGNED" -> TransporterTripStatus.BOOKED
                                        "PICKED_UP" -> TransporterTripStatus.LOADING
                                        "IN_TRANSIT" -> TransporterTripStatus.IN_TRANSIT
                                        "DELIVERED" -> TransporterTripStatus.COMPLETED
                                        "CANCELLED" -> TransporterTripStatus.CANCELLED
                                        else -> job.status
                                    },
                                    executionStep = when (remote.status.uppercase(Locale.US)) {
                                        "ASSIGNED" -> maxOf(job.executionStep, 1)
                                        "PICKED_UP" -> maxOf(job.executionStep, 2)
                                        "IN_TRANSIT" -> maxOf(job.executionStep, 3)
                                        "DELIVERED" -> 5
                                        else -> job.executionStep
                                    },
                                )
                            }
                            val incomingJobs = trnRes.data
                                .filter { it.id !in existingSupabaseIds }
                                .map { shp ->
                                    val est = com.example.util.MoroccanLogisticsCalculator.estimateMoroccanFreight(
                                        originText = shp.pickupRegion,
                                        destText = shp.dropoffAddress,
                                        weightKg = shp.estimatedWeightKg,
                                    )
                                    val distKm = if (shp.freightDistanceKm > 0) shp.freightDistanceKm else est.distanceKm
                                    val oLat = shp.originLat ?: est.originLat
                                    val oLng = shp.originLng ?: est.originLng
                                    val dLat = shp.destLat ?: est.destLat
                                    val dLng = shp.destLng ?: est.destLng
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
                                        cargoSummaryAr = "${shp.cargoSummary} • ${shp.estimatedWeightKg} كغ • $distKm كم",
                                        weightLabelAr = "${shp.estimatedWeightKg} كغ",
                                        distanceKm = distKm,
                                        remainingKm = if (shp.status.equals("DELIVERED", true)) 0 else distKm,
                                        feeMad = shp.feeMad,
                                        requiresCooling = true,
                                        coolingTempLabel = "4°C",
                                        originLat = oLat,
                                        originLng = oLng,
                                        destLat = dLat,
                                        destLng = dLng,
                                        currentLat = shp.currentLat ?: oLat,
                                        currentLng = shp.currentLng ?: oLng,
                                        etaLabelAr = est.etaLabelAr,
                                        deliveryPhotoUri = shp.proofPhotoUrl,
                                        recipientName = shp.recipientName ?: "رشيد بنعلي — مسؤول المخزن",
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
                            state.copy(
                                shipments = mergedShipments,
                                transporterJobs = incomingJobs + updatedExistingJobs,
                            )
                        }
                        syncedAny = true
                    }
                    else -> Unit
                }
                hasCompletedInitialSync = true
            }
            _uiState.update {
                it.copy(
                    supabaseSyncing = false,
                    hasLiveCloudData = syncedAny || it.hasLiveCloudData,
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
        val pendingCount = cache.loadOutbox().size
        _uiState.update { it.copy(pendingOutboxCount = pendingCount) }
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
                    productionModeOnly = saved?.productionModeOnly ?: state.productionModeOnly,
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
                productionModeOnly = s.productionModeOnly,
                userName = s.userName,
                userEmail = s.userEmail,
                userPhone = s.userPhone,
            )
        )
        cache.saveCartQuantities(s.cartItems.associate { it.product.id to it.quantity })
    }

    fun setOffline(offline: Boolean) {
        val wasOffline = _uiState.value.isOffline
        _uiState.update { state ->
            val msg = when {
                offline && !state.isOffline -> "أنت الآن في وضع عدم الاتصال — سيتم حفظ التغييرات وإرسالها عند عودة الشبكة"
                !offline && state.isOffline -> "تمت استعادة الاتصال بالإنترنت"
                else -> state.snackbarMessage
            }
            state.copy(isOffline = offline, snackbarMessage = msg)
        }
        if (!offline && wasOffline) {
            flushOfflineOutbox()
        }
    }

    private fun enqueueOfflineAction(
        type: String,
        payload: org.json.JSONObject,
        dedupPrefix: String? = null,
    ) {
        val cache = offlineCache ?: return
        val action = com.example.data.QueuedOfflineAction(
            id = (dedupPrefix ?: "${type}_") + System.currentTimeMillis(),
            type = type,
            payloadJson = payload.toString(),
        )
        val updated = cache.enqueueOutbox(action, dedupKeyPrefix = dedupPrefix)
        _uiState.update { it.copy(pendingOutboxCount = updated.size) }
    }

    fun flushOfflineOutbox() {
        val cache = offlineCache ?: return
        val pending = cache.loadOutbox()
        if (pending.isEmpty()) return
        if (_uiState.value.isOffline || supabase.currentSession == null) return

        viewModelScope.launch {
            var flushed = 0
            for (item in pending) {
                val obj = runCatching { org.json.JSONObject(item.payloadJson) }.getOrNull() ?: continue
                val res: SupabaseResult<Unit> = when (item.type) {
                    "ACCEPT_ORDER" -> supabase.updateOrderFarmerStage(
                        orderId = obj.optString("orderId"),
                        stage = FarmerOrderStage.PREPARING,
                    )
                    "REJECT_ORDER" -> supabase.updateOrderFarmerStage(
                        orderId = obj.optString("orderId"),
                        stage = FarmerOrderStage.REJECTED,
                        rejectReason = obj.optString("reason"),
                    )
                    "SHIPMENT_STAGE", "LIVE_GPS" -> supabase.updateTransporterShipmentStage(
                        shipmentId = obj.optString("shipmentId"),
                        supabaseStatus = obj.optString("status", "IN_TRANSIT"),
                        lat = if (obj.has("lat")) obj.optDouble("lat") else null,
                        lng = if (obj.has("lng")) obj.optDouble("lng") else null,
                    )
                    "SUBMIT_POD" -> supabase.submitPodAtomic(
                        shipmentId = obj.optString("shipmentId"),
                        orderId = obj.optString("orderId").ifBlank { null },
                        feeMad = obj.optDouble("feeMad", 0.0),
                        podCode = obj.optString("podCode"),
                        recipientName = obj.optString("recipientName"),
                        notes = obj.optString("notes"),
                        loadingPhotoUrl = obj.optString("loadingPhotoUrl").ifBlank { null },
                        deliveryPhotoUrl = obj.optString("deliveryPhotoUrl").ifBlank { null },
                        destLat = obj.optDouble("destLat", 33.5731),
                        destLng = obj.optDouble("destLng", -7.5898),
                        actualWeightKg = obj.optInt("actualWeightKg", 0).takeIf { it > 0 },
                        cratesDelivered = obj.optInt("cratesDelivered", 0),
                        cratesReturned = obj.optInt("cratesReturned", 0),
                    )
                    else -> SupabaseResult.Success(Unit)
                }
                if (res is SupabaseResult.Success) {
                    val remaining = cache.removeOutboxItem(item.id)
                    _uiState.update { it.copy(pendingOutboxCount = remaining.size) }
                    flushed++
                }
            }
            if (flushed > 0) {
                showMessage("تمت مزامنة $flushed عملية كانت محفوظة بدون شبكة ✓")
                syncFromSupabaseIfConfigured()
            }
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
        if (_uiState.value.isRoleLocked && role != _uiState.value.userRole) {
            showMessage("الدور مقفول في وضع الإنتاج (${_uiState.value.userRole.labelAr}). سجّل الخروج لتبديل الحساب.")
            return
        }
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
        realtimeClient.disconnect()
        viewModelScope.launch {
            supabase.signOut()
            _uiState.update {
                it.copy(
                    isLoggedIn = false,
                    isAdminAccount = false,
                    suppressAutoOneTap = true,
                    currentUserAccountStatus = AdminUserAccountStatus.ACTIVE,
                    currentUserStatusReasonAr = "",
                    authUserId = null,
                    otpCodeSent = false,
                    realtimeConnected = false,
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

    private var adminFailedAttempts: Int = 0
    private var adminLockoutJob: kotlinx.coroutines.Job? = null

    fun openAdminLogin() {
        val current = _uiState.value.currentScreen
        if (current == FellahScreen.ADMIN_LOGIN || current == FellahScreen.ADMIN_DASHBOARD) return
        _uiState.update {
            it.copy(
                adminLoginError = null,
                adminLoginLoading = false,
                backStack = it.backStack + it.currentScreen,
                currentScreen = FellahScreen.ADMIN_LOGIN,
            )
        }
    }

    fun clearAdminLoginError() {
        _uiState.update { it.copy(adminLoginError = null) }
    }

    private fun startAdminLockout() {
        adminLockoutJob?.cancel()
        adminLockoutJob = viewModelScope.launch {
            for (sec in 30 downTo 1) {
                _uiState.update { it.copy(adminLoginLockoutSecondsLeft = sec) }
                kotlinx.coroutines.delay(1_000L)
            }
            adminFailedAttempts = 0
            _uiState.update { it.copy(adminLoginLockoutSecondsLeft = 0) }
        }
    }

    private fun registerAdminFailure(message: String) {
        adminFailedAttempts += 1
        _uiState.update {
            it.copy(
                adminLoginLoading = false,
                adminLoginError = message,
            )
        }
        if (adminFailedAttempts >= 5) {
            startAdminLockout()
        }
    }

    fun signInAsAdmin(email: String, password: String) {
        if (_uiState.value.adminLoginLockoutSecondsLeft > 0) return
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            _uiState.update { it.copy(adminLoginError = "المرجو إدخال بريد إلكتروني صحيح") }
            return
        }
        if (password.isBlank()) {
            _uiState.update { it.copy(adminLoginError = "المرجو إدخال كلمة المرور") }
            return
        }
        if (!supabase.isConfigured) {
            _uiState.update {
                it.copy(
                    adminLoginError = "لا يمكن التحقق من صلاحيات المشرف بدون إعداد مفاتيح Supabase.",
                )
            }
            return
        }
        _uiState.update { it.copy(adminLoginLoading = true, adminLoginError = null) }
        viewModelScope.launch {
            when (val res = supabase.signIn(cleanEmail, password)) {
                is SupabaseResult.Success -> {
                    val sess = res.data
                    val metaRes = supabase.fetchProfileAccountMeta()
                    val isServerAdmin = (metaRes as? SupabaseResult.Success)?.data?.isAdmin == true
                    if (!isServerAdmin) {
                        supabase.signOut()
                        registerAdminFailure("هذا الحساب لا يملك صلاحيات الإدارة.")
                        return@launch
                    }
                    adminFailedAttempts = 0
                    adminLockoutJob?.cancel()
                    _uiState.update {
                        it.copy(
                            isLoggedIn = true,
                            isAdminAccount = true,
                            adminLoginLoading = false,
                            adminLoginError = null,
                            adminLoginLockoutSecondsLeft = 0,
                            authUserId = sess.userId,
                            userName = sess.fullName.ifBlank { "مشرف فلاح ماركت" },
                            userEmail = sess.email,
                            supabaseStatusText = "متصل بـ Supabase • مشرف",
                            currentScreen = FellahScreen.ADMIN_DASHBOARD,
                            backStack = listOf(FellahScreen.WELCOME),
                            snackbarMessage = "مرحباً بك في مركز قيادة فلاح ماركت",
                        )
                    }
                    persistCache()
                    syncFromSupabaseIfConfigured(showFeedback = false)
                }
                is SupabaseResult.Error -> {
                    registerAdminFailure(translateAuthError(res.message))
                }
                SupabaseResult.NotConfigured -> {
                    _uiState.update {
                        it.copy(
                            adminLoginLoading = false,
                            adminLoginError = "خدمة Supabase غير مهيأة حالياً.",
                        )
                    }
                }
            }
        }
    }

    fun setGoogleAuthStage(stage: String?) {
        _uiState.update { it.copy(googleAuthStageText = stage) }
    }

    fun setAuthError(message: String) {
        _uiState.update {
            it.copy(
                authLoading = false,
                googleAuthStageText = null,
                authError = message,
                snackbarMessage = message,
            )
        }
    }

    fun signInWithGoogleIdToken(
        idToken: String,
        rawNonce: String,
        displayNameHint: String = "",
    ) {
        if (!supabase.isConfigured) {
            setAuthError("لا يمكن تسجيل الدخول عبر Google بدون إعداد مفاتيح Supabase.")
            return
        }
        val chosenRole = _uiState.value.userRole
        _uiState.update {
            it.copy(
                supabaseSyncing = true,
                authLoading = true,
                googleAuthStageText = "جاري التحقق...",
                authError = null,
            )
        }
        viewModelScope.launch {
            try {
                when (val res = supabase.signInWithGoogleIdToken(idToken, rawNonce, chosenRole)) {
                    is SupabaseResult.Success -> {
                        val sess = res.data
                        val meta = try {
                            (supabase.fetchProfileAccountMeta() as? SupabaseResult.Success)?.data
                        } catch (_: Exception) {
                            null
                        }
                        val isAdmin = meta?.isAdmin == true
                        val accountStatus = meta?.accountStatus ?: AdminUserAccountStatus.ACTIVE
                        val statusReason = meta?.statusReasonAr.orEmpty()
                        val serverRole = meta?.backendRole?.takeIf { it.isNotBlank() }?.let { UserRole.fromBackend(it) }
                        val effectiveRole = if (!isAdmin) (serverRole ?: chosenRole) else _uiState.value.userRole
                        val effectiveName = sess.fullName.ifBlank { displayNameHint }.ifBlank {
                            when (effectiveRole) {
                                UserRole.FARMER -> "فلاح فلاح ماركت"
                                UserRole.TRADER -> "تاجر فلاح ماركت"
                                UserRole.TRANSPORTER -> "سائق نقل"
                            }
                        }
                        if (!isAdmin && serverRole == null) {
                            try {
                                supabase.upsertProfile(
                                    fullName = effectiveName,
                                    email = sess.email,
                                    phone = _uiState.value.userPhone,
                                    role = effectiveRole,
                                    region = _uiState.value.selectedRegion,
                                )
                            } catch (_: Exception) {
                                // Non-fatal: keep moving user into app; profile sync retries in background.
                            }
                        }
                        val targetScreen = if (isAdmin) {
                            FellahScreen.ADMIN_DASHBOARD
                        } else {
                            homeScreenForRole(effectiveRole)
                        }
                        _uiState.update { st ->
                            st.copy(
                                isLoggedIn = true,
                                isAdminAccount = isAdmin,
                                suppressAutoOneTap = false,
                                authLoading = false,
                                googleAuthStageText = null,
                                supabaseSyncing = false,
                                authError = null,
                                authUserId = sess.userId,
                                userName = effectiveName,
                                userEmail = sess.email,
                                userRole = effectiveRole,
                                verificationStatus = meta?.verificationStatus ?: st.verificationStatus,
                                currentUserAccountStatus = accountStatus,
                                currentUserStatusReasonAr = statusReason,
                                supabaseStatusText = if (isAdmin) "متصل بـ Supabase • مشرف" else "متصل بـ Supabase • Google",
                                currentScreen = targetScreen,
                                backStack = emptyList(),
                                snackbarMessage = "مرحباً بك يا $effectiveName ✓",
                            )
                        }
                        persistCache()
                        syncFromSupabaseIfConfigured(showFeedback = false)
                    }
                    is SupabaseResult.Error -> {
                        val translated = translateAuthError(res.message)
                        _uiState.update {
                            it.copy(
                                authLoading = false,
                                googleAuthStageText = null,
                                supabaseSyncing = false,
                                authError = translated,
                                snackbarMessage = translated,
                            )
                        }
                    }
                    SupabaseResult.NotConfigured -> {
                        val msg = "خدمة Supabase غير مهيأة حالياً."
                        _uiState.update {
                            it.copy(
                                authLoading = false,
                                googleAuthStageText = null,
                                supabaseSyncing = false,
                                authError = msg,
                                snackbarMessage = msg,
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                val msg = translateAuthError(e.message.orEmpty())
                _uiState.update {
                    it.copy(
                        authLoading = false,
                        googleAuthStageText = null,
                        supabaseSyncing = false,
                        authError = msg,
                        snackbarMessage = msg,
                    )
                }
            }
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

    fun placeOrder(
        paymentLabel: String = "الدفع نقدًا عند الاستلام (COD)",
        addressOverride: String? = null,
        paymentTerm: PaymentTermOption = PaymentTermOption.CASH_COD,
        transferReceiptUri: String? = null,
        payoutReferenceCode: String? = null,
    ) {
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
            val deliveryPin = (1000..9999).random().toString()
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
                paymentTerm = paymentTerm,
                transferReceiptUri = transferReceiptUri,
                payoutReferenceCode = payoutReferenceCode,
                deliveryPin = deliveryPin,
                items = selectedItems.map { OrderItemSummary(it.product.nameAr, "${itemQtyLabel(it)}", it.product.imageRes) },
            )
            createdOrder = newOrder
            val mirrorToLocalFarmer = state.authUserId == null || resolvedSellerId == null || resolvedSellerId == state.authUserId
            val nextIncoming = if (mirrorToLocalFarmer) {
                val estWeight = selectedItems.sumOf { (it.quantity * 20).coerceAtLeast(10) }
                listOf(
                    IncomingOrder(
                        id = orderId,
                        traderNameAr = traderNameSnapshot.ifBlank { "تاجر فلاح ماركت" },
                        itemsSummaryAr = newOrder.itemsSummaryAr,
                        locationAr = addressOverride?.ifBlank { null } ?: "المغرب — وجهة التاجر",
                        totalMad = newOrder.totalMad,
                        stage = FarmerOrderStage.NEW,
                        estimatedWeightKg = estWeight,
                        dateLabel = "اليوم • الآن",
                    )
                ) + state.incomingOrders
            } else {
                state.incomingOrders
            }
            val addrNote = if (!addressOverride.isNullOrBlank()) " • التوصيل إلى: $addressOverride" else ""
            state.copy(
                orders = listOf(newOrder) + state.orders,
                incomingOrders = nextIncoming,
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

    fun selectChatThread(threadId: String) {
        _uiState.update { it.copy(activeChatThreadId = threadId) }
    }

    fun openDirectChat(
        threadId: String? = null,
        partnerName: String? = null,
        partnerPhone: String? = null,
        threadType: ChatThreadType? = null,
    ) {
        _uiState.update { state ->
            val targetThreadId = threadId ?: state.activeChatThreadId.ifBlank { "thread_trader_1" }
            val hasThread = state.directMessages.any { it.threadId == targetThreadId }
            val updatedMessages = if (!hasThread && !partnerName.isNullOrBlank()) {
                state.directMessages + DirectChatMessage(
                    id = "dm_init_${System.currentTimeMillis()}",
                    threadId = targetThreadId,
                    threadType = threadType ?: ChatThreadType.TRADER,
                    partnerName = partnerName,
                    partnerPhone = partnerPhone ?: "+212612345678",
                    senderName = partnerName,
                    text = "تم فتح قناة تواصل مباشرة حول المحاصيل والأسعار والوزن الفعلي.",
                    timeLabel = "الآن",
                    isFromMe = false,
                )
            } else {
                state.directMessages
            }
            state.copy(
                directMessages = updatedMessages,
                activeChatThreadId = targetThreadId,
            )
        }
        navigateTo(FellahScreen.FARMER_CHAT)
    }

    fun sendDirectChatMessage(
        threadId: String,
        threadType: ChatThreadType,
        partnerName: String,
        partnerPhone: String,
        text: String,
        attachmentUri: String? = null,
        offerPriceMad: Double? = null,
        offerQty: Int? = null,
        offerUnit: String? = null,
        productNameAr: String? = null,
        context: Context? = null,
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty() && attachmentUri.isNullOrBlank() && offerPriceMad == null) return
        val stateSnap = _uiState.value
        val msgId = "dm_${System.currentTimeMillis()}"
        val isOffer = offerPriceMad != null && offerPriceMad > 0.0
        val bodyText = cleanText.ifBlank {
            if (isOffer) {
                "عرض سعر جديد: ${formatMad(offerPriceMad!!)} / ${offerUnit ?: "كغ"}"
            } else {
                "صورة مرفقة"
            }
        }
        val msg = DirectChatMessage(
            id = msgId,
            threadId = threadId,
            threadType = threadType,
            partnerName = partnerName,
            partnerPhone = partnerPhone,
            senderName = stateSnap.userName.ifBlank { "فلاح" },
            text = bodyText,
            timeLabel = "الآن",
            isFromMe = true,
            productNameAr = productNameAr,
            offerPriceMad = offerPriceMad,
            offerQty = offerQty,
            offerUnit = offerUnit,
            offerStatus = if (isOffer) PriceOfferStatus.PENDING else null,
            attachmentUri = attachmentUri,
        )
        _uiState.update { state ->
            state.copy(
                directMessages = state.directMessages + msg,
                activeChatThreadId = threadId,
                snackbarMessage = if (isOffer) "تم إرسال عرض السعر إلى $partnerName" else null,
            )
        }
        if (supabase.currentSession != null && !stateSnap.isOffline) {
            viewModelScope.launch {
                var remoteUrl = attachmentUri?.takeIf { it.startsWith("https://") }
                if (context != null && !attachmentUri.isNullOrBlank() && !attachmentUri.startsWith("https://")) {
                    readAndCompressImageBytes(context, attachmentUri)?.let { (bytes, mime) ->
                        val up = supabase.uploadMediaBytes("chat", "${msgId}.jpg", bytes, mime)
                        if (up is SupabaseResult.Success) remoteUrl = up.data
                    }
                }
                supabase.insertDirectMessage(msg, attachmentUrl = remoteUrl)
            }
        }
    }

    fun proposeProductPriceOffer(product: Product, proposedPriceMad: Double, qty: Int) {
        val safePrice = proposedPriceMad.coerceAtLeast(0.5)
        val safeQty = qty.coerceAtLeast(1)
        val threadId = "thread_offer_${product.id}"
        val partner = product.sellerNameAr.ifBlank { "تعاونية سوس الفلاحية" }
        val msg = DirectChatMessage(
            id = "dm_offer_${System.currentTimeMillis()}",
            threadId = threadId,
            threadType = ChatThreadType.TRADER,
            partnerName = partner,
            partnerPhone = "+212661208419",
            senderName = _uiState.value.userName.ifBlank { "تاجر فلاح ماركت" },
            text = "عرض شراء لـ ${product.nameAr}: ${formatMad(safePrice)} / ${product.unitAr} بكمية $safeQty ${product.unitAr}",
            timeLabel = "الآن",
            isFromMe = true,
            productId = product.id,
            productNameAr = product.nameAr,
            offerPriceMad = safePrice,
            offerQty = safeQty,
            offerUnit = product.unitAr,
            offerStatus = PriceOfferStatus.PENDING,
        )
        _uiState.update { state ->
            state.copy(
                directMessages = state.directMessages + msg,
                activeChatThreadId = threadId,
                snackbarMessage = "تم إرسال عرض التفاوض (${formatMad(safePrice)}) إلى $partner",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch { supabase.insertDirectMessage(msg) }
        }
        navigateTo(FellahScreen.FARMER_CHAT)
    }

    fun respondToDirectOffer(messageId: String, accept: Boolean) {
        val nextStatus = if (accept) PriceOfferStatus.ACCEPTED else PriceOfferStatus.REJECTED
        var targetMsg: DirectChatMessage? = null
        _uiState.update { state ->
            val updated = state.directMessages.map { m ->
                if (m.id == messageId) {
                    val mUpdated = m.copy(offerStatus = nextStatus)
                    targetMsg = mUpdated
                    mUpdated
                } else m
            }
            val confirmReply = targetMsg?.let { m ->
                DirectChatMessage(
                    id = "dm_resp_${System.currentTimeMillis()}",
                    threadId = m.threadId,
                    threadType = m.threadType,
                    partnerName = m.partnerName,
                    partnerPhone = m.partnerPhone,
                    senderName = state.userName.ifBlank { "المستخدم" },
                    text = if (accept) {
                        "تم قبول عرض السعر (${m.offerPriceMad?.let { formatMad(it) } ?: ""}) — يمكن اعتماد الطلبية وتأكيد الوزن الفعلي ✓"
                    } else {
                        "تم رفض عرض السعر المرسل — يمكنك اقتراح سعر بديل."
                    },
                    timeLabel = "الآن",
                    isFromMe = true,
                )
            }
            state.copy(
                directMessages = if (confirmReply != null) updated + confirmReply else updated,
                snackbarMessage = if (accept) "تم قبول عرض السعر ✓" else "تم رفض العرض",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch { supabase.updateDirectOfferStatus(messageId, nextStatus) }
        }
    }

    fun updateIncomingOrderWeight(orderId: String, actualWeightKg: Int, cratesCount: Int) {
        val safeWeight = actualWeightKg.coerceAtLeast(1)
        val safeCrates = cratesCount.coerceAtLeast(0)
        _uiState.update { state ->
            state.copy(
                incomingOrders = state.incomingOrders.map { inc ->
                    if (inc.id == orderId) {
                        inc.copy(actualWeightKg = safeWeight, cratesCount = safeCrates)
                    } else inc
                },
                snackbarMessage = "تم تسجيل وزن الباسكول ($safeWeight كغ • $safeCrates صندوق) للطلب $orderId ✓",
            )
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
                harvestReadiness = draft.harvestReadiness,
                allowGroupTransport = draft.allowGroupTransport,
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
                harvestReadiness = draft.harvestReadiness,
                allowGroupTransport = draft.allowGroupTransport,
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

    fun requestWithdrawal(
        amountMad: Double,
        methodLabel: String = "تحويل بنكي (RIB)",
        destinationRef: String = "",
    ) {
        var createdTx: WalletTransaction? = null
        val cleanMethod = methodLabel.ifBlank { "تحويل بنكي (RIB)" }
        val cleanRef = destinationRef.trim()
        _uiState.update { state ->
            val currentAvail = state.effectiveFarmerWalletBalanceMad
            if (amountMad < 100.0 || amountMad > currentAvail) {
                val msg = if (amountMad < 100.0) {
                    "الحد الأدنى للسحب البنكي هو 100 درهم"
                } else {
                    "المبلغ غير صالح أو يتجاوز الرصيد المتاح"
                }
                return@update state.copy(snackbarMessage = msg)
            }
            val titleSuffix = if (cleanRef.isNotBlank()) " ($cleanRef)" else ""
            val newTx = WalletTransaction(
                "w_${System.currentTimeMillis()}",
                "سحب عبر $cleanMethod$titleSuffix",
                "اليوم • الآن",
                amountMad,
                false,
                "قيد التحويل",
            )
            createdTx = newTx
            state.copy(
                walletBalanceMad = state.walletBalanceMad - amountMad,
                walletTransactions = listOf(newTx) + state.walletTransactions,
                snackbarMessage = "تم إرسال طلب سحب ${formatMad(amountMad)} عبر $cleanMethod",
            )
        }
        createdTx?.let { tx ->
            if (supabase.currentSession != null) {
                viewModelScope.launch {
                    val res = supabase.requestWithdrawalAtomic(
                        amountMad = tx.amountMad,
                        titleAr = tx.titleAr,
                        rib = cleanRef,
                        payoutMethod = cleanMethod,
                    )
                    if (res is SupabaseResult.Error) {
                        _uiState.update { st ->
                            st.copy(
                                walletBalanceMad = st.walletBalanceMad + tx.amountMad,
                                walletTransactions = st.walletTransactions.filterNot { it.id == tx.id },
                                snackbarMessage = res.message,
                            )
                        }
                    }
                }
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

    fun duplicateCropToWizard(crop: Product) {
        val draft = PendingCropDraft(
            name = "${crop.nameAr} (جديد)",
            categoryId = crop.categoryId,
            priceMad = crop.priceMad,
            wholesalePriceMad = crop.wholesalePriceMad,
            quantityKg = crop.stockKg.coerceAtLeast(50),
            unitAr = crop.unitAr,
            minOrderQty = crop.minOrderQty.coerceAtLeast(1),
            qualityGrade = crop.qualityGrade,
            harvestDate = "اليوم",
            deliveryOption = crop.deliveryOption,
            region = crop.originAr,
            hasOnssa = !crop.onssaCertNumber.isNullOrBlank(),
            onssaCertNumber = crop.onssaCertNumber.orEmpty(),
            onssaCertUri = crop.onssaCertUrl,
            descriptionAr = crop.descriptionAr,
            imageUri = crop.imageUri,
            imageUris = crop.imageUris,
            harvestReadiness = crop.harvestReadiness,
            allowGroupTransport = crop.allowGroupTransport,
        )
        _uiState.update {
            it.copy(
                cropDraft = draft,
                snackbarMessage = "تم نسخ بيانات «${crop.nameAr}» — عدّل السعر أو الكمية وانشر فوراً",
            )
        }
        offlineCache?.saveCropDraft(draft)
        navigateTo(FellahScreen.ADD_CROP)
    }

    fun acceptIncomingOrder(orderId: String) {
        _uiState.update { state ->
            state.copy(
                incomingOrders = state.incomingOrders.map {
                    if (it.id == orderId) it.copy(stage = FarmerOrderStage.PREPARING) else it
                },
                orders = state.orders.map {
                    if (it.id == orderId) it.copy(status = OrderStatus.PROCESSING) else it
                },
                snackbarMessage = "تم قبول الطلب $orderId ونقله إلى «قيد التجهيز»",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch { supabase.updateOrderFarmerStage(orderId, FarmerOrderStage.PREPARING) }
        } else {
            enqueueOfflineAction(
                type = "ACCEPT_ORDER",
                payload = org.json.JSONObject().apply { put("orderId", orderId) },
                dedupPrefix = "acc_${orderId}_",
            )
        }
    }

    fun rejectIncomingOrder(orderId: String, reason: String) {
        val cleanReason = reason.trim().ifBlank { "عدم توفر الكمية حالياً" }
        _uiState.update { state ->
            state.copy(
                incomingOrders = state.incomingOrders.map {
                    if (it.id == orderId) it.copy(stage = FarmerOrderStage.REJECTED, rejectReason = cleanReason) else it
                },
                orders = state.orders.map {
                    if (it.id == orderId) it.copy(status = OrderStatus.CANCELLED, cancelReason = cleanReason) else it
                },
                snackbarMessage = "تم رفض الطلب $orderId ($cleanReason)",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch { supabase.updateOrderFarmerStage(orderId, FarmerOrderStage.REJECTED, cleanReason) }
        } else {
            enqueueOfflineAction(
                type = "REJECT_ORDER",
                payload = org.json.JSONObject().apply {
                    put("orderId", orderId)
                    put("reason", cleanReason)
                },
                dedupPrefix = "rej_${orderId}_",
            )
        }
    }

    fun requestTransportForOrder(
        order: IncomingOrder,
        feeMad: Double? = null,
        isConsolidatedLoad: Boolean = order.isConsolidatedLoad,
    ) {
        val stateSnap = _uiState.value
        val weightToUse = order.actualWeightKg ?: order.estimatedWeightKg
        val estimate = com.example.util.MoroccanLogisticsCalculator.estimateMoroccanFreight(
            originText = stateSnap.selectedRegion,
            destText = order.locationAr,
            weightKg = weightToUse,
            requiresCooling = true,
        )
        val safeFee = (feeMad ?: estimate.suggestedFeeMad).coerceAtLeast(50.0)
        val orderDeliveryPin = stateSnap.orders.firstOrNull { it.id == order.id }?.deliveryPin
        val shp = ShipmentTask(
            id = "shp_${System.currentTimeMillis()}",
            orderId = order.id,
            pickupRegion = stateSnap.selectedRegion,
            dropoffAddress = order.locationAr,
            cargoSummary = order.itemsSummaryAr,
            estimatedWeightKg = weightToUse,
            actualWeightKg = order.actualWeightKg,
            cratesDelivered = order.cratesCount,
            isConsolidatedLoad = isConsolidatedLoad,
            feeMad = safeFee,
            status = "OPEN",
            deliveryPin = orderDeliveryPin,
            freightDistanceKm = estimate.distanceKm,
            originLat = estimate.originLat,
            originLng = estimate.originLng,
            destLat = estimate.destLat,
            destLng = estimate.destLng,
        )
        val consolidatedTag = if (isConsolidatedLoad) " • شاحنة مشتركة" else ""
        val cratesTag = if (order.cratesCount > 0) " • ${order.cratesCount} صندوق" else ""
        val openJob = TransporterJob(
            id = "#SHP-${shp.id.takeLast(4).uppercase(Locale.US)}",
            orderId = order.id,
            supabaseShipmentId = shp.id,
            originTitleAr = stateSnap.selectedRegion,
            originAddressAr = stateSnap.selectedRegion,
            farmerNameAr = stateSnap.userName,
            destinationTitleAr = order.locationAr,
            destinationAddressAr = order.locationAr,
            traderNameAr = order.traderNameAr,
            productTitleAr = order.itemsSummaryAr.substringBefore("•").trim().ifBlank { "محاصيل زراعية" },
            cargoSummaryAr = "${order.itemsSummaryAr} • $weightToUse كغ$cratesTag$consolidatedTag • ${estimate.distanceKm} كم",
            weightLabelAr = "$weightToUse كغ",
            distanceKm = estimate.distanceKm,
            remainingKm = estimate.distanceKm,
            feeMad = safeFee,
            requiresCooling = true,
            coolingTempLabel = "4°C",
            originLat = estimate.originLat,
            originLng = estimate.originLng,
            destLat = estimate.destLat,
            destLng = estimate.destLng,
            currentLat = estimate.originLat,
            currentLng = estimate.originLng,
            etaLabelAr = estimate.etaLabelAr,
            status = TransporterTripStatus.OPEN,
            actualWeightKg = order.actualWeightKg,
            cratesDelivered = order.cratesCount,
            isConsolidatedLoad = isConsolidatedLoad,
        )
        _uiState.update { state ->
            state.copy(
                shipments = listOf(shp) + state.shipments,
                transporterJobs = listOf(openJob) + state.transporterJobs,
                incomingOrders = state.incomingOrders.map {
                    if (it.id == order.id) {
                        it.copy(
                            stage = FarmerOrderStage.WAITING_TRANSPORT,
                            isConsolidatedLoad = isConsolidatedLoad,
                            shipmentNoteAr = "طلب شحن$consolidatedTag (${estimate.distanceKm} كم) • ${formatMad(safeFee)}",
                        )
                    } else it
                },
                orders = state.orders.map {
                    if (it.id == order.id) it.copy(status = OrderStatus.DELIVERING) else it
                },
                snackbarMessage = "تم إرسال طلب نقل$consolidatedTag (${estimate.distanceKm} كم • ${formatMad(safeFee)}) إلى أصحاب النقل",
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
        var acceptedOrderId = ""
        var acceptedFee = 0.0
        _uiState.update { state ->
            val updated = state.transporterJobs.map { j ->
                if (j.id == jobId) {
                    acceptedSupabaseId = j.supabaseShipmentId
                    acceptedOrderId = j.orderId
                    acceptedFee = j.feeMad
                    j.copy(
                        status = TransporterTripStatus.BOOKED,
                        executionStep = 0,
                        pickupScheduleLabel = "محجوزة — التحميل ${j.pickupScheduleLabel}",
                    )
                } else j
            }
            val updatedOrders = if (acceptedOrderId.isNotBlank()) {
                state.orders.map { if (it.id == acceptedOrderId) it.copy(status = OrderStatus.DELIVERING) else it }
            } else state.orders
            state.copy(
                transporterJobs = updated,
                orders = updatedOrders,
                trackedOrder = if (state.trackedOrder.id == acceptedOrderId) state.trackedOrder.copy(status = OrderStatus.DELIVERING) else state.trackedOrder,
                selectedTransporterJobId = jobId,
                activeTrackedTripId = jobId,
                transporterPendingBalanceMad = state.transporterPendingBalanceMad + acceptedFee,
                snackbarMessage = "تم قبول المهمة $jobId وإشعار الفلاح والتاجر فوراً",
            )
        }
        acceptedSupabaseId?.let { shpId ->
            if (supabase.currentSession != null) {
                viewModelScope.launch {
                    val res = supabase.acceptTransporterShipmentAtomic(shpId)
                    if (res is SupabaseResult.Error) {
                        _uiState.update { st ->
                            st.copy(
                                transporterPendingBalanceMad = (st.transporterPendingBalanceMad - acceptedFee).coerceAtLeast(0.0),
                                snackbarMessage = res.message,
                            )
                        }
                        syncFromSupabaseIfConfigured()
                    }
                }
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
            if (supabase.currentSession != null && !_uiState.value.isOffline) {
                viewModelScope.launch { supabase.updateTransporterShipmentStage(id, "ASSIGNED") }
            } else {
                enqueueOfflineAction(
                    type = "SHIPMENT_STAGE",
                    payload = org.json.JSONObject().apply {
                        put("shipmentId", id)
                        put("status", "ASSIGNED")
                    },
                    dedupPrefix = "stg_${id}_",
                )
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

        val supabaseStatus = when (nextStep) {
            1 -> "ASSIGNED"
            2 -> "PICKED_UP"
            3, 4 -> "IN_TRANSIT"
            else -> "DELIVERED"
        }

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
                shipments = state.shipments.map { shp ->
                    if (shp.id == currentJob.supabaseShipmentId || (currentJob.orderId.isNotBlank() && shp.orderId == currentJob.orderId)) {
                        shp.copy(status = supabaseStatus, currentLat = nextLat, currentLng = nextLng)
                    } else shp
                },
                orders = if (nextStep >= 3 && currentJob.orderId.isNotBlank()) {
                    state.orders.map { if (it.id == currentJob.orderId) it.copy(status = OrderStatus.DELIVERING) else it }
                } else state.orders,
                snackbarMessage = "تم تحديث الحالة إلى «$stepLabel» وإشعار التاجر والفلاح",
            )
        }
        currentJob.supabaseShipmentId?.let { id ->
            if (supabase.currentSession != null && !_uiState.value.isOffline) {
                viewModelScope.launch {
                    supabase.updateTransporterShipmentStage(id, supabaseStatus, lat = nextLat, lng = nextLng)
                }
            } else {
                enqueueOfflineAction(
                    type = "SHIPMENT_STAGE",
                    payload = org.json.JSONObject().apply {
                        put("shipmentId", id)
                        put("status", supabaseStatus)
                        put("lat", nextLat)
                        put("lng", nextLng)
                    },
                    dedupPrefix = "stg_${id}_",
                )
            }
        }
    }

    fun setProductionModeOnly(enabled: Boolean) {
        _uiState.update {
            it.copy(
                productionModeOnly = enabled,
                snackbarMessage = if (enabled) {
                    "تم تفعيل وضع الإنتاج (عرض البيانات الحقيقية فقط)"
                } else {
                    "تم تفعيل عرض البيانات التجريبية للمعاينة"
                },
            )
        }
        persistCache()
    }

    fun submitVerificationDocument(
        role: UserRole,
        docTypeAr: String,
        docNumber: String,
        localUri: String,
        context: Context? = null,
    ) {
        if (localUri.isBlank() && docNumber.isBlank()) {
            showMessage("يرجى إرفاق صورة الوثيقة أو إدخال رقمها")
            return
        }
        val subId = "ver_${System.currentTimeMillis()}"
        val optimistic = VerificationSubmission(
            id = subId,
            role = role,
            docTypeAr = docTypeAr,
            docNumber = docNumber.ifBlank { "DOC-${subId.takeLast(4)}" },
            docUrl = localUri.ifBlank { "local_attachment" },
            status = VerificationStatus.PENDING,
            dateLabel = "اليوم",
        )
        _uiState.update { state ->
            state.copy(
                isSubmittingVerification = supabase.currentSession != null && context != null,
                verificationStatus = VerificationStatus.PENDING,
                verificationSubmissions = listOf(optimistic) + state.verificationSubmissions,
                vehicleProfile = state.vehicleProfile.copy(isVerified = false),
                snackbarMessage = if (supabase.currentSession == null) {
                    "تم حفظ وثيقة «$docTypeAr» (قيد المراجعة)"
                } else {
                    "جاري رفع وثيقة «$docTypeAr» إلى Supabase..."
                },
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch {
                var finalUrl = localUri.takeIf { it.startsWith("https://") } ?: "pending_doc"
                if (context != null && localUri.isNotBlank() && !localUri.startsWith("https://")) {
                    readAndCompressImageBytes(context, localUri)?.let { (bytes, mime) ->
                        val up = supabase.uploadMediaBytes(
                            folder = "docs",
                            fileName = "${subId}.jpg",
                            bytes = bytes,
                            contentType = mime,
                        )
                        if (up is SupabaseResult.Success) finalUrl = up.data
                    }
                }
                val res = supabase.submitVerificationDocument(
                    submissionId = subId,
                    role = role,
                    docTypeAr = docTypeAr,
                    docNumber = optimistic.docNumber,
                    docUrl = finalUrl,
                )
                _uiState.update { st ->
                    when (res) {
                        is SupabaseResult.Success -> st.copy(
                            isSubmittingVerification = false,
                            verificationStatus = VerificationStatus.PENDING,
                            verificationSubmissions = st.verificationSubmissions.map {
                                if (it.id == subId) it.copy(docUrl = finalUrl) else it
                            },
                            snackbarMessage = "تم إرسال وثيقة «$docTypeAr» للمراجعة بنجاح ✓",
                        )
                        is SupabaseResult.Error -> st.copy(
                            isSubmittingVerification = false,
                            snackbarMessage = "تعذر إرسال الوثيقة: ${res.message}",
                        )
                        SupabaseResult.NotConfigured -> st.copy(isSubmittingVerification = false)
                    }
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
        context: Context? = null,
        actualWeightKg: Int = 500,
        cratesDelivered: Int = 0,
        cratesReturned: Int = 0,
    ) {
        val cleanCode = code.trim()
        if (cleanCode.length < 4) {
            showMessage("أدخل رمز تأكيد التسليم المكوّن من 4 أرقام")
            return
        }
        val stateSnap = _uiState.value
        val job = stateSnap.transporterJobs.firstOrNull { it.id == jobId } ?: return
        val expectedPin = stateSnap.orders.firstOrNull { it.id == job.orderId }?.deliveryPin
            ?: stateSnap.shipments.firstOrNull { it.id == job.supabaseShipmentId || (job.orderId.isNotBlank() && it.orderId == job.orderId) }?.deliveryPin
        if (!expectedPin.isNullOrBlank() && cleanCode != expectedPin) {
            showMessage("رمز تأكيد التسليم ($cleanCode) غير مطابق لرمز التاجر!")
            return
        }

        val resolvedWeight = actualWeightKg.takeIf { it > 0 } ?: job.actualWeightKg
        val resolvedCratesDel = cratesDelivered.coerceAtLeast(0)
        val resolvedCratesRet = cratesReturned.coerceAtLeast(0)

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
                        actualWeightKg = resolvedWeight,
                        cratesDelivered = resolvedCratesDel,
                        cratesReturned = resolvedCratesRet,
                        loadingPhotoUri = loadingPhotoUri ?: j.loadingPhotoUri,
                        deliveryPhotoUri = deliveryPhotoUri ?: j.deliveryPhotoUri,
                    )
                } else j
            }
            val updatedShipments = state.shipments.map { shp ->
                if (shp.id == job.supabaseShipmentId || (job.orderId.isNotBlank() && shp.orderId == job.orderId)) {
                    shp.copy(
                        status = "DELIVERED",
                        currentLat = job.destLat,
                        currentLng = job.destLng,
                        proofPhotoUrl = deliveryPhotoUri?.takeIf { it.startsWith("https://") } ?: shp.proofPhotoUrl,
                        recipientName = recipientName.ifBlank { shp.recipientName },
                        actualWeightKg = resolvedWeight,
                        cratesDelivered = resolvedCratesDel,
                        cratesReturned = resolvedCratesRet,
                    )
                } else shp
            }
            val updatedOrders = if (job.orderId.isNotBlank()) {
                state.orders.map { if (it.id == job.orderId) it.copy(status = OrderStatus.COMPLETED) else it }
            } else state.orders
            val updatedIncoming = if (job.orderId.isNotBlank()) {
                state.incomingOrders.map {
                    if (it.id == job.orderId) {
                        it.copy(
                            stage = FarmerOrderStage.COMPLETED,
                            actualWeightKg = resolvedWeight ?: it.actualWeightKg,
                            cratesCount = if (resolvedCratesDel > 0) resolvedCratesDel else it.cratesCount,
                            shipmentNoteAr = "تم التسليم (POD $cleanCode • $resolvedWeight كغ)",
                        )
                    } else it
                }
            } else state.incomingOrders

            val creditTx = WalletTransaction(
                id = "ttx_${System.currentTimeMillis()}",
                titleAr = "رحلة ${job.id} (${job.originTitleAr} ← ${job.destinationTitleAr})",
                dateAr = "مكتملة • اليوم",
                amountMad = job.feeMad,
                isCredit = true,
                statusAr = "مكتملة",
            )
            // Escrow Split: Compute Farmer net payout when matching order exists
            val matchedOrder = state.orders.firstOrNull { it.id == job.orderId }
            val farmerPayoutMad = if (matchedOrder != null && matchedOrder.totalMad > 0.0) {
                val commission = matchedOrder.totalMad * 0.05
                (matchedOrder.totalMad - commission - job.feeMad).coerceAtLeast(0.0)
            } else {
                0.0
            }
            val nextFarmerTransactions = if (farmerPayoutMad > 0.0 && matchedOrder != null) {
                val farmerTx = WalletTransaction(
                    id = "ftx_${matchedOrder.id}",
                    titleAr = "مستحقات مبيعات الطلب ${matchedOrder.id} (صافي الضمان)",
                    dateAr = "مكتملة • اليوم",
                    amountMad = farmerPayoutMad,
                    isCredit = true,
                    statusAr = "مكتملة",
                )
                if (state.walletTransactions.any { it.id == farmerTx.id }) state.walletTransactions else listOf(farmerTx) + state.walletTransactions
            } else {
                state.walletTransactions
            }
            val nextFarmerBalance = if (farmerPayoutMad > 0.0 && matchedOrder != null && state.walletTransactions.none { it.id == "ftx_${matchedOrder.id}" }) {
                state.walletBalanceMad + farmerPayoutMad
            } else {
                state.walletBalanceMad
            }

            state.copy(
                transporterJobs = updated,
                shipments = updatedShipments,
                orders = updatedOrders,
                trackedOrder = if (state.trackedOrder.id == job.orderId) state.trackedOrder.copy(status = OrderStatus.COMPLETED) else state.trackedOrder,
                incomingOrders = updatedIncoming,
                walletBalanceMad = nextFarmerBalance,
                walletTransactions = nextFarmerTransactions,
                transporterWalletBalanceMad = state.transporterWalletBalanceMad + job.feeMad,
                transporterPendingBalanceMad = (state.transporterPendingBalanceMad - job.feeMad).coerceAtLeast(0.0),
                transporterWalletTransactions = listOf(creditTx) + state.transporterWalletTransactions,
                snackbarMessage = "تم تأكيد التسليم (POD) وتحرير ${formatMad(job.feeMad)} إلى محفظتك",
            )
        }
        val shipmentIdForRemote = job.supabaseShipmentId
        if (shipmentIdForRemote != null) {
            if (supabase.currentSession != null && !_uiState.value.isOffline) {
                viewModelScope.launch {
                    var uploadedLoadingUrl = loadingPhotoUri?.takeIf { it.startsWith("https://") }
                    var uploadedDeliveryUrl = deliveryPhotoUri?.takeIf { it.startsWith("https://") }

                    if (context != null && !loadingPhotoUri.isNullOrBlank() && loadingPhotoUri != "preloaded" && !loadingPhotoUri.startsWith("https://")) {
                        readAndCompressImageBytes(context, loadingPhotoUri)?.let { (bytes, mime) ->
                            val up = supabase.uploadMediaBytes(
                                folder = "pod",
                                fileName = "${shipmentIdForRemote}_load_${System.currentTimeMillis()}.jpg",
                                bytes = bytes,
                                contentType = mime,
                            )
                            if (up is SupabaseResult.Success) uploadedLoadingUrl = up.data
                        }
                    }
                    if (context != null && !deliveryPhotoUri.isNullOrBlank() && !deliveryPhotoUri.startsWith("https://")) {
                        readAndCompressImageBytes(context, deliveryPhotoUri)?.let { (bytes, mime) ->
                            val up = supabase.uploadMediaBytes(
                                folder = "pod",
                                fileName = "${shipmentIdForRemote}_pod_${System.currentTimeMillis()}.jpg",
                                bytes = bytes,
                                contentType = mime,
                            )
                            if (up is SupabaseResult.Success) {
                                uploadedDeliveryUrl = up.data
                                _uiState.update { st ->
                                    st.copy(
                                        transporterJobs = st.transporterJobs.map { j ->
                                            if (j.id == jobId) j.copy(deliveryPhotoUri = up.data) else j
                                        },
                                        shipments = st.shipments.map { shp ->
                                            if (shp.id == shipmentIdForRemote) shp.copy(proofPhotoUrl = up.data) else shp
                                        },
                                    )
                                }
                            }
                        }
                    }

                    val podRes = supabase.submitPodAtomic(
                        shipmentId = shipmentIdForRemote,
                        orderId = job.orderId.ifBlank { null },
                        feeMad = job.feeMad,
                        podCode = cleanCode,
                        recipientName = recipientName.ifBlank { job.recipientName },
                        notes = notes,
                        loadingPhotoUrl = uploadedLoadingUrl,
                        deliveryPhotoUrl = uploadedDeliveryUrl,
                        destLat = job.destLat,
                        destLng = job.destLng,
                        actualWeightKg = resolvedWeight,
                        cratesDelivered = resolvedCratesDel,
                        cratesReturned = resolvedCratesRet,
                    )
                    if (podRes is SupabaseResult.Error) {
                        _uiState.update { it.copy(snackbarMessage = podRes.message) }
                        syncFromSupabaseIfConfigured(context = context)
                    }
                }
            } else {
                enqueueOfflineAction(
                    type = "SUBMIT_POD",
                    payload = org.json.JSONObject().apply {
                        put("shipmentId", shipmentIdForRemote)
                        put("orderId", job.orderId)
                        put("feeMad", job.feeMad)
                        put("podCode", cleanCode)
                        put("recipientName", recipientName.ifBlank { job.recipientName })
                        put("notes", notes)
                        resolvedWeight?.let { put("actualWeightKg", it) }
                        put("cratesDelivered", resolvedCratesDel)
                        put("cratesReturned", resolvedCratesRet)
                        job.destLat?.let { put("destLat", it) }
                        job.destLng?.let { put("destLng", it) }
                    },
                    dedupPrefix = "pod_${shipmentIdForRemote}_",
                )
            }
        }
        switchTab(FellahScreen.TRANSPORTER_WALLET)
    }

    fun requestTransporterWithdrawal(
        amountMad: Double,
        methodLabel: String = "تحويل بنكي (RIB)",
        destinationRef: String = "",
    ): Boolean {
        val current = _uiState.value.effectiveTransporterWalletBalanceMad
        if (amountMad < 100.0) {
            showMessage("الحد الأدنى للسحب البنكي هو 100 درهم")
            return false
        }
        if (amountMad > current) {
            showMessage("المبلغ المطلوب يتجاوز الرصيد المتاح (${formatMad(current)})")
            return false
        }
        val cleanMethod = methodLabel.ifBlank { "تحويل بنكي (RIB)" }
        val cleanRef = destinationRef.trim().ifBlank { "التجاري وفابنك • 007...8841" }
        val tx = WalletTransaction(
            id = "twd_${System.currentTimeMillis()}",
            titleAr = "سحب عبر $cleanMethod ($cleanRef)",
            dateAr = "قيد المعالجة • الآن",
            amountMad = amountMad,
            isCredit = false,
            statusAr = "قيد التحويل",
        )
        _uiState.update { state ->
            state.copy(
                transporterWalletBalanceMad = (state.transporterWalletBalanceMad - amountMad).coerceAtLeast(0.0),
                transporterWalletTransactions = listOf(tx) + state.transporterWalletTransactions,
                snackbarMessage = "تم إرسال طلب سحب ${formatMad(amountMad)} عبر $cleanMethod",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch {
                val res = supabase.requestWithdrawalAtomic(
                    amountMad = amountMad,
                    titleAr = tx.titleAr,
                    rib = cleanRef,
                    payoutMethod = cleanMethod,
                )
                if (res is SupabaseResult.Error) {
                    _uiState.update { st ->
                        st.copy(
                            transporterWalletBalanceMad = st.transporterWalletBalanceMad + amountMad,
                            transporterWalletTransactions = st.transporterWalletTransactions.filterNot { it.id == tx.id },
                            snackbarMessage = res.message,
                        )
                    }
                }
            }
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
        context: Context? = null,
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
        if (supabase.currentSession != null) {
            viewModelScope.launch {
                var remotePhotoUrl = photoUri?.takeIf { it.startsWith("https://") }
                if (context != null && !photoUri.isNullOrBlank() && !photoUri.startsWith("https://")) {
                    readAndCompressImageBytes(context, photoUri)?.let { (bytes, mime) ->
                        val up = supabase.uploadMediaBytes(
                            folder = "incidents",
                            fileName = "${report.id}.jpg",
                            bytes = bytes,
                            contentType = mime,
                        )
                        if (up is SupabaseResult.Success) remotePhotoUrl = up.data
                    }
                }
                supabase.insertFieldIncident(
                    incidentId = report.id,
                    tripId = tripId,
                    categoryAr = categoryAr,
                    description = cleanDesc,
                    photoUrl = remotePhotoUrl,
                )
            }
        }
    }

    fun updateLiveTruckCoordinates(
        jobId: String,
        lat: Double,
        lng: Double,
        speedKmh: Int = 65,
        sourceLabel: String = "GPS الجهاز",
    ) {
        val job = _uiState.value.transporterJobs.firstOrNull { it.id == jobId } ?: return
        _uiState.update { state ->
            state.copy(
                transporterJobs = state.transporterJobs.map {
                    if (it.id == jobId) {
                        it.copy(currentLat = lat, currentLng = lng, speedKmh = speedKmh)
                    } else it
                },
                shipments = state.shipments.map { shp ->
                    if (shp.id == job.supabaseShipmentId || (job.orderId.isNotBlank() && shp.orderId == job.orderId)) {
                        shp.copy(currentLat = lat, currentLng = lng)
                    } else shp
                },
                snackbarMessage = "تم بث موقعك الحقيقي ($sourceLabel) إلى الفلاح والتاجر",
            )
        }
        job.supabaseShipmentId?.let { id ->
            if (supabase.currentSession != null && !_uiState.value.isOffline) {
                viewModelScope.launch {
                    supabase.updateTransporterShipmentStage(id, "IN_TRANSIT", lat = lat, lng = lng)
                }
            } else {
                enqueueOfflineAction(
                    type = "LIVE_GPS",
                    payload = org.json.JSONObject().apply {
                        put("shipmentId", id)
                        put("status", "IN_TRANSIT")
                        put("lat", lat)
                        put("lng", lng)
                    },
                    dedupPrefix = "gps_${id}_",
                )
            }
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
                shipments = state.shipments.map { shp ->
                    if (shp.id == job.supabaseShipmentId || (job.orderId.isNotBlank() && shp.orderId == job.orderId)) {
                        shp.copy(currentLat = nextLat, currentLng = nextLng)
                    } else shp
                },
                snackbarMessage = "تم بث الإحداثيات الحية إلى الفلاح والتاجر عبر Supabase",
            )
        }
        job.supabaseShipmentId?.let { id ->
            if (supabase.currentSession != null && !_uiState.value.isOffline) {
                viewModelScope.launch {
                    supabase.updateTransporterShipmentStage(id, "IN_TRANSIT", lat = nextLat, lng = nextLng)
                }
            } else {
                enqueueOfflineAction(
                    type = "LIVE_GPS",
                    payload = org.json.JSONObject().apply {
                        put("shipmentId", id)
                        put("status", "IN_TRANSIT")
                        put("lat", nextLat)
                        put("lng", nextLng)
                    },
                    dedupPrefix = "gps_${id}_",
                )
            }
        }
    }

    fun reviewVerificationAsAdmin(submissionId: String, approve: Boolean) {
        val nextStatus = if (approve) VerificationStatus.VERIFIED else VerificationStatus.REJECTED
        _uiState.update { state ->
            state.copy(
                adminPendingVerifications = state.adminPendingVerifications.map {
                    if (it.id == submissionId) it.copy(status = nextStatus) else it
                },
                verificationSubmissions = state.verificationSubmissions.map {
                    if (it.id == submissionId) it.copy(status = nextStatus) else it
                },
                snackbarMessage = if (approve) "تمت الموافقة وتوثيق الحساب بنجاح ✓" else "تم رفض طلب التوثيق",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch {
                val res = supabase.reviewVerificationAsAdmin(submissionId, approve)
                if (res is SupabaseResult.Error) showMessage(res.message)
            }
        }
    }

    fun reviewWithdrawalAsAdmin(txId: String, approve: Boolean) {
        val nextStatusAr = if (approve) "مكتملة" else "مرفوضة"
        _uiState.update { state ->
            state.copy(
                adminPendingWithdrawals = state.adminPendingWithdrawals.map {
                    if (it.id == txId) it.copy(statusAr = nextStatusAr) else it
                },
                walletTransactions = state.walletTransactions.map {
                    if (it.id == txId) it.copy(statusAr = nextStatusAr) else it
                },
                transporterWalletTransactions = state.transporterWalletTransactions.map {
                    if (it.id == txId) it.copy(statusAr = nextStatusAr) else it
                },
                snackbarMessage = if (approve) "تم اعتماد التحويل البنكي ($txId) ✓" else "تم رفض طلب السحب ($txId)",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch {
                val res = supabase.reviewWithdrawalAsAdmin(txId, approve)
                if (res is SupabaseResult.Error) showMessage(res.message)
            }
        }
    }

    // ------------------------------------------------------------------------
    // Market-Gap & Operational Readiness Actions
    // ------------------------------------------------------------------------

    fun sendPhoneOtp(phone: String) {
        val clean = phone.trim().replace(" ", "")
        if (clean.length < 9) {
            _uiState.update { it.copy(authError = "يرجى إدخال رقم هاتف مغربي صحيح (+212...)") }
            return
        }
        if (!supabase.isConfigured) {
            _uiState.update {
                it.copy(
                    otpCodeSent = true,
                    authError = null,
                    snackbarMessage = "وضع المعاينة المحلي: أدخل أي رمز من 6 أرقام للمتابعة (لتفعيل SMS الحقيقي اربط مزوّد SMS في Supabase Auth)",
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            when (val res = supabase.sendPhoneOtp(clean)) {
                is SupabaseResult.Success -> _uiState.update {
                    it.copy(
                        authLoading = false,
                        otpCodeSent = true,
                        snackbarMessage = "تم إرسال رمز التحقق عبر SMS إلى $clean",
                    )
                }
                is SupabaseResult.Error -> _uiState.update {
                    it.copy(authLoading = false, authError = res.message)
                }
                SupabaseResult.NotConfigured -> _uiState.update {
                    it.copy(authLoading = false, otpCodeSent = true)
                }
            }
        }
    }

    fun verifyPhoneOtp(phone: String, code: String, fullName: String) {
        val cleanCode = code.trim()
        if (cleanCode.length < 4) {
            _uiState.update { it.copy(authError = "يرجى إدخال رمز التحقق المكون من 6 أرقام") }
            return
        }
        val currentRole = _uiState.value.userRole
        if (!supabase.isConfigured) {
            val target = when (currentRole) {
                UserRole.FARMER -> FellahScreen.FARMER_HOME
                UserRole.TRADER -> FellahScreen.HOME
                UserRole.TRANSPORTER -> FellahScreen.TRANSPORTER_HOME
            }
            _uiState.update {
                it.copy(
                    isLoggedIn = true,
                    otpCodeSent = false,
                    authError = null,
                    userPhone = phone.trim(),
                    userName = fullName.ifBlank { it.userName },
                    currentScreen = target,
                    backStack = emptyList(),
                    snackbarMessage = "تم الدخول برقم الهاتف (وضع المعاينة المحلي)",
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            when (val res = supabase.verifyPhoneOtp(phone, cleanCode, currentRole, fullName)) {
                is SupabaseResult.Success -> {
                    val session = res.data
                    val resolvedRole = UserRole.fromBackend(session.role) ?: currentRole
                    val target = when (resolvedRole) {
                        UserRole.FARMER -> FellahScreen.FARMER_HOME
                        UserRole.TRADER -> FellahScreen.HOME
                        UserRole.TRANSPORTER -> FellahScreen.TRANSPORTER_HOME
                    }
                    _uiState.update {
                        it.copy(
                            isLoggedIn = true,
                            authLoading = false,
                            otpCodeSent = false,
                            authUserId = session.userId,
                            userRole = resolvedRole,
                            userPhone = phone.trim(),
                            userName = session.fullName.ifBlank { it.userName },
                            currentScreen = target,
                            backStack = emptyList(),
                            snackbarMessage = "تم التحقق من الرقم وتسجيل الدخول بنجاح ✓",
                        )
                    }
                    startRealtimeIfAuthenticated()
                    syncFromSupabaseIfConfigured(showFeedback = false)
                }
                is SupabaseResult.Error -> _uiState.update {
                    it.copy(authLoading = false, authError = res.message)
                }
                SupabaseResult.NotConfigured -> _uiState.update { it.copy(authLoading = false) }
            }
        }
    }

    fun sendDirectVoiceNote(
        threadId: String,
        threadType: ChatThreadType,
        partnerName: String,
        partnerPhone: String,
        voicePath: String,
        durationSec: Int,
    ) {
        val stateSnap = _uiState.value
        val msg = DirectChatMessage(
            id = "dm_vn_${System.currentTimeMillis()}",
            threadId = threadId,
            threadType = threadType,
            partnerName = partnerName,
            partnerPhone = partnerPhone,
            senderName = stateSnap.userName.ifBlank { "فلاح" },
            text = "رسالة صوتية مسجلة (${durationSec.coerceAtLeast(1)} ث)",
            timeLabel = "الآن",
            isFromMe = true,
            voiceNoteUri = voicePath,
            voiceDurationSec = durationSec.coerceAtLeast(1),
        )
        _uiState.update {
            it.copy(
                directMessages = it.directMessages + msg,
                activeChatThreadId = threadId,
                snackbarMessage = "تم إرسال الرسالة الصوتية ✓",
            )
        }
    }

    fun refreshWholesalePrices() {
        if (!supabase.isConfigured || _uiState.value.isOffline) {
            showMessage("يتم عرض الأسعار الاسترشادية المحفوظة (فعّل Supabase لتحديث مباشر)")
            return
        }
        viewModelScope.launch {
            when (val res = supabase.fetchWholesalePrices()) {
                is SupabaseResult.Success -> if (res.data.isNotEmpty()) {
                    _uiState.update { it.copy(wholesalePrices = res.data, snackbarMessage = "تم تحديث أسعار أسواق الجملة ✓") }
                } else {
                    showMessage("لم تُضاف أسعار جديدة في قاعدة البيانات بعد")
                }
                is SupabaseResult.Error -> showMessage(res.message)
                SupabaseResult.NotConfigured -> Unit
            }
        }
    }

    fun bookColdStorage(hub: ColdStorageHub, cropName: String, tons: Double, days: Int) {
        val safeTons = tons.coerceAtLeast(0.5)
        val safeDays = days.coerceAtLeast(1)
        val total = safeTons * safeDays * hub.ratePerTonDayMad
        val booking = ColdStorageBooking(
            id = "csb_${System.currentTimeMillis()}",
            hubId = hub.id,
            hubNameAr = hub.nameAr,
            cropNameAr = cropName,
            quantityTons = safeTons,
            durationDays = safeDays,
            totalMad = total,
        )
        _uiState.update { st ->
            st.copy(
                coldStorageBookings = listOf(booking) + st.coldStorageBookings,
                coldStorageHubs = st.coldStorageHubs.map {
                    if (it.id == hub.id) it.copy(availableTons = (it.availableTons - safeTons.toInt()).coerceAtLeast(0)) else it
                },
                snackbarMessage = "تم تسجيل حجز التبريد في ${hub.nameAr} بقيمة ${formatMad(total)} ✓",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch { supabase.insertColdStorageBooking(booking) }
        }
    }

    fun createEscrowDispute(
        orderId: String,
        counterpart: String,
        reason: DisputeReason,
        description: String,
        amountMad: Double,
        photoUri: String? = null,
        context: Context? = null,
    ) {
        val dispute = EscrowDispute(
            id = "disp_${System.currentTimeMillis()}",
            orderId = orderId,
            openedByName = _uiState.value.userName.ifBlank { "مستخدم" },
            counterpartName = counterpart,
            reason = reason,
            description = description,
            disputedAmountMad = amountMad,
            evidencePhotoUri = photoUri,
            status = DisputeStatus.OPEN,
        )
        _uiState.update {
            it.copy(
                escrowDisputes = listOf(dispute) + it.escrowDisputes,
                snackbarMessage = "تم فتح النزاع وتجميد ضمان الطلب #$orderId مؤقتاً للمراجعة",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch {
                var remoteUrl = photoUri?.takeIf { it.startsWith("https://") }
                if (context != null && !photoUri.isNullOrBlank() && !photoUri.startsWith("https://")) {
                    readAndCompressImageBytes(context, photoUri)?.let { (bytes, mime) ->
                        val up = supabase.uploadMediaBytes("disputes", "${dispute.id}.jpg", bytes, mime)
                        if (up is SupabaseResult.Success) remoteUrl = up.data
                    }
                }
                supabase.insertEscrowDispute(dispute, evidenceUrl = remoteUrl)
            }
        }
    }

    fun resolveEscrowDisputeAsAdmin(disputeId: String, resolution: DisputeStatus, note: String) {
        _uiState.update { st ->
            st.copy(
                escrowDisputes = st.escrowDisputes.map {
                    if (it.id == disputeId) it.copy(status = resolution, adminNote = note) else it
                },
                snackbarMessage = "تم تحديث قرار الوساطة: ${resolution.labelAr}",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch {
                val res = supabase.resolveDisputeAsAdmin(disputeId, resolution, note)
                if (res is SupabaseResult.Error) showMessage(res.message)
            }
        }
    }

    fun submitMutualRating(
        orderId: String,
        targetName: String,
        targetRole: UserRole,
        stars: Int,
        comment: String,
    ) {
        val rating = MutualRating(
            id = "mr_${System.currentTimeMillis()}",
            orderId = orderId,
            fromName = _uiState.value.userName.ifBlank { "مستخدم" },
            fromRole = _uiState.value.userRole,
            toName = targetName,
            toRole = targetRole,
            stars = stars.coerceIn(1, 5),
            comment = comment,
        )
        _uiState.update {
            it.copy(
                mutualRatings = listOf(rating) + it.mutualRatings,
                snackbarMessage = "شكراً لك! تم تسجيل تقييمك ($stars نجوم) لـ $targetName",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch { supabase.insertMutualRating(rating) }
        }
    }

    fun postReturnTrip(origin: String, destination: String, feeMad: Double, cargoHint: String) {
        val id = "#RET-${(1000..9999).random()}"
        val newJob = TransporterJob(
            id = id,
            originTitleAr = origin,
            originAddressAr = "$origin — نقطة انطلاق العودة",
            farmerNameAr = _uiState.value.userName.ifBlank { "ناقل معتمد" },
            destinationTitleAr = destination,
            destinationAddressAr = "$destination — وجهة العودة",
            traderNameAr = "مفتوح للحجز (Retour à vide)",
            productTitleAr = "رحلة عودة فارغة مخفضة",
            cargoSummaryAr = cargoHint.ifBlank { "مساحة شحن متاحة بسعر مخفض" },
            weightLabelAr = _uiState.value.vehicleProfile.maxCapacity,
            distanceKm = 320,
            remainingKm = 320,
            feeMad = feeMad,
            requiresCooling = true,
            coolingTempLabel = "4°C",
            status = TransporterTripStatus.OPEN,
            isReturnTrip = true,
        )
        _uiState.update {
            it.copy(
                transporterJobs = listOf(newJob) + it.transporterJobs,
                snackbarMessage = "تم نشر رحلة العودة الفارغة $id بسعر ${formatMad(feeMad)} ✓",
            )
        }
    }

    fun registerPushDeviceToken(token: String) {
        if (supabase.currentSession != null && !_uiState.value.isOffline && token.isNotBlank()) {
            viewModelScope.launch { supabase.registerDeviceToken(token) }
        }
    }

    fun selectNationalRegion(region: String) {
        _uiState.update { it.copy(selectedNationalRegion = region) }
    }

    private fun isCurrentUserBlockedFromAction(isBidAction: Boolean = false): Boolean {
        val st = _uiState.value
        if (st.isAdminAccount) return false
        return when (st.currentUserAccountStatus) {
            AdminUserAccountStatus.BANNED -> {
                showMessage(st.currentUserStatusReasonAr.ifBlank { "حسابك محظور حالياً من تنفيذ هذه العملية." })
                true
            }
            AdminUserAccountStatus.SUSPENDED -> {
                showMessage(st.currentUserStatusReasonAr.ifBlank { "حسابك معلق مؤقتاً ولا يمكنك تنفيذ هذه العملية." })
                true
            }
            AdminUserAccountStatus.BID_RESTRICTED -> {
                if (isBidAction) {
                    showMessage(st.currentUserStatusReasonAr.ifBlank { "حسابك مقيد عن المزايدة حالياً." })
                    true
                } else false
            }
            AdminUserAccountStatus.ACTIVE -> false
        }
    }

    fun joinGroupInputDeal(dealId: String, qty: Int) {
        if (!_uiState.value.adminFeatureFlags.groupInputBuyEnabled && !_uiState.value.isAdminAccount) {
            showMessage("خدمة الشراء الجماعي متوقفة مؤقتاً للصيانة.")
            return
        }
        if (isCurrentUserBlockedFromAction()) return
        val deal = _uiState.value.groupInputDeals.firstOrNull { it.id == dealId } ?: return
        if (!deal.isOpen) {
            showMessage("تم إغلاق هذا العرض الجماعي.")
            return
        }
        val safeQty = qty.coerceAtLeast(1)
        _uiState.update { st ->
            st.copy(
                groupInputDeals = st.groupInputDeals.map { d ->
                    if (d.id == dealId) {
                        d.copy(
                            pledgedQty = d.pledgedQty + safeQty,
                            participantsCount = if (d.joinedByMeQty == 0) d.participantsCount + 1 else d.participantsCount,
                            joinedByMeQty = d.joinedByMeQty + safeQty,
                        )
                    } else d
                },
                snackbarMessage = "تم تسجيل انضمامك للطلب الجماعي (+$safeQty) بثمن المصنع ✓",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch {
                when (val res = supabase.joinGroupInputDealAtomic(dealId, safeQty)) {
                    is SupabaseResult.Success -> {
                        val (pledged, participants) = res.data
                        _uiState.update { st ->
                            st.copy(
                                groupInputDeals = st.groupInputDeals.map { d ->
                                    if (d.id == dealId) d.copy(pledgedQty = pledged, participantsCount = participants) else d
                                }
                            )
                        }
                    }
                    is SupabaseResult.Error -> showMessage(res.message)
                    SupabaseResult.NotConfigured -> Unit
                }
            }
        }
    }

    fun createPreHarvestContract(
        buyerName: String,
        cropName: String,
        qtyKg: Int,
        pricePerKg: Double,
        frequency: ContractFrequency,
        harvestDateLabel: String,
        region: String,
    ) {
        if (!_uiState.value.adminFeatureFlags.preHarvestContractsEnabled && !_uiState.value.isAdminAccount) {
            showMessage("خدمة العقود الموسمية متوقفة مؤقتاً.")
            return
        }
        if (isCurrentUserBlockedFromAction()) return
        val contract = PreHarvestContract(
            id = "phc_${System.currentTimeMillis()}",
            buyerNameAr = buyerName,
            farmerNameAr = _uiState.value.userName.ifBlank { "تعاونية فلاح ماركت" },
            cropNameAr = cropName,
            qtyPerDeliveryKg = qtyKg.coerceAtLeast(10),
            agreedPricePerKgMad = pricePerKg.coerceAtLeast(0.5),
            frequency = frequency,
            harvestDateLabel = harvestDateLabel,
            regionAr = region,
            status = SupplyContractStatus.OPEN,
        )
        _uiState.update {
            it.copy(
                preHarvestContracts = listOf(contract) + it.preHarvestContracts,
                snackbarMessage = "تم حفظ العقد الموسمي لمحصول $cropName ✓",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch {
                when (val res = supabase.insertPreHarvestContract(contract)) {
                    is SupabaseResult.Error -> showMessage(res.message)
                    else -> Unit
                }
            }
        }
    }

    fun updateContractStatus(contractId: String, status: SupplyContractStatus) {
        val target = _uiState.value.preHarvestContracts.firstOrNull { it.id == contractId }
        _uiState.update { st ->
            st.copy(
                preHarvestContracts = st.preHarvestContracts.map { c ->
                    if (c.id == contractId) c.copy(status = status) else c
                },
                snackbarMessage = "تم تحديث حالة العقد: ${status.labelAr}",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch {
                supabase.updatePreHarvestContractStatus(contractId, status)
                if (_uiState.value.isAdminAccount && target != null) {
                    supabase.logAdminAudit("تحديث حالة عقد (${status.labelAr})", target.cropNameAr)
                }
            }
        }
    }

    fun bookMachinery(listing: MachineryListing, byHectare: Boolean, qty: Int, dateLabel: String) {
        if (!_uiState.value.adminFeatureFlags.machineryRentalEnabled && !_uiState.value.isAdminAccount) {
            showMessage("خدمة كراء الآليات متوقفة مؤقتاً.")
            return
        }
        if (isCurrentUserBlockedFromAction()) return
        if (!listing.available) {
            showMessage("هذه الآلية غير متاحة للحجز حالياً.")
            return
        }
        val safeQty = qty.coerceAtLeast(1)
        val unitLabel = if (byHectare) "هكتار" else "يوم"
        val unitRate = if (byHectare) listing.pricePerHaMad else listing.pricePerDayMad
        val booking = MachineryBooking(
            id = "mb_${System.currentTimeMillis()}",
            listingId = listing.id,
            listingTitleAr = listing.titleAr,
            unitLabel = unitLabel,
            quantity = safeQty,
            totalMad = unitRate * safeQty,
            dateLabel = dateLabel,
        )
        _uiState.update {
            it.copy(
                machineryBookings = listOf(booking) + it.machineryBookings,
                snackbarMessage = "تم حجز ${listing.type.labelAr} بقيمة ${formatMad(booking.totalMad)} ✓",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch {
                when (val res = supabase.bookMachineryAtomic(listing.id, unitLabel, safeQty, dateLabel)) {
                    is SupabaseResult.Success -> {
                        val (remoteId, totalMad) = res.data
                        if (remoteId.isNotBlank()) {
                            _uiState.update { st ->
                                st.copy(
                                    machineryBookings = st.machineryBookings.map { b ->
                                        if (b.id == booking.id) b.copy(id = remoteId, totalMad = totalMad) else b
                                    }
                                )
                            }
                        }
                    }
                    is SupabaseResult.Error -> showMessage(res.message)
                    SupabaseResult.NotConfigured -> Unit
                }
            }
        }
    }

    fun placeAuctionBid(auctionId: String, amountMad: Double) {
        if (!_uiState.value.adminFeatureFlags.flashAuctionsEnabled && !_uiState.value.isAdminAccount) {
            showMessage("خدمة المزادات السريعة متوقفة مؤقتاً.")
            return
        }
        if (isCurrentUserBlockedFromAction(isBidAction = true)) return
        val target = _uiState.value.flashAuctions.firstOrNull { it.id == auctionId } ?: return
        if (target.isClosed || target.isPaused) {
            showMessage("المزاد متوقف أو مغلق حالياً.")
            return
        }
        if (amountMad <= target.currentBidMad) {
            showMessage("يجب أن يكون العرض أعلى من ${formatMad(target.currentBidMad)}")
            return
        }
        val bidder = _uiState.value.userName.ifBlank { "مشارك فلاح ماركت" }
        _uiState.update { st ->
            st.copy(
                flashAuctions = st.flashAuctions.map { a ->
                    if (a.id == auctionId) {
                        a.copy(
                            currentBidMad = amountMad,
                            highestBidderName = bidder,
                            bidsCount = a.bidsCount + 1,
                        )
                    } else a
                },
                snackbarMessage = "تم تسجيل مزايدتك بمبلغ ${formatMad(amountMad)} ✓",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch {
                when (val res = supabase.placeFlashAuctionBidAtomic(auctionId, bidder, amountMad)) {
                    is SupabaseResult.Success -> {
                        val (serverBid, serverCount) = res.data
                        _uiState.update { st ->
                            st.copy(
                                flashAuctions = st.flashAuctions.map { a ->
                                    if (a.id == auctionId) a.copy(currentBidMad = serverBid, bidsCount = serverCount) else a
                                }
                            )
                        }
                    }
                    is SupabaseResult.Error -> showMessage(res.message)
                    SupabaseResult.NotConfigured -> Unit
                }
            }
        }
    }

    fun createFlashAuction(cropName: String, weightKg: Int, startPriceMad: Double, hoursLeft: Int, region: String) {
        if (!_uiState.value.adminFeatureFlags.flashAuctionsEnabled && !_uiState.value.isAdminAccount) {
            showMessage("خدمة المزادات السريعة متوقفة مؤقتاً.")
            return
        }
        if (isCurrentUserBlockedFromAction()) return
        val auction = FlashAuction(
            id = "auc_${System.currentTimeMillis()}",
            cropNameAr = cropName,
            sellerNameAr = _uiState.value.userName.ifBlank { "تعاونية فلاح ماركت" },
            regionAr = region,
            weightKg = weightKg.coerceAtLeast(10),
            startPriceMad = startPriceMad.coerceAtLeast(50.0),
            currentBidMad = startPriceMad.coerceAtLeast(50.0),
            highestBidderName = "",
            bidsCount = 0,
            minutesRemaining = (hoursLeft.coerceIn(1, 24)) * 60,
        )
        _uiState.update {
            it.copy(
                flashAuctions = listOf(auction) + it.flashAuctions,
                snackbarMessage = "تم نشر المزاد السريع لمدة $hoursLeft ساعات ✓",
            )
        }
    }

    fun redeemReferralCode(rawCode: String) {
        if (!_uiState.value.adminFeatureFlags.referralProgramEnabled && !_uiState.value.isAdminAccount) {
            showMessage("برنامج الولاء والإحالة متوقف مؤقتاً.")
            return
        }
        if (isCurrentUserBlockedFromAction()) return
        val code = rawCode.trim().uppercase()
        val ref = _uiState.value.referralSummary
        val discountPct = _uiState.value.adminFeeConfig.referralDiscountPct
        if (code.length < 4) {
            showMessage("أدخل كود إحالة صحيح")
            return
        }
        if (code == ref.myCode) {
            showMessage("لا يمكن استخدام كود الإحالة الخاص بك")
            return
        }
        if (code in ref.redeemedCodes) {
            showMessage("تم استخدام هذا الكود مسبقاً")
            return
        }
        _uiState.update {
            it.copy(
                referralSummary = ref.copy(
                    invitedCount = ref.invitedCount + 1,
                    commissionDiscountPct = (ref.commissionDiscountPct + discountPct).coerceAtMost(35),
                    earnedDiscountsCount = ref.earnedDiscountsCount + 1,
                    redeemedCodes = ref.redeemedCodes + code,
                ),
                snackbarMessage = "تم تفعيل كود الإحالة $code وإضافة خصم $discountPct% على العمولة ✓",
            )
        }
        if (supabase.currentSession != null && !_uiState.value.isOffline) {
            viewModelScope.launch {
                when (val res = supabase.applyReferralCodeAtomic(code)) {
                    is SupabaseResult.Error -> showMessage(res.message)
                    else -> Unit
                }
            }
        }
    }

    fun setSimpleVoiceMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                simpleVoiceModeEnabled = enabled,
                snackbarMessage = if (enabled) "تم تفعيل وضع الصوت والملاحة المبسطة" else "تم إيقاف وضع الصوت المبسط",
            )
        }
    }

    private fun appendAuditEntry(actionLabel: String, targetLabel: String, reason: String = "") {
        val entry = AdminAuditEntry(
            id = "aud_${System.currentTimeMillis()}_${(100..999).random()}",
            actionLabelAr = actionLabel,
            targetLabelAr = targetLabel,
            reasonAr = reason.trim(),
            timeLabel = "الآن",
        )
        _uiState.update { st ->
            st.copy(adminAuditLog = (listOf(entry) + st.adminAuditLog).take(60))
        }
    }

    private fun persistAuditInCloud(actionLabel: String, targetLabel: String, reason: String = "") {
        if (supabase.currentSession != null && _uiState.value.isAdminAccount && !_uiState.value.isOffline) {
            viewModelScope.launch {
                supabase.logAdminAudit(actionLabel, targetLabel, reason)
            }
        }
    }

    fun updateAdminManagedUserStatus(
        userId: String,
        newStatus: AdminUserAccountStatus,
        reason: String,
    ) {
        val target = _uiState.value.adminManagedUsers.firstOrNull { it.id == userId } ?: return
        _uiState.update { st ->
            st.copy(
                adminManagedUsers = st.adminManagedUsers.map { u ->
                    if (u.id == userId) {
                        u.copy(status = newStatus, statusReasonAr = if (newStatus == AdminUserAccountStatus.ACTIVE) "" else reason.trim())
                    } else u
                },
                snackbarMessage = "تم تحديث حالة ${target.nameAr}: ${newStatus.labelAr}",
            )
        }
        val label = "تغيير حالة مستخدم (${newStatus.labelAr})"
        appendAuditEntry(label, target.nameAr, reason)
        if (supabase.currentSession != null && _uiState.value.isAdminAccount && !_uiState.value.isOffline) {
            viewModelScope.launch {
                when (val res = supabase.updateAdminUserStatus(userId, newStatus, reason)) {
                    is SupabaseResult.Error -> showMessage(res.message)
                    else -> Unit
                }
            }
        }
    }

    fun toggleAuctionPaused(auctionId: String) {
        val target = _uiState.value.flashAuctions.firstOrNull { it.id == auctionId } ?: return
        val nextPaused = !target.isPaused
        _uiState.update { st ->
            st.copy(
                flashAuctions = st.flashAuctions.map { a ->
                    if (a.id == auctionId) a.copy(isPaused = nextPaused) else a
                },
                snackbarMessage = if (nextPaused) "تم إيقاف المزاد مؤقتاً" else "تم استئناف المزاد",
            )
        }
        val label = if (nextPaused) "إيقاف مزاد مؤقت" else "استئناف مزاد"
        appendAuditEntry(label, target.cropNameAr)
        if (supabase.currentSession != null && _uiState.value.isAdminAccount && !_uiState.value.isOffline) {
            viewModelScope.launch {
                supabase.updateFlashAuctionPaused(auctionId, nextPaused)
                supabase.logAdminAudit(label, target.cropNameAr)
            }
        }
    }

    fun extendAuctionTime(auctionId: String, extraMinutes: Int = 120) {
        val target = _uiState.value.flashAuctions.firstOrNull { it.id == auctionId } ?: return
        val extraHours = (extraMinutes / 60).coerceAtLeast(1)
        _uiState.update { st ->
            st.copy(
                flashAuctions = st.flashAuctions.map { a ->
                    if (a.id == auctionId) a.copy(minutesRemaining = a.minutesRemaining + extraMinutes, isClosed = false) else a
                },
                snackbarMessage = "تم تمديد وقت المزاد +$extraHours ساعة",
            )
        }
        appendAuditEntry("تمديد مزاد (+$extraHours س)", target.cropNameAr)
        if (supabase.currentSession != null && _uiState.value.isAdminAccount && !_uiState.value.isOffline) {
            viewModelScope.launch {
                supabase.extendFlashAuctionAsAdmin(auctionId, extraHours)
            }
        }
    }

    fun toggleAuctionClosed(auctionId: String) {
        val target = _uiState.value.flashAuctions.firstOrNull { it.id == auctionId } ?: return
        val nextClosed = !target.isClosed
        _uiState.update { st ->
            st.copy(
                flashAuctions = st.flashAuctions.map { a ->
                    if (a.id == auctionId) a.copy(isClosed = nextClosed, isPaused = false) else a
                },
                snackbarMessage = if (nextClosed) "تم إغلاق المزاد" else "تم إعادة فتح المزاد",
            )
        }
        val label = if (nextClosed) "إغلاق مزاد" else "إعادة فتح مزاد"
        appendAuditEntry(label, target.cropNameAr)
        if (supabase.currentSession != null && _uiState.value.isAdminAccount && !_uiState.value.isOffline) {
            viewModelScope.launch {
                supabase.updateFlashAuctionClosed(auctionId, nextClosed)
                supabase.logAdminAudit(label, target.cropNameAr)
            }
        }
    }

    fun toggleGroupDealOpen(dealId: String) {
        val target = _uiState.value.groupInputDeals.firstOrNull { it.id == dealId } ?: return
        val nextOpen = !target.isOpen
        _uiState.update { st ->
            st.copy(
                groupInputDeals = st.groupInputDeals.map { d ->
                    if (d.id == dealId) d.copy(isOpen = nextOpen) else d
                },
                snackbarMessage = if (nextOpen) "تم فتح عرض الشراء الجماعي" else "تم إغلاق عرض الشراء الجماعي",
            )
        }
        val label = if (nextOpen) "فتح شراء جماعي" else "إغلاق شراء جماعي"
        appendAuditEntry(label, target.titleAr)
        if (supabase.currentSession != null && _uiState.value.isAdminAccount && !_uiState.value.isOffline) {
            viewModelScope.launch {
                supabase.updateGroupInputDealOpen(dealId, nextOpen)
                supabase.logAdminAudit(label, target.titleAr)
            }
        }
    }

    fun toggleMachineryAvailable(listingId: String) {
        val target = _uiState.value.machineryListings.firstOrNull { it.id == listingId } ?: return
        val nextAvail = !target.available
        _uiState.update { st ->
            st.copy(
                machineryListings = st.machineryListings.map { m ->
                    if (m.id == listingId) m.copy(available = nextAvail) else m
                },
                snackbarMessage = if (nextAvail) "تم تفعيل الآلية للكراء" else "تم تعطيل الآلية مؤقتاً",
            )
        }
        val label = if (nextAvail) "تفعيل آلية" else "تعطيل آلية"
        appendAuditEntry(label, target.titleAr)
        if (supabase.currentSession != null && _uiState.value.isAdminAccount && !_uiState.value.isOffline) {
            viewModelScope.launch {
                supabase.updateMachineryAvailable(listingId, nextAvail)
                supabase.logAdminAudit(label, target.titleAr)
            }
        }
    }

    fun toggleColdStorageHubActive(hubId: String) {
        val target = _uiState.value.coldStorageHubs.firstOrNull { it.id == hubId } ?: return
        val nextActive = !target.isActive
        _uiState.update { st ->
            st.copy(
                coldStorageHubs = st.coldStorageHubs.map { h ->
                    if (h.id == hubId) h.copy(isActive = nextActive) else h
                },
                snackbarMessage = if (nextActive) "تم تفعيل محطة التبريد" else "تم تعطيل محطة التبريد",
            )
        }
        val label = if (nextActive) "تفعيل محطة تبريد" else "تعطيل محطة تبريد"
        appendAuditEntry(label, target.nameAr)
        if (supabase.currentSession != null && _uiState.value.isAdminAccount && !_uiState.value.isOffline) {
            viewModelScope.launch {
                supabase.updateColdStorageHubActive(hubId, nextActive)
                supabase.logAdminAudit(label, target.nameAr)
            }
        }
    }

    fun adminAddWholesalePrice(city: WholesaleMarketCity, cropName: String, avgPriceMad: Double) {
        val cleanCrop = cropName.trim()
        if (cleanCrop.isBlank() || avgPriceMad <= 0.0) return
        val minP = (avgPriceMad * 0.88)
        val maxP = (avgPriceMad * 1.12)
        val entry = WholesalePriceEntry(
            id = "wp_adm_${System.currentTimeMillis()}",
            city = city,
            cropNameAr = cleanCrop,
            unitAr = "كغ",
            minPriceMad = minP,
            maxPriceMad = maxP,
            avgPriceMad = avgPriceMad,
            trendPercent = 0.0,
            updatedLabel = "تحديث الإدارة الآن",
        )
        _uiState.update { st ->
            st.copy(
                wholesalePrices = listOf(entry) + st.wholesalePrices,
                snackbarMessage = "تم تحديث سعر الجملة: $cleanCrop (${String.format(Locale.US, "%.2f", avgPriceMad)} د.م)",
            )
        }
        val target = "$cleanCrop • ${city.labelAr}"
        appendAuditEntry("تحديث مؤشر الجملة", target)
        if (supabase.currentSession != null && _uiState.value.isAdminAccount && !_uiState.value.isOffline) {
            viewModelScope.launch {
                supabase.insertWholesalePriceAsAdmin(entry)
                supabase.logAdminAudit("تحديث مؤشر الجملة", target)
            }
        }
    }

    fun updateAdminFeatureFlags(update: (AdminFeatureFlags) -> AdminFeatureFlags, labelAr: String, enabled: Boolean) {
        val nextFlags = update(_uiState.value.adminFeatureFlags)
        val currentFees = _uiState.value.adminFeeConfig
        val actionLabel = if (enabled) "تفعيل ميزة" else "تعطيل ميزة"
        _uiState.update { st ->
            st.copy(
                adminFeatureFlags = nextFlags,
                snackbarMessage = if (enabled) "تم تفعيل: $labelAr" else "تم تعطيل: $labelAr",
            )
        }
        appendAuditEntry(actionLabel, labelAr)
        if (supabase.currentSession != null && _uiState.value.isAdminAccount && !_uiState.value.isOffline) {
            viewModelScope.launch {
                when (val res = supabase.updatePlatformSettingsAsAdmin(nextFlags, currentFees, actionLabel, labelAr)) {
                    is SupabaseResult.Error -> showMessage(res.message)
                    else -> Unit
                }
            }
        }
    }

    fun updateAdminFeeConfig(config: AdminFeeConfig) {
        val safeConfig = config.copy(
            commissionPct = config.commissionPct.coerceIn(0.0, 20.0),
            transportBaseFeeMad = config.transportBaseFeeMad.coerceIn(0.0, 5000.0),
            escrowHoldHours = config.escrowHoldHours.coerceIn(6, 240),
            referralDiscountPct = config.referralDiscountPct.coerceIn(0, 50),
        )
        val reason = "عمولة ${String.format(Locale.US, "%.1f", safeConfig.commissionPct)}% • ضمان ${safeConfig.escrowHoldHours} س"
        _uiState.update { st ->
            st.copy(
                adminFeeConfig = safeConfig,
                snackbarMessage = "تم حفظ إعدادات العمولات والضمان",
            )
        }
        appendAuditEntry("تعديل رسوم المنصة", reason)
        if (supabase.currentSession != null && _uiState.value.isAdminAccount && !_uiState.value.isOffline) {
            viewModelScope.launch {
                when (val res = supabase.updatePlatformSettingsAsAdmin(_uiState.value.adminFeatureFlags, safeConfig, "تعديل رسوم المنصة", reason)) {
                    is SupabaseResult.Error -> showMessage(res.message)
                    else -> Unit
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

private fun defaultSampleAdminUsers(): List<AdminManagedUser> = listOf(
    AdminManagedUser("usr_f1", "تعاونية سوس الفلاحية", "+212661208419", "سوس ماسة", UserRole.FARMER, VerificationStatus.VERIFIED, AdminUserAccountStatus.ACTIVE, 4.9, 64),
    AdminManagedUser("usr_t1", "شركة الأطلس للتوزيع", "+212662901122", "الدار البيضاء - سطات", UserRole.TRADER, VerificationStatus.VERIFIED, AdminUserAccountStatus.ACTIVE, 4.7, 38),
    AdminManagedUser("usr_f2", "تعاونية تادلة للزيتون", "+212664556677", "بني ملال - خنيفرة", UserRole.FARMER, VerificationStatus.PENDING, AdminUserAccountStatus.ACTIVE, 4.5, 9),
    AdminManagedUser("usr_d1", "كريم الإدريسي للنقل المبرد", "+212668123456", "فاس - مكناس", UserRole.TRANSPORTER, VerificationStatus.VERIFIED, AdminUserAccountStatus.BID_RESTRICTED, 4.2, 27, "تأخر متكرر في تسليم POD"),
    AdminManagedUser("usr_t2", "تاجر أسواق الشمال", "+212669445588", "طنجة - تطوان - الحسيمة", UserRole.TRADER, VerificationStatus.UNVERIFIED, AdminUserAccountStatus.SUSPENDED, 3.6, 5, "عدم تأكيد الدفع خلال المهلة"),
)

private fun defaultSampleAdminAuditLog(): List<AdminAuditEntry> = listOf(
    AdminAuditEntry("aud_1", "اعتماد شهادة ONSSA", "تعاونية سوس الفلاحية", "مطابقة الوثائق", "منذ 18 د"),
    AdminAuditEntry("aud_2", "تقييد مزادات", "كريم الإدريسي للنقل المبرد", "تأخر متكرر في تسليم POD", "منذ ساعة"),
    AdminAuditEntry("aud_3", "تعليق مؤقت", "تاجر أسواق الشمال", "عدم تأكيد الدفع خلال المهلة", "منذ 3 ساعات"),
)

private fun defaultSampleGroupInputDeals(): List<GroupInputDeal> = listOf(
    GroupInputDeal("gid_npk_1", "سماد NPK 15-15-15 ممتاز للتسميد الأساسي", "مصنع الأسمدة المتوسطي", "سوس ماسة", InputCategory.FERTILIZER, "كيس 50 كغ", 340.0, 265.0, 200, 148, 19, "ينتهي خلال 3 أيام"),
    GroupInputDeal("gid_crates_1", "كاجوات بلاستيك فلاحية معززة (50×30)", "بلاستيك الدار البيضاء الصناعي", "الدار البيضاء - سطات", InputCategory.CRATES, "حزمة 20 كاجو", 580.0, 440.0, 120, 92, 14, "ينتهي خلال يومين"),
    GroupInputDeal("gid_seeds_1", "بذور طماطم هجينة مقاومة للملوحة", "تعاونية البذور المعتمدة", "فاس - مكناس", InputCategory.SEEDS, "علبة 1000 بذرة", 460.0, 355.0, 80, 61, 11, "ينتهي خلال 5 أيام"),
    GroupInputDeal("gid_feed_1", "علف مركب للأبقار الحلوب (بروتين 18%)", "مطحنة تادلة للأعلاف", "بني ملال - خنيفرة", InputCategory.FEED, "كيس 40 كغ", 210.0, 168.0, 300, 210, 24, "ينتهي خلال 4 أيام"),
)

private fun defaultSamplePreHarvestContracts(): List<PreHarvestContract> = listOf(
    PreHarvestContract("phc_demo_1", "مجموعة فنادق مراكش", "تعاونية سوس الفلاحية", "طماطم مائدة ممتازة", 600, 4.90, ContractFrequency.WEEKLY, "كل يوم إثنين — موسم الشتاء", "سوس ماسة", SupplyContractStatus.ACTIVE),
    PreHarvestContract("phc_demo_2", "أسواق البركة للجملة", "ضيعة الأطلس", "بطاطس موسمية", 1500, 3.85, ContractFrequency.BIWEEKLY, "بداية الحصاد — بعد 3 أسابيع", "فاس - مكناس", SupplyContractStatus.OPEN),
)

private fun defaultSampleMachineryListings(): List<MachineryListing> = listOf(
    MachineryListing("mach_1", "جرار Massey Ferguson 110 حصان مع محراث", MachineryType.TRACTOR, "سعيد الكراوي", "+212661445566", "فاس - مكناس", 950.0, 320.0, "مجهز بمحراث عميق وسائق محترف", 4.9),
    MachineryListing("mach_2", "درون رش فلاحية 30 لتر (دقة GPS)", MachineryType.DRONE_SPRAYER, "شركة سوس سمارت أغرو", "+212662778899", "سوس ماسة", 1800.0, 240.0, "رش دقيق يوفر 35% من الدواء والماء", 4.8),
    MachineryListing("mach_3", "حصادة حبوب New Holland CX", MachineryType.HARVESTER, "تعاونية الشاوية للآليات", "+212663112233", "الدار البيضاء - سطات", 2600.0, 520.0, "مناسبة للقمح والشعير بمساحات كبيرة", 4.7),
    MachineryListing("mach_4", "آلة حزم التبن الأوتوماتيكية", MachineryType.BALER, "رشيد بني عامر", "+212664556677", "بني ملال - خنيفرة", 700.0, 190.0, "سرعة حزم عالية مع ربط مزدوج", 4.6),
)

private fun defaultSampleFlashAuctions(): List<FlashAuction> = listOf(
    FlashAuction("auc_demo_1", "فراولة الغرب الطازجة — درجة أولى", "ضيعة لوكوس", "طنجة - تطوان - الحسيمة", 180, 1200.0, 1450.0, "شركة فواكه الشمال", 5, 145),
    FlashAuction("auc_demo_2", "طماطم شيري سوس (تصفية المساء)", "تعاونية آيت عميرة", "سوس ماسة", 320, 1600.0, 1850.0, "تاجر إنزكان المركزي", 4, 82),
    FlashAuction("auc_demo_3", "خس وخضار ورقية مقطوفة اليوم", "تعاونية الرباط الخضراء", "الرباط - سلا - القنيطرة", 95, 420.0, 470.0, "سوق تمارة", 2, 240),
)

private fun defaultSampleAnnualProfitLines(): List<CropProfitLine> = listOf(
    CropProfitLine("طماطم مائدة (سوس)", 84500.0, 7200.0, 4225.0, 18),
    CropProfitLine("حوامض وكليمونتين", 62000.0, 5400.0, 3100.0, 12),
    CropProfitLine("بطاطس موسمية", 41200.0, 4800.0, 2060.0, 9),
    CropProfitLine("زيت زيتون بكر ممتاز", 55800.0, 1900.0, 2790.0, 7),
)

private fun defaultSampleWholesalePrices(): List<WholesalePriceEntry> = listOf(
    WholesalePriceEntry("wp_casa_tom", WholesaleMarketCity.CASABLANCA, "طماطم مائدة", "كغ", 4.50, 6.20, 5.40, 6.5, "اليوم 07:30"),
    WholesalePriceEntry("wp_casa_pot", WholesaleMarketCity.CASABLANCA, "بطاطس موسمية", "كغ", 3.80, 5.00, 4.40, -3.2, "اليوم 07:30"),
    WholesalePriceEntry("wp_casa_oni", WholesaleMarketCity.CASABLANCA, "بصل أحمر", "كغ", 3.20, 4.60, 3.90, 1.8, "اليوم 07:30"),
    WholesalePriceEntry("wp_inez_tom", WholesaleMarketCity.INEZGANE, "طماطم سوس ممتازة", "كغ", 3.60, 5.40, 4.50, 4.0, "اليوم 07:15"),
    WholesalePriceEntry("wp_inez_pep", WholesaleMarketCity.INEZGANE, "فلفل حلو", "كغ", 5.00, 7.20, 6.10, 8.2, "اليوم 07:15"),
    WholesalePriceEntry("wp_inez_cit", WholesaleMarketCity.INEZGANE, "برتقال / حوامض", "كغ", 4.20, 6.00, 5.10, 0.0, "اليوم 07:15"),
    WholesalePriceEntry("wp_mek_oni", WholesaleMarketCity.MEKNES, "بصل مكناسي للتخزين", "كغ", 2.80, 4.10, 3.45, -4.5, "اليوم 07:40"),
    WholesalePriceEntry("wp_mek_oli", WholesaleMarketCity.MEKNES, "زيت زيتون بكر ممتاز", "لتر", 72.0, 86.0, 79.0, 2.5, "اليوم 07:40"),
    WholesalePriceEntry("wp_fes_pot", WholesaleMarketCity.FES, "بطاطس فاس-مكناس", "كغ", 3.50, 4.80, 4.15, -1.2, "اليوم 07:45"),
    WholesalePriceEntry("wp_fes_whe", WholesaleMarketCity.FES, "قمح صلب محلي", "كغ", 4.80, 5.60, 5.20, 0.5, "اليوم 07:45"),
)

private fun defaultSampleColdStorageHubs(): List<ColdStorageHub> = listOf(
    ColdStorageHub("cs_souss_1", "محطة سوس للتبريد والتلفيف", "سوس ماسة", "آيت ملول / إنزكان", 1200, 340, "0°C إلى 6°C", 28.0, true, "+212528241122", "ONSSA / ISO 22000"),
    ColdStorageHub("cs_meknes_1", "وحدة الأطلس للتبريد الفلاحي", "فاس - مكناس", "مكناس", 950, 210, "1°C إلى 8°C", 24.0, true, "+212535518890", "ONSSA معتمد"),
    ColdStorageHub("cs_casa_1", "مخزن الدار البيضاء اللوجستي المبرد", "الدار البيضاء - سطات", "عين السبع", 1800, 520, "-2°C إلى 6°C", 32.0, true, "+212522664410", "ONSSA / BRC"),
    ColdStorageHub("cs_berkane_1", "تعاونية الشرق لتبريد الحوامض", "الجهة الشرقية", "بركان", 800, 190, "2°C إلى 7°C", 22.0, true, "+212536612345", "ONSSA / GlobalG.A.P"),
    ColdStorageHub("cs_marrakech_1", "محطة تانسيفت للتبريد الفلاحي", "مراكش - آسفي", "مراكش", 900, 280, "1°C إلى 7°C", 25.0, true, "+212524312210", "ONSSA معتمد"),
    ColdStorageHub("cs_tangier_1", "وحدة اللوكوس لتبريد الفواكه الحمراء", "طنجة - تطوان - الحسيمة", "العرائش", 1100, 310, "0°C إلى 5°C", 29.0, true, "+212539914455", "ONSSA / GlobalG.A.P"),
    ColdStorageHub("cs_rabat_1", "منصة الغرب للتخزين والتلفيف", "الرباط - سلا - القنيطرة", "القنيطرة", 1000, 350, "1°C إلى 6°C", 26.0, true, "+212537368012", "ONSSA"),
    ColdStorageHub("cs_benimellal_1", "تعاونية تادلة للتبريد والفرز", "بني ملال - خنيفرة", "الفقيه بن صالح", 850, 260, "2°C إلى 8°C", 23.0, true, "+212523437011", "ONSSA"),
    ColdStorageHub("cs_draa_1", "وحدة واحة درعة لتبريد التمور", "درعة - تافيلالت", "الرشيدية", 650, 220, "0°C إلى 4°C", 21.0, true, "+212535574218", "ONSSA معتمد"),
    ColdStorageHub("cs_dakhla_1", "محطة الداخلة اللوجستية المبردة", "الداخلة - وادي الذهب", "الداخلة", 700, 250, "-1°C إلى 5°C", 30.0, true, "+212528893100", "ONSSA / BRC"),
)

private fun defaultSampleDisputes(): List<EscrowDispute> = listOf(
    EscrowDispute(
        id = "disp_demo_1",
        orderId = "#FM-20261120",
        openedByName = "شركة الأطلس للخضر",
        counterpartName = "تعاونية سوس الفلاحية",
        reason = DisputeReason.WEIGHT_MISMATCH,
        description = "تم تسجيل فرق 18 كغ بين الوزن المقدر وتذكرة الباسكول عند التفريغ.",
        disputedAmountMad = 420.0,
        status = DisputeStatus.OPEN,
        createdAtLabel = "اليوم",
    ),
)

private fun defaultSampleAdminVerifications(): List<AdminVerificationItem> = listOf(
    AdminVerificationItem(
        id = "ver_demo_1",
        userName = "تعاونية سوس الفلاحية",
        userPhone = "+212 6 61 20 84 19",
        role = UserRole.FARMER,
        docTypeAr = "شهادة السلامة الصحية ONSSA",
        docNumber = "MA-ONSSA-4491",
        docUrl = "",
        status = VerificationStatus.PENDING,
        dateLabel = "اليوم",
    ),
    AdminVerificationItem(
        id = "ver_demo_2",
        userName = "يوسف الإدريسي (ناقل مبرد)",
        userPhone = "+212 6 12 34 56 78",
        role = UserRole.TRANSPORTER,
        docTypeAr = "البطاقة الرمادية + رخصة السياقة",
        docNumber = "34521-أ-33",
        docUrl = "",
        status = VerificationStatus.PENDING,
        dateLabel = "اليوم",
    ),
)

private fun defaultSampleAdminWithdrawals(): List<PendingWithdrawalAdminItem> = listOf(
    PendingWithdrawalAdminItem(
        id = "wd_demo_1",
        userName = "تعاونية تادلة الخضراء",
        userPhone = "+212 6 61 20 84 19",
        roleLabelAr = "فلاح / تعاونية",
        titleAr = "تحويل بنكي (التجاري وفابنك)",
        amountMad = 3200.0,
        statusAr = "قيد التحويل",
        dateLabel = "اليوم",
    ),
    PendingWithdrawalAdminItem(
        id = "wd_demo_2",
        userName = "كريم المنصوري",
        userPhone = "+212 6 12 34 56 78",
        roleLabelAr = "صاحب نقل",
        titleAr = "تحويل بنكي (البنك الشعبي)",
        amountMad = 1450.0,
        statusAr = "قيد التحويل",
        dateLabel = "اليوم",
    ),
)

fun formatMad(amount: Double): String {
    return if (amount % 1.0 == 0.0) {
        "${amount.toInt()} د.م"
    } else {
        String.format(Locale.US, "%.2f د.م", amount)
    }
}
