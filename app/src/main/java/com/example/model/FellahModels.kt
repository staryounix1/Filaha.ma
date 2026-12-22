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
}

enum class UserRole(val labelAr: String, val subtitleAr: String) {
    BUYER("مشتري / مستهلك", "أطلب طازجاً من الأرض"),
    FARMER("فلاح / منتج", "أبيع محاصيلي ومعداتي"),
}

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
    val name: String = "طماطم كرزية سوس",
    val categoryId: String = "produce",
    val priceMad: Double = 14.0,
    val quantityKg: Int = 250,
    val region: String = "سوس ماسة",
    val hasOnssa: Boolean = true,
    val imageUri: String? = null,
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

