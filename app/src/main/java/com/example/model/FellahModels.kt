package com.example.model

import androidx.annotation.DrawableRes

/**
 * All 20 screens from the Fellah-Market v3 design system.
 */
enum class FellahScreen {
    WELCOME,            // _1: Welcome / Auth Landing
    HOME,               // fellah_market_3: Marketplace Home
    CATALOG,            // fellah_market_11: Categories & Catalog
    PRODUCT_DETAILS,    // fellah_market_10: Product Details
    CART,               // fellah_market_7: Shopping Cart
    ORDERS,             // fellah_market_1: Orders List
    ORDER_TRACKING,     // fellah_market_12: Live Order Tracking
    PROFILE,            // fellah_market_14: User Profile & Settings
    FARMER_DASHBOARD,   // _3: Farmer Dashboard
    ADD_CROP,           // fellah_market_2: Add New Crop (3-Step Wizard)
    FARMER_WALLET,      // fellah_market_5: Farmer Wallet & Payouts
    SALES_REPORTS,      // fellah_market_13: Sales Reports & Analytics
    WEATHER,            // _2: Weather & Agricultural Dashboard
    SUPPORT_CHAT,       // fellah_market_4: Support & Live Chat
    WHOLESALER,         // fellah_market_8: Wholesaler / B2B Dashboard
    TENDER_DETAILS,     // fellah_market_6: B2B Tender Details
    CREATE_RFQ,         // fellah_market_16: Create RFQ Wizard
    ESCROW_CONTRACT,    // fellah_market_17: Smart Escrow Contract
    ADMIN_LOGIN,        // Admin login screen (opened via 5s Volume Up long press)
    ADMIN_DASHBOARD,    // fellah_market_9: Super Admin Dashboard
    ADMIN_GOVERNANCE,   // fellah_market_15: Admin Governance & Mediation

    // Dedicated Farmer Platform (5-tab isolated shell)
    FARMER_HOME,        // الرئيسية (لوحة الفلاح)
    FARMER_CROPS,       // محاصيلي (إدارة السلعة)
    FARMER_ORDERS,      // الطلبات الواردة
    FARMER_WALLET_TAB,  // المحفظة والأرباح
    FARMER_ACCOUNT,     // حسابي والإعدادات
    FARMER_CHAT,        // المراسلات والدردشة المباشرة (التجار والناقلين)

    // Dedicated Transporter Platform (5 main tabs + 6 contextual sub-screens)
    TRANSPORTER_HOME,           // طلبات النقل (الرئيسية)
    TRANSPORTER_TRIPS,          // رحلاتي
    TRANSPORTER_MAP,            // الخريطة والتتبع الحي (OpenStreetMap)
    TRANSPORTER_WALLET,         // أرباحي والمحفظة
    TRANSPORTER_ACCOUNT,        // حسابي والمركبة
    TRANSPORTER_TASK_DETAILS,   // تفاصيل طلب النقل وقبول المهمة
    TRANSPORTER_TRIP_EXECUTION, // تنفيذ الرحلة وتحديث الحالة (5 مراحل)
    TRANSPORTER_POD,            // إثبات الاستلام والتسليم (POD)
    TRANSPORTER_VEHICLE,        // إدارة المركبة والوثائق
    TRANSPORTER_REPORTS,        // تقارير الأداء والرحلات
    TRANSPORTER_SUPPORT,        // الدعم والبلاغات الميدانية

    // Market-gap & operational readiness screens
    WHOLESALE_PRICES,           // أسعار أسواق الجملة اليومية
    COLD_STORAGE,               // التبريد والتلفيف (Frigo)
    DISPUTES,                   // إدارة النزاعات وحماية الضمان
    LEGAL_CNDP,                 // السياسات وحماية المعطيات (القانون 09-08)

    // Cooperative growth, trust & accessibility screens
    GROUP_INPUT_BUY,            // الشراء الجماعي للمدخلات الفلاحية
    PRE_HARVEST_CONTRACTS,      // بيع المحصول قبل الحصاد والعقود الموسمية
    MACHINERY_RENTAL,           // الماكينة والكراء الفلاحي
    QR_PASSPORT,                // بطاقة التتبع QR وجودة ONSSA
    FLASH_AUCTIONS,             // المزاد السريع (تصفية 6 ساعات)
    REFERRAL_LOYALTY,           // سفير فلاح ماركت وبرنامج الإحالة
    ANNUAL_STATEMENT,           // كشف الحساب السنوي والفواتير الضريبية
}

enum class UserRole(val labelAr: String, val subtitleAr: String) {
    FARMER("فلاح / تعاونية", "أبيع محاصيلي وأدير الطلبات"),
    TRADER("تاجر / مشتري", "أشتري بالتقسيط والجملة"),
    TRANSPORTER("صاحب نقل", "أنقل المحاصيل للأسواق");

    companion object {
        fun fromBackend(raw: String?): UserRole? = when (raw?.trim()?.uppercase()) {
            "FARMER" -> FARMER
            "TRADER", "BUYER" -> TRADER
            "TRANSPORTER" -> TRANSPORTER
            else -> null
        }
    }
}

enum class FarmerOrderStage(val labelAr: String) {
    NEW("جديد"),
    PREPARING("قيد التجهيز"),
    WAITING_TRANSPORT("بانتظار النقل"),
    COMPLETED("مكتمل"),
    REJECTED("ملغي"),
}

data class IncomingOrder(
    val id: String,
    val traderNameAr: String,
    val itemsSummaryAr: String,
    val locationAr: String,
    val totalMad: Double,
    val stage: FarmerOrderStage,
    val rejectReason: String? = null,
    val shipmentNoteAr: String? = null,
    val estimatedWeightKg: Int = 500,
    val actualWeightKg: Int? = null,
    val cratesCount: Int = 0,
    val isConsolidatedLoad: Boolean = false,
    val dateLabel: String = "اليوم",
)

data class ShipmentTask(
    val id: String,
    val orderId: String,
    val pickupRegion: String,
    val dropoffAddress: String,
    val cargoSummary: String,
    val estimatedWeightKg: Int,
    val actualWeightKg: Int? = null,
    val cratesDelivered: Int = 0,
    val cratesReturned: Int = 0,
    val isConsolidatedLoad: Boolean = false,
    val feeMad: Double,
    val status: String = "OPEN",
    val currentLat: Double? = null,
    val currentLng: Double? = null,
    val proofPhotoUrl: String? = null,
    val recipientName: String? = null,
    val deliveryPin: String? = null,
    val freightDistanceKm: Int = 0,
    val originLat: Double? = null,
    val originLng: Double? = null,
    val destLat: Double? = null,
    val destLng: Double? = null,
)

enum class VerificationStatus(val labelAr: String) {
    UNVERIFIED("غير موثق"),
    PENDING("قيد المراجعة"),
    VERIFIED("موثق رسمياً"),
    REJECTED("مرفوض");

    companion object {
        fun fromBackend(raw: String?, isVerifiedFlag: Boolean = false): VerificationStatus {
            if (isVerifiedFlag) return VERIFIED
            return when (raw?.trim()?.uppercase()) {
                "VERIFIED" -> VERIFIED
                "PENDING" -> PENDING
                "REJECTED" -> REJECTED
                else -> UNVERIFIED
            }
        }
    }
}

data class VerificationSubmission(
    val id: String,
    val role: UserRole,
    val docTypeAr: String,
    val docNumber: String,
    val docUrl: String,
    val status: VerificationStatus = VerificationStatus.PENDING,
    val dateLabel: String = "اليوم",
)

data class AdminVerificationItem(
    val id: String,
    val userName: String,
    val userPhone: String,
    val role: UserRole,
    val docTypeAr: String,
    val docNumber: String,
    val docUrl: String,
    val status: VerificationStatus = VerificationStatus.PENDING,
    val dateLabel: String = "اليوم",
)

data class PendingWithdrawalAdminItem(
    val id: String,
    val userName: String,
    val userPhone: String,
    val roleLabelAr: String,
    val titleAr: String,
    val amountMad: Double,
    val statusAr: String = "قيد التحويل",
    val dateLabel: String = "اليوم",
)

enum class TransporterTripStatus(val labelAr: String) {
    OPEN("متاح"),
    IN_TRANSIT("في الطريق"),
    BOOKED("محجوزة"),
    LOADING("قيد التحميل"),
    COMPLETED("مكتملة"),
    CANCELLED("ملغية"),
}

enum class TransporterExecutionStep(
    val stepNumber: Int,
    val titleAr: String,
    val actionLabelAr: String,
) {
    ARRIVED_FARM(1, "وصلت للضيعة", "تأكيد: تم التحميل"),
    LOADED(2, "تم التحميل", "تأكيد: انطلقت في الطريق"),
    IN_TRANSIT(3, "انطلقت في الطريق", "تأكيد: وصلت للوجهة"),
    ARRIVED_DESTINATION(4, "وصلت للوجهة", "المتابعة لإثبات التسليم (POD)"),
    DELIVERED_POD(5, "تم التسليم (POD)", "تم إتمام الرحلة"),
}

data class TransporterJob(
    val id: String,
    val orderId: String = "",
    val supabaseShipmentId: String? = null,
    val originTitleAr: String,
    val originAddressAr: String,
    val farmerNameAr: String,
    val farmerPhone: String = "+212 6 61 20 84 19",
    val destinationTitleAr: String,
    val destinationAddressAr: String,
    val traderNameAr: String,
    val traderPhone: String = "+212 6 12 34 56 78",
    val productTitleAr: String,
    val cargoSummaryAr: String,
    val weightLabelAr: String,
    val distanceKm: Int,
    val remainingKm: Int,
    val feeMad: Double,
    val requiresCooling: Boolean = true,
    val coolingTempLabel: String = "4°C",
    val pickupScheduleLabel: String = "اليوم 16:00",
    val status: TransporterTripStatus = TransporterTripStatus.OPEN,
    val executionStep: Int = 0, // 0=not started, 1..5 matching TransporterExecutionStep
    val originLat: Double = 30.3970,      // Ouled Teima / Souss Massa
    val originLng: Double = -9.2111,
    val destLat: Double = 33.5731,        // Casablanca
    val destLng: Double = -7.5898,
    val currentLat: Double = 31.6295,     // Live truck (Marrakech corridor)
    val currentLng: Double = -7.9811,
    val etaLabelAr: String = "1 س 25 د",
    val speedKmh: Int = 78,
    val coolerTempActual: String = "4.2°C",
    val completedDateLabel: String = "",
    val podCode: String = "",
    val recipientName: String = "رشيد بنعلي — مسؤول المخزن",
    val podNotes: String = "",
    val actualWeightKg: Int? = null,
    val cratesDelivered: Int = 0,
    val cratesReturned: Int = 0,
    val tarePerCrateKg: Double = 2.0,
    val isConsolidatedLoad: Boolean = false,
    val isReturnTrip: Boolean = false,
    val coolerTempAlert: Boolean = false,
    val loadingPhotoUri: String? = "preloaded",
    val deliveryPhotoUri: String? = null,
)

data class VehicleProfile(
    val vehicleType: String = "شاحنة مبردة",
    val maxCapacity: String = "8 طن",
    val plateNumber: String = "34521-أ-33",
    val coveredRegions: List<String> = listOf("سوس ماسة", "مراكش - آسفي", "الدار البيضاء - سطات"),
    val isVerified: Boolean = true,
)

data class FieldIncidentReport(
    val id: String,
    val tripId: String,
    val categoryAr: String,
    val description: String,
    val photoUri: String? = null,
    val timeLabel: String = "الآن",
)

enum class OrderStatus(val labelAr: String) {
    DELIVERING("قيد التوصيل"),
    PROCESSING("قيد المعالجة"),
    COMPLETED("مكتملة"),
    CANCELLED("ملغية"),
}

enum class DeliveryMethod(
    val titleAr: String,
    val subtitleAr: String,
    val feeMad: Double,
    val badgeAr: String? = null,
) {
    PICKUP("استلام من المتجر", "جاهز خلال ساعة", 0.0, "الأكثر طلباً"),
    STANDARD("توصيل عادي", "24 - 48 ساعة", 15.0),
    EXPRESS("توصيل سريع", "1 - 2 ساعة", 25.0),
}

enum class BadgeStyle {
    DISCOUNT,
    NEW,
    BEST_SELLER,
}

data class FarmCategory(
    val id: String,
    val titleAr: String,
    @DrawableRes val imageRes: Int,
)

data class Product(
    val id: String,
    val nameAr: String,
    val subtitleAr: String,
    val categoryId: String,
    val priceMad: Double,
    val originalPriceMad: Double? = null,
    val unitAr: String = "كغ",
    val badgeText: String? = null,
    val badgeStyle: BadgeStyle = BadgeStyle.DISCOUNT,
    @DrawableRes val imageRes: Int,
    val originAr: String = "حقول اشتوكة أيت باها، سوس ماسة",
    val sellerNameAr: String = "أحمد الفلاحي",
    val sellerCoopAr: String = "تعاونية تادلة الخضراء • معتمد",
    val rating: Double = 4.8,
    val reviewCount: Int = 124,
    val seasonAr: String = "حصاد الشتاء والربيع",
    val shelfLifeAr: String = "7 إلى 10 أيام في مكان جاف ومعتدل",
    val certAr: String = "معيار السلامة الصحية ONSSA",
    val descriptionAr: String = "",
    val stockKg: Int = 120,
    val isFeaturedOffer: Boolean = false,
    val imageUri: String? = null,
    val sellerId: String? = null,
    val imageUris: List<String> = emptyList(),
    val qualityGrade: String = "ممتاز (Calibre A)",
    val harvestDate: String? = null,
    val minOrderQty: Int = 1,
    val wholesalePriceMad: Double? = null,
    val deliveryOption: String = "متوفر الشحن",
    val onssaCertNumber: String? = null,
    val onssaCertUrl: String? = null,
    val isPaused: Boolean = false,
    val harvestReadiness: String = "جاهز للجني فوراً",
    val allowGroupTransport: Boolean = true,
)

data class CartItem(
    val product: Product,
    val quantity: Int,
    val selected: Boolean = true,
)

data class OrderItemSummary(
    val nameAr: String,
    val qtyLabel: String,
    @DrawableRes val imageRes: Int,
)

data class FellahOrder(
    val id: String,
    val dateLabel: String,
    val status: OrderStatus,
    val etaLabel: String? = null,
    val sellerAr: String,
    val itemsSummaryAr: String,
    val itemsCountLabel: String,
    val totalMad: Double,
    val subtotalMad: Double,
    val deliveryFeeMad: Double,
    val discountMad: Double,
    val ratingGiven: Int? = null,
    val ratingComment: String? = null,
    val cancelReason: String? = null,
    val paymentLabel: String = "الدفع نقدًا عند الاستلام (COD)",
    val paymentTerm: PaymentTermOption = PaymentTermOption.CASH_COD,
    val transferReceiptUri: String? = null,
    val payoutReferenceCode: String? = null,
    val deliveryPin: String? = null,
    val items: List<OrderItemSummary> = emptyList(),
)

data class CouponInfo(
    val code: String,
    val descriptionAr: String,
    val discountPercent: Double,
    val freeShipping: Boolean,
)

data class ChatMessage(
    val id: String,
    val senderName: String,
    val text: String,
    val timeLabel: String,
    val isFromUser: Boolean,
)

enum class ChatThreadType(val labelAr: String) {
    TRADER("التجار والمشترين"),
    TRANSPORTER("الناقلين"),
    SUPPORT("فريق الدعم"),
}

enum class PriceOfferStatus(val labelAr: String) {
    PENDING("بانتظار الرد"),
    ACCEPTED("تم القبول ✓"),
    COUNTERED("عرض مضاد"),
    REJECTED("مرفوض"),
}

enum class MoroccanPayoutMethod(val labelAr: String, val requiresCin: Boolean) {
    BANK_RIB("تحويل بنكي (RIB)", false),
    CASHPLUS("كاش بلوس (CashPlus)", true),
    WAFACASH("وفاكاش (WafaCash)", true),
}

data class DirectChatMessage(
    val id: String,
    val threadId: String,
    val threadType: ChatThreadType,
    val partnerName: String,
    val partnerPhone: String,
    val senderName: String,
    val text: String,
    val timeLabel: String,
    val isFromMe: Boolean,
    val productId: String? = null,
    val productNameAr: String? = null,
    val offerPriceMad: Double? = null,
    val offerQty: Int? = null,
    val offerUnit: String? = null,
    val offerStatus: PriceOfferStatus? = null,
    val attachmentUri: String? = null,
    val recipientId: String? = null,
    val voiceNoteUri: String? = null,
    val voiceDurationSec: Int = 0,
)

data class WeatherDay(
    val dayAr: String,
    val conditionAr: String,
    val highTemp: Int,
    val lowTemp: Int,
    val rainChance: Int,
)

data class WalletTransaction(
    val id: String,
    val titleAr: String,
    val dateAr: String,
    val amountMad: Double,
    val isCredit: Boolean,
    val statusAr: String,
)

data class TenderBid(
    val id: String,
    val bidderName: String,
    val regionAr: String,
    val pricePerKg: Double,
    val deliveryDays: Int,
    val rating: Double,
    val verified: Boolean = true,
)

data class AdminAlert(
    val id: String,
    val titleAr: String,
    val detailAr: String,
    val categoryAr: String,
    val severityHigh: Boolean,
    val resolved: Boolean = false,
)

data class NotificationItem(
    val id: String,
    val titleAr: String,
    val timeAr: String,
    val unread: Boolean,
)

data class SavedAddress(
    val id: String,
    val labelAr: String,
    val cityAr: String,
    val districtAr: String,
    val streetAr: String,
    val phone: String,
    val isDefault: Boolean = false,
)

data class SavedPaymentCard(
    val id: String,
    val brand: String,
    val last4: String,
    val expiry: String,
    val isPrimary: Boolean = false,
)

data class NotificationPreferences(
    val orderUpdates: Boolean = true,
    val seasonalOffers: Boolean = true,
    val wholesaleTenders: Boolean = true,
    val supportMessages: Boolean = true,
)

data class PendingRfqDraft(
    val cropName: String = "بطاطس موسمية",
    val quantityText: String = "5 طن (5,000 كغ)",
    val calibre: String = "Calibre A - ممتاز",
    val maxPricePerKg: String = "4.80 درهم / كغ",
    val warehouseName: String = "مخزن برشيد المركزي",
    val deadline: String = "28 دجنبر 2026",
)

data class PendingCropDraft(
    val name: String = "",
    val categoryId: String = "produce",
    val priceMad: Double = 0.0,
    val wholesalePriceMad: Double? = null,
    val quantityKg: Int = 0,
    val unitAr: String = "كغ",
    val minOrderQty: Int = 1,
    val qualityGrade: String = "ممتاز (Calibre A)",
    val harvestDate: String = "اليوم",
    val deliveryOption: String = "متوفر الشحن",
    val region: String = "جهة سوس ماسة - تارودانت",
    val hasOnssa: Boolean = false,
    val onssaCertNumber: String = "",
    val onssaCertUri: String? = null,
    val descriptionAr: String = "",
    val imageUri: String? = null,
    val imageUris: List<String> = emptyList(),
    val harvestReadiness: String = "جاهز للجني فوراً",
    val allowGroupTransport: Boolean = true,
)

enum class OrdersModalTab(val labelAr: String) {
    INVOICE("تفاصيل الفاتورة"),
    RATE("تقييم الطلب"),
    CANCEL("إلغاء الطلب"),
}

enum class AccountCoreTab(val labelAr: String) {
    ADDRESSES("العناوين"),
    PAYMENTS("طرق الدفع"),
    NOTIFICATIONS("الإشعارات"),
    PROFILE("معلوماتي"),
}

enum class AccountExtrasTab(val labelAr: String) {
    FAVORITES("المفضلة"),
    COUPONS("الكوبونات"),
    SETTINGS("الإعدادات"),
    LEGAL("السياسات وحول"),
}

enum class FarmerCropTab(val labelAr: String) {
    PRICE("تعديل السعر"),
    PROMOTE("ترويج"),
    DETAILS("تفاصيل المحصول"),
}

enum class WithdrawStateTab(val labelAr: String) {
    FORM("النموذج"),
    INSUFFICIENT("رصيد غير كافٍ"),
    MINIMUM("أقل من 100 د.م"),
    SUCCESS("نجاح"),
}

enum class AddCropTab(val labelAr: String) {
    PREVIEW("معاينة المحصول"),
    PUBLISH("تأكيد النشر"),
    DELETE("تأكيد الحذف"),
}

enum class TenderMarketTab(val labelAr: String) {
    BID("تقديم عرض"),
    ACCEPT("قبول العرض"),
    WAREHOUSE("تغيير المخزن"),
}

enum class AdminModalTab(val labelAr: String) {
    VERIFY("توثيق فلاح"),
    WAYBILL("بوليصة الشحن"),
    SUSPEND("إيقاف حساب"),
    REPORT("التقرير الكامل"),
}

enum class AuthSupportTab(val labelAr: String) {
    RESET("استعادة كلمة المرور"),
    ATTACH("إرفاق صورة/فاتورة"),
    NOTIFS("الإشعارات"),
}

sealed interface ActiveSheet {
    data object None : ActiveSheet
    data object Checkout : ActiveSheet
    data class Orders(val order: FellahOrder, val tab: OrdersModalTab = OrdersModalTab.INVOICE) : ActiveSheet
    data class AccountCore(val tab: AccountCoreTab = AccountCoreTab.ADDRESSES) : ActiveSheet
    data class AccountExtras(val tab: AccountExtrasTab = AccountExtrasTab.FAVORITES) : ActiveSheet
    data class FarmerCrop(val product: Product, val tab: FarmerCropTab = FarmerCropTab.PRICE) : ActiveSheet
    data class WalletWithdraw(val tab: WithdrawStateTab = WithdrawStateTab.FORM) : ActiveSheet
    data class AddCrop(val draft: PendingCropDraft, val tab: AddCropTab = AddCropTab.PREVIEW) : ActiveSheet
    data class NewTenderConfirm(val draft: PendingRfqDraft) : ActiveSheet
    data class TenderMarket(val tab: TenderMarketTab = TenderMarketTab.BID) : ActiveSheet
    data class AdminModals(val tab: AdminModalTab = AdminModalTab.VERIFY) : ActiveSheet
    data object OrderFullRoute : ActiveSheet
    data object WholesaleEditClause : ActiveSheet
    data class AuthSupport(val tab: AuthSupportTab = AuthSupportTab.NOTIFS) : ActiveSheet
}

// ----------------------------------------------------------------------------
// Market-Gap & Operational Readiness Models (Moroccan Agricultural Market)
// ----------------------------------------------------------------------------

enum class WholesaleMarketCity(val labelAr: String) {
    ALL("كل الأسواق"),
    CASABLANCA("الدار البيضاء"),
    INEZGANE("إنزكان / أكادير"),
    MEKNES("مكناس"),
    FES("فاس"),
}

data class WholesalePriceEntry(
    val id: String,
    val city: WholesaleMarketCity,
    val cropNameAr: String,
    val unitAr: String = "كغ",
    val minPriceMad: Double,
    val maxPriceMad: Double,
    val avgPriceMad: Double,
    val trendPercent: Double = 0.0, // >0 rising, <0 falling, 0 stable
    val updatedLabel: String = "اليوم 07:30",
)

data class ColdStorageHub(
    val id: String,
    val nameAr: String,
    val regionAr: String,
    val cityAr: String,
    val capacityTons: Int,
    val availableTons: Int,
    val tempRangeLabel: String,
    val ratePerTonDayMad: Double,
    val hasPackingStation: Boolean = true,
    val phone: String = "+212 5 28 24 00 00",
    val certificationAr: String = "ONSSA / تبريد صناعي",
    val isActive: Boolean = true,
)

data class ColdStorageBooking(
    val id: String,
    val hubId: String,
    val hubNameAr: String,
    val cropNameAr: String,
    val quantityTons: Double,
    val durationDays: Int,
    val totalMad: Double,
    val statusAr: String = "مؤكد مبدئياً",
    val createdAtLabel: String = "اليوم",
)

enum class DisputeReason(val labelAr: String) {
    WEIGHT_MISMATCH("فرق في الوزن الفعلي (الباسكول)"),
    DAMAGED_CARGO("تلف أو فساد جزء من السلعة"),
    MISSING_CRATES("نقص في الكاجوات / الصناديق"),
    LATE_DELIVERY("تأخر كبير عن موعد التسليم"),
    QUALITY_ISSUE("مخالفة الفرز أو الجودة المتفق عليها"),
}

enum class DisputeStatus(val labelAr: String) {
    OPEN("مفتوح • الضمان مجمد"),
    UNDER_REVIEW("قيد مراجعة الوسيط"),
    RESOLVED_REFUND("تم استرداد المبلغ للمشتري"),
    RESOLVED_RELEASE("تم تحرير المبلغ للفلاح"),
}

data class EscrowDispute(
    val id: String,
    val orderId: String,
    val openedByName: String,
    val counterpartName: String,
    val reason: DisputeReason,
    val description: String,
    val disputedAmountMad: Double,
    val evidencePhotoUri: String? = null,
    val status: DisputeStatus = DisputeStatus.OPEN,
    val adminNote: String? = null,
    val createdAtLabel: String = "اليوم",
)

data class MutualRating(
    val id: String,
    val orderId: String,
    val fromName: String,
    val fromRole: UserRole,
    val toName: String,
    val toRole: UserRole,
    val stars: Int,
    val comment: String = "",
    val createdAtLabel: String = "اليوم",
)

enum class PaymentTermOption(
    val labelAr: String,
    val subtitleAr: String,
    val daysDue: Int,
) {
    CASH_COD(
        labelAr = "الدفع عند الاستلام (COD)",
        subtitleAr = "أداء نقدي أو بالبطاقة عند تسلم السلعة",
        daysDue = 0,
    ),
    NET_15(
        labelAr = "أجل تجاري B2B - 15 يوماً",
        subtitleAr = "فاتورة مهنية مؤجلة بدون فوائد للتجار المعتمدين",
        daysDue = 15,
    ),
    NET_30(
        labelAr = "أجل تجاري B2B - 30 يوماً",
        subtitleAr = "فاتورة جملة شهرية بدون فوائد باتفاق الطرفين",
        daysDue = 30,
    ),
}

enum class AgronomyCropType(
    val labelAr: String,
    val baseWaterM3PerHaWeek: Double,
    val npkRatio: String,
    val nitrogenKgHa: Double,
    val phosphorusKgHa: Double,
    val potassiumKgHa: Double,
) {
    TOMATO("الطماطم المغطاة", 420.0, "15-10-30", 180.0, 90.0, 260.0),
    POTATO("البطاطس", 340.0, "12-12-24", 140.0, 100.0, 200.0),
    CITRUS("الحوامض", 380.0, "18-6-20", 160.0, 55.0, 180.0),
    OLIVE("الزيتون", 210.0, "20-10-15", 100.0, 45.0, 90.0),
    ONION("البصل", 290.0, "14-14-18", 110.0, 80.0, 140.0),
    WHEAT("الحبوب / القمح", 190.0, "21-14-10", 95.0, 60.0, 45.0),
}

// ----------------------------------------------------------------------------
// 1. Group Input Buying (الشراء الجماعي للمدخلات الفلاحية)
// ----------------------------------------------------------------------------
enum class InputCategory(val labelAr: String) {
    ALL("الكل"),
    SEEDS("بذور"),
    FERTILIZER("أسمدة"),
    FEED("أعلاف"),
    CRATES("كاجوات وتعبئة"),
}

data class GroupInputDeal(
    val id: String,
    val titleAr: String,
    val supplierAr: String,
    val regionAr: String,
    val category: InputCategory,
    val unitAr: String,
    val marketPriceMad: Double,
    val factoryPriceMad: Double,
    val targetQty: Int,
    val pledgedQty: Int,
    val participantsCount: Int,
    val deadlineLabel: String,
    val joinedByMeQty: Int = 0,
    val isOpen: Boolean = true,
) {
    val savingsPercent: Int
        get() = if (marketPriceMad > 0) (((marketPriceMad - factoryPriceMad) / marketPriceMad) * 100).toInt() else 0
    val progress: Float
        get() = if (targetQty > 0) (pledgedQty.toFloat() / targetQty.toFloat()).coerceIn(0f, 1f) else 0f
}

// ----------------------------------------------------------------------------
// 2. Pre-Harvest & Recurring Supply Contracts (العقود الموسمية)
// ----------------------------------------------------------------------------
enum class ContractFrequency(val labelAr: String) {
    WEEKLY("أسبوعياً"),
    BIWEEKLY("كل أسبوعين"),
    MONTHLY("شهرياً"),
}

enum class SupplyContractStatus(val labelAr: String) {
    OPEN("مفتوح للتعاقد"),
    ACTIVE("ساري المفعول"),
    PAUSED("موقوف مؤقتاً"),
    COMPLETED("مكتمل"),
}

data class PreHarvestContract(
    val id: String,
    val buyerNameAr: String,
    val farmerNameAr: String,
    val cropNameAr: String,
    val qtyPerDeliveryKg: Int,
    val agreedPricePerKgMad: Double,
    val frequency: ContractFrequency,
    val harvestDateLabel: String,
    val regionAr: String,
    val status: SupplyContractStatus = SupplyContractStatus.OPEN,
)

// ----------------------------------------------------------------------------
// 3. Agricultural Machinery Rental (الماكينة والكراء الفلاحي)
// ----------------------------------------------------------------------------
enum class MachineryType(val labelAr: String) {
    ALL("الكل"),
    TRACTOR("جرار فلاحي"),
    HARVESTER("حصادة"),
    DRONE_SPRAYER("درون رش"),
    BALER("آلة تبن / حزم"),
}

data class MachineryListing(
    val id: String,
    val titleAr: String,
    val type: MachineryType,
    val ownerNameAr: String,
    val ownerPhone: String,
    val regionAr: String,
    val pricePerDayMad: Double,
    val pricePerHaMad: Double,
    val specsAr: String,
    val rating: Double = 4.8,
    val available: Boolean = true,
)

data class MachineryBooking(
    val id: String,
    val listingId: String,
    val listingTitleAr: String,
    val unitLabel: String,
    val quantity: Int,
    val totalMad: Double,
    val dateLabel: String,
    val statusAr: String = "مؤكد مبدئياً",
)

// ----------------------------------------------------------------------------
// 4. Flash Harvest Auctions (المزاد السريع — تصفية 6 ساعات)
// ----------------------------------------------------------------------------
data class FlashAuction(
    val id: String,
    val cropNameAr: String,
    val sellerNameAr: String,
    val regionAr: String,
    val weightKg: Int,
    val startPriceMad: Double,
    val currentBidMad: Double,
    val highestBidderName: String,
    val bidsCount: Int,
    val minutesRemaining: Int,
    val urgencyNoteAr: String = "حصاد اليوم — تصفية سريعة",
    val isClosed: Boolean = false,
    val isPaused: Boolean = false,
)

// ----------------------------------------------------------------------------
// 5. Annual Profit Statement & Cooperative Tax Summary
// ----------------------------------------------------------------------------
data class CropProfitLine(
    val cropNameAr: String,
    val grossSalesMad: Double,
    val freightCostMad: Double,
    val platformFeeMad: Double,
    val invoicesCount: Int,
) {
    val netProfitMad: Double
        get() = (grossSalesMad - freightCostMad - platformFeeMad).coerceAtLeast(0.0)
}

// ----------------------------------------------------------------------------
// 6. Referral & Ambassador Program (سفير فلاح ماركت)
// ----------------------------------------------------------------------------
data class ReferralSummary(
    val myCode: String = "FELLAH-2026",
    val invitedCount: Int = 3,
    val targetForNextTier: Int = 5,
    val commissionDiscountPct: Int = 15,
    val earnedDiscountsCount: Int = 2,
    val redeemedCodes: List<String> = emptyList(),
)

// ----------------------------------------------------------------------------
// 7. Super Admin Governance, Moderation, Feature Flags & Audit Trail
// ----------------------------------------------------------------------------
enum class AdminUserAccountStatus(val labelAr: String) {
    ACTIVE("نشط"),
    BID_RESTRICTED("مقيد المزادات"),
    SUSPENDED("معلق مؤقتاً"),
    BANNED("محظور دائماً"),
}

data class AdminManagedUser(
    val id: String,
    val nameAr: String,
    val phone: String,
    val regionAr: String,
    val role: UserRole,
    val verificationStatus: VerificationStatus,
    val status: AdminUserAccountStatus = AdminUserAccountStatus.ACTIVE,
    val rating: Double = 4.8,
    val ordersCount: Int = 18,
    val statusReasonAr: String = "",
)

data class AdminFeatureFlags(
    val flashAuctionsEnabled: Boolean = true,
    val groupInputBuyEnabled: Boolean = true,
    val preHarvestContractsEnabled: Boolean = true,
    val machineryRentalEnabled: Boolean = true,
    val coldStorageEnabled: Boolean = true,
    val wholesalePricesEnabled: Boolean = true,
    val qrPassportEnabled: Boolean = true,
    val referralProgramEnabled: Boolean = true,
    val simpleVoiceModeEnabled: Boolean = true,
    val maintenanceModeEnabled: Boolean = false,
)

data class AdminFeeConfig(
    val commissionPct: Double = 3.5,
    val transportBaseFeeMad: Double = 250.0,
    val escrowHoldHours: Int = 48,
    val referralDiscountPct: Int = 5,
)

data class AdminAuditEntry(
    val id: String,
    val actionLabelAr: String,
    val targetLabelAr: String,
    val reasonAr: String = "",
    val timeLabel: String = "الآن",
)

data class PlatformSettingsPayload(
    val featureFlags: AdminFeatureFlags = AdminFeatureFlags(),
    val feeConfig: AdminFeeConfig = AdminFeeConfig(),
)

object MoroccanRegions {
    const val ALL = "كل الجهات"

    val allTwelve: List<String> = listOf(
        "سوس ماسة",
        "مراكش - آسفي",
        "الدار البيضاء - سطات",
        "الرباط - سلا - القنيطرة",
        "فاس - مكناس",
        "طنجة - تطوان - الحسيمة",
        "الجهة الشرقية",
        "بني ملال - خنيفرة",
        "درعة - تافيلالت",
        "كلميم - واد نون",
        "العيون - الساقية الحمراء",
        "الداخلة - وادي الذهب",
    )

    val filterOptions: List<String> = listOf(ALL) + allTwelve

    /** Normalizes hyphen/prefix variations (e.g. "جهة سوس ماسة - تارودانت") to match a canonical region. */
    fun matches(candidate: String, selectedRegion: String): Boolean {
        if (selectedRegion.isBlank() || selectedRegion == ALL) return true
        val normCandidate = candidate.replace("جهة ", "").replace(" - ", " ").replace("-", " ").trim()
        val normSelected = selectedRegion.replace("جهة ", "").replace(" - ", " ").replace("-", " ").trim()
        if (normCandidate.contains(normSelected, ignoreCase = true)) return true
        val primaryToken = normSelected.split(" ").firstOrNull().orEmpty()
        return primaryToken.length >= 3 && normCandidate.contains(primaryToken, ignoreCase = true)
    }

    fun canonicalOf(raw: String): String {
        return allTwelve.firstOrNull { matches(raw, it) } ?: raw.ifBlank { "سوس ماسة" }
    }
}

