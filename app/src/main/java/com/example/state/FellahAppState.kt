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
    val userRole: UserRole = UserRole.BUYER,
    val userName: String = "أحمد العلوي",
    val userEmail: String = "ahmed.alaoui@fellahmarket.ma",
    val userPhone: String = "+212 6 12 34 56 78",
    val selectedLanguage: String = "العربية",
    val isLoggedIn: Boolean = false,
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
                    userEmail = saved?.userEmail ?: state.userEmail,
                    userPhone = saved?.userPhone ?: state.userPhone,
                    cartItems = nextCart,
                    liveWeather = cache.loadWeather(saved?.selectedRegion ?: state.selectedRegion),
                )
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
            if (previous != null) {
                state.copy(currentScreen = previous, backStack = state.backStack.dropLast(1))
            } else if (state.currentScreen != FellahScreen.HOME && state.currentScreen != FellahScreen.WELCOME) {
                state.copy(currentScreen = FellahScreen.HOME)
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

    fun signIn(name: String, email: String, password: String = "", isRegister: Boolean = false) {
        val cleanEmail = email.trim()
        val cleanName = name.ifBlank { "أحمد العلوي" }
        if (!supabase.isConfigured || !cleanEmail.contains("@") || password.isBlank()) {
            _uiState.update {
                it.copy(
                    isLoggedIn = true,
                    userName = cleanName,
                    userEmail = cleanEmail.ifBlank { it.userEmail },
                    currentScreen = FellahScreen.HOME,
                    backStack = emptyList(),
                    snackbarMessage = "مرحباً بك في فلاح ماركت 🌿",
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(supabaseSyncing = true) }
            if (isRegister) {
                when (val res = supabase.signUp(cleanEmail, password, cleanName, _uiState.value.userRole)) {
                    is SupabaseResult.Success -> {
                        val sess = res.data
                        if (sess == null) {
                            _uiState.update {
                                it.copy(
                                    supabaseSyncing = false,
                                    snackbarMessage = "تم إنشاء الحساب! يرجى تأكيد بريدك الإلكتروني ثم تسجيل الدخول.",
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
                            _uiState.update {
                                it.copy(
                                    isLoggedIn = true,
                                    supabaseSyncing = false,
                                    authUserId = sess.userId,
                                    userName = sess.fullName.ifBlank { cleanName },
                                    userEmail = sess.email,
                                    supabaseStatusText = "متصل بـ Supabase",
                                    currentScreen = FellahScreen.HOME,
                                    backStack = emptyList(),
                                    snackbarMessage = "تم إنشاء حسابك والاتصال بـ Supabase بنجاح 🌿",
                                )
                            }
                            syncFromSupabaseIfConfigured()
                        }
                    }
                    is SupabaseResult.Error -> {
                        _uiState.update {
                            it.copy(
                                supabaseSyncing = false,
                                snackbarMessage = "تعذر إنشاء الحساب: ${res.message}",
                            )
                        }
                    }
                    SupabaseResult.NotConfigured -> _uiState.update { it.copy(supabaseSyncing = false) }
                }
            } else {
                when (val res = supabase.signIn(cleanEmail, password)) {
                    is SupabaseResult.Success -> {
                        val sess = res.data
                        val resolvedRole = try { UserRole.valueOf(sess.role) } catch (_: Exception) { _uiState.value.userRole }
                        _uiState.update {
                            it.copy(
                                isLoggedIn = true,
                                supabaseSyncing = false,
                                authUserId = sess.userId,
                                userRole = resolvedRole,
                                userName = sess.fullName.ifBlank { cleanName },
                                userEmail = sess.email,
                                supabaseStatusText = "متصل بـ Supabase",
                                currentScreen = FellahScreen.HOME,
                                backStack = emptyList(),
                                snackbarMessage = "تم تسجيل الدخول ومزامنة حسابك 🌿",
                            )
                        }
                        syncFromSupabaseIfConfigured()
                    }
                    is SupabaseResult.Error -> {
                        _uiState.update {
                            it.copy(
                                supabaseSyncing = false,
                                snackbarMessage = "تعذر تسجيل الدخول: ${res.message}",
                            )
                        }
                    }
                    SupabaseResult.NotConfigured -> _uiState.update { it.copy(supabaseSyncing = false) }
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
        _uiState.update { state ->
            val selectedItems = state.cartItems.filter { it.selected }
            if (selectedItems.isEmpty()) {
                return@update state.copy(snackbarMessage = "يرجى اختيار منتج واحد على الأقل")
            }
            orderedItems = selectedItems
            val orderId = "#FM-2026${(1200..9999).random()}"
            val newOrder = FellahOrder(
                id = orderId,
                dateLabel = "اليوم • الآن",
                status = OrderStatus.PROCESSING,
                etaLabel = state.selectedDelivery.subtitleAr,
                sellerAr = "تعاونية سوس الفلاحية",
                itemsSummaryAr = selectedItems.joinToString("، ") { it.product.nameAr },
                itemsCountLabel = "${selectedItems.size} منتجات طازجة",
                totalMad = state.cartTotal,
                subtotalMad = state.selectedCartSubtotal,
                deliveryFeeMad = state.effectiveDeliveryFee,
                discountMad = state.cartDiscount,
                paymentLabel = paymentLabel,
                items = selectedItems.map { OrderItemSummary(it.product.nameAr, "${it.quantity} ${it.product.unitAr}", it.product.imageRes) },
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
                    supabase.insertOrder(order, addressOverride)
                    if (orderedItems.isNotEmpty()) {
                        supabase.insertOrderItems(order.id, orderedItems)
                    }
                }
            }
        }
    }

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

    fun publishNewCrop(
        name: String,
        categoryId: String,
        priceMad: Double,
        quantityKg: Int,
        region: String,
        imageUri: String? = null,
        hasOnssa: Boolean = true,
    ) {
        val cleanName = name.ifBlank { "محصول فلاحي طازج" }
        val newProduct = Product(
            id = "p_${System.currentTimeMillis()}",
            nameAr = cleanName,
            subtitleAr = "مباشرة من المزرعة • $region",
            categoryId = categoryId,
            priceMad = priceMad.coerceAtLeast(1.0),
            unitAr = "كغ",
            badgeText = "جديد",
            badgeStyle = BadgeStyle.NEW,
            imageRes = when (categoryId) {
                "honey" -> com.example.R.drawable.img_prod_honey
                "crops" -> com.example.R.drawable.img_prod_grains
                "seeds" -> com.example.R.drawable.img_prod_seeds
                "equipment" -> com.example.R.drawable.img_prod_irrigation
                else -> com.example.R.drawable.img_prod_tomatoes
            },
            originAr = region,
            stockKg = quantityKg.coerceAtLeast(1),
            certAr = if (hasOnssa) "معيار السلامة الصحية ONSSA" else "بدون شهادة ONSSA",
            descriptionAr = "محصول طازج أضيف مباشرة عبر بوابة الفلاح في منصة فلاح ماركت.",
            imageUri = imageUri,
        )
        _uiState.update { state ->
            state.copy(
                products = listOf(newProduct) + state.products,
                currentScreen = FellahScreen.FARMER_DASHBOARD,
                backStack = listOf(FellahScreen.PROFILE),
                snackbarMessage = "تم نشر محصول «$cleanName» بنجاح في السوق!",
            )
        }
        if (supabase.currentSession != null) {
            viewModelScope.launch { supabase.insertProduct(newProduct) }
        }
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
