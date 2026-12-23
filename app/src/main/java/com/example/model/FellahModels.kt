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
    ADMIN_DASHBOARD,    // fellah_market_9: Super Admin Dashboard
    ADMIN_GOVERNANCE,   // fellah_market_15: Admin Governance & Mediation

    // Dedicated Farmer Platform (5-tab isolated shell)
    FARMER_HOME,        // الرئيسية (لوحة الفلاح)
    FARMER_CROPS,       // محاصيلي (إدارة السلعة)
    FARMER_ORDERS,      // الطلبات الواردة
    FARMER_WALLET_TAB,  // المحفظة والأرباح
    FARMER_ACCOUNT,     // حسابي والإعدادات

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
    val dateLabel: String = "اليوم",
)

data class ShipmentTask(
    val id: String,
    val orderId: String,
    val pickupRegion: String,
    val dropoffAddress: String,
    val cargoSummary: String,
    val estimatedWeightKg: Int,
    val feeMad: Double,
    val status: String = "OPEN",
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

