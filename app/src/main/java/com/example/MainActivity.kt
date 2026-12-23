package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.FellahOfflineCache
import com.example.data.FellahSampleData
import com.example.data.observeNetworkAvailability
import com.example.model.*
import com.example.state.FellahViewModel
import com.example.ui.components.FarmerBottomNavBar
import com.example.ui.components.FarmerTopBar
import com.example.ui.components.TraderBottomNavBar
import com.example.ui.components.TraderTopBar
import com.example.ui.components.TransporterBottomNavBar
import com.example.ui.components.TransporterTopBar
import com.example.ui.i18n.LocalFellahStrings
import com.example.ui.screens.*
import com.example.ui.sheets.*
import com.example.ui.theme.*
import com.example.util.exportSalesReportPdf
import com.example.util.openExternalNavigationMap
import com.example.util.openPhoneDialer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: FellahViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current

            LaunchedEffect(Unit) {
                viewModel.attachOfflineCache(FellahOfflineCache(context))
                viewModel.syncFromSupabaseIfConfigured()
                observeNetworkAvailability(context).collect { online ->
                    viewModel.setOffline(!online)
                }
            }

            FellahMarketTheme(
                darkTheme = state.darkModeEnabled,
                language = state.selectedLanguage,
            ) {
                FellahMarketApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun FellahMarketApp(
    viewModel: FellahViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val s = LocalFellahStrings.current
    val cs = MaterialTheme.colorScheme

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearMessage()
        }
    }

    when (val sheet = state.activeSheet) {
        ActiveSheet.None -> Unit
        ActiveSheet.Checkout -> CheckoutPaymentSheet(
            cartItems = state.cartItems,
            savedCards = state.savedCards,
            deliveryFeeMad = state.effectiveDeliveryFee,
            discountMad = state.cartDiscount,
            totalMad = state.cartTotal,
            defaultAddress = state.savedAddresses.firstOrNull { it.isDefault }?.let { "${it.districtAr}، ${it.streetAr}، ${it.cityAr}" } ?: "حي الرياض، زنقة 14، رقم 8، مراكش",
            onDismiss = viewModel::closeSheet,
            onConfirmOrder = { payLabel, addr -> viewModel.placeOrder(payLabel, addr) },
            onCopied = viewModel::showMessage,
        )
        is ActiveSheet.Orders -> OrdersModalsSheet(
            order = sheet.order,
            initialTab = sheet.tab,
            onDismiss = viewModel::closeSheet,
            onRateOrder = viewModel::rateOrder,
            onCancelOrder = viewModel::cancelOrder,
            onActionMessage = viewModel::showMessage,
        )
        is ActiveSheet.AccountCore -> AccountCoreSheet(
            initialTab = sheet.tab,
            addresses = state.savedAddresses,
            cards = state.savedCards,
            prefs = state.notificationPrefs,
            userName = state.userName,
            userPhone = state.userPhone,
            userEmail = state.userEmail,
            onDismiss = viewModel::closeSheet,
            onSetDefaultAddress = viewModel::setDefaultAddress,
            onSaveAddress = viewModel::saveAddress,
            onAddCard = viewModel::addPaymentCard,
            onDeleteCard = viewModel::deletePaymentCard,
            onSavePrefs = viewModel::saveNotificationPrefs,
            onSaveProfile = viewModel::updateProfileInfo,
        )
        is ActiveSheet.AccountExtras -> AccountExtrasSheet(
            initialTab = sheet.tab,
            favoriteProducts = state.products.filter { it.id in state.favoriteIds },
            availableCoupons = state.availableCoupons,
            selectedLanguage = state.selectedLanguage,
            darkModeEnabled = state.darkModeEnabled,
            soundEnabled = state.notificationSoundEnabled,
            appliedCouponCode = state.appliedCouponCode,
            onDismiss = viewModel::closeSheet,
            onAddFavoriteToCart = { viewModel.addToCart(it) },
            onRemoveFavorite = viewModel::toggleFavorite,
            onApplyCoupon = viewModel::applyCoupon,
            onSaveSettings = viewModel::saveGeneralSettings,
            onCopied = viewModel::showMessage,
        )
        is ActiveSheet.FarmerCrop -> FarmerDashboardModalsSheet(
            product = sheet.product,
            walletBalanceMad = state.walletBalanceMad,
            initialTab = sheet.tab,
            onDismiss = viewModel::closeSheet,
            onSavePriceStock = viewModel::updateCropPriceStock,
            onPromoteCrop = viewModel::promoteCrop,
            onDeleteCrop = viewModel::deleteCrop,
        )
        is ActiveSheet.WalletWithdraw -> WalletWithdrawSheet(
            availableBalanceMad = state.walletBalanceMad,
            initialTab = sheet.tab,
            onDismiss = viewModel::closeSheet,
            onConfirmWithdraw = viewModel::requestWithdrawal,
        )
        is ActiveSheet.AddCrop -> AddCropModalsSheet(
            draft = sheet.draft,
            initialTab = sheet.tab,
            isPublishing = state.isPublishingCrop,
            onDismiss = viewModel::closeSheet,
            onConfirmPublish = { d ->
                viewModel.publishNewCrop(d, context)
            },
            onConfirmDeleteDraft = {
                viewModel.closeSheet()
                viewModel.clearCropDraft()
                viewModel.showMessage("تم حذف مسودة المحصول")
                viewModel.navigateBack()
            },
        )
        is ActiveSheet.NewTenderConfirm -> NewTenderConfirmSheet(
            draft = sheet.draft,
            onDismiss = viewModel::closeSheet,
            onPublishTender = { d ->
                viewModel.closeSheet()
                viewModel.submitRfq(d)
            },
        )
        is ActiveSheet.TenderMarket -> TenderMarketModalsSheet(
            initialTab = sheet.tab,
            selectedWarehouse = state.selectedWarehouseAr,
            onDismiss = viewModel::closeSheet,
            onSubmitBid = viewModel::submitTenderBid,
            onConfirmAccept = {
                viewModel.closeSheet()
                viewModel.showMessage("تم قبول عرض تعاونية دكالة وإعداد عقد الضمان")
                viewModel.navigateTo(FellahScreen.ESCROW_CONTRACT)
            },
            onSelectWarehouse = viewModel::setSelectedWarehouse,
        )
        is ActiveSheet.AdminModals -> AdminModalsSheet(
            initialTab = sheet.tab,
            onDismiss = viewModel::closeSheet,
            onActionMessage = { msg ->
                if (msg.contains("تصدير التقرير")) {
                    exportSalesReportPdf(context, "دجنبر 2026", FellahSampleData.monthlySalesData)
                }
                viewModel.showMessage(msg)
            },
            onAdminDecision = viewModel::recordAdminDecision,
        )
        ActiveSheet.OrderFullRoute -> OrderTrackingFullRouteSheet(
            order = state.trackedOrder,
            onDismiss = viewModel::closeSheet,
            onCallCourier = {
                viewModel.closeSheet()
                val ok = openPhoneDialer(context, "+212612345678")
                if (!ok) viewModel.showMessage("رقم الموزع: +212 6 12 34 56 78")
            },
        )
        ActiveSheet.WholesaleEditClause -> WholesaleEditClauseSheet(
            onDismiss = viewModel::closeSheet,
            onSubmitClause = viewModel::submitClauseEdit,
        )
        is ActiveSheet.AuthSupport -> AuthSupportModalsSheet(
            initialTab = sheet.tab,
            notifications = state.notifications,
            onDismiss = viewModel::closeSheet,
            onActionMessage = viewModel::showMessage,
            onResetPassword = viewModel::requestPasswordReset,
            onSendAttachment = viewModel::sendSupportAttachment,
        )
    }

    val isFarmerTab = state.currentScreen in setOf(
        FellahScreen.FARMER_HOME,
        FellahScreen.FARMER_CROPS,
        FellahScreen.FARMER_ORDERS,
        FellahScreen.FARMER_WALLET_TAB,
        FellahScreen.FARMER_ACCOUNT,
    )

    val isTraderMainTab = state.currentScreen in setOf(
        FellahScreen.HOME,
        FellahScreen.WHOLESALER,
        FellahScreen.CART,
        FellahScreen.ORDERS,
        FellahScreen.PROFILE,
    )

    val isTraderScreen = state.userRole == UserRole.TRADER && state.currentScreen in setOf(
        FellahScreen.HOME,
        FellahScreen.WHOLESALER,
        FellahScreen.CART,
        FellahScreen.ORDERS,
        FellahScreen.PROFILE,
        FellahScreen.CATALOG,
        FellahScreen.PRODUCT_DETAILS,
        FellahScreen.CREATE_RFQ,
        FellahScreen.TENDER_DETAILS,
        FellahScreen.ESCROW_CONTRACT,
        FellahScreen.ORDER_TRACKING,
        FellahScreen.SUPPORT_CHAT,
    )

    val isTransporterMainTab = state.userRole == UserRole.TRANSPORTER && state.currentScreen in setOf(
        FellahScreen.TRANSPORTER_HOME,
        FellahScreen.TRANSPORTER_TRIPS,
        FellahScreen.TRANSPORTER_MAP,
        FellahScreen.TRANSPORTER_WALLET,
        FellahScreen.TRANSPORTER_ACCOUNT,
    )

    val isTransporterScreen = state.userRole == UserRole.TRANSPORTER && state.currentScreen in setOf(
        FellahScreen.TRANSPORTER_HOME,
        FellahScreen.TRANSPORTER_TRIPS,
        FellahScreen.TRANSPORTER_MAP,
        FellahScreen.TRANSPORTER_WALLET,
        FellahScreen.TRANSPORTER_ACCOUNT,
        FellahScreen.TRANSPORTER_TASK_DETAILS,
        FellahScreen.TRANSPORTER_TRIP_EXECUTION,
        FellahScreen.TRANSPORTER_POD,
        FellahScreen.TRANSPORTER_VEHICLE,
        FellahScreen.TRANSPORTER_REPORTS,
        FellahScreen.TRANSPORTER_SUPPORT,
        FellahScreen.SUPPORT_CHAT,
    )

    Scaffold(
        containerColor = cs.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                when {
                    isFarmerTab -> FarmerTopBar(
                        unreadNotifications = state.unreadNotifications,
                        onNotificationClick = { viewModel.setShowNotifications(true) },
                    )
                    isTraderMainTab -> TraderTopBar(
                        unreadNotifications = state.unreadNotifications,
                        onNotificationClick = { viewModel.setShowNotifications(true) },
                    )
                    isTransporterMainTab -> TransporterTopBar(
                        currentScreen = state.currentScreen,
                        isAvailable = state.transporterAvailable,
                        activeTripsCount = state.activeTransporterTripsCount,
                        onToggleAvailability = viewModel::toggleTransporterAvailability,
                    )
                }
                if (state.isOffline) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WarningSoft)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = OnWarningSoft, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.offlineBannerTitle, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = OnWarningSoft)
                            Text(s.offlineBannerSubtitle, style = MaterialTheme.typography.labelSmall, color = OnWarningSoft.copy(alpha = 0.85f))
                        }
                    }
                }
            }
        },
        bottomBar = {
            when {
                isFarmerTab -> FarmerBottomNavBar(
                    currentScreen = state.currentScreen,
                    newOrdersCount = state.newIncomingOrdersCount,
                    onSelectTab = { viewModel.switchTab(it) },
                )
                isTraderScreen -> TraderBottomNavBar(
                    currentScreen = state.currentScreen,
                    cartBadgeCount = state.cartBadgeCount,
                    onSelectTab = { viewModel.switchTab(it) },
                )
                isTransporterScreen -> TransporterBottomNavBar(
                    currentScreen = state.currentScreen,
                    activeTripsCount = state.activeTransporterTripsCount,
                    onSelectTab = { viewModel.switchTab(it) },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (state.currentScreen) {
                FellahScreen.WELCOME -> WelcomeScreen(
                    selectedRole = state.userRole,
                    selectedLanguage = state.selectedLanguage,
                    initialEmail = if (state.rememberMe) state.userEmail else "",
                    initialRememberMe = state.rememberMe,
                    authError = state.authError,
                    authLoading = state.authLoading,
                    onRoleSelected = viewModel::setRole,
                    onLanguageSelected = viewModel::setLanguage,
                    onRememberMeChange = viewModel::setRememberMe,
                    onClearAuthError = viewModel::clearAuthError,
                    onSignIn = viewModel::signIn,
                    onForgotPassword = { viewModel.openSheet(ActiveSheet.AuthSupport(AuthSupportTab.RESET)) },
                    onOAuthUnavailable = { provider ->
                        viewModel.showMessage("تسجيل الدخول عبر $provider يتطلب تفعيل OAuth في لوحة Supabase أولاً")
                    },
                )

                FellahScreen.FARMER_HOME -> {
                    val myCrops = if (state.authUserId != null) {
                        state.products.filter { it.sellerId == state.authUserId }
                    } else state.products
                    FarmerHomeScreen(
                        farmerName = state.userName,
                        farmerRegion = state.selectedRegion,
                        activeCropsCount = myCrops.count { !it.isPaused && it.stockKg > 0 },
                        newOrdersCount = state.newIncomingOrdersCount,
                        walletBalanceMad = state.walletBalanceMad,
                        liveWeather = state.liveWeather,
                        latestNewOrder = state.incomingOrders.firstOrNull { it.stage == FarmerOrderStage.NEW },
                        onAddCrop = { viewModel.navigateTo(FellahScreen.ADD_CROP) },
                        onOpenOrders = { viewModel.switchTab(FellahScreen.FARMER_ORDERS) },
                        onOpenWeather = { viewModel.navigateTo(FellahScreen.WEATHER) },
                        onOpenReports = { viewModel.navigateTo(FellahScreen.SALES_REPORTS) },
                        onAcceptOrder = viewModel::acceptIncomingOrder,
                    )
                }

                FellahScreen.FARMER_CROPS -> FarmerCropsScreen(
                    products = state.products,
                    currentUserId = state.authUserId,
                    onAddCrop = { viewModel.navigateTo(FellahScreen.ADD_CROP) },
                    onOpenCropModal = { prod, tab -> viewModel.openSheet(ActiveSheet.FarmerCrop(prod, tab)) },
                    onTogglePause = viewModel::toggleCropPaused,
                    onDeleteCrop = viewModel::deleteCrop,
                )

                FellahScreen.FARMER_ORDERS -> FarmerIncomingOrdersScreen(
                    orders = state.incomingOrders,
                    onAcceptOrder = viewModel::acceptIncomingOrder,
                    onRejectOrder = viewModel::rejectIncomingOrder,
                    onRequestTransport = viewModel::requestTransportForOrder,
                    onTrackShipment = { order ->
                        viewModel.showMessage("الشحنة ${order.id} بانتظار قبول أحد أصحاب النقل (${order.locationAr})")
                    },
                )

                FellahScreen.FARMER_WALLET_TAB -> FarmerWalletTabScreen(
                    balanceMad = state.walletBalanceMad,
                    pendingMad = state.pendingBalanceMad,
                    transactions = state.walletTransactions,
                    onWithdrawClick = { viewModel.openSheet(ActiveSheet.WalletWithdraw(WithdrawStateTab.FORM)) },
                )

                FellahScreen.FARMER_ACCOUNT -> FarmerAccountScreen(
                    farmerName = state.userName,
                    farmerRegion = state.selectedRegion,
                    avatarUri = state.avatarUri,
                    selectedLanguage = state.selectedLanguage,
                    darkModeEnabled = state.darkModeEnabled,
                    instantNotifsEnabled = state.instantOrderNotifsEnabled,
                    supabaseConfigured = state.supabaseConfigured,
                    supabaseSyncing = state.supabaseSyncing,
                    supabaseStatusText = state.supabaseStatusText,
                    onAvatarPicked = viewModel::setAvatarUri,
                    onLanguageSelected = viewModel::setLanguage,
                    onDarkModeChange = viewModel::setDarkMode,
                    onInstantNotifsChange = viewModel::setInstantOrderNotifs,
                    onSyncSupabase = { viewModel.syncFromSupabaseIfConfigured(showFeedback = true) },
                    onOpenSupport = { viewModel.navigateTo(FellahScreen.SUPPORT_CHAT) },
                    onSignOut = viewModel::signOut,
                )

                FellahScreen.TRANSPORTER_HOME -> TransporterRequestsScreen(
                    jobs = state.transporterJobs,
                    vehicleProfile = state.vehicleProfile,
                    todayTripsCount = 3,
                    todayEarningsMad = 1450.0,
                    onOpenTaskDetails = viewModel::openTransporterTask,
                    onAcceptTask = { jobId -> viewModel.acceptTransporterTask(jobId) },
                )

                FellahScreen.TRANSPORTER_TRIPS -> TransporterTripsScreen(
                    jobs = state.transporterJobs,
                    onTrackTrip = viewModel::openTransporterTripOnMap,
                    onUpdateStatusTrip = viewModel::openTransporterTripExecution,
                    onStartBookedTrip = { trip -> viewModel.startBookedTrip(trip.id) },
                    onOpenDetails = viewModel::openTransporterTask,
                    onCallParty = { trip ->
                        val ok = openPhoneDialer(context, trip.traderPhone)
                        if (!ok) viewModel.showMessage("رقم التاجر: ${trip.traderPhone}")
                    },
                )

                FellahScreen.TRANSPORTER_MAP -> TransporterLiveMapScreen(
                    trip = state.activeTrackedTrip,
                    isOffline = state.isOffline,
                    isDark = state.darkModeEnabled,
                    onSyncLiveGps = viewModel::syncLiveGpsStepOnMap,
                    onOpenGoogleMaps = { trip ->
                        val ok = openExternalNavigationMap(
                            context = context,
                            destLat = trip.destLat,
                            destLng = trip.destLng,
                            destLabel = trip.destinationAddressAr,
                            preferWaze = false,
                        )
                        if (!ok) viewModel.showMessage("تعذر فتح تطبيق الخرائط على هذا الجهاز")
                    },
                    onOpenWaze = { trip ->
                        val ok = openExternalNavigationMap(
                            context = context,
                            destLat = trip.destLat,
                            destLng = trip.destLng,
                            destLabel = trip.destinationAddressAr,
                            preferWaze = true,
                        )
                        if (!ok) viewModel.showMessage("تطبيق Waze غير مثبت على هذا الجهاز")
                    },
                    onCallWarehouse = { trip ->
                        val ok = openPhoneDialer(context, trip.traderPhone)
                        if (!ok) viewModel.showMessage("رقم مخزن ${trip.traderNameAr}: ${trip.traderPhone}")
                    },
                    onOpenExecution = viewModel::openTransporterTripExecution,
                )

                FellahScreen.TRANSPORTER_WALLET -> TransporterWalletScreen(
                    availableBalanceMad = state.transporterWalletBalanceMad,
                    pendingBalanceMad = state.transporterPendingBalanceMad,
                    transactions = state.transporterWalletTransactions,
                    onRequestWithdraw = viewModel::requestTransporterWithdrawal,
                )

                FellahScreen.TRANSPORTER_ACCOUNT -> TransporterAccountScreen(
                    driverName = state.userName,
                    vehicleProfile = state.vehicleProfile,
                    completedTripsCount = state.transporterJobs.count { it.status == TransporterTripStatus.COMPLETED },
                    selectedLanguage = state.selectedLanguage,
                    darkModeEnabled = state.darkModeEnabled,
                    instantNotifsEnabled = state.instantOrderNotifsEnabled,
                    onLanguageSelected = viewModel::setLanguage,
                    onDarkModeChange = viewModel::setDarkMode,
                    onInstantNotifsChange = viewModel::setInstantOrderNotifs,
                    onOpenVehicle = { viewModel.navigateTo(FellahScreen.TRANSPORTER_VEHICLE) },
                    onOpenReports = { viewModel.navigateTo(FellahScreen.TRANSPORTER_REPORTS) },
                    onOpenSupport = { viewModel.navigateTo(FellahScreen.TRANSPORTER_SUPPORT) },
                    onSignOut = viewModel::signOut,
                )

                FellahScreen.TRANSPORTER_TASK_DETAILS -> TransporterTaskDetailsScreen(
                    task = state.selectedTransporterJob,
                    onBack = viewModel::navigateBack,
                    onCallFarmer = { task ->
                        val ok = openPhoneDialer(context, task.farmerPhone)
                        if (!ok) viewModel.showMessage("رقم ${task.farmerNameAr}: ${task.farmerPhone}")
                    },
                    onAcceptTask = { jobId -> viewModel.acceptTransporterTask(jobId) },
                    onOpenExecution = viewModel::openTransporterTripExecution,
                )

                FellahScreen.TRANSPORTER_TRIP_EXECUTION -> TransporterTripExecutionScreen(
                    trip = state.selectedTransporterJob,
                    onBack = viewModel::navigateBack,
                    onAdvanceStep = viewModel::advanceTripExecutionStep,
                    onOpenPod = { jobId ->
                        viewModel.navigateTo(FellahScreen.TRANSPORTER_POD)
                    },
                    onReportIssue = { tripId, category, desc ->
                        viewModel.submitTransporterIncident(tripId, category, desc)
                    },
                )

                FellahScreen.TRANSPORTER_POD -> TransporterPodScreen(
                    trip = state.selectedTransporterJob,
                    onBack = viewModel::navigateBack,
                    onSubmitPod = viewModel::submitTransporterPod,
                )

                FellahScreen.TRANSPORTER_VEHICLE -> TransporterVehicleScreen(
                    vehicleProfile = state.vehicleProfile,
                    onBack = viewModel::navigateBack,
                    onSaveVehicle = viewModel::saveVehicleProfile,
                )

                FellahScreen.TRANSPORTER_REPORTS -> TransporterReportsScreen(
                    onBack = viewModel::navigateBack,
                    onFeedback = viewModel::showMessage,
                )

                FellahScreen.TRANSPORTER_SUPPORT -> TransporterSupportScreen(
                    activeTripId = state.activeTrackedTrip.id,
                    onBack = viewModel::navigateBack,
                    onCallDispatch = {
                        val ok = openPhoneDialer(context, "+212522481020")
                        if (!ok) viewModel.showMessage("رقم الدعم اللوجستي: +212 5 22 48 10 20")
                    },
                    onSubmitIncident = viewModel::submitTransporterIncident,
                    onOpenLiveChat = { viewModel.navigateTo(FellahScreen.SUPPORT_CHAT) },
                )

                FellahScreen.HOME -> HomeScreen(
                    searchQuery = state.searchQuery,
                    favoriteIds = state.favoriteIds,
                    products = state.products.filter { !it.isPaused },
                    userRole = state.userRole,
                    onSearchChange = viewModel::updateSearchQuery,
                    onCategoryClick = { catId -> viewModel.selectCategory(catId, openCatalog = true) },
                    onViewAllCatalog = { viewModel.selectCategory("all", openCatalog = true) },
                    onProductClick = viewModel::openProduct,
                    onFavoriteClick = viewModel::toggleFavorite,
                    onAddToCart = { viewModel.addToCart(it) },
                    onNavigate = { viewModel.navigateTo(it) },
                )

                FellahScreen.CATALOG -> CatalogScreen(
                    products = state.products.filter { !it.isPaused },
                    selectedCategoryId = state.selectedCategoryId,
                    searchQuery = state.searchQuery,
                    favoriteIds = state.favoriteIds,
                    onSearchChange = viewModel::updateSearchQuery,
                    onCategorySelected = { viewModel.selectCategory(it, openCatalog = false) },
                    onProductClick = viewModel::openProduct,
                    onFavoriteClick = viewModel::toggleFavorite,
                    onAddToCart = { viewModel.addToCart(it) },
                    onBack = viewModel::navigateBack,
                )

                FellahScreen.PRODUCT_DETAILS -> ProductDetailsScreen(
                    product = state.selectedProduct,
                    relatedProducts = state.products.filter { !it.isPaused },
                    isFavorite = state.selectedProduct.id in state.favoriteIds,
                    isFollowing = state.selectedProduct.sellerNameAr in state.followedSellers,
                    onBack = viewModel::navigateBack,
                    onFavoriteClick = { viewModel.toggleFavorite(state.selectedProduct.id) },
                    onFollowClick = { viewModel.toggleFollowSeller(state.selectedProduct.sellerNameAr) },
                    onVisitFarm = { seller ->
                        viewModel.updateSearchQuery(seller)
                        viewModel.selectCategory("all", openCatalog = true)
                    },
                    onAddToCart = { p, qty -> viewModel.addToCart(p, qty) },
                    onBuyNow = { p, qty ->
                        viewModel.addToCart(p, qty)
                        viewModel.switchTab(FellahScreen.CART)
                    },
                    onRelatedClick = viewModel::openProduct,
                    onChatSeller = { viewModel.navigateTo(FellahScreen.SUPPORT_CHAT) },
                )

                FellahScreen.CART -> CartScreen(
                    cartItems = state.cartItems,
                    selectedDelivery = state.selectedDelivery,
                    subtotalMad = state.selectedCartSubtotal,
                    discountMad = state.cartDiscount,
                    totalMad = state.cartTotal,
                    deliveryFeeMad = state.effectiveDeliveryFee,
                    appliedCouponCode = state.appliedCouponCode,
                    onToggleSelect = viewModel::toggleCartItemSelection,
                    onQuantityChange = viewModel::updateCartQuantity,
                    onRemoveItem = viewModel::removeFromCart,
                    onSelectDelivery = viewModel::selectDelivery,
                    onApplyCoupon = viewModel::applyCoupon,
                    onCheckout = { viewModel.openSheet(ActiveSheet.Checkout) },
                    onBrowseCatalog = { viewModel.navigateTo(FellahScreen.CATALOG) },
                )

                FellahScreen.ORDERS -> OrdersScreen(
                    orders = state.orders,
                    selectedFilter = state.selectedOrderFilter,
                    onSelectFilter = viewModel::setOrderFilter,
                    onTrackOrder = viewModel::openOrderTracking,
                    onReorder = viewModel::reorder,
                    onOpenSupport = { viewModel.navigateTo(FellahScreen.SUPPORT_CHAT) },
                    onOpenOrderModal = { order, tab -> viewModel.openSheet(ActiveSheet.Orders(order, tab)) },
                )

                FellahScreen.ORDER_TRACKING -> OrderTrackingScreen(
                    order = state.trackedOrder,
                    onBack = viewModel::navigateBack,
                    onCallDriver = {
                        val ok = openPhoneDialer(context, "+212612345678")
                        if (!ok) viewModel.showMessage("رقم السائق: +212 6 12 34 56 78")
                    },
                    onCallFarmer = {
                        val ok = openPhoneDialer(context, "+212661208419")
                        if (!ok) viewModel.showMessage("رقم الفلاح: +212 6 61 20 84 19")
                    },
                    onMessageDriver = { viewModel.navigateTo(FellahScreen.SUPPORT_CHAT) },
                    onViewFullRoute = { viewModel.openSheet(ActiveSheet.OrderFullRoute) },
                    onConfirmDelivery = { viewModel.confirmOrderDelivered(state.trackedOrder.id) },
                )

                FellahScreen.PROFILE -> ProfileScreen(
                    userName = state.userName,
                    userEmail = state.userEmail,
                    userPhone = state.userPhone,
                    selectedRegion = state.selectedRegion,
                    selectedLanguage = state.selectedLanguage,
                    darkModeEnabled = state.darkModeEnabled,
                    followedSellers = state.followedSellers,
                    avatarUri = state.avatarUri,
                    onAvatarPicked = viewModel::setAvatarUri,
                    onNavigate = { viewModel.navigateTo(it) },
                    onSignOut = viewModel::signOut,
                    onOpenAccountCore = { tab -> viewModel.openSheet(ActiveSheet.AccountCore(tab)) },
                    onOpenAccountExtras = { tab -> viewModel.openSheet(ActiveSheet.AccountExtras(tab)) },
                    onLanguageSelected = viewModel::setLanguage,
                    onDarkModeChange = viewModel::setDarkMode,
                    onUnfollowSeller = viewModel::toggleFollowSeller,
                    onVisitSeller = { seller ->
                        viewModel.updateSearchQuery(seller)
                        viewModel.selectCategory("all", openCatalog = true)
                    },
                    supabaseConfigured = state.supabaseConfigured,
                    supabaseSyncing = state.supabaseSyncing,
                    supabaseStatusText = state.supabaseStatusText,
                    onSyncSupabase = { viewModel.syncFromSupabaseIfConfigured(showFeedback = true) },
                )

                FellahScreen.FARMER_DASHBOARD -> FarmerDashboardScreen(
                    products = state.products,
                    currentUserId = state.authUserId,
                    farmerName = state.userName,
                    farmerRegion = state.selectedRegion,
                    walletBalanceMad = state.walletBalanceMad,
                    onBack = viewModel::navigateBack,
                    onAddCrop = { viewModel.navigateTo(FellahScreen.ADD_CROP) },
                    onOpenWallet = { viewModel.navigateTo(FellahScreen.FARMER_WALLET) },
                    onOpenReports = { viewModel.navigateTo(FellahScreen.SALES_REPORTS) },
                    onOpenWeather = { viewModel.navigateTo(FellahScreen.WEATHER) },
                    onOpenCropModal = { prod, tab -> viewModel.openSheet(ActiveSheet.FarmerCrop(prod, tab)) },
                )

                FellahScreen.ADD_CROP -> AddCropWizardScreen(
                    initialDraft = state.cropDraft,
                    isSignedIn = state.authUserId != null && !state.isOffline,
                    onDraftChanged = viewModel::saveCropDraft,
                    onBack = viewModel::navigateBack,
                    onPublish = { n, c, p, q, r -> viewModel.publishNewCrop(n, c, p, q, r) },
                    onOpenAddCropSheet = { draft, tab -> viewModel.openSheet(ActiveSheet.AddCrop(draft, tab)) },
                )

                FellahScreen.FARMER_WALLET -> FarmerWalletScreen(
                    balanceMad = state.walletBalanceMad,
                    pendingMad = state.pendingBalanceMad,
                    transactions = state.walletTransactions,
                    onBack = viewModel::navigateBack,
                    onWithdraw = viewModel::requestWithdrawal,
                    onOpenWithdrawSheet = { viewModel.openSheet(ActiveSheet.WalletWithdraw(WithdrawStateTab.FORM)) },
                )

                FellahScreen.SALES_REPORTS -> SalesReportsScreen(
                    selectedRange = state.selectedSalesRange,
                    onSelectRange = viewModel::setSalesRange,
                    onExport = { fmt -> viewModel.showMessage("تم تجهيز ومشاركة تقرير المبيعات بصيغة $fmt") },
                    onBack = viewModel::navigateBack,
                )

                FellahScreen.WEATHER -> WeatherScreen(
                    selectedRegion = state.selectedRegion,
                    liveWeather = state.liveWeather,
                    isLoading = state.weatherLoading,
                    onRegionSelected = viewModel::setRegion,
                    onRefreshWeather = { viewModel.refreshWeather() },
                    onShowMessage = viewModel::showMessage,
                    onBack = viewModel::navigateBack,
                )

                FellahScreen.SUPPORT_CHAT -> SupportChatScreen(
                    messages = state.chatMessages,
                    onSendMessage = viewModel::sendChatMessage,
                    onBack = viewModel::navigateBack,
                    onQuickAction = viewModel::showMessage,
                    onAttachClick = { viewModel.openSheet(ActiveSheet.AuthSupport(AuthSupportTab.ATTACH)) },
                    hasBottomNav = isTraderScreen || isTransporterScreen,
                )

                FellahScreen.WHOLESALER -> WholesalerScreen(
                    onBack = viewModel::navigateBack,
                    onOpenTender = { viewModel.navigateTo(FellahScreen.TENDER_DETAILS) },
                    onCreateRfq = { viewModel.navigateTo(FellahScreen.CREATE_RFQ) },
                    onOpenContract = { viewModel.navigateTo(FellahScreen.ESCROW_CONTRACT) },
                    selectedWarehouse = state.selectedWarehouseAr,
                    onOpenTenderMarket = { tab -> viewModel.openSheet(ActiveSheet.TenderMarket(tab)) },
                )

                FellahScreen.TENDER_DETAILS -> TenderDetailsScreen(
                    selectedBidId = state.selectedTenderBidId,
                    onBack = viewModel::navigateBack,
                    onAcceptBid = viewModel::acceptTenderBid,
                    onOpenContract = { viewModel.navigateTo(FellahScreen.ESCROW_CONTRACT) },
                    onOpenTenderMarket = { tab -> viewModel.openSheet(ActiveSheet.TenderMarket(tab)) },
                )

                FellahScreen.CREATE_RFQ -> CreateRfqScreen(
                    onBack = viewModel::navigateBack,
                    onSubmitRfq = viewModel::submitRfq,
                    onConfirmRfq = { draft -> viewModel.openSheet(ActiveSheet.NewTenderConfirm(draft)) },
                )

                FellahScreen.ESCROW_CONTRACT -> EscrowContractScreen(
                    contractSigned = state.contractSigned,
                    onBack = viewModel::navigateBack,
                    onSignContract = viewModel::signEscrowContract,
                    onRequestClauseEdit = { viewModel.openSheet(ActiveSheet.WholesaleEditClause) },
                )

                FellahScreen.ADMIN_DASHBOARD -> AdminDashboardScreen(
                    alertsCount = state.adminAlerts.count { !it.resolved },
                    onBack = viewModel::navigateBack,
                    onOpenGovernance = { viewModel.navigateTo(FellahScreen.ADMIN_GOVERNANCE) },
                    onOpenAdminModal = { tab -> viewModel.openSheet(ActiveSheet.AdminModals(tab)) },
                )

                FellahScreen.ADMIN_GOVERNANCE -> AdminGovernanceScreen(
                    alerts = state.adminAlerts,
                    onResolveAlert = viewModel::resolveAlert,
                    onBack = viewModel::navigateBack,
                )
            }
        }
    }
}
