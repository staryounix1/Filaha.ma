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
import com.example.ui.components.FellahBottomNavBar
import com.example.ui.components.FellahTopHeader
import com.example.ui.i18n.LocalFellahStrings
import com.example.ui.screens.*
import com.example.ui.sheets.*
import com.example.ui.theme.*
import com.example.util.exportSalesReportPdf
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
            onDismiss = viewModel::closeSheet,
            onConfirmPublish = { d ->
                viewModel.closeSheet()
                viewModel.publishNewCrop(d.name, d.categoryId, d.priceMad, d.quantityKg, d.region, d.imageUri, d.hasOnssa)
            },
            onConfirmDeleteDraft = {
                viewModel.closeSheet()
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

    val isMainTab = state.currentScreen in setOf(
        FellahScreen.HOME,
        FellahScreen.CATALOG,
        FellahScreen.CART,
        FellahScreen.ORDERS,
        FellahScreen.PROFILE,
    )

    Scaffold(
        containerColor = cs.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                if (isMainTab) {
                    FellahTopHeader(
                        unreadNotifications = state.unreadNotifications,
                        onNotificationClick = { viewModel.setShowNotifications(true) },
                        onProfileClick = { viewModel.switchTab(FellahScreen.PROFILE) },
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
            if (isMainTab) {
                FellahBottomNavBar(
                    currentScreen = state.currentScreen,
                    cartBadgeCount = state.cartBadgeCount,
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
                    onRoleSelected = viewModel::setRole,
                    onLanguageSelected = viewModel::setLanguage,
                    onRememberMeChange = viewModel::setRememberMe,
                    onSignIn = viewModel::signIn,
                    onForgotPassword = { viewModel.openSheet(ActiveSheet.AuthSupport(AuthSupportTab.RESET)) },
                    onOAuthUnavailable = { provider ->
                        viewModel.showMessage("تسجيل الدخول عبر $provider يتطلب تفعيل OAuth في لوحة Supabase أولاً")
                    },
                )

                FellahScreen.HOME -> HomeScreen(
                    searchQuery = state.searchQuery,
                    favoriteIds = state.favoriteIds,
                    products = state.products,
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
                    products = state.products,
                    selectedCategoryId = state.selectedCategoryId,
                    searchQuery = state.searchQuery,
                    favoriteIds = state.favoriteIds,
                    onSearchChange = viewModel::updateSearchQuery,
                    onCategorySelected = { viewModel.selectCategory(it, openCatalog = false) },
                    onProductClick = viewModel::openProduct,
                    onFavoriteClick = viewModel::toggleFavorite,
                    onAddToCart = { viewModel.addToCart(it) },
                )

                FellahScreen.PRODUCT_DETAILS -> ProductDetailsScreen(
                    product = state.selectedProduct,
                    relatedProducts = state.products,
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
                    onToggleSelect = viewModel::toggleCartItemSelection,
                    onQuantityChange = viewModel::updateCartQuantity,
                    onRemoveItem = viewModel::removeFromCart,
                    onSelectDelivery = viewModel::selectDelivery,
                    onCheckout = { viewModel.openSheet(ActiveSheet.Checkout) },
                    onBrowseCatalog = { viewModel.switchTab(FellahScreen.CATALOG) },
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
                    onMessageDriver = { viewModel.navigateTo(FellahScreen.SUPPORT_CHAT) },
                    onViewFullRoute = { viewModel.openSheet(ActiveSheet.OrderFullRoute) },
                )

                FellahScreen.PROFILE -> ProfileScreen(
                    userName = state.userName,
                    userEmail = state.userEmail,
                    userPhone = state.userPhone,
                    avatarUri = state.avatarUri,
                    onAvatarPicked = viewModel::setAvatarUri,
                    onNavigate = { viewModel.navigateTo(it) },
                    onSignOut = viewModel::signOut,
                    onOpenAccountCore = { tab -> viewModel.openSheet(ActiveSheet.AccountCore(tab)) },
                    onOpenAccountExtras = { tab -> viewModel.openSheet(ActiveSheet.AccountExtras(tab)) },
                    supabaseConfigured = state.supabaseConfigured,
                    supabaseSyncing = state.supabaseSyncing,
                    supabaseStatusText = state.supabaseStatusText,
                    onSyncSupabase = { viewModel.syncFromSupabaseIfConfigured(showFeedback = true) },
                )

                FellahScreen.FARMER_DASHBOARD -> FarmerDashboardScreen(
                    products = state.products,
                    walletBalanceMad = state.walletBalanceMad,
                    onBack = viewModel::navigateBack,
                    onAddCrop = { viewModel.navigateTo(FellahScreen.ADD_CROP) },
                    onOpenWallet = { viewModel.navigateTo(FellahScreen.FARMER_WALLET) },
                    onOpenReports = { viewModel.navigateTo(FellahScreen.SALES_REPORTS) },
                    onOpenWeather = { viewModel.navigateTo(FellahScreen.WEATHER) },
                    onOpenCropModal = { prod, tab -> viewModel.openSheet(ActiveSheet.FarmerCrop(prod, tab)) },
                )

                FellahScreen.ADD_CROP -> AddCropWizardScreen(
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
